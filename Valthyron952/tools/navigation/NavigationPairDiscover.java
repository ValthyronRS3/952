import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * Finds the OTHER END of a passage from the 950 map itself, so a destination is derived from map
 * evidence instead of guessed. Output is a candidate file for {@code NavigationValidate}, which
 * still has to accept every row.
 *
 * <p>Two evidence rules, each stated in the {@code source} column of every row it produces.</p>
 *
 * <ol>
 * <li><b>mirror</b> - the underground band. Every dungeon, cellar and cave the 950 map carries under
 * a surface entrance is laid out at the entrance's own x and its y + 6400. That is not an assumption:
 * it is measured on the surface/underground rows already hand-validated in the shipped table
 * (Lumbridge cellar, Falador and Ice Mountain, Edgeville and the Draynor Manor dungeon all land
 * within a few tiles of exactly +6400). A surface descender D (Climb-down / Enter / Descend /
 * Jump-down / Walk-down ... at y &lt; 6400) is paired with an underground ascender A (Climb-up /
 * Exit / Walk-up ... at y &gt;= 6400) only when A is the nearest such object to D's mirrored tile AND
 * D is the nearest surface descender to A's un-mirrored tile, both within {@code MIRROR_RADIUS}.
 * Doors, gates, portcullises and portals are excluded: their "Enter" walks through, it does not
 * travel, and Daemonheim's 11,871 door placements would otherwise swamp the scan.</li>
 * <li><b>planepair</b> - the {@code Walk-up} / {@code Walk-down} family, whose two ends sit on
 * different tiles so the engine's same-tile rule cannot learn them. An up placement at plane p is
 * paired with a down placement at a higher plane when the two are each other's nearest within
 * {@code PLANE_RADIUS}.</li>
 * </ol>
 *
 * <p>A closed trapdoor or manhole carrying {@code Open} joins the descender list through its opened
 * variant: the same name, the same footprint, a Climb option, no map placement of its own and the
 * only such definition within {@code VARIANT_WINDOW} ids. Such a pair emits the whole
 * Open / Climb-down / Close triple, exactly the shape the three hand-built trapdoor sets already in
 * the table use.</p>
 *
 * <p>Every pair also has to survive an isolation check: both arrival tiles are free floor tiles with
 * a free neighbour, and - when the two ends are more than {@code TIGHT_RADIUS} apart - the arrival's
 * flood-filled component must hold exactly one ascender, which is the "small cave interior whose
 * only exit object points back" case. A crowded component with a distant partner is refused, not
 * guessed.</p>
 *
 * <p>Usage: {@code NavigationPairDiscover <cache> <scan.tsv> <out-candidates.tsv> <out-diagnostics.txt>}</p>
 */
public class NavigationPairDiscover {

    static final int MIRROR_OFFSET = 6400;
    static final int MIRROR_RADIUS = 12;
    /** Within this distance the mirror correspondence alone is the evidence; beyond it, isolation too. */
    static final int TIGHT_RADIUS = 3;
    static final int PLANE_RADIUS = 8;
    static final int VARIANT_WINDOW = 6;
    /** Placements at x >= 8192 are the map's instanced copies, never the live world. */
    static final int INSTANCE_BAND = 8192;
    static final int FLOOD_CAP = 400;
    /** An object up to 3x3 counts as standing in a component its footprint only touches. */
    static final int HALO = 3;

    static final Set<String> DOWN = new HashSet<String>(Arrays.asList(
            "climb-down", "climb down", "descend", "go-down", "jump-down", "jump-in", "climb-into",
            "descend-into", "walk-down", "walk down", "enter"));
    static final Set<String> UP = new HashSet<String>(Arrays.asList(
            "climb-up", "climb up", "ascend", "go-up", "exit", "climb-out", "walk-up", "walk up", "leave"));
    /**
     * Options that mean "the other end of this very object is one plane away at MY tile", which is
     * what {@code Native950ObjectNavigation}'s same-tile rule answers. Deliberately narrower than
     * {@link #UP}/{@link #DOWN}: an "Enter"/"Leave" on another plane says nothing about this tile.
     */
    static final Set<String> STAIR_UP = new HashSet<String>(Arrays.asList(
            "climb-up", "climb up", "ascend", "climb", "walk-up", "walk up", "go-up"));
    static final Set<String> STAIR_DOWN = new HashSet<String>(Arrays.asList(
            "climb-down", "climb down", "descend", "climb", "walk-down", "walk down", "go-down"));
    static final Set<String> WALK_UP = new HashSet<String>(Arrays.asList("walk-up", "walk up"));
    static final Set<String> WALK_DOWN = new HashSet<String>(Arrays.asList("walk-down", "walk down"));
    static final Set<String> CLIMB_DOWN = new HashSet<String>(Arrays.asList("climb-down", "climb down", "climb"));
    static final Set<String> OPEN = Collections.singleton("open");
    static final Set<String> CLOSE = Collections.singleton("close");

    static final class Place {
        int id, x, y, plane, type, rot;
        String name;
        String[] options;
        /** The opened variant of a closed trapdoor/manhole, or -1. */
        int variant = -1;
        String variantOption;

        boolean has(Set<String> family) { return option(family) != null; }

        String option(Set<String> family) {
            for (String o : options) if (o != null && family.contains(o.toLowerCase(Locale.ROOT))) return o;
            return null;
        }

        /**
         * A door, gate or portal: its "Enter" walks through or teleports, it does not travel to a
         * mapped other end. "Trapdoor" contains "door" and is emphatically NOT one of these, which
         * is why it is named out explicitly.
         */
        boolean doorLike() {
            String n = name.toLowerCase(Locale.ROOT);
            if (lidded()) return false;
            return type <= 3 || type == 9 || n.contains("door") || n.contains("gate")
                    || n.contains("portcullis") || n.contains("portal");
        }

        /**
         * Objects whose "Enter" is a teleport to a place the map does not lay out under them:
         * the Runecrafting altar ruins, altars, obelisks, fairy rings, spirit trees and lodestones.
         * The underground band says nothing about where these go, so the mirror rule must not
         * claim them.
         */
        boolean teleporter() {
            String n = name.toLowerCase(Locale.ROOT);
            return n.contains("ruins") || n.contains("altar") || n.contains("obelisk")
                    || n.contains("teleport") || n.contains("fairy") || n.contains("spirit tree")
                    || n.contains("gatestone") || n.contains("lodestone");
        }

        boolean lidded() {
            String n = name.toLowerCase(Locale.ROOT);
            return n.contains("trapdoor") || n.contains("manhole") || n.contains("hatch");
        }

        String at() { return x + "," + y + "," + plane; }
    }

    /**
     * Movement rows the shipped table already answers, keyed by placement and option. A discovered
     * pair is checked against them: where the curated destination agrees with the one the mirror
     * correspondence produces (within {@code AGREE_RADIUS}) the curated row simply wins and the
     * other side of the pair is still new information; where it disagrees, the mirror correspondence
     * is what is wrong and the WHOLE pair is refused, so half a pair is never wired alone.
     */
    static final Map<String, int[]> WIRED = new HashMap<String, int[]>();
    static final int AGREE_RADIUS = 6;

    /** Every scanned placement by tile, so a pair can be tested against the same-tile rule. */
    static final Map<String, List<Place>> BY_TILE = new HashMap<String, List<Place>>();

    /**
     * Placements a cited wiki pair already claims. The map's own geometry must not propose a
     * different other end for them: a citation that names both ends outranks a mutual-nearest guess,
     * and silently shipping both would leave one entrance wired twice, once without its gate.
     */
    static final Set<String> CLAIMED = new HashSet<String>();

    static boolean claimed(Place p) { return CLAIMED.contains(p.id + "|" + p.at()); }

    /**
     * Why this end of a proposed pair is really a building's own ladder: the 950 map places a
     * climb object at the SAME tile one plane away, leading back the way this one leads. The
     * same-tile rule already answers such a click correctly, and a mirror-band row for it would be
     * strictly worse than nothing, because the table is consulted BEFORE that rule and would
     * replace a working staircase with a teleport into a cave. Null when there is no such partner.
     */
    static String buildingLadder(Place p, boolean descending) {
        int adjacent = p.plane + (descending ? -1 : 1);
        if (adjacent < 0 || adjacent > 3) return null;
        List<Place> here = BY_TILE.get(p.x + "|" + p.y + "|" + adjacent);
        if (here == null) return null;
        for (Place other : here) {
            String option = other.option(descending ? STAIR_UP : STAIR_DOWN);
            if (option == null) continue;
            return "the map places " + other.name + " " + other.id + " \"" + option + "\" at the same tile on plane "
                    + adjacent + ", so " + p.id + " " + p.name + " @" + p.at()
                    + " is a building's own ladder that the same-tile rule already answers";
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<Place> all = read(args[1]);
        PrintWriter cand = new PrintWriter(args[2], "UTF-8");
        PrintWriter diag = new PrintWriter(args[3], "UTF-8");
        if (args.length > 4) {
            for (String line : Files.readAllLines(Paths.get(args[4]), StandardCharsets.UTF_8)) {
                if (line.startsWith("#") || line.trim().isEmpty()) continue;
                String[] c = line.split("\t", -1);
                if (c.length < 12) continue;
                int[] destination = null;
                if (!c[9].trim().isEmpty())
                    destination = new int[] { Integer.parseInt(c[9].trim()), Integer.parseInt(c[10].trim()),
                            Integer.parseInt(c[11].trim()) };
                WIRED.put(c[0].trim() + "/" + c[4].trim() + "/" + c[5].trim() + "/" + c[6].trim() + "/"
                        + c[7].trim().toLowerCase(Locale.ROOT), destination);
            }
            diag.println("# already-wired placements read from the shipped table: " + WIRED.size());
        }
        if (args.length > 5) {
            for (String line : Files.readAllLines(Paths.get(args[5]), StandardCharsets.UTF_8)) {
                if (line.startsWith("#") || line.trim().isEmpty()) continue;
                String[] c = line.split("\t", -1);
                if (c.length < 9) continue;
                CLAIMED.add(c[0].trim() + "|" + c[1].trim() + "," + c[2].trim() + "," + c[3].trim());
                CLAIMED.add(c[4].trim() + "|" + c[5].trim() + "," + c[6].trim() + "," + c[7].trim());
            }
            diag.println("# placements claimed by cited wiki pairs: " + CLAIMED.size());
        }
        cand.println("# id\tname\tx\ty\tplane\toption\tkind\tdestX\tdestY\tdestPlane\treplace\tmapId\tapproachX\tapproachY\tsource\trequirement");
        resolveVariants(all, diag);
        int mirror = mirror(all, cand, diag);
        int planes = planePairs(all, cand, diag);
        int manual = args.length > 5 ? manualPairs(all, cand, diag, args[5]) : 0;
        String line = "DONE mirrorRows=" + mirror + " planePairRows=" + planes + " manualPairRows=" + manual;
        diag.println(line);
        System.out.println(line);
        cand.close();
        diag.close();
    }

    static List<Place> read(String path) throws Exception {
        List<Place> out = new ArrayList<Place>();
        for (String line : Files.readAllLines(Paths.get(path), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length < 9) continue;
            Place p = new Place();
            p.id = Integer.parseInt(c[0]);
            p.name = c[1];
            p.options = c[2].split("\\|", -1);
            p.x = Integer.parseInt(c[3]);
            p.y = Integer.parseInt(c[4]);
            p.plane = Integer.parseInt(c[5]);
            p.type = Integer.parseInt(c[6]);
            p.rot = Integer.parseInt(c[7]);
            if (p.x >= INSTANCE_BAND) continue;
            out.add(p);
            String tile = p.x + "|" + p.y + "|" + p.plane;
            List<Place> here = BY_TILE.get(tile);
            if (here == null) { here = new ArrayList<Place>(); BY_TILE.put(tile, here); }
            here.add(p);
        }
        return out;
    }

    // ------------------------------------------------------------- opened variants of closed lids

    static void resolveVariants(List<Place> all, PrintWriter diag) {
        Set<Integer> placedIds = new HashSet<Integer>();
        for (Place p : all) placedIds.add(p.id);
        Map<Integer, Integer> cache = new HashMap<Integer, Integer>();
        int resolved = 0, unresolved = 0;
        for (Place p : all) {
            if (!p.lidded() || !p.has(OPEN)) continue;
            Integer known = cache.get(p.id);
            if (known == null) { known = variantOf(p.id, p.name, placedIds, diag); cache.put(p.id, known); }
            if (known < 0) { unresolved++; continue; }
            ObjectDefinitions opened = ObjectDefinitions.getObjectDefinitions(known);
            String climb = optionOf(opened, CLIMB_DOWN);
            if (climb == null) { unresolved++; continue; }
            p.variant = known;
            p.variantOption = climb;
            resolved++;
        }
        diag.println("# variants: closed lid placements with a resolved opened variant=" + resolved
                + ", without=" + unresolved);
    }

    static int variantOf(int id, String name, Set<Integer> placedIds, PrintWriter diag) {
        List<Integer> found = new ArrayList<Integer>();
        for (int candidate = id - VARIANT_WINDOW; candidate <= id + VARIANT_WINDOW; candidate++) {
            if (candidate == id || candidate < 1) continue;
            if (placedIds.contains(candidate)) continue;
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(candidate); } catch (Throwable broken) { continue; }
            if (d == null || d.name == null || !d.name.equalsIgnoreCase(name)) continue;
            if (optionOf(d, CLIMB_DOWN) == null) continue;
            found.add(candidate);
        }
        if (found.size() != 1) {
            if (found.size() > 1) diag.println("SKIP variant of " + id + " " + name + ": " + found.size() + " candidates " + found);
            return -1;
        }
        ObjectDefinitions base = ObjectDefinitions.getObjectDefinitions(id);
        ObjectDefinitions opened = ObjectDefinitions.getObjectDefinitions(found.get(0));
        if (base == null || base.sizeX != opened.sizeX || base.sizeY != opened.sizeY) {
            diag.println("SKIP variant of " + id + ": " + found.get(0) + " footprint differs");
            return -1;
        }
        return found.get(0);
    }

    static String optionOf(ObjectDefinitions d, Set<String> family) {
        if (d == null || d.options == null) return null;
        for (String o : d.options) if (o != null && family.contains(o.toLowerCase(Locale.ROOT))) return o;
        return null;
    }

    // ---------------------------------------------------------------- pass 1: underground mirror

    static int mirror(List<Place> all, PrintWriter cand, PrintWriter diag) {
        List<Place> down = new ArrayList<Place>(), up = new ArrayList<Place>();
        for (Place p : all) {
            if (p.doorLike() || p.teleporter()) continue;
            if (p.y < MIRROR_OFFSET && (p.has(DOWN) || p.variant > 0)) down.add(p);
            if (p.y >= MIRROR_OFFSET && p.has(UP)) up.add(p);
        }
        diag.println("# mirror pass: surface descenders=" + down.size() + " underground ascenders=" + up.size());
        int rows = 0, pairs = 0, refused = 0;
        for (Place d : down) {
            Place a = nearest(up, d.x, d.y + MIRROR_OFFSET, MIRROR_RADIUS);
            if (a == null) continue;
            Place back = nearest(down, a.x, a.y - MIRROR_OFFSET, MIRROR_RADIUS);
            if (back != d) {
                diag.println("UNPAIRED " + d.id + " " + d.name + " @" + d.at() + ": its mirror nearest is "
                        + a.id + " " + a.name + " @" + a.at() + ", whose own nearest surface descender is "
                        + (back == null ? "none" : back.id + " " + back.name + " @" + back.at()));
                continue;
            }
            pairs++;
            if (claimed(d) || claimed(a)) {
                refused += 1 - refuse(diag, d, a, "one end is claimed by a cited wiki pair, which names both ends");
                continue;
            }
            int distance = Math.max(Math.abs(a.x - d.x), Math.abs(a.y - MIRROR_OFFSET - d.y));
            String source = "950 map underground mirror pair (y+" + MIRROR_OFFSET
                    + " band), mutually nearest within " + distance + " tiles";
            int emitted = emitPair(cand, diag, d, a, distance, up, source);
            if (emitted == 0) refused++; else rows += emitted;
        }
        diag.println("# mirror pass: mutual pairs=" + pairs + " emitted rows=" + rows + " pairs refused=" + refused);
        return rows;
    }

    static Place nearest(List<Place> from, int x, int y, int radius) {
        Place best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Place p : from) {
            int distance = Math.max(Math.abs(p.x - x), Math.abs(p.y - y));
            if (distance <= radius && distance < bestDistance) { bestDistance = distance; best = p; }
        }
        return best;
    }

    // ---------------------------------------------------------------- pass 2: Walk-up / Walk-down

    static int planePairs(List<Place> all, PrintWriter cand, PrintWriter diag) {
        List<Place> up = new ArrayList<Place>(), down = new ArrayList<Place>();
        for (Place p : all) {
            if (p.has(WALK_UP)) up.add(p);
            if (p.has(WALK_DOWN)) down.add(p);
        }
        diag.println("# planepair pass: Walk-up placements=" + up.size() + " Walk-down placements=" + down.size());
        int rows = 0, pairs = 0, refused = 0;
        Set<Place> used = new HashSet<Place>();
        for (Place u : up) {
            Place best = closestAbove(down, u, true);
            if (best == null) continue;
            if (closestAbove(up, best, false) != u) continue;
            if (!used.add(u)) continue;
            if (!used.add(best)) continue;
            pairs++;
            if (claimed(u) || claimed(best)) {
                refused += 1 - refuse(diag, best, u, "one end is claimed by a cited wiki pair, which names both ends");
                continue;
            }
            int distance = Math.max(Math.abs(best.x - u.x), Math.abs(best.y - u.y));
            String source = "950 map Walk-up/Walk-down pair across planes " + u.plane + "/" + best.plane
                    + ", mutually nearest within " + distance + " tiles";
            int emitted = emitPair(cand, diag, best, u, distance, null, source);
            if (emitted == 0) refused++; else rows += emitted;
        }
        diag.println("# planepair pass: mutual pairs=" + pairs + " emitted rows=" + rows + " pairs refused=" + refused);
        return rows;
    }

    // ------------------------------------------------- pass 3: pairs established from the wiki

    /**
     * Pairs whose evidence is a cited RS3 wiki coordinate rather than the map's own geometry, given
     * as {@code dId dX dY dPlane aId aX aY aPlane source [requirement]}. The arrival and approach
     * tiles are still computed from the 950 map by the same code the automatic passes use, and the
     * rows still have to pass {@code NavigationValidate}; only the "these two are the two ends"
     * claim, and the gate in the optional tenth column, come from the citation.
     */
    static int manualPairs(List<Place> all, PrintWriter cand, PrintWriter diag, String path) throws Exception {
        int rows = 0;
        for (String line : Files.readAllLines(Paths.get(path), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length < 9) { diag.println("SKIP manual pair (needs 9 columns): " + line); continue; }
            Place d = lookup(all, c[0], c[1], c[2], c[3]), a = lookup(all, c[4], c[5], c[6], c[7]);
            if (d == null || a == null) {
                diag.println("SKIP manual pair: " + (d == null ? c[0] + " @" + c[1] + "," + c[2] + "," + c[3]
                        : c[4] + " @" + c[5] + "," + c[6] + "," + c[7]) + " is not a scanned placement");
                continue;
            }
            int emitted = emitPair(cand, diag, d, a, 0, null, c[8], c.length > 9 ? c[9] : "");
            rows += emitted;
        }
        diag.println("# manual pass: emitted rows=" + rows);
        return rows;
    }

    static Place lookup(List<Place> all, String id, String x, String y, String plane) {
        for (Place p : all)
            if (p.id == Integer.parseInt(id.trim()) && p.x == Integer.parseInt(x.trim())
                    && p.y == Integer.parseInt(y.trim()) && p.plane == Integer.parseInt(plane.trim())) return p;
        return null;
    }

    /** Nearest partner on a strictly higher (or lower) plane, at most two planes away. */
    static Place closestAbove(List<Place> from, Place of, boolean higher) {
        Place best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Place p : from) {
            int step = higher ? p.plane - of.plane : of.plane - p.plane;
            if (step < 1 || step > 2) continue;
            int distance = Math.max(Math.abs(p.x - of.x), Math.abs(p.y - of.y));
            if (distance <= PLANE_RADIUS && distance < bestDistance) { bestDistance = distance; best = p; }
        }
        return best;
    }

    // ---------------------------------------------------------------------------------- shared

    /** Emits both directions of a pair (three rows on the descending side for a closed lid). */
    static int emitPair(PrintWriter cand, PrintWriter diag, Place d, Place a, int distance,
            List<Place> ascenders, String source) {
        return emitPair(cand, diag, d, a, distance, ascenders, source, "");
    }

    /**
     * @param requirement the gate on the ENTERING side of the pair (column 16), empty for none.
     *        Leaving a place retail lets you leave; only the way in carries the gate.
     */
    static int emitPair(PrintWriter cand, PrintWriter diag, Place d, Place a, int distance,
            List<Place> ascenders, String source, String requirement) {
        String building = buildingLadder(d, true);
        if (building == null) building = buildingLadder(a, false);
        if (building != null) return refuse(diag, d, a, building);
        WorldObject dObject = placed(d.id, d.x, d.y, d.plane), aObject = placed(a.id, a.x, a.y, a.plane);
        if (dObject == null || aObject == null) return refuse(diag, d, a, "one end is not placed in the map");
        WorldTile dArrival = arrival(aObject), aArrival = arrival(dObject);
        if (dArrival == null) return refuse(diag, d, a, "no free tile beside " + a.id + " @" + a.at());
        if (aArrival == null) return refuse(diag, d, a, "no free tile beside " + d.id + " @" + d.at());
        if (ascenders != null && distance > TIGHT_RADIUS) {
            int others = ascendersInComponent(dArrival, ascenders);
            if (others != 1)
                return refuse(diag, d, a, "arrival component holds " + others + " ascenders and the two ends are "
                        + distance + " tiles apart; only a single-exit interior is strong evidence");
        }
        String dApproach = approachFor(dObject), aApproach = approachFor(aObject);
        if (dApproach == null) return refuse(diag, d, a, "no approach tile for " + d.id + " @" + d.at());
        if (aApproach == null) return refuse(diag, d, a, "no approach tile for " + a.id + " @" + a.at());
        String aOption = a.option(UP);
        String disagreement = disagrees(d.variant > 0 ? d.variant : d.id, d.x, d.y, d.plane,
                d.variant > 0 ? d.variantOption : d.option(DOWN), dArrival);
        if (disagreement == null) disagreement = disagrees(a.id, a.x, a.y, a.plane, aOption, aArrival);
        if (disagreement != null) return refuse(diag, d, a, disagreement);
        int rows = 0;
        if (d.variant > 0) {
            ObjectDefinitions opened = ObjectDefinitions.getObjectDefinitions(d.variant);
            cand.println(row(d.id, d.name, d.x, d.y, d.plane, d.option(OPEN), "OPEN", null, d.variant, -1,
                    dApproach, source));
            cand.println(row(d.variant, d.name, d.x, d.y, d.plane, d.variantOption,
                    kindOf(d.variantOption, d.plane, d.y, dArrival, true), dArrival, -1, d.id, dApproach, source)
                    + gate(requirement));
            rows += 2;
            String close = optionOf(opened, CLOSE);
            if (close != null) {
                cand.println(row(d.variant, d.name, d.x, d.y, d.plane, close, "CLOSE", null, d.id, d.id,
                        dApproach, source));
                rows++;
            }
        } else {
            String dOption = d.option(DOWN);
            cand.println(row(d.id, d.name, d.x, d.y, d.plane, dOption, kindOf(dOption, d.plane, d.y, dArrival, true), dArrival, -1, -1,
                    dApproach, source) + gate(requirement));
            rows++;
        }
        cand.println(row(a.id, a.name, a.x, a.y, a.plane, aOption, kindOf(aOption, a.plane, a.y, aArrival, false), aArrival, -1, -1,
                aApproach, source));
        diag.println("PAIR " + d.id + " " + d.name + " @" + d.at() + " <-> " + a.id + " " + a.name + " @" + a.at()
                + " (" + distance + " tiles apart, " + (rows + 1) + " rows)");
        return rows + 1;
    }

    /** The optional 16th candidate column, or nothing at all when the passage carries no gate. */
    static String gate(String requirement) {
        return requirement == null || requirement.trim().isEmpty() ? "" : "\t" + requirement.trim();
    }

    /** Why the shipped table contradicts this proposed row, or null when it agrees or is silent. */
    static String disagrees(int id, int x, int y, int plane, String option, WorldTile proposed) {
        if (option == null) return null;
        int[] curated = WIRED.get(id + "/" + x + "/" + y + "/" + plane + "/" + option.toLowerCase(Locale.ROOT));
        if (curated == null) return null;
        if (curated[2] == proposed.getPlane()
                && Math.max(Math.abs(curated[0] - proposed.getX()), Math.abs(curated[1] - proposed.getY())) <= AGREE_RADIUS)
            return null;
        return "the shipped table already sends " + id + " @" + x + "," + y + "," + plane + " " + option + " to "
                + curated[0] + "," + curated[1] + "," + curated[2] + ", not to " + proposed.getX() + ","
                + proposed.getY() + "," + proposed.getPlane() + "; the mirror correspondence is what is wrong here";
    }

    static int refuse(PrintWriter diag, Place d, Place a, String why) {
        diag.println("REFUSE pair " + d.id + " " + d.name + " @" + d.at() + " <-> " + a.id + " " + a.name
                + " @" + a.at() + ": " + why);
        return 0;
    }

    /**
     * UP/DOWN only when the movement really is up or down the way the runtime understands it - a
     * plane change, or the y+6400 underground band - because that is exactly what
     * {@code NavigationValidate} re-checks. A passage that crosses to another part of the map at the
     * same plane (the Varrock Museum basement sits at 1759,4962, not underneath the museum) is an
     * ENTER/EXIT however its option is spelled.
     */
    static String kindOf(String option, int plane, int y, WorldTile to, boolean descending) {
        String o = option.toLowerCase(Locale.ROOT);
        boolean named = UP.contains(o) && !o.equals("exit") && !o.equals("leave");
        boolean namedDown = DOWN.contains(o) && !o.equals("enter");
        if (named && (to.getPlane() > plane || to.getY() < y - 3000)) return "UP";
        if (namedDown && (to.getPlane() < plane || to.getY() > y + 3000)) return "DOWN";
        return descending ? "ENTER" : "EXIT";
    }

    static String row(int id, String name, int x, int y, int plane, String option, String kind,
            WorldTile destination, int replace, int mapId, String approach, String source) {
        StringBuilder out = new StringBuilder();
        out.append(id).append('\t').append(name).append('\t').append(x).append('\t').append(y).append('\t')
                .append(plane).append('\t').append(option).append('\t').append(kind).append('\t');
        if (destination == null) out.append("\t\t\t");
        else out.append(destination.getX()).append('\t').append(destination.getY()).append('\t')
                .append(destination.getPlane()).append('\t');
        out.append(replace > 0 ? String.valueOf(replace) : "").append('\t');
        out.append(mapId > 0 ? String.valueOf(mapId) : "").append('\t');
        out.append(approach).append('\t').append(source);
        return out.toString();
    }

    /** The tile the player lands on when arriving beside this object. */
    static WorldTile arrival(WorldObject object) {
        WorldTile routed = bestTile(object, true);
        return routed != null ? routed : bestTile(object, false);
    }

    /**
     * "x\ty" of an explicit approach tile, or "\t" when the ordinary route rule already reaches the
     * object. The search window is deliberately the same -2..+3 box {@code NavigationValidate} uses,
     * so the probe never claims "no approach needed" for a row the validator would then reject.
     */
    static String approachFor(WorldObject object) {
        for (int dx = -2; dx <= 3; dx++)
            for (int dy = -2; dy <= 3; dy++) {
                int tx = object.getX() + dx, ty = object.getY() + dy;
                if (free(object.getPlane(), tx, ty) && reaches(tx, ty, object.getPlane(), object)) return "\t";
            }
        WorldTile tile = bestTile(object, false);
        return tile == null ? null : tile.getX() + "\t" + tile.getY();
    }

    /** Free tile beside the object; {@code routed} demands a zero-length route to it. */
    static WorldTile bestTile(WorldObject object, boolean routed) {
        ObjectDefinitions d = object.getDefinitions();
        if (d == null) return null;
        int w = (object.getRotation() & 1) == 0 ? d.sizeX : d.sizeY;
        int h = (object.getRotation() & 1) == 0 ? d.sizeY : d.sizeX;
        int plane = object.getPlane();
        WorldTile best = null;
        int bestScore = -1;
        for (int dx = -1; dx <= w; dx++)
            for (int dy = -1; dy <= h; dy++) {
                if (dx >= 0 && dx < w && dy >= 0 && dy < h) continue;
                int tx = object.getX() + dx, ty = object.getY() + dy;
                if (!free(plane, tx, ty) || !hasFreeNeighbour(plane, tx, ty)) continue;
                if (routed && !reaches(tx, ty, plane, object)) continue;
                int score = component(plane, tx, ty).size();
                if (score > bestScore) { bestScore = score; best = new WorldTile(tx, ty, plane); }
            }
        return best;
    }

    /** Ascenders standing on or beside the flood-filled component of the arrival tile. */
    static int ascendersInComponent(WorldTile arrival, List<Place> ascenders) {
        Set<Long> component = component(arrival.getPlane(), arrival.getX(), arrival.getY());
        int count = 0;
        for (Place a : ascenders) {
            if (a.plane != arrival.getPlane()) continue;
            boolean touching = false;
            for (int dx = -HALO; dx <= HALO && !touching; dx++)
                for (int dy = -HALO; dy <= HALO && !touching; dy++)
                    if (component.contains(key(a.x + dx, a.y + dy))) touching = true;
            if (touching) count++;
        }
        return count;
    }

    static long key(int x, int y) { return ((long) x << 20) | y; }

    static Set<Long> component(int plane, int x, int y) {
        Set<Long> seen = new HashSet<Long>();
        ArrayDeque<int[]> queue = new ArrayDeque<int[]>();
        queue.add(new int[] { x, y });
        seen.add(key(x, y));
        int[][] steps = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        while (!queue.isEmpty() && seen.size() < FLOOD_CAP) {
            int[] at = queue.poll();
            for (int[] step : steps) {
                int nx = at[0] + step[0], ny = at[1] + step[1];
                if (!seen.contains(key(nx, ny)) && free(plane, nx, ny)) {
                    seen.add(key(nx, ny));
                    queue.add(new int[] { nx, ny });
                }
            }
        }
        return seen;
    }

    static WorldObject placed(int id, int x, int y, int plane) {
        WorldTile t = new WorldTile(x, y, plane);
        Region r = World.getRegion(t.getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) {
            WorldObject o = r.getObjectWithSlot(plane, x & 63, y & 63, slot);
            if (o != null && o.getId() == id) return o;
        }
        return null;
    }

    static boolean free(int plane, int x, int y) {
        World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        return World.isFloorFree(plane, x, y, 1);
    }

    static boolean hasFreeNeighbour(int plane, int x, int y) {
        return free(plane, x + 1, y) || free(plane, x - 1, y) || free(plane, x, y + 1) || free(plane, x, y - 1);
    }

    static boolean reaches(int x, int y, int plane, WorldObject o) {
        int r = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x, y, plane, 1, new ObjectStrategy(o), false);
        return r == 0 && !RouteFinder.lastIsAlternative();
    }
}

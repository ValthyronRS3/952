import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestCatalog;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * Modes:
 *   survey id,x,y,plane ...   object facts, free adjacent tiles with a zero-length route to it, free tiles at the footprint on every plane
 *   validate cand.tsv out.tsv out.properties rejects.txt   validate candidate rows against the 950 cache/map, write the pinned table
 */
public class NavigationValidate {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        if (a[1].equals("survey")) { for (int i = 2; i < a.length; i++) survey(a[i]); return; }
        if (a[1].equals("validate")) { validate(a[2], a[3], a[4], a[5]); return; }
        throw new IllegalArgumentException("mode");
    }
    static WorldObject placed(int id, int x, int y, int plane) {
        WorldTile t = new WorldTile(x, y, plane); Region r = World.getRegion(t.getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) { WorldObject o = r.getObjectWithSlot(plane, x & 63, y & 63, slot); if (o != null && o.getId() == id) return o; }
        return null;
    }
    static boolean free(int plane, int x, int y) { World.getRegion(new WorldTile(x, y, plane).getRegionId(), true); return World.isFloorFree(plane, x, y, 1); }
    /** True if the tile has at least one free cardinal neighbour, i.e. arriving there does not seal the player
     *  into a pocket with no walkable exit (the map may still show the tile itself as a free floor). */
    static boolean hasFreeNeighbour(int plane, int x, int y) {
        return free(plane, x + 1, y) || free(plane, x - 1, y) || free(plane, x, y + 1) || free(plane, x, y - 1);
    }
    static final List<String> UP_OPTIONS = Arrays.asList("climb-up", "climb up", "ascend", "climb");
    static final List<String> DOWN_OPTIONS = Arrays.asList("climb-down", "climb down", "descend", "climb");
    /** A climb object the 950 map places at this exact tile whose option leads back the other way, or null. */
    static String sameTileClimb(int x, int y, int plane, boolean wantUp) {
        Region region = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) {
            WorldObject o = region.getObjectWithSlot(plane, x & 63, y & 63, slot);
            if (o == null) continue;
            ObjectDefinitions d; try { d = o.getDefinitions(); } catch (Throwable unreadable) { continue; }
            if (d == null || d.options == null) continue;
            for (String option : d.options) {
                if (option == null) continue;
                String lower = option.toLowerCase();
                if ((wantUp ? UP_OPTIONS : DOWN_OPTIONS).contains(lower))
                    return (d.name == null ? "object" : d.name) + " " + o.getId() + " \"" + option + "\"";
            }
        }
        return null;
    }
    static boolean reaches(int x, int y, int plane, WorldObject o) {
        int r = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x, y, plane, 1, new ObjectStrategy(o), false);
        return r == 0 && !RouteFinder.lastIsAlternative();
    }
    static String opts(ObjectDefinitions d) { StringBuilder s = new StringBuilder(); if (d.options != null) for (int i = 0; i < d.options.length; i++) { if (i > 0) s.append('|'); s.append(d.options[i] == null ? "" : d.options[i]); } return s.toString(); }
    static void survey(String spec) {
        String[] p = spec.split(","); int id = Integer.parseInt(p[0]), x = Integer.parseInt(p[1]), y = Integer.parseInt(p[2]), plane = Integer.parseInt(p[3]);
        WorldObject o = placed(id, x, y, plane);
        if (o == null) { System.out.println("SURVEY " + spec + " NOT PLACED"); return; }
        ObjectDefinitions d = o.getDefinitions();
        int w = (o.getRotation() & 1) == 0 ? d.sizeX : d.sizeY, h = (o.getRotation() & 1) == 0 ? d.sizeY : d.sizeX;
        StringBuilder adj = new StringBuilder();
        for (int dx = -1; dx <= w; dx++) for (int dy = -1; dy <= h; dy++) {
            int tx = x + dx, ty = y + dy; boolean inside = dx >= 0 && dx < w && dy >= 0 && dy < h;
            boolean f = free(plane, tx, ty); boolean reach = f && reaches(tx, ty, plane, o);
            if (f || inside) adj.append(tx).append(',').append(ty).append(inside ? "[on]" : "").append(f ? "" : "[clipped]").append(reach ? "*" : "").append(' ');
        }
        StringBuilder planes = new StringBuilder();
        for (int pl = 0; pl < 4; pl++) { planes.append("p").append(pl).append(':'); for (int dx = -1; dx <= w; dx++) for (int dy = -1; dy <= h; dy++) if (free(pl, x + dx, y + dy)) planes.append(x + dx).append(',').append(y + dy).append(' '); planes.append(" | "); }
        System.out.println("SURVEY " + spec + " name=" + d.name + " options=" + opts(d) + " type=" + o.getType() + " rot=" + o.getRotation() + " size=" + w + "x" + h + " clip=" + d.clipType
                + "\n   adjacent(free, *=route0 to object): " + adj + "\n   free tiles around footprint per plane: " + planes);
    }
    static final String[] COLS = {"id","name","x","y","plane","option","kind","destX","destY","destPlane","replace","mapId","approachX","approachY","source"};
    /** Optional 16th candidate column: the gate a player must satisfy before the passage moves them. */
    static final String REQUIREMENT = "requirement";
    /** Optional 17th candidate column: the literal word that marks one side of a two-ended crossing. */
    static final String CROSSING = "crossing";
    /**
     * A candidate line held between the per-row checks and the per-crossing checks.
     *
     * <p>{@code crossing} is the optional 17th candidate column and is DELIBERATELY explicit. Two
     * candidate rows for one placement and option are overwhelmingly an ordinary duplicate - a
     * curated row and a rediscovered one - which the duplicate rule settles by keeping the first.
     * Inferring a crossing from multiplicity would turn all 81 of those duplicates into refused
     * crossings, so a crossing has to say that it is one.</p>
     */
    static final class Cand {
        final String line; final Map<String,String> r; final boolean crossing; String why;
        Cand(String line, Map<String,String> r, boolean crossing) { this.line = line; this.r = r; this.crossing = crossing; }
        String placement() { return r.get("id") + "/" + r.get("x") + "/" + r.get("y") + "/" + r.get("plane") + "/" + r.get("option").toLowerCase(); }
        String key() { return crossing ? placement() + "/" + r.get("approachX") + "," + r.get("approachY") : placement(); }
    }
    static void validate(String candPath, String outPath, String propsPath, String rejectPath) throws Exception {
        List<String> lines = Files.readAllLines(Paths.get(candPath), StandardCharsets.UTF_8);
        PrintWriter out = new PrintWriter(outPath, "UTF-8"), rej = new PrintWriter(rejectPath, "UTF-8");
        out.println("# 950 object navigation destinations. Columns: id name type rot x y plane option kind destX destY destPlane replace approachX approachY requirement source");
        out.println("# Every row was validated by NavigationValidate against the read-only 950 cache: definition name/option, map placement at the tile, free destination tile, reachable approach.");
        TreeSet<Integer> pinned = new TreeSet<Integer>(); int kept = 0, rejected = 0;
        Set<String> keys = new HashSet<String>();
        // Pass 1: shape, and the explicit crossing flag.
        List<Cand> cands = new ArrayList<Cand>();
        for (String line : lines) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length < COLS.length) { rej.println("REJECT malformed (" + c.length + " cols): " + line); rejected++; continue; }
            Map<String,String> r = new HashMap<String,String>(); for (int i = 0; i < COLS.length; i++) r.put(COLS[i], c[i].trim());
            r.put(REQUIREMENT, c.length > COLS.length ? c[COLS.length].trim() : "");
            boolean crossing = c.length > COLS.length + 1 && CROSSING.equalsIgnoreCase(c[COLS.length + 1].trim());
            cands.add(new Cand(line, r, crossing));
        }
        // Pass 2: per-row checks.
        for (Cand cand : cands) cand.why = check(cand.r, cand.crossing);
        // Pass 3: per-crossing checks. A crossing is refused WHOLE, so half a crossing never ships.
        Map<String,List<Cand>> groups = new LinkedHashMap<String,List<Cand>>();
        for (Cand cand : cands) {
            if (cand.why != null || !cand.crossing) continue;
            List<Cand> group = groups.get(cand.placement());
            if (group == null) { group = new ArrayList<Cand>(); groups.put(cand.placement(), group); }
            group.add(cand);
        }
        for (Map.Entry<String,List<Cand>> group : groups.entrySet()) {
            String why = crossing(group.getValue());
            if (why != null) for (Cand cand : group.getValue()) cand.why = why;
        }
        for (Cand cand : cands) {
            Map<String,String> r = cand.r;
            if (cand.why != null) { rej.println("REJECT " + cand.why + " :: " + cand.line); rejected++; continue; }
            if (!keys.add(cand.key())) { rej.println("REJECT duplicate key " + cand.key() + " :: " + cand.line); rejected++; continue; }
            out.println(r.get("id") + "\t" + r.get("name") + "\t" + r.get("type") + "\t" + r.get("rot") + "\t" + r.get("x") + "\t" + r.get("y") + "\t" + r.get("plane") + "\t" + r.get("option") + "\t" + r.get("kind")
                    + "\t" + r.get("destX") + "\t" + r.get("destY") + "\t" + r.get("destPlane") + "\t" + r.get("replace") + "\t" + r.get("approachX") + "\t" + r.get("approachY") + "\t" + r.get(REQUIREMENT) + "\t" + r.get("source"));
            pinned.add(Integer.parseInt(r.get("id"))); if (!r.get("replace").isEmpty()) pinned.add(Integer.parseInt(r.get("replace"))); if (!r.get("mapId").isEmpty()) pinned.add(Integer.parseInt(r.get("mapId")));
            kept++;
        }
        out.close();
        PrintWriter props = new PrintWriter(propsPath, "UTF-8");
        props.println("# Stream navigation: SHA-256 of the raw index-16 definition of every object the destination table depends on (object.<id>), of every item a gate reads (item.<id>, index 19), of every quest a gate reads (quest.<catalogue key>, index 2 archive 35), plus the table file itself.");
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        for (int id : pinned) { byte[] raw = Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255); if (raw == null) throw new IllegalStateException("no raw def " + id); props.println("object." + id + "=" + hex(md.digest(raw))); }
        for (int id : REQUIRED_ITEMS) { byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255); if (raw == null) throw new IllegalStateException("no raw item " + id); props.println("item." + id + "=" + hex(md.digest(raw))); }
        for (Map.Entry<Integer,Integer> quest : REQUIRED_QUESTS.entrySet()) { byte[] raw = Cache.STORE.getIndexes()[2].getFile(35, quest.getValue()); if (raw == null) throw new IllegalStateException("no raw quest " + quest.getKey()); props.println("quest." + quest.getKey() + "=" + hex(md.digest(raw))); }
        // Pin the table exactly as Native950ObjectDestinations.tableBytes() reads it: carriage returns dropped,
        // so the CRLF this PrintWriter emits on Windows (and any later line-ending conversion) cannot fail the pin.
        byte[] written = Files.readAllBytes(Paths.get(outPath)); ByteArrayOutputStream noCr = new ByteArrayOutputStream();
        for (byte b : written) if (b != '\r') noCr.write(b);
        props.println("table.sha256=" + hex(md.digest(noCr.toByteArray())));
        props.close(); rej.println("DONE kept=" + kept + " rejected=" + rejected + " pinned=" + pinned.size()); rej.close();
        System.out.println("DONE kept=" + kept + " rejected=" + rejected + " pinned=" + pinned.size());
    }
    /**
     * How far a crossing's bank may sit from the object it crosses. A chasm is not a doorway: the
     * God Wars Dungeon deep chasm has no free tile anywhere around its own footprint, and the two
     * banks sit four tiles away on either side. The bound is the runtime parser's own sanity limit
     * ({@code Native950ObjectDestinations.APPROACH_RADIUS}) so the table can never hold an approach
     * the runtime would then throw out at load time.
     */
    static final int CROSSING_RADIUS = 8;

    /** Minimum separation of the two banks, matching {@code Native950ObjectDestinations.SIDE_SEPARATION}. */
    static final int SIDE_SEPARATION = 3;

    /**
     * The rules that make two rows on one placement a crossing rather than a contradiction. Each is
     * checked against the 950 map, and a failure refuses the WHOLE crossing so half of one is never
     * shipped: exactly two sides, each naming its own bank; the banks far enough apart that "which
     * bank is the player on" is never a coin toss; each side arriving at the other's bank; the
     * object standing between the two banks; and - the check that separates navigation from
     * decoration - no ordinary walking route from one bank to the other.
     */
    static String crossing(List<Cand> group) {
        if (group.size() != 2) return "a crossing needs exactly two sides, found " + group.size();
        Cand a = group.get(0), b = group.get(1);
        if (a.r.get("approachX").isEmpty() || b.r.get("approachX").isEmpty())
            return "both sides of a crossing must name the bank they start from as an approach tile";
        int plane = Integer.parseInt(a.r.get("plane"));
        int ax = Integer.parseInt(a.r.get("approachX")), ay = Integer.parseInt(a.r.get("approachY"));
        int bx = Integer.parseInt(b.r.get("approachX")), by = Integer.parseInt(b.r.get("approachY"));
        int apart = Math.max(Math.abs(ax - bx), Math.abs(ay - by));
        if (apart < SIDE_SEPARATION) return "the two banks of the crossing are only " + apart + " tiles apart";
        if (!arrives(a, bx, by, plane) || !arrives(b, ax, ay, plane))
            return "the two sides of the crossing do not arrive at each other's bank";
        int x = Integer.parseInt(a.r.get("x")), y = Integer.parseInt(a.r.get("y"));
        if (!between(x, ax, bx) || !between(y, ay, by))
            return "the object does not stand between the two banks";
        if (connected(ax, ay, bx, by, plane))
            return "the two banks are joined by ordinary walkable floor, so this object is decoration and not a crossing";
        return null;
    }

    static boolean arrives(Cand c, int x, int y, int plane) {
        return c.r.get("destX").equals(String.valueOf(x)) && c.r.get("destY").equals(String.valueOf(y))
                && c.r.get("destPlane").equals(String.valueOf(plane));
    }

    static boolean between(int value, int one, int other) {
        return value >= Math.min(one, other) && value <= Math.max(one, other);
    }

    /** True when a player can simply walk from one tile to the other without using the object. */
    static boolean connected(int fromX, int fromY, int toX, int toY, int plane) {
        World.getRegion(new WorldTile(fromX, fromY, plane).getRegionId(), true);
        World.getRegion(new WorldTile(toX, toY, plane).getRegionId(), true);
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, fromX, fromY, plane, 1,
                new com.rs.game.route.strategy.FixedTileStrategy(toX, toY), true);
        return steps >= 0 && !RouteFinder.lastIsAlternative();
    }

    static String check(Map<String,String> r) { return check(r, false); }

    static String check(Map<String,String> r, boolean crossing) {
        int id, x, y, plane; try { id = Integer.parseInt(r.get("id")); x = Integer.parseInt(r.get("x")); y = Integer.parseInt(r.get("y")); plane = Integer.parseInt(r.get("plane")); } catch (NumberFormatException e) { return "non-numeric id/tile"; }
        if (plane < 0 || plane > 3) return "object plane out of range";
        ObjectDefinitions d; try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { return "definition unreadable"; }
        if (d == null || d.name == null || "null".equals(d.name)) return "no named definition " + id;
        if (!d.name.equalsIgnoreCase(r.get("name"))) return "name mismatch: cache says " + d.name;
        String option = r.get("option"); int optionIndex = -1;
        if (d.options != null) for (int i = 0; i < d.options.length; i++) if (d.options[i] != null && d.options[i].equalsIgnoreCase(option)) optionIndex = i + 1;
        if (optionIndex < 0) return "option " + option + " absent (cache options: " + opts(d) + ")";
        String kind = r.get("kind");
        if (!Arrays.asList("UP","DOWN","ENTER","EXIT","OPEN","CLOSE").contains(kind)) return "unknown kind " + kind;
        int mapId = r.get("mapId").isEmpty() ? id : Integer.parseInt(r.get("mapId"));
        WorldObject placed = placed(mapId, x, y, plane);
        if (placed == null) return "object " + mapId + " not placed at " + x + "," + y + "," + plane + " in the 950 map";
        if (World.isSpawnedObject(placed)) return "placement is a spawned object";
        r.put("type", String.valueOf(placed.getType())); r.put("rot", String.valueOf(placed.getRotation()));
        if (mapId != id) {
            ObjectDefinitions base = ObjectDefinitions.getObjectDefinitions(mapId);
            if (base.sizeX != d.sizeX || base.sizeY != d.sizeY) return "variant footprint differs from map original";
            // A varbit/varp state: the map holds an option-less base and the client sends the id of
            // the child it transforms into. The row must name one of that base's own transforms.
            if (base.transforms != null) {
                boolean child = false;
                for (int t : base.transforms) if (t == id) child = true;
                if (!child) return "map original " + mapId + " does not transform into " + id;
            }
        }
        if (kind.equals("OPEN") || kind.equals("CLOSE")) {
            int replace; try { replace = Integer.parseInt(r.get("replace")); } catch (NumberFormatException e) { return "OPEN/CLOSE needs a replace id"; }
            ObjectDefinitions rd; try { rd = ObjectDefinitions.getObjectDefinitions(replace); } catch (Throwable t) { return "replace definition unreadable"; }
            if (rd == null || rd.name == null || !rd.name.equalsIgnoreCase(d.name)) return "replace " + replace + " is not the same-named variant";
            if (rd.sizeX != d.sizeX || rd.sizeY != d.sizeY) return "replace footprint differs";
            if (kind.equals("OPEN")) { boolean climb = false; for (String o : rd.options) if (o != null && o.toLowerCase().startsWith("climb")) climb = true; if (!climb) return "opened variant carries no Climb option"; }
            if (kind.equals("CLOSE") && replace != mapId) return "CLOSE must restore the map original";
            if (!r.get("destX").isEmpty() || !r.get("destY").isEmpty() || !r.get("destPlane").isEmpty()) return "OPEN/CLOSE rows carry no destination";
        } else {
            int dx, dy, dp; try { dx = Integer.parseInt(r.get("destX")); dy = Integer.parseInt(r.get("destY")); dp = Integer.parseInt(r.get("destPlane")); } catch (NumberFormatException e) { return "non-numeric destination"; }
            if (dp < 0 || dp > 3) return "destination plane out of range";
            if (!r.get("replace").isEmpty()) return "movement rows carry no replace id";
            if (!free(dp, dx, dy)) return "destination " + dx + "," + dy + "," + dp + " is not a free floor tile";
            if (!hasFreeNeighbour(dp, dx, dy)) return "destination " + dx + "," + dy + "," + dp + " has no free adjacent tile (sealed pocket)";
            if (kind.equals("UP") && !(dp > plane || dy < y - 3000)) return "UP row does not go up";
            if (kind.equals("DOWN") && !(dp < plane || dy > y + 3000)) return "DOWN row does not go down";
            if (dx == x && dy == y && dp == plane) return "destination equals the object tile";
            // A building's own ladder or staircase: the map places the other end of THIS passage at
            // the SAME tile one plane away, and Native950ObjectNavigation's same-tile rule already
            // answers the click correctly. A row that sends such a placement across the underground
            // mirror band instead is a coincidence of geometry - a West Ardougne bedroom ladder
            // wired into the Underground Pass - and it is worse than nothing, because the table is
            // consulted BEFORE the same-tile rule and so replaces correct behaviour with a teleport.
            if (kind.equals("UP") || kind.equals("DOWN")) {
                boolean up = kind.equals("UP");
                int adjacent = plane + (up ? 1 : -1);
                if (adjacent >= 0 && adjacent <= 3 && Math.abs(dy - y) > 3000) {
                    String partner = sameTileClimb(x, y, adjacent, !up);
                    if (partner != null)
                        return "the map places " + partner + " at the same tile on plane " + adjacent
                                + ", so this placement is a building's own ladder that the same-tile rule already answers";
                }
            }
        }
        if (!r.get("approachX").isEmpty()) {
            int ax = Integer.parseInt(r.get("approachX")), ay = Integer.parseInt(r.get("approachY"));
            if (!free(plane, ax, ay)) return "approach " + ax + "," + ay + " is not free";
            if (crossing) {
                // A bank, not a doorstep: the object it crosses may be several tiles wide and have no
                // free tile of its own. The crossing rules in crossing() carry the real evidence.
                if (Math.abs(ax - x) > CROSSING_RADIUS || Math.abs(ay - y) > CROSSING_RADIUS)
                    return "crossing bank " + ax + "," + ay + " is more than " + CROSSING_RADIUS + " tiles from the object";
            } else {
                // Beside the FOOTPRINT, not beside the origin corner: a five-tile cave mouth has no free
                // tile within two of its corner, and the runtime's cacheless bound is a wider sanity limit.
                int w = (placed.getRotation() & 1) == 0 ? d.sizeX : d.sizeY, h = (placed.getRotation() & 1) == 0 ? d.sizeY : d.sizeX;
                if (ax < x - 2 || ax > x + w + 1 || ay < y - 2 || ay > y + h + 1) return "approach not beside the object";
            }
        } else if (crossing) {
            return "both sides of a crossing must name the bank they start from as an approach tile";
        } else {
            boolean any = false;
            for (int ddx = -2; ddx <= 3 && !any; ddx++) for (int ddy = -2; ddy <= 3 && !any; ddy++) { int tx = x + ddx, ty = y + ddy; if (free(plane, tx, ty) && reaches(tx, ty, plane, placed)) any = true; }
            if (!any) return "no free tile within 2 reaches the object (needs an explicit approach)";
        }
        return requirement(r.get(REQUIREMENT));
    }
    /** Item ids named by an accepted requirement, pinned alongside the object definitions. */
    static final TreeSet<Integer> REQUIRED_ITEMS = new TreeSet<Integer>();

    /** Quest catalogue key -&gt; quest definition id for every accepted quest gate, pinned the same way. */
    static final TreeMap<Integer,Integer> REQUIRED_QUESTS = new TreeMap<Integer,Integer>();

    /** Syntax of the gate column, so an unevaluable gate can never reach the runtime. */
    static String requirement(String text) {
        if (text == null || text.isEmpty()) return null;
        for (String term : text.split("\\+")) {
            String[] p = term.trim().split(":");
            if (p.length != 3) return "requirement term '" + term + "' is not <kind>:<name>:<value>";
            if (p[0].equalsIgnoreCase("skill") || p[0].equalsIgnoreCase("boostedskill")) {
                Integer skill = Skills.NAME_TO_ID.get(p[1].toLowerCase());
                if (skill == null) return "unknown skill '" + p[1] + "' in requirement";
                int level; try { level = Integer.parseInt(p[2]); } catch (NumberFormatException e) { return "non-numeric level in requirement '" + term + "'"; }
                if (level < 1 || level > Skills.getLevelCap(skill)) return "level " + level + " outside 1.." + Skills.getLevelCap(skill) + " for " + p[1];
            } else if (p[0].equalsIgnoreCase("item")) {
                int id, count;
                try { id = Integer.parseInt(p[1]); count = Integer.parseInt(p[2]); } catch (NumberFormatException e) { return "non-numeric item requirement '" + term + "'"; }
                if (count < 1 || count > 1000) return "item count " + count + " outside 1..1000";
                ItemDefinitions d; try { d = ItemDefinitions.getItemDefinitions(id); } catch (Throwable t) { d = null; }
                if (d == null || d.getName() == null || "null".equalsIgnoreCase(d.getName())) return "no named item definition " + id;
                REQUIRED_ITEMS.add(id);
            } else if (p[0].equalsIgnoreCase("quest")) {
                int key, state;
                try { key = Integer.parseInt(p[1]); state = Integer.parseInt(p[2]); } catch (NumberFormatException e) { return "non-numeric quest requirement '" + term + "'"; }
                if (state < 1 || state > 2) return "quest state " + state + " is not 1 (started) or 2 (complete)";
                Native950QuestCatalog.Quest quest;
                try { quest = Native950QuestCatalog.get(key); } catch (Throwable t) { return "quest catalogue unreadable: " + t; }
                if (quest == null) return "no quest with catalogue key " + key + " in the 950 quest enum 2252";
                REQUIRED_QUESTS.put(key, quest.id);
            } else {
                return "requirement kind '" + p[0] + "' cannot be evaluated by the native gates (only skill:, boostedskill:, item: and quest: are wired)";
            }
        }
        return null;
    }
    static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte v : b) s.append(String.format("%02x", v & 255)); return s.toString(); }
}

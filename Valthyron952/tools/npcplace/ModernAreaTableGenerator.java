import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Generates {@code resources/native950/modern-area-npcs-950.tsv} and its SHA-256 pin file from the
 * four phase-1 harvest TSVs, applying the phase-2 decisions. Every name and hash is read out of the
 * installed 950 cache rather than copied from the harvest, so the shipped table cannot disagree
 * with the cache it is pinned against.
 *
 * <p>Decisions encoded here, each argued in {@code temp/skills4/npcpass/PHASE2-RESULT.md}:</p>
 * <ol>
 *   <li>dedupe on {@code (npcId, x, y, plane)} across all four files;</li>
 *   <li>the twenty Anachronia varbit shells are replaced by the transform child the shell's own
 *       wiki name identifies - the shells cannot be created at all
 *       ({@code NPC.createNative950Diagnostic} refuses a transform);</li>
 *   <li>one of the five mutually exclusive City of Um fallen heroes is kept (the lowest cache id);</li>
 *   <li>no tile is shifted: every row stands on the tile the wiki published.</li>
 * </ol>
 *
 * <p>Usage: {@code ModernAreaTableGenerator <cache> <out.tsv> <out.properties> <harvest.tsv...>}
 */
public final class ModernAreaTableGenerator {

    /** Varbit shell -> the transform child named by the shell row's own wiki name. */
    private static final int[][] SHELL_TO_CHILD = {
        {26426, 26427}, {26428, 26429}, {26398, 26399}, {26400, 26402},
        {26418, 26419}, {26420, 26421}, {26422, 26423}, {26424, 26425},
        {26407, 26408}, {26411, 26412}, {26413, 26414}, {26416, 26417},
        {26728, 26743},
        {13109, 13119}, {13121, 13130}, {13122, 13131}, {13133, 13142},
        {13134, 13143}, {13145, 13154}, {13146, 13155},
    };

    /** The five While Guthix Sleeps heroes that share tile 1161,1845,1; only the first is placed. */
    private static final int[] FALLEN_HEROES = {30318, 30319, 30320, 30321, 30322};

    /**
     * One character, two published pins. Dropping the second is not a dedupe on the schema key -
     * these differ by tile - it is a decision that retail shows one of them, with the reason.
     * Ordinary crowd ids (Menaphite guard, citizen, worker, the ferryman's five stations, the
     * jadinkos) legitimately repeat and are NOT listed here.
     */
    private static final Object[][] SUPERSEDED = {
        // anachronia-report.md section 8: both flagged `ambiguous` by the harvest for exactly this
        // reason - "which of two published locations is live", not "which id".
        {26404, 5426, 2339, 0, "Giles tutorial form; the persistent base-camp Giles 26406 stands 38 tiles east"},
        // NPCSPAWNS3 anachronia: Laniakea's Swamp Fortress pin (26558 @5668,2138) is no longer superseded - her
        // RS3 wiki page says she "may be found both at Anachronia base camp or in the ruins in south-east
        // Anachronia" and the Slayer cape teleports to the second, so both pins are placed.
        // NPCSPAWNS3 anachronia: the Farmers' Market buyer shell 26728 (varbit 45487, 14 rotating buyers). The
        // wiki pins all fourteen buyers on this one tile; Native950Pof places the three real buyer shells
        // 26727-26729 at 5199-5201,2371 and drives their varbits per player, so a permanent Steven 26743 here
        // was a fourth, never-rotating buyer.
        {26728, 5201, 2372, 0, "Farmers' Market rotating buyer shell; Native950Pof places the three buyer shells 26727-26729"},
        // The same id pinned a second time by a page that is not the character's own. Each
        // character's own page publishes exactly one pin, which is the row that is kept.
        {24552, 3214, 2668, 0, "Meena pinned by [[Money making guide/Buying feathers]]; her own page pins 3214,2664"},
        {24609, 3086, 2696, 0, "the musician pinned by [[On Carpet's Wings]]; his own page pins 3088,2694"},
    };

    /**
     * NPCSPAWNS3 anachronia: rows the phase-1 harvest missed, from the current RS3 wiki (29 Sep 2026), each tile
     * already moved into the real frame (real = wiki + (1536,-1920)). {id, x, y, plane, wander, wiki source}.
     */
    private static final Object[][] ADDED = {
        // [[Ruby harvest]] LocLine "Anachronia" (west of the base camp): 13 pins, infobox id 5085.
        {5085, 5278, 2365, 0, 2, "Ruby harvest"}, {5085, 5284, 2353, 0, 2, "Ruby harvest"},
        {5085, 5291, 2343, 0, 2, "Ruby harvest"}, {5085, 5314, 2397, 0, 2, "Ruby harvest"},
        {5085, 5318, 2409, 0, 2, "Ruby harvest"}, {5085, 5319, 2383, 0, 2, "Ruby harvest"},
        {5085, 5328, 2318, 0, 2, "Ruby harvest"}, {5085, 5329, 2336, 0, 2, "Ruby harvest"},
        {5085, 5330, 2345, 0, 2, "Ruby harvest"}, {5085, 5345, 2314, 0, 2, "Ruby harvest"},
        {5085, 5345, 2327, 0, 2, "Ruby harvest"}, {5085, 5351, 2348, 0, 2, "Ruby harvest"},
        {5085, 5358, 2333, 0, 2, "Ruby harvest"},
        // [[Goob]] version 1 (Anachronia cactus patch): map1 npcid 5156 at wiki 3936,4479.
        {5156, 5472, 2559, 0, 0, "Goob"},
        // [[Tool leprechaun]] pin beside the northern Anachronia cactus patch: npcid 7564 at wiki 3937,4477.
        {7564, 5473, 2557, 0, 0, "Tool leprechaun"},
        // [[Liara]] version 2 (heists, 24 Nov 2025): outside the Asuran Arsenal vault at the Swamp Fortress,
        // npcid 17489 at wiki 4162,4043; the heist storage 134615 and entrance 84171 stand beside it in this cache.
        {17489, 5698, 2123, 0, 0, "Liara"},
    };

    /** NPCSPAWNS menaphos-sophanem: Menaphos townsfolk placed with wander radius 2 instead of 0. */
    private static final java.util.Set<String> CROWD = new java.util.HashSet<String>(
            java.util.Arrays.asList("Menaphite citizen", "Menaphite worker"));

    static final class Row {
        String area, wikiName, cacheName, note;
        int npcId, x, y, plane, wander, shell = -1;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Map<Integer, Integer> child = new TreeMap<Integer, Integer>();
        for (int[] pair : SHELL_TO_CHILD) child.put(pair[0], pair[1]);

        List<Row> rows = new ArrayList<Row>();
        Set<String> seen = new LinkedHashSet<String>();
        int read = 0, deduped = 0, heroesDropped = 0, shellsMapped = 0, postMapDuplicates = 0;
        List<String> supersededRows = new ArrayList<String>();
        for (int file = 3; file < args.length; file++) {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[file]), "UTF-8"));
            for (String line; (line = in.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                if (cell.length != 12 || "area".equals(cell[0])) continue;
                read++;
                Row row = new Row();
                row.area = cell[0]; row.npcId = Integer.parseInt(cell[1]); row.wikiName = cell[3];
                row.x = Integer.parseInt(cell[4]); row.y = Integer.parseInt(cell[5]);
                row.plane = Integer.parseInt(cell[6]); row.wander = Integer.parseInt(cell[7]);
                // 1. dedupe on the harvested identity, before any substitution.
                if (!seen.add(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane)) { deduped++; continue; }
                // 2. mutually exclusive heroes: keep the lowest cache id only.
                if (contains(FALLEN_HEROES, row.npcId) && row.npcId != FALLEN_HEROES[0]) { heroesDropped++; continue; }
                // 2b. one character, two published pins.
                String reason = superseded(row.npcId, row.x, row.y, row.plane);
                if (reason != null) { supersededRows.add(row.npcId + " @" + row.x + "," + row.y + "," + row.plane + ": " + reason); continue; }
                // 3. varbit shell -> transform child.
                Integer target = child.get(Integer.valueOf(row.npcId));
                if (target != null) { row.shell = row.npcId; row.npcId = target.intValue(); shellsMapped++; }
                rows.add(row);
            }
            in.close();
        }
        // NPCSPAWNS3 anachronia: 3b. rows the harvest missed (see ADDED).
        for (Object[] add : ADDED) {
            Row row = new Row();
            row.area = "anachronia"; row.npcId = ((Integer) add[0]).intValue(); row.wikiName = (String) add[5];
            row.x = ((Integer) add[1]).intValue(); row.y = ((Integer) add[2]).intValue();
            row.plane = ((Integer) add[3]).intValue(); row.wander = ((Integer) add[4]).intValue();
            rows.add(row);
        }
        // 4. the substitution can only collide with an existing row if the child was also harvested
        //    at the same tile; re-check rather than assume.
        Set<String> finalKeys = new LinkedHashSet<String>();
        List<Row> kept = new ArrayList<Row>();
        for (Row row : rows) {
            if (!finalKeys.add(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane)) {
                postMapDuplicates++;
                System.out.println("POST-MAP DUPLICATE " + row.npcId + " @" + row.x + "," + row.y + "," + row.plane);
                continue;
            }
            kept.add(row);
        }
        rows = kept;

        // 5. every id must be a concrete 950 definition the authored channel can create.
        Map<Integer, String> names = new TreeMap<Integer, String>();
        Map<Integer, String> pins = new TreeMap<Integer, String>();
        for (Row row : rows) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(row.npcId >>> 7, row.npcId & 127);
            if (raw == null) throw new IllegalStateException("NPC " + row.npcId + " is absent from index 18");
            NPCDefinitions def = NPCDefinitions.decodeStrict947(row.npcId, raw, null);
            if (def.transformTo != null) throw new IllegalStateException("NPC " + row.npcId + " is a transform base");
            if (def.name == null || def.name.trim().isEmpty()) throw new IllegalStateException("NPC " + row.npcId + " has no name");
            if (def.models == null || def.models.length == 0) throw new IllegalStateException("NPC " + row.npcId + " has no model");
            if (def.name.indexOf('\t') >= 0) throw new IllegalStateException("NPC name carries a tab: " + row.npcId);
            row.cacheName = def.name;
            names.put(Integer.valueOf(row.npcId), def.name);
            pins.put(Integer.valueOf(row.npcId), sha256(raw));
        }

        Map<String, List<Row>> byArea = new LinkedHashMap<String, List<Row>>();
        for (String area : new String[] {"um", "anachronia", "menaphos", "digsites"})
            byArea.put(area, new ArrayList<Row>());
        for (Row row : rows) byArea.get(row.area).add(row);

        // A one-byte line terminator, not println: the file must come out byte-identical whatever
        // platform regenerates it, and every sibling table under resources/native950 is LF.
        Lines tsv = new Lines(args[1]);
        header(tsv, rows.size(), names.size(), read, deduped, heroesDropped, shellsMapped, postMapDuplicates,
                supersededRows);
        for (Map.Entry<String, List<Row>> area : byArea.entrySet()) {
            tsv.println("# --- " + area.getKey() + ": " + area.getValue().size() + " rows ---");
            for (Row row : area.getValue()) {
                // NPCSPAWNS menaphos-sophanem: the Menaphos street crowd mills about in retail; the
                // wiki publishes one pin each and no radius, so they get the smallest useful one.
                if ("menaphos".equals(row.area) && row.wander == 0 && CROWD.contains(row.cacheName)) row.wander = 2;
                tsv.println(row.npcId + "\t" + row.x + "\t" + row.y + "\t" + row.plane + "\t" + row.wander
                        + "\t" + row.cacheName + "\t" + row.area);
            }
        }
        tsv.close();

        Lines properties = new Lines(args[2]);
        properties.println("# SHA-256 of the raw index-18 file of every NPC identity the modern-area");
        properties.println("# placement table names, generated by tools/npcplace/ModernAreaTableGenerator.java");
        properties.println("# against the installed 950 cache. Verified at load; a changed definition");
        properties.println("# refuses the row rather than spawning a different creature.");
        properties.println("revision=950");
        for (Map.Entry<Integer, String> pin : pins.entrySet())
            properties.println("npc." + pin.getKey() + "=" + pin.getValue());
        properties.close();

        for (String line : supersededRows) System.out.println("SUPERSEDED " + line);
        System.out.println("read=" + read + " deduped=" + deduped + " heroesDropped=" + heroesDropped
                + " superseded=" + supersededRows.size()
                + " shellsMapped=" + shellsMapped + " postMapDuplicates=" + postMapDuplicates
                + " rows=" + rows.size() + " ids=" + names.size());
        for (Map.Entry<String, List<Row>> area : byArea.entrySet())
            System.out.println("  " + area.getKey() + "=" + area.getValue().size());
    }

    /** A writer whose {@code println} is always a single LF, on every platform. */
    static final class Lines {
        private final PrintWriter out;
        Lines(String path) throws Exception {
            out = new PrintWriter(new OutputStreamWriter(new java.io.FileOutputStream(path), "UTF-8"));
        }
        void println(String line) { out.print(line); out.print((char) 10); }
        void close() { out.close(); }
    }

    private static void header(Lines out, int rows, int ids, int read, int deduped,
            int heroes, int shells, int postMap, List<String> superseded) {
        out.println("# Modern-area authored NPC population for revision 950 (Menaphos, Anachronia,");
        out.println("# the City of Um and the Archaeology dig sites).");
        out.println("# npcId\tx\ty\tplane\twanderRadius\tcacheName\tarea");
        out.println("#");
        out.println("# GENERATED - edit tools/npcplace/ModernAreaTableGenerator.java and re-run, do not hand-edit.");
        out.println("# Source: the four phase-1 harvest TSVs in temp/skills4/npcpass/, whose coordinates come");
        out.println("# verbatim from RuneScape Wiki {{NPC map}} / {{LocLine}} / {{Map}} / {{Maplink}} pins. See");
        out.println("# temp/skills4/npcpass/<area>-report.md for the per-area provenance and");
        out.println("# temp/skills4/npcpass/PHASE2-RESULT.md for every decision made here.");
        out.println("#");
        out.println("# Anachronia coordinates carry the frame transform real = wiki + (1536,-1920), applied");
        out.println("# once in phase 1 and NOT re-applied here.");
        out.println("#");
        out.println("# " + read + " harvested rows -> " + rows + " placed rows over " + ids + " distinct ids:");
        out.println("#   -" + deduped + " duplicate (npcId,x,y,plane) across the anachronia/digsites files");
        out.println("#   -" + heroes + " mutually exclusive City of Um fallen heroes (one per world in retail)");
        out.println("#   -" + superseded.size() + " second pins of a character retail shows once:");
        for (String line : superseded) out.println("#       " + line);
        out.println("#   -" + postMap + " duplicates created by the varbit-shell substitution");
        out.println("#   +" + ADDED.length + " Anachronia rows the harvest missed (NPCSPAWNS3 anachronia, 29 Sep 2026: Ruby harvest,");
        out.println("#     Goob, the cactus-patch Tool leprechaun, Liara at the Asuran Arsenal heist)");
        out.println("#   " + shells + " rows re-pointed from an Anachronia varbit shell to its transform child,");
        out.println("#     because a transform base cannot be created at all (NPC.createNative950Diagnostic).");
        out.println("#");
        out.println("# No tile is shifted. Where the 950 clip map reports the wiki's tile blocked the NPC still");
        out.println("# stands on it, exactly as the wiki draws it; PHASE2-RESULT.md lists all of them.");
        out.println("# wanderRadius is the phase-1 authoring choice, not wiki data (0 fixed, 2 creature spawn");
        out.println("# points, 8 Big Game Hunter arena centres); addAuthoredNpc rejects anything above 8.");
        out.println("# Menaphite citizens and workers wander 2 (NPCSPAWNS pass, 29 Sep 2026: retail crowd).");
        out.println("# Every id is SHA-256 pinned in modern-area-npcs-950.properties and its cacheName is");
        out.println("# re-checked against the live definition at load.");
    }

    /** The reason this exact row is superseded by another row for the same character, or null. */
    private static String superseded(int npcId, int x, int y, int plane) {
        for (Object[] row : SUPERSEDED)
            if (((Integer) row[0]).intValue() == npcId && ((Integer) row[1]).intValue() == x
                    && ((Integer) row[2]).intValue() == y && ((Integer) row[3]).intValue() == plane)
                return (String) row[4];
        return null;
    }

    private static boolean contains(int[] values, int value) {
        for (int candidate : values) if (candidate == value) return true;
        return false;
    }

    static String sha256(byte[] data) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", v & 255));
        return hex.toString();
    }
}

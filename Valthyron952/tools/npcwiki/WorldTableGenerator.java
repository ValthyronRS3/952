import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950MeleeReach;
import com.rs.utils.Utils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Generates the round-2 countryside NPC tables - one {@code <area>-npcs-950.tsv} plus its SHA-256
 * {@code .properties} pin file per area, in exactly the format {@link com.rs.game.player.client.Native950Cities}
 * already loads - from the curated wiki pin harvest.
 *
 * <p>The harvest (built by {@code temp/.../npcwiki/harvest.py} from the RS3 wiki
 * {@code coordinates} bucket) supplies <b>tiles</b> and the wiki's own name for each pin. Every
 * <b>identity</b> fact in the shipped table is read back out of the installed 950 cache here, the
 * same discipline {@code tools/npcplace/LumbridgeTableGenerator.java} used: a row whose definition
 * is absent, strict-decode-failing, transforming, nameless, model-less, wrongly sized, or whose
 * cache name no longer matches the wiki name is refused and reported, never written.</p>
 *
 * <p>Tile rules, following the same generator:</p>
 * <ul>
 *   <li>a tile is never shifted - a blocked tile keeps the wiki's coordinate and is counted;</li>
 *   <li>a tile whose map square is absent from the cache is refused: nothing can ever load there;</li>
 *   <li>a tile whose region decodes no collision map is refused for the same reason;</li>
 *   <li>a tile already carrying a row of a shipped overlay table is refused, so the new tables
 *       only ever add to the world;</li>
 *   <li>a tile the City of Um population already stands a creature on is refused for the same
 *       reason: {@code necromancy-spawns-950.tsv} is an authored table like the overlays, it
 *       just does not use the {@code -npcs-950.tsv} name the scan above looks for;</li>
 *   <li>an (id, tile) any <em>other</em> authored owner already places is refused - the quest,
 *       transport, clue, tutorial, guild and modern-area tables that answer through
 *       {@link com.rs.game.player.client.Native950AuthoredSources}. Neither channel dedupes
 *       against the other, so a shared row is a second copy of the same creature standing on
 *       the same tile, and for the Warriors' Guild cyclopes it would also be a copy with this
 *       generator's wander radius instead of the guild's authored combat profile;</li>
 *   <li>a tile inside {@link #WIKI_FRAME_ANACHRONIA} is refused: the wiki draws Anachronia and
 *       the Herblore Habitat in a frame this cache does not use, and the pins declare the
 *       ordinary surface map id, so no per-map-id test can see it. See the constant;</li>
 *   <li>duplicate (npcId, x, y, plane) rows are dropped.</li>
 * </ul>
 *
 * <p>{@code wanderRadius} is 5 for a definition with an Attack option and 0 otherwise - the same
 * data-driven rule the city tables were built with. The wiki publishes pins, never wander radii.</p>
 *
 * <p>Usage: {@code WorldTableGenerator <cache> <harvest.tsv> <resourcesDir> <report.txt>}
 */
public final class WorldTableGenerator {

    /**
     * {@code minX, maxX, minY, maxY} of the rectangle the RuneScape Wiki draws Anachronia and the
     * Herblore Habitat in, which is <b>not</b> the frame this cache uses.
     *
     * <p>{@code tools/npcplace/ModernAreaTableGenerator.java} recorded the offset years ago -
     * {@code real = wiki + (1536,-1920)} - and {@code Native950ModernAreas} ships 285 Anachronia
     * rows in the real frame, x 5199..5727, y 2096..2550. Shifting that box back into the wiki
     * frame and rounding it out to whole map squares gives the rectangle below.
     *
     * <p>The map-id frame test cannot catch this: these pins declare map id 28, the ordinary
     * surface map, which scores 73% over its 7,904 object pins as a whole. Measured on the 199
     * {@code Object ID} pins inside this rectangle alone, the raw wiki coordinates hit the right
     * object in the decoded 950 landscape 27.6% of the time and the same pins shifted by
     * {@code (+1536,-1920)} hit 66.3%, against 82.8% for the pins the wiki already publishes in
     * the real frame - so the cache's own scenery says the offset is real
     * ({@code tools/npcwiki/AnachroniaFrameProbe}, recorded in the report).
     *
     * <p>The rows are refused rather than shifted: a shift is a second guess on top of the first,
     * and {@code Native950ModernAreas} already places this content in the right frame.
     */
    static final int[] WIKI_FRAME_ANACHRONIA = {3648, 4223, 3968, 4543};

    static final class Row {
        String area, wikiName, cacheName, page, mapid;
        int npcId, x, y, plane, wander, size;
        boolean blocked;
        int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 4)
            throw new IllegalArgumentException(
                    "Usage: WorldTableGenerator <cache> <harvest.tsv> <resourcesDir> <report.txt>");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        File resources = new File(args[2]);

        // Tiles the shipped overlay tables already own. A new row never lands on one.
        Set<Long> claimed = new java.util.HashSet<Long>();
        int claimedRows = 0;
        for (File file : resources.listFiles()) {
            String name = file.getName();
            if (!name.endsWith("-npcs-950.tsv") || name.startsWith("world-")) continue;
            if (name.equals("melee-training-npcs-950.tsv") || name.equals("npc-transcripts-950.tsv")
                    || name.equals("necromancy-npc-combat-950.tsv")) continue;
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            for (String line; (line = in.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                if (c.length < 7 || !c[0].matches("\\d+")) continue;
                claimed.add(tileKey(Integer.parseInt(c[1]), Integer.parseInt(c[2]), Integer.parseInt(c[3])));
                claimedRows++;
            }
            in.close();
        }
        // The City of Um table is an authored population too; it is only missed by the scan above
        // because it is called necromancy-spawns-950.tsv rather than *-npcs-950.tsv.
        File necromancy = new File(resources, "necromancy-spawns-950.tsv");
        if (necromancy.isFile()) {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(necromancy), "UTF-8"));
            for (String line; (line = in.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                if (c.length < 6 || !c[0].matches("\\d+")) continue;
                claimed.add(tileKey(Integer.parseInt(c[1]), Integer.parseInt(c[2]), Integer.parseInt(c[3])));
                claimedRows++;
            }
            in.close();
        }
        System.out.println("shipped overlay rows read: " + claimedRows
                + " over " + claimed.size() + " distinct tiles");

        List<Row> raw = new ArrayList<Row>();
        Set<String> seen = new LinkedHashSet<String>();
        int read = 0, deduped = 0;
        BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[1]), "UTF-8"));
        for (String line; (line = in.readLine()) != null; ) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] c = line.split("\t", -1);
            if (c.length != 9) throw new IllegalStateException("Bad harvest row (" + c.length + " cols): " + line);
            read++;
            Row row = new Row();
            row.area = c[0];
            row.npcId = Integer.parseInt(c[1]);
            row.x = Integer.parseInt(c[2]);
            row.y = Integer.parseInt(c[3]);
            row.plane = Integer.parseInt(c[4]);
            row.wikiName = c[5];
            row.cacheName = c[6];
            row.page = c[7];
            row.mapid = c[8];
            if (!seen.add(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane)) { deduped++; continue; }
            raw.add(row);
        }
        in.close();

        List<String> refusals = new ArrayList<String>();
        Map<String, Integer> refusalCounts = new TreeMap<String, Integer>();
        Map<Integer, String> pins = new TreeMap<Integer, String>();
        Map<Integer, String> names = new TreeMap<Integer, String>();
        List<Row> kept = new ArrayList<Row>();
        int blockedCount = 0;

        for (Row row : raw) {
            String refusal = identity(row, names, pins);
            if (refusal == null) refusal = tile(row);
            if (refusal == null && claimed.contains(tileKey(row.x, row.y, row.plane)))
                refusal = "tile already carries a shipped overlay row";
            // Every authored owner EXCEPT Native950Cities itself. Neither channel dedupes against
            // the other, so a shared (id, tile) is a second copy of the same creature on the
            // same tile.
            if (refusal == null
                    && com.rs.game.player.client.Native950AuthoredSources
                            .isForeignAuthoredRow(row.npcId, row.x, row.y, row.plane))
                refusal = "another authored owner already places this creature on this tile";
            if (refusal != null) {
                refusals.add(refusal + ": " + row.npcId + " " + row.wikiName + " @" + row.x + ","
                        + row.y + "," + row.plane + " [[" + row.page + "]]");
                Integer count = refusalCounts.get(refusal);
                refusalCounts.put(refusal, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
                continue;
            }
            if (row.blocked) blockedCount++;
            kept.add(row);
        }

        // Ids only survive in the pin file if a kept row still names them.
        Set<Integer> placedIds = new TreeSet<Integer>();
        for (Row row : kept) placedIds.add(Integer.valueOf(row.npcId));
        pins.keySet().retainAll(placedIds);

        Map<String, List<Row>> byArea = new LinkedHashMap<String, List<Row>>();
        for (Row row : kept) {
            List<Row> list = byArea.get(row.area);
            if (list == null) byArea.put(row.area, list = new ArrayList<Row>());
            list.add(row);
        }
        List<String> areas = new ArrayList<String>(byArea.keySet());
        Collections.sort(areas);

        for (String area : areas) {
            List<Row> rows = byArea.get(area);
            Set<Integer> ids = new TreeSet<Integer>();
            Set<Integer> regions = new TreeSet<Integer>();
            int areaBlocked = 0, minX = Integer.MAX_VALUE, maxX = 0, minY = Integer.MAX_VALUE, maxY = 0;
            Map<String, Integer> pages = new TreeMap<String, Integer>();
            for (Row row : rows) {
                ids.add(Integer.valueOf(row.npcId));
                regions.add(Integer.valueOf(row.regionId()));
                if (row.blocked) areaBlocked++;
                minX = Math.min(minX, row.x); maxX = Math.max(maxX, row.x);
                minY = Math.min(minY, row.y); maxY = Math.max(maxY, row.y);
                Integer count = pages.get(row.page);
                pages.put(row.page, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
            }
            Lines tsv = new Lines(new File(resources, area + "-npcs-950.tsv").getPath());
            tsv.println("# " + area + ": wiki-overlay NPC population for revision 950, harvested from the");
            tsv.println("# RuneScape Wiki 'coordinates' bucket (NPC map pins) for the part of the world the");
            tsv.println("# city and dungeon overlay tables do not cover.");
            tsv.println("# npcId\tx\ty\tplane\twanderRadius\tcacheName\tarea");
            tsv.println("#");
            tsv.println("# GENERATED - edit tools/npcwiki/WorldTableGenerator.java (and the harvest that feeds");
            tsv.println("# it) and re-run; do not hand-edit.");
            tsv.println("#");
            tsv.println("# The area name is DERIVED from the tile, not asserted: world-<x>>9>-<y>>9>, a");
            tsv.println("# 512x512-tile block (8x8 map squares). It exists only to split the harvest into");
            tsv.println("# table files; no runtime behaviour depends on which file a row lives in.");
            if ("world-scattered".equals(area))
                tsv.println("# This file is the collection of every block that held fewer than twenty"
                        + " rows, so the world does not ship dozens of one-row tables.");
            else
                tsv.println("# This block spans x " + (Integer.parseInt(area.split("-")[1]) << 9) + ".."
                        + ((Integer.parseInt(area.split("-")[1]) << 9) + 511) + ", y "
                        + (Integer.parseInt(area.split("-")[2]) << 9) + ".."
                        + ((Integer.parseInt(area.split("-")[2]) << 9) + 511) + ".");
            tsv.println("#");
            tsv.println("# TILES come from the wiki pins and are never shifted. IDENTITY comes from the wiki");
            tsv.println("# INFOBOX (the pin id is kept only when the page's own infobox still publishes it),");
            tsv.println("# and is then re-read from the installed 950 cache: the name below IS the decoded");
            tsv.println("# definition's name and the .properties file pins its raw bytes.");
            tsv.println("#");
            tsv.println("# wanderRadius is 5 for a definition with an Attack option and 0 otherwise - the");
            tsv.println("# same data-driven rule the city tables use. The wiki publishes pins, not radii.");
            tsv.println("#");
            tsv.println("# " + rows.size() + " rows over " + ids.size() + " distinct ids and "
                    + regions.size() + " regions; " + areaBlocked + " stand on a blocked tile (kept");
            tsv.println("# unshifted, exactly as the city tables do). Bounding box x " + minX + ".." + maxX
                    + ", y " + minY + ".." + maxY + ".");
            tsv.println("# Wiki pages this block draws from, most pins first:");
            List<Map.Entry<String, Integer>> top = new ArrayList<Map.Entry<String, Integer>>(pages.entrySet());
            Collections.sort(top, new java.util.Comparator<Map.Entry<String, Integer>>() {
                public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
                    int order = b.getValue().compareTo(a.getValue());
                    return order != 0 ? order : a.getKey().compareTo(b.getKey());
                }
            });
            StringBuilder line = new StringBuilder("#   ");
            for (int i = 0; i < top.size() && i < 10; i++) {
                if (line.length() > 4) line.append("; ");
                line.append("[[").append(top.get(i).getKey()).append("]] x").append(top.get(i).getValue());
                if (line.length() > 96) { tsv.println(line.toString()); line = new StringBuilder("#   "); }
            }
            if (line.length() > 4) tsv.println(line.toString());
            for (Row row : rows)
                tsv.println(row.npcId + "\t" + row.x + "\t" + row.y + "\t" + row.plane + "\t"
                        + row.wander + "\t" + row.cacheName + "\t" + row.area);
            tsv.close();

            Lines props = new Lines(new File(resources, area + "-npcs-950.properties").getPath());
            props.println("# SHA-256 of the raw index-18 file of every NPC identity the " + area);
            props.println("# table places, generated by tools/npcwiki/WorldTableGenerator.java against the");
            props.println("# installed 950 cache. Verified at load; a changed definition refuses the row");
            props.println("# rather than spawning a different creature.");
            props.println("revision=950");
            for (Integer id : ids) props.println("npc." + id + "=" + pins.get(id));
            props.close();
        }

        Lines report = new Lines(args[3]);
        report.println("read=" + read + " deduped=" + deduped + " placed=" + kept.size()
                + " ids=" + pins.size() + " areas=" + areas.size()
                + " refused=" + refusals.size() + " blockedTilesKept=" + blockedCount);
        report.println("");
        report.println("== refusals by reason ==");
        for (Map.Entry<String, Integer> entry : refusalCounts.entrySet())
            report.println("  " + entry.getValue() + "\t" + entry.getKey());
        report.println("");
        report.println("== rows per area ==");
        for (String area : areas) report.println("  " + area + "\t" + byArea.get(area).size());
        report.println("");
        report.println("== every refused row ==");
        for (String line : refusals) report.println("  " + line);
        report.close();

        System.out.println("read=" + read + " deduped=" + deduped + " placed=" + kept.size()
                + " ids=" + pins.size() + " areas=" + areas.size()
                + " refused=" + refusals.size() + " blockedTilesKept=" + blockedCount);
        for (Map.Entry<String, Integer> entry : refusalCounts.entrySet())
            System.out.println("  REFUSED " + entry.getValue() + " " + entry.getKey());
        StringBuilder list = new StringBuilder();
        for (String area : areas) { if (list.length() > 0) list.append("\", \""); list.append(area); }
        System.out.println("AREAS = \"" + list + "\"");
    }

    /** Identity: read the definition out of the cache and refuse anything the authored channel cannot create. */
    private static String identity(Row row, Map<Integer, String> names, Map<Integer, String> pins)
            throws Exception {
        if (row.npcId < 0 || row.npcId > 65534) return "npc id outside the wire range";
        byte[] data = Cache.STORE.getIndexes()[18].getFile(row.npcId >>> 7, row.npcId & 127);
        if (data == null) return "absent from index 18";
        NPCDefinitions def;
        try {
            def = NPCDefinitions.decodeStrict947(row.npcId, data, null);
        } catch (RuntimeException bad) {
            return "strict decode failed";
        }
        if (def.transformTo != null) return "transform base (cannot be created)";
        if (def.name == null || def.name.trim().isEmpty()) return "nameless definition";
        if (def.models == null || def.models.length == 0) return "no model";
        if (def.size < 1 || def.size > 255) return "definition size out of range";
        if (def.name.indexOf('\t') >= 0) return "definition name carries a tab";
        if (!def.name.equals(row.cacheName))
            return "cache name drifted from the harvest";
        row.size = def.size;
        row.wander = hasAttack(def) ? 5 : 0;
        names.put(Integer.valueOf(row.npcId), def.name);
        pins.put(Integer.valueOf(row.npcId), sha256(data));
        return null;
    }

    /** Tile: plane, wire range, a map square that exists, and a region that decodes collision. */
    private static String tile(Row row) {
        if (row.plane < 0 || row.plane > 3) return "plane outside 0-3";
        if (row.x < 1 || row.y < 1 || row.x > 16383 || row.y > 16383) return "tile outside the wire range";
        if (row.x >= WIKI_FRAME_ANACHRONIA[0] && row.x <= WIKI_FRAME_ANACHRONIA[1]
                && row.y >= WIKI_FRAME_ANACHRONIA[2] && row.y <= WIKI_FRAME_ANACHRONIA[3])
            return "tile is in the wiki's Anachronia frame, which this cache does not use";
        int archive = Utils.getMapArchiveId(row.x >> 6, row.y >> 6);
        if (archive < 0 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0))
            return "no map square in this cache";
        WorldTile tile = new WorldTile(row.x, row.y, row.plane);
        World.getRegion(tile.getRegionId(), true);
        if (World.getMask(row.plane, row.x, row.y) == -1) return "region decodes no collision map";
        World.getRegion(new WorldTile(row.x + row.size, row.y + row.size, row.plane).getRegionId(), true);
        try {
            row.blocked = !Native950MeleeReach.clearFootprint(tile, row.size);
        } catch (RuntimeException failure) {
            row.blocked = true;
        }
        return null;
    }

    static boolean hasAttack(NPCDefinitions def) {
        if (def.menuOptions == null) return false;
        for (String option : def.menuOptions)
            if (option != null && "Attack".equalsIgnoreCase(option.trim())) return true;
        return false;
    }

    private static long tileKey(int x, int y, int plane) {
        return (((long) plane) << 32) | (((long) x) << 16) | (long) y;
    }

    static String sha256(byte[] data) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", v & 255));
        return hex.toString();
    }

    /** A writer whose println is always a single LF, on every platform. */
    static final class Lines {
        private final PrintWriter out;
        Lines(String path) throws Exception {
            out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(path), "UTF-8"));
        }
        void println(String line) { out.print(line); out.print((char) 10); }
        void close() { out.close(); }
    }
}

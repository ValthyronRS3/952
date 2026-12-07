import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950MeleeReach;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Generates {@code resources/native950/lumbridge-npcs-950.tsv} and its SHA-256 pin file from the
 * Lumbridge wiki-overlay harvest ({@code temp/skills4/npcpass/probes/lumbridge/overlay-src.tsv}).
 *
 * <p>Every name and hash is read out of the installed 950 cache, so the shipped table cannot
 * disagree with the cache it is pinned against. A row whose definition is absent, transforming,
 * nameless, model-less, wrongly sized, or whose name no longer matches the harvest is refused and
 * reported, never written. Collision is reported per row but never used to move a tile: the wiki
 * draws NPCs where retail puts them, exactly as the modern-area pass decided.</p>
 *
 * <p>Usage: {@code AreaTableGenerator <cache> <src.tsv> <out.tsv> <out.properties> <report.txt> [area]}
 */
public final class LumbridgeTableGenerator {

    static final class Row {
        int npcId, x, y, plane, wander;
        String wikiName, cacheName, source, wikiSourceId, note;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 5 && args.length != 6)
            throw new IllegalArgumentException(
                    "Usage: LumbridgeTableGenerator <cache> <src.tsv> <out.tsv> <out.properties> <report.txt> [area]");
        final String area = args.length == 6 ? args[5] : "lumbridge";
        Cache.initFlatReadOnly(Paths.get(args[0]));

        List<Row> rows = new ArrayList<Row>();
        Set<String> seen = new LinkedHashSet<String>();
        int read = 0, deduped = 0;
        BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[1]), "UTF-8"));
        for (String line; (line = in.readLine()) != null; ) {
            line = line.trim();
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] c = line.split("\t", -1);
            // A trailing empty wikiSourceId/note is normal; the row is valid at 7+ columns.
            if (c.length < 7) throw new IllegalStateException("Bad source row (" + c.length + " cols): " + line);
            if ("npcId".equals(c[0])) continue;
            read++;
            Row row = new Row();
            row.npcId = Integer.parseInt(c[0]);
            row.x = Integer.parseInt(c[1]);
            row.y = Integer.parseInt(c[2]);
            row.plane = Integer.parseInt(c[3]);
            row.wikiName = c[4];
            row.cacheName = c[5];
            row.source = c[6];
            row.wikiSourceId = c.length > 7 ? c[7] : "";
            row.note = c.length > 8 ? c[8] : "";
            String key = row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane;
            if (!seen.add(key)) { deduped++; continue; }
            rows.add(row);
        }
        in.close();

        // The live overlay suppresses the legacy castle row. Preserve this quest/achievement
        // actor at the existing spawns.json tile even when the wiki harvest omits him.
        if ("lumbridge".equals(area) && seen.add("741:3212:3220:1")) {
            Row duke = new Row();duke.npcId=741;duke.x=3212;duke.y=3220;duke.plane=1;
            duke.wikiName=duke.cacheName="Duke Horacio";
            duke.source="data/npcs/spawns.json";duke.wikiSourceId="";
            duke.note="Preserved castle actor for quests and Hail to the Duke, Baby";
            rows.add(duke);
        }

        List<Row> kept = new ArrayList<Row>();
        List<String> refusals = new ArrayList<String>();
        Map<Integer, String> pins = new TreeMap<Integer, String>();
        List<String> blocked = new ArrayList<String>();
        int blockedCount = 0;
        for (Row row : rows) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(row.npcId >>> 7, row.npcId & 127);
            if (raw == null) { refusals.add(row.npcId + " absent from index 18"); continue; }
            NPCDefinitions def;
            try {
                def = NPCDefinitions.decodeStrict947(row.npcId, raw, null);
            } catch (RuntimeException bad) { refusals.add(row.npcId + " strict-decode: " + bad.getMessage()); continue; }
            if (def.transformTo != null) { refusals.add(row.npcId + " is a transform base"); continue; }
            if (def.name == null || def.name.trim().isEmpty()) { refusals.add(row.npcId + " is nameless"); continue; }
            if (def.models == null || def.models.length == 0) { refusals.add(row.npcId + " has no model"); continue; }
            if (def.size < 1 || def.size > 255) { refusals.add(row.npcId + " bad size " + def.size); continue; }
            if (!def.name.equals(row.cacheName)) {
                refusals.add(row.npcId + " name drift: expected '" + row.cacheName + "' got '" + def.name + "'");
                continue;
            }
            if (def.name.indexOf('\t') >= 0) { refusals.add(row.npcId + " name carries a tab"); continue; }
            row.cacheName = def.name;
            row.wander = hasAttack(def) ? 5 : 0;
            pins.put(Integer.valueOf(row.npcId), sha256(raw));

            WorldTile tile = new WorldTile(row.x, row.y, row.plane);
            World.getRegion(tile.getRegionId(), true);
            World.getRegion(new WorldTile(row.x + def.size, row.y + def.size, row.plane).getRegionId(), true);
            boolean standable;
            try { standable = Native950MeleeReach.clearFootprint(tile, def.size); }
            catch (RuntimeException failure) { standable = false; }
            if (!standable) {
                blockedCount++;
                blocked.add(row.npcId + " " + row.cacheName + " at " + row.x + "," + row.y + "," + row.plane
                        + " size=" + def.size);
            }
            kept.add(row);
        }

        Lines tsv = new Lines(args[2]);
        tsv.println("# Lumbridge wiki-overlay NPC population for revision 950.");
        tsv.println("# npcId\tx\ty\tplane\twanderRadius\tcacheName\tarea");
        tsv.println("#");
        tsv.println("# GENERATED - edit tools/npcplace/LumbridgeTableGenerator.java and re-run, do not hand-edit.");
        tsv.println("# Source: RuneScape Wiki {{LocLine}} / {{NPC map}} pins under a Lumbridge location,");
        tsv.println("# harvested and name-resolved in temp/skills4/npcpass/probes/lumbridge/. Wiki is current");
        tsv.println("# RS3 and this cache is ~2024, so every wiki id was resolved by NAME against dumps/npcs.txt;");
        tsv.println("# a wiki id was kept only when the cache's id for that number still carries the same name.");
        tsv.println("#");
        tsv.println("# The wiki publishes pins, never wander radii. wanderRadius is 5 for a definition with an");
        tsv.println("# Attack option and 0 otherwise - a data-driven rule, not a guess.");
        tsv.println("#");
        tsv.println("# Tiles are never shifted: a blocked tile keeps the wiki's coordinate and is listed in");
        tsv.println("# the generator report. " + blockedCount + " of " + kept.size() + " rows are blocked.");
        tsv.println("#");
        tsv.println("# " + read + " source rows -> " + kept.size() + " placed rows over " + pins.size()
                + " distinct ids (" + deduped + " duplicate id+tile, " + refusals.size() + " refused).");
        for (Row row : kept)
            tsv.println(row.npcId + "\t" + row.x + "\t" + row.y + "\t" + row.plane + "\t" + row.wander
                    + "\t" + row.cacheName + "\t" + area);
        tsv.close();

        Lines props = new Lines(args[3]);
        props.println("# SHA-256 of the raw index-18 file of every NPC identity the Lumbridge overlay");
        props.println("# places, generated by tools/npcplace/LumbridgeTableGenerator.java against the");
        props.println("# installed 950 cache. Verified at load; a changed definition refuses the row.");
        props.println("# suppressedIds are the wiki ids the pins were harvested from but which drift to a");
        props.println("# different creature in this cache; the data channel stands those 910 rows down too.");
        props.println("revision=950");
        for (Map.Entry<Integer, String> pin : pins.entrySet())
            props.println("npc." + pin.getKey() + "=" + pin.getValue());
        Set<Integer> suppress = new java.util.TreeSet<Integer>();
        for (Row row : rows) if (row.wikiSourceId != null && row.wikiSourceId.matches("\\d{1,5}"))
            suppress.add(Integer.valueOf(row.wikiSourceId));
        StringBuilder suppressLine = new StringBuilder("suppressedIds=");
        for (Integer id : suppress) {
            if (suppressLine.length() > "suppressedIds=".length()) suppressLine.append(',');
            suppressLine.append(id);
        }
        props.println(suppressLine.toString());
        props.close();

        Lines report = new Lines(args[4]);
        report.println("read=" + read + " deduped=" + deduped + " placed=" + kept.size()
                + " ids=" + pins.size() + " refused=" + refusals.size() + " blocked=" + blockedCount);
        report.println("");
        report.println("== refused ==");
        for (String r : refusals) report.println("  " + r);
        report.println("");
        report.println("== blocked tiles (kept unshifted) ==");
        for (String b : blocked) report.println("  " + b);
        report.close();

        System.out.println("read=" + read + " deduped=" + deduped + " placed=" + kept.size()
                + " ids=" + pins.size() + " refused=" + refusals.size() + " blocked=" + blockedCount);
        for (String r : refusals) System.out.println("REFUSED " + r);
    }

    /** A profile is a melee attacker on this engine only when the definition carries an Attack option. */
    static boolean hasAttack(NPCDefinitions def) {
        if (def.menuOptions == null) return false;
        for (String option : def.menuOptions)
            if (option != null && "Attack".equalsIgnoreCase(option.trim())) return true;
        return false;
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

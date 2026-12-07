import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950IdValidity;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Generates {@code resources/native950/npc-remap-950.tsv} and its SHA-256 pin file from the
 * resolved 910 -&gt; 950 identity candidates.
 *
 * <p>The candidate list is built by {@code temp/.../npcwiki/build_remap.py}, which resolves a
 * refused legacy id through the 910 definition dump, the wiki's own redirect for that title and
 * the wiki INFOBOX buckets. This generator is the gate that decides what actually ships: every
 * target id is decoded out of the installed 950 cache here, its name must equal the candidate's,
 * and the raw bytes are pinned. A candidate that does not survive is refused and reported.</p>
 *
 * <p>Usage: {@code RemapTableGenerator <cache> <remap-src.tsv> <out.tsv> <out.properties> <report.txt>}
 */
public final class RemapTableGenerator {

    static final class Row {
        int legacyId, targetId, placements;
        String legacyName, cacheName, page, verdictWas, evidence;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 5)
            throw new IllegalArgumentException("Usage: RemapTableGenerator <cache> <src.tsv> "
                    + "<out.tsv> <out.properties> <report.txt>");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950IdValidity validity = Native950IdValidity.get();

        List<Row> raw = new ArrayList<Row>();
        BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[1]), "UTF-8"));
        for (String line; (line = in.readLine()) != null; ) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] c = line.split("\t", -1);
            if (c.length != 8) throw new IllegalStateException("Bad remap source row: " + line);
            Row row = new Row();
            row.legacyId = Integer.parseInt(c[0]);
            row.legacyName = c[1];
            row.targetId = Integer.parseInt(c[2]);
            row.cacheName = c[3];
            row.page = c[4];
            row.placements = Integer.parseInt(c[5]);
            row.verdictWas = c[6];
            row.evidence = c[7];
            raw.add(row);
        }
        in.close();

        List<Row> kept = new ArrayList<Row>();
        List<String> refusals = new ArrayList<String>();
        Map<Integer, String> pins = new TreeMap<Integer, String>();
        Map<Integer, Integer> seen = new TreeMap<Integer, Integer>();
        int rescued = 0;
        for (Row row : raw) {
            if (seen.put(Integer.valueOf(row.legacyId), Integer.valueOf(row.targetId)) != null) {
                refusals.add("duplicate legacy id " + row.legacyId);
                continue;
            }
            // The legacy id must still be one the validity gate refuses: a row that rescues an
            // id the gate already allows would be dead weight, or worse, a silent override.
            if (validity.verdict(Native950IdValidity.Kind.NPC, row.legacyId).isSafe()) {
                refusals.add(row.legacyId + " is already safe; no remap needed");
                continue;
            }
            byte[] data = Cache.STORE.getIndexes()[18].getFile(row.targetId >>> 7, row.targetId & 127);
            if (data == null) { refusals.add(row.targetId + " absent from index 18"); continue; }
            NPCDefinitions def;
            try {
                def = NPCDefinitions.decodeStrict947(row.targetId, data, null);
            } catch (RuntimeException bad) {
                refusals.add(row.targetId + " strict decode failed: " + bad.getMessage());
                continue;
            }
            if (def.transformTo != null) { refusals.add(row.targetId + " is a transform base"); continue; }
            if (def.name == null || def.name.trim().isEmpty()) { refusals.add(row.targetId + " is nameless"); continue; }
            if (def.models == null || def.models.length == 0) { refusals.add(row.targetId + " has no model"); continue; }
            if (def.size < 1 || def.size > 255) { refusals.add(row.targetId + " bad size " + def.size); continue; }
            if (!def.name.equals(row.cacheName)) {
                refusals.add(row.targetId + " name drift: expected '" + row.cacheName + "' got '" + def.name + "'");
                continue;
            }
            if (def.name.indexOf('\t') >= 0 || row.legacyName.indexOf('\t') >= 0
                    || row.page.indexOf('\t') >= 0 || row.evidence.indexOf('\t') >= 0) {
                refusals.add(row.targetId + " a text column carries a tab");
                continue;
            }
            pins.put(Integer.valueOf(row.targetId), sha256(data));
            rescued += row.placements;
            kept.add(row);
        }

        int identity = 0;
        for (Row row : kept) if (row.legacyId == row.targetId) identity++;

        Lines tsv = new Lines(args[2]);
        tsv.println("# 910 -> 950 NPC identity remap for the legacy data/npcs/spawns.json rows the");
        tsv.println("# id-validity gate refuses.");
        tsv.println("# legacyId\ttargetId\tlegacyName\tcacheName\twikiPage\tverdictWas\tevidence");
        tsv.println("#");
        tsv.println("# GENERATED - edit tools/npcwiki/RemapTableGenerator.java and its source harvest,");
        tsv.println("# do not hand-edit.");
        tsv.println("#");
        tsv.println("# Native950IdValidity answers one question - does this id still mean what the 910");
        tsv.println("# data meant? - and refuses everything else, correctly: id 42 is a Sheep in 910 and");
        tsv.println("# 'Bill' in 950, and spawning it would put the wrong creature on the tile. This table");
        tsv.println("# does not loosen that gate. It answers a different question for the refused ids:");
        tsv.println("# WHICH creature did the 910 row mean, and what is that creature's id in THIS cache?");
        tsv.println("#");
        tsv.println("# Evidence required for every row below, all of it:");
        tsv.println("#   1. the 910 definition's own name (protocol-analysis/id-validity/legacy-910-dump.json);");
        tsv.println("#   2. what the RS3 wiki calls that creature today - the old title is kept as a redirect,");
        tsv.println("#      so 'Tribesman' resolves to 'Wandering warrior' and 'Ali the Barman' to");
        tsv.println("#      'Faisal the Barman';");
        tsv.println("#   3. a wiki INFOBOX publishing the target id under that name - never a map pin, which");
        tsv.println("#      can be years stale - on a page with no removal date;");
        tsv.println("#   4. the installed 950 cache decoding the target id to exactly that name, with the raw");
        tsv.println("#      bytes pinned in npc-remap-950.properties.");
        tsv.println("# Where several 950 ids carry the name, the winner is the legacy id itself when it still");
        tsv.println("# carries it, else the single id matching the 910 row's size, level and options, else a");
        tsv.println("# set of ids indistinguishable from one another (lowest taken). Anything else stays");
        tsv.println("# refused: reports/r2-npcwiki-remap-refusals.tsv lists every id that did, with the reason.");
        tsv.println("#");
        tsv.println("# " + raw.size() + " candidates -> " + kept.size() + " rows over " + pins.size()
                + " target ids, rescuing " + rescued + " spawn placements.");
        tsv.println("# " + identity + " of them keep the legacy id: the creature was renamed or restyled");
        tsv.println("# between 910 and 950 and the gate could not tell that from a repurpose; the wiki can.");
        for (Row row : kept)
            tsv.println(row.legacyId + "\t" + row.targetId + "\t" + row.legacyName + "\t"
                    + row.cacheName + "\t" + row.page + "\t" + row.verdictWas + "\t" + row.evidence);
        tsv.close();

        Lines props = new Lines(args[3]);
        props.println("# SHA-256 of the raw index-18 file of every 950 identity npc-remap-950.tsv maps to,");
        props.println("# generated by tools/npcwiki/RemapTableGenerator.java against the installed 950 cache.");
        props.println("# Verified at load; a changed definition refuses the remap rather than spawning a");
        props.println("# different creature.");
        props.println("revision=950");
        for (Map.Entry<Integer, String> pin : pins.entrySet())
            props.println("npc." + pin.getKey() + "=" + pin.getValue());
        props.close();

        Lines report = new Lines(args[4]);
        report.println("candidates=" + raw.size() + " kept=" + kept.size() + " targetIds=" + pins.size()
                + " placementsRescued=" + rescued + " identityRows=" + identity
                + " refused=" + refusals.size());
        for (String line : refusals) report.println("  REFUSED " + line);
        report.close();

        System.out.println("candidates=" + raw.size() + " kept=" + kept.size() + " targetIds=" + pins.size()
                + " placementsRescued=" + rescued + " identityRows=" + identity
                + " refused=" + refusals.size());
        for (String line : refusals) System.out.println("  REFUSED " + line);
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

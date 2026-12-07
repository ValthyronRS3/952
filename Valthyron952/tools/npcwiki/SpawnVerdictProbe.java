import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950IdValidity;
import com.rs.game.player.client.Native950NpcRemap;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Measures how much of the legacy {@code data/npcs/spawns.json} population the 910 -&gt; 950 id
 * validity gate actually lets through, and exactly which ids it refuses.
 *
 * <p>Every row of the file is walked through the same question {@code Native950World.spawnRegion}
 * asks - {@link Native950IdValidity#verdict} - and the verdicts are tallied three ways: rows,
 * distinct ids, and the placements each refused id accounts for. That is the size of the hole the
 * remap table has to fill; nothing here changes the gate.
 *
 * <p>Usage: {@code SpawnVerdictProbe <cache> [out.tsv]}
 */
public final class SpawnVerdictProbe {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCSpawnsDataParser.init();

        Native950IdValidity validity = Native950IdValidity.get();
        Map<String, int[]> byReason = new TreeMap<String, int[]>();            // reason -> {rows, ids}
        Map<String, Map<Integer, Integer>> idsByReason = new TreeMap<String, Map<Integer, Integer>>();
        Map<Integer, Integer> rowsPerId = new TreeMap<Integer, Integer>();
        Map<Integer, String> verdictOfId = new TreeMap<Integer, String>();
        int rows = 0, regions = 0, safeRows = 0;

        for (int regionId = 0; regionId <= 65535; regionId++) {
            List<NPCSpawnsDataParser.Native950Spawn> region = NPCSpawnsDataParser.native947Spawns(regionId);
            if (region.isEmpty()) continue;
            regions++;
            for (NPCSpawnsDataParser.Native950Spawn row : region) {
                rows++;
                Native950IdValidity.Verdict verdict =
                        validity.verdict(Native950IdValidity.Kind.NPC, row.npcId);
                String reason = verdict.name().toLowerCase();
                if (verdict.isSafe()) safeRows++;
                Integer id = Integer.valueOf(row.npcId);
                Integer previous = rowsPerId.get(id);
                rowsPerId.put(id, Integer.valueOf(previous == null ? 1 : previous.intValue() + 1));
                verdictOfId.put(id, reason);
                int[] counts = byReason.get(reason);
                if (counts == null) byReason.put(reason, counts = new int[2]);
                counts[0]++;
                Map<Integer, Integer> ids = idsByReason.get(reason);
                if (ids == null) idsByReason.put(reason, ids = new TreeMap<Integer, Integer>());
                Integer seen = ids.get(id);
                ids.put(id, Integer.valueOf(seen == null ? 1 : seen.intValue() + 1));
            }
        }
        for (Map.Entry<String, Map<Integer, Integer>> entry : idsByReason.entrySet())
            byReason.get(entry.getKey())[1] = entry.getValue().size();

        System.out.println("spawns.json: " + rows + " rows over " + regions + " regions, "
                + rowsPerId.size() + " distinct ids");
        System.out.println("safe (spawnable) rows: " + safeRows + " ("
                + percent(safeRows, rows) + "% of the file)");
        System.out.println();
        System.out.println("verdict          rows   pct   distinctIds");
        for (Map.Entry<String, int[]> entry : byReason.entrySet())
            System.out.println(String.format("%-14s %6d %5s%% %9d", entry.getKey(),
                    entry.getValue()[0], percent(entry.getValue()[0], rows), entry.getValue()[1]));

        // ---- after the remap ----
        Native950NpcRemap.verifyCacheBindings();
        int rescuedRows = 0, rescuedIds = 0, stillRefusedRows = 0, stillRefusedIds = 0;
        Map<String, int[]> afterByReason = new TreeMap<String, int[]>();
        for (Map.Entry<Integer, Integer> entry : rowsPerId.entrySet()) {
            String reason = verdictOfId.get(entry.getKey());
            if ("same".equals(reason) || "restyled".equals(reason)) continue;
            boolean rescued = Native950NpcRemap.target(entry.getKey().intValue()) != Native950NpcRemap.NONE;
            if (rescued) { rescuedRows += entry.getValue().intValue(); rescuedIds++; continue; }
            stillRefusedRows += entry.getValue().intValue();
            stillRefusedIds++;
            int[] counts = afterByReason.get(reason);
            if (counts == null) afterByReason.put(reason, counts = new int[2]);
            counts[0] += entry.getValue().intValue();
            counts[1]++;
        }
        System.out.println();
        System.out.println("After the 950 identity remap (" + Native950NpcRemap.size() + " table rows):");
        System.out.println("  rescued: " + rescuedRows + " rows over " + rescuedIds + " ids");
        System.out.println("  spawnable now: " + (safeRows + rescuedRows) + " of " + rows + " ("
                + percent(safeRows + rescuedRows, rows) + "%)");
        System.out.println("  still refused: " + stillRefusedRows + " rows over " + stillRefusedIds + " ids");
        for (Map.Entry<String, int[]> entry : afterByReason.entrySet())
            System.out.println(String.format("    %-14s %6d rows %6d ids", entry.getKey(),
                    entry.getValue()[0], entry.getValue()[1]));

        System.out.println();
        System.out.println("Refused ids by placements lost (top 40):");
        List<Map.Entry<Integer, Integer>> refused = new ArrayList<Map.Entry<Integer, Integer>>();
        for (Map.Entry<Integer, Integer> entry : rowsPerId.entrySet()) {
            String verdict = verdictOfId.get(entry.getKey());
            if (!"same".equals(verdict) && !"restyled".equals(verdict)) refused.add(entry);
        }
        Collections.sort(refused, new Comparator<Map.Entry<Integer, Integer>>() {
            public int compare(Map.Entry<Integer, Integer> a, Map.Entry<Integer, Integer> b) {
                int order = b.getValue().compareTo(a.getValue());
                return order != 0 ? order : a.getKey().compareTo(b.getKey());
            }
        });
        for (int i = 0; i < refused.size() && i < 40; i++) {
            Integer id = refused.get(i).getKey();
            System.out.println(String.format("  %6d x%-5d %-13s %s", id, refused.get(i).getValue(),
                    verdictOfId.get(id), validity.reason(Native950IdValidity.Kind.NPC, id.intValue())));
        }

        if (args.length > 1) {
            PrintWriter out = new PrintWriter(new OutputStreamWriter(
                    new java.io.FileOutputStream(args[1]), "UTF-8"));
            out.print("# legacyId\tverdict\tplacements\tname950OrNone\treason");
            out.print((char) 10);
            for (Map.Entry<Integer, Integer> entry : rowsPerId.entrySet()) {
                int id = entry.getKey().intValue();
                NPCDefinitions def = NPCDefinitions.getNPCDefinitions(id);
                String name = def == null || def.name == null ? "" : def.name;
                out.print(id + "\t" + verdictOfId.get(entry.getKey()) + "\t" + entry.getValue()
                        + "\t" + name + "\t" + validity.reason(Native950IdValidity.Kind.NPC, id));
                out.print((char) 10);
            }
            out.close();
            System.out.println();
            System.out.println("wrote " + args[1]);
        }
    }

    private static String percent(int part, int whole) {
        if (whole == 0) return "0.0";
        return String.format("%.1f", (part * 100.0) / whole);
    }
}

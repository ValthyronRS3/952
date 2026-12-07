import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.*;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

/**
 * Measures the hybrid takeover rule against the whole-region rule, over the real corpus, with
 * every overlay flag ON exactly as Start-950Server.ps1 sets them.
 *
 * <p>For every region an enabled overlay covers it counts, purely from the tables and the
 * spawns.json rows (no world, no placement):
 * <ul>
 * <li>legacy rows that would have decoded and passed Native950IdValidity - the ones that really
 *     became NPCs at bf168e8;</li>
 * <li>how many of those the whole-region rule deleted, and how many the hybrid rule deletes;</li>
 * <li>the identities the hybrid rule brings back, and the regions whose population still falls;</li>
 * <li>how many surviving legacy rows land on a tile an overlay row also names.</li>
 * </ul>
 * It also times the eleven overlay tables' first load (the production warm-up cost).
 */
public final class HybridTakeoverProbe {

    public static void main(String[] args) throws Exception {
        for (String p : new String[]{"valthyron952.cities","valthyron952.lumbridgeOverlay","valthyron952.ardougne",
                "valthyron952.falador","valthyron952.varrock","valthyron952.havenhythe","valthyron952.rellekka",
                "valthyron952.yanille","valthyron952.taverley","valthyron952.alkharid","valthyron952.edgeville"})
            System.setProperty(p, "true");
        System.setProperty("valthyron952.npcSpawns", "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCWeaknessesDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            NPCSpawnsDataParser.init();
            return null;
        }).get(600, TimeUnit.SECONDS);

        // ---------------------------------------------------------- the warm-up cost
        long warmStart = System.nanoTime();
        int warmedRows = Native950CityPopulations.warmTables();
        long warmMs = (System.nanoTime() - warmStart) / 1000000L;
        long warmAgain = System.nanoTime();
        Native950CityPopulations.warmTables();
        long warmAgainMs = (System.nanoTime() - warmAgain) / 1000000L;
        System.out.println("WARM: eleven overlay tables first load = " + warmMs + " ms for " + warmedRows
                + " rows; second call = " + warmAgainMs + " ms");
        long modernStart = System.nanoTime();
        int modernRows = Native950ModernAreas.spawns().size();
        System.out.println("WARM: modern-area table first load = " + ((System.nanoTime() - modernStart) / 1000000L)
                + " ms for " + modernRows + " rows");

        // ---------------------------------------------------------- the tables, by region
        Map<Integer, List<int[]>> overlayByRegion = new TreeMap<Integer, List<int[]>>();
        addRows(overlayByRegion, rowsOf(Native950Lumbridge.spawns(), "lumbridge"));
        addRows(overlayByRegion, rows(Native950Varrock.spawns()));
        addRows(overlayByRegion, rows(Native950Falador.spawns()));
        addRows(overlayByRegion, rows(Native950Ardougne.spawns()));
        addRows(overlayByRegion, rows(Native950AlKharid.spawns()));
        addRows(overlayByRegion, rows(Native950Edgeville.spawns()));
        addRows(overlayByRegion, rows(Native950Taverley.spawns()));
        addRows(overlayByRegion, rows(Native950Yanille.spawns()));
        addRows(overlayByRegion, rows(Native950Rellekka.spawns()));
        addRows(overlayByRegion, rows(Native950Havenhythe.spawns()));
        addRows(overlayByRegion, rows(Native950Cities.spawns()));

        Native950IdValidity validity = Native950IdValidity.get();
        int legacyReal = 0, strictDeleted = 0, hybridDeleted = 0, restored = 0, tileClash = 0;
        int regionsCovered = 0, regionsDown = 0, regionsDownStrict = 0;
        Map<Integer, Integer> lostIds = new TreeMap<Integer, Integer>();
        Set<Integer> lostRegions = new HashSet<Integer>();
        Map<Integer, int[]> perRegion = new TreeMap<Integer, int[]>(); // region -> {before, afterHybrid, afterStrict}
        int overlayRows = 0;

        for (Map.Entry<Integer, List<int[]>> entry : overlayByRegion.entrySet()) {
            int region = entry.getKey().intValue();
            if (!Native950CityPopulations.covered(region)) continue;
            regionsCovered++;
            overlayRows += entry.getValue().size();
            Set<Long> overlayTiles = new HashSet<Long>();
            for (int[] row : entry.getValue()) overlayTiles.add(Long.valueOf(tile(row[1], row[2], row[3])));
            List<NPCSpawnsDataParser.Native950Spawn> legacy = NPCSpawnsDataParser.native947Spawns(region);
            int before = 0, keptHybrid = 0;
            for (NPCSpawnsDataParser.Native950Spawn row : legacy) {
                if (!decodes(validity, row.npcId)) continue;
                before++;
                legacyReal++;
                boolean strict = Native950CityPopulations.covered(region) && row.npcId != 278;
                boolean hybrid = Native950CityPopulations.replaces(region, row.npcId) && row.npcId != 278;
                if (strict) strictDeleted++;
                if (hybrid) hybridDeleted++;
                else {
                    keptHybrid++;
                    if (strict) {
                        restored++;
                        Integer key = Integer.valueOf(row.npcId);
                        Integer prior = lostIds.get(key);
                        lostIds.put(key, Integer.valueOf(prior == null ? 1 : prior.intValue() + 1));
                        lostRegions.add(Integer.valueOf(region));
                        if (overlayTiles.contains(Long.valueOf(tile(row.x, row.y, row.plane)))) tileClash++;
                    }
                }
            }
            int afterHybrid = keptHybrid + entry.getValue().size();
            int afterStrict = (before - strictDeleted(before, legacy, validity, region)) + entry.getValue().size();
            perRegion.put(Integer.valueOf(region), new int[]{before, afterHybrid, afterStrict});
            if (afterHybrid < before) regionsDown++;
            if (afterStrict < before) regionsDownStrict++;
        }

        System.out.println();
        System.out.println("COVERED REGIONS                                        " + regionsCovered);
        System.out.println("overlay rows placed in them                            " + overlayRows);
        System.out.println("legacy rows that decoded and passed validity (bf168e8) " + legacyReal);
        System.out.println("  deleted by the whole-region rule                     " + strictDeleted);
        System.out.println("  deleted by the hybrid rule                           " + hybridDeleted);
        System.out.println("  RESTORED by the hybrid rule                          " + restored
                + "  (" + lostIds.size() + " distinct ids across " + lostRegions.size() + " regions)");
        System.out.println("  of those, on a tile an overlay row also names        " + tileClash);
        System.out.println("net change across covered regions, whole-region rule   "
                + (overlayRows - strictDeleted));
        System.out.println("net change across covered regions, hybrid rule         "
                + (overlayRows - hybridDeleted));
        System.out.println("covered regions that still hold fewer NPCs than bf168e8: hybrid=" + regionsDown
                + " whole-region=" + regionsDownStrict);

        System.out.println();
        System.out.println("TOP RESTORED IDENTITIES");
        List<Map.Entry<Integer, Integer>> top = new ArrayList<Map.Entry<Integer, Integer>>(lostIds.entrySet());
        top.sort((a, b) -> b.getValue().intValue() - a.getValue().intValue());
        for (int i = 0; i < Math.min(30, top.size()); i++) {
            NPCDefinitions def = NPCDefinitions.getNPCDefinitions(top.get(i).getKey().intValue());
            System.out.println("  " + top.get(i).getValue() + " x " + top.get(i).getKey()
                    + " " + (def == null ? "?" : def.name));
        }

        System.out.println();
        System.out.println("REGIONS THAT STILL FALL UNDER THE HYBRID RULE (before -> after)");
        int shown = 0;
        for (Map.Entry<Integer, int[]> e : perRegion.entrySet()) {
            int[] v = e.getValue();
            if (v[1] >= v[0]) continue;
            if (shown++ < 40)
                System.out.println("  region " + e.getKey() + ": " + v[0] + " -> " + v[1] + " (" + (v[1] - v[0]) + ")");
        }
        System.out.println("  ... " + shown + " such regions in total");
        System.out.println();
        System.out.println("PER-IDENTITY SHORTFALL IN THOSE REGIONS (legacy count -> table count)");
        for (Map.Entry<Integer, int[]> e : perRegion.entrySet()) {
            int[] v = e.getValue();
            if (v[1] >= v[0]) continue;
            int region = e.getKey().intValue();
            Map<Integer, Integer> legacyCount = new TreeMap<Integer, Integer>();
            for (NPCSpawnsDataParser.Native950Spawn row : NPCSpawnsDataParser.native947Spawns(region)) {
                if (!decodes(validity, row.npcId)) continue;
                if (!Native950CityPopulations.replaces(region, row.npcId)) continue;
                Integer key = Integer.valueOf(row.npcId);
                Integer prior = legacyCount.get(key);
                legacyCount.put(key, Integer.valueOf(prior == null ? 1 : prior.intValue() + 1));
            }
            Map<Integer, Integer> tableCount = new TreeMap<Integer, Integer>();
            for (int[] row : overlayByRegion.get(Integer.valueOf(region))) {
                Integer key = Integer.valueOf(row[0]);
                Integer prior = tableCount.get(key);
                tableCount.put(key, Integer.valueOf(prior == null ? 1 : prior.intValue() + 1));
            }
            StringBuilder line = new StringBuilder("  region " + region + ": ");
            for (Map.Entry<Integer, Integer> c : legacyCount.entrySet()) {
                int table = tableCount.containsKey(c.getKey()) ? tableCount.get(c.getKey()).intValue() : 0;
                if (table >= c.getValue().intValue()) continue;
                NPCDefinitions def = NPCDefinitions.getNPCDefinitions(c.getKey().intValue());
                line.append(c.getKey()).append(' ').append(def == null ? "?" : def.name)
                        .append(' ').append(c.getValue()).append("->").append(table).append("; ");
            }
            System.out.println(line);
        }
        int lumb = 12850;
        if (perRegion.containsKey(Integer.valueOf(lumb))) {
            int[] v = perRegion.get(Integer.valueOf(lumb));
            System.out.println("LUMBRIDGE 12850: bf168e8=" + v[0] + " hybrid=" + v[1] + " whole-region=" + v[2]);
        }
        System.exit(0);
    }

    private static int strictDeleted(int before, List<NPCSpawnsDataParser.Native950Spawn> legacy,
            Native950IdValidity validity, int region) {
        int count = 0;
        for (NPCSpawnsDataParser.Native950Spawn row : legacy) {
            if (!decodes(validity, row.npcId)) continue;
            if (row.npcId != 278) count++;
        }
        return count;
    }

    private static boolean decodes(Native950IdValidity validity, int npcId) {
        if (!validity.verdict(Native950IdValidity.Kind.NPC, npcId).isSafe()
                && !Native950FishingTables.pinnedSpot(npcId)) return false;
        NPCDefinitions def = NPCDefinitions.getNPCDefinitions(npcId);
        return def != null && def.decodeFailure == null && def.size >= 1 && def.size <= 255;
    }

    private static long tile(int x, int y, int plane) {
        return (((long) x) << 18) | (((long) y) << 2) | plane;
    }

    private static void addRows(Map<Integer, List<int[]>> byRegion, List<int[]> rows) {
        for (int[] row : rows) {
            Integer region = Integer.valueOf(((row[1] >> 6) << 8) + (row[2] >> 6));
            List<int[]> bucket = byRegion.get(region);
            if (bucket == null) byRegion.put(region, bucket = new ArrayList<int[]>());
            bucket.add(row);
        }
    }

    private static List<int[]> rowsOf(List<Native950Lumbridge.Spawn> rows, String unused) {
        List<int[]> out = new ArrayList<int[]>();
        for (Native950Lumbridge.Spawn row : rows) out.add(new int[]{row.npcId, row.x, row.y, row.plane});
        return out;
    }

    private static List<int[]> rows(List<?> rows) {
        List<int[]> out = new ArrayList<int[]>();
        for (Object row : rows) {
            try {
                int id = row.getClass().getField("npcId").getInt(row);
                int x = row.getClass().getField("x").getInt(row);
                int y = row.getClass().getField("y").getInt(row);
                int plane = row.getClass().getField("plane").getInt(row);
                out.add(new int[]{id, x, y, plane});
            } catch (Exception failure) { throw new IllegalStateException(failure); }
        }
        return out;
    }
}

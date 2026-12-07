package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stream npccombat (round 6): the BEFORE/AFTER measurement of refused attackable placements per town.
 *
 * <p>Self-contained on purpose: it uses only APIs that exist at the baseline 029136b, so the SAME
 * source is compiled and run against the baseline classes and against the branch. It rebuilds the
 * population a live world with the live -D flags (Start-950Server.ps1) places - every enabled overlay
 * table's rows, then every spawns.json row that Native950World.spawnRegion admits (identity safe, a
 * pinned fishing spot or a remap rescue; decodable; not stood down by Native950CityPopulations) - and
 * asks the running catalogue about each attackable one.</p>
 *
 * Usage: TownRefusalProbe <cache>
 */
public final class TownRefusalProbe {

    static final String[] TOWNS = {"Lumbridge", "Draynor", "Varrock", "Al Kharid", "Falador", "Port Sarim",
            "Barbarian Village/Edgeville"};
    static final int[][] REGIONS = {
            {12593, 12594, 12595, 12849, 12850, 12851},
            {12337, 12338, 12339},
            {12596, 12597, 12598, 12852, 12853, 12854, 13108, 13109},
            {13105, 13106, 13107},
            {11827, 11828, 12083, 12084},
            {11570, 11571, 11826, 12081, 12082},
            {12341, 12342}};

    static int town(int x, int y) {
        int region = ((x >> 6) << 8) + (y >> 6);
        for (int t = 0; t < REGIONS.length; t++) for (int r : REGIONS[t]) if (r == region) return t;
        return -1;
    }

    public static void main(String[] args) throws Exception {
        for (String k : new String[]{"alkharid", "ardougne", "cities", "edgeville", "falador", "havenhythe",
                "lumbridgeOverlay", "rellekka", "taverley", "varrock", "yanille"})
            System.setProperty("valthyron952." + k, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        NPCSpawnsDataParser.init();
        List<int[]> placements = new ArrayList<int[]>();
        for (Native950Lumbridge.Spawn r : Native950Lumbridge.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950Varrock.Spawn r : Native950Varrock.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950Falador.Spawn r : Native950Falador.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950Ardougne.Spawn r : Native950Ardougne.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950AlKharid.Spawn r : Native950AlKharid.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950Edgeville.Spawn r : Native950Edgeville.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950Taverley.Spawn r : Native950Taverley.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950Yanille.Spawn r : Native950Yanille.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950Rellekka.Spawn r : Native950Rellekka.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950Havenhythe.Spawn r : Native950Havenhythe.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950Cities.Spawn r : Native950Cities.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        for (Native950ModernAreas.Spawn r : Native950ModernAreas.spawns()) placements.add(new int[]{r.npcId, r.x, r.y});
        int tableRows = placements.size(), legacyRows = 0;
        Native950IdValidity validity = Native950IdValidity.get();
        for (int region = 0; region <= 65535; region++) {
            List<NPCSpawnsDataParser.Native950Spawn> rows = NPCSpawnsDataParser.native947Spawns(region);
            if (rows == null) continue;
            for (NPCSpawnsDataParser.Native950Spawn row : rows) {
                int id = row.npcId;
                if (!validity.verdict(Native950IdValidity.Kind.NPC, id).isSafe() && !Native950FishingTables.pinnedSpot(id)) {
                    int remapped = Native950NpcRemap.target(id);
                    if (remapped == Native950NpcRemap.NONE) continue;
                    id = remapped;
                }
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                if (d == null || d.decodeFailure != null || d.size < 1 || d.size > 255) continue;
                if (Native950CityPopulations.suppresses(region, id)) continue;
                placements.add(new int[]{id, row.x, row.y});
                legacyRows++;
            }
        }
        int[] attackable = new int[TOWNS.length], refused = new int[TOWNS.length];
        List<Map<String, Integer>> reasons = new ArrayList<Map<String, Integer>>();
        for (int t = 0; t < TOWNS.length; t++) reasons.add(new TreeMap<String, Integer>());
        Map<Integer, Native950NpcCombatCatalog.Resolution> verdicts = new LinkedHashMap<Integer, Native950NpcCombatCatalog.Resolution>();
        int turaelInLumbridge = 0;
        for (int[] p : placements) {
            if (p[0] == 8461 && p[1] == 3219 && p[2] == 3258) turaelInLumbridge++;
            int t = town(p[1], p[2]);
            if (t < 0) continue;
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(p[0]);
            boolean attack = false;
            if (d != null && d.menuOptions != null) for (String o : d.menuOptions) if ("Attack".equalsIgnoreCase(o)) attack = true;
            if (!attack) continue;
            attackable[t]++;
            Native950NpcCombatCatalog.Resolution r = verdicts.get(p[0]);
            if (r == null) { r = Native950NpcCombatCatalog.inspectRunningCache(p[0]); verdicts.put(p[0], r); }
            if (r.profile != null) continue;
            refused[t]++;
            String key = p[0] + " " + d.name + " (level " + d.combatLevel + "): " + r.reason;
            Integer prior = reasons.get(t).get(key);
            reasons.get(t).put(key, prior == null ? 1 : prior + 1);
        }
        System.out.println("PLACEMENTS table=" + tableRows + " legacy=" + legacyRows + " devTuraelAt3219,3258=" + turaelInLumbridge);
        int ta = 0, tr = 0;
        System.out.println("TOWN\tattackable\trefused");
        for (int t = 0; t < TOWNS.length; t++) {
            System.out.println(TOWNS[t] + "\t" + attackable[t] + "\t" + refused[t]);
            ta += attackable[t]; tr += refused[t];
        }
        System.out.println("TOTAL\t" + ta + "\t" + tr);
        for (int t = 0; t < TOWNS.length; t++)
            for (Map.Entry<String, Integer> e : reasons.get(t).entrySet())
                System.out.println("REFUSED\t" + TOWNS[t] + "\t" + e.getKey() + "\tx" + e.getValue());
    }
}

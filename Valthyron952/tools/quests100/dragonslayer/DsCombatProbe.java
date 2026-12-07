package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;

import java.nio.file.Paths;

/** Dragon Slayer survey: the native combat catalogue's answer for every creature the quest fights, and free-floor checks. */
public final class DsCombatProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        for (int id : new int[]{6088, 6089, 6090, 6091, 6092, 6093, 6094, 6095, 6096, 6097, 6098, 6099, 6100, 753, 6101, 745, 742}) {
            Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(id);
            Native950NpcCombatProfile p = r.profile;
            System.out.println(id + " -> " + (p == null ? "NO PROFILE " + r.reason : "hp " + p.hp + " maxHit " + p.maxHit + " style " + p.attackStyle + " range " + p.attackRange + " aggressive " + p.aggressive + " respawn " + p.respawnTicks));
        }
        int[][] tiles = {{2924, 9584, 0}, {2911, 9584, 0}, {2937, 3245, 0}, {2938, 3246, 0}, {2936, 3246, 0}, {2937, 3247, 0}, {2933, 9641, 0}, {2925, 9650, 0}, {2895, 9585, 0},
                {2938, 9657, 0}, {2910, 9592, 0}, {2928, 9657, 0}, {2899, 9593, 0}, {2849, 3236, 0}, {2850, 3238, 0}, {2851, 9634, 0}, {3049, 9840, 0}, {3051, 9840, 0},
                {2836, 9599, 0}, {2836, 9600, 0}, {2845, 9635, 0}, {2847, 9635, 0}, {2834, 9657, 0}, {2834, 3258, 0},
                {2900, 9587, 0}, {2898, 9579, 0}, {2904, 9589, 0}, {2895, 9591, 0}, {2901, 9584, 0},
                {2899, 9584, 1}, {2896, 9589, 1}, {2897, 9586, 1}, {2900, 9588, 1}, {2895, 9590, 1},
                {2893, 9586, 2}, {2896, 9590, 2}, {2898, 9588, 2}, {2899, 9586, 2}, {2900, 9589, 2}, {2903, 9591, 2},
                {2932, 9642, 0}, {2933, 9640, 0}, {2929, 9649, 0}, {2936, 9650, 0}, {3050, 3208, 0}, {3048, 3208, 0}};
        for (int[] t : tiles) {
            World.getRegion(new WorldTile(t[0], t[1], t[2]).getRegionId(), true);
            System.out.println(t[0] + "," + t[1] + "," + t[2] + " free " + World.isFloorFree(t[2], t[0], t[1], 1));
        }
        System.exit(0);
    }
}

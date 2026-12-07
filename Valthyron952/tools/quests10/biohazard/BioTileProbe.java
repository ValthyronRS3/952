package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;

/** Read-only: combat catalogue resolutions for the HQ mourners and floor/clip facts for the Biohazard tiles. */
public final class BioTileProbe {
    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "BioTileProbe", 21, () -> { }, new WorldTile(2592, 3336, 0), k -> {
            for (int id : new int[]{19628, 19629, 19630, 19632, 19633, 19634, 16714}) {
                Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(id);
                System.out.println("COMBAT " + id + " profile=" + (r.profile != null) + " reason=" + r.reason + (r.profile == null ? "" : " " + r.profile));
            }
            int[][] tiles = {{2555, 3266, 0}, {2556, 3265, 0}, {2556, 3267, 0}, {2555, 3267, 0}, {2559, 3267, 0}, {2560, 3266, 0}, {2559, 3265, 0}, {2560, 3267, 0},
                    {2551, 3320, 0}, {2551, 3321, 0}, {2551, 3319, 0}, {2551, 3327, 0}, {2551, 3328, 0}, {2541, 3331, 0}, {2542, 3331, 0}, {2543, 3331, 0}, {2542, 3332, 0},
                    {2535, 3333, 0}, {2551, 3325, 1}, {2552, 3325, 1}, {2551, 3326, 1}, {2552, 3326, 1}, {2553, 3326, 1}, {2553, 3325, 1}, {2551, 3324, 1}, {2551, 3327, 1},
                    {2546, 3325, 1}, {2547, 3325, 1}, {2548, 3325, 1}, {2545, 3325, 0}, {2546, 3325, 0}, {2547, 3325, 0}, {2516, 3277, 0}, {2516, 3279, 0}, {2517, 3277, 0},
                    {2611, 3325, 0}, {2612, 3326, 0}, {2610, 3326, 0}, {2618, 3324, 0}, {2558, 3301, 0}, {2559, 3300, 0}, {2560, 3300, 0}, {2559, 3302, 0}, {2564, 3302, 0},
                    {2557, 3299, 0}, {2557, 3300, 0}, {2559, 3299, 0}, {2556, 3299, 0}, {2560, 3299, 0},
                    {3263, 3405, 0}, {3264, 3405, 0}, {3263, 3406, 0}, {3264, 3406, 0}, {3282, 3382, 0}, {3283, 3382, 0}, {3284, 3383, 0},
                    {2517, 3355, 0}, {2517, 3356, 0}, {2517, 3357, 0}, {2518, 3355, 0}, {2518, 3357, 0}, {2577, 3297, 1}, {2576, 3298, 1}, {2578, 3298, 1}};
            for (int[] t : tiles) {
                WorldTile w = new WorldTile(t[0], t[1], t[2]); World.getRegion(w.getRegionId(), true);
                System.out.println("TILE " + t[0] + "," + t[1] + "," + t[2] + " free=" + World.isFloorFree(t[2], t[0], t[1], 1) + " mask=" + Integer.toHexString(World.getMask(t[2], t[0], t[1])));
            }
        });
    }
}

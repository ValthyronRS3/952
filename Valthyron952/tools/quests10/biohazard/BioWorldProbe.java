package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

/** Read-only: every NPC the live population places near the Biohazard tiles (liveWorld), with its menu. */
public final class BioWorldProbe {
    public static void main(String[] args) {
        WorldTile[] tiles = {new WorldTile(2592, 3336, 0), new WorldTile(2612, 3324, 0), new WorldTile(2559, 3266, 0), new WorldTile(2556, 3266, 0),
                new WorldTile(2516, 3274, 0), new WorldTile(2548, 3324, 0), new WorldTile(2577, 3298, 1), new WorldTile(2934, 3210, 0),
                new WorldTile(3271, 3390, 0), new WorldTile(3263, 3407, 0), new WorldTile(3284, 3382, 0), new WorldTile(2560, 3301, 0)};
        Native950QuestAcceptanceKit.main(args, "BioWorldProbe", 21, () -> { }, tiles[0], k -> {
            k.liveWorld(tiles);
            int[][] boxes = {{2585, 3330, 2600, 3345, 0}, {2605, 3318, 2622, 3330, 0}, {2550, 3260, 2566, 3275, 0}, {2510, 3268, 2522, 3282, 0},
                    {2538, 3316, 2560, 3336, 0}, {2538, 3316, 2560, 3336, 1}, {2560, 3280, 2590, 3315, 1}, {2925, 3205, 2940, 3225, 0},
                    {3260, 3375, 3290, 3412, 0}, {2550, 3285, 2570, 3310, 0}};
            for (int[] b : boxes) {
                System.out.println("== box " + b[0] + "," + b[1] + " - " + b[2] + "," + b[3] + " plane " + b[4]);
                for (NPC n : World.getNPCs()) {
                    if (n == null || n.hasFinished() || n.getPlane() != b[4] || n.getX() < b[0] || n.getX() > b[2] || n.getY() < b[1] || n.getY() > b[3]) continue;
                    String op1; try { op1 = n.getNative950MenuOption(1) + "/" + n.getNative950MenuOption(2); } catch (RuntimeException e) { op1 = "ERR " + e.getMessage(); }
                    System.out.println("NPC " + n.getId() + " '" + n.getName() + "' at " + n.getX() + "," + n.getY() + "," + n.getPlane() + " idx " + n.getIndex()
                            + " ops " + op1 + " authored=" + Native950World.getInstance().isAuthoredNpc(n) + " cb=" + n.getCombatLevel());
                }
            }
        });
    }
}

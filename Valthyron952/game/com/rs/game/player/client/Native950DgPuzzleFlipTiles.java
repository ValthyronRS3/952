package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Flip tiles (RuneScape Wiki, <i>Dungeoneering/Puzzles#Flip tiles</i>): a 5 x 5 grid of two colours; "Imbue" flips a tile and
 * its four neighbours, "Force" flips only that tile and damages the player; every tile the same colour unlocks the doors.
 * Imbuing needs the room's Runecrafting level. Template column 24; the grid is the template's 25 "Tile" floor decorations.
 */
final class Native950DgPuzzleFlipTiles extends Native950DgPuzzle {
    static final int[] GREEN = {49638, 49639, 49640, 54065, 39859}, YELLOW = {49641, 49642, 49643, 54066, 39860};
    static int[] objectIds() { int[] ids = new int[10]; for (int t = 0; t < 5; t++) { ids[t] = GREEN[t]; ids[5 + t] = YELLOW[t]; } return ids; }

    final WorldObject[][] tiles = new WorldObject[5][5];
    int level;

    Native950DgPuzzleFlipTiles(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override void open() {
        int minX = 16, minY = 16, count = 0;
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            WorldObject o = World.getObjectWithType(f.tile(rs.room, x, y), 22);
            if (o == null || o.getDefinitions() == null || !"Tile".equals(o.getDefinitions().name)) continue;
            count++; minX = Math.min(minX, x); minY = Math.min(minY, y);
        }
        if (count != 25) throw new IllegalStateException("Flip tiles grid not found (" + count + " tiles)");
        boolean mixed = false; Boolean first = null;
        for (int x = 0; x < 5; x++) for (int y = 0; y < 5; y++) {
            boolean green = random().nextBoolean();
            if (first == null) first = green; else if (first != green) mixed = true;
            if (x == 4 && y == 4 && !mixed) green = !green;
            WorldObject tile = new WorldObject(green ? GREEN[theme] : YELLOW[theme], 22, 0, f.tile(rs.room, minX + x, minY + y));
            World.spawnObject(tile);
            tiles[x][y] = tile;
        }
        level = requirement(Skills.RUNECRAFTING);
    }
    @Override boolean claimsObject(WorldObject o, int option) { return (option == 1 || option == 2) && index(o) != null; }
    /** Flip tiles are stood on. */
    @Override WorldTile approach(Player p, WorldObject o) { return World.isFloorFree(0, o.getX(), o.getY()) ? new WorldTile(o.getX(), o.getY(), 0) : null; }
    private int[] index(WorldObject o) {
        for (int x = 0; x < 5; x++) for (int y = 0; y < 5; y++) if (tiles[x][y] != null && tiles[x][y].matches(o) && tiles[x][y].getId() == o.getId()) return new int[]{x, y};
        return null;
    }
    @Override void object(Player p, WorldObject o, int option) {
        int[] at = index(o);
        if (at == null) return;
        if (option == 1) {
            if (p.getSkills().getLevel(Skills.RUNECRAFTING) < level) { p.sendMessage("You need a Runecrafting level of " + level + " to imbue this tile."); return; }
            xp(p, Skills.RUNECRAFTING);
            flip(at[0], at[1]);
            if (at[0] > 0) flip(at[0] - 1, at[1]);
            if (at[0] < 4) flip(at[0] + 1, at[1]);
            if (at[1] > 0) flip(at[0], at[1] - 1);
            if (at[1] < 4) flip(at[0], at[1] + 1);
        } else {
            p.sendMessage("You force the tile without changing adjacent tiles, and the released energy harms you.");
            hurt(p, 0.2);
            flip(at[0], at[1]);
        }
        if (solved) return;
        int first = tiles[0][0].getId();
        for (int x = 0; x < 5; x++) for (int y = 0; y < 5; y++) if (tiles[x][y].getId() != first) return;
        solve();
    }
    @Override String completeMessage() { return "You hear a click as the last tile flips. All the doors in the room are now unlocked."; }
    private void flip(int x, int y) {
        WorldObject old = tiles[x][y];
        WorldObject next = new WorldObject(old.getId() == GREEN[theme] ? YELLOW[theme] : GREEN[theme], 22, old.getRotation(), old);
        World.spawnObject(next);
        tiles[x][y] = next;
    }
}

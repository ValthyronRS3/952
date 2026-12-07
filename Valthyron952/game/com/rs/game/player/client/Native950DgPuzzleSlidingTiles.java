package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sliding block (RuneScape Wiki, <i>Dungeoneering/Puzzles#Sliding block</i>): "a 3 x 3 grid with 8 blocks and 1 space. Each
 * block has a part of a picture on it. To complete the puzzle, the player must move the blocks to form the picture ... The
 * player must click the proper block to move it into the empty space ... Any player attempting to move an incorrect block
 * ... will suffer damage." Template column 76: the eight "Sliding block" NPCs (2x2, "Move") are theme pieces
 * 12125/12133/12141/12149/12963 + 0..7 on the grid (5,9) (7,9) (9,9) / (5,7) (7,7) (9,7) / (5,5) (7,5) (9,5); the original
 * engine scrambles the solved picture by a random walk of the gap, and the proper block is always the one that undoes the
 * last scrambling move (any other costs 20% of the player's life points).
 */
final class Native950DgPuzzleSlidingTiles extends Native950DgPuzzle {
    static final int[] BASE = {12125, 12133, 12141, 12149, 12963};
    static final int[][] SLOT = {{5, 9}, {7, 9}, {9, 9}, {5, 7}, {7, 7}, {9, 7}, {5, 5}, {7, 5}, {9, 5}};
    static final int[][] MOVES = {{1, 3}, {0, 2, 4}, {1, 5}, {0, 4, 6}, {1, 3, 5, 7}, {2, 4, 8}, {3, 7}, {4, 6, 8}, {5, 7}};
    static int[] npcIds() { int[] out = new int[40]; int n = 0; for (int b : BASE) for (int i = 0; i < 8; i++) out[n++] = b + i; return out; }

    final NPC[] tiles = new NPC[9];
    int free = 8;
    final int[] solveOrder = new int[8];
    int solveIndex;

    Native950DgPuzzleSlidingTiles(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    /** The grid is symmetric under the room's rotation: slot (x, y) is the room tile (x, y) for any rotation (original engine). */
    private WorldTile slot(int i) { return f.tile(rs.room, SLOT[i][0], SLOT[i][1]); }

    /** The original engine puts no ordinary monsters in this room. */
    @Override boolean monsters() { return false; }
    @Override void open() {
        int[] layout = new int[9];
        for (int i = 0; i < 8; i++) layout[i] = BASE[theme] + i;
        boolean[] used = new boolean[9];
        List<Integer> set = new ArrayList<Integer>();
        while (true) {
            for (int m : MOVES[free]) if (!used[m]) set.add(m);
            if (set.isEmpty()) break;
            Collections.shuffle(set, random());
            int next = set.get(0);
            set.clear();
            used[free] = true;
            solveOrder[solveIndex++] = free;
            layout[free] = layout[next];
            layout[next] = 0;
            free = next;
        }
        for (int i = 0; i < 9; i++) if (layout[i] != 0) {
            NPC n = spawnNpcAt(layout[i], slot(i));
            tiles[i] = n;
        }
    }
    private NPC spawnNpcAt(int id, WorldTile t) {
        NPC npc = NPC.createNative950(id, t, 2);
        com.rs.game.World.addNative950Npc(npc); com.rs.game.World.updateEntityRegion(npc); npc.enableNative950Movement();
        Native950World.getInstance().nativeNpcs().add(npc);
        npcs.add(npc); NPCS.put(npc, this);
        return npc;
    }
    @Override boolean claimsNpc(NPC n, int option) { return option == 1 && super.claimsNpc(n, option); }
    @Override void npc(Player p, NPC n, int option) {
        for (int i = 0; i < 9; i++) {
            if (tiles[i] != n) continue;
            p.lock(1);
            if (solveIndex > 0 && i == solveOrder[solveIndex - 1]) {
                solveIndex--;
                WorldTile to = slot(free);
                n.resetWalkSteps();
                n.addWalkSteps(to.getX(), to.getY(), 4, false);
                tiles[free] = n; tiles[i] = null; free = i;
                if (solveIndex == 0 && !solved) solve();
            } else {
                p.sendMessage("You strain your powers of telekenesis, but the tile just doesn't want to go there.");
                hurt(p, 0.2);
            }
            return;
        }
    }
    @Override String completeMessage() { return "You hear a click as a nearby door unlocks."; }
    /** The block that must move next, for acceptance programs. */
    NPC next() { return solveIndex > 0 ? tiles[solveOrder[solveIndex - 1]] : null; }
}

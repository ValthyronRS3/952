package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.ForceMovement;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * Sliding statues (RuneScape Wiki, <i>Dungeoneering/Puzzles#Sliding statues</i>): "This room has eight statues split into four
 * groups. The southern statues will be movable, while the northern statues are stationary ... The southern statues can be
 * pushed with a left-click and pulled with a right-click. The southern statues must be matched with the northern statues
 * to unlock the door ... duplicate the position of the movable statues to the stationary statues, instead of mirroring them."
 * Template column 42 (an open room): the original engine places the stationary pairs in the 5 x 5 areas at (2,9) and (9,9)
 * of the room and the movable pairs in those at (2,2) and (9,2); a movable statue matches when it stands exactly seven
 * tiles south of its stationary twin. Theme statues 10942../10954.. (frozen) to 12952../12956.. (warped).
 */
final class Native950DgPuzzleSlidingStatues extends Native950DgPuzzle {
    static final int[][] INACTIVE = {{10942, 10943, 10944, 10945}, {10946, 10947, 10948, 10949}, {10950, 10951, 10952, 10953}, {12117, 12118, 12119, 12120}, {12952, 12953, 12954, 12955}};
    static final int[][] ACTIVE = {{10954, 10955, 10956, 10957}, {10958, 10959, 10960, 10961}, {10962, 10963, 10964, 10965}, {12121, 12122, 12123, 12124}, {12956, 12957, 12958, 12959}};
    static final int[][] AREA = {{2, 9}, {9, 9}, {2, 2}, {9, 2}};
    static int[] npcIds() { int[] out = new int[40]; int n = 0; for (int t = 0; t < 5; t++) for (int i = 0; i < 4; i++) { out[n++] = INACTIVE[t][i]; out[n++] = ACTIVE[t][i]; } return out; }

    final NPC[] fixed = new NPC[4], movable = new NPC[4];
    final int[][] base = new int[4][];
    private int pending;

    Native950DgPuzzleSlidingStatues(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    private WorldTile room(int x, int y) { return f.tile(rs.room, x, y); }
    @Override void open() {
        int index = 0;
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
            for (int tries = 0; tries < 500; tries++) {
                int ix = AREA[i][0] + random().nextInt(5), iy = AREA[i][1] + random().nextInt(5);
                int ax = AREA[i + 2][0] + random().nextInt(5), ay = AREA[i + 2][1] + random().nextInt(5);
                WorldTile in = room(ix, iy), ac = room(ax, ay);
                if (taken(in) || taken(ac) || ac.transform(0, 7, 0).matches(in)) continue;
                if (!World.isFloorFree(0, in.getX(), in.getY()) || !World.isFloorFree(0, ac.getX(), ac.getY())) continue;
                fixed[index] = spawnAt(INACTIVE[theme][index], in);
                movable[index] = spawnAt(ACTIVE[theme][index], ac);
                base[index] = AREA[i + 2];
                index++;
                break;
            }
        }
    }
    private boolean taken(WorldTile t) {
        for (NPC n : fixed) if (n != null && n.matches(t)) return true;
        for (NPC n : movable) if (n != null && n.matches(t)) return true;
        return false;
    }
    private NPC spawnAt(int id, WorldTile t) {
        NPC npc = NPC.createNative950(id, t, 1);
        World.addNative950Npc(npc); World.updateEntityRegion(npc); npc.enableNative950Movement();
        Native950World.getInstance().nativeNpcs().add(npc);
        npcs.add(npc); NPCS.put(npc, this);
        return npc;
    }
    private int indexOf(NPC n) { for (int i = 0; i < 4; i++) if (movable[i] == n) return i; return -1; }
    @Override boolean claimsNpc(NPC n, int option) { return (option == 1 || option == 3) && indexOf(n) >= 0 && super.claimsNpc(n, option); }
    @Override void npc(Player p, NPC n, int option) {
        int i = indexOf(n);
        if (i < 0) return;
        boolean push = option == 1;
        int dx = push ? n.getX() - p.getX() : p.getX() - n.getX(), dy = push ? n.getY() - p.getY() : p.getY() - n.getY();
        if (Math.abs(dx) + Math.abs(dy) != 1) { p.sendMessage("You need to stand next to the statue to move it."); return; }
        int lx = n.getX() - f.base.getX() - rs.room.x * 16 - base[i][0] + dx, ly = n.getY() - f.base.getY() - rs.room.y * 16 - base[i][1] + dy;
        if (lx < 0 || lx > 4 || ly < 0 || ly > 4) { p.sendMessage("You cannot push the statue there."); return; }
        WorldTile nTarget = n.transform(dx, dy, 0), pTarget = p.transform(dx, dy, 0);
        if (taken(nTarget) || !push && taken(pTarget)) { p.sendMessage("A statue is blocking the way."); return; }
        if (!push && !World.isFloorFree(0, pTarget.getX(), pTarget.getY())) { p.sendMessage("Something is blocking the way."); return; }
        for (Player m : f.members) if (m != p && m.matches(nTarget)) { p.sendMessage("A party member is blocking the way."); return; }
        p.lock(2);
        n.resetWalkSteps();
        n.addWalkSteps(nTarget.getX(), nTarget.getY(), 1, false);
        p.resetWalkSteps();
        p.setNextForceMovement(new ForceMovement(pTarget, 1, dx > 0 ? ForceMovement.EAST : dx < 0 ? ForceMovement.WEST : dy > 0 ? ForceMovement.NORTH : ForceMovement.SOUTH));
        p.setNextAnimation(new Animation(3065));
        pending = 2;
    }
    @Override void tick() { if (pending > 0 && --pending == 0) check(); }
    void check() {
        if (solved) return;
        for (int i = 0; i < 4; i++) if (movable[i] == null || fixed[i] == null || !movable[i].transform(0, 7, 0).matches(fixed[i])) return;
        solve();
    }
}

package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * Levers (RuneScape Wiki, <i>Dungeoneering/Puzzles#Levers</i>): "all of the levers must be pulled. As soon as one of the
 * levers is pulled, all the other levers must be pulled within a certain time. If the levers are not pulled within a
 * certain amount of time, poisonous gas will damage the player(s) and timer and levers will be reset. The more players
 * there are, the less time". The window is the original LeverRoom rule, (6 - d) + (solo ? 23 : 20) / d ticks, and the gas
 * the original 30% hit that spares the centre of the room. Template column 38.
 */
final class Native950DgPuzzleLevers extends Native950DgPuzzle {
    static final int[] SWITCH_UP = {49381, 49382, 49383, 54333, 33675}, SWITCH_DOWN = {49384, 49385, 49386, 54334, 33696};
    static int[] objectIds() { int[] ids = new int[10]; for (int t = 0; t < 5; t++) { ids[t] = SWITCH_UP[t]; ids[5 + t] = SWITCH_DOWN[t]; } return ids; }

    int pulled, ticksLeft = -1;
    final List<WorldObject> down = new ArrayList<WorldObject>();

    Native950DgPuzzleLevers(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override void open() { }
    @Override boolean claimsObject(WorldObject o, int option) { return option == 1 && (o.getId() == SWITCH_UP[theme] || o.getId() == SWITCH_DOWN[theme]); }
    /** A switch is used from the free tile beside it nearest the player. */
    @Override WorldTile approach(Player p, WorldObject o) {
        WorldTile best = null;
        for (int d = 0; d < 4; d++) {
            WorldTile t = new WorldTile(o.getX() + Native950DgLayout.DX[d], o.getY() + Native950DgLayout.DY[d], 0);
            if (f.roomAt(t) != f.roomAt(o) || !World.isFloorFree(0, t.getX(), t.getY())) continue;
            if (best == null || t.getDistance(p) < best.getDistance(p)) best = t;
        }
        return best;
    }
    @Override void object(Player p, WorldObject o, int option) {
        if (solved) { p.sendMessage("The lever doesn't seem to respond."); return; }
        if (o.getId() != SWITCH_UP[theme]) return;
        if (ticksLeft < 0) {
            int size = Math.max(1, f.members.size()), difficulty = Math.max(1, Math.min(f.difficulty, size));
            ticksLeft = (6 - difficulty) + (size == 1 ? 23 : 20) / difficulty;
        }
        WorldObject d = new WorldObject(SWITCH_DOWN[theme], o.getType(), o.getRotation(), o);
        World.spawnObject(d);
        down.add(d);
        if (++pulled >= 5) { ticksLeft = -1; solve(); }
    }
    @Override String completeMessage() { return "As the last lever is pulled, you hear a click. All the doors in the room are now unlocked."; }
    @Override void tick() {
        if (solved || ticksLeft < 0) return;
        if (--ticksLeft > 0) return;
        ticksLeft = -1; pulled = 0;
        for (WorldObject d : down) World.spawnObject(new WorldObject(SWITCH_UP[theme], d.getType(), d.getRotation(), d));
        down.clear();
        WorldTile centre = tile(7, 8);
        for (Player m : inRoom()) {
            m.sendMessage("You hear a loud noise and all the switches toggle back off.");
            if (!m.withinDistance(centre, 2)) hurt(m, 0.3);
        }
    }
}

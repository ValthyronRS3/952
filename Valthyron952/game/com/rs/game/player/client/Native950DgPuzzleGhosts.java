package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ghosts (RuneScape Wiki, <i>Dungeoneering/Puzzles#Ghosts</i>): "This room contains several ghosts who seem to be normal
 * enemies, but one of them contains a spirit ... you must defeat all the ghosts. The ghosts are invincible unless the spirit
 * moves inside them, after which they can be harmed. When the ghost possessing the spirit dies, the spirit will move to the
 * closest ghost. If the ghost is not killed in time, the spirit will move to a random ghost. Unlike the ghosts of the Occult
 * floors, the ghosts here have 50% reduced health and cannot damage the player with their magic attacks, but are capable
 * of doing so with melee. One ghost will have the spirit before it visibly enters a new ghost."
 *
 * <p>Template column 14 (its exits are guardian doors, locked by the puzzle). The original engine's numbers: three ghosts
 * (the occult Ghost family at the floor's level) on random free tiles, the spirit leaving an unkilled host every fifteen
 * ticks (a projectile, graphic 2383, to the next host). The room has no other monsters.</p>
 */
final class Native950DgPuzzleGhosts extends Native950DgPuzzle {
    static final int COUNT = 3, SPIRIT_TICKS = 15, SPIRIT_PROJECTILE = 2383;
    /** Ghosts of live puzzles, for the combat damage hook. */
    static final Map<NPC, Native950DgPuzzleGhosts> GHOSTS = new IdentityHashMap<NPC, Native950DgPuzzleGhosts>();

    final List<NPC> ghosts = new ArrayList<NPC>();
    NPC spirit;
    int clock, moved;

    Native950DgPuzzleGhosts(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override boolean monsters() { return false; }
    @Override void open() {
        Native950DgMonsters.Version v = Native950DgMonsters.family("Ghost", Native950DgMonsters.targetLevel(f.partyCombat(), f.floor, f.high, COUNT, random()));
        if (v == null) { solve(); return; }
        for (int i = 0; i < COUNT; i++) for (int tries = 0; tries < 50; tries++) {
            WorldTile t = tile(1 + random().nextInt(14), 1 + random().nextInt(14));
            if (!World.isFloorFree(0, t.getX(), t.getY())) continue;
            NPC g = f.spawnMonster(rs, v, t, Native950DgMonsters.puzzleGhost(Native950DgMonsters.profile(v.npcId)));
            if (g != null) { ghosts.add(g); GHOSTS.put(g, this); }
            break;
        }
        if (ghosts.isEmpty()) { solve(); return; }
        spirit = ghosts.get(random().nextInt(ghosts.size()));
        moved = clock;
    }
    boolean alive(NPC g) { return g != null && !g.hasFinished() && !g.isDead() && rs.alive.contains(g); }

    /** Damage to a puzzle ghost: none unless the spirit is inside it. */
    static int damage(NPC target, int requested) {
        Native950DgPuzzleGhosts z = GHOSTS.get(target);
        return z == null || z.spirit == target ? requested : 0;
    }

    @Override void tick() {
        clock++;
        if (solved) return;
        List<NPC> living = new ArrayList<NPC>();
        for (NPC g : ghosts) if (alive(g)) living.add(g);
        if (living.isEmpty()) { solve(); return; }
        if (!living.contains(spirit)) { move(closest(spirit, living)); return; }
        if (clock - moved >= SPIRIT_TICKS && living.size() > 1) {
            List<NPC> others = new ArrayList<NPC>(living);
            others.remove(spirit);
            move(others.get(random().nextInt(others.size())));
        }
    }
    private NPC closest(NPC from, List<NPC> living) {
        NPC best = null;
        for (NPC g : living) if (best == null || from != null && dist(from, g) < dist(from, best)) best = g;
        return best;
    }
    private static int dist(WorldTile a, WorldTile b) { return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY())); }
    private void move(NPC to) {
        if (to == null) return;
        WorldTile from = spirit == null ? to : new WorldTile(spirit);
        for (Player m : inRoom()) Native950Projectiles.sendTo(m, from, new WorldTile(to), SPIRIT_PROJECTILE);
        spirit = to; moved = clock;
    }
    @Override void end() { super.end(); for (NPC g : ghosts) GHOSTS.remove(g); }
    @Override String completeMessage() { return "The last ghost fades away. The guardian doors unlock."; }
}

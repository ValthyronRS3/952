package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.game.route.strategy.ObjectStrategy;

/**
 * Reach and gate predicates every quest repeats (FRAMEWORK 9.2, 10, P2, P7). Use them as the {@code guard} of a
 * {@link Native950QuestScript} and inside every {@link Native950QuestExchange} guard: the world can change
 * between a click and the callback that acts on it.
 */
final class Native950QuestReach {
    private Native950QuestReach() { }

    /** Active, alive, unlocked, not stunned, no force movement, no pending teleport, no walk steps, live channel. */
    static boolean ready(Player p) { return Native950SheepShearer.ready(p); }

    /**
     * The player is ready and standing where the router serves this live, visible NPC's options: same plane, within
     * {@code distance} tiles, and the router's own non-combat reach ({@link Native950NpcReach#canInteract}: touching
     * the NPC, or across one counter or booth tile) needs no walk. It matches the route the router walked, so a
     * bartender, shopkeeper or banker served across a counter keeps the conversation open.
     */
    static boolean nearNpc(Player p, NPC n, int distance) {
        return ready(p) && n != null && World.containsNPC(n) && !n.hasFinished() && !n.isDead() && !n.isCantInteract()
                && Native950QuestNpcs.visible(p, n) && p.getPlane() == n.getPlane() && p.withinDistance(n, distance)
                && Native950NpcReach.canInteract(p, n);
    }

    /** Touching the NPC (the 910 contact rule, no counter): for a quest step that must physically reach it. */
    static boolean touchingNpc(Player p, NPC n) {
        return nearNpc(p, n, 16)
                && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new EntityStrategy(n), false) == 0
                && !RouteFinder.lastIsAlternative();
    }

    /** {@link #nearNpc(Player, NPC, int)} at the conversational distance the stream quests use (2 tiles). */
    static boolean nearNpc(Player p, NPC n) { return nearNpc(p, n, 2); }

    /** The object is still the one on the map (not replaced) and the player can use it from where they stand. */
    static boolean beside(Player p, WorldObject o) {
        return ready(p) && o != null && current(o) && (o.getType() >= 4 && o.getType() <= 8 ? onWallTile(p, o) : Native950Mining.inReach(p, o));
    }

    /** The region still holds this exact object instance in its slot. */
    static boolean current(WorldObject o) {
        return o != null && World.getRegion(o.getRegionId()).getObjectWithType(o.getPlane(), o.getXInRegion(), o.getYInRegion(), o.getType()) == o;
    }

    /** A wall decoration (types 4-8) is used from the tile whose wall carries it (Ernest's sconce and levers). */
    static boolean onWallTile(Player p, WorldObject o) {
        return o != null && p.getPlane() == o.getPlane() && p.getX() == o.getX() && p.getY() == o.getY() && !p.hasWalkSteps()
                && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new ObjectStrategy(o), false) == 0;
    }

    /** The controller gate for an NPC option (the router already applies it before {@code interactNpc}; use it for deferred steps). */
    static boolean permitted(Player p, NPC n, int option) {
        switch (option) {
            case 1: return p.getControlerManager().processNPCClick1(n);
            case 2: return p.getControlerManager().processNPCClick2(n);
            case 3: return p.getControlerManager().processNPCClick3(n);
            case 4: return p.getControlerManager().processNPCClick4(n);
            case 5: return p.getControlerManager().processNPCClick5(n);
            default: return false;
        }
    }

    /** True inside the inclusive box on this plane (area checks in afterMovement, identity boxes for wandering NPCs). */
    static boolean inside(WorldTile t, int plane, int minX, int minY, int maxX, int maxY) {
        return t != null && t.getPlane() == plane && t.getX() >= minX && t.getX() <= maxX && t.getY() >= minY && t.getY() <= maxY;
    }

    /** An NPC of this id inside the box: the identity check that keeps a wandering quest NPC valid. */
    static boolean npcIn(NPC n, int id, int plane, int minX, int minY, int maxX, int maxY) {
        return n != null && n.isNative950() && n.getId() == id && inside(n, plane, minX, minY, maxX, maxY);
    }
}

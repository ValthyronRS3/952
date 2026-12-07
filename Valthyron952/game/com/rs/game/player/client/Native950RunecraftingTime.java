package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/**
 * The Time Rune Temple entrance (RS3 wiki "Time altar": "The time ruins is scenery located on the north-western coast of
 * Anachronia", object map 132564 at 3813,4468).
 *
 * The ruins are multiloc 132564 (3x3): varbit forms 132565 "Time ruins [Interact]" (before the enchanted key has been used)
 * and 132566 "Time ruins [Enter]". The 950 map has no placement for them, so they are placed at the wiki tile when the
 * region loads. The first entry needs the enchanted key from Making History or Meeting History; neither quest has a native
 * implementation, so entry is not gated (project rule), and option 1 of either form enters. The temple's own exit portal
 * 132582 (3615,4878,0) is already in the map. Arrivals are verified floor-free tiles beside each end.
 */
final class Native950RunecraftingTime {
    static final int RUINS = 132564, EXIT_PORTAL = 132582;
    static final WorldTile RUINS_TILE = new WorldTile(3813, 4468, 0), EXIT_TILE = new WorldTile(3615, 4878, 0);
    static final WorldTile INSIDE = new WorldTile(3615, 4880, 0), OUTSIDE = new WorldTile(3814, 4467, 0);

    private Native950RunecraftingTime() { }

    private static boolean verified(int id) { return Native950RunecraftingWikiPassAssets.verified("object", id); }
    private static boolean at(WorldObject o, WorldTile t) { return o != null && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }

    static synchronized void populateRegion(int region) {
        if (region != RUINS_TILE.getRegionId() || !verified(RUINS)) return;
        com.rs.game.Region r = World.getRegion(region);
        java.util.List<WorldObject> spawned = r.getSpawnedObjects();
        if (spawned != null) for (WorldObject o : spawned) if (o.getId() == RUINS && at(o, RUINS_TILE)) return;
        for (int x = RUINS_TILE.getX(); x < RUINS_TILE.getX() + 3; x++) for (int y = RUINS_TILE.getY(); y < RUINS_TILE.getY() + 3; y++)
            if (!World.isFloorFree(0, x, y, 1)) return;
        World.spawnObject(new WorldObject(RUINS, 10, 0, RUINS_TILE.getX(), RUINS_TILE.getY(), 0));
    }

    static boolean handles(WorldObject o, int option) {
        return option == 1 && (o != null && o.getId() == RUINS && at(o, RUINS_TILE) && verified(RUINS) || o != null && o.getId() == EXIT_PORTAL && at(o, EXIT_TILE) && verified(EXIT_PORTAL));
    }

    static boolean start(Player p, WorldObject o, int option) {
        if (p == null || !p.isNative950() || !handles(o, option)) return false;
        boolean inward = o.getId() == RUINS;
        if (!Native950Runecrafting.stationary(p) || p.getNextWalkDirection() != -1 || p.hasTeleported() || !Native950Mining.current(o) || !Native950Mining.inReach(p, o)) return false;
        WorldTile arrival = inward ? INSIDE : OUTSIDE; World.getRegion(arrival.getRegionId(), true);
        if (!World.isFloorFree(arrival.getPlane(), arrival.getX(), arrival.getY()) || !p.getControlerManager().processObjectTeleport(arrival)) return false;
        p.getActionManager().forceStop(); if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(new WorldTile(arrival));
        if (inward) Native950RunecraftingProgress.enteredViaAbyss(p, false);
        p.sendMessage("A mysterious force carries you " + (inward ? "into" : "out of") + " the altar.");
        return true;
    }
}

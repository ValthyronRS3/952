package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Paired-cache, encrypted-click regression for the Stronghold's Slayer floor access. */
public final class Native950SlayerStrongholdAcceptance {
    private static int checks;
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950ObjectDestinations.verifyCacheBindings();
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                for (Native950ObjectDestinations.Row row : Native950ObjectDestinations.table().rows()) {
                    if (!row.source.startsWith("Slayer120 Stronghold access:")) continue;
                    WorldObject object = Native950ObjectDestinationsAcceptance.object(row.id, row.x, row.y, row.plane);
                    require(object != null, "Missing Stronghold placement " + row.id);
                    WorldTile stand = beside(object);
                    move(f, stand);
                    f.object(object, 1);
                    for (int i = 0; i < 5; i++) { WorldTasksManager.processTasks(); f.run(1); }
                    require(f.player.matches(row.destination()), "Stronghold click did not travel: " + row.id + " at " + row.x + "," + row.y);
                    require(World.isFloorFree(0, row.destX, row.destY, 1), "Stronghold arrival blocked");
                    // A shifted placement must never acquire this route merely by sharing the id.
                    require(!Native950ObjectDestinations.accepts(new WorldObject(row.id, object.getType(), object.getRotation(), row.x + 10, row.y, row.plane), 1),
                            "Stronghold route accepted an unverified placement");
                    checks++;
                }
                require(checks == 12, "Expected the 12 evidenced Stronghold passages, got " + checks);
                // The reward-gated shortcuts must not become free entry routes as a side effect.
                for (int[] portal : new int[][] {{16150,1863,5238},{16082,2039,5240},{16116,2120,5258},{16050,2365,5212}}) {
                    WorldObject object = Native950ObjectDestinationsAcceptance.object(portal[0], portal[1], portal[2], 0);
                    require(object != null && !Native950ObjectNavigation.accepts(object, 1), "Unverified shortcut portal became usable");
                }
            }
            return null;
        }).get(120, TimeUnit.SECONDS);
        System.out.println("PASS: " + checks + " pinned Stronghold passages via encrypted object clicks; four shortcut portals remain unavailable.");
    }
    private static WorldTile beside(WorldObject object) {
        for (int x = object.getX() - 1; x <= object.getX() + 1; x++)
            for (int y = object.getY() - 1; y <= object.getY() + 1; y++)
                if (World.isFloorFree(0, x, y, 1) && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,
                        x, y, 0, 1, new ObjectStrategy(object), false) == 0 && !RouteFinder.lastIsAlternative())
                    return new WorldTile(x, y, 0);
        throw new IllegalStateException("No reachable approach to " + object.getId());
    }
    private static void move(Native950ProductionUiAcceptance.Fixture f, WorldTile tile) {
        f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
        f.player.setLocation(tile); World.updateEntityRegion(f.player); f.player.loadMapRegions();
        f.player.setClientHasLoadedMapRegion(); f.player.resetMasks(); f.run(2);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}

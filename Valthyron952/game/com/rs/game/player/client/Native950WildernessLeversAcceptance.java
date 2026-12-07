package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Edgeville lever 1814 @ 3090,3474 Pull -> Mage Arena bank ledge 3089,3957.
 * Fails on master: native Pull answered "That object action is not available yet".
 */
public final class Native950WildernessLeversAcceptance {
    private static int checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950WildernessLeversAcceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                WorldTile tile = new WorldTile(3090, 3474, 0);
                World.getRegion(tile.getRegionId(), true);
                WorldObject lever = World.getObjectWithType(tile, 5);
                require(lever != null && lever.getId() == Native950WildernessLevers.LEVER,
                        "Edgeville lever 1814 missing at 3090,3474");
                require(Native950WildernessLevers.acceptsObject(f.player, lever, 1), "Pull not claimed");
                require(!Native950WildernessLevers.acceptsObject(f.player,
                                new WorldObject(1814, 5, 0, 2561, 3311, 0), 1),
                        "Ardougne lever must not use this handler");
                f.player.setLocation(new WorldTile(3090, 3475, 0));
                World.updateEntityRegion(f.player);
                f.player.loadMapRegions();
                f.player.setClientHasLoadedMapRegion();
                String refusal = Native950WildernessLevers.useObject(f.player, lever, 1);
                require(refusal == null, "Edgeville lever refused: " + refusal);
                for (int i = 0; i < 40; i++) {
                    f.run(1);
                    WorldTile pending = f.player.getNextWorldTile();
                    if (pending != null && pending.getX() == 3089 && pending.getY() == 3957) break;
                    if (f.player.getX() == 3089 && f.player.getY() == 3957) break;
                }
                WorldTile at = f.player.getNextWorldTile() != null ? f.player.getNextWorldTile() : f.player;
                require(at.getX() == 3089 && at.getY() == 3957 && at.getPlane() == 0,
                        "Edgeville lever did not reach 3089,3957 (at " + f.player + " pending=" + f.player.getNextWorldTile() + ")");
                checks++;
                System.out.println("PASS: Edgeville 1814 Pull -> 3089,3957");
            }
            return null;
        }).get(120, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " wilderness lever checks");
    }

    static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }
}

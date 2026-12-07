package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Mage Arena wilderness webs 64729 @ 3091,3958 / 3094,3958. Slash (or knife) opens the id+1 gap for
 * a minute. Fails on master: Slash answered "That object action is not available yet".
 */
public final class Native950WildernessWebsAcceptance {
    private static int checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950WildernessWebsAcceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                WorldTile tile = new WorldTile(3091, 3958, 0);
                World.getRegion(tile.getRegionId(), true);
                WorldObject web = World.getObjectWithType(tile, 0);
                require(web != null && web.getId() == 64729, "Mage Arena web 64729 missing at 3091,3958");
                require(Native950WildernessWebs.acceptsObject(f.player, web, 1), "Slash not claimed");
                check("Slash claimed for 64729");

                String refused = Native950WildernessWebs.useObject(f.player, web, 1);
                require(refused != null && refused.toLowerCase().contains("sharp"),
                        "Bare hands must be refused: " + refused);
                check("bare hands refused");

                f.player.getInventory().addItem(new Item(Native950WildernessWebs.KNIFE, 1));
                boolean opened = false;
                for (int i = 0; i < 40 && !opened; i++) {
                    WorldObject live = World.getObjectWithType(tile, 0);
                    if (live == null || live.getId() != 64729) {
                        opened = live != null && live.getId() == 64730;
                        break;
                    }
                    String r = Native950WildernessWebs.slash(f.player, live);
                    require(r == null, "Knife slash refused: " + r);
                    f.run(1);
                    WorldObject after = World.getObjectWithType(tile, 0);
                    if (after != null && after.getId() == 64730) opened = true;
                }
                require(opened, "Web never opened to 64730 after knife slashes");
                check("knife Slash opens web to 64730");

                require(Native950WildernessWebs.acceptsItemOnObject(f.player, web, Native950WildernessWebs.KNIFE),
                        "Knife-on-web not claimed");
                check("knife-on-object claimed");
            }
            return null;
        }).get(120, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " wilderness web checks");
    }

    static void check(String what) {
        checks++;
        System.out.println("PASS: " + what);
    }

    static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }
}

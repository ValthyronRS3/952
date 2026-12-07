package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.item.floor.FloorItem;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Roadmap #14 regression (spawns stream): a region entering the world through the ordinary
 * native spawn listener must end up holding the wiki's Lumbridge egg spawns as native,
 * publicly takeable floor items. Uses only baseline APIs so it can be run against the e92f813
 * classes: there it FAILS ("region drain produced no floor items"), because
 * {@code Native950World.drainSpawnRegions} never called {@code Native950WorldSpawns.populateRegion}.
 *
 * <p>Region 12851 (Lumbridge farms); egg 1944 at 3209,3286 (Fred's pen), 3226,3301 and 3229,3299
 * (the Groats' farm) per the RS3 wiki "Egg" ItemSpawnLines.</p>
 */
public final class Native950WorldSpawnsDrainRegression {
    static final int REGION = 12851, EGG = 1944;
    static final int[][] EGG_TILES = {{3209, 3286}, {3226, 3301}, {3229, 3299}};

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        System.setProperty(Native950SpawnScope.PROPERTY, "0"); // no NPC region is in scope; item spawns are not scoped
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        // Real region entry: the region loads (stage 2) before the listener exists, exactly as a
        // character's first scene does, then enabling data spawns re-announces every loaded
        // region and the world thread drains it on its next tick.
        world.execute(() -> { World.getRegion(REGION, true); world.setDataSpawnsEnabled(true); return null; })
                .get(60, TimeUnit.SECONDS);
        int found = 0;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (System.nanoTime() < deadline) {
            found = world.execute(Native950WorldSpawnsDrainRegression::nativeEggs).get(10, TimeUnit.SECONDS).intValue();
            if (found == EGG_TILES.length) break;
            Thread.sleep(200);
        }
        int finalFound = found;
        int pile = world.execute(() -> { Region r = World.getRegion(REGION); return r.getGroundItems() == null ? 0 : r.getGroundItems().size(); })
                .get(10, TimeUnit.SECONDS).intValue();
        world.execute(() -> { world.setDataSpawnsEnabled(false); return null; }).get(10, TimeUnit.SECONDS);
        if (finalFound != EGG_TILES.length) {
            System.out.println("FAIL: region drain produced no native floor items for region " + REGION
                    + " (native eggs at wiki tiles: " + finalFound + "/" + EGG_TILES.length + ", region pile size " + pile + ")");
            System.exit(1);
        }
        System.out.println("PASS: real region entry through the native spawn listener seeded " + finalFound
                + " native public eggs at the wiki's Lumbridge tiles (region " + REGION + " pile " + pile + ")");
        System.exit(0);
    }

    /** Native (session-visible, takeable) eggs at the wiki tiles, counted from Region storage. */
    static Integer nativeEggs() {
        Region region = World.getRegion(REGION);
        if (region.getGroundItems() == null) return Integer.valueOf(0);
        int found = 0;
        for (int[] tile : EGG_TILES) {
            for (FloorItem item : region.getGroundItems()) {
                if (item.isNative950() && item.getId() == EGG && item.getTile().getPlane() == 0
                        && item.getTile().getX() == tile[0] && item.getTile().getY() == tile[1]
                        && !item.hasOwner() && !item.isInvisible() && item.isPublicTransferAllowed()) { found++; break; }
            }
        }
        return Integer.valueOf(found);
    }
}

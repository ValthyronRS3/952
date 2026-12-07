package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.item.floor.FloorItem;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Roadmap #14 regression (spawns3 stream): the rows the RS3 wiki draws on its own Havenhythe canvas
 * must reach the floor at the tiles this cache uses. Uses only baseline APIs so it can be run against
 * the 6761b31 classes, where it FAILS - there all 87 of those rows are still at their raw wiki
 * coordinates, whose 22 map squares are void, so every one is refused "collision unavailable" and
 * region 13593 receives nothing.
 *
 * <p>Region 13593 (x 3392-3455, y 1600-1663) holds twelve of them: eleven Seaweed 401 from the wiki
 * "Seaweed" Havenhythe/Wendlewick {@code ItemSpawnLine}s and the Sapphire 1607 the "Sapphire"
 * Wendlewick line draws at 4121,3414. The frame correction is (-704,-1792), measured by
 * {@code tools/spawns3/HavenhytheFrameProbe.java} and pinned in
 * {@code resources/native950/world-spawn-frames-950.properties}.</p>
 */
public final class Native950WorldSpawnsFrameRegression {
    static final int REGION = 13593, SEAWEED = 401, SAPPHIRE = 1607;
    static final int[][] TILES = {
            {SAPPHIRE, 3417, 1622}, {SEAWEED, 3406, 1625}, {SEAWEED, 3410, 1621}, {SEAWEED, 3412, 1616},
            {SEAWEED, 3414, 1628}, {SEAWEED, 3417, 1626}, {SEAWEED, 3420, 1628}, {SEAWEED, 3422, 1616},
            {SEAWEED, 3431, 1633}, {SEAWEED, 3436, 1641}, {SEAWEED, 3442, 1612}, {SEAWEED, 3442, 1625}};

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        System.setProperty(Native950SpawnScope.PROPERTY, "0");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> { World.getRegion(REGION, true); world.setDataSpawnsEnabled(true); return null; })
                .get(60, TimeUnit.SECONDS);
        int found = 0;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (System.nanoTime() < deadline) {
            found = world.execute(Native950WorldSpawnsFrameRegression::placed).get(10, TimeUnit.SECONDS).intValue();
            if (found == TILES.length) break;
            Thread.sleep(200);
        }
        int finalFound = found;
        int pile = world.execute(() -> { Region r = World.getRegion(REGION); return r.getGroundItems() == null ? 0 : r.getGroundItems().size(); })
                .get(10, TimeUnit.SECONDS).intValue();
        world.execute(() -> { world.setDataSpawnsEnabled(false); return null; }).get(10, TimeUnit.SECONDS);
        if (finalFound != TILES.length) {
            System.out.println("FAIL: the wiki's Havenhythe canvas rows never reached the floor of region " + REGION
                    + " (native spawns at the corrected tiles: " + finalFound + "/" + TILES.length + ", region pile size " + pile + ")");
            System.exit(1);
        }
        System.out.println("PASS: real region entry seeded " + finalFound + " native public world item spawns at the tiles the wiki's"
                + " Havenhythe canvas maps onto in this cache (region " + REGION + " pile " + pile + ")");
        System.exit(0);
    }

    /** Native, ownerless, publicly takeable spawns at the corrected tiles, counted from Region storage. */
    static Integer placed() {
        Region region = World.getRegion(REGION);
        if (region.getGroundItems() == null) return Integer.valueOf(0);
        int found = 0;
        for (int[] row : TILES) {
            for (FloorItem item : region.getGroundItems()) {
                if (item.isNative950() && item.getId() == row[0] && item.getTile().getPlane() == 0
                        && item.getTile().getX() == row[1] && item.getTile().getY() == row[2]
                        && !item.hasOwner() && !item.isInvisible() && item.isPublicTransferAllowed()) { found++; break; }
            }
        }
        return Integer.valueOf(found);
    }
}

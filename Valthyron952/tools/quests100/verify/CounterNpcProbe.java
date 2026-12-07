package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * QUESTS100 foundation-fix probe: standing city NPCs around Varrock that no free tile touches orthogonally but that the
 * router serves across a counter (candidates for proving Native950QuestTestFixture.approachNpc's counter fallback).
 */
public final class CounterNpcProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        System.setProperty(Native950Cities.OVERLAY_PROPERTY, "true"); System.setProperty(Native950Varrock.OVERLAY_PROPERTY, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            for (int region : new int[]{new WorldTile(3226, 3399, 0).getRegionId(), new WorldTile(3253, 3420, 0).getRegionId(), new WorldTile(3185, 3440, 0).getRegionId(), new WorldTile(3212, 3440, 0).getRegionId()}) {
                World.getRegion(region, true); Native950CityPopulations.populateRegion(region);
            }
            for (NPC n : World.getNPCs()) {
                if (n == null || n.hasFinished()) continue;
                boolean adjacentFree = false;
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++)
                    if (Math.abs(dx) + Math.abs(dy) == 1 && World.isFloorFree(n.getPlane(), n.getX() + dx, n.getY() + dy, 1)) adjacentFree = true;
                if (adjacentFree) continue;
                int across = 0; int size = Math.max(1, n.getSize());
                for (int dx = -2; dx <= size + 1; dx++) for (int dy = -2; dy <= size + 1; dy++) {
                    int x = n.getX() + dx, y = n.getY() + dy;
                    if (dx >= -1 && dx <= size && dy >= -1 && dy <= size || !World.isFloorFree(n.getPlane(), x, y, 1)) continue;
                    if (Native950NpcReach.acrossCounter(n.getPlane(), x, y, 1, n.getX(), n.getY(), size)) across++;
                }
                System.out.println("RESULT npc " + n.getId() + " " + n.getName() + " at " + n.getX() + "," + n.getY() + "," + n.getPlane() + " no free orthogonal tile; counter tiles " + across);
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        System.exit(0);
    }
}

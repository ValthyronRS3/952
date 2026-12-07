package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** Read-only placement/landing re-audit of the shipped navigation table after cache upgrades. */
public final class NavigationCurrentCacheAudit {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950ObjectDestinations.verifyCacheBindings();
        int checked = 0, missing = 0, blocked = 0, approaches = 0;
        for (Native950ObjectDestinations.Row row : Native950ObjectDestinations.table().rows()) {
            WorldTile tile = new WorldTile(row.x, row.y, row.plane);
            Region region = World.getRegion(tile.getRegionId(), true);
            WorldObject current = region.getObjectWithSlot(row.plane, row.x & 63, row.y & 63, Region.OBJECT_SLOTS[row.type]);
            boolean placed = row.placed(current);
            if (!placed && row.placedAt(current)) {
                int[] transforms = current.getDefinitions().transforms;
                if (transforms != null) for (int child : transforms) if (child == row.id) placed = true;
                for (Native950ObjectDestinations.Row open : Native950ObjectDestinations.table().rows())
                    if (open.kind == Native950ObjectDestinations.Kind.OPEN && open.placed(current) && open.replace == row.id) placed = true;
            }
            if (!placed) { missing++; System.out.println("MISSING " + row.key() + " map=" + (current == null ? "empty" : current.getId())); }
            if (row.kind.movement() && !free(row.destination())) { blocked++; System.out.println("BLOCKED " + row.key() + " -> " + row.destination()); }
            if (row.hasApproach() && !free(row.approach())) { approaches++; System.out.println("APPROACH " + row.key() + " -> " + row.approach()); }
            checked++;
        }
        System.out.println("AUDIT rows=" + checked + " missing=" + missing + " blockedLandings=" + blocked + " blockedApproaches=" + approaches);
        if (missing + blocked + approaches > 0) throw new IllegalStateException("Current-cache navigation audit found stale rows");
    }

    private static boolean free(WorldTile tile) {
        World.getRegion(tile.getRegionId(), true);
        return World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY(), 1);
    }
}

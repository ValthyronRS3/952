package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** SKILLS11P2 necromancy: read-only scan of the Ungael ritual site (wiki map 5796,6436 plane 2) and the Um site for comparison. */
public final class NecromancyUngaelProbe {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int cx = Integer.parseInt(a[1]), cy = Integer.parseInt(a[2]), radiusRegions = Integer.parseInt(a[3]);
        String filter = a.length > 4 ? a[4].toLowerCase() : "";
        Native950World.getInstance().execute(() -> {
            for (int rx = (cx >> 6) - radiusRegions; rx <= (cx >> 6) + radiusRegions; rx++)
                for (int ry = (cy >> 6) - radiusRegions; ry <= (cy >> 6) + radiusRegions; ry++) {
                    int regionId = (rx << 8) | ry;
                    Collection<WorldObject> objects = World.getRegion(regionId, true).getObjects().values();
                    List<String> rows = new ArrayList<>();
                    for (WorldObject o : objects) {
                        String name = o.getDefinitions().name == null ? "" : o.getDefinitions().name;
                        if (!filter.isEmpty() && !name.toLowerCase().matches(".*(" + filter + ").*")) continue;
                        rows.add("  OBJ " + o.getId() + " '" + name + "' type=" + o.getType() + " rot=" + o.getRotation() + " at " + o.getX() + "," + o.getY() + "," + o.getPlane()
                            + " opts=" + Arrays.toString(o.getDefinitions().options) + (o.getDefinitions().transforms == null ? "" : " transforms=" + o.getDefinitions().transforms.length));
                    }
                    Collections.sort(rows);
                    System.out.println("REGION " + regionId + " (" + rx + "," + ry + ") objects=" + objects.size() + " matched=" + rows.size());
                    for (String r : rows) System.out.println(r);
                }
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
}

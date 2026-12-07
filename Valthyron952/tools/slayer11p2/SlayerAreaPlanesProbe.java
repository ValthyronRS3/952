package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** SKILLS11P2 slayer: per plane, map objects (id:name) and walkable counts inside a box. args: cache x0 x1 y0 y1. */
public final class SlayerAreaPlanesProbe {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int x0 = Integer.parseInt(a[1]), x1 = Integer.parseInt(a[2]), y0 = Integer.parseInt(a[3]), y1 = Integer.parseInt(a[4]);
        Native950World.getInstance().execute(() -> {
            Map<Integer, Map<String, Integer>> objs = new TreeMap<>();
            for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) {
                Region r = World.getRegion((rx << 8) | ry, true);
                List<WorldObject> all = r.getAllObjects(); if (all == null) { System.out.println("no objects in region " + rx + "," + ry); continue; }
                for (WorldObject o : all) {
                    if (o == null || o.getX() < x0 || o.getX() > x1 || o.getY() < y0 || o.getY() > y1) continue;
                    String n; try { n = o.getId() + ":" + com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(o.getId()).name; } catch (RuntimeException e) { n = o.getId() + ":?"; }
                    objs.computeIfAbsent(o.getPlane(), k -> new TreeMap<>()).merge(n, 1, Integer::sum);
                }
            }
            for (int z = 0; z < 4; z++) {
                int walk = 0; for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) if (World.isFloorFree(z, x, y, 1)) walk++;
                System.out.println("PLANE " + z + " walkable=" + walk + " objects=" + objs.get(z));
            }
            return null;
        }).get(900, TimeUnit.SECONDS);
        System.exit(0);
    }
}

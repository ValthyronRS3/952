package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** SKILLS15 hunter: prints a walkability grid ('.' free, '#' blocked) for boxes x0,y0,x1,y1,plane of the real 950 scene. */
public class Native950HunterSkills15Walk {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> {
            for (int i = 1; i < a.length; i++) {
                String[] p = a[i].split(",");
                int x0 = Integer.parseInt(p[0]), y0 = Integer.parseInt(p[1]), x1 = Integer.parseInt(p[2]), y1 = Integer.parseInt(p[3]), z = Integer.parseInt(p[4]);
                for (int x = x0; x <= x1 + 64; x += 64) for (int y = y0; y <= y1 + 64; y += 64) World.getRegion(((Math.min(x, x1) >> 6) << 8) | (Math.min(y, y1) >> 6), true);
                System.out.println("=== " + a[i] + " (rows from y1 down; x from x0)");
                for (int y = y1; y >= y0; y--) {
                    StringBuilder sb = new StringBuilder(String.format("%5d ", y));
                    for (int x = x0; x <= x1; x++) sb.append(World.isFloorFree(z, x, y, 1) ? '.' : '#');
                    System.out.println(sb);
                }
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        System.exit(0);
    }
}

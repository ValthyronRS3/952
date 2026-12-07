package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 slayer: fits a wiki map frame (LocLine mapID pins in a local frame) onto the 950 collision map.
 * args: cache pinsFile xmin xmax ymin ymax plane. pinsFile lines: local x TAB local y. For every origin (ox,oy) with
 * the pins' real tiles inside the window, counts pins on a walkable tile; prints the 8 best origins.
 */
public final class SlayerFrameFitProbe {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        List<int[]> pins = new ArrayList<>();
        for (String l : Files.readAllLines(Paths.get(a[1]))) { if (l.trim().isEmpty()) continue; String[] p = l.trim().split(" +"); pins.add(new int[] {Integer.parseInt(p[0]), Integer.parseInt(p[1])}); }
        int xmin = Integer.parseInt(a[2]), xmax = Integer.parseInt(a[3]), ymin = Integer.parseInt(a[4]), ymax = Integer.parseInt(a[5]), z = Integer.parseInt(a[6]);
        Native950World.getInstance().execute(() -> {
            Set<Integer> mapped = new HashSet<>();
            for (int rx = xmin >> 6; rx <= xmax >> 6; rx++) for (int ry = ymin >> 6; ry <= ymax >> 6; ry++)
                try { java.util.List<?> all = World.getRegion((rx << 8) | ry, true).getAllObjects(); if (all != null && !all.isEmpty()) mapped.add((rx << 8) | ry); } catch (RuntimeException e) { }
            int lx0 = Integer.MAX_VALUE, lx1 = Integer.MIN_VALUE, ly0 = Integer.MAX_VALUE, ly1 = Integer.MIN_VALUE;
            for (int[] p : pins) { lx0 = Math.min(lx0, p[0]); lx1 = Math.max(lx1, p[0]); ly0 = Math.min(ly0, p[1]); ly1 = Math.max(ly1, p[1]); }
            int walk = 0; for (int x = xmin; x <= xmax; x++) for (int y = ymin; y <= ymax; y++) if (mapped.contains(((x >> 6) << 8) | (y >> 6)) && World.isFloorFree(z, x, y, 1)) walk++;
            System.out.println("walkable tiles in window: " + walk + " pins " + pins.size());
            List<int[]> best = new ArrayList<>();
            for (int ox = xmin - lx0; ox + lx1 <= xmax; ox++) for (int oy = ymin - ly0; oy + ly1 <= ymax; oy++) {
                int hit = 0;
                for (int[] p : pins) { int x = p[0] + ox, y = p[1] + oy; if (mapped.contains(((x >> 6) << 8) | (y >> 6)) && World.isFloorFree(z, x, y, 1)) hit++; }
                if (hit * 2 < pins.size()) continue;
                best.add(new int[] {hit, ox, oy});
            }
            best.sort((u, v) -> v[0] - u[0]);
            for (int i = 0; i < Math.min(12, best.size()); i++) System.out.println("FIT hit=" + best.get(i)[0] + "/" + pins.size() + " origin=" + best.get(i)[1] + "," + best.get(i)[2]);
            System.out.println("candidates>=50%: " + best.size());
            return null;
        }).get(900, TimeUnit.SECONDS);
        System.exit(0);
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;

import java.nio.file.Paths;

/** Witch's House probe: ASCII clip map of x0,y0,x1,y1,plane. '#' blocked floor/object, walls drawn as |, -, + ; '.' free. */
public final class WhClipProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] v = args[a].split(",");
            int x0 = Integer.parseInt(v[0]), y0 = Integer.parseInt(v[1]), x1 = Integer.parseInt(v[2]), y1 = Integer.parseInt(v[3]), plane = Integer.parseInt(v[4]);
            World.getRegion(new WorldTile(x0, y0, plane).getRegionId(), true);
            World.getRegion(new WorldTile(x1, y1, plane).getRegionId(), true);
            World.getRegion(new WorldTile(x0, y1, plane).getRegionId(), true);
            World.getRegion(new WorldTile(x1, y0, plane).getRegionId(), true);
            System.out.println("== " + args[a] + "  (x across from " + x0 + ")");
            for (int y = y1; y >= y0; y--) {
                StringBuilder sb = new StringBuilder(String.format("%5d ", y));
                for (int x = x0; x <= x1; x++) {
                    int m = World.getMask(plane, x, y);
                    char c;
                    if ((m & 0x200000) != 0 || (m & 0x100) != 0 || (m & 0x40000) != 0) c = '#';
                    else {
                        boolean n = (m & 0x2) != 0, e = (m & 0x8) != 0, s = (m & 0x20) != 0, w = (m & 0x80) != 0;
                        int walls = (n ? 1 : 0) + (e ? 1 : 0) + (s ? 1 : 0) + (w ? 1 : 0);
                        c = walls == 0 ? ((m & 0x55) != 0 ? 'x' : '.') : walls > 1 ? '+' : (n || s) ? '-' : '|';
                    }
                    sb.append(c);
                }
                System.out.println(sb);
            }
        }
    }
}

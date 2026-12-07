package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;

import java.nio.file.Paths;

/** Witch's House probe: raw clip masks (hex) of x0,y0,x1,y1,plane. */
public final class WhMaskProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String[] v = args[1].split(",");
        int x0 = Integer.parseInt(v[0]), y0 = Integer.parseInt(v[1]), x1 = Integer.parseInt(v[2]), y1 = Integer.parseInt(v[3]), plane = Integer.parseInt(v[4]);
        World.getRegion(new WorldTile(x0, y0, plane).getRegionId(), true);
        World.getRegion(new WorldTile(x1, y1, plane).getRegionId(), true);
        for (int y = y1; y >= y0; y--) {
            StringBuilder sb = new StringBuilder(y + ": ");
            for (int x = x0; x <= x1; x++) sb.append(x).append('=').append(Integer.toHexString(World.getMask(plane, x, y))).append(' ');
            System.out.println(sb);
        }
    }
}

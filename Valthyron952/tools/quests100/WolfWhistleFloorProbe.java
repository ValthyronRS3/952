package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;

import java.nio.file.Paths;

/** Wolf Whistle probe: floor-free answers for candidate tiles given as x,y,plane. */
public final class WolfWhistleFloorProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] v = args[a].split(",");
            int x = Integer.parseInt(v[0]), y = Integer.parseInt(v[1]), plane = Integer.parseInt(v[2]);
            World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
            System.out.println(args[a] + " free=" + World.isFloorFree(plane, x, y, 1));
        }
    }
}

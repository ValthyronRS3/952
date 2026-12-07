package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** SKILLS15 hunter: which region music track the catalogue plays at given tiles. Args: cache x,y ... */
public class Native950HunterSkills15Music {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950RegionMusicCatalog c = new Native950RegionMusicCatalog();
        for (int i = 1; i < a.length; i++) {
            String[] p = a[i].split(",");
            WorldTile t = new WorldTile(Integer.parseInt(p[0]), Integer.parseInt(p[1]), 0);
            Native950RegionMusicCatalog.Track tr = c.lookup(t.getRegionId());
            System.out.println(a[i] + "\tregion=" + t.getRegionId() + "\t" + (tr == null ? "NONE" : tr.name + " (track " + tr.trackId + ")"));
        }
        System.exit(0);
    }
}

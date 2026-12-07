package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** SKILLS11 slayer: loads each candidate spawn tile's region and reports whether the creature's footprint is free. */
public final class SlayerTileProbe {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        List<String> lines = Files.readAllLines(Paths.get(a[1]));
        Native950World.getInstance().execute(() -> {
            for (String l : lines) {
                if (l.isEmpty() || l.startsWith("#")) continue;
                String[] p = l.split("\t");
                int id = Integer.parseInt(p[0]), x = Integer.parseInt(p[1]), y = Integer.parseInt(p[2]), z = Integer.parseInt(p[3]);
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                WorldTile t = new WorldTile(x, y, z);
                String verdict;
                try {
                    World.getRegion(t.getRegionId(), true);
                    boolean free = World.isFloorFree(z, x, y, d.size);
                    boolean any = World.isFloorFree(z, x, y, 1);
                    verdict = free ? "FREE" : any ? "FREE1" : "BLOCKED";
                } catch (RuntimeException e) { verdict = "ERR " + e; }
                System.out.println("TILE\t" + id + "\t" + x + "\t" + y + "\t" + z + "\t" + d.name + "\tsize" + d.size + "\t" + verdict);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
}

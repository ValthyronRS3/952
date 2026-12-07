package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Read-only: which tiles around the City of Um landmarks have a clear footprint for an NPC? */
public final class NecromancyFootprintProbe {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
    static void run() {
        report("troll cave", 1135, 1707, 1, 2, 10);
        report("Kili", 1148, 1807, 1, 1, 4);
        report("Soul Supplies", 1096, 1798, 1, 1, 5);
        report("bank chest", 1150, 1804, 1, 1, 4);
    }
    static void report(String label, int x, int y, int plane, int size, int radius) {
        StringBuilder text = new StringBuilder();
        int found = 0;
        for (int dx = -radius; dx <= radius && found < 40; dx++)
            for (int dy = -radius; dy <= radius && found < 40; dy++) {
                WorldTile tile = new WorldTile(x + dx, y + dy, plane);
                com.rs.game.World.getRegion(tile.getRegionId(), true);
                com.rs.game.World.getRegion(new WorldTile(x + dx + size, y + dy + size, plane).getRegionId(), true);
                if (!Native950MeleeReach.clearFootprint(tile, size)) continue;
                text.append(tile.getX()).append(",").append(tile.getY()).append(" ");
                found++;
            }
        System.out.println("CLEAR size=" + size + " around " + label + " (" + x + "," + y + "," + plane + "): " + text);
    }
}

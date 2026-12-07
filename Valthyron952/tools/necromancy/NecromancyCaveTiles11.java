package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** SKILLS11 necromancy probe (read-only): troll cave openings and clear tiles inside region 4639. */
public final class NecromancyCaveTiles11 {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
    static void run() {
        for (int[] t : new int[][]{{1135, 1707, 1}, {1155, 2024, 0}, {1207, 2014, 0}}) {
            int region = new WorldTile(t[0], t[1], t[2]).getRegionId();
            for (WorldObject o : World.getRegion(region, true).getObjects().values())
                if (o.getId() >= 126997 && o.getId() <= 126999)
                    System.out.println("OBJ " + o.getId() + " at " + o.getX() + "," + o.getY() + "," + o.getPlane()
                            + " type=" + o.getType() + " rot=" + o.getRotation() + " size=" + o.getDefinitions().sizeX + "x" + o.getDefinitions().sizeY);
        }
        for (int[] t : new int[][]{{126998, 1155, 2024, 0}, {126997, 1135, 1707, 1}}) {
            WorldObject target = null;
            for (WorldObject o : World.getRegion(new WorldTile(t[1], t[2], t[3]).getRegionId(), true).getObjects().values())
                if (o.getId() == t[0]) target = o;
            StringBuilder ok = new StringBuilder();
            com.rs.game.player.Player p = com.rs.game.player.Player.createNative950("cave-probe", new WorldTile(t[1], t[2], t[3]), new io.netty.channel.embedded.EmbeddedChannel());
            for (int dx = -6; dx <= 8; dx++) for (int dy = -6; dy <= 8; dy++) {
                p.setLocation(new WorldTile(t[1] + dx, t[2] + dy, t[3]));
                if (Native950Mining.inReach(p, target)) ok.append(t[1] + dx).append(",").append(t[2] + dy).append(" ");
            }
            System.out.println("REACH " + t[0] + ": " + ok);
        }
        clear("outside 126997", 1135, 1707, 1, 1, 5);
        clear("inside 126998", 1155, 2024, 0, 1, 5);
        clear("cave size2", 1180, 2020, 0, 2, 26);
    }
    static void clear(String label, int x, int y, int plane, int size, int radius) {
        StringBuilder text = new StringBuilder();
        int found = 0;
        for (int dy = -radius; dy <= radius; dy += (size == 2 ? 2 : 1))
            for (int dx = -radius; dx <= radius; dx += (size == 2 ? 2 : 1)) {
                WorldTile tile = new WorldTile(x + dx, y + dy, plane);
                World.getRegion(tile.getRegionId(), true);
                World.getRegion(new WorldTile(x + dx + size, y + dy + size, plane).getRegionId(), true);
                if (!Native950MeleeReach.clearFootprint(tile, size)) continue;
                text.append(tile.getX()).append(",").append(tile.getY()).append(" ");
                if (++found % 20 == 0) text.append("\n  ");
            }
        System.out.println("CLEAR size=" + size + " " + label + " (" + found + "): " + text);
    }
}

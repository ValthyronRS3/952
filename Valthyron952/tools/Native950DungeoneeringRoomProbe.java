package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/** Fourth-pass audit probe: inspect Daemonheim room templates at their native 950 map positions. */
public final class Native950DungeoneeringRoomProbe {
    private Native950DungeoneeringRoomProbe() { }

    static String interactive(int cx, int cy) {
        int regionId = ((cx >> 3) << 8) | (cy >> 3);
        Region region = World.getRegion(regionId, true);
        Map<String,Integer> counts = new TreeMap<String,Integer>();
        for (int x = cx * 8; x < cx * 8 + 16; x++) for (int y = cy * 8; y < cy * 8 + 16; y++) {
            WorldObject[] objs = region.getAllObjects(0, x & 63, y & 63);
            if (objs == null) continue;
            for (WorldObject o : objs) {
                if (o == null) continue;
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                if (d == null || d.options == null) continue;
                StringBuilder opt = new StringBuilder();
                for (String s : d.options) if (s != null && !"null".equals(s)) { if (opt.length() > 0) opt.append('/'); opt.append(s); }
                if (opt.length() == 0) continue;
                counts.merge(o.getId() + ":" + d.name + "[" + opt + "]", 1, Integer::sum);
            }
        }
        return counts.toString();
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950MapAreas.verify();
        // chunkX, chunkY, label
        int[][] rooms = {
            {14,624,0},{14,626,0},{14,630,0},{14,632,0}, // rooms used by the current port
            {8,624,0},{8,626,0},{8,630,0},{8,632,0},
            {10,624,0},{12,624,0},{16,624,0},{18,624,0},{20,624,0},{22,624,0},{24,624,0},
            {26,624,0},{28,624,0},{30,624,0},
            {14,628,0},{14,634,0},{14,636,0},{14,638,0},
            {8,240,1},{8,242,1},{8,244,1},{8,246,1},{8,248,1},
            {10,240,1},{10,242,1},{10,244,1},{10,246,1},{10,248,1},
            {8,256,1},{8,258,1},{10,256,1},{10,258,1}
        };
        System.out.println("=== ROOM TEMPLATES chunk|region|area|freeTiles|interactiveObjects");
        for (int[] r : rooms) {
            int cx = r[0], cy = r[1];
            int regionId = ((cx >> 3) << 8) | (cy >> 3);
            Region region = World.getRegion(regionId, true);
            int area = Native950MapAreas.resolvedAreaType(cx, cy);
            int free = 0, total = 0;
            for (int x = cx * 8; x < cx * 8 + 16; x++) for (int y = cy * 8; y < cy * 8 + 16; y++) {
                total++;
                if (World.isFloorFree(0, x, y, 1)) free++;
            }
            System.out.println("chunk(" + cx + "," + cy + ") region" + regionId + " area=" + area
                    + " free=" + free + "/" + total + " objects=" + interactive(cx, cy));
            if (region == null) System.out.println("   (region missing)");
        }
        // Broad sweep: which chunks in the Daemonheim dungeon map squares carry interactive scenery?
        System.out.println("=== SWEEP: interactive-object counts per chunk in the dungeon map squares");
        int[][] squares = {{1,78},{1,79},{1,30},{1,31},{1,32},{1,33},{2,78},{3,78}};
        for (int[] s : squares) {
            int baseCx = s[0] * 8, baseCy = s[1] * 8;
            int chunksWithObjects = 0, doors = 0, skillNodes = 0;
            StringBuilder sample = new StringBuilder();
            for (int cx = baseCx; cx < baseCx + 8; cx++) for (int cy = baseCy; cy < baseCy + 8; cy++) {
                String text = interactive(cx, cy);
                if ("{}".equals(text)) continue;
                chunksWithObjects++;
                if (text.contains("Door[") || text.contains("Guardian door")) doors++;
                if (text.contains("Mine]") || text.contains("[Chop") || text.contains("[Fish")) skillNodes++;
                if (sample.length() < 900) sample.append("\n   (").append(cx).append(',').append(cy).append(") ").append(text);
            }
            System.out.println("square " + s[0] + "," + s[1] + " chunksWithObjects=" + chunksWithObjects
                    + " doorChunks=" + doors + " skillNodeChunks=" + skillNodes + sample);
        }
    }
}

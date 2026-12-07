package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * r6/worldnav read-only probe: for every placement whose options carry a "top"/"bottom" spelling
 * (input: a WorldnavScan scan TSV of staircases and ladders), what Native950ObjectNavigation.stackEnd
 * answers, whether the Destinations table already answers the option, and whether the fallback
 * arrival beside the end piece exists. Usage: WorldnavStackProbe <cache> <scan.tsv>
 */
public class WorldnavStackProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int total = 0, table = 0, resolved = 0, unresolved = 0;
        for (String line : Files.readAllLines(Paths.get(a[1]), StandardCharsets.UTF_8)) {
            if (line.startsWith("#")) continue;
            String[] f = line.split("\t");
            int id = Integer.parseInt(f[0]), x = Integer.parseInt(f[2]), y = Integer.parseInt(f[3]), plane = Integer.parseInt(f[4]);
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (d == null || d.options == null) continue;
            Region region = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
            WorldObject o = null;
            for (int slot = 0; slot < 4; slot++) { WorldObject c = region.getObjectWithSlot(plane, x & 63, y & 63, slot); if (c != null && c.getId() == id) o = c; }
            if (o == null) continue;
            for (int i = 0; i < d.options.length; i++) {
                Native950ObjectNavigation.Kind kind = Native950ObjectNavigation.climbKind(d.options[i]);
                if (kind != Native950ObjectNavigation.Kind.TOP && kind != Native950ObjectNavigation.Kind.BOTTOM) continue;
                total++;
                boolean up = kind == Native950ObjectNavigation.Kind.TOP;
                if (Native950ObjectDestinations.accepts(o, i + 1)) { table++; System.out.println("TABLE " + id + " @" + x + "," + y + "," + plane + " '" + d.options[i] + "'"); continue; }
                int end = Native950ObjectNavigation.stackEnd(o, up);
                if (end >= 0) resolved++; else unresolved++;
                System.out.println((end >= 0 ? "STACK " : "NOSTACK ") + id + " '" + d.name + "' @" + x + "," + y + "," + plane + " '" + d.options[i] + "' -> plane " + end);
            }
        }
        System.out.println("SUMMARY topBottomOptions=" + total + " answeredByTable=" + table + " stackResolved=" + resolved + " noStack=" + unresolved);
    }
}

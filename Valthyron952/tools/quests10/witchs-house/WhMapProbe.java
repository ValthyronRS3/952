package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;

import java.nio.file.Paths;
import java.util.Arrays;

/** Witch's House probe: lists the map objects (all four slots) in boxes given as x0,y0,x1,y1,plane[,filter]. */
public final class WhMapProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] v = args[a].split(",");
            int x0 = Integer.parseInt(v[0]), y0 = Integer.parseInt(v[1]), x1 = Integer.parseInt(v[2]), y1 = Integer.parseInt(v[3]), plane = Integer.parseInt(v[4]);
            String filter = v.length > 5 ? v[5].toLowerCase() : null;
            System.out.println("== box " + args[a]);
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
                WorldTile t = new WorldTile(x, y, plane);
                World.getRegion(t.getRegionId(), true);
                for (int slot = 0; slot <= 3; slot++) {
                    WorldObject o = World.getObjectWithSlot(t, slot);
                    if (o == null || o.getX() != x || o.getY() != y) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    String name = d.name;
                    if (filter != null && (name == null || !name.toLowerCase().contains(filter))) continue;
                    if (filter == null && ("null".equals(name) || name == null) && d.transforms == null && System.getenv("WH_ALL") == null) continue;
                    System.out.println(o.getId() + "\t" + name + "\t" + x + "," + y + "," + plane + "\tslot " + slot + " type " + o.getType() + " rot " + o.getRotation()
                            + "\tsize " + d.getSizeX() + "x" + d.getSizeY() + "\topts " + Arrays.toString(d.options)
                            + (d.transforms != null ? "\ttransforms " + Arrays.toString(d.transforms) + " varbit " + d.configFileId + " varp " + d.configId : ""));
                }
            }
        }
    }
}

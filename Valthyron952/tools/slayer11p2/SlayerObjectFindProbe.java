package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** SKILLS11P2 slayer: finds placed map objects by id. args: cache rxMin rxMax ryMin ryMax id... (region coordinates). */
public final class SlayerObjectFindProbe {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int rx0 = Integer.parseInt(a[1]), rx1 = Integer.parseInt(a[2]), ry0 = Integer.parseInt(a[3]), ry1 = Integer.parseInt(a[4]);
        Set<Integer> ids = new HashSet<>(); for (int i = 5; i < a.length; i++) ids.add(Integer.parseInt(a[i]));
        Native950World.getInstance().execute(() -> {
            for (int rx = rx0; rx <= rx1; rx++) for (int ry = ry0; ry <= ry1; ry++) {
                Region r;
                try { r = World.getRegion((rx << 8) | ry, true); } catch (RuntimeException e) { continue; }
                List<WorldObject> all; try { all = r.getAllObjects(); } catch (RuntimeException e) { continue; }
                if (all != null) for (WorldObject o : all) if (o != null && ids.contains(o.getId()))
                    System.out.println("OBJ\t" + o.getId() + "\t" + o.getX() + "\t" + o.getY() + "\t" + o.getPlane());
                World.getRegions().remove((rx << 8) | ry);
            }
            return null;
        }).get(1800, TimeUnit.SECONDS);
        System.exit(0);
    }
}

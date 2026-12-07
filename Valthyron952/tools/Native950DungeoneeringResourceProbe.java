package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Fourth-pass probe: locate the resource-dungeon entrance objects in the 950 world map and print
 * every placement (id, name, options, tile, plane) so the implementation can pin real coordinates
 * instead of inventing them.
 */
public final class Native950DungeoneeringResourceProbe {
    private Native950DungeoneeringResourceProbe() { }

    /** Every object id whose dump name is "Mysterious entrance" (plus the named Flesh-hatcher one). */
    private static final int[] WANTED = {
        9295, 20415, 52849, 52850, 52851, 52852, 52853, 52855, 52856, 52857, 52858, 52859,
        52860, 52861, 52862, 52863, 64291, 67212, 77579, 89678, 89682, 89697, 94319, 94320,
        95230, 110264, 110265, 111093, 134744, 134745
    };

    private static String options(ObjectDefinitions d) {
        if (d == null || d.options == null) return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < d.options.length; i++) {
            String s = d.options[i];
            if (s == null || "null".equals(s)) continue;
            if (out.length() > 0) out.append('/');
            out.append(i + 1).append(':').append(s);
        }
        return out.toString();
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] wanted = WANTED.clone();
        Arrays.sort(wanted);

        System.out.println("=== DEFINITIONS id|name|options|size|clipType");
        for (int id : wanted) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println(id + "|" + (d == null ? "<null>" : d.name) + "|" + options(d)
                    + "|" + (d == null ? "?" : d.getSizeX() + "x" + d.getSizeY())
                    + "|" + (d == null ? "?" : String.valueOf(d.clipType)));
        }

        System.out.println();
        System.out.println("=== WORLD PLACEMENTS  id|name|option1|x|y|plane|region");
        int squares = 0, present = 0;
        List<String> hits = new ArrayList<String>();
        for (int rx = 0; rx < 128; rx++) {
            for (int ry = 0; ry < 256; ry++) {
                int archiveId = rx | (ry << 7);
                squares++;
                if (!Cache.STORE.getIndexes()[5].fileExists(archiveId, 0)) continue;
                present++;
                int regionId = (rx << 8) | ry;
                Region region;
                try { region = World.getRegion(regionId, true); } catch (RuntimeException failure) { continue; }
                if (region == null) continue;
                for (int plane = 0; plane < 4; plane++)
                    for (int lx = 0; lx < 64; lx++)
                        for (int ly = 0; ly < 64; ly++) {
                            WorldObject[] objs;
                            try { objs = region.getAllObjects(plane, lx, ly); } catch (RuntimeException f) { continue; }
                            if (objs == null) continue;
                            for (WorldObject o : objs) {
                                if (o == null || Arrays.binarySearch(wanted, o.getId()) < 0) continue;
                                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                                hits.add(o.getId() + "|" + (d == null ? "?" : d.name) + "|" + options(d) + "|"
                                        + (rx * 64 + lx) + "|" + (ry * 64 + ly) + "|" + plane
                                        + "|" + regionId + "|type=" + o.getType() + "|rot=" + o.getRotation());
                            }
                        }
                World.getRegions().remove(Integer.valueOf(regionId));
            }
        }
        for (String hit : hits) System.out.println(hit);
        System.out.println("map squares scanned=" + squares + " withLocations=" + present + " placements=" + hits.size());
    }
}

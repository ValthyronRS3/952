import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;

import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Fourth-pass Hunter audit: locate every placement of the Hunter hotspot/scenery object
 * ids in the 950 map (index 5), so the gap report can state which trap methods have real
 * static anchors and where. Read-only; prints one row per placement plus a per-id summary.
 *
 * Run: s4_probe hunter tools/Native950HunterWorldScan.java Native950HunterWorldScan
 */
public class Native950HunterWorldScan {

    /** Hotspot / anchor objects a Hunter method must click, plus the trap morphs for context. */
    private static final int[] WANTED = {
        // deadfall boulders (set-trap + caught morphs) and the rockodile deadfall equivalent
        19205, 19215, 19216, 19217, 19218, 109405, 109406,
        // net-trap young trees (set-trap hotspots)
        19652, 19653, 19663, 19664, 19671, 19672, 19679, 19680,
        // rabbit snaring
        19337, 136978,
        // pitfall
        19227, 19228, 19229, 19231, 19232, 19233, 19234, 19235, 19236,
        // magic box / imp perch
        19220, 19221,
        // tracking burrows and search scenery
        19438, 19439, 19440, 19492, 19493, 19494, 19552, 19553, 19593, 19594,
        19427, 19428, 19429, 19430, 19435, 2996, 19388, 19389, 19390, 19403, 19404, 19405,
        19419, 19420, 3941,
        // skillchompa mounds and charm-sprite / marasamaw anchors
        91228, 91229, 56806, 113932,
        // tortle traps, birdhouse plots, kebbit chute, hunter-area portals
        104011, 136849, 23123, 74630, 74631,
    };

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> wanted = new TreeSet<Integer>();
        for (int id : WANTED) wanted.add(Integer.valueOf(id));
        Map<Integer, List<String>> hits = new LinkedHashMap<Integer, List<String>>();
        for (int id : WANTED) hits.put(Integer.valueOf(id), new ArrayList<String>());

        Field objects = Region.class.getDeclaredField("objects");
        objects.setAccessible(true);
        int regions = 0, found = 0;
        for (int rx = 0; rx < 256; rx++) {
            for (int ry = 0; ry < 256; ry++) {
                int archive = Utils.getMapArchiveId(rx, ry);
                if (archive == -1) continue;
                if (!Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
                int regionId = (rx << 8) | ry;
                Region region;
                try { region = World.getRegion(regionId, true); }
                catch (Throwable broken) { continue; }
                regions++;
                Object map = objects.get(region);
                if (map instanceof Map) {
                    for (Object value : ((Map<?, ?>) map).values()) {
                        WorldObject object = (WorldObject) value;
                        if (!wanted.contains(Integer.valueOf(object.getId()))) continue;
                        found++;
                        hits.get(Integer.valueOf(object.getId())).add(
                                object.getX() + "," + object.getY() + "," + object.getPlane()
                                + " type=" + object.getType() + " rot=" + object.getRotation() + " region=" + regionId);
                    }
                }
                World.getRegions().remove(regionId);
            }
        }

        System.out.println("=== HUNTER HOTSPOT PLACEMENTS  id\tname\toptions\tcount\tregions\tfirst5");
        for (int id : WANTED) {
            List<String> rows = hits.get(Integer.valueOf(id));
            String name = "?", options = "?";
            try {
                ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(id);
                name = definitions == null ? "null" : String.valueOf(definitions.name);
                options = definitions == null ? "null" : Arrays.toString(definitions.options);
            } catch (RuntimeException unavailable) { name = "ERR"; }
            Set<String> regionSet = new TreeSet<String>();
            for (String row : rows) regionSet.add(row.substring(row.lastIndexOf("region=") + 7));
            StringBuilder sample = new StringBuilder();
            for (int i = 0; i < rows.size() && i < 5; i++) sample.append(i == 0 ? "" : " | ").append(rows.get(i));
            System.out.println("HOT\t" + id + "\t" + name + "\t" + options + "\t" + rows.size()
                    + "\t" + regionSet + "\t" + sample);
        }
        System.out.println("DONE regions=" + regions + " placements=" + found);
    }
}

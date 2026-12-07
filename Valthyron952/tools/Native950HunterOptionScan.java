import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;

import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Fourth-pass Hunter audit: scan every placed 950 map object and report the ones whose
 * cache menu names a Hunter trap/track action ("set-trap", "trap", "flush", "check"
 * on a trap-named object...), grouped by id with placement counts and regions. This is
 * how the report proves which trap anchors really exist in the world and where.
 *
 * Run: s4_probe hunter tools/Native950HunterOptionScan.java Native950HunterOptionScan
 */
public class Native950HunterOptionScan {

    private static boolean interesting(ObjectDefinitions definitions) {
        if (definitions == null || definitions.options == null) return false;
        String name = definitions.name == null ? "" : definitions.name.toLowerCase();
        for (String option : definitions.options) {
            if (option == null) continue;
            String value = option.toLowerCase();
            if (value.contains("trap") || value.equals("flush") || value.equals("bait")) return true;
            if ((value.equals("check") || value.equals("investigate") || value.equals("dismantle"))
                    && (name.contains("trap") || name.contains("snare") || name.contains("box")
                        || name.contains("deadfall") || name.contains("boulder") || name.contains("pit"))) return true;
        }
        return name.equals("pit") || name.equals("spiked pit") || name.contains("pitfall");
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Field objects = Region.class.getDeclaredField("objects");
        objects.setAccessible(true);
        Map<Integer, int[]> counts = new TreeMap<Integer, int[]>();
        Map<Integer, TreeSet<Integer>> regionsById = new LinkedHashMap<Integer, TreeSet<Integer>>();
        Map<Integer, String> firstTile = new LinkedHashMap<Integer, String>();
        int regions = 0;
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
                        ObjectDefinitions definitions;
                        try { definitions = ObjectDefinitions.getObjectDefinitions(object.getId()); }
                        catch (RuntimeException unavailable) { continue; }
                        if (!interesting(definitions)) continue;
                        Integer id = Integer.valueOf(object.getId());
                        int[] count = counts.get(id);
                        if (count == null) {
                            counts.put(id, new int[]{1});
                            regionsById.put(id, new TreeSet<Integer>());
                            firstTile.put(id, object.getX() + "," + object.getY() + "," + object.getPlane());
                        } else count[0]++;
                        regionsById.get(id).add(Integer.valueOf(regionId));
                    }
                }
                World.getRegions().remove(regionId);
            }
        }
        System.out.println("=== PLACED HUNTER TRAP ANCHORS  id\tname\toptions\tcount\tregions\tfirstTile");
        for (Map.Entry<Integer, int[]> row : counts.entrySet()) {
            int id = row.getKey().intValue();
            ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("ANCHOR\t" + id + "\t" + definitions.name + "\t" + Arrays.toString(definitions.options)
                    + "\t" + row.getValue()[0] + "\t" + regionsById.get(row.getKey()) + "\t" + firstTile.get(row.getKey()));
        }
        System.out.println("DONE regions=" + regions + " distinct=" + counts.size());
    }
}

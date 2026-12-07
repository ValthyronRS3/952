import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;

import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Fourth-pass Hunter audit: list every distinct interactive object id placed inside the
 * named Hunter areas, so the gap report can identify the pitfall hotspots, polar-kebbit
 * burrows and any other anchor whose id the 910 source never recorded. Read-only.
 *
 * Run: s4_probe hunter tools/Native950HunterRegionDump.java Native950HunterRegionDump
 */
public class Native950HunterRegionDump {

    /** region id -> label (the Hunter areas the wiki names for trap methods). */
    private static final int[][] AREAS = {
        {10029, 0}, {10030, 0}, {10285, 0}, {10284, 0}, {9772, 0}, // Feldip Hunter area (larupia pitfall)
        {11054, 1}, {11055, 1}, {11310, 1}, {11311, 1},            // Karamja Hunter area (graahk pitfall)
        {10810, 2}, {10811, 2},                                    // Rellekka Hunter area (kyatt pitfall)
        {9271, 3}, {9272, 3}, {9527, 3}, {9528, 3},                // Piscatoris Hunter + falconry
        {13616, 4},                                                // Uzer Hunter area
        {10028, 5},                                                // Oo'glog
        {9778, 6},                                                 // Canifis Hunter area
    };
    private static final String[] LABELS = {
        "Feldip", "Karamja", "Rellekka", "Piscatoris", "Uzer", "Oo'glog", "Canifis"
    };

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Field objects = Region.class.getDeclaredField("objects");
        objects.setAccessible(true);
        Map<Integer, Map<Integer, int[]>> perArea = new LinkedHashMap<Integer, Map<Integer, int[]>>();
        Map<Integer, Map<Integer, String>> sample = new LinkedHashMap<Integer, Map<Integer, String>>();
        for (int[] area : AREAS) {
            Integer label = Integer.valueOf(area[1]);
            if (!perArea.containsKey(label)) {
                perArea.put(label, new TreeMap<Integer, int[]>());
                sample.put(label, new LinkedHashMap<Integer, String>());
            }
            Region region;
            try { region = World.getRegion(area[0], true); }
            catch (Throwable broken) { System.out.println("ERR region " + area[0] + " " + broken); continue; }
            Object map = objects.get(region);
            if (!(map instanceof Map)) { World.getRegions().remove(area[0]); continue; }
            for (Object value : ((Map<?, ?>) map).values()) {
                WorldObject object = (WorldObject) value;
                Integer id = Integer.valueOf(object.getId());
                int[] count = perArea.get(label).get(id);
                if (count == null) { perArea.get(label).put(id, new int[]{1}); }
                else count[0]++;
                if (!sample.get(label).containsKey(id))
                    sample.get(label).put(id, object.getX() + "," + object.getY() + "," + object.getPlane());
            }
            World.getRegions().remove(area[0]);
        }
        System.out.println("=== HUNTER AREA INTERACTIVE OBJECTS  area\tid\tname\toptions\tcount\tsample");
        for (Map.Entry<Integer, Map<Integer, int[]>> area : perArea.entrySet()) {
            String label = LABELS[area.getKey().intValue()];
            for (Map.Entry<Integer, int[]> row : area.getValue().entrySet()) {
                int id = row.getKey().intValue();
                ObjectDefinitions definitions;
                try { definitions = ObjectDefinitions.getObjectDefinitions(id); }
                catch (RuntimeException unavailable) { continue; }
                if (definitions == null || definitions.name == null || "null".equals(definitions.name)) continue;
                if (definitions.options == null) continue;
                boolean interactive = false;
                for (String option : definitions.options) if (option != null) interactive = true;
                if (!interactive) continue;
                System.out.println("AREA\t" + label + "\t" + id + "\t" + definitions.name + "\t"
                        + Arrays.toString(definitions.options) + "\t" + row.getValue()[0] + "\t"
                        + sample.get(area.getKey()).get(row.getKey()));
            }
        }
        System.out.println("DONE");
    }
}

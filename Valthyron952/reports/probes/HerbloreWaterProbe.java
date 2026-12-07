import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;

/**
 * Scene census of every candidate water source standing on the paired 950 surface: id, name, options and
 * one reachable example tile per id, so the fourth pass can pin exactly the ids the map really uses.
 */
public class HerbloreWaterProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] areas = {
            {3180, 3400, 3260, 3520},   // Varrock and the Grand Exchange
            {3200, 3200, 3260, 3260},   // Lumbridge
            {2940, 3320, 3060, 3400},   // Falador
            {2880, 3400, 2960, 3500},   // Taverley and Burthorpe
            {2600, 3280, 2700, 3360},   // Ardougne / Catherby fringe
            {3080, 3480, 3140, 3520},   // Edgeville
            {2440, 3080, 2500, 3140}    // Yanille
        };
        Map<Integer,String> names = new TreeMap<>();
        Map<Integer,String> options = new TreeMap<>();
        Map<Integer,List<String>> places = new TreeMap<>();
        for (int[] area : areas) {
            Set<Integer> visited = new TreeSet<>();
            for (int x = area[0]; x <= area[2]; x += 8) for (int y = area[1]; y <= area[3]; y += 8) visited.add(((x >> 6) << 8) | (y >> 6));
            List<WorldObject> objects = new ArrayList<>();
            for (int region : visited) { try { objects.addAll(World.getRegion(region, true).getObjects().values()); } catch (Throwable t) { } }
            for (WorldObject o : objects) {
                if (o.getX() < area[0] || o.getX() > area[2] || o.getY() < area[1] || o.getY() > area[3] || o.getPlane() != 0) continue;
                com.rs.cache.loaders.ObjectDefinitions d = o.getDefinitions();
                String n = d.name == null ? "" : d.name.toLowerCase(Locale.ROOT);
                if (!(n.contains("fountain") || n.contains("sink") || n.contains("pump") || n.equals("well")
                        || n.contains("water") || n.equals("tap") || n.contains("geyser") || n.contains("barrel"))) continue;
                names.put(o.getId(), d.name);
                options.put(o.getId(), Arrays.toString(d.options));
                places.computeIfAbsent(o.getId(), k -> new ArrayList<>()).add(o.getX() + "," + o.getY() + " type=" + o.getType());
            }
        }
        for (int id : names.keySet())
            System.out.println("WATER " + id + "\t" + names.get(id) + "\t" + options.get(id)
                + "\tn=" + places.get(id).size() + "\tat " + places.get(id).get(0));
        System.exit(0);
    }
}

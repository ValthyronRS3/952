import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;

/**
 * Inventory of the passages the option scan CANNOT see: map placements whose BASE definition carries
 * no navigation option at all, but which transform - per varp or varbit - into a child definition
 * that does. The Lumbridge Swamp "Dark hole" (it only becomes climbable once a rope is tied) is the
 * example the roadmap names; this probe answers how many such placements there are, which variable
 * decides each one, and which child carries the option.
 *
 * <p>Output columns: {@code baseId baseName varp varbit transformIndex childId childName childOptions
 * placements sampleTile}. A base definition that already carries a navigation option of its own is
 * skipped: the ordinary scan and the destination table already see those.</p>
 *
 * <p>Usage: {@code NavigationTransformScan <cache> <out.tsv>}</p>
 */
public class NavigationTransformScan {

    static final String[] NAV = { "Climb-up", "Climb up", "Climb-down", "Climb down", "Climb", "Ascend", "Descend",
        "Enter", "Exit", "Go-through", "Walk-through", "Climb-over", "Climb-through", "Climb-into", "Climb-out",
        "Go-down", "Go-up", "Jump-down", "Jump-in", "Jump", "Squeeze-through", "Crawl-through", "Crawl",
        "Descend-into", "Leave", "Walk-up", "Walk up", "Walk-down", "Walk down" };

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<String> nav = new HashSet<String>();
        for (String s : NAV) nav.add(s.toLowerCase(Locale.ROOT));
        Field objects = Region.class.getDeclaredField("objects");
        objects.setAccessible(true);
        Map<Integer, Integer> placements = new HashMap<Integer, Integer>();
        Map<Integer, String> sample = new HashMap<Integer, String>();
        int regions = 0, errors = 0;
        for (int rx = 0; rx < 256; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive == -1 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            int id = (rx << 8) | ry;
            Region region;
            try { region = World.getRegion(id, true); } catch (Throwable broken) { errors++; continue; }
            regions++;
            Object map = objects.get(region);
            if (map instanceof Map) for (Object value : ((Map<?, ?>) map).values()) {
                WorldObject object = (WorldObject) value;
                Integer seen = placements.get(object.getId());
                placements.put(object.getId(), seen == null ? 1 : seen + 1);
                if (seen == null) sample.put(object.getId(), object.getX() + "," + object.getY() + "," + object.getPlane());
            }
            World.getRegions().remove(id);
        }
        PrintWriter out = new PrintWriter(args[1], "UTF-8");
        out.println("# baseId\tbaseName\tvarp\tvarbit\ttransformIndex\tchildId\tchildName\tchildOptions\tplacements\tsampleTile");
        int bases = 0, rows = 0;
        for (Map.Entry<Integer, Integer> entry : new TreeMap<Integer, Integer>(placements).entrySet()) {
            int id = entry.getKey();
            ObjectDefinitions base;
            try { base = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable broken) { continue; }
            if (base == null || base.transforms == null) continue;
            if (carries(base, nav)) continue;
            boolean any = false;
            for (int index = 0; index < base.transforms.length; index++) {
                int child = base.transforms[index];
                if (child <= 0) continue;
                ObjectDefinitions definition;
                try { definition = ObjectDefinitions.getObjectDefinitions(child); } catch (Throwable broken) { continue; }
                if (definition == null || !carries(definition, nav)) continue;
                any = true;
                rows++;
                out.println(id + "\t" + base.name + "\t" + base.configId + "\t" + base.configFileId + "\t" + index
                        + "\t" + child + "\t" + definition.name + "\t" + options(definition) + "\t"
                        + entry.getValue() + "\t" + sample.get(id));
            }
            if (any) bases++;
        }
        String line = "# DONE regions=" + regions + " errors=" + errors + " transformBasesWithNavigationChildren="
                + bases + " rows=" + rows;
        out.println(line);
        out.close();
        System.out.println(line.substring(2));
    }

    static boolean carries(ObjectDefinitions d, Set<String> nav) {
        if (d.options == null) return false;
        for (String option : d.options) if (option != null && nav.contains(option.toLowerCase(Locale.ROOT))) return true;
        return false;
    }

    static String options(ObjectDefinitions d) {
        StringBuilder out = new StringBuilder();
        if (d.options != null) for (int i = 0; i < d.options.length; i++) {
            if (i > 0) out.append('|');
            out.append(d.options[i] == null ? "" : d.options[i]);
        }
        return out.toString();
    }
}

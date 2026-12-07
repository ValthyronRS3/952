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
 * Every option string the 950 map's PLACED objects carry, with how many definitions and how many
 * placements use it. {@code NavigationWorldScan} filters on a hand-written list of navigation verbs,
 * and a verb missing from that list is invisible to every later pass: the two-ended Agility
 * shortcuts the roadmap asks for spell their option "Cross", "Squeeze-past" or "Jump-over", none of
 * which that list holds. This census is the inventory that makes such a gap visible instead of
 * assumed away.
 *
 * <p>Usage: {@code NavigationOptionCensus <cache> <out.tsv>}</p>
 */
public class NavigationOptionCensus {

    static final class Count {
        int placements;
        final TreeSet<Integer> definitions = new TreeSet<Integer>();
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Field field = Region.class.getDeclaredField("objects");
        field.setAccessible(true);
        Map<String, Count> census = new TreeMap<String, Count>();
        Map<Integer, String[]> options = new HashMap<Integer, String[]>();
        int regions = 0, placements = 0, errors = 0;
        for (int rx = 0; rx < 256; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive == -1) continue;
            if (!Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            int id = (rx << 8) | ry;
            Region region;
            try { region = World.getRegion(id, true); } catch (Throwable broken) { errors++; continue; }
            regions++;
            Object map = field.get(region);
            if (map instanceof Map) {
                for (Object value : ((Map<?, ?>) map).values()) {
                    WorldObject object = (WorldObject) value;
                    placements++;
                    String[] o = options.get(object.getId());
                    if (o == null) {
                        ObjectDefinitions d;
                        try { d = ObjectDefinitions.getObjectDefinitions(object.getId()); } catch (Throwable broken) { d = null; }
                        o = d == null || d.options == null ? new String[0] : d.options;
                        options.put(object.getId(), o);
                    }
                    for (String option : o) {
                        if (option == null || option.isEmpty() || "null".equals(option)) continue;
                        String key = option.toLowerCase(Locale.ROOT);
                        Count count = census.get(key);
                        if (count == null) { count = new Count(); census.put(key, count); }
                        count.placements++;
                        count.definitions.add(object.getId());
                    }
                }
            }
            World.getRegions().remove(id);
        }
        PrintWriter out = new PrintWriter(args[1], "UTF-8");
        out.println("# option\tdefinitions\tplacements\tsample ids");
        for (Map.Entry<String, Count> entry : census.entrySet()) {
            Count count = entry.getValue();
            StringBuilder sample = new StringBuilder();
            int n = 0;
            for (int id : count.definitions) { if (n++ == 8) break; if (sample.length() > 0) sample.append(','); sample.append(id); }
            out.println(entry.getKey() + "\t" + count.definitions.size() + "\t" + count.placements + "\t" + sample);
        }
        out.println("# DONE regions=" + regions + " placements=" + placements + " distinctOptions=" + census.size() + " errors=" + errors);
        out.close();
        System.out.println("DONE regions=" + regions + " placements=" + placements + " distinctOptions=" + census.size() + " errors=" + errors);
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;

import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * Prints an enum's key/value pairs straight from the read-only 950 cache (index 17).
 *
 * <pre>
 *   java ... UiDropEnumDump950 &lt;cachePath&gt; &lt;enumId&gt;...
 * </pre>
 *
 * Round 2 of stream uidrops used it on enum 12737 (window id -&gt; interface) to name the docked
 * ability panels the player calls the "mini windows". Read-only.
 */
public final class UiDropEnumDump950 {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i].trim());
            ClientScriptMap map = ClientScriptMap.getMap(id);
            if (map == null || map.getValues() == null) { System.out.println("enum " + id + " ABSENT"); continue; }
            Map<Long, Object> sorted = new TreeMap<Long, Object>(map.getValues());
            System.out.println("enum " + id + " holds " + sorted.size() + " keys");
            for (Map.Entry<Long, Object> e : sorted.entrySet())
                System.out.println("  " + e.getKey() + " -> " + e.getValue());
        }
    }
}

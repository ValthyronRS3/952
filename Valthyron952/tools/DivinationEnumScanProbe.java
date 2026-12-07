import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 divination: lists every cache enum (0..max) whose values contain any of the given ids. Args: <cache> max id1,id2,... */
public class DivinationEnumScanProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int max = Integer.parseInt(args[1]); Set<Long> want = new HashSet<>();
        for (String s : args[2].split(",")) want.add(Long.parseLong(s.trim()));
        for (int id = 0; id <= max; id++) {
            ClientScriptMap m; try { m = ClientScriptMap.getMap(id); } catch (RuntimeException e) { continue; }
            if (m == null || m.getValues() == null) continue;
            for (Map.Entry<Long, Object> e : m.getValues().entrySet())
                if (e.getValue() instanceof Integer && want.contains(((Integer) e.getValue()).longValue())) {
                    System.out.println("enum " + id + " size=" + m.getSize() + " key " + e.getKey() + " -> " + e.getValue() + " values=" + new TreeMap<>(m.getValues()));
                    break;
                }
        }
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/** r7 uifix: every enum whose int values include any of the given ids; also dumps enums 15005/15006. */
public final class EnumValueScanProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        long[] wanted = new long[args.length - 1];
        for (int i = 1; i < args.length; i++) wanted[i - 1] = Long.parseLong(args[i]);
        for (int id : new int[] {15005, 15006}) {
            ClientScriptMap m = ClientScriptMap.getMap(id);
            System.out.println("enum " + id + " keyType=" + m.keyType + " valueType=" + m.valueType + " " + new TreeMap<>(m.getValues()));
        }
        for (int id = 0; id < 60000; id++) {
            ClientScriptMap m;
            try { m = ClientScriptMap.getMap(id); } catch (Throwable t) { continue; }
            if (m == null || m.getValues() == null) continue;
            int hits = 0;
            for (Object v : m.getValues().values()) {
                if (!(v instanceof Number)) continue;
                long x = ((Number) v).longValue();
                for (long w : wanted) if (x == w) hits++;
            }
            if (hits > 0) {
                Map<Long, Object> v = m.getValues();
                String s = new TreeMap<>(v).toString();
                System.out.println("enum " + id + " hits=" + hits + " keyType=" + m.keyType + " valueType=" + m.valueType + " size=" + m.getSize() + " " + (s.length() > 600 ? s.substring(0, 600) + "..." : s));
            }
        }
    }
}

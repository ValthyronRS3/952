import com.rs.cache.Cache;
import com.rs.network.io.InputStream;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;

/** Decode every IF1 component with the getInterface() guard bypassed; prove the parse is exact. */
public final class If1DecodeTest950 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int max = args.length > 1 ? Integer.parseInt(args[1]) : 2200;
        long total=0, ok=0, exact=0, leftover=0, threw=0;
        Map<Integer,Integer> remHist = new TreeMap<>();
        Map<String,Integer> errors = new TreeMap<>();
        Map<Integer,Integer> leftoverByIface = new TreeMap<>();
        for (int id = 0; id < max; id++) {
            int size;
            try { size = Utils.getInterfaceDefinitionsComponentsSize(id); } catch (Throwable t) { continue; }
            if (size <= 0) continue;
            for (int c = 0; c < size; c++) {
                byte[] data;
                try { data = Cache.STORE.getIndexes()[3].getFile(id, c); } catch (Throwable t) { continue; }
                if (data == null || data.length == 0 || data[0] == -1) continue; // IF1 only
                total++;
                IComponentDefinitions def = new IComponentDefinitions();
                def.ihash = c + (id << 16);
                InputStream in = new InputStream(data);
                try {
                    def.decode(in);
                    ok++;
                    int rem = in.getRemaining();
                    if (rem == 0) exact++;
                    else { leftover++; leftoverByIface.merge(id, 1, Integer::sum); remHist.merge(rem, 1, Integer::sum); }
                } catch (Throwable t) {
                    threw++;
                    errors.merge(t.getClass().getSimpleName()+": "+t.getMessage(), 1, Integer::sum);
                }
            }
        }
        System.out.println("IF1 components attempted : " + total);
        System.out.println("decoded without throwing : " + ok);
        System.out.println("  of those, buffer fully consumed (exact parse): " + exact);
        System.out.println("  of those, bytes left over (possible desync)  : " + leftover);
        System.out.println("threw                    : " + threw);
        System.out.println();
        if (!errors.isEmpty()) { System.out.println("-- error kinds --");
            errors.entrySet().stream().sorted((a,b)->b.getValue()-a.getValue()).limit(10)
                .forEach(e -> System.out.println("  " + e.getValue() + "x  " + e.getKey())); }
        System.out.println();
        System.out.println("-- leftover byte-count histogram (top 12) --");
        remHist.entrySet().stream().sorted((a,b)->b.getValue()-a.getValue()).limit(12)
            .forEach(e -> System.out.println("  " + e.getKey() + " bytes left: " + e.getValue() + " components"));
        if (!leftoverByIface.isEmpty()) { System.out.println();
            System.out.println("-- interfaces with leftover bytes (top 15) --");
            leftoverByIface.entrySet().stream().sorted((a,b)->b.getValue()-a.getValue()).limit(15)
                .forEach(e -> System.out.println("  iface " + e.getKey() + ": " + e.getValue() + " components")); }
    }
}

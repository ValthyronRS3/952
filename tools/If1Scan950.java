import com.rs.cache.Cache;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;

/** Scan interface index 3: which interfaces are IF1 (legacy) vs IF3, by the data[0]==-1 marker. */
public final class If1Scan950 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int max = args.length > 1 ? Integer.parseInt(args[1]) : 2200;
        List<Integer> if1 = new ArrayList<>(), if3 = new ArrayList<>(), mixed = new ArrayList<>(), empty = new ArrayList<>();
        long if1Comps = 0, if3Comps = 0;
        for (int id = 0; id < max; id++) {
            int size;
            try { size = Utils.getInterfaceDefinitionsComponentsSize(id); } catch (Throwable t) { continue; }
            if (size <= 0) { continue; }
            int legacy = 0, modern = 0;
            for (int i = 0; i < size; i++) {
                byte[] data;
                try { data = Cache.STORE.getIndexes()[3].getFile(id, i); } catch (Throwable t) { continue; }
                if (data == null || data.length == 0) continue;
                if (data[0] == -1) modern++; else legacy++;
            }
            if1Comps += legacy; if3Comps += modern;
            if (legacy > 0 && modern > 0) mixed.add(id);
            else if (legacy > 0) if1.add(id);
            else if (modern > 0) if3.add(id);
            else empty.add(id);
        }
        System.out.println("interfaces scanned (0.." + (max-1) + ")");
        System.out.println("pure IF3 interfaces : " + if3.size() + "  (" + if3Comps + " components)");
        System.out.println("pure IF1 interfaces : " + if1.size() + "  (" + if1Comps + " components)");
        System.out.println("MIXED if1+if3      : " + mixed.size() + "  " + mixed);
        System.out.println("declared but empty : " + empty.size());
        System.out.println();
        System.out.println("IF1 interface ids: " + if1);
    }
}

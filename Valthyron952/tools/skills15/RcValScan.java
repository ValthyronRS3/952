import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 runecrafting: list enums (index 17) and structs (index 22) holding any int value in lo..hi (args lo hi). */
public class RcValScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        long lo = Long.parseLong(args[1]), hi = Long.parseLong(args[2]);
        com.rs.cache.filestore.store.Index en = Cache.STORE.getIndexes()[17];
        for (int a = 0; a <= en.getLastArchiveId(); a++) {
            if (!en.archiveExists(a)) continue;
            for (int f = 0; f < 256; f++) {
                if (en.getFile(a, f) == null) continue;
                int id = (a << 8) | f; ClientScriptMap m;
                try { m = ClientScriptMap.getMap(id); } catch (Throwable t) { continue; }
                if (m == null || m.getValues() == null) continue;
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<Long, Object> e : m.getValues().entrySet())
                    if (e.getValue() instanceof Integer && (Integer) e.getValue() >= lo && (Integer) e.getValue() <= hi) sb.append(' ').append(e.getKey()).append("->").append(e.getValue());
                    else if (e.getValue() instanceof Long && (Long) e.getValue() >= lo && (Long) e.getValue() <= hi) sb.append(' ').append(e.getKey()).append("->").append(e.getValue());
                if (sb.length() > 0) System.out.println("enum\t" + id + "\tsize=" + m.getSize() + "\t" + sb);
            }
        }
        com.rs.cache.filestore.store.Index st = Cache.STORE.getIndexes()[22];
        for (int a = 0; a <= st.getLastArchiveId(); a++) {
            if (!st.archiveExists(a)) continue;
            for (int f = 0; f < 32; f++) {
                if (st.getFile(a, f) == null) continue;
                int id = (a << 5) | f; GeneralRequirementMap m;
                try { m = GeneralRequirementMap.getMap(id); } catch (Throwable t) { continue; }
                if (m == null || m.getValues() == null) continue;
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<Long, Object> e : m.getValues().entrySet())
                    if (e.getValue() instanceof Integer && (Integer) e.getValue() >= lo && (Integer) e.getValue() <= hi) sb.append(' ').append(e.getKey()).append("->").append(e.getValue());
                if (sb.length() > 0) System.out.println("struct\t" + id + "\t" + sb + "\tall=" + m.getValues());
            }
        }
    }
}

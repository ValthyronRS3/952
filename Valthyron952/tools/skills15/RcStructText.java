import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 runecrafting: structs (index 22) holding a string param that contains the given text (case-insensitive). */
public class RcStructText {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String needle = args[1].toLowerCase(Locale.ROOT);
        com.rs.cache.filestore.store.Index st = Cache.STORE.getIndexes()[22];
        for (int a = 0; a <= st.getLastArchiveId(); a++) {
            if (!st.archiveExists(a)) continue;
            for (int f = 0; f < 32; f++) {
                if (st.getFile(a, f) == null) continue;
                int id = (a << 5) | f; GeneralRequirementMap m;
                try { m = GeneralRequirementMap.getMap(id); } catch (Throwable t) { continue; }
                if (m == null || m.getValues() == null) continue;
                for (Object v : m.getValues().values())
                    if (v instanceof String && ((String) v).toLowerCase(Locale.ROOT).contains(needle)) { System.out.println("struct\t" + id + "\t" + m.getValues()); break; }
            }
        }
        System.exit(0);
    }
}

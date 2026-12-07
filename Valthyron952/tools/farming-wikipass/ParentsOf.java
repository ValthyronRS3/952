import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Base objects whose morph table contains any of the given child ids; prints each base's full distinct-name summary. */
public class ParentsOf {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Set<Integer> want = new HashSet<>();
        for (int i = 1; i < a.length; i++) want.add(Integer.parseInt(a[i]));
        int max = Cache.STORE.getIndexes()[16].getLastArchiveId() * 256 + 256;
        for (int id = 0; id < max; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.transforms == null) continue;
            boolean hit = false;
            for (int t : d.transforms) if (want.contains(t)) hit = true;
            if (!hit) continue;
            LinkedHashSet<String> names = new LinkedHashSet<>();
            for (int t : d.transforms) if (t >= 0) { try { ObjectDefinitions m = ObjectDefinitions.getObjectDefinitions(t); if (m.name != null) names.add(m.name + Arrays.toString(m.options)); } catch (Throwable x) { } }
            int varp = -1; try { if (d.configFileId >= 0) varp = VarBitDefinitions.getClientVarpBitDefinitions(d.configFileId).baseVar; } catch (Throwable x) { }
            System.out.println("BASE\t" + id + "\tvarbit=" + d.configFileId + "\tvarp=" + varp + "\tconfig=" + d.configId + "\tmorphs=" + d.transforms.length + "\t" + names);
        }
    }
}

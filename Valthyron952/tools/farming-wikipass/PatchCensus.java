import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Every object whose morph table contains a Rake option: base id, varbit, patch name, distinct crop names. */
public class PatchCensus {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int max = Cache.STORE.getIndexes()[16].getLastArchiveId() * 256 + 256;
        for (int id = 0; id < max; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.transforms == null || d.transforms.length < 4) continue;
            boolean rake = false; LinkedHashSet<String> names = new LinkedHashSet<>();
            for (int t : d.transforms) {
                if (t < 0) continue;
                ObjectDefinitions m;
                try { m = ObjectDefinitions.getObjectDefinitions(t); } catch (Throwable x) { continue; }
                if (m == null || !m.loaded) continue;
                if (m.options != null) for (String o : m.options) if ("Rake".equals(o)) rake = true;
                if (m.name != null && !m.name.equals("null")) names.add(m.name);
            }
            if (!rake) continue;
            int varp = -1;
            try { if (d.configFileId >= 0) varp = VarBitDefinitions.getClientVarpBitDefinitions(d.configFileId).baseVar; } catch (Throwable ignored) {}
            System.out.println("PATCH\t" + id + "\tvarbit=" + d.configFileId + "\tvarp=" + (d.configFileId >= 0 ? varp : d.configId) + "\tmorphs=" + d.transforms.length + "\tsize=" + d.sizeX + "x" + d.sizeY + "\t" + names);
        }
    }
}

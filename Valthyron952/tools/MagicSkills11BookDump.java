import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.*;

/** skills11 magic: dump every enum 6740 row whose book (2871) is not the standard one, with all params. */
public class MagicSkills11BookDump {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        RS3ClientScriptMap book = RS3ClientScriptMap.getMap(6740);
        TreeMap<Long, Object> keys = new TreeMap<Long, Object>();
        for (Map.Entry<Long, Object> e : book.getValues().entrySet()) keys.put(e.getKey(), e.getValue());
        for (Map.Entry<Long, Object> e : keys.entrySet()) {
            if (!(e.getValue() instanceof Integer)) continue;
            int id = (Integer) e.getValue();
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(id);
            if (m == null || m.getValues() == null) continue;
            Object b = m.getValues().get(2871L);
            int bk = b instanceof Integer ? (Integer) b : -1;
            if (a.length > 1 && !a[1].contains("," + bk + ",")) continue;
            System.out.println("row " + e.getKey() + " struct " + id + " book " + bk + " " + new TreeMap<Long, Object>(m.getValues()));
        }
    }
}

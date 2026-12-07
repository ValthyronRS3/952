import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.*;
/** SKILLS11P2 magic: dump every param of the enum 6740 spell structs whose names match args[1..]. */
public class MagicStructDump {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        RS3ClientScriptMap book = RS3ClientScriptMap.getMap(6740);
        for (Map.Entry<Long, Object> e : new TreeMap<Long,Object>(book.getValues()).entrySet()) {
            if (!(e.getValue() instanceof Integer)) continue;
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap((Integer) e.getValue());
            if (m == null || m.getValues() == null) continue;
            Object n = m.getValues().get(2794L);
            boolean want = a.length == 1;
            for (int i = 1; i < a.length; i++) if (String.valueOf(n).toLowerCase().contains(a[i].toLowerCase())) want = true;
            if (!want) continue;
            System.out.println("slot " + e.getKey() + " struct " + e.getValue() + " " + new TreeMap<Long,Object>(m.getValues()));
        }
    }
}

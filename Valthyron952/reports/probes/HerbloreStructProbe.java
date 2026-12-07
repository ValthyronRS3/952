import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;

/** Decodes the alternative-ingredient structs used by Herblore records (params 2600..3000). */
public class HerbloreStructProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int s : new int[]{36711, 25676, 36663, 41120, 18798, 19271, 44638, 14977, 36925, 36927}) {
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(s);
            StringBuilder sb = new StringBuilder("STRUCT " + s + ": ");
            for (int p = 2600; p < 3000; p++) { int v = m.getIntValue(p); if (v != 0 && v != -1) sb.append(p).append('=').append(v).append('(').append(name(v)).append(") "); }
            System.out.println(sb);
        }
    }
    static String name(int id) { try { ItemDefinitions d = ItemDefinitions.getItemDefinitions(id); return d != null && d.loaded ? d.name : "?"; } catch (Throwable t) { return "?"; } }
}

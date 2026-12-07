import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
public final class ParamProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int k = 1; k < a.length; k++) {
            int id = Integer.parseInt(a[k]);
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder sb = new StringBuilder(id + " '" + d.name + "' opts=" + java.util.Arrays.toString(d.inventoryOptions) + " ");
            for (int p = 2600; p < 3000; p++) { int v = d.getCSOpcode(p, Integer.MIN_VALUE); if (v != Integer.MIN_VALUE) sb.append(p).append('=').append(v).append(' '); }
            System.out.println(sb);
        }
    }
}

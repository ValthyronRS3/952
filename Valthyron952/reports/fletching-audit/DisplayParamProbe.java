import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
public final class DisplayParamProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int id : new int[]{52,34672,34673,34674,34675,34676,34677,41378,63267,63268,47549,58101,2864,25601,25982,17742}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder sb = new StringBuilder(id + " '" + d.name + "' ");
            for (int p = 2640; p < 3000; p++) { int v = d.getCSOpcode(p, Integer.MIN_VALUE); if (v != Integer.MIN_VALUE) sb.append(p).append('=').append(v).append(' '); }
            for (int p : new int[]{7801,7802,7803,4085,4086,4087}) { int v = d.getCSOpcode(p, Integer.MIN_VALUE); if (v != Integer.MIN_VALUE) sb.append(p).append('=').append(v).append(' '); }
            System.out.println(sb);
        }
    }
}

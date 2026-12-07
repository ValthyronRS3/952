import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
public class PofNpcVarbitScan {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int lo = Integer.parseInt(a[1]), hi = Integer.parseInt(a[2]);
        for (int id = 0; id < 40000; id++) {
            try { NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id); if (d != null && d.transformTo != null && d.varbitId >= lo && d.varbitId <= hi) System.out.println(id + " vb " + d.varbitId + " size " + d.size + " len " + d.transformTo.length); } catch (Throwable t) { }
        }
    }
}

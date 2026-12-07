import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
public class PofVarbits {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int k = 1; k < a.length; k++) {
            int lo, hi; String s = a[k];
            if (s.contains("-")) { lo = Integer.parseInt(s.split("-")[0]); hi = Integer.parseInt(s.split("-")[1]); } else lo = hi = Integer.parseInt(s);
            for (int id = lo; id <= hi; id++) {
                try { VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
                    System.out.println("VB " + id + " varp=" + d.baseVar + " bits=" + d.startBit + "-" + d.endBit);
                } catch (Throwable t) { System.out.println("VB " + id + " ERR " + t); }
            }
        }
    }
}

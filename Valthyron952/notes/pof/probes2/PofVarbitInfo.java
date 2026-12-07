import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;

/** Prints domain, base var and bit range of the given varbits (ranges a-b allowed). */
public final class PofVarbitInfo {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            int lo, hi;
            if (a[i].contains("-")) { String[] r = a[i].split("-"); lo = Integer.parseInt(r[0]); hi = Integer.parseInt(r[1]); } else lo = hi = Integer.parseInt(a[i]);
            for (int id = lo; id <= hi; id++) {
                VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
                System.out.println("varbit " + id + " domain " + d.varDomain + " base " + d.baseVar + " bits " + d.startBit + ".." + d.endBit);
            }
        }
    }
}

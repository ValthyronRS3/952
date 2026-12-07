import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;

/** Lists every varbit of domain 5 (obj vars) with base var and bit range. */
public final class PofObjVarbits {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int last = Cache.STORE.getIndexes()[2].getLastFileId(69);
        for (int id = 0; id <= last; id++) {
            VarBitDefinitions d;
            try { d = VarBitDefinitions.getClientVarpBitDefinitions(id); } catch (RuntimeException e) { continue; }
            if (d.varDomain == 5) System.out.println("varbit " + id + " base " + d.baseVar + " bits " + d.startBit + ".." + d.endBit);
        }
    }
}

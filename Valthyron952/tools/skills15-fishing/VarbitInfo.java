import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
/** SKILLS15 fishing: varbit definitions (domain, base var, bits). */
public class VarbitInfo {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (String s : a[1].split(",")) { int id = Integer.parseInt(s.trim()); VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
            System.out.println("varbit\t" + id + "\tdomain=" + d.varDomain + "\tbase=" + d.baseVar + "\tbits=" + d.startBit + ".." + d.endBit + "\tabsent=" + d.isAbsent()); }
    }
}

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.VarBitDefinitions;

import java.nio.file.Paths;

/** Lists every varbit whose base varp is one of the ids named on the command line. Read-only. */
public final class UiDropVarpBits950 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index index = Cache.STORE.getIndexes()[2];
        int last = index.getLastFileId(69);
        for (int i = 1; i < args.length; i++) {
            int varp = Integer.parseInt(args[i].trim());
            StringBuilder out = new StringBuilder("varp " + varp + ":");
            for (int b = 0; b <= last; b++) {
                if (!index.fileExists(69, b)) continue;
                VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(b);
                if (d != null && d.baseVar == varp) out.append(" ").append(b).append("[").append(d.startBit).append("..").append(d.endBit).append("]");
            }
            System.out.println(out);
        }
    }
}

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.player.client.ui.Native950CacheReader;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/** Cache facts for every id the live session dropped. Read-only. */
public final class UiDropsProbe950 {

    static final int[] VARPS = {1029,1030,1031,1032,1033,1034,1035,1037,1038,1039,
            711,712,713,714,715,716,717,718,722,895,3561,3562,3563,3596,10348};
    static final int[] VARBITS = {1899, 38915};
    static final int[] VARCS = {2360,779,2911,5886,5887,5888,5889,5890,5891,5892,5893,5894,5895,5896,
            5897,5898,5899,5900,5901,5902,5903,5904,5905,5906};
    static final int[] SCRIPTS = {1211,150,695,1364,6992,7808,8178,8862,10624,143,3087,7774};
    static final int[] IFACES = {620,1448,1265,1430,1464,1462,1477,1466,1436};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950CacheReader reader = new Native950CacheReader.Flat();
        Index varbitIndex = Cache.STORE.getIndexes()[2];
        int lastVarbit = varbitIndex.getLastFileId(69);
        System.out.println("== VARPS (2/60) ==");
        for (int id : VARPS) {
            boolean exists = reader.fileExists(2, 60, id);
            List<String> bits = new ArrayList<String>();
            if (exists) {
                for (int b = 0; b <= lastVarbit; b++) {
                    if (!varbitIndex.fileExists(69, b)) continue;
                    VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(b);
                    if (d != null && d.baseVar == id) bits.add(b + "[" + d.startBit + ".." + d.endBit + "]");
                }
            }
            System.out.println("varp " + id + " exists=" + exists + " varbitsOnIt=" + bits);
        }
        System.out.println("== VARBITS (2/69) ==");
        for (int id : VARBITS) {
            int[] d = reader.varbit(id);
            System.out.println("varbit " + id + (d == null ? " ABSENT" : " base=" + d[0] + " bits=" + d[1] + ".." + d[2]));
        }
        System.out.println("== VARCS (no cache record; existence unknowable from the cache) ==");
        for (int id : VARCS) System.out.println("varc " + id + " (client-side only)");
        System.out.println("== SCRIPTS (index 12) ==");
        for (int id : SCRIPTS) {
            boolean exists = reader.groupExists(12, id);
            System.out.println("script " + id + " exists=" + exists
                    + (exists ? " files=" + reader.fileCount(12, id) + " sha256=" + reader.sha256(12, id, 0) : ""));
        }
        System.out.println("== INTERFACES (index 3) ==");
        for (int id : IFACES) {
            boolean exists = reader.groupExists(3, id);
            System.out.println("interface " + id + " exists=" + exists + (exists ? " files=" + reader.fileCount(3, id) : ""));
        }
        System.out.println("varbit index last file = " + lastVarbit);
        System.out.println("sha helper ok: " + Native950Bindings.sha256(new byte[] {1}).substring(0, 8));
    }
}

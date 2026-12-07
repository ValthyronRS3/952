import com.rs.cache.Cache;
import java.nio.file.Paths;

/** Elemental Workshop I: which client scripts carry the quest varp 2675 or its varbits 13254-13265 as an operand (id<<8 or plain). */
public final class EwScriptScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] ids = new int[14];
        for (int i = 0; i < 12; i++) ids[i] = 13254 + i;
        ids[12] = 2675; ids[13] = 13675;
        com.rs.cache.filestore.store.Index idx = Cache.STORE.getIndexes()[12];
        int last = idx.getLastArchiveId();
        for (int s = 0; s <= last; s++) {
            byte[] d;
            try { d = idx.getFile(s, 0); } catch (Throwable t) { continue; }
            if (d == null) continue;
            for (int id : ids) {
                for (int form = 0; form < 2; form++) {
                    int v = form == 0 ? id << 8 : id;
                    for (int i = 0; i + 4 <= d.length; i++) {
                        int w = (d[i] & 255) << 24 | (d[i + 1] & 255) << 16 | (d[i + 2] & 255) << 8 | (d[i + 3] & 255);
                        if (w == v) { System.out.println("script " + s + " has " + id + (form == 0 ? " <<8" : " plain") + " at " + i); break; }
                    }
                }
            }
        }
        System.exit(0);
    }
}

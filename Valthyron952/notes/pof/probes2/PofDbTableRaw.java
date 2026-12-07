import com.rs.cache.Cache;
import java.nio.file.Paths;

/** Raw bytes of dbtable definitions (index 2 archive 40) for the given ids, plus the archive's last file id. */
public final class PofDbTableRaw {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        System.out.println("LAST " + Cache.STORE.getIndexes()[2].getLastFileId(40));
        for (int i = 1; i < a.length; i++) {
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(40, Integer.parseInt(a[i]));
            StringBuilder s = new StringBuilder("RAW " + a[i] + " ");
            if (raw == null) s.append("null"); else for (byte b : raw) s.append(String.format("%02x", b & 0xff));
            System.out.println(s);
        }
    }
}

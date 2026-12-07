import com.rs.cache.Cache;
import java.nio.file.Paths;

/** SKILLS15 runecrafting: print dbrows (index 2 archive 41) whose raw bytes contain the given ASCII text. */
public class RcDbScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String needle = args[1];
        com.rs.cache.filestore.store.Index idx = Cache.STORE.getIndexes()[2];
        int last = idx.getLastFileId(41);
        for (int row = 0; row <= last; row++) {
            byte[] d = idx.getFile(41, row); if (d == null) continue;
            String s = new String(d, "ISO-8859-1");
            if (!s.contains(needle)) continue;
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < Math.min(d.length, 120); i++) hex.append(String.format("%02x", d[i] & 0xff));
            System.out.println("row\t" + row + "\tlen=" + d.length + "\t" + s.replaceAll("[^ -~]", ".") + "\t" + hex);
        }
    }
}

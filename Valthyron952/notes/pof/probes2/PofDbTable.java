import com.rs.cache.Cache;
import com.rs.cache.loaders.DBRow;
import java.nio.file.Paths;
import java.util.*;

/** Dumps every row of the given dbtables (table id = the opcode-4 header byte of the row). */
public final class PofDbTable {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Set<Integer> tables = new HashSet<>();
        for (int i = 1; i < a.length; i++) tables.add(Integer.parseInt(a[i]));
        int last = Cache.STORE.getIndexes()[2].getLastFileId(41);
        for (int id = 0; id <= last; id++) {
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(41, id);
            if (raw == null || raw.length < 2 || (raw[0] & 0xff) != 4) continue;
            int b = raw[1] & 0xff, table = b < 128 ? b : ((raw[1] & 0xff) << 8 | (raw[2] & 0xff)) - 32768;
            if (!tables.contains(table)) continue;
            DBRow r = DBRow.getDBRow(id);
            StringBuilder s = new StringBuilder("T" + table + " ROW " + id + " ");
            if (r.data != null) for (int n = 0; n < r.data.length; n++) if (r.data[n] != null) s.append(n).append('=').append(Arrays.toString(r.data[n])).append(' ');
            System.out.println(s);
        }
    }
}

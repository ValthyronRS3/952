import com.rs.cache.Cache;
import com.rs.cache.loaders.DBRow;
import java.nio.file.Paths;
import java.util.*;

/** Lists dbrows (with their table) whose string fields contain any of the given texts (case-insensitive). */
public final class PofDbText {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int last = Cache.STORE.getIndexes()[2].getLastFileId(41);
        for (int id = 0; id <= last; id++) {
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(41, id);
            if (raw == null || raw.length < 2) continue;
            int table = (raw[0] & 0xff) == 4 ? raw[1] & 0xff : -1;
            DBRow r;
            try { r = DBRow.getDBRow(id); } catch (Exception e) { continue; }
            if (r.data == null) continue;
            boolean f = false;
            for (Object[] cols : r.data) { if (cols == null) continue; for (Object v : cols) if (v instanceof String) for (int i = 1; i < a.length; i++) if (((String) v).toLowerCase().contains(a[i].toLowerCase())) f = true; }
            if (!f) continue;
            StringBuilder s = new StringBuilder("T" + table + " ROW " + id + " ");
            for (int n = 0; n < r.data.length; n++) if (r.data[n] != null) s.append(n).append('=').append(Arrays.toString(r.data[n])).append(' ');
            System.out.println(s.length() > 600 ? s.substring(0, 600) : s.toString());
        }
    }
}

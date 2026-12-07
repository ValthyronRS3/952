import com.rs.cache.Cache;
import com.rs.cache.loaders.DBRow;
import java.nio.file.Paths;
import java.util.*;

/** Lists every dbrow that holds a player-owned-farm item id (or a given value set). */
public final class PofDbScan {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Set<Integer> want = new HashSet<>();
        for (int i = 1; i < a.length; i++) {
            if (a[i].contains("-")) { String[] r = a[i].split("-"); for (int v = Integer.parseInt(r[0]); v <= Integer.parseInt(r[1]); v++) want.add(v); }
            else want.add(Integer.parseInt(a[i]));
        }
        int last = Cache.STORE.getIndexes()[2].getLastFileId(41);
        System.out.println("LAST " + last);
        for (int id = 0; id <= last; id++) {
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(41, id);
            if (raw == null) continue;
            DBRow r;
            try { r = DBRow.getDBRow(id); } catch (Exception e) { continue; }
            if (r.data == null) continue;
            boolean f = false;
            for (Object[] cols : r.data) { if (cols == null) continue; for (Object v : cols) if (v instanceof Integer && want.contains(v)) f = true; }
            if (!f) continue;
            StringBuilder s = new StringBuilder("ROW " + id + " raw0=" + (raw[0] & 0xff) + " ");
            for (int n = 0; n < r.data.length; n++) if (r.data[n] != null) s.append(n).append('=').append(Arrays.toString(r.data[n])).append(' ');
            System.out.println(s);
        }
    }
}

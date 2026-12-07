import com.rs.cache.Cache;
import java.nio.file.Paths;
public final class VarpExistsProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(60, id);
            System.out.println("varp " + id + " exists=" + (raw != null) + " len=" + (raw == null ? -1 : raw.length)
                    + " exists2=" + Cache.STORE.getIndexes()[2].fileExists(60, id));
        }
    }
}

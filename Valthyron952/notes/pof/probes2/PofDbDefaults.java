import com.rs.cache.Cache;
import com.rs.cache.loaders.DBRowData;
import java.nio.file.Paths;
import java.util.Arrays;

/** Prints a dbtable's column types and default values. */
public final class PofDbDefaults {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            DBRowData t = DBRowData.getDBRowData(Integer.parseInt(a[i]));
            System.out.println("TABLE " + a[i] + " types=" + Arrays.deepToString(t.dataScriptVarTypes) + " defaults=" + Arrays.deepToString(t.data));
        }
    }
}

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.file.Paths;

public final class ConfigCountProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index idx = Cache.STORE.getIndexes()[Integer.parseInt(args[1])];
        for (int a = 0; a <= idx.getLastArchiveId(); a++) {
            try {
                if (idx.getTable().getArchives()[a] == null) continue;
                int[] ids = idx.getTable().getArchives()[a].getValidFileIds();
                int max = ids.length == 0 ? -1 : ids[ids.length - 1];
                System.out.println(a + "\tfiles=" + ids.length + "\tmax=" + max);
            } catch (Throwable t) { }
        }
    }
}

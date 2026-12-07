import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.file.Paths;

public final class WorldMapListProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index idx = Cache.STORE.getIndexes()[23];
        int details = Integer.parseInt(args[1]);
        System.out.println("details archive " + details);
        int[] ids = idx.getTable().getArchives()[details].getValidFileIds();
        for (int i : ids) {
            byte[] d = idx.getFile(details, i);
            if (d == null) continue;
            int p = 0;
            StringBuilder a = new StringBuilder(); while (d[p] != 0) a.append((char) (d[p++] & 255)); p++;
            StringBuilder b = new StringBuilder(); while (d[p] != 0) b.append((char) (d[p++] & 255)); p++;
            int origin = ((d[p] & 255) << 24) | ((d[p + 1] & 255) << 16) | ((d[p + 2] & 255) << 8) | (d[p + 3] & 255);
            int x = (origin >> 14) & 0x3fff, y = origin & 0x3fff, z = origin >>> 28;
            StringBuilder rest = new StringBuilder();
            for (int k = p + 4; k < d.length; k++) rest.append(String.format("%02x", d[k] & 255));
            System.out.println(i + "\t" + a + "\t" + b + "\t" + x + "," + y + "," + z + "\tlen=" + d.length + "\t" + rest);
        }
    }
}

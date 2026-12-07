import com.rs.cache.Cache;
import java.nio.file.Paths;

public final class SpriteTailProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] d = Cache.STORE.getIndexes()[8].getFile(id, 0);
            if (d == null) { System.out.println(id + " null"); continue; }
            StringBuilder head = new StringBuilder(), tail = new StringBuilder();
            for (int k = 0; k < Math.min(24, d.length); k++) head.append(String.format("%02x ", d[k] & 255));
            for (int k = Math.max(0, d.length - 24); k < d.length; k++) tail.append(String.format("%02x ", d[k] & 255));
            System.out.println(id + " len " + d.length + " head " + head + " tail " + tail);
        }
    }
}

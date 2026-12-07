import com.rs.cache.Cache;
import java.nio.file.Paths;

/** r6 economy: raw bytes of every items container (index 2 group 5), hex per line. */
public final class EconomyInvRawDump {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int last = Cache.STORE.getIndexes()[2].getLastFileId(5);
        int n = 0;
        for (int id = 0; id <= last + 64; id++) {
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(5, id);
            if (raw == null) continue;
            StringBuilder s = new StringBuilder();
            for (byte b : raw) s.append(String.format("%02x", b & 255));
            System.out.println("INV\t" + id + "\t" + s);
            n++;
        }
        System.out.println("containers=" + n + " lastFile=" + last);
    }
}

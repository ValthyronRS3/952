import com.rs.cache.Cache;
import java.nio.file.Paths;

/** Prints the raw bytes of dbrows, and the table id each row declares (opcode 4 header). */
public final class PofDbRaw {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        if (a[1].equals("tables")) {
            int last = Cache.STORE.getIndexes()[2].getLastFileId(41);
            StringBuilder out = new StringBuilder();
            for (int id = 0; id <= last; id++) {
                byte[] raw = Cache.STORE.getIndexes()[2].getFile(41, id);
                if (raw == null || raw.length < 2) continue;
                int table = -1;
                if ((raw[0] & 0xff) == 4) { int b = raw[1] & 0xff; table = b < 128 ? b : ((raw[1] & 0xff) << 8 | (raw[2] & 0xff)) - 32768; }
                out.append(id).append(' ').append(table).append('\n');
            }
            java.nio.file.Files.write(Paths.get(a[2]), out.toString().getBytes());
            return;
        }
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(41, id);
            StringBuilder s = new StringBuilder("RAW " + id + " ");
            for (byte b : raw) s.append(String.format("%02x", b & 0xff));
            System.out.println(s);
        }
    }
}

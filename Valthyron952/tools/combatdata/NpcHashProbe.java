import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** Prints npc.<id>=<sha256 of the raw index-18 definition file> for the given ids. */
public class NpcHashProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            StringBuilder s = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) s.append(String.format("%02x", b & 255));
            System.out.println("npc." + id + "=" + s);
        }
    }
}

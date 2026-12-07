import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** SKILLS15 divination: prints the production-catalog pin line (index 17 enum bytes SHA-256) for each enum id. */
public class DivinationEnumPinProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] b = Cache.STORE.getIndexes()[17].getFile(id >>> 8, id & 255);
            StringBuilder h = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x", x & 255));
            System.out.println("enum." + id + "=" + h);
        }
    }
}

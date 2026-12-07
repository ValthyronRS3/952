import com.rs.cache.Cache;
import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.file.Paths;
import java.security.MessageDigest;

/**
 * r6 economy: SHA-256 pins for cache definitions, in the shop pin convention
 * {@code <index>.<archive>.<file>=<sha256 of the raw file>} (items are 19.(id>>>8).(id&255),
 * containers 2.5.id, interface components 3.iface.comp, scripts 12.id.0).
 * Usage: EconomyPinProbe <cache> <file of keys, one per line>
 */
public final class EconomyPinProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        try (BufferedReader in = new BufferedReader(new FileReader(args[1]))) {
            for (String line; (line = in.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] f = line.split("[.]");
                byte[] raw = Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]), Integer.parseInt(f[2]));
                if (raw == null) throw new IllegalStateException("missing " + line);
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                System.out.println("PIN\t" + line + "=" + hash);
            }
        }
    }
}

import com.rs.cache.Cache;
import com.rs.utils.Utils;
import java.nio.file.*; import java.security.MessageDigest;

/** Emit ui-bindings-950.json pins for an interface: file-0 sha, file count, and per-component shas. */
public final class BindingPins950 {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            String[] parts = a[i].split(":");
            int id = Integer.parseInt(parts[0]);
            int count = Utils.getInterfaceDefinitionsComponentsSize(id);
            byte[] f0 = Cache.STORE.getIndexes()[3].getFile(id, 0);
            System.out.println("interface " + id + (parts.length > 1 ? " (" + parts[1] + ")" : ""));
            System.out.println("  minComponents: " + count);
            System.out.println("  sha256 (file 0): " + (f0 == null ? "<absent>" : sha(f0)));
            for (int c = 2; c < parts.length; c++) {
                int comp = Integer.parseInt(parts[c]);
                byte[] raw = Cache.STORE.getIndexes()[3].getFile(id, comp);
                System.out.println("  componentHashes[" + comp + "]: " + (raw == null ? "<absent>" : sha(raw)));
            }
        }
    }
    static String sha(byte[] b) throws Exception {
        StringBuilder s = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
        return s.toString();
    }
}

import com.rs.cache.Cache;

import java.nio.file.Paths;
import java.security.MessageDigest;

/** Prints the SHA-256 of every raw cache file the money-pouch feature binds to. */
public final class MoneyPouchPinProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        // Item 995 (coins): index 19, group 995 >>> 8 = 3, file 995 & 255 = 227.
        pin(19, 995 >>> 8, 995 & 255);
        // Hero Summary group 1446, the only bound money-pouch readout in this port (component 22).
        for (int file = 0; file <= 90; file++) pinIfPresent(3, 1446, file);
    }

    private static void pin(int index, int group, int file) throws Exception {
        byte[] data = Cache.STORE.getIndexes()[index].getFile(group, file);
        if (data == null) { System.out.println("# missing " + index + "." + group + "." + file); return; }
        System.out.println(index + "." + group + "." + file + "=" + sha256(data));
    }

    private static void pinIfPresent(int index, int group, int file) throws Exception {
        byte[] data;
        try { data = Cache.STORE.getIndexes()[index].getFile(group, file); }
        catch (RuntimeException missing) { return; }
        if (data == null) return;
        System.out.println(index + "." + group + "." + file + "=" + sha256(data));
    }

    private static String sha256(byte[] data) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
}

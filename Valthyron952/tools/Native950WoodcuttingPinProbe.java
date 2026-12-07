import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Fourth-pass Woodcutting pin generator. Hashes the raw 950 definition bytes for every id this
 * skill depends on and prints "<kind>.<id>=<sha256>" lines for
 * resources/native950/woodcutting-fourthpass-950.properties.
 *
 * Usage: java Native950WoodcuttingPinProbe <cache-dir> <kind>:<id>[,<id>...] ...
 * Kinds: item (index 19, shift 8), object (16/8), sequence (20/7), varbit (index 2, archive 69).
 */
public final class Native950WoodcuttingPinProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<String> out = new ArrayList<>();
        int missing = 0;
        for (int i = 1; i < args.length; i++) {
            String[] parts = args[i].split(":");
            String kind = parts[0];
            Set<Integer> ids = new LinkedHashSet<>();
            for (String range : parts[1].split(",")) {
                if (range.contains("-")) {
                    int dash = range.indexOf('-');
                    int from = Integer.parseInt(range.substring(0, dash)), to = Integer.parseInt(range.substring(dash + 1));
                    for (int id = from; id <= to; id++) ids.add(id);
                } else ids.add(Integer.parseInt(range));
            }
            for (int id : ids) {
                byte[] data = raw(kind, id);
                if (data == null) { System.err.println("MISSING " + kind + "." + id); missing++; continue; }
                StringBuilder hex = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", b & 255));
                out.add(kind + "." + id + "=" + hex);
            }
        }
        for (String line : out) System.out.println(line);
        System.err.println("PINS " + out.size() + " MISSING " + missing);
    }
    private static byte[] raw(String kind, int id) {
        try {
            if ("varbit".equals(kind)) return Cache.STORE.getIndexes()[2].getFile(69, id);
            if ("varp".equals(kind)) return Cache.STORE.getIndexes()[2].getFile(60, id);
            int index = "object".equals(kind) ? 16 : "item".equals(kind) ? 19 : "sequence".equals(kind) ? 20
                    : "struct".equals(kind) ? 22 : "enum".equals(kind) ? 17 : -1;
            int shift = "sequence".equals(kind) ? 7 : "struct".equals(kind) ? 5 : 8;
            if (index < 0) throw new IllegalArgumentException("Unknown pin kind " + kind);
            return Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
        } catch (RuntimeException absent) { return null; }
    }
}

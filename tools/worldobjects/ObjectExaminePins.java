import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Read-only verifier/pin generator for explicitly researched object descriptions. */
public final class ObjectExaminePins {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Path table = Paths.get(args[1]);
        List<String> pins = new ArrayList<>();
        pins.add("# OpenRS2 #2721; generated from current read-only index 16. Do not refresh without reviewing identities.");
        Set<Integer> seen = new HashSet<>();
        for (String line : Files.readAllLines(table, StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] row = line.split("\t", -1);
            if (row.length != 4) throw new IllegalStateException("Invalid table row: " + line);
            for (String value : row[0].split(",")) {
                int id = Integer.parseInt(value);
                if (!seen.add(id)) throw new IllegalStateException("Duplicate " + id);
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                if (!row[1].equalsIgnoreCase(d.name)) throw new IllegalStateException(id + " expected " + row[1] + " found " + d.name);
                byte[] raw = Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
                if (raw == null) throw new IllegalStateException("Missing " + id);
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                pins.add("object." + id + "=" + hash);
                System.out.println(id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\t" + hash);
            }
        }
        Files.write(Paths.get(args[2]), pins, StandardCharsets.UTF_8);
        System.out.println("PASS: " + seen.size() + " current-cache descriptions pinned.");
    }
}

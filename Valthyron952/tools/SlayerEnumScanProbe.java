import com.rs.cache.Cache;
import com.rs.cache.loaders.EnumDefinitions;
import java.nio.file.*;
import java.util.*;

/** Scans every cache enum for string values that look like Slayer assignment category names. */
public final class SlayerEnumScanProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String[] needles = args[1].toLowerCase(Locale.ROOT).split(",");
        StringBuilder out = new StringBuilder();
        int index = 17;
        int archives = Cache.STORE.getIndexes()[index].getLastArchiveId();
        for (int archive = 0; archive <= archives; archive++) {
            int[] files;
            try { files = Cache.STORE.getIndexes()[index].getFileIds(archive); }
            catch (RuntimeException missing) { continue; }
            if (files == null) continue;
            for (int file : files) {
                int id = (archive << 8) | file;
                EnumDefinitions e;
                try { e = EnumDefinitions.getEnumDefinitions(id); } catch (RuntimeException bad) { continue; }
                if (e == null || e.getValues() == null || e.getValues().isEmpty()) continue;
                int hits = 0; StringBuilder sample = new StringBuilder();
                for (Map.Entry<Object,Object> entry : e.getValues().entrySet()) {
                    Object v = entry.getValue();
                    if (!(v instanceof String)) continue;
                    String s = ((String) v).toLowerCase(Locale.ROOT);
                    for (String needle : needles) if (s.equals(needle.trim())) {
                        hits++;
                        if (sample.length() < 300) sample.append(entry.getKey()).append('=').append(v).append("; ");
                    }
                }
                if (hits > 0) out.append("enum ").append(id).append(" size=").append(e.getValues().size())
                        .append(" hits=").append(hits).append(" :: ").append(sample).append('\n');
            }
        }
        System.out.print(out);
        if (args.length > 2) Files.write(Paths.get(args[2]), out.toString().getBytes("UTF-8"));
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.Map;

/** Scans every enum (index 17, shift 8) for string values matching a needle. */
public final class EnumTextScan {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String needle = a[1].toLowerCase();
        int idx = 17, shift = 8;
        int lastArch = Cache.STORE.getIndexes()[idx].getLastArchiveId();
        int hits = 0, scanned = 0;
        for (int arch = 0; arch <= lastArch; arch++) {
            int lastFile = Cache.STORE.getIndexes()[idx].getLastFileId(arch);
            if (lastFile < 0) continue;
            for (int f = 0; f <= lastFile; f++) {
                byte[] raw;
                try { raw = Cache.STORE.getIndexes()[idx].getFile(arch, f); } catch (Throwable t) { continue; }
                if (raw == null) continue;
                int id = (arch << shift) | f;
                scanned++;
                RS3ClientScriptMap m;
                try { m = RS3ClientScriptMap.getMap(id); } catch (Throwable t) { continue; }
                if (m == null || m.getValues() == null) continue;
                for (Map.Entry<Long,Object> e : m.getValues().entrySet()) {
                    if (!(e.getValue() instanceof String)) continue;
                    String s = (String) e.getValue();
                    if (s.toLowerCase().contains(needle)) {
                        System.out.println("enum " + id + " key=" + e.getKey() + " = " + s);
                        if (++hits > 200) { System.out.println("...truncated"); return; }
                    }
                }
            }
        }
        System.out.println("scanned " + scanned + " enums; hits=" + hits);
    }
}

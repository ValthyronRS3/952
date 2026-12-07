import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;

/** Bar Crawl probe: raw byte search for strings in cache indexes (args: cache idx needle...). */
public final class BarCrawlBytesProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int idx = Integer.parseInt(a[1]);
        int lastArch = Cache.STORE.getIndexes()[idx].getLastArchiveId();
        for (int arch = 0; arch <= lastArch; arch++) {
            int lastFile;
            try { lastFile = Cache.STORE.getIndexes()[idx].getLastFileId(arch); } catch (Throwable t) { continue; }
            for (int f = 0; f <= lastFile; f++) {
                byte[] raw;
                try { raw = Cache.STORE.getIndexes()[idx].getFile(arch, f); } catch (Throwable t) { continue; }
                if (raw == null) continue;
                String s = new String(raw, StandardCharsets.ISO_8859_1);
                for (int n = 2; n < a.length; n++) {
                    int at = s.indexOf(a[n]);
                    if (at >= 0) {
                        int from = Math.max(0, at - 60), to = Math.min(s.length(), at + 160);
                        System.out.println("idx " + idx + " arch " + arch + " file " + f + " needle '" + a[n] + "': " + s.substring(from, to).replaceAll("[^ -~]", "."));
                    }
                }
            }
        }
    }
}

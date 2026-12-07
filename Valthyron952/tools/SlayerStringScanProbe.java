import com.rs.cache.Cache;
import java.nio.file.*;
import java.util.*;

/** Raw ASCII scan of one cache index for a needle, to locate the enum/struct that names Slayer categories. */
public final class SlayerStringScanProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int index = Integer.parseInt(args[1]);
        byte[] needle = args[2].getBytes("ISO-8859-1");
        int shift = Integer.parseInt(args[3]);
        com.rs.cache.filestore.store.Index idx = Cache.STORE.getIndexes()[index];
        int archives = idx.getLastArchiveId();
        int found = 0;
        for (int archive = 0; archive <= archives; archive++) {
            if (!idx.archiveExists(archive)) continue;
            int lastFile = idx.getLastFileId(archive);
            for (int file = 0; file <= lastFile; file++) {
                byte[] raw;
                try { if (!idx.fileExists(archive, file)) continue; raw = idx.getFile(archive, file); }
                catch (RuntimeException bad) { continue; }
                if (raw == null || raw.length < needle.length) continue;
                if (indexOf(raw, needle) < 0) continue;
                int id = (archive << shift) | file;
                System.out.println("index " + index + " archive " + archive + " file " + file + " -> id " + id
                        + " size " + raw.length + " :: " + ascii(raw));
                if (++found >= 40) return;
            }
        }
        System.out.println("matches: " + found);
    }
    private static int indexOf(byte[] haystack, byte[] needle) {
        outer: for (int i = 0; i + needle.length <= haystack.length; i++) {
            for (int j = 0; j < needle.length; j++) if (haystack[i + j] != needle[j]) continue outer;
            return i;
        }
        return -1;
    }
    private static String ascii(byte[] raw) {
        StringBuilder sb = new StringBuilder();
        for (byte b : raw) sb.append(b >= 32 && b < 127 ? (char) b : '.');
        return sb.length() > 1800 ? sb.substring(0, 1800) + "..." : sb.toString();
    }
}

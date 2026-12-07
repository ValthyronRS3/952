package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.Locale;

/** Scans whole cache indexes for ASCII needles, reporting index/group/file hits. */
public final class LevelUpStringProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        int[] indexes = parse(args[1]);
        String[] needles = args[2].split("[|]");
        for (int ix : indexes) {
            Index index = Cache.STORE.getIndexes()[ix];
            if (index == null) { System.out.println("index " + ix + " absent"); continue; }
            int last = index.getLastArchiveId();
            int scanned = 0, hits = 0;
            for (int g = 0; g <= last; g++) {
                if (!index.archiveExists(g)) continue;
                int n = index.getValidFilesCount(g);
                for (int f = 0; f < Math.max(n, 1); f++) {
                    byte[] d;
                    try { d = index.getFile(g, f); } catch (RuntimeException e) { continue; }
                    if (d == null) continue;
                    scanned++;
                    String s = new String(d, Charset.forName("windows-1252")).toLowerCase(Locale.ROOT);
                    for (String needle : needles) {
                        int at = s.indexOf(needle.toLowerCase(Locale.ROOT));
                        if (at < 0) continue;
                        hits++;
                        int from = Math.max(0, at - 40), to = Math.min(s.length(), at + needle.length() + 60);
                        System.out.println("  " + ix + "/" + g + "/" + f + " len=" + d.length
                                + " needle='" + needle + "' ctx=" + clean(s.substring(from, to)));
                        break;
                    }
                }
            }
            System.out.println("index " + ix + ": scanned " + scanned + " files, " + hits + " hits");
        }
    }
    static String clean(String s) {
        StringBuilder out = new StringBuilder();
        for (char c : s.toCharArray()) out.append(c >= 32 && c < 127 ? c : '.');
        return out.toString();
    }
    static int[] parse(String s) {
        String[] parts = s.split(",");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) out[i] = Integer.parseInt(parts[i].trim());
        return out;
    }
}

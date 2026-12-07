package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Scans every index-12 clientscript for a 4-byte component hash whose interface half is one of the
 * given groups, i.e. for any cache script that opens or drives that interface.
 */
public final class LevelUpScriptRefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        TreeSet<Integer> wanted = new TreeSet<Integer>();
        for (String s : args[1].split(",")) wanted.add(Integer.valueOf(s.trim()));
        Index scripts = Cache.STORE.getIndexes()[12];
        int last = scripts.getLastArchiveId();
        int scanned = 0;
        List<String> hits = new ArrayList<String>();
        for (int g = 0; g <= last; g++) {
            if (!scripts.archiveExists(g)) continue;
            byte[] d;
            try { d = scripts.getFile(g, 0); } catch (RuntimeException e) { continue; }
            if (d == null) continue;
            scanned++;
            TreeSet<Integer> found = new TreeSet<Integer>();
            for (int i = 0; i + 4 <= d.length; i++) {
                int value = ((d[i] & 255) << 24) | ((d[i + 1] & 255) << 16) | ((d[i + 2] & 255) << 8) | (d[i + 3] & 255);
                if (value <= 0) continue;
                int group = value >>> 16, component = value & 0xffff;
                if (wanted.contains(Integer.valueOf(group)) && component < 4096) found.add(Integer.valueOf(component));
            }
            if (!found.isEmpty()) hits.add("script " + g + " -> components " + found);
        }
        System.out.println("scanned " + scanned + " scripts; " + hits.size() + " reference " + wanted);
        for (String h : hits) System.out.println("  " + h);
    }
}

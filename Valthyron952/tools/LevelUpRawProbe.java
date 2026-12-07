package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.file.Paths;

public final class LevelUpRawProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        Index ifs = Cache.STORE.getIndexes()[3];
        for (String a : args[1].split(",")) {
            int g = Integer.parseInt(a.trim());
            int n = ifs.getValidFilesCount(g);
            System.out.println("=== interface " + g + " files=" + n);
            for (int f = 0; f < n + 4; f++) {
                byte[] d;
                try { d = ifs.getFile(g, f); } catch (RuntimeException e) { d = null; }
                if (d == null) continue;
                StringBuilder s = new StringBuilder();
                for (int i = 0; i < Math.min(d.length, 64); i++) s.append(String.format("%02x", d[i] & 255));
                System.out.println("  file " + f + " len=" + d.length + " head=" + s);
            }
        }
    }
}

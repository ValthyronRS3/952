package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.file.Paths;

/** r7 uifix: read-only - list the archives of an index with their file counts, and hex-dump chosen files. */
public final class ConfigGroupProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int indexId = Integer.parseInt(args[1]);
        Index index = Cache.STORE.getIndexes()[indexId];
        if (args.length == 2) {
            System.out.println("index " + indexId + " lastArchive " + index.getLastArchiveId());
            for (int a = 0; a <= index.getLastArchiveId(); a++) {
                int n;
                try { n = index.getValidFilesCount(a); } catch (Throwable t) { continue; }
                if (n <= 0) continue;
                System.out.println("archive " + a + " files " + n + " last " + index.getLastFileId(a));
            }
            return;
        }
        int archive = Integer.parseInt(args[2]);
        for (int i = 3; i < args.length; i++) {
            int file = Integer.parseInt(args[i]);
            byte[] data = index.getFile(archive, file);
            StringBuilder hex = new StringBuilder();
            if (data != null) for (int k = 0; k < Math.min(data.length, 96); k++) hex.append(String.format("%02x", data[k] & 255));
            System.out.println("file " + indexId + "/" + archive + "/" + file + " len " + (data == null ? -1 : data.length) + " " + hex);
        }
    }
}

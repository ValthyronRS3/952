package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** r7 uifix: prints "index.archive.file=sha256" for each argument "index.archive.file" (read-only). */
public final class UiFixPinProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] f = args[i].split("\\.");
            byte[] raw = Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]), Integer.parseInt(f[2]));
            if (raw == null) { System.out.println("# missing " + args[i]); continue; }
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            System.out.println(args[i] + "=" + hex + "  # " + raw.length + " bytes");
        }
    }
}

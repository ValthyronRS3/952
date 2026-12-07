package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * BIG8P2 invention: the cache files each retail Invention screen depends on, pinned by SHA-256
 * ({@code resources/native950/invention/invention-ui-950.properties}). A screen verifies its own prefix before it
 * is first opened, so a changed cache refuses the screen instead of driving a script with the wrong arguments.
 */
final class Native950InventionUiPins {
    private static final String RESOURCE = "/native950/invention/invention-ui-950.properties";
    private static Properties pins;
    private static final Map<String, Object> verified = new HashMap<>();

    private Native950InventionUiPins() {}

    static synchronized Properties pins() {
        if (pins != null) return pins;
        try (InputStream in = Native950InventionUiPins.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IllegalStateException("Missing " + RESOURCE);
            Properties p = new Properties();
            p.load(in);
            pins = p;
            return p;
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }

    /** Verify every pin whose key starts with {@code screen + "."}; cached per cache store. */
    static synchronized void verify(String screen) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Invention screens require the paired 950 cache");
        if (verified.get(screen) == Cache.STORE) return;
        int count = 0;
        for (String key : pins().stringPropertyNames()) {
            if (!key.startsWith(screen + ".")) continue;
            String[] f = key.substring(screen.length() + 1).split("\\.");
            byte[] raw = Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]), Integer.parseInt(f[2]));
            if (raw == null) throw new IllegalStateException("Missing Invention UI asset " + key);
            if (!sha256(raw).equals(pins().getProperty(key))) throw new IllegalStateException("Changed 950 Invention UI asset " + key);
            count++;
        }
        if (count == 0) throw new IllegalStateException("No Invention UI pins for " + screen);
        verified.put(screen, Cache.STORE);
    }

    static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
}

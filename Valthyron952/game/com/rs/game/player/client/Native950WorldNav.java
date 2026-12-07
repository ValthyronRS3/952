package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * Round-6 stream {@code worldnav}: the single router entry for the object content this stream adds -
 * stile, underwall-tunnel and Wilderness-wall crossings ({@link Native950Crossings}), the native
 * spirit-tree owner ({@link Native950SpiritTrees}) and flax/cabbage/potato pickables
 * ({@link Native950Pickables}). {@code Native950Interactions} claims, approaches and dispatches through
 * the three methods below, so the shared router carries one line per phase.
 *
 * <p>Every cache identity these owners (and the linked mills and prized cow in
 * {@link Native950QuestIngredients}) depend on is SHA-256 pinned in
 * {@code resources/native950/worldnav-950.properties}: {@code object.<id>} (index 16), {@code item.<id>}
 * (index 19), {@code seq.<id>} (index 20), {@code iface.<group>.<file>} (index 3) and
 * {@code crossings.sha256}, the crossing table with carriage returns dropped. The pins were generated
 * by {@code tools/worldnav/WorldnavScan.java} (mode {@code pin}).
 */
public final class Native950WorldNav {
    static final String PINS = "/native950/worldnav-950.properties";
    private static Object verifiedStore;
    private static Properties pins;

    private Native950WorldNav() { }

    public static boolean accepts(Player player, WorldObject object, int option) {
        if (player == null || !player.isNative950() || object == null || option < 1 || option > 5) return false;
        return Native950Crossings.accepts(object, option) || Native950SpiritTrees.accepts(object, option)
                || Native950Pickables.accepts(player, object, option) || Native950SlayerTarn.accepts(object, option);
    }

    /** The tile a crossing is used from (the side the player is on), or null to route to the object. */
    public static WorldTile approach(Player player, WorldObject object, int option) {
        if (player != null && player.isNative950() && Native950SlayerTarn.accepts(object, option)) return Native950SlayerTarn.approach(object);
        if (player == null || !player.isNative950() || !Native950Crossings.accepts(object, option)) return null;
        return Native950Crossings.approach(player, object, option);
    }

    /** @return a refusal message, or null once the owner has started (or refused through its own message) */
    public static String use(Player player, WorldObject object, int option) {
        if (!accepts(player, object, option)) return "That object action is not available yet";
        verifyCacheBindings();
        if (Native950SlayerTarn.accepts(object, option)) return Native950SlayerTarn.use(player, object, option);
        if (Native950Crossings.accepts(object, option)) return Native950Crossings.use(player, object, option);
        if (Native950SpiritTrees.accepts(object, option)) return Native950SpiritTrees.use(player, object, option);
        return Native950Pickables.use(player, object, option);
    }

    /** True when {@code kind.id} is pinned and the verified cache still carries that definition. */
    static boolean pinned(String kind, int id) {
        try { verifyCacheBindings(); } catch (IllegalStateException drift) { return false; }
        return pins != null && pins.getProperty(kind + "." + id) != null;
    }

    public static synchronized void verifyCacheBindings() {
        if (verifiedStore != null && verifiedStore == Cache.STORE) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("worldnav requires the read-only 950 cache");
        try {
            Properties loaded = new Properties();
            try (InputStream in = Native950WorldNav.class.getResourceAsStream(PINS)) {
                if (in == null) throw new IllegalStateException("Missing " + PINS);
                loaded.load(in);
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String key : loaded.stringPropertyNames()) {
                String[] parts = key.split("\\.");
                byte[] raw;
                if ("crossings".equals(parts[0])) raw = stripped(Native950Crossings.TABLE);
                else if ("iface".equals(parts[0])) raw = Cache.STORE.getIndexes()[3].getFile(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                else {
                    int id = Integer.parseInt(parts[1]);
                    int index = "object".equals(parts[0]) ? 16 : "item".equals(parts[0]) ? 19 : "seq".equals(parts[0]) ? 20 : -1;
                    if (index < 0) throw new IllegalStateException("Unknown worldnav pin kind " + key);
                    int shift = index == 20 ? 7 : 8;
                    raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                }
                if (raw == null || !loaded.getProperty(key).equals(hex(digest.digest(raw))))
                    throw new IllegalStateException("worldnav cache identity changed: " + key);
            }
            pins = loaded;
            // Every id a table or owner names must be pinned, so a row can never reach the runtime unverified.
            Native950Crossings.requirePinned(loaded);
            Native950SpiritTrees.requirePinned(loaded);
            Native950Pickables.requirePinned(loaded);
            verifiedStore = Cache.STORE;
        } catch (IOException | java.security.NoSuchAlgorithmException failure) {
            throw new IllegalStateException("worldnav cache verification failed", failure);
        }
    }

    static void require(Properties loaded, String key) {
        if (loaded.getProperty(key) == null) throw new IllegalStateException("Unpinned worldnav identity " + key);
    }

    /** Resource bytes with carriage returns dropped, so a line-ending conversion cannot fail a table pin. */
    static byte[] stripped(String resource) throws IOException {
        try (InputStream in = Native950WorldNav.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing " + resource);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192]; int read;
            while ((read = in.read(buffer)) > 0) for (int i = 0; i < read; i++) if (buffer[i] != '\r') out.write(buffer[i]);
            return out.toByteArray();
        }
    }

    /** Whether raw interface-component bytes carry this exact text (the cache's own string). */
    static boolean carries(byte[] raw, String text) {
        if (raw == null) return false;
        byte[] needle = text.getBytes(StandardCharsets.ISO_8859_1);
        outer:
        for (int i = 0; i + needle.length <= raw.length; i++) {
            for (int j = 0; j < needle.length; j++) if (raw[i + j] != needle[j]) continue outer;
            return true;
        }
        return false;
    }

    static String hex(byte[] data) {
        StringBuilder out = new StringBuilder();
        for (byte value : data) out.append(String.format("%02x", value & 255));
        return out.toString();
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * The fourth-pass Hunter identity boundary: every trap item, trap object morph, trap
 * creature, bait, reward and animation this pass binds is SHA-256 pinned in
 * {@code resources/native950/hunter-fourthpass-950.properties} and re-hashed here against
 * the currently mounted read-only 950 cache before any of them may be used.
 *
 * <p>The pin file is written by {@code tools/Native950HunterMorphProbe.java}; the
 * index/shift pairs below are the same ones {@link Native950ThievingHunterAssets} uses,
 * and the two files never overlap - this one owns only the identities the earlier passes
 * had no pin for.
 */
public final class Native950HunterAssets {
    private static final Properties PINS = load();
    private static Object store;
    private static final Map<String, Boolean> VERIFIED = new HashMap<String, Boolean>();

    private Native950HunterAssets() { }

    static String binding(String key) { return PINS.getProperty(key); }

    /** True when the pinned definition file for this identity still hashes to the pin. */
    public static synchronized boolean verified(String kind, int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 1) return false;
        if (store != Cache.STORE) { store = Cache.STORE; VERIFIED.clear(); }
        String key = kind + "." + id;
        Boolean result = VERIFIED.get(key);
        if (result != null) return result.booleanValue();
        boolean valid = false;
        String expected = binding(key);
        if (expected != null) try {
            int index = kind.equals("item") ? 19 : kind.equals("npc") ? 18 : kind.equals("object") ? 16 : 20;
            int shift = index == 19 || index == 16 ? 8 : 7;
            byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (raw != null) {
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                valid = expected.equals(hash.toString());
            }
        } catch (Exception unavailable) { valid = false; }
        VERIFIED.put(key, Boolean.valueOf(valid));
        return valid;
    }

    public static boolean item(int id) { return verified("item", id) && Native950CacheItems.entry(id) != null; }

    public static Set<Integer> ids(String prefix) {
        Set<Integer> ids = new TreeSet<Integer>();
        for (String key : PINS.stringPropertyNames())
            if (key.startsWith(prefix + ".")) ids.add(Integer.valueOf(key.substring(prefix.length() + 1)));
        return Collections.unmodifiableSet(ids);
    }

    /** Startup gate: every pinned identity must still decode to the byte sequence it was pinned from. */
    public static boolean verifyAll() {
        for (String kind : new String[]{"item", "npc", "object", "sequence"})
            for (int id : ids(kind)) if (!verified(kind, id)) return false;
        return true;
    }

    private static Properties load() {
        Properties p = new Properties();
        // SKILLS15 hunter: the pass's pins (Puro-Puro, penguins, trigger locs, plover birds) live in hunter-skills15-950.properties
        // so the mixed-EOL fourth-pass file is never rewritten; both files share one namespace and the same verification.
        for (String resource : new String[]{"/native950/hunter-fourthpass-950.properties", "/native950/hunter-skills15-950.properties"})
            try (InputStream in = Native950HunterAssets.class.getResourceAsStream(resource)) {
                if (in == null) throw new IllegalStateException("Missing 950 Hunter asset pins " + resource);
                Properties one = new Properties();
                one.load(in);
                if (!"1".equals(one.getProperty("format")) || !"950".equals(one.getProperty("revision")))
                    throw new IllegalStateException("Unexpected Hunter asset pin format in " + resource);
                for (String key : one.stringPropertyNames())
                    if (!key.equals("format") && !key.equals("revision") && p.put(key, one.getProperty(key)) != null)
                        throw new IllegalStateException("Hunter asset pin repeated across files: " + key);
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        p.setProperty("format", "1"); p.setProperty("revision", "950");
        return p;
    }
}

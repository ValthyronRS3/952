package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Agility cache pins and table loader. Every object, sequence, body-animation set, item
 * and NPC that the expanded courses and shortcuts depend on is SHA-256 pinned here and verified
 * against the paired 950 cache before any row of the tables can be used.
 * Pins were produced by {@code tools/agility/AgilityPin950Probe.java}.
 */
final class Native950AgilityAssets {
    private Native950AgilityAssets() { }

    private static final Properties PINS = load();
    private static Object store;
    private static final Map<String, Boolean> checked = new HashMap<>();

    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = Native950AgilityAssets.class.getResourceAsStream("/native950/agility-fourthpass-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing 950 fourth-pass Agility pins");
            p.load(in);
            return p;
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    /** Tab separated table rows, skipping blank and '#' comment lines. */
    static List<String[]> rows(String resource) {
        List<String[]> rows = new ArrayList<>();
        try (InputStream in = Native950AgilityAssets.class.getResourceAsStream("/native950/" + resource)) {
            if (in == null) throw new IllegalStateException("Missing " + resource);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                rows.add(line.split("\t"));
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        return rows;
    }

    private static byte[] raw(String kind, int id) {
        if (kind.equals("bas")) return Cache.STORE.getIndexes()[2].getFile(32, id);
        if (kind.equals("varbit")) return Cache.STORE.getIndexes()[2].getFile(69, id);
        int index = kind.equals("object") ? 16 : kind.equals("item") ? 19 : kind.equals("npc") ? 18 : 20;
        int shift = index == 16 || index == 19 ? 8 : 7;
        return Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
    }

    /** True when the pinned definition bytes still hash to the recorded value. */
    static synchronized boolean pinned(String kind, int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (store != Cache.STORE) { store = Cache.STORE; checked.clear(); }
        String key = kind + "." + id;
        Boolean known = checked.get(key);
        if (known != null) return known;
        boolean valid = false;
        String expected = PINS.getProperty(key);
        if (expected != null) try {
            byte[] data = raw(kind, id);
            if (data != null && data.length > 0) {
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hash.append(String.format("%02x", b & 255));
                valid = expected.equals(hash.toString());
            }
        } catch (Exception absent) { valid = false; }
        checked.put(key, valid);
        return valid;
    }

    /** Verifies every pin in the file; called from Native950Agility.verifyCacheBindings. */
    static void verify() {
        for (String key : PINS.stringPropertyNames()) {
            int dot = key.indexOf('.');
            if (!pinned(key.substring(0, dot), Integer.parseInt(key.substring(dot + 1))))
                throw new IllegalStateException("Changed 950 Agility asset " + key);
        }
    }
}

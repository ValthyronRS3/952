package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * SKILLS15 (4 Oct 2026) Runecrafting cache admission: runecrafting-skills15-950.properties, the pins for identities this pass
 * added (exalted essence, runic attuner, wicked hood token, teleport tablets, diary items, buff structs, Abyss outer ring).
 * Same conventions as Native950RunecraftingWikiPassAssets; the older pin files are not edited.
 */
final class Native950RunecraftingSkills15Assets {
    private static final Properties PINS = load();
    private static final Map<String,Boolean> CHECKED = new HashMap<>();
    private static Object store;

    private Native950RunecraftingSkills15Assets() { }

    static synchronized boolean verified(String kind, int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 0) return false;
        if (store != Cache.STORE) { store = Cache.STORE; CHECKED.clear(); }
        String key = kind + "." + id;
        Boolean known = CHECKED.get(key);
        if (known != null) return known;
        String expected = PINS.getProperty(key);
        boolean valid = false;
        if (expected != null) try {
            int index = kind.equals("object") ? 16 : kind.equals("npc") ? 18 : kind.equals("item") ? 19
                    : kind.equals("graphic") ? 21 : kind.equals("struct") ? 22 : 20;
            int shift = index == 22 ? 5 : index == 18 || index == 20 ? 7 : 8;
            byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (raw != null) {
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                valid = expected.equals(hash.toString());
            }
        } catch (Exception unavailable) { valid = false; }
        CHECKED.put(key, valid);
        return valid;
    }

    /** Every pinned identity must still hash exactly; a changed cache stops the port at startup. */
    static void verifyAll() {
        for (String key : PINS.stringPropertyNames()) {
            int dot = key.lastIndexOf('.');
            if (!verified(key.substring(0, dot), Integer.parseInt(key.substring(dot + 1))))
                throw new IllegalStateException("Unverified 950 Runecrafting SKILLS15 asset: " + key);
        }
    }

    static int pinCount() { return PINS.size(); }

    static Native950ItemCatalog.Entry item(int id) {
        return verified("item", id) ? Native950CacheItems.entry(id) : null;
    }

    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = Native950RunecraftingSkills15Assets.class.getResourceAsStream("/native950/runecrafting-skills15-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing 950 Runecrafting SKILLS15 pins");
            p.load(in);
            return p;
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.InputStream;
import java.util.Properties;

/**
 * Summoning-owned pin boundary for the fourth pass. The shared Crafting/Summoning reader keeps its own
 * data file untouched; this class registers a second properties file with it so obelisk menu enums, the
 * new infusion records, small-obelisk scenery and charm-dropping monsters can be pinned without editing
 * another skill's asset list.
 */
final class Native950SummoningAssets {
    static final int ITEM_INDEX = 19, ITEM_SHIFT = 8;
    static final int NPC_INDEX = 18, NPC_SHIFT = 7;
    static final int OBJECT_INDEX = 16, OBJECT_SHIFT = 8;
    static final int ENUM_INDEX = 17, ENUM_SHIFT = 8;
    static final int STRUCT_INDEX = 22, STRUCT_SHIFT = 5;
    private static final Properties PINS = load();
    private static Object verifiedStore;

    private Native950SummoningAssets() { }

    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = Native950SummoningAssets.class.getResourceAsStream("/native950/summoning-fourthpass-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing950 Summoning fourth-pass bindings");
            p.load(in);
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        if (!"950".equals(p.getProperty("revision"))) throw new IllegalStateException("Wrong Summoning binding revision");
        Native950CraftingAssets.register(p);
        return p;
    }

    static Properties pins() { return PINS; }
    static boolean has(String key) { return PINS.getProperty(key) != null; }
    static boolean enumFile(int id) { return Native950CraftingAssets.pin("enum", id, ENUM_INDEX, ENUM_SHIFT); }
    static boolean npc(int id) { return Native950CraftingAssets.pin("npc", id, NPC_INDEX, NPC_SHIFT); }
    static boolean object(int id) { return Native950CraftingAssets.pin("object", id, OBJECT_INDEX, OBJECT_SHIFT); }

    /** Hashes every pinned identity in this file against the selected cache; called from verifyCacheBindings. */
    static synchronized void verifyAll() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        if (verifiedStore == Cache.STORE) return;
        for (String key : PINS.stringPropertyNames()) {
            int dot = key.indexOf('.');
            if (dot < 0) continue;
            String kind = key.substring(0, dot);
            int id;
            try { id = Integer.parseInt(key.substring(dot + 1)); } catch (NumberFormatException e) { throw new IllegalStateException("Malformed Summoning pin: " + key); }
            int index, shift;
            if ("item".equals(kind)) { index = ITEM_INDEX; shift = ITEM_SHIFT; }
            else if ("npc".equals(kind)) { index = NPC_INDEX; shift = NPC_SHIFT; }
            else if ("object".equals(kind)) { index = OBJECT_INDEX; shift = OBJECT_SHIFT; }
            else if ("enum".equals(kind)) { index = ENUM_INDEX; shift = ENUM_SHIFT; }
            else if ("struct".equals(kind)) { index = STRUCT_INDEX; shift = STRUCT_SHIFT; }
            else throw new IllegalStateException("Unknown Summoning pin kind: " + key);
            if (!Native950CraftingAssets.pin(kind, id, index, shift)) throw new IllegalStateException("Changed950 Summoning asset: " + key);
        }
        verifiedStore = Cache.STORE;
    }
}

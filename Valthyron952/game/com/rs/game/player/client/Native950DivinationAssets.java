package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Divination-owned cache pins for the fourth pass (rift transforms, weave products, elder tier).
 *
 * The pale-colony rift, the twelve wisp tiers and the shared Runecrafting effects stay pinned in
 * {@link Native950RunecraftingDivinationAssets}; this reader adds only the ids that pass needs, so
 * the file shared with Runecrafting is never edited.
 *
 * Index/shift conventions follow the existing readers: object 16/8, npc 18/7, item 19/8,
 * sequence 20/7, graphic 21/8, struct 22/5. Varbits live in index 2 archive 69, exactly as
 * {@link Native950FarmingConstructionAssets} reads them.
 */
final class Native950DivinationAssets {

    private static final Properties PINS = load();
    private static Object store;
    private static final Map<String, Boolean> checked = new HashMap<>();

    private Native950DivinationAssets() { }

    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = Native950DivinationAssets.class.getResourceAsStream("/native950/divination-fourthpass-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing fourth-pass Divination pins");
            p.load(in);
            return p;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static synchronized boolean pin(String kind, int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 0) return false;
        if (store != Cache.STORE) { store = Cache.STORE; checked.clear(); }
        String key = kind + "." + id;
        Boolean known = checked.get(key);
        if (known != null) return known;
        String expected = PINS.getProperty(key);
        boolean valid = false;
        if (expected != null) try {
            int index = kind.equals("object") ? 16 : kind.equals("npc") ? 18 : kind.equals("item") ? 19
                      : kind.equals("graphic") ? 21 : kind.equals("struct") ? 22 : 20;
            int shift = index == 22 ? 5 : (index == 18 || index == 20) ? 7 : 8;
            byte[] raw = kind.equals("varbit") ? Cache.STORE.getIndexes()[2].getFile(69, id)
                       : Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (raw != null) {
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                valid = expected.equals(hash.toString());
            }
        } catch (Exception unavailable) {
            valid = false;
        }
        checked.put(key, valid);
        return valid;
    }

    /** Every pinned id must still hash to the recorded bytes before any fourth-pass row is admitted. */
    static void verifyAll() {
        for (String key : PINS.stringPropertyNames()) {
            int dot = key.lastIndexOf('.');
            if (!pin(key.substring(0, dot), Integer.parseInt(key.substring(dot + 1))))
                throw new IllegalStateException("Unverified fourth-pass Divination asset: " + key);
        }
    }

    static boolean item(int id) {
        if (id < 1 || id > 65534 || !pin("item", id)) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d.loaded && d.name != null && !"null".equalsIgnoreCase(d.name) && !d.isNoted() && !d.isLended()
                && d.certTemplateId < 0 && d.lendTemplateId < 0 && d.bindTemplateId < 0 && d.shardTemplateId < 0;
    }

    static Native950ItemCatalog.Entry entry(int id) { return entry(id, false); }

    /**
     * Weave products need no backpack menu, so their options stay blank rather than promising an
     * action this port has not implemented. Chronicle fragments are the exception: their cache
     * Offer-1/Offer-All/Offer-X options are the ones the router actually handles.
     */
    static Native950ItemCatalog.Entry entry(int id, boolean withCacheOptions) {
        if (!item(id)) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        String[] options = new String[5];
        if (withCacheOptions && d.inventoryOptions != null)
            for (int i = 0; i < Math.min(5, d.inventoryOptions.length); i++) {
                String option = d.inventoryOptions[i];
                if (option != null && option.toLowerCase(java.util.Locale.ROOT).startsWith("offer")) options[i] = option;
            }
        return new Native950ItemCatalog.Entry(id, d.getName(), d.isStackable(), options);
    }

    /** Resolves a varbit-switched scenery record to the definition the client actually renders. */
    static ObjectDefinitions resolved(ObjectDefinitions base, int varbitValue) {
        if (base == null || !base.loaded) return null;
        if (base.transforms == null) return base;
        if (base.configFileId < 0 || !pin("varbit", base.configFileId)) return null;
        int[] transforms = base.transforms;
        // The last slot is the fallback used when the varbit value is out of range.
        int id = varbitValue < 0 || varbitValue >= transforms.length - 1 ? transforms[transforms.length - 1] : transforms[varbitValue];
        if (id < 0 || !pin("object", id)) return null;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        return d != null && d.loaded ? d : null;
    }
}

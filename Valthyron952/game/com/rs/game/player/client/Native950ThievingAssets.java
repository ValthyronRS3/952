package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Fourth-pass Thieving cache identity. Owned by this skill only: the third-pass pin store
 * {@code thieving-hunter-assets-950.properties} is shared with Hunter and is left untouched.
 * Every id this pass depends on carries a SHA-256 pin over the raw definition bytes plus a
 * name pin, both verified before the id is used.
 */
final class Native950ThievingAssets {

    private static final Properties PINS = load();
    private static Object store;
    private static final Map<String, Boolean> VERIFIED = new HashMap<>();

    private Native950ThievingAssets() {
    }

    static String binding(String key) {
        return PINS.getProperty(key);
    }

    /** Raw definition bytes for a pinned kind, or null when the kind/id is not addressable. */
    private static byte[] raw(String kind, int id) throws IOException {
        switch (kind) {
            case "item": return Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
            case "npc": return Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            case "object": return Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
            case "sequence": return Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127);
            case "varbit": return Cache.STORE.getIndexes()[2].getFile(69, id);
            case "varp": return Cache.STORE.getIndexes()[2].getFile(60, id);
            default: return null;
        }
    }

    static synchronized boolean pin(String kind, int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 0) return false;
        if (store != Cache.STORE) { store = Cache.STORE; VERIFIED.clear(); }
        String key = kind + "." + id;
        Boolean cached = VERIFIED.get(key);
        if (cached != null) return cached;
        boolean valid = false;
        String expected = binding(key);
        if (expected != null) try {
            byte[] data = raw(kind, id);
            if (data != null) {
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hash.append(String.format("%02x", b & 255));
                valid = expected.equals(hash.toString());
            }
        } catch (Exception unavailable) {
            valid = false;
        }
        VERIFIED.put(key, valid);
        return valid;
    }

    /** A pinned item whose 950 name still matches the name recorded when the pin was taken. */
    static boolean item(int id) {
        if (id == 0) return true; // the explicit "nothing" loot row
        if (!pin("item", id)) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d != null && d.loaded && d.name != null && d.name.equals(binding("itemName." + id));
    }

    static boolean npc(int id) {
        if (!pin("npc", id)) return false;
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        return d != null && d.name != null && d.name.equals(binding("npcName." + id));
    }

    static boolean object(int id) {
        if (!pin("object", id)) return false;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        return d != null && d.loaded && d.name != null && d.name.equals(binding("objectName." + id));
    }

    /** Every pin in the file, so a changed cache is refused before any Thieving action runs. */
    static boolean verifyAll() {
        for (String key : PINS.stringPropertyNames()) {
            int dot = key.indexOf('.');
            if (dot < 0) continue;
            String kind = key.substring(0, dot);
            if (kind.endsWith("Name") || kind.equals("format") || kind.equals("revision")) continue;
            if (!pin(kind, Integer.parseInt(key.substring(dot + 1)))) return false;
        }
        return true;
    }

    static List<String[]> rows(String resource) {
        List<String[]> rows = new ArrayList<>();
        try (InputStream in = Native950ThievingAssets.class.getResourceAsStream("/native950/" + resource)) {
            if (in == null) throw new IllegalStateException("Missing " + resource);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                rows.add(line.split("\t"));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return Collections.unmodifiableList(rows);
    }

    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = Native950ThievingAssets.class.getResourceAsStream("/native950/thieving-fourthpass-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing 950 fourth-pass Thieving asset pins");
            p.load(in);
            if (!"1".equals(p.getProperty("format")) || !"950".equals(p.getProperty("revision")))
                throw new IllegalStateException("Unexpected fourth-pass Thieving asset format");
            return p;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** RS3 Wiki descriptions for verified cache identities, with a plain-name fallback. */
public final class Native950ObjectExamines {
    private static final String TABLE = "/native950/object-examines-2721.tsv";
    private static final String PINS = "/native950/object-examines-2721.properties";
    private static final Map<Integer, Entry> ENTRIES = load();
    private static final Map<Integer, Boolean> VERIFIED = new LinkedHashMap<>();
    private static Object verifiedStore;

    private Native950ObjectExamines() { }

    private static final class Entry {
        final String name, text, hash;
        Entry(String name, String text, String hash) { this.name = name; this.text = text; this.hash = hash; }
    }

    private static Map<Integer, Entry> load() {
        try (InputStream table = Native950ObjectExamines.class.getResourceAsStream(TABLE);
             InputStream pinStream = Native950ObjectExamines.class.getResourceAsStream(PINS)) {
            if (table == null || pinStream == null) throw new IllegalStateException("Missing object examine resources");
            Properties pins = new Properties(); pins.load(pinStream);
            Map<Integer, Entry> rows = new LinkedHashMap<>();
            BufferedReader reader = new BufferedReader(new InputStreamReader(table, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null;) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                String[] row = line.split("\t", -1);
                if (row.length != 4 || row[1].isEmpty() || row[2].isEmpty()
                        || !row[3].startsWith("https://runescape.wiki/w/"))
                    throw new IllegalStateException("Invalid object examine row");
                for (String number : row[0].split(",")) {
                    int id = Integer.parseInt(number);
                    String hash = pins.getProperty("object." + id);
                    if (hash == null || !hash.matches("[0-9a-f]{64}"))
                        throw new IllegalStateException("Unpinned object examine " + id);
                    if (rows.put(id, new Entry(row[1], row[2], hash)) != null)
                        throw new IllegalStateException("Duplicate object examine " + id);
                }
            }
            return Collections.unmodifiableMap(rows);
        } catch (Exception failure) {
            throw new IllegalStateException("Cannot load object examine catalogue", failure);
        }
    }

    /** Caller resolves the real map object and applies the controller's examine hook first. */
    public static String text(WorldObject object) {
        return text(object, object == null ? -1 : object.getId());
    }

    /**
     * The native map resolver can return a transform parent for the child's clicked ID.
     * Only pass visibleId after that resolver has matched it for this player; describe
     * the client-visible child rather than an unnamed transform parent.
     */
    public static String text(WorldObject object, int visibleId) {
        if (object == null) return fallback(null);
        ObjectDefinitions definition = visibleId == object.getId() ? object.getDefinitions()
                : ObjectDefinitions.getObjectDefinitions(visibleId);
        String name = definition == null ? null : definition.name;
        Entry entry = ENTRIES.get(visibleId);
        if (entry != null && entry.name.equalsIgnoreCase(name) && verified(visibleId, entry)) return entry.text;
        return fallback(name);
    }

    static String fallback(String name) {
        if (name == null || name.trim().isEmpty() || "null".equalsIgnoreCase(name.trim()))
            return "You see nothing unusual.";
        return "It's " + name.trim() + ".";
    }

    private static synchronized boolean verified(int id, Entry entry) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (verifiedStore != Cache.STORE) { VERIFIED.clear(); verifiedStore = Cache.STORE; }
        Boolean known = VERIFIED.get(id);
        if (known != null) return known;
        boolean matches = false;
        try {
            byte[] raw = Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
            if (raw != null) {
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                matches = entry.hash.equals(hash.toString());
            }
        } catch (Exception unavailable) { matches = false; }
        VERIFIED.put(id, matches);
        return matches;
    }

    /** Used by the actual-cache acceptance: future cache drift must be reviewed explicitly. */
    public static int verifyCacheBindings() {
        for (Map.Entry<Integer, Entry> row : ENTRIES.entrySet()) {
            ObjectDefinitions definition = ObjectDefinitions.getObjectDefinitions(row.getKey());
            if (!row.getValue().name.equalsIgnoreCase(definition.name) || !verified(row.getKey(), row.getValue()))
                throw new IllegalStateException("Object examine cache identity changed: " + row.getKey());
        }
        return ENTRIES.size();
    }
}

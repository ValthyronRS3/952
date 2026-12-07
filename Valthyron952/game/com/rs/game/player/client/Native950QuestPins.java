package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** SHA-256 pins for stream quests (Goblin Diplomacy, Vampyre Slayer, dye makers): resources/native950/quests-950.properties. */
final class Native950QuestPins {
    static final int PIN_COUNT = 42;
    private static Object verifiedStore;
    private Native950QuestPins() { }

    static synchronized void verify() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Stream quests require the current 950 cache");
        Properties pins = new Properties();
        try (InputStream in = Native950QuestPins.class.getResourceAsStream("/native950/quests-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing quests-950 pins");
            pins.load(in);
            if (pins.size() != PIN_COUNT) throw new IllegalStateException("Incomplete quests-950 pins: " + pins.size());
            for (String key : pins.stringPropertyNames()) {
                String[] f = key.split("\\.");
                byte[] raw = Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]), Integer.parseInt(f[2]));
                if (raw == null) throw new IllegalStateException("Missing quest asset " + key);
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                if (!pins.getProperty(key).equals(hash.toString())) throw new IllegalStateException("Changed quest asset " + key);
            }
        } catch (Exception e) { throw new IllegalStateException("Stream quests cache verification failed", e); }
        verifiedStore = Cache.STORE;
    }
}

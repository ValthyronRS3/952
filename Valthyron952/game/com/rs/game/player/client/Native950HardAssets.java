package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
/** Exact selected-cache identities for the bounded hard trail and its published rewards. */
final class Native950HardAssets {
    static final Properties PINS=new Properties();
    private static Object store;
    static {
        try (InputStream in=Native950HardAssets.class.getResourceAsStream("/native950/clue-hard-950.properties")) {
            if (in==null) throw new IOException("Missing hard clue pins");
            PINS.load(in);
        } catch (IOException e) { throw new ExceptionInInitializerError(e); }
    }
    static synchronized void verify() {
        if (store==Cache.STORE && store!=null) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Selected cache required");
        try {
            for (String key : PINS.stringPropertyNames()) {
                String[] p=key.split("\\.");
                int id=Integer.parseInt(p[1]);
                int index=p[0].equals("item")?19:p[0].equals("npc")?18:16;
                int shift=index==18?7:8;
                byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift, id&((1<<shift)-1));
                if (raw==null) throw new IllegalStateException("Missing "+key);
                StringBuilder h=new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) h.append(String.format("%02x", b&255));
                if (!PINS.getProperty(key).equals(h.toString())) throw new IllegalStateException("Changed "+key);
            }
            for (int id : new int[]{42008, 42003, 42010}) if (!ItemDefinitions.getItemDefinitions(id).isStackable()) throw new IllegalStateException("Hard clue stack changed");
            if (ItemDefinitions.getItemDefinitions(18937).isStackable()) throw new IllegalStateException("Hard scroll box became stackable");
            Native950HardRewards.verifyRows();
            Native950HardClues.verifyRules();
        } catch (Exception e) { throw new IllegalStateException("Hard clue cache verification failed", e); }
        store=Cache.STORE;
    }
}

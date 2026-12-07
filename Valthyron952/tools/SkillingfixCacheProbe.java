package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** r6-skillingfix: dump the cache identities this stream depends on (read-only). */
public class SkillingfixCacheProbe {
    static String sha(byte[] raw) throws Exception {
        StringBuilder h = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) h.append(String.format("%02x", b & 255));
        return h.toString();
    }
    static String itemPin(int id) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
        return raw == null ? "MISSING" : sha(raw);
    }
    static void dump(int id) throws Exception {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null) { System.out.println("item " + id + " NULL"); return; }
        StringBuilder s = new StringBuilder();
        s.append("item ").append(id).append(" '").append(d.getName()).append("' inv=").append(Arrays.toString(d.inventoryOptions));
        s.append(" worn=").append(Arrays.toString(d.getEquipmentOptions()));
        s.append(" slot=").append(d.equipSlot).append(" stack=").append(d.isStackable()).append(" cert=").append(d.certTemplateId);
        s.append(" p277=").append(d.getCSOpcode(277, -1)).append(" p2281=").append(d.getCSOpcode(2281, -1)).append(" p6810=").append(d.getCSOpcode(6810, -1));
        s.append(" p2091=").append(d.getCSOpcode(2091, 0)).append(" p1430=").append(d.getCSOpcode(1430, 0));
        try { s.append(" req=").append(Native950EquipmentTypes.requirements(d)); } catch (RuntimeException e) { s.append(" req=ERR"); }
        s.append(" category=").append(d.itemCategory);
        s.append(" sha=").append(itemPin(id));
        System.out.println(s);
    }
    public static void main(String[] args) throws Exception {
        System.setProperty("valthyron952.npcSpawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String mode = args.length > 1 ? args[1] : "all";
        if (mode.equals("all") || mode.equals("capes")) {
            System.out.println("== items carrying param 277 (skill cape identity)");
            for (int id = 0; id < 64000; id++) {
                byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
                if (raw == null) continue;
                ItemDefinitions d;
                try { d = Native950CacheItems.definition(id); } catch (RuntimeException e) { continue; }
                if (d == null || d.getCSOpcode(277, -1) == -1) continue;
                dump(id);
            }
        }
        if (mode.equals("all") || mode.equals("misc")) {
            System.out.println("== portents of restoration and attuned");
            for (int id : new int[]{29239, 29241, 29243, 29245, 29247, 29249, 29251, 29253, 29255, 29257,
                    29259, 29260, 29261, 29262, 29263, 29264, 29265, 29266, 29267, 29268}) dump(id);
            System.out.println("== life items");
            for (int id : new int[]{29290, 29292}) dump(id);
            System.out.println("== dungeon fish");
            for (int id = 18159; id <= 18177; id += 2) dump(id);
            System.out.println("== farming / tools");
            for (int id : new int[]{43965, 43966, 53390, 53073, 6034, 6035, 21340, 436, 438}) dump(id);
        }
    }
}

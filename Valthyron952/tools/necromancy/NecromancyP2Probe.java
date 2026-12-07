package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** SKILLS11P2 necromancy probe: cape seller NPCs, cape items, SHA pins, Um dock tiles. Read-only. */
public final class NecromancyP2Probe {
    static String sha(int index, int id, int shift) {
        try {
            byte[] b = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (b == null) return null;
            StringBuilder s = new StringBuilder();
            for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
            return s.toString();
        } catch (Exception e) { return null; }
    }
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String[] ids = a.length > 1 ? a[1].split(",") : new String[0];
        for (String s : ids) {
            if (s.isEmpty()) continue;
            char k = s.charAt(0); int id = Integer.parseInt(s.substring(1));
            if (k == 'n') {
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                System.out.println("npc." + id + "=" + sha(18, id, 7) + "  # " + d.name + " opts=" + Arrays.toString(d.menuOptions) + " size=" + d.size
                    + " varbit=" + d.varbitId + " transforms=" + (d.transformTo == null ? "-" : Arrays.toString(d.transformTo)));
            } else if (k == 'i') {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                System.out.println("item." + id + "=" + sha(19, id, 8) + "  # " + d.getName() + " stack=" + d.isStackable() + " slot=" + d.equipSlot
                    + " inv=" + Arrays.toString(d.inventoryOptions) + " p277=" + d.getCSOpcode(277, -1) + " p258=" + d.getCSOpcode(258, -1) + " p4244=" + d.getCSOpcode(4244, -1)
                    + " req=" + Native950EquipmentTypes.requirements(d) + " params=" + d.clientScriptData);
            } else if (k == 'o') {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                System.out.println("object." + id + "=" + sha(16, id, 8) + "  # " + d.name + " opts=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY
                    + " transforms=" + (d.transforms == null ? "-" : Arrays.toString(d.transforms)));
            }
        }
        if (a.length > 2) {
            String[] t = a[2].split(",");
            Native950World.getInstance().execute(() -> {
                for (int i = 0; i + 2 < t.length; i += 3) report(Integer.parseInt(t[i]), Integer.parseInt(t[i + 1]), Integer.parseInt(t[i + 2]), 1, 4);
                return null;
            }).get(600, TimeUnit.SECONDS);
        }
        System.exit(0);
    }
    static void report(int x, int y, int plane, int size, int radius) {
        StringBuilder text = new StringBuilder();
        for (int dy = radius; dy >= -radius; dy--) {
            text.append(String.format("%5d ", y + dy));
            for (int dx = -radius; dx <= radius; dx++) {
                WorldTile tile = new WorldTile(x + dx, y + dy, plane);
                com.rs.game.World.getRegion(tile.getRegionId(), true);
                text.append(dx == 0 && dy == 0 ? (Native950MeleeReach.clearFootprint(tile, size) ? 'O' : 'X') : Native950MeleeReach.clearFootprint(tile, size) ? '.' : '#');
            }
            text.append('\n');
        }
        System.out.println("around " + x + "," + y + "," + plane + ":\n" + text);
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fourth-pass Dungeoneering audit probe 2: unfiltered enum sweep for Daemonheim floor/complexity
 * data, name-driven identity resolution for Daemonheim tools and monsters, and their pins.
 */
public final class Native950DungeoneeringEnumProbe {
    private Native950DungeoneeringEnumProbe() { }
    static final Map<String,String> pins = new LinkedHashMap<String,String>();
    static String sha(byte[] b) throws Exception {
        StringBuilder h = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x", v & 255));
        return h.toString();
    }
    static void pin(String kind, int id, int index, int shift) throws Exception {
        byte[] b = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
        pins.put(kind + "." + id, b == null ? "MISSING" : sha(b));
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));

        // ---- unfiltered enum sweep, any value type ----
        System.out.println("=== ENUM SWEEP index17 (0..24000) for Daemonheim strings, no value-type filter");
        String[] needles = {"Frozen", "Abandoned", "Furnished", "Occult", "Warped", "Complexity",
                "Daemonheim", "Prestige", "Kinship", "Gorajan"};
        int withValues = 0, hits = 0;
        for (int enumId = 0; enumId < 24000; enumId++) {
            ClientScriptMap map;
            try { map = ClientScriptMap.getMap(enumId); } catch (RuntimeException e) { continue; }
            if (map == null || map.getValues() == null || map.getValues().isEmpty()) continue;
            withValues++;
            int matches = 0;
            for (Object v : map.getValues().values()) {
                if (!(v instanceof String)) continue;
                for (String n : needles) if (((String) v).contains(n)) { matches++; break; }
            }
            if (matches < 2) continue;
            hits++;
            StringBuilder found = new StringBuilder();
            int shown = 0;
            for (Map.Entry<Long,Object> e : map.getValues().entrySet()) {
                if (shown++ >= 16) { found.append(" ..."); break; }
                found.append(' ').append(e.getKey()).append('=').append(e.getValue());
            }
            System.out.println("enum " + enumId + " size=" + map.getSize() + " keyType=" + map.keyType
                    + " valueType=" + map.valueType + " :" + found);
        }
        System.out.println("enums with values=" + withValues + " hits=" + hits);

        // ---- Daemonheim tools and consumables by exact name ----
        System.out.println("=== ITEM NAME RESOLUTION (first 4 ids each)");
        String[] tiers = {"Novite", "Bathus", "Marmaros", "Kratonite", "Fractite", "Zephyrium",
                "Argonite", "Katagon", "Gorgonite", "Promethium", "Primal"};
        String[] kinds = {"hatchet", "pickaxe", "longsword", "platebody", "2h sword"};
        for (String k : kinds) {
            for (String t : tiers) {
                String name = t + " " + k;
                StringBuilder sb = new StringBuilder();
                int count = 0;
                for (int id = 0; id < 60000 && count < 4; id++) {
                    ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                    if (d != null && name.equals(d.getName())) { sb.append(' ').append(id); count++; }
                }
                System.out.println(name + ":" + (count == 0 ? " <ABSENT>" : sb.toString()));
            }
        }
        String[] misc = {"Cave potato", "Gissel mushroom", "Edicap mushroom", "Salve nettles",
                "Vile fish", "Raw vile fish", "Rune essence", "Feather", "Weak gatherer's potion",
                "Gatherer's potion", "Strong gatherer's potion", "Gold crescent key", "Group gatestone",
                "Gatestone", "Dungeoneering tome", "Marmaros ore", "Kratonium ore"};
        for (String name : misc) {
            StringBuilder sb = new StringBuilder();
            int count = 0;
            for (int id = 0; id < 60000 && count < 4; id++) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                if (d != null && name.equals(d.getName())) { sb.append(' ').append(id); count++; }
            }
            System.out.println(name + ":" + (count == 0 ? " <ABSENT>" : sb.toString()));
        }

        // ---- Frozen-floor monster families: every id and combat level ----
        System.out.println("=== NPC FAMILY SCAN (all ids < 40000) name|ids(cb)");
        String[] families = {"Frost dragon", "Hydra", "Ice elemental", "Icefiend", "Ice giant",
                "Ice spider", "Ice troll", "Ice warrior", "Thrower troll", "Giant rat",
                "Forgotten warrior", "Forgotten mage", "Forgotten ranger", "Mysterious shade",
                "Dungeon rat", "Bovimastyx", "Skeleton", "Zombie", "Giant bat", "Guard dog",
                "Hobgoblin", "Hill giant", "Earth warrior", "Dungeon spider"};
        for (String n : families) {
            StringBuilder sb = new StringBuilder(n + ":");
            int count = 0;
            for (int id = 0; id < 40000 && count < 16; id++) {
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                if (d != null && n.equals(d.name)) { sb.append(' ').append(id).append('(').append(d.combatLevel).append(')'); count++; }
            }
            System.out.println(sb + (count == 0 ? " <ABSENT>" : ""));
        }

        // ---- pins for the reward items the token shop needs ----
        int[] rewardItems = {15706, 18508, 18509, 18510, 19709, 19710, 30824, 37411, 18201,
                18336, 19670, 19890, 18338, 18339, 18337, 19675, 19892, 18335, 18363, 18342};
        System.out.println("=== REWARD ITEM CHECK id|name|options|stackable");
        for (int id : rewardItems) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder o = new StringBuilder();
            if (d != null && d.inventoryOptions != null)
                for (String s : d.inventoryOptions) if (s != null && !"null".equals(s)) { if (o.length() > 0) o.append('/'); o.append(s); }
            System.out.println(id + "|" + (d == null ? "<null>" : d.getName()) + "|" + (o.length() == 0 ? "-" : o) + "|" + (d != null && d.isStackable()));
            pin("item", id, 19, 8);
        }
        System.out.println("=== PINS");
        for (Map.Entry<String,String> e : pins.entrySet()) System.out.println(e.getKey() + "=" + e.getValue());
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Fourth-pass audit probe: decode Dungeoneering candidates from the real 950 cache and print pins. */
public final class Native950DungeoneeringAuditProbe {
    private Native950DungeoneeringAuditProbe() { }
    static final Map<String,String> pins = new LinkedHashMap<>();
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
        NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init();
        int[] npcs = {88, 224, 4928, 4929, 4936, 4937, 9711, 9712, 9713, 10022,
            // original all-floor creatures
            10831, 10906, 10910, 10821, 10630, 10680, 10693, 10364, 10480, 10726,
            // original frozen guardians
            10618, 10460, 10762, 10157, 10782, 10225, 10212, 10791, 10770,
            // forgotten warriors / mage / ranger
            10507, 10439, 10246, 10288, 10528, 10560, 10320,
            // giant rat (Dungeoneering) wiki ids
            10481, 10482, 10483, 10484, 10485, 10486,
            // frozen bosses (original ids)
            10024, 9929, 9912, 10040, 10041, 2859};
        System.out.println("=== NPCS id|name|cb|size|options|validity|combatResolution|hp|maxHit|att|def|speed|deathTicks");
        for (int id : npcs) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            String validity;
            try { validity = String.valueOf(Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, id)); } catch (RuntimeException e) { validity = "ERR " + e.getMessage(); }
            String res; Native950NpcCombatProfile p = null;
            try { Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(id); p = r.profile; res = p != null ? "OK" : r.reason; }
            catch (RuntimeException e) { res = "ERR " + e.getMessage(); }
            System.out.println(id + "|" + d.name + "|" + d.combatLevel + "|" + d.size + "|" + Arrays.toString(d.menuOptions)
                + "|" + validity + "|" + res + (p == null ? "" : "|" + p.hp + "|" + p.maxHit + "|" + p.attackLevel + "|" + p.defenceLevel + "|" + p.attackSpeed + "|" + p.deathTicks));
            pin("npc", id, 18, 7);
        }
        String[] names = {"Gluttonous behemoth", "Astea Frostweb", "Icy Bones", "Luminescent icefiend", "Plane-freezer Lakhrahnaz", "To'Kash the Bloodchiller", "Smuggler", "Ice warrior", "Forgotten warrior", "Giant rat", "Hydra", "Icefiend"};
        System.out.println("=== NAME SCAN (first 6 ids, cb levels) up to id 40000");
        for (String n : names) {
            StringBuilder sb = new StringBuilder(n + ":");
            int count = 0;
            for (int id = 0; id < 40000 && count < 12; id++) {
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                if (d != null && n.equals(d.name)) { sb.append(' ').append(id).append("(cb").append(d.combatLevel).append(")"); count++; }
            }
            System.out.println(sb);
        }
        int[] objects = {48496, 51156, 50342, 50346, 49745, 49747, 49806, 49808, 49866, 49922, 49345, 49348, 49283, 50029, 49265, 49268, 49297, 49331, 49333, 53977};
        System.out.println("=== OBJECTS id|name|options|sizeX|sizeY|validity");
        for (int id : objects) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            String validity;
            try { validity = String.valueOf(Native950IdValidity.get().isSafe(Native950IdValidity.Kind.OBJECT, id)); } catch (RuntimeException e) { validity = "ERR " + e.getMessage(); }
            System.out.println(id + "|" + d.name + "|" + Arrays.toString(d.options) + "|" + d.sizeX + "|" + d.sizeY + "|" + validity);
            pin("object", id, 16, 8);
        }
        int[] items = {15707, 30824, 32747, 32748, 32749, 32750, 15706, 18201, 18336, 18338, 18339, 18365, 18349, 19669};
        System.out.println("=== ITEMS id|name|options|stackable|validity");
        for (int id : items) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            String validity;
            try { validity = String.valueOf(Native950IdValidity.get().isSafe(Native950IdValidity.Kind.ITEM, id)); } catch (RuntimeException e) { validity = "ERR " + e.getMessage(); }
            System.out.println(id + "|" + d.getName() + "|" + Arrays.toString(d.inventoryOptions) + "|" + d.isStackable() + "|" + validity);
            pin("item", id, 19, 8);
        }
        System.out.println("=== MAP SQUARES regionX,regionY|archive|hasObjects(file0)|hasSettings(file3)");
        int[][] squares = {{1,78},{1,79},{1,30},{1,31},{1,32},{1,33},{3,78},{3,79},{53,57},{53,58},{54,57},{0,78},{2,78}};
        for (int[] s : squares) {
            int archive = Utils.getMapArchiveId(s[0], s[1]);
            com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[5];
            System.out.println(s[0] + "," + s[1] + "|" + archive + "|" + (archive >= 0 && index.fileExists(archive, 0)) + "|" + (archive >= 0 && index.fileExists(archive, 3)));
        }
        System.out.println("=== PINS");
        for (Map.Entry<String,String> e : pins.entrySet()) System.out.println(e.getKey() + "=" + e.getValue());
    }
}

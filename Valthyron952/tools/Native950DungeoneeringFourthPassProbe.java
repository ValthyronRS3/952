package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fourth-pass Dungeoneering audit probe. Decodes every candidate identity the fourth-pass plan
 * wants to use from the real 950 cache: start-room fixtures, resource nodes, Daemonheim items,
 * reward-shop items, floor/complexity enum evidence and the legacy varbits the 910 port used.
 */
public final class Native950DungeoneeringFourthPassProbe {
    private Native950DungeoneeringFourthPassProbe() { }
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
    static String opts(String[] a) {
        StringBuilder sb = new StringBuilder();
        if (a != null) for (String s : a) if (s != null && !"null".equals(s)) { if (sb.length() > 0) sb.append('/'); sb.append(s); }
        return sb.length() == 0 ? "-" : sb.toString();
    }
    static String objValidity(int id) {
        try { return String.valueOf(Native950IdValidity.get().isSafe(Native950IdValidity.Kind.OBJECT, id)); }
        catch (RuntimeException e) { return "ERR"; }
    }
    static String itemValidity(int id) {
        try { return String.valueOf(Native950IdValidity.get().isSafe(Native950IdValidity.Kind.ITEM, id)); }
        catch (RuntimeException e) { return "ERR"; }
    }

    static void objects(String header, int[] ids) throws Exception {
        System.out.println("=== OBJECTS " + header + " :: id|name|options|sizeX|sizeY|clipType|validity");
        for (int id : ids) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (d == null) { System.out.println(id + "|<null definition>"); continue; }
            System.out.println(id + "|" + d.name + "|" + opts(d.options) + "|" + d.sizeX + "|" + d.sizeY
                    + "|" + d.getClipType() + "|" + objValidity(id));
            pin("object", id, 16, 8);
        }
    }
    static void items(String header, int[] ids) throws Exception {
        System.out.println("=== ITEMS " + header + " :: id|name|invOptions|stackable|equipSlot|validity");
        for (int id : ids) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d == null) { System.out.println(id + "|<null definition>"); continue; }
            System.out.println(id + "|" + d.getName() + "|" + opts(d.inventoryOptions) + "|" + d.isStackable()
                    + "|" + d.getEquipSlot() + "|" + itemValidity(id));
            pin("item", id, 19, 8);
        }
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init();
        Native950MapAreas.verify();

        // ---- 1. Area types for the reserved rooms and candidate room chunks (TILE coordinates) ----
        System.out.println("=== AREA TYPES (tile coords) chunk|tile|areaType");
        int[][] chunks = {{14,624},{14,626},{14,628},{14,630},{14,632},{8,624},{10,624},{12,624},
                          {24,624},{26,624},{8,240},{10,242},{8,256},{10,256}};
        for (int[] c : chunks)
            System.out.println("(" + c[0] + "," + c[1] + ")|(" + (c[0] * 8) + "," + (c[1] * 8) + ")|"
                    + Native950MapAreas.resolvedAreaType(c[0] * 8, c[1] * 8)
                    + " nw=" + Native950MapAreas.resolvedAreaType(c[0] * 8 + 15, c[1] * 8 + 15));

        // ---- 2. Start-room fixtures observed in the frozen start-room template ----
        objects("start room fixtures", new int[]{137198, 2342, 49934, 49935, 49937, 49939, 50035,
                50191, 50195, 50196, 50197, 50205, 50342, 50346, 50350, 51156, 53124, 51607,
                49971, 49972, 50076, 48496});

        // ---- 3. Resource nodes: trees (4 theme blocks), rocks, fishing spots, farming patches ----
        objects("trees frozen block", new int[]{49705, 49707, 49709, 49711, 49713, 49715, 49717, 49719, 49721, 49723});
        objects("trees block 2", new int[]{49725, 49727, 49729, 49731, 49733, 49735, 49737, 49739, 49741, 49743});
        objects("trees block 3", new int[]{49745, 49747, 49749, 49751, 49753, 49755, 49757, 49759, 49761, 49763});
        objects("tree stumps block 3", new int[]{49746, 49748, 49750, 49752, 49754, 49756, 49758, 49760, 49762, 49764});
        objects("rocks block 3", new int[]{49806, 49808, 49810, 49812, 49814, 49816, 49818, 49820, 49822, 49824});
        objects("rocks block 1", new int[]{49766, 49768, 49770, 49772, 49774, 49776, 49778, 49780, 49782, 49784, 49786});
        objects("misc resources", new int[]{49866, 49922, 49345, 49348, 49265, 49268, 49297});

        // ---- 4. Items used by the Daemonheim skilling tables ----
        items("ores", new int[]{17630, 17632, 17634, 17636, 17638, 17640, 17642, 17644, 17646, 17648});
        items("bars", new int[]{17650, 17652, 17654, 17656, 17658, 17660, 17662, 17664, 17666, 17668});
        items("branches", new int[]{17682, 17684, 17686, 17688, 17690, 17692, 17694, 17696, 17698, 17700});
        items("raw fish", new int[]{17797, 17799, 17801, 17803, 17805, 17807, 17809, 17811, 17813, 17815});
        items("cooked fish", new int[]{18159, 18161, 18163, 18165, 18167, 18169, 18171, 18173, 18175, 18177});
        items("burnt fish", new int[]{18179, 18181, 18183, 18185, 18187, 18189, 18191, 18193, 18195, 18197});
        items("hatchets", new int[]{17251, 17253, 17255, 17257, 17259, 17261, 17263, 17265, 17267, 17269});
        items("pickaxes", new int[]{17271, 17273, 17275, 17277, 17279, 17281, 17283, 17285, 17287, 17289});
        items("rewards and currency", new int[]{15707, 30824, 15706, 15705, 18201, 18336, 18338, 18339,
                18365, 18349, 19669, 20709, 32747, 32748, 32749, 32750});

        // ---- 5. Reward-shop / Daemonheim outfit and cape candidates ----
        System.out.println("=== NAME SCAN over items 0..60000 for Daemonheim reward names");
        String[] wanted = {"Dungeoneering cape", "Dungeoneering cape (t)", "Dungeoneering master cape",
                "Dungeoneering hood", "Ring of kinship", "Dungeoneering token", "Rusty coins",
                "Scroll of life", "Scroll of efficiency", "Scroll of cleansing", "Gem bag", "Coal bag",
                "Chaotic rapier", "Gravite rapier", "Arcane stream necklace", "Farseer kiteshield",
                "Amulet of zealots", "Herbicide", "Bonecrusher", "Charming imp", "Skull sceptre",
                "Sixth-Age circuit", "Law staff", "Law altar"};
        for (String w : wanted) {
            StringBuilder sb = new StringBuilder(w + ":");
            int count = 0;
            for (int id = 0; id < 60000 && count < 6; id++) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                if (d != null && w.equals(d.getName())) { sb.append(' ').append(id); count++; }
            }
            System.out.println(sb + (count == 0 ? " <ABSENT>" : ""));
        }

        // ---- 6. Enum evidence for floors / complexity ----
        System.out.println("=== ENUM SCAN index17 for Daemonheim floor/complexity strings");
        String[] needles = {"Frozen", "Abandoned", "Furnished", "Occult", "Warped", "Complexity",
                "Daemonheim", "Prestige", "Floor"};
        int scanned = 0, hits = 0;
        for (int enumId = 0; enumId < 12000 && hits < 60; enumId++) {
            ClientScriptMap map;
            try { map = ClientScriptMap.getMap(enumId); } catch (RuntimeException e) { continue; }
            if (map == null || map.getValues() == null || map.getValues().isEmpty()) continue;
            scanned++;
            if (map.valueType != 's' && map.valueType != 115) continue;
            StringBuilder found = new StringBuilder();
            int matches = 0;
            for (Map.Entry<Long,Object> e : map.getValues().entrySet()) {
                if (!(e.getValue() instanceof String)) continue;
                String v = (String) e.getValue();
                for (String n : needles) if (v.contains(n)) { matches++; break; }
            }
            if (matches >= 2) {
                hits++;
                int shown = 0;
                for (Map.Entry<Long,Object> e : map.getValues().entrySet()) {
                    if (shown++ >= 14) { found.append(" ..."); break; }
                    found.append(' ').append(e.getKey()).append('=').append(e.getValue());
                }
                System.out.println("enum " + enumId + " size=" + map.getSize() + " keyType=" + map.keyType
                        + " valueType=" + map.valueType + " :" + found);
            }
        }
        System.out.println("enums scanned=" + scanned + " hits=" + hits);

        // ---- 7. Legacy varbit ids used by the 910 dungeon port ----
        System.out.println("=== VARBITS id|baseVar|startBit|endBit|domain");
        int[] varbits = {7550, 7551, 7554, 7555, 7556, 7557, 7558, 7559, 7560};
        for (int id : varbits) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
            System.out.println(id + "|" + (d == null ? "<null>" : d.baseVar + "|" + d.startBit + "|" + d.endBit + "|" + d.varDomain));
        }

        // ---- 8. Combat admissibility of the candidate Daemonheim monsters ----
        System.out.println("=== COMBAT ADMISSION id|name|cb|size|resolution");
        int[] npcs = {88, 10480, 10481, 10482, 10483, 10484, 10485, 10486,
                10225, 10226, 10227, 10228, 10229, 10230, 10231, 10232, 10233,
                10762, 10763, 10764, 10765, 10157, 10158, 10159,
                10246, 10247, 10248, 10249, 10250, 10630, 10680,
                9948, 9949, 9950, 10040, 10041, 10042, 11226, 9711, 9712, 9713};
        for (int id : npcs) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            if (d == null) { System.out.println(id + "|<null>"); continue; }
            String res;
            try {
                Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(id);
                res = r.profile != null ? "OK hp=" + r.profile.hp + " maxHit=" + r.profile.maxHit
                        + " att=" + r.profile.attackLevel + " def=" + r.profile.defenceLevel
                        + " speed=" + r.profile.attackSpeed : r.reason;
            } catch (RuntimeException e) { res = "ERR " + e.getMessage(); }
            System.out.println(id + "|" + d.name + "|" + d.combatLevel + "|" + d.size + "|" + res);
            pin("npc", id, 18, 7);
        }

        System.out.println("=== PINS");
        for (Map.Entry<String,String> e : pins.entrySet()) System.out.println(e.getKey() + "=" + e.getValue());
    }
}

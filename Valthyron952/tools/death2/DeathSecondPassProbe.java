package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * Stream "death2" (round 2 of TOP50 #7): prints the cache evidence this round depends on -
 * the gravestone tier enums (1098 npc, 1099 name, 1100 description, 1101 cost), NPC param 356
 * (initial duration in 1/100 minutes) for every tier family with its intact/broken/collapsing
 * forms, and the identity of every item-protection / respite / god-book item.
 * Usage: DeathSecondPassProbe &lt;950-flat-cache&gt;
 */
public final class DeathSecondPassProbe {
    private static final int DURATION_PARAM = 356;

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("=== enum 1098 (tier -> intact NPC), 1099 (name), 1100 (description), 1101 (cost)");
        RS3ClientScriptMap npcs = RS3ClientScriptMap.getMap(1098);
        RS3ClientScriptMap names = RS3ClientScriptMap.getMap(1099);
        RS3ClientScriptMap descriptions = RS3ClientScriptMap.getMap(1100);
        RS3ClientScriptMap costs = RS3ClientScriptMap.getMap(1101);
        for (int tier = 0; tier <= 15; tier++) {
            Object npc = npcs == null ? null : npcs.getValue(tier);
            Object name = names == null ? null : names.getValue(tier);
            Object cost = costs == null ? null : costs.getValue(tier);
            System.out.println("tier=" + tier + "\tname=" + name + "\tcost=" + cost + "\tnpc=" + npc);
        }
        System.out.println("=== tier families (intact, +1 broken, +2 collapsing) with param " + DURATION_PARAM);
        int[] intact = { 6565, 6568, 6571, 6574, 6577, 6580, 6583, 6586, 6589, 6592, 6595, 6598, 6601, 13296, 21986, 21989 };
        for (int base : intact) {
            for (int form = 0; form < 3; form++) {
                int id = base + form;
                byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                if (raw == null) { System.out.println(id + "\t<missing>"); continue; }
                NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
                System.out.println(id + "\t" + d.name + "\tsize=" + d.size + "\topts=" + Arrays.toString(d.menuOptions)
                        + "\tparam" + DURATION_PARAM + "=" + param(d, DURATION_PARAM)
                        + "\tsha256=" + sha(raw));
            }
        }
        System.out.println("=== protection / respite / food / god-book items (index 19)");
        int[] items = { 29287, 29289, 52802, 52803, 20429, 29269, 29271, 29273, 29290, 29292,
                3840, 3842, 3844, 19613, 19615, 19617 };
        for (int id : items) {
            byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
            if (raw == null) { System.out.println(id + "\t<missing>"); continue; }
            ItemDefinitions d = ItemDefinitions.decodeStrict947(id, raw, null);
            System.out.println(id + "\t" + d.getName() + "\tvalue=" + d.getValue() + "\tstack=" + d.isStackable()
                    + "\tequip=" + d.equipSlot + "\tinvOpts=" + Arrays.toString(d.inventoryOptions)
                    + "\tcert=" + d.certTemplateId + "\tlend=" + d.lendTemplateId + "\tbind=" + d.bindTemplateId
                    + "\tshard=" + d.shardTemplateId + "\tsha256=" + sha(raw));
        }
    }

    private static String param(NPCDefinitions d, int key) {
        if (d.clientScriptData == null) return "<none>";
        Object value = d.clientScriptData.get(key);
        return value == null ? "<none>" : String.valueOf(value);
    }

    private static String sha(byte[] raw) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;

import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * SKILLS11 hunter probe: decodes objects/npcs/items (name, options, varbit/varp, transforms) and prints the SHA-256
 * pin of each raw definition in the hunter-fourthpass-950.properties format.
 * Args: cache (obj|npc|item|seq) from[-to] ...  e.g. obj 19438-19440 npc 5079 item 10031
 */
public final class Native950HunterSkills11Probe {
    private static String pin(int index, int shift, int id) {
        try {
            byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (raw == null) return "ABSENT";
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
            return hash.toString();
        } catch (Exception failure) { return "ERR"; }
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String kind = "obj";
        for (int a = 1; a < args.length; a++) {
            String arg = args[a];
            if (!Character.isDigit(arg.charAt(0))) { kind = arg; continue; }
            String[] r = arg.split("-");
            int from = Integer.parseInt(r[0]), to = r.length > 1 ? Integer.parseInt(r[1]) : from;
            for (int id = from; id <= to; id++) {
                try {
                    if (kind.equals("obj")) {
                        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                        System.out.println("OBJ\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\tvarbit=" + d.configFileId
                                + "\tvarp=" + d.configId + "\ttransforms=" + Arrays.toString(d.transforms) + "\tsize=" + d.sizeX + "x" + d.sizeY + "\tmodels=" + Arrays.deepToString(d.models)
                                + "\n#pin object." + id + "=" + pin(16, 8, id));
                    } else if (kind.equals("npc")) {
                        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                        System.out.println("NPC\t" + id + "\t" + d.getName() + "\t" + Arrays.toString(d.menuOptions) + "\tlvl=" + d.combatLevel
                                + "\tvarbit=" + d.varbitId + "\ttransforms=" + Arrays.toString(d.transformTo)
                                + "\n#pin npc." + id + "=" + pin(18, 7, id));
                    } else if (kind.equals("item")) {
                        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                        System.out.println("ITEM\t" + id + "\t" + d.getName() + "\tinv=" + Arrays.toString(d.inventoryOptions)
                                + "\tground=" + Arrays.toString(d.groundOptions) + "\tstack=" + d.isStackable() + "\tcert=" + d.certTemplateId
                                + "\n#pin item." + id + "=" + pin(19, 8, id));
                    } else {
                        System.out.println("SEQ\t" + id + "\n#pin sequence." + id + "=" + pin(20, 7, id));
                    }
                } catch (Throwable t) { System.out.println(kind + "\t" + id + "\tERR " + t); }
            }
        }
    }
}

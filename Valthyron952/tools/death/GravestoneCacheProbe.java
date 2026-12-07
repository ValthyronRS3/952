package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * Stream "death": prints every gravestone candidate the 950 dumps name, with its cache options,
 * size, variable forms and the SHA-256 of its raw definition file (index 18 NPCs, index 16 objects).
 * Usage: GravestoneCacheProbe <950-flat-cache>
 */
public final class GravestoneCacheProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] npcs = new int[46]; npcs[45] = 30288;
        for (int i = 0; i < 14; i++) npcs[i] = 29457 + i;
        for (int i = 0; i < 31; i++) npcs[14 + i] = 6565 + i;
        System.out.println("=== NPC candidates (index 18, file id>>>7 / id&127)");
        for (int id : npcs) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) { System.out.println(id + "\t<missing>"); continue; }
            NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
            System.out.println(id + "\t" + d.name + "\tsize=" + d.size + "\toptions=" + Arrays.toString(d.menuOptions)
                    + "\ttransformTo=" + Arrays.toString(d.transformTo) + "\tvarbit=" + d.varbitId
                    + "\tcombat=" + d.combatLevel + "\tsha256=" + sha(raw));
        }
        int[] objects = {400, 401, 404, 405, 12716, 12717, 12718, 12719, 12720, 23197, 30554, 30625, 30667, 30668, 30669, 30670, 30671, 30672,
                34620, 34621, 34622, 34623, 34624, 34625, 34626, 34627, 34628};
        System.out.println("=== object candidates (index 16, file id>>>8 / id&255)");
        for (int id : objects) {
            byte[] raw = Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
            if (raw == null) { System.out.println(id + "\t<missing>"); continue; }
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println(id + "\t" + d.name + "\tsize=" + d.sizeX + "x" + d.sizeY + "\toptions=" + Arrays.toString(d.options)
                    + "\ttransforms=" + Arrays.toString(d.transforms) + "\tsha256=" + sha(raw));
        }
    }
    private static String sha(byte[] raw) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
}

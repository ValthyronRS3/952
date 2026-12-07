package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;

import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Fourth-pass Hunter morph probe. Decodes the object ranges the audit report could not
 * reach (the fourth net-trap young-tree group, the Anachronia/Wilderness net-trap anchors,
 * the second deadfall boulder set and the free Shaking box morphs) and prints the
 * SHA-256 pin of every identity the implementation binds, in properties-file order.
 *
 * Run: s4_probe hunter tools/Native950HunterMorphProbe.java com.rs.game.player.client.Native950HunterMorphProbe
 */
public final class Native950HunterMorphProbe {

    private Native950HunterMorphProbe() { }

    private static String pin(int index, int shift, int id) {
        try {
            byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (raw == null) return "ABSENT";
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
            return hash.toString();
        } catch (Exception failure) { return "ERR"; }
    }

    private static String arr(Object value) {
        if (value == null) return "null";
        if (value instanceof String[]) return Arrays.toString((String[]) value);
        if (value instanceof int[]) return Arrays.toString((int[]) value);
        return String.valueOf(value);
    }

    private static int[] range(int from, int to) {
        int[] out = new int[to - from + 1];
        for (int i = 0; i < out.length; i++) out[i] = from + i;
        return out;
    }

    private static int[] concat(int[]... parts) {
        List<Integer> all = new ArrayList<Integer>();
        for (int[] part : parts) for (int id : part) all.add(Integer.valueOf(id));
        int[] out = new int[all.size()];
        for (int i = 0; i < out.length; i++) out[i] = all.get(i).intValue();
        return out;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));

        int[] objects = concat(range(19678, 19700), range(28550, 28580), range(28920, 28945),
                range(114085, 114100), range(19330, 19340), range(19200, 19226));
        System.out.println("=== OBJECTS\tid\tname\toptions\tsizeX\tsizeY\tclipType\tanim\tpin");
        for (int id : objects) {
            try {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                if (d == null || d.name == null || "null".equals(d.name)) continue;
                System.out.println("OBJ\t" + id + "\t" + d.name + "\t" + arr(d.options) + "\t" + d.sizeX + "\t"
                        + d.sizeY + "\t" + d.clipType + "\t" + arr(d.objectAnimation) + "\t" + pin(16, 8, id));
            } catch (Throwable t) { System.out.println("OBJ\t" + id + "\tERR " + t); }
        }

        // Every identity the fourth-pass Hunter implementation binds, in pin-file order.
        int[] items = {10006, 10008, 10031, 10025, 10010, 11259, 10012, 11260, 10023, 10024, 10029, 10150,
                954, 303, 946,
                526, 9978, 10087, 10088, 10089, 10090, 10091, 11525,
                10092, 12184, 12199, 12496, 10033, 10034, 31595, 31596, 31597, 31598, 40995,
                10113, 10129, 10105, 12567, 10109,
                10146, 10147, 10148, 10149, 12188, 12490,
                10125, 10115, 10127,
                3226, 10134, 60789,
                12535, 12539,
                2132, 1964, 9994, 9996, 5972, 10138, 6006, 12574, 12580, 12579, 341, 12130,
                10142, 10143, 10144, 10145,
                13337, 31335, 15515, 32272, 55195,
                9998, 10000, 10002, 10004};
        System.out.println("=== ITEMPINS");
        for (int id : items) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("item." + id + "=" + pin(19, 8, id) + "\t# " + (d == null ? "?" : d.name));
        }

        int[] npcs = {5073, 5075, 5076, 5074, 5072, 7031,
                5089, 5088, 5086, 7039, 5087,
                5081, 7289, 7290, 7292, 6997, 7275, 7276, 6944, 7228,
                19440, 19441, 19442, 19443, 24807, 5079, 5080, 7012, 7010,
                5114, 5115, 5116, 5117, 26576, 5428, 5429, 5430, 3283,
                1530, 15785,
                5098, 5099, 5100, 5092, 5093, 5094, 5095, 5096,
                7845, 14932, 7902, 20102, 30175};
        System.out.println("=== NPCPINS");
        for (int id : npcs) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc." + id + "=" + pin(18, 7, id) + "\t# " + (d == null ? "?" : d.name));
        }

        int[] objectPins = {19175, 19174, 19178, 19180, 19182, 19184, 19186, 28930,
                19187, 19192, 19189, 19190, 19191, 28557, 28558, 28925, 28928, 28929,
                91230, 91231, 91232, 91233, 97413,
                19205, 19206, 19219, 19215, 19216, 19217, 19218,
                28935, 28937, 28938, 28942, 28943, 28944, 28945,
                19652, 19651, 19654, 19656, 19663, 19665, 19667, 19669, 19671, 19673, 19675, 19677,
                19679, 19681, 28564, 28566, 28562, 114091, 114093, 114087, 114089,
                19333, 19334, 19335};
        System.out.println("=== OBJECTPINS");
        for (int id : objectPins) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("object." + id + "=" + pin(16, 8, id) + "\t# " + (d == null ? "?" : d.name)
                    + " " + (d == null ? "" : arr(d.options)));
        }

        int[] sequences = {5208, 5207, 5171, 5172, 5184, 5191, 5192, 5275, 5277, 5267, 5269, 5271,
                5237, 5239, 6606, 1560};
        System.out.println("=== SEQPINS");
        for (int id : sequences) {
            AnimationDefinitions d = AnimationDefinitions.getAnimationDefinitions(id);
            System.out.println("sequence." + id + "=" + pin(20, 7, id) + "\t# emote "
                    + (d == null ? "null" : String.valueOf(d.getEmoteTime())));
        }
    }
}

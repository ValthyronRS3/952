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
 * Fourth-pass Hunter audit probe #2. Decodes and SHA-256 pins every 950 identity the
 * Hunter gap report plans to use: trap items and their laid/sprung/caught object morphs,
 * every impling jar (including the six the 910 enum never had), whirligigs and their
 * flower bait, charm sprites, tortle traps, rockodiles, tracking scenery, falconry NPCs,
 * bait items and reward items. Read-only; prints one tab-separated row per identity.
 *
 * Run: s4_probe hunter tools/Native950HunterAuditProbe2.java com.rs.game.player.client.Native950HunterAuditProbe2
 */
public final class Native950HunterAuditProbe2 {

    private Native950HunterAuditProbe2() { }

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
        Native950IdValidity validity = Native950IdValidity.get();

        int[] items = concat(
                // traps, tools and containers
                new int[]{10006, 10008, 10031, 10025, 19965, 10029, 10150, 10023, 10024, 954, 303, 946, 590, 596, 594,
                        60739, 37775, 38743, 32337, 53608, 10010, 11259, 14110, 29665, 10012, 11260, 11258, 10027, 10028, 11262},
                // impling jars (12 ported + 7 the enum lacks)
                new int[]{11238, 11240, 11242, 11244, 11246, 11248, 11250, 11252, 11254, 11256, 13337, 15513, 15515,
                        15517, 31335, 32272, 55195, 56171},
                // whirligig shells and flower bait candidates
                new int[]{52795, 52796, 52797, 52798, 52799, 52800, 52807, 52808, 52809, 52810, 52811,
                        52829, 52830, 52831, 52832, 52833, 60265, 60266, 60267, 60268, 60269, 8215},
                // bait
                new int[]{9994, 9996, 5972, 5973, 12535, 2132, 2134, 2138, 10138, 6006, 12574, 12579, 12580, 341,
                        12130, 1470, 1472, 1474, 1476, 10142, 10143, 10144, 10145, 19971, 1964},
                // rewards / by-products
                new int[]{526, 9978, 9986, 10087, 10088, 10089, 10090, 10091, 11525, 10093, 10095, 10097, 10099,
                        10101, 10103, 10105, 10107, 10109, 10111, 10113, 10115, 10117, 10119, 10121, 10123, 10125,
                        10127, 10129, 10132, 10134, 10146, 10147, 10148, 10149, 12539, 12567, 60789, 37776, 37777,
                        40302, 10033, 10034, 31595, 31596, 31597, 31598, 40995, 12158, 12159, 12160, 12163, 28550,
                        24950, 24951, 24952, 24953, 24954, 19808, 28084},
                // hunter gear the outfits reference
                new int[]{10035, 10037, 10039, 10041, 10043, 10045, 10047, 10049, 10051, 10053, 10055, 10057, 10059,
                        10061, 10063, 10065, 10067, 10069, 10071, 10075, 9998, 10000, 10002, 10004});
        System.out.println("=== ITEMS\tid\tname\tstackable\tequipSlot\tinvOptions\tcategory\tordinaryOps\tcatalog\tvalidity\tpin");
        for (int id : items) {
            try {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                System.out.println("ITEM\t" + id + "\t" + d.name + "\t" + d.stackable + "\t" + d.getEquipSlot() + "\t"
                        + arr(d.inventoryOptions) + "\t" + d.itemCategory + "\t"
                        + Native950InventoryMenu.usesOrdinaryOperations(id) + "\t"
                        + (Native950CacheItems.entry(id) != null) + "\t"
                        + validity.verdict(Native950IdValidity.Kind.ITEM, id) + "\t" + pin(19, 8, id));
            } catch (Throwable t) { System.out.println("ITEM\t" + id + "\tERR " + t); }
        }

        int[] npcs = concat(
                new int[]{5072, 5073, 5074, 5075, 5076, 7031, 5079, 5080, 5081, 5086, 5087, 5088, 5089, 7039,
                        5098, 5099, 5100, 5092, 5093, 5094, 5095, 5096, 5103, 5104, 5105, 5114, 5115, 5116, 5117,
                        26576, 7010, 7011, 7012, 7014, 15749, 24493, 5428, 5429, 5430, 131, 708, 709, 1531,
                        3283, 6920, 7015, 7016, 7017, 7289, 7290, 7291, 7292, 6997, 7275, 7276, 6944, 7228, 11007,
                        1192, 1193, 1194, 1530, 15785, 25794, 8959, 22997, 22998, 22999, 23139, 17129, 26944},
                new int[]{28727, 28728, 28729, 28730, 28731, 28732, 32131, 32132, 32133, 32134},
                new int[]{12342, 12343, 12344},
                new int[]{1028, 1029, 1030, 1031, 1032, 1033, 1034, 1035, 6053, 6054, 7866, 7903, 7902, 7845,
                        14932, 20102, 30175, 8815},
                new int[]{19440, 19441, 19442, 19443, 24807},
                new int[]{13119, 13130, 13142, 13143, 13154, 13155, 13163, 13164, 13165, 13796, 13801, 13802, 13803,
                        26443, 26444, 26445, 26446, 26447, 26573, 26574, 26575});
        System.out.println("=== NPCS\tid\tname\tsize\tcombat\toptions\ttransformTo\tvarbit\twalkMask\tvalidity\tpin");
        for (int id : npcs) {
            try {
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                System.out.println("NPC\t" + id + "\t" + d.name + "\t" + d.size + "\t" + d.combatLevel + "\t"
                        + arr(d.menuOptions) + "\t" + arr(d.transformTo) + "\t" + d.varbitId + "\t"
                        + d.movementCapabilities + "\t" + validity.verdict(Native950IdValidity.Kind.NPC, id)
                        + "\t" + pin(18, 7, id));
            } catch (Throwable t) { System.out.println("NPC\t" + id + "\tERR " + t); }
        }

        int[] objects = concat(
                range(19174, 19236),                 // bird snare / box trap / deadfall / magic box / pit morphs
                range(19333, 19337),                 // rabbit snare + burrow
                range(19650, 19681),                 // net trap young-tree sets
                new int[]{28557, 28558, 28559, 28925, 28926, 28927, 28928, 28929, 28930, 28931, 28932},
                range(56806, 56840),                 // marasamaw plant (Herblore Habitat ids)
                range(113930, 113945),               // marasamaw plant (modern ids from the wiki infobox)
                range(11335, 11345),                 // marasamaw plant (low ids from the wiki infobox)
                range(91228, 91240),                 // skillchompa box traps and mounds
                new int[]{97413, 93381},
                range(104011, 104019),               // tortle traps
                new int[]{114123, 119225, 119226},
                range(109405, 109412),               // rockodile deadfalls
                new int[]{136978, 136849, 136850, 136851, 136852, 39282},
                new int[]{3941, 5565, 5566, 5570, 5571, 5573, 5576, 5579, 5581,
                        19388, 19389, 19390, 19403, 19404, 19405, 19419, 19420, 19425, 19427, 19428, 19429, 19430,
                        19435, 2996, 19438, 19439, 19440, 19492, 19493, 19494, 19551, 19552, 19553, 19593, 19594,
                        87270, 87291, 74630, 74631, 23123});
        System.out.println("=== OBJECTS\tid\tname\toptions\tsizeX\tsizeY\ttypes\ttransforms\tcfgFile\tcfg\tclipType\tanim\tvalidity\tpin");
        for (int id : objects) {
            try {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                if (d == null || d.name == null || "null".equals(d.name)) continue;
                System.out.println("OBJ\t" + id + "\t" + d.name + "\t" + arr(d.options) + "\t" + d.sizeX + "\t"
                        + d.sizeY + "\t" + arr(d.shapes) + "\t" + arr(d.transforms) + "\t" + d.configFileId + "\t"
                        + d.configId + "\t" + d.clipType + "\t" + arr(d.objectAnimation) + "\t"
                        + validity.verdict(Native950IdValidity.Kind.OBJECT, id) + "\t" + pin(16, 8, id));
            } catch (Throwable t) { System.out.println("OBJ\t" + id + "\tERR " + t); }
        }

        int[] sequences = {6606, 5207, 5208, 5171, 5172, 5184, 5191, 5192, 5275, 5277, 8361, 8362, 7726, 7727,
                8343, 8345, 8602, 8603, 8607, 24672, 1560, 5215, 5216, 5217, 5218, 5219, 5220, 5221, 5222, 5223,
                5224, 5225, 5226, 5227, 5228, 5229, 5230, 5231, 5232, 5233, 5234, 5235, 5236, 5237, 5238, 5239,
                5240, 5241, 5242, 5243, 5244, 5245, 5246, 5247, 5248, 5249, 5250};
        System.out.println("=== SEQUENCES\tid\temoteTimeMs\tpin");
        for (int id : sequences) {
            try {
                AnimationDefinitions d = AnimationDefinitions.getAnimationDefinitions(id);
                System.out.println("SEQ\t" + id + "\t" + (d == null ? "null" : String.valueOf(d.getEmoteTime()))
                        + "\t" + pin(20, 7, id));
            } catch (Throwable t) { System.out.println("SEQ\t" + id + "\tERR " + t); }
        }
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Farming pin generator.
 *
 * mode "compare": for every family, prints whether each patch base's transform table is byte-identical
 *                 to the family prototype's (so one crop stage table can serve every patch of a family).
 * mode "pins":    prints a ready-to-paste resources/native950/farming-fourthpass-950.properties body:
 *                 object.<base>, object.<every morph reachable from that base>, varbit.<id>, varp.<id>
 *                 and item.<id> for every seed / sapling / seedling / produce / tool this skill uses.
 */
public class FarmingPinProbe {

    /** familyName -> patch base object ids (the first entry is the prototype). */
    static final LinkedHashMap<String, int[]> FAMILIES = new LinkedHashMap<>();
    static {
        FAMILIES.put("allotment", new int[]{8550, 8551, 8552, 8553, 8554, 8555, 8556, 8557, 21950, 136786, 136787});
        FAMILIES.put("tree", new int[]{8388, 8389, 8390, 8391, 19147, 93288, 125581, 136781});
        FAMILIES.put("hops", new int[]{8173, 8174, 8175, 8176});
        FAMILIES.put("flower", new int[]{7847, 7848, 7849, 7850, 37988, 134120, 136763});
        FAMILIES.put("fruittree", new int[]{7962, 7963, 7964, 7965, 28919, 56667, 94323, 136764});
        FAMILIES.put("bush", new int[]{7577, 7578, 7579, 7580, 93285});
        FAMILIES.put("herb", new int[]{8150, 8151, 8152, 8153, 12230, 18816, 93287, 104327, 136765});
        FAMILIES.put("mushroom", new int[]{8337, 95074, 127259});
        FAMILIES.put("nightshade", new int[]{7572});
        FAMILIES.put("cactus", new int[]{7771, 109546, 114470, 122609});
        FAMILIES.put("calquat", new int[]{7807});
    }

    static final int[] ITEMS = {
        // seeds - allotment
        5318, 5319, 5324, 5322, 5320, 5323, 5321, 28262, 28261, 28260,
        // seeds - flower
        5096, 5097, 5098, 5099, 5100, 14589, 28265, 58976,
        // seeds - herb
        5291, 5292, 5293, 5294, 6311, 5295, 12176, 5296, 5297, 14870, 5298, 5299, 37952, 5300, 5301, 5302, 48201, 5303, 5304, 21621,
        // seeds - hops
        5305, 5307, 5308, 60670, 5306, 5309, 5310, 5311, 58882, 28263, 28264,
        // seeds - bush
        5101, 5102, 5103, 5104, 5105, 5106, 28266,
        // seeds - tree / fruit tree / cactus / mushroom / nightshade / calquat
        5312, 5313, 5314, 5315, 5316, 5283, 5284, 5285, 5286, 5287, 5288, 5289, 48769, 48767, 48768,
        5280, 28259, 28258, 5282, 21620, 48765, 48766, 5281, 5290,
        // saplings and the plant-pot chain
        5370, 5371, 5372, 5373, 5374, 5496, 5497, 5498, 5499, 5500, 5501, 5502, 5503, 48709, 48705, 48707,
        5358, 5359, 5360, 5361, 5362, 5364, 5365, 5366, 5367, 5368,
        5480, 5481, 5482, 5483, 5484, 5485, 5486, 5487, 5488, 5489, 5490, 5491, 5492, 5493, 5494, 5495,
        5350, 5354, 5356,
        // produce
        1942, 1957, 1965, 1982, 5986, 5504, 5982, 231,
        6010, 6014, 6012, 1793, 225, 592, 10020, 58971,
        199, 201, 203, 205, 3261, 207, 12174, 3049, 209, 14836, 211, 213, 37975, 3051, 215, 2485, 48243, 217, 219, 21626,
        6006, 5994, 5996, 5931, 5998, 6000, 6002, 1987, 60664, 28312, 28308, 28309, 28310,
        1951, 753, 2126, 247, 239, 6018,
        1955, 1963, 2108, 5970, 2114, 5972, 5974, 48711, 48712,
        6016, 3138, 6004, 21622, 2398, 5980,
        // tools and consumables
        952, 5325, 5343, 5329, 7409, 5331, 5333, 5334, 5335, 5336, 5337, 5338, 5339, 5340, 18682,
        5341, 6032, 6034, 43966, 6036, 6055, 6059, 1925,
        // low/high pair modifiers worn rather than held (Farming#Modifiers)
        6040, 39431,
    };

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String mode = a.length > 1 ? a[1] : "compare";
        if (mode.equals("compare")) compare();
        else pins();
    }

    static void compare() {
        for (Map.Entry<String, int[]> e : FAMILIES.entrySet()) {
            int[] ids = e.getValue();
            int[] proto = ObjectDefinitions.getObjectDefinitions(ids[0]).transforms;
            for (int id : ids) {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                if (d == null || !d.loaded || d.transforms == null) { System.out.println(e.getKey() + "\t" + id + "\tABSENT"); continue; }
                int[] t = d.transforms;
                String verdict = "identical";
                if (t.length != proto.length) verdict = "length " + t.length + " != " + proto.length;
                else for (int i = 0; i < t.length; i++) if (t[i] != proto[i]) { verdict = "first differing morph index " + i + " (" + t[i] + " vs " + proto[i] + ")"; break; }
                System.out.println(e.getKey() + "\t" + id + "\tvarbit=" + d.configFileId + "\tsize=" + d.sizeX + "x" + d.sizeY + "\t" + verdict);
            }
        }
    }

    static void pins() {
        TreeMap<String, String> out = new TreeMap<>();
        for (Map.Entry<String, int[]> e : FAMILIES.entrySet()) {
            for (int id : e.getValue()) {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                if (d == null || !d.loaded || d.transforms == null) continue;
                out.put("object." + id, sha(16, 8, id));
                for (int t : d.transforms) {
                    if (t < 0) continue;
                    ObjectDefinitions m = ObjectDefinitions.getObjectDefinitions(t);
                    if (m == null || !m.loaded) continue;
                    out.put("object." + t, sha(16, 8, t));
                }
                if (d.configFileId >= 0) {
                    out.put("varbit." + d.configFileId, shaFile(2, 69, d.configFileId));
                    try {
                        VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(d.configFileId);
                        out.put("varp." + b.baseVar, shaFile(2, 60, b.baseVar));
                    } catch (Throwable ignored) { }
                }
            }
        }
        for (int id : ITEMS) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.name == null || d.name.equals("null") || d.name.isEmpty()) { System.out.println("# MISSING item " + id); continue; }
            out.put("item." + id, sha(19, 8, id));
        }
        for (Map.Entry<String, String> row : out.entrySet()) {
            if (row.getValue() == null || row.getValue().equals("-")) { System.out.println("# UNHASHABLE " + row.getKey()); continue; }
            System.out.println(row.getKey() + "=" + row.getValue());
        }
    }

    static String sha(int index, int shift, int id) { return shaFile(index, id >>> shift, id & ((1 << shift) - 1)); }

    static String shaFile(int index, int archive, int file) {
        try {
            byte[] data = Cache.STORE.getIndexes()[index].getFile(archive, file);
            if (data == null) return "-";
            StringBuilder h = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) h.append(String.format("%02x", b & 255));
            return h.toString();
        } catch (Exception e) { return "-"; }
    }
}

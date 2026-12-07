import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Farming audit probe.
 *
 * Prints, for the read-only 950 cache:
 *  1. ITEM rows for every seed/sapling/seedling/produce/tool candidate, with the cache-authoritative
 *     Farming level (param 771 with skill param 770==19), the alternate level param 23, and the
 *     production params (2640 category, 2645 level, 2650 tool, 2655.. inputs, 2697 XPx10).
 *  2. PATCH rows for every candidate farming patch base object: its varbit, the varbit's parent varp
 *     and bit range, the morph count and the SHA-256 pin bytes for object/varbit/varp, so the
 *     implementation agent can generate resources/native950/farming-fourthpass-950.properties.
 *  3. STAGE rows: for a patch base, every contiguous run of morphs grouped by (name, options) so the
 *     growth/disease/dead/check-health varbit values of each crop can be read directly.
 */
public class Native950FarmingFourthPassProbe {

    static final int[] SEEDS = {
        // allotment
        5318,5319,5324,5322,5320,5323,5321,28262,28261,28260,
        // flower
        5096,5097,5098,5099,5100,14589,28265,58976,
        // herb
        5291,5292,5293,5294,6311,5295,12176,5296,5297,14870,5298,5299,37952,5300,5301,5302,48201,5303,5304,21621,
        // hops
        5305,5307,5308,60670,5306,5309,5310,5311,58882,28263,28264,
        // bush
        5101,5102,5103,5104,5105,5106,28266,48718,48716,48717,
        // tree / fruit tree / special
        5312,5313,5314,5315,5316,31437,5283,5284,5285,5286,5287,5288,5289,48769,48767,48768,
        5280,28259,28258,48763,48764,5282,21620,48765,48766,5281,5290,5317,48770,
    };
    static final int[] SAPLINGS = {
        5370,5371,5372,5373,5374,32294,5375,5496,5497,5498,5499,5500,5501,5502,5503,48709,48705,48707,
        5358,5359,5360,5361,5362,5363,5364,5365,5366,5367,5368,5369,
        5480,5481,5482,5483,5484,5485,5486,5487,5488,5489,5490,5491,5492,5493,5494,5495,
    };
    static final int[] PRODUCE = {
        1942,1957,1965,1982,5986,5504,5982,231,
        6010,6014,6012,1793,225,592,10020,58977,
        199,201,203,205,3261,207,12174,3049,209,14836,211,213,37975,3051,215,2485,48243,217,219,21626,
        6006,5994,5996,5931,5998,6000,6002,1987,60671,28312,
        1951,753,2126,247,239,6018,28267,48719,48720,48721,
        6043,6045,6047,6049,6051,5933,29556,1521,1519,1517,1515,1513,
        1955,1963,2108,5970,2114,5972,5974,48711,48712,48713,
        6016,3138,28269,48722,48723,6004,21622,48724,48725,2398,5980,
    };
    static final int[] TOOLS = {952,5325,5343,5329,7409,5331,5333,5334,5335,5336,5337,5338,5339,5340,18682,
        5341,5350,5354,5356,6032,6034,43966,6036,6055,6059,1925,1929,7425,7426,7427,7428,7429,7430};
    static final int[] PATCHES = {
        8550,8551,8552,8553,8554,8555,8556,8557,21950,136786,136787,66572,
        7847,7848,7849,7850,37988,134120,136763,
        8150,8151,8152,8153,12230,18816,93287,104327,136765,41339,
        8173,8174,8175,8176,8877,
        7577,7578,7579,7580,93285,
        8388,8389,8390,8391,19147,93288,125581,136781,
        7962,7963,7964,7965,28919,56667,94323,136764,
        7771,109546,114470,122609,
        8337,52703,95074,127259,
        7807,7572,23760,8338,8382,8383,114572,93367,114528,92722,27197,
        56562,56682,56683,56685,9232,
    };

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Set<String> want = new HashSet<>(Arrays.asList(a).subList(1, a.length));
        if (want.isEmpty() || want.contains("items")) {
            section("SEEDS", SEEDS);
            section("SAPLINGS", SAPLINGS);
            section("PRODUCE", PRODUCE);
            section("TOOLS", TOOLS);
        }
        if (want.isEmpty() || want.contains("patches")) patches();
        if (want.contains("stages")) for (String s : a) if (s.matches("[0-9]+")) stages(Integer.parseInt(s));
    }

    static void section(String title, int[] ids) {
        System.out.println("== " + title + " ==");
        for (int id : ids) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (Throwable t) { System.out.println("ITEM " + id + "\tLOAD-FAILED"); continue; }
            if (d == null || !d.loaded || d.name == null || d.name.equals("null")) { System.out.println("ITEM " + id + "\tABSENT"); continue; }
            int skill = d.getCSOpcode(770, -1), level = d.getCSOpcode(771, -1), alt = d.getCSOpcode(23, -1);
            StringBuilder prod = new StringBuilder();
            for (int p : new int[]{2640, 2645, 2650, 2651, 2652, 2655, 2656, 2665, 2666, 2675, 2696, 2697, 4222, 2240, 317}) {
                int v = d.getCSOpcode(p, Integer.MIN_VALUE);
                if (v != Integer.MIN_VALUE) prod.append(p).append('=').append(v).append(' ');
            }
            System.out.println("ITEM " + id + "\t" + d.name + "\tstack=" + d.isStackable() + "\tskillParam=" + skill
                    + "\tlevel771=" + level + "\tlevel23=" + alt + "\tsha=" + sha(19, 8, id) + "\tprod=" + prod);
        }
    }

    static void patches() {
        System.out.println("== PATCHES ==");
        for (int id : PATCHES) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { System.out.println("PATCH " + id + "\tLOAD-FAILED"); continue; }
            if (d == null || !d.loaded) { System.out.println("PATCH " + id + "\tABSENT"); continue; }
            int varbit = d.configFileId, varp = -1, start = -1, end = -1;
            String first = null;
            if (d.transforms != null) for (int t : d.transforms) { if (t >= 0) { ObjectDefinitions m = ObjectDefinitions.getObjectDefinitions(t); if (m != null && m.name != null) { first = m.name; break; } } }
            if (varbit >= 0) { try { VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(varbit); varp = b.baseVar; start = b.startBit; end = b.endBit; } catch (Throwable ignored) {} }
            System.out.println("PATCH " + id + "\t" + first + "\tvarbit=" + varbit + "\tvarp=" + varp + "\tbits=" + start + "-" + end
                    + "\tmorphs=" + (d.transforms == null ? 0 : d.transforms.length) + "\tsize=" + d.sizeX + "x" + d.sizeY
                    + "\tobjectSha=" + sha(16, 8, id)
                    + "\tvarbitSha=" + (varbit < 0 ? "-" : shaFile(2, 69, varbit))
                    + "\tvarpSha=" + (varp < 0 ? "-" : shaFile(2, 60, varp)));
        }
    }

    static void stages(int base) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(base);
        System.out.println("== STAGES " + base + " ==");
        String prev = null; int from = 0;
        for (int i = 0; i <= d.transforms.length; i++) {
            String cur = null;
            if (i < d.transforms.length) {
                int t = d.transforms[i];
                if (t >= 0) { ObjectDefinitions m = ObjectDefinitions.getObjectDefinitions(t); cur = (m == null ? "?" : m.name + Arrays.toString(m.options)); }
                else cur = "-1";
            }
            if (prev == null) { prev = cur; from = i; continue; }
            if (i == d.transforms.length || !cur.equals(prev)) { System.out.println("  [" + from + (i - 1 > from ? "-" + (i - 1) : "") + "] " + prev); prev = cur; from = i; }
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

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Read-only fourth-pass Prayer probe. Emits (a) the SHA-256 pin block for every id the
 * implementation depends on and (b) one decoded line per remains/bonemeal row so the
 * TSV values (param 238 = base XP x10) are transcribed from the cache, never from memory.
 * Usage: s4_probe prayer tools/prayer/PrayerFourthPassProbe.java PrayerFourthPassProbe [pins|rows]
 */
public class PrayerFourthPassProbe {

    // Surface remains (bone kind), Daemonheim copies marked separately below.
    static final int[] BONES = {526,528,530,532,534,536,2859,3123,3125,3127,3128,3129,3130,3131,3132,3133,
        3179,3180,3181,3182,3183,3185,3186,3187,4812,4830,4832,4834,6729,6812,10976,10977,14793,15410,
        18832,23031,23032,30209,35008,35010,41058,48075,51858,60333};
    static final int[] DUNGEON_BONES = {17670,17672,17674,17676,18830};
    static final int[] ASHES = {20264,20266,20268,33260,34159};
    static final int[] DUNGEON_ASHES = {22308,22310,22312,32945};
    static final int[] BONEMEAL = {4255,4256,4257,4258,4259,4260,4261,4262,4263,4264,4265,4266,4267,4268,
        4269,4270,4271,4852,4853,4854,4855,5615,6728,6810,18834,30211,35004,35006,48169,51841};
    static final int[] OTHER_ITEMS = {4286,4278,52805};

    static final int[] ALTARS = {409,2640,24343,19145,34616,39842,86344,66822,63207,18254,102033,107738,
        20377,94047,93069,8749,36972,118321,35400,67369,67372,10638,127764,61,122374,78228,47120,114748,3521};
    static final int[] ECTO_OBJECTS = {5282,11162,11163,11164,17119,5267,5268,5262,5263,5264,9307,9308};
    static final int[] SEQUENCES = {827,445,896,645,1651,1649,1648,1650,4471,828};
    static final int[] GRAPHICS = {40,47,56};
    static final int[] VARBITS = {48412,15809,13376,11915};
    static final int[] NPCS = {1686};

    static String sha(byte[] b) throws Exception {
        if (b == null) return null;
        StringBuilder s = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
        return s.toString();
    }
    static byte[] file(int index, int group, int child) { return Cache.STORE.getIndexes()[index].getFile(group, child); }
    static byte[] item(int id) { return file(19, id >>> 8, id & 255); }
    static byte[] object(int id) { return file(16, id >>> 8, id & 255); }

    static int param(ItemDefinitions d, int key) {
        if (d.clientScriptData == null) return -1;
        Object value = d.clientScriptData.get(key);
        return value instanceof Integer ? (Integer) value : -1;
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String mode = args.length > 1 ? args[1] : "pins";
        if (mode.equals("pins")) pins(); else if (mode.equals("clip")) clip();
        else if (mode.equals("map")) map(Integer.parseInt(args[2]), Integer.parseInt(args[3]), Integer.parseInt(args[4]), Integer.parseInt(args[5]), Integer.parseInt(args[6]));
        else rows();
        System.exit(0);
    }

    /** Compact walkability map: '.' fully free, '#' blocked, 'w' wall-flagged only. */
    static void map(int x0, int y0, int x1, int y1, int plane) {
        for (int x = x0; x <= x1; x += 8) for (int y = y0; y <= y1; y += 8)
            try { com.rs.game.World.getRegion(((x >> 6) << 8) | (y >> 6), true); } catch (Throwable ignored) { }
        try { com.rs.game.World.getRegion(((x1 >> 6) << 8) | (y1 >> 6), true); } catch (Throwable ignored) { }
        System.out.println("MAP plane=" + plane + " x " + x0 + ".." + x1 + " y " + y0 + ".." + y1);
        for (int y = y1; y >= y0; y--) {
            StringBuilder line = new StringBuilder(String.format("%6d ", y));
            for (int x = x0; x <= x1; x++) {
                int mask = com.rs.game.World.getMask(plane, x, y);
                line.append(mask == 0 ? '.' : (mask & 0x43a40000) != 0 || (mask & 0x40000) != 0 ? '#' : 'w');
            }
            System.out.println(line);
        }
        StringBuilder header = new StringBuilder("       ");
        for (int x = x0; x <= x1; x++) header.append(x % 10);
        System.out.println(header + "  (x from " + x0 + ")");
    }

    /** Clip masks around the Ectofuntus trapdoor, stairs, ladder and weathered wall, to pick landing tiles. */
    static void clip() {
        int[][] spots = {
            {3653, 3519, 0}, {3668, 9888, 3}, {3689, 9887, 3}, {3689, 9887, 2},
            {3672, 9887, 2}, {3672, 9887, 1}, {3684, 9887, 1}, {3684, 9887, 0},
            {3670, 9888, 2}, {3670, 9888, 3}, {3658, 3520, 0}, {3678, 9888, 0},
        };
        for (int[] spot : spots) {
            int region = ((spot[0] >> 6) << 8) | (spot[1] >> 6);
            try { com.rs.game.World.getRegion(region, true); } catch (Throwable t) { System.out.println("REGION " + region + " failed " + t); }
            System.out.println("SPOT " + spot[0] + "," + spot[1] + "," + spot[2]);
            for (int dy = 3; dy >= -3; dy--) {
                StringBuilder line = new StringBuilder();
                for (int dx = -3; dx <= 3; dx++)
                    line.append(String.format("%10s", Integer.toHexString(com.rs.game.World.getMask(spot[2], spot[0] + dx, spot[1] + dy))));
                System.out.println("  dy=" + dy + line);
            }
        }
    }

    static void pins() throws Exception {
        Map<String,String> out = new LinkedHashMap<>();
        for (int[] group : new int[][]{BONES, DUNGEON_BONES, ASHES, DUNGEON_ASHES, BONEMEAL, OTHER_ITEMS})
            for (int id : group) out.put("item." + id, sha(item(id)) + "  # " + ItemDefinitions.getItemDefinitions(id).name);
        for (int[] group : new int[][]{ALTARS, ECTO_OBJECTS})
            for (int id : group) out.put("object." + id, sha(object(id)) + "  # " + ObjectDefinitions.getObjectDefinitions(id).name
                    + " " + Arrays.toString(ObjectDefinitions.getObjectDefinitions(id).options));
        for (int id : SEQUENCES) out.put("sequence." + id, sha(file(20, id >>> 7, id & 127)) + "");
        for (int id : GRAPHICS) out.put("graphic." + id, sha(file(21, id >>> 8, id & 255)) + "");
        for (int id : VARBITS) out.put("varbit." + id, sha(file(2, 69, id)) + "");
        for (int id : NPCS) out.put("npc." + id, sha(file(18, id >>> 7, id & 127)) + "");
        System.out.println("# Fourth-pass Prayer cache identities, generated by tools/prayer/PrayerFourthPassProbe.java.");
        System.out.println("format=1");
        System.out.println("revision=950");
        for (Map.Entry<String,String> e : out.entrySet()) {
            if (e.getValue().startsWith("null")) { System.out.println("# MISSING " + e.getKey()); continue; }
            System.out.println(e.getKey() + "=" + e.getValue());
        }
    }

    static void rows() {
        System.out.println("kind\tid\tname\topt0\tparam238\tcert\tlend\tbind\tshard\tstack\tmembers\tparam2240\tparam1047");
        emit("bone", BONES); emit("dbone", DUNGEON_BONES); emit("ash", ASHES); emit("dash", DUNGEON_ASHES);
        emit("meal", BONEMEAL); emit("other", OTHER_ITEMS);
        System.out.println();
        for (int[] group : new int[][]{ALTARS, ECTO_OBJECTS}) for (int id : group) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("OBJECT\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\tsize=" + d.sizeX + "x" + d.sizeY
                    + "\ttransforms=" + Arrays.toString(d.transforms) + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId);
        }
    }

    static void emit(String kind, int[] ids) {
        for (int id : ids) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println(kind + "\t" + id + "\t" + d.name + "\t"
                    + (d.inventoryOptions == null || d.inventoryOptions.length == 0 ? "-" : d.inventoryOptions[0]) + "\t"
                    + param(d, 238) + "\t" + d.certTemplateId + "\t" + d.lendTemplateId + "\t" + d.bindTemplateId + "\t"
                    + d.shardTemplateId + "\t" + d.isStackable() + "\t" + d.isMembersOnly() + "\t"
                    + param(d, 2240) + "\t" + param(d, 1047));
        }
    }
}

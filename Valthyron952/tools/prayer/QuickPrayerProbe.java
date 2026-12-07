import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.TreeMap;

/**
 * Read-only TOP50 prayers probe: quick-prayer/curse-effect cache evidence and SHA-256 pins.
 * Usage: t5_probe prayers tools/prayer/QuickPrayerProbe.java QuickPrayerProbe [pins|vars|rows|scan]
 */
public class QuickPrayerProbe {
    static final int[] VARBITS = {5941,16789,36829,36830,36842,36843,36844,36845,36846,36847,36848,36849,36850,36851,
        45115,45116,34890,34891,34892,11105,11319,2369,16736,38842,27169};
    static final int[] VARPS = {7053,7054,7055,7056,7057,7058,7059,7060,7061,7062,7063,7064,7065,7066,7067,7068,7069,7070,7071,7072,7073,7074,7075,7076,7077,1769,12219,3274};
    static final int[] SCRIPTS = {2299,2300,2303,6805,6807,6808,6799,8050,8051,12081,12107,11990,12233,12004,12006,6803,8565,8499,7083,6431};
    static final int[][] COMPONENTS = {{1430,16},{1430,17},{1430,18},{1458,18},{1458,19},{1458,25},{1458,27},{1458,33},{1458,40},{1458,48},{1458,53},
        {1457,16},{1457,28},{1457,30},{1457,36},{1457,44},{1457,50},{1457,51},{1477,728},{1477,730}};
    static final int[] STRUCTS = {38865,37672,37670,37671};
    static final int[] ENUMS = {8657,6759,6760};

    static String sha(byte[] b) throws Exception {
        if (b == null) return null;
        StringBuilder s = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
        return s.toString();
    }
    static byte[] file(int index, int group, int child) { return Cache.STORE.getIndexes()[index].getFile(group, child); }

    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String mode = args.length > 1 ? args[1] : "vars";
        if (mode.equals("vars")) vars(); else if (mode.equals("pins")) pins(); else if (mode.equals("rows")) rows(); else scan();
        System.exit(0);
    }

    static void vars() throws Exception {
        for (int id : VARBITS) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
            byte[] raw = file(2, 69, id);
            System.out.println("varbit " + id + " -> " + (d == null ? "ABSENT" : "varp " + d.baseVar + " bits " + d.startBit + ".." + d.endBit) + " raw=" + (raw == null ? "null" : raw.length + "b"));
        }
        for (int id : VARPS) {
            byte[] raw = file(2, 16, id);
            System.out.println("varp " + id + " raw=" + (raw == null ? "ABSENT" : raw.length + "b"));
        }
        for (int id : STRUCTS) {
            GeneralRequirementMap s = GeneralRequirementMap.getMap(id);
            System.out.println("struct " + id + " -> " + (s == null ? "ABSENT" : s.getValues()));
        }
        ClientScriptMap names = ClientScriptMap.getMap(8657);
        System.out.println("enum 8657 size " + (names == null ? -1 : names.getSize()) + " first=" + (names == null ? null : names.getStringValue(1)) + " last173=" + (names == null ? null : names.getStringValue(173)) + " 174=" + (names == null ? null : names.getStringValue(174)));
        System.out.println("iface 1890 files=" + Cache.STORE.getIndexes()[3].getLastFileId(1890) + " 1430 files=" + Cache.STORE.getIndexes()[3].getLastFileId(1430));
    }

    /** Preset bit index (param 6670) for every catalogue row of both books; base struct then tiers. */
    static void rows() {
        for (int book = 0; book < 2; book++) {
            ClientScriptMap map = ClientScriptMap.getMap(6759 + book);
            for (int row = 0; row < map.getSize(); row++) {
                GeneralRequirementMap base = GeneralRequirementMap.getMap(map.getIntValue(row));
                StringBuilder tiers = new StringBuilder();
                String name = base.getStringValue(2794);
                if (base.getValues().containsKey(2964L)) {
                    for (long key : new long[]{2964, 2966, 2968}) {
                        GeneralRequirementMap tier = GeneralRequirementMap.getMap(base.getIntValue((int) key));
                        if (tier == null) continue;
                        if (name == null) name = tier.getStringValue(2794);
                        tiers.append(" tier").append(key).append("=").append(tier.getValues().containsKey(6670L) ? tier.getIntValue(6670) : "none");
                    }
                }
                System.out.println((book == 0 ? "normal" : "curses") + " row " + row + " struct " + map.getIntValue(row) + " " + name
                        + " bit6670=" + (base.getValues().containsKey(6670L) ? base.getIntValue(6670) : "none") + tiers);
            }
        }
    }

    static void pins() throws Exception {
        TreeMap<String, String> pins = new TreeMap<String, String>();
        for (int id : VARBITS) pins.put("2.69." + id, sha(file(2, 69, id)));
        for (int id : VARPS) pins.put("2.60." + id, sha(file(2, 60, id)));
        for (int id : SCRIPTS) pins.put("12." + id + ".0", sha(file(12, id, 0)));
        for (int[] c : COMPONENTS) pins.put("3." + c[0] + "." + c[1], sha(file(3, c[0], c[1])));
        int last = Cache.STORE.getIndexes()[3].getLastFileId(1890);
        for (int f = 0; f <= last; f++) if (file(3, 1890, f) != null) pins.put("3.1890." + f, sha(file(3, 1890, f)));
        for (int id : STRUCTS) pins.put("22." + (id >>> 5) + "." + (id & 31), sha(file(22, id >>> 5, id & 31)));
        for (int id : ENUMS) pins.put("17." + (id >>> 8) + "." + (id & 255), sha(file(17, id >>> 8, id & 255)));
        for (java.util.Map.Entry<String, String> e : pins.entrySet()) System.out.println(e.getKey() + "=" + e.getValue());
    }

    /** Every varbit whose base varp is one of the preset/quick-prayer varps. */
    static void scan() {
        for (int id = 0; id < 70000; id++) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
            if (d == null) continue;
            for (int varp : VARPS) if (d.baseVar == varp) System.out.println("varbit " + id + " on varp " + varp + " bits " + d.startBit + ".." + d.endBit);
        }
    }
}

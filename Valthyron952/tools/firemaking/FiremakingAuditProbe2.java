import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** Audit probe 2: structs referenced by log param 8837, fire object colours/models, fire spirit NPC options, enum scan for log keys. */
public final class FiremakingAuditProbe2 {
    static String sha(int index, int shift, int id) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
        if (raw == null) return "MISSING";
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
    static Object field(Object o, String name) {
        try { Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (Exception e) { return "?"; }
    }
    static String str(Object o) {
        if (o instanceof int[]) return Arrays.toString((int[]) o);
        if (o instanceof short[]) return Arrays.toString((short[]) o);
        if (o instanceof String[]) return Arrays.toString((String[]) o);
        if (o instanceof Map) return new TreeMap<Object, Object>((Map<?, ?>) o).toString();
        return String.valueOf(o);
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("=== STRUCTS (item param 8837) ===");
        for (int id : new int[]{16920, 16921, 16922, 16923, 16924, 16925, 16926, 16927, 16928, 16929, 6543, 3707}) {
            try {
                RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(id);
                System.out.println("struct " + id + " | " + (m == null ? "null" : str(m.getValues())) + " | sha=" + sha(22, 5, id));
            } catch (Throwable t) { System.out.println("struct " + id + " ERROR " + t); }
        }
        System.out.println("=== FIRE OBJECT DETAIL ===");
        int[] objects = {70755, 70756, 70757, 70758, 70759, 70760, 70761, 70762, 70763, 70764, 70765, 70766, 70767, 70768, 70769, 70770, 70771,
                43897, 43898, 86503, 100190, 105403, 110269, 110270, 110271, 110272, 110275, 110276, 111979, 113327, 114861, 116638, 118236, 118768, 122242, 131098,
                134173, 134174, 134175, 134176, 134177, 134178, 106601, 106602, 67231, 113326, 49940, 49941, 49949, 43879, 46416, 52767, 59446, 66162, 66365, 73485, 77906, 79298, 87548,
                87797, 94921, 95033, 96599, 100219, 101971, 106217, 110277, 110278, 110279, 110280, 110942, 114143, 114188, 128811, 129134, 131890, 132110, 134470};
        for (int id : objects) {
            try {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                StringBuilder extra = new StringBuilder();
                for (Field f : ObjectDefinitions.class.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object v = f.get(d);
                    if (v instanceof int[] || v instanceof short[] || v instanceof int[][] || v instanceof Map) {
                        String s = v instanceof int[][] ? Arrays.deepToString((int[][]) v) : str(v);
                        if (!"null".equals(s)) extra.append(f.getName()).append('=').append(s).append(' ');
                    }
                }
                System.out.println("object " + id + " | " + d.name + " | options=" + str(d.options) + " | size=" + d.sizeX + "x" + d.sizeY + " | anim=" + str(field(d, "objectAnimation"))
                        + " | " + extra + " | sha=" + sha(16, 8, id));
            } catch (Throwable t) { System.out.println("object " + id + " ERROR " + t); }
        }
        System.out.println("=== NPCS ===");
        for (int id : new int[]{15451, 29607}) {
            NPCDefinitions n = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc " + id + " | " + n.name + " | menuOptions=" + str(n.menuOptions) + " | size=" + n.size + " | combat=" + n.combatLevel + " | transforms=" + str(field(n, "transformTo")) + " | sha=" + sha(18, 7, id));
        }
        System.out.println("=== ENUM SCAN (maps keyed by both 1511 and 29556, or by 58250) ===");
        int last = Cache.STORE.getIndexes()[17].getLastArchiveId();
        int count = 0;
        for (int archive = 0; archive <= last; archive++) {
            int files = Cache.STORE.getIndexes()[17].getLastFileId(archive);
            for (int file = 0; file <= files; file++) {
                int id = (archive << 8) | file;
                try {
                    ClientScriptMap m = ClientScriptMap.getMap(id);
                    if (m == null || m.getValues() == null) continue;
                    Map<Long, Object> v = m.getValues();
                    if ((v.containsKey(1511L) && v.containsKey(29556L)) || v.containsKey(58250L) || (v.containsKey(70755L) && v.containsKey(70765L))) {
                        count++;
                        System.out.println("enum " + id + " keyType=" + m.keyType + " valueType=" + m.valueType + " size=" + v.size() + " | " + str(v).replaceAll("\\s+", " ").substring(0, Math.min(1500, str(v).length())) + " | sha=" + sha(17, 8, id));
                    }
                } catch (Throwable ignored) { }
            }
        }
        System.out.println("enum matches: " + count);
    }
}

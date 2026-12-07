import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** Audit probe: dumps every candidate Firemaking identity (logs, tools, fires, sequences, fire spirits) with params and SHA-256 pins. */
public final class FiremakingAuditProbe {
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
        if (o instanceof String[]) return Arrays.toString((String[]) o);
        if (o instanceof Map) return new TreeMap<Integer, Object>((Map<Integer, Object>) o).toString();
        return String.valueOf(o);
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] items = {590, 592, 1511, 2862, 1521, 1519, 6333, 10810, 1517, 40285, 6332, 12581, 1515, 1513, 40338, 21600, 13567, 29556, 58250,
                34528, 53457, 56649, 56754, 13756, 24121, 57922, 57923, 37770, 37771, 11035, 17377, 31653, 47942, 60740, 3239, 2511, 11760, 20894, 20899, 20900,
                42297, 44594, 63211, 4445, 7404, 7405, 7406, 10328, 10329, 24771, 24772, 24773, 24774, 24775, 24292, 24293, 7329, 7330, 7331, 10326, 10327,
                2946, 13403, 32637, 32638, 39657, 7156, 17678, 20932, 37597, 4073, 13659, 13660, 13661, 13851, 24291, 31442, 14735, 14834, 35222, 37759, 21350,
                23007, 33663, 42517, 42519, 42520, 21340, 3438, 3440, 3442, 3444, 3446, 3448, 6211, 6213, 10808, 12583, 29635, 8865, 17680, 47719, 63600, 9094, 14666, 53934};
        System.out.println("=== ITEMS ===");
        for (int id : items) {
            try {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                System.out.println("item " + id + " | " + d.name + " | inv=" + str(d.inventoryOptions) + " | ground=" + str(d.groundOptions)
                        + " | stack=" + d.isStackable() + " | note=" + d.certTemplateId + " | params=" + str(d.clientScriptData) + " | sha=" + sha(19, 8, id));
            } catch (Throwable t) { System.out.println("item " + id + " ERROR " + t); }
        }
        int[] objects = {70755, 70756, 70757, 70758, 70759, 70760, 70761, 70762, 70763, 70764, 70765, 70766, 70767, 70768, 70769, 70770, 70771,
                12227, 29096, 29152, 29154, 29155, 37970, 38043, 38817, 38818, 38819, 38820, 38821, 38822, 38823, 38824, 38825, 38826, 38827, 38828,
                19881, 19884, 38165, 38166, 25155, 25156, 41687, 41035, 41036, 41037, 41038, 41039, 41040, 1705, 2732, 5981, 11396, 11397, 20000, 20001, 21620, 23046, 27297, 29139, 32099, 37597, 37726, 9072, 13881, 14169, 15156, 4266, 4265, 5499, 5631, 3769, 3109, 10433, 11404,11405,11406,11424,11425,12796,13337,25465};
        System.out.println("=== OBJECTS ===");
        for (int id : objects) {
            try {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                System.out.println("object " + id + " | " + d.name + " | options=" + str(d.options) + " | size=" + d.sizeX + "x" + d.sizeY
                        + " | transforms=" + str(d.transforms) + " | varbit=" + d.configFileId + " varp=" + d.configId
                        + " | anim=" + str(field(d, "objectAnimation")) + " | clip=" + field(d, "clipType") + " | params=" + str(field(d, "clientScriptData")) + " | sha=" + sha(16, 8, id));
            } catch (Throwable t) { System.out.println("object " + id + " ERROR " + t); }
        }
        System.out.println("=== SEQUENCES ===");
        for (int id : new int[]{16700, 16701, 16702, 16703, 16699, 25005, 30200, 733, 3098, 2498}) {
            try {
                AnimationDefinitions a = AnimationDefinitions.getAnimationDefinitions(id);
                System.out.println("sequence " + id + " | ms=" + a.getEmoteTime() + " | sha=" + sha(20, 7, id));
            } catch (Throwable t) { System.out.println("sequence " + id + " ERROR " + t); }
        }
        System.out.println("=== NPCS ===");
        for (int id : new int[]{15451, 29607}) {
            try {
                NPCDefinitions n = NPCDefinitions.getNPCDefinitions(id);
                System.out.println("npc " + id + " | " + n.name + " | options=" + str(field(n, "options")) + " | size=" + n.size + " | combat=" + field(n, "combatLevel")
                        + " | params=" + str(n.clientScriptData) + " | sha=" + sha(18, 7, id));
            } catch (Throwable t) { System.out.println("npc " + id + " ERROR " + t); }
        }
    }
}

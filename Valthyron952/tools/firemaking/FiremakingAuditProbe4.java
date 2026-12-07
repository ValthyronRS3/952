import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** Audit probe 4: permanent bonfires not covered by probe 2 (Menaphos, Mazcab, Hollow Hill, old ToV), plus equipment items. */
public final class FiremakingAuditProbe4 {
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
        if (o instanceof Map) return new TreeMap<Object, Object>((Map<?, ?>) o).toString();
        return String.valueOf(o);
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("=== OBJECTS ===");
        for (int id : new int[]{110273, 110274, 98296, 136972, 136973, 136974, 136975, 92885, 118768, 134173}) {
            try {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                System.out.println("object " + id + " | " + d.name + " | options=" + str(d.options) + " | size=" + d.sizeX + "x" + d.sizeY
                        + " | type=" + field(d, "type") + " | transforms=" + str(field(d, "transformTo")) + " varbit=" + field(d, "varpBit") + " varp=" + field(d, "varp")
                        + " | anim=" + str(field(d, "objectAnimation")) + " | params=" + str(field(d, "parameters")) + " | sha=" + sha(16, 8, id));
            } catch (Throwable t) { System.out.println("object " + id + " ERROR " + t); }
        }
        System.out.println("=== ITEMS ===");
        for (int id : new int[]{13851, 32637, 32638, 39657, 35228, 42517, 42519, 42520, 34528, 53457, 21350, 13756, 37902, 7329, 10327, 2946, 13403, 21340}) {
            try {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                System.out.println("item " + id + " | " + d.getName() + " | inv=" + str(d.inventoryOptions) + " | ground=" + str(field(d, "groundOptions"))
                        + " | stack=" + d.isStackable() + " | equipOpts=" + str(field(d, "equipOptions")) + " | params=" + str(field(d, "clientScriptData")) + " | sha=" + sha(19, 8, id));
            } catch (Throwable t) { System.out.println("item " + id + " ERROR " + t); }
        }
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** 26 Sep 2026 wiki pass probe: identities and SHA-256 pins for the new Firemaking features. */
public final class FiremakingWikiPassProbe {
    static String sha(int index, int shift, int id) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
        if (raw == null) return "MISSING";
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
    static String structSha(int id) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[22].getFile(id / 32, id & 31);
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
        for (int id : new int[]{106601, 106602, 96599, 128811, 70755}) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("object." + id + "=" + sha(16, 8, id) + " # " + d.name + " options=" + str(d.options) + " size=" + d.sizeX + "x" + d.sizeY + " transforms=" + str(d.transforms));
        }
        for (int id : new int[]{21092, 21093, 7377, 7335}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc." + id + "=" + sha(18, 7, id) + " # " + d.getName());
        }
        int[] items = {13851, 32637, 32638, 39657, 32208, 35228, 34528, 50462, 50464, 21340, 7329, 7330, 7331, 10326, 10327,
                44799, 44800, 44801, 44804, 44802, 44803, 44805, 44807, 44808, 556, 554, 562, 559, 564, 563, 560, 558,
                1625, 1627, 1629, 1623, 1621, 1619, 1617, 1631, 995, 12158, 12159, 12160, 12163, 592, 593, 42006, 42007, 42008, 42009,
                9804, 9805, 31289, 34286, 34287, 53789, 53816, 53845};
        for (int id : items) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("item." + id + "=" + sha(19, 8, id) + " # " + d.getName() + " inv=" + str(d.inventoryOptions)
                    + " stack=" + d.isStackable() + " noted=" + d.isNoted() + " cert=" + d.certId + " params=" + str(field(d, "clientScriptData")));
        }
        for (int id : new int[]{31989, 6957}) {
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(id);
            System.out.println("struct." + id + "=" + structSha(id) + " # " + (m == null ? "null" : new TreeMap<Long, Object>(m.getValues()).toString()));
        }
    }
}

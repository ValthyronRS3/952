import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.TreeMap;

/** Audit probe 3: incense stick production params (category, level, XP x10, inputs, alternatives) straight from the 950 item definitions. */
public final class FiremakingIncenseProbe {
    static String sha(int index, int shift, int id) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
        if (raw == null) return "MISSING";
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id = 47685; id <= 47717; id++) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder s = new StringBuilder();
            s.append("item ").append(id).append(" | ").append(d.name).append(" | inv=").append(Arrays.toString(d.inventoryOptions)).append(" | stack=").append(d.isStackable());
            s.append(" | cat=").append(d.getCSOpcode(2640, 0)).append(" lvl=").append(d.getCSOpcode(2645, 0)).append(" xp10=").append(d.getCSOpcode(2697, 0)).append(" out=").append(d.getCSOpcode(2653, 0));
            for (int i = 0; i < 10; i++) { int in = d.getCSOpcode(2655 + i, 0); if (in > 0) s.append(" in").append(i).append('=').append(in).append('x').append(d.getCSOpcode(2665 + i, 0)); }
            for (int i = 0; i < 10; i++) { int st = d.getCSOpcode(2675 + i, 0); if (st > 0) { s.append(" alt").append(i).append("=struct").append(st).append(new TreeMap<Object, Object>(RS3GeneralRequirementMap.getMap(st).getValues())); } }
            for (int i = 0; i < 3; i++) { int t = d.getCSOpcode(2650 + i, 0); if (t > 0) s.append(" tool").append(i).append('=').append(t); }
            s.append(" | params=").append(d.clientScriptData == null ? "null" : new TreeMap<Integer, Object>(d.clientScriptData).toString());
            s.append(" | sha=").append(sha(19, 8, id));
            System.out.println(s);
        }
    }
}

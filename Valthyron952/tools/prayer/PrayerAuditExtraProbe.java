import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** Read-only follow-up probe: decode arbitrary item ids given on the command line (fourth-pass Prayer audit). */
public class PrayerAuditExtraProbe {
    static String sha(byte[] b) throws Exception {
        if (b == null) return "null";
        StringBuilder s = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
        return s.toString();
    }
    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder params = new StringBuilder();
            if (d.clientScriptData != null) {
                TreeMap<Integer, Object> sorted = new TreeMap<>();
                for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) sorted.put(e.getKey(), e.getValue());
                for (Map.Entry<Integer, Object> e : sorted.entrySet()) params.append(e.getKey()).append('=').append(e.getValue()).append(' ');
            }
            System.out.println("ITEM " + id + " | " + d.name + " | opts=" + Arrays.toString(d.inventoryOptions) + " | stack=" + d.isStackable()
                + " | cert=" + d.certTemplateId + " lend=" + d.lendTemplateId + " bind=" + d.bindTemplateId + " shard=" + d.shardTemplateId
                + " | members=" + d.isMembersOnly() + " | sha=" + sha(raw) + " | params: " + params);
        }
        System.exit(0);
    }
}

import com.rs.cache.filestore.store.Store;
import com.rs.cache.loaders.NPCDefinitions;

import java.util.Arrays;

/** Compare the 910 and 950 NPC definitions (models, renderEmote) for key creature ids. */
public final class CacheDefCompare {
    public static void main(String[] args) throws Exception {
        Store old910 = new Store(args[0]);
        Store now950 = new Store(args[1]);
        for (int i = 2; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] a = old910.getIndexes()[18].getFile(id >>> 7, id & 127);
            byte[] b = now950.getIndexes()[18].getFile(id >>> 7, id & 127);
            String da = describe(a, id);
            String db = describe(b, id);
            System.out.println(id + "\n  910: " + da + "\n  950: " + db
                    + (da.equals(db) ? "   [SAME]" : "   [DIFFERENT]"));
        }
    }

    private static String describe(byte[] raw, int id) {
        if (raw == null) return "missing";
        try {
            NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
            return "name=" + d.name + " render=" + d.renderEmote
                    + " models=" + (d.models == null ? "-" : Arrays.toString(d.models));
        } catch (RuntimeException e) { return "undecodable " + e; }
    }
}

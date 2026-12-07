import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Skills11 necromancy probe: prints cache options of disturbance NPCs / objects and SHA pins for new ids. */
public final class NecromancySkills11Probe {
    static String sha(int index, int id, int shift) {
        try {
            byte[] b = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (b == null) return null;
            StringBuilder s = new StringBuilder();
            for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
            return s.toString();
        } catch (Exception e) { return null; }
    }
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int id : new int[]{30419, 30492, 30493, 30494, 30495, 30496, 30497, 30498, 30499, 31108, 30500, 30432, 30433, 30434, 30482}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc " + id + " " + d.name + " opts=" + Arrays.toString(d.menuOptions) + " size=" + d.size
                + " transforms=" + (d.transformTo == null ? "-" : Arrays.toString(d.transformTo)) + " sha=" + sha(18, id, 7));
        }
        for (int id : new int[]{126997, 126998, 126999, 127317, 127318, 52843, 52844, 52845, 52846, 130827, 130828, 131617, 131618, 127148, 127166, 129009, 133792, 133793, 127375}) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("obj " + id + " " + d.name + " opts=" + Arrays.toString(d.options) + " sha=" + sha(16, id, 8));
        }
        for (int id : new int[]{28904, 56398, 56400, 57198, 57871, 57873, 57068, 57069, 57070, 55633, 56412, 61760, 49768, 55215, 55228, 56758, 55599, 55600, 55601, 55623, 55625, 55627, 55629, 55631, 526, 532, 534, 6812, 55336, 55637, 55596, 55597}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("item." + id + "=" + sha(19, id, 8) + "   # " + d.getName() + " stack=" + d.isStackable());
        }
        for (int multi : new int[]{127375}) {
            ObjectDefinitions m = ObjectDefinitions.getObjectDefinitions(multi);
            System.out.println(multi + " transforms=" + (m.transforms == null ? "-" : Arrays.toString(m.transforms)));
        }
        for (int id : new int[]{126997, 126998, 126999, 52843, 52844, 130827, 131617})
            System.out.println("object." + id + "=" + sha(16, id, 8));
        for (int id : new int[]{30419}) System.out.println("npc." + id + "=" + sha(18, id, 7));
    }
}

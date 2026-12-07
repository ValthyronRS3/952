import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.ItemsContainerDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** r6 economy: the free-sample section's container candidates and component 1265:14. */
public final class EconomyFreeSectionProbe {
    static String sha(byte[] raw) throws Exception { StringBuilder s = new StringBuilder(); for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) s.append(String.format("%02x", b & 255)); return s.toString(); }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] candidates = {318, 647, 650, 658, 754};
        Map<Integer, List<String>> drawn = new HashMap<>();
        int interfaces = Cache.STORE.getIndexes()[3].getLastArchiveId() + 1, scanned = 0;
        for (int id = 0; id < interfaces; id++) {
            IComponentDefinitions[] defs;
            try { defs = IComponentDefinitions.getInterface(id); } catch (Throwable ignored) { continue; }
            if (defs == null) continue; scanned++;
            for (int i = 0; i < defs.length; i++) {
                IComponentDefinitions c = defs[i];
                if (c == null || c.invTransmitList == null) continue;
                for (int container : c.invTransmitList) drawn.computeIfAbsent(container, k -> new ArrayList<>()).add(id + ":" + i);
            }
        }
        System.out.println("interfaces scanned=" + scanned);
        for (int id : candidates) {
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(5, id);
            ItemsContainerDefinitions d = ItemsContainerDefinitions.getItemsContainerDefinitions(id);
            System.out.println("container " + id + " length=" + d.length + " stockFlag=" + (d.itemIds != null) + " drawnBy=" + drawn.getOrDefault(id, Collections.emptyList()) + " sha256=" + sha(raw) + " raw=" + Arrays.toString(raw));
        }
        for (int comp : new int[]{13, 14, 15, 16, 17, 18, 19, 20}) {
            byte[] raw = Cache.STORE.getIndexes()[3].getFile(1265, comp);
            IComponentDefinitions c = IComponentDefinitions.getInterface(1265)[comp];
            System.out.println("1265:" + comp + " type=" + c.type + " bytes=" + raw.length + " sha256=" + sha(raw));
        }
    }
}

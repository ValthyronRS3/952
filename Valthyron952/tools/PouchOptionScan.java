import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/** Every item in the 950 cache whose inventory options mention the money pouch. */
public final class PouchOptionScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int groups = Cache.STORE.getIndexes()[19].getLastArchiveId() + 1;
        int scanned = 0, hits = 0;
        for (int group = 0; group < groups; group++) {
            for (int file = 0; file < 256; file++) {
                byte[] bytes;
                try { bytes = Cache.STORE.getIndexes()[19].getFile(group, file); }
                catch (RuntimeException missing) { continue; }
                if (bytes == null) continue;
                int id = (group << 8) | file;
                ItemDefinitions d;
                try { d = ItemDefinitions.decodeStrict947(id, bytes, null); }
                catch (RuntimeException | Error broken) { continue; }
                scanned++;
                if (d.inventoryOptions == null) continue;
                for (String option : d.inventoryOptions) {
                    if (option == null || !option.toLowerCase(java.util.Locale.ROOT).contains("pouch")) continue;
                    if (!option.toLowerCase(java.util.Locale.ROOT).startsWith("add")) continue;
                    hits++;
                    System.out.println(id + "\t" + d.getName() + "\tstackable=" + d.isStackable()
                            + "\t" + Arrays.toString(d.inventoryOptions));
                    break;
                }
            }
        }
        System.out.println("scanned=" + scanned + " itemsWithAddToPouch=" + hits);
    }
}

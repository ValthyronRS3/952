import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Every item carrying any of the lamp skill-choice params 4018..4023 or 7946, with the flags it sets. */
public final class LampChoiceProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] params = {4018, 4019, 4020, 4021, 4022, 4023, 7946};
        int last = Cache.STORE.getIndexes()[19].getLastArchiveId() * 256 + 255;
        int found = 0;
        for (int id = 0; id <= last; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException e) { continue; }
            if (d == null) continue;
            StringBuilder flags = new StringBuilder();
            for (int p : params) { int iv = d.getCSOpcode(p); if (iv != 0) flags.append(p).append('=').append(iv).append(' '); }
            if (flags.length() == 0) continue;
            found++;
            System.out.println(id + "\t" + d.getName() + "\t" + Arrays.toString(d.inventoryOptions) + "\t" + flags + "\t58=" + d.getCSOpcode(58) + " 124=" + d.getCSOpcode(124) + " 4242=" + d.getCSOpcode(4242));
        }
        System.out.println("items with choice params: " + found);
        System.exit(0);
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.utils.Utils;

import java.nio.file.Paths;

/** Every item with a production record: id, name, param 2645 (level) and 2697 (XP x10). */
public final class ProductionXpDump {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int size = Utils.getItemDefinitionsSize();
        System.err.println("item definitions: " + size);
        for (int id = 0; id < size; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); }
            catch (RuntimeException missing) { continue; }
            if (d == null) continue;
            int xp10 = d.getCSOpcode(2697, -1);
            if (xp10 < 0) continue;
            int level = d.getCSOpcode(2645, 0);
            String name = d.getName();
            if (name == null || name.trim().isEmpty()) continue;
            System.out.println(id + "\t" + name.replace('\t', ' ') + "\t" + xp10 + "\t" + level);
        }
    }
}

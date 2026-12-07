import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 runecrafting: item names, backpack options, worn options and params for the given ids. */
public class RcItemProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) for (String s : args[i].split(",")) {
            int id = Integer.parseInt(s.trim());
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM " + id + " name=" + d.getName() + " stack=" + d.isStackable() + " slot=" + d.equipSlot + " inv=" + Arrays.toString(d.inventoryOptions)
                + " worn=" + Arrays.toString(d.getEquipmentOptions()) + " params=" + (d.clientScriptData == null ? "{}" : new TreeMap<>(d.clientScriptData)));
        }
        System.exit(0);
    }
}

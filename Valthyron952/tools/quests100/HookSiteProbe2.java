import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

public final class HookSiteProbe2 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{36755, 36751, 36754, 69836, 69860, 69861, 36781}) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("obj " + id + " '" + d.name + "' opts=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY + " varbit=" + d.configFileId + " transforms=" + Arrays.toString(d.transforms));
        }
        for (int id : new int[]{952, 1205, 1277, 1351, 1925, 1931, 526, 1511, 590, 41356, 41374, 41352, 2138}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("item " + id + " '" + d.getName() + "' inv=" + Arrays.toString(d.inventoryOptions) + " worn=" + Arrays.toString(d.getEquipmentOptions()) + " noted=" + d.isNoted() + " stack=" + d.isStackable());
        }
        System.exit(0);
    }
}

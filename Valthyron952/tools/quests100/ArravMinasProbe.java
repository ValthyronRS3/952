import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** Shield of Arrav fix round 1: the Varrock Museum antique lamps (Kudos) 11185-11188 and Historian Minas 5931. */
public final class ArravMinasProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id = 11183; id <= 11190; id++) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d == null) continue;
            Map<Integer, Object> params = new TreeMap<>();
            if (d.clientScriptData != null) for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) params.put(e.getKey(), e.getValue());
            System.out.println("item " + id + " '" + d.getName() + "' inv=" + Arrays.toString(d.inventoryOptions) + " noted=" + d.isNoted() + " members=" + d.isMembersOnly() + " params=" + params);
        }
        NPCDefinitions n = NPCDefinitions.getNPCDefinitions(5931);
        System.out.println("npc 5931 '" + n.name + "' ops=" + Arrays.toString(n.menuOptions) + " transforms=" + Arrays.toString(n.transformTo));
        System.exit(0);
    }
}

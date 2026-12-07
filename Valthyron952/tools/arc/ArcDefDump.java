import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Dumps definitions: args o:<id>[-<id>] n:<id>[-<id>] i:<id>[-<id>]. */
public final class ArcDefDump {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String kind = args[a].substring(0, 1); String[] r = args[a].substring(2).split("-");
            int from = Integer.parseInt(r[0]), to = r.length > 1 ? Integer.parseInt(r[1]) : from;
            for (int id = from; id <= to; id++) {
                try {
                    if (kind.equals("o")) {
                        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                        System.out.println("o" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\tsize=" + d.sizeX + "x" + d.sizeY + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId + "\tto=" + Arrays.toString(d.transforms));
                    } else if (kind.equals("n")) {
                        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                        System.out.println("n" + id + "\t" + d.name + "\t" + Arrays.toString(d.menuOptions) + "\tcb=" + d.combatLevel + "\tvarbit=" + d.varbitId + "\tvarp=" + d.varId + "\tto=" + Arrays.toString(d.transformTo));
                    } else {
                        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                        System.out.println("i" + id + "\t" + d.getName() + "\tinv=" + Arrays.toString(d.inventoryOptions) + "\tstack=" + d.isStackable() + "\tnote=" + d.getCertId() + "\tvalue=" + d.getValue());
                    }
                } catch (Throwable t) { System.out.println(kind + id + "\tERR " + t); }
            }
        }
    }
}

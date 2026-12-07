import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Let Them Eat Pie survey: names, menus, multi tables and params of the ids the quest uses. */
public final class PieDefProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            String kind = a[i].substring(0, 1); int id = Integer.parseInt(a[i].substring(1));
            if (kind.equals("i")) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                System.out.println("item " + id + " '" + d.name + "' inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions)
                        + " stack=" + d.isStackable() + " noted=" + d.isNoted() + " cert=" + d.certId + " value=" + d.value + " params=" + d.clientScriptData);
            } else if (kind.equals("o")) {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                System.out.println("object " + id + " '" + d.name + "' ops=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY
                        + (d.transforms != null ? " multi varbit=" + d.configFileId + " varp=" + d.configId + " -> " + Arrays.toString(d.transforms) : ""));
            } else if (kind.equals("n")) {
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                String[] ops = new String[5]; for (int k = 0; k < 5; k++) ops[k] = d.getOption(k);
                System.out.println("npc " + id + " '" + d.name + "' ops=" + Arrays.toString(ops) + " combat=" + d.combatLevel
                        + (d.transformTo != null ? " multi varbit=" + d.varbitId + " varp=" + d.varId + " -> " + Arrays.toString(d.transformTo) : "") + " params=" + d.clientScriptData);
            } else if (kind.equals("v")) {
                VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
                System.out.println("varbit " + id + " base=" + d.baseVar + " bits=" + d.startBit + ".." + d.endBit + " domain=" + d.varDomain);
            }
        }
        System.exit(0);
    }
}

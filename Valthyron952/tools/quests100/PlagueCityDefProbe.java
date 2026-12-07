import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Read-only: names, options and multi tables of the ids Plague City uses. args: cache npc=a,b item=.. object=.. varbit=.. */
public final class PlagueCityDefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] kv = args[a].split("=", 2);
            for (String raw : kv[1].split(",")) {
                int id = Integer.parseInt(raw.trim());
                switch (kv[0]) {
                    case "npc": {
                        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                        System.out.println("NPC " + id + " \"" + d.name + "\" cb=" + d.combatLevel + " ops=" + Arrays.toString(d.menuOptions) + " heads=" + Arrays.toString(d.headModels)
                                + " varbit=" + d.varbitId + " varp=" + d.varId + " transforms=" + Arrays.toString(d.transformTo) + " size=" + d.size + " params=" + d.clientScriptData);
                        break;
                    }
                    case "item": {
                        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                        System.out.println("ITEM " + id + " \"" + d.name + "\" inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions) + " equipSlot=" + d.equipSlot
                                + " stack=" + d.isStackable() + " params=" + d.clientScriptData);
                        break;
                    }
                    case "object": {
                        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                        System.out.println("OBJECT " + id + " \"" + d.name + "\" ops=" + Arrays.toString(d.options) + " varbit=" + d.configFileId + " varp=" + d.configId + " transforms=" + Arrays.toString(d.transforms)
                                + " size=" + d.sizeX + "x" + d.sizeY + " anim=" + d.objectAnimation);
                        break;
                    }
                    case "varbit": {
                        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
                        System.out.println("VARBIT " + id + " base=" + d.baseVar + " bits=" + d.startBit + "-" + d.endBit);
                        break;
                    }
                    default: throw new IllegalArgumentException(kv[0]);
                }
            }
        }
        System.exit(0);
    }
}

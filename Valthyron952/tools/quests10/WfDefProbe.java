import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Read-only (Waterfall Quest survey): names, options, sizes and key params of the ids the quest uses. args: cache npc=.. item=.. object=.. */
public final class WfDefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] kv = args[i].split("=", 2);
            for (String s : kv[1].split(",")) {
                int id = Integer.parseInt(s.trim());
                if (kv[0].equals("npc")) {
                    NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                    System.out.println("NPC " + id + " '" + d.name + "' ops=" + Arrays.toString(d.menuOptions) + " size=" + d.size + " level=" + d.combatLevel + " varbit=" + d.varbitId + " varp=" + d.varId + " transforms=" + Arrays.toString(d.transformTo));
                } else if (kv[0].equals("item")) {
                    ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                    System.out.println("ITEM " + id + " '" + d.name + "' inv=" + Arrays.toString(d.inventoryOptions) + " stack=" + d.isStackable() + " slot=" + d.equipSlot + " note=" + d.certId);
                } else {
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                    System.out.println("OBJ " + id + " '" + d.name + "' ops=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY + " clip=" + d.clipType + " varbit=" + d.configFileId + " varp=" + d.configId + " transforms=" + Arrays.toString(d.transforms));
                }
            }
        }
        System.exit(0);
    }
}

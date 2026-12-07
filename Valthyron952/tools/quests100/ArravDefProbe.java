import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Shield of Arrav survey: NPC, item and object definitions by id (npc=.. item=.. object=..). */
public final class ArravDefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] kv = args[a].split("=");
            for (String s : kv[1].split(",")) {
                int id = Integer.parseInt(s);
                if (kv[0].equals("npc")) {
                    NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                    System.out.println("npc " + id + " '" + d.name + "' ops=" + Arrays.toString(d.menuOptions) + " combat=" + d.combatLevel + " size=" + d.size
                            + " varp=" + d.varId + " transforms=" + Arrays.toString(d.transformTo));
                } else if (kv[0].equals("item")) {
                    ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                    System.out.println("item " + id + " '" + d.getName() + "' inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions)
                            + " stack=" + d.isStackable() + " noted=" + d.isNoted() + " members=" + d.isMembersOnly());
                } else {
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                    System.out.println("object " + id + " '" + d.name + "' ops=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY
                            + " varp=" + d.configId + " varbit=" + d.configFileId + " transforms=" + Arrays.toString(d.transforms) + " anim=" + Arrays.toString(d.objectAnimation));
                }
            }
        }
        System.exit(0);
    }
}

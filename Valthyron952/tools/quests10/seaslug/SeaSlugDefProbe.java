import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** QUESTS10 sea-slug: read-only definition dump. args: cache npc=a,b item=c,d object=e,f */
public final class SeaSlugDefProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            String[] kv = a[i].split("=");
            for (String s : kv[1].split(",")) {
                int id = Integer.parseInt(s.trim());
                if (kv[0].equals("npc")) {
                    NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                    System.out.println("NPC " + id + " " + d.getName() + " ops=" + Arrays.toString(d.menuOptions) + " lvl=" + d.combatLevel + " size=" + d.size
                            + " heads=" + Arrays.toString(d.headModels) + " varbit=" + d.varbitId + " varp=" + d.varId + " to=" + Arrays.toString(d.transformTo)
                            + " params=" + d.clientScriptData);
                } else if (kv[0].equals("item")) {
                    ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                    System.out.println("ITEM " + id + " " + d.getName() + " inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions)
                            + " stack=" + d.isStackable() + " params=" + d.clientScriptData);
                } else {
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                    System.out.println("OBJ " + id + " " + d.name + " ops=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY + " anim=" + d.objectAnimation
                            + " varbit=" + d.configFileId + " varp=" + d.configId + " to=" + Arrays.toString(d.transforms));
                }
            }
        }
        System.exit(0);
    }
}

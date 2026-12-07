import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** The Knight's Sword: prints object (o123), NPC (n123) and item (i123) definitions. */
public final class KsDefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            char k = args[a].charAt(0); int id = Integer.parseInt(args[a].substring(1));
            if (k == 'o') {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                System.out.println("object " + id + " '" + d.name + "' opts=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY
                        + " transforms=" + Arrays.toString(d.transforms) + " varp=" + d.configId + " varbit=" + d.configFileId + " anim=" + Arrays.toString(d.objectAnimation));
            } else if (k == 'n') {
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                System.out.println("npc " + id + " '" + d.name + "' opts=" + Arrays.toString(d.menuOptions) + " combat=" + d.combatLevel
                        + " transforms=" + Arrays.toString(d.transformTo) + " varp=" + d.varId + " varbit=" + d.varbitId + " heads=" + Arrays.toString(d.headModels));
            } else {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                System.out.println("item " + id + " '" + d.getName() + "' inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions)
                        + " stack=" + d.isStackable() + " noted=" + d.noted + " cert=" + d.certTemplateId + " params=" + d.clientScriptData);
            }
        }
        System.exit(0);
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Imp Catcher: dump the quest's NPC, item and loc definitions (read-only). */
public final class ImpCatcherDefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] npcs = {706, 16187, 14759, 14718, 16177, 24152, 24153, 24154, 24155, 24156, 24157, 24158, 24159, 24160, 24161, 24162, 24163, 24164, 24165, 24166, 708, 709};
        for (int id : npcs) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("NPC " + id + " '" + d.name + "' lvl=" + d.combatLevel + " size=" + d.size + " opts=" + Arrays.toString(d.menuOptions)
                + " varbit=" + d.varbitId + " varp=" + d.varId + " transform=" + Arrays.toString(d.transformTo) + " render=" + d.renderEmote
                + " heads=" + Arrays.toString(d.headModels) + " params=" + d.clientScriptData);
        }
        int[] items = {39836, 39837, 39838, 39839, 39840, 39841, 1478, 4456, 1921, 1923, 1925, 1929, 1470, 1472, 1474, 1476};
        for (int id : items) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM " + id + " '" + d.name + "' inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions)
                + " stack=" + d.stackable + " value=" + d.value + " members=" + d.membersOnly + " params=" + d.clientScriptData);
        }
        int[] locs = {61976, 16169, 16170, 106606, 106607, 106608, 106609, 106610, 106611, 106612, 106613, 106614, 106615, 106616, 2452, 2454, 2455, 2456};
        for (int id : locs) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("LOC " + id + " '" + d.name + "' opts=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY + " clip=" + d.clipType
                + " varbit=" + d.configFileId + " varp=" + d.configId + " transforms=" + Arrays.toString(d.transforms) + " anim=" + Arrays.toString(d.objectAnimation));
        }
    }
}

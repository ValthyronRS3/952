import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import java.nio.file.Paths;
import java.util.Arrays;

/** Elemental Workshop I: names, options and multiloc tables of every cache id the module uses. */
public final class EwDefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] objs = {3415, 3416, 26113, 26114, 26115, 3394, 3395, 3397, 3398, 3399, 3400, 3401, 3402, 3406, 3409, 3403, 3404, 3405, 3407, 3410, 3411, 18509, 18510, 18511, 18512, 18515, 18516, 18525, 18526, 18519, 18520, 18521, 18522, 18523, 18513, 18514, 18524, 2016, 2018, 11669, 18530, 18587, 18506, 18507, 18508};
        for (int id : objs) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("obj " + id + " '" + d.name + "' opts=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY
                    + (d.transforms != null ? " transforms=" + Arrays.toString(d.transforms) + " varp=" + d.configId + " varbit=" + d.configFileId : "") + " anim=" + d.objectAnimation);
        }
        for (int id : new int[]{4910, 4911, 1020}) {
            NPCDefinitions n = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc " + id + " '" + n.name + "' lvl=" + n.combatLevel + " size=" + n.size + " opts=" + Arrays.toString(n.menuOptions)
                    + " transform=" + Arrays.toString(n.transformTo) + " varbit=" + n.varbitId + " params=" + n.clientScriptData);
        }
        for (int id : new int[]{2886, 2887, 2888, 2889, 2890, 2891, 2892, 2893, 9715, 1480, 453, 1741, 1734, 1733, 946, 2347}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("item " + id + " '" + d.name + "' inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions) + " noted=" + d.certTemplateId + " stack=" + d.stackable);
        }
        for (int vb = 13254; vb <= 13265; vb++) {
            VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(vb);
            System.out.println("varbit " + vb + " base=" + b.baseVar + " bits=" + b.startBit + ".." + b.endBit);
        }
        System.exit(0);
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Murder Mystery survey: object/NPC/item definitions, varbit 11299 and every varbit on varp 2364. */
public final class MmDefProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int[] objs = {26123, 26110, 26111, 26112, 2663, 26122, 2656, 2657, 2658, 2659, 2660, 2661, 2654, 2655, 2843, 26109, 26120, 26121, 2664, 2665, 25682, 25683, 25718, 25748, 25750, 25716, 26130, 26131};
        for (int id : objs) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("obj " + id + " " + d.name + " " + Arrays.toString(d.options) + " vb=" + d.configFileId + " cfg=" + d.configId + " tr=" + Arrays.toString(d.transforms) + " size=" + d.sizeX + "x" + d.sizeY);
        }
        for (int vb : new int[]{11299}) {
            VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(vb);
            System.out.println("varbit " + vb + " base=" + b.baseVar + " bits=" + b.startBit + ".." + b.endBit);
        }
        for (int vb = 0; vb < 60000; vb++) {
            try {
                VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(vb);
                if (b != null && b.baseVar == 2364) System.out.println("varbit-on-2364 " + vb + " bits=" + b.startBit + ".." + b.endBit);
            } catch (Throwable t) { }
        }
        for (int id = 806; id <= 821; id++) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc " + id + " " + d.name + " " + Arrays.toString(d.menuOptions) + " vb=" + d.varbitId + " tr=" + Arrays.toString(d.transformTo) + " lvl=" + d.combatLevel);
        }
        for (int id : new int[]{6178, 6179, 6180}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc " + id + " " + d.name + " " + Arrays.toString(d.menuOptions) + " vb=" + d.varbitId + " tr=" + Arrays.toString(d.transformTo));
        }
        int[] items = new int[30];
        for (int i = 0; i < 27; i++) items[i] = 1796 + i;
        items[27] = 1931; items[28] = 1933; items[29] = 995;
        for (int id : items) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("item " + id + " " + d.getName() + " inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions) + " stack=" + d.isStackable() + " noted=" + d.isNoted());
        }
        System.exit(0);
    }
}

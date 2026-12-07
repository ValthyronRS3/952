import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Explains the competing same-name potion ids found by the dose-chain derivation (options, stackability, params). */
public class HerbloreDoseIdProbe {
    static String params(ItemDefinitions d, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int p = from; p <= to; p++) { int v = d.getCSOpcode(p, 0); if (v != 0) sb.append(p).append('=').append(v).append(' '); }
        return sb.toString();
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{113, 115, 25569, 34397, 34399, 14209, 14211, 14249, 14251, 27504, 27506, 187, 25487, 5937, 25495, 5940, 25503, 15332, 15333, 55959, 55960, 55961, 20023, 20043, 49079, 51048, 2428, 121, 23191, 23193, 32843, 32845, 6685, 23351, 15332, 48243, 199, 249}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM " + id + "\t" + d.name + "\t" + Arrays.toString(d.inventoryOptions) + "\tstack=" + d.isStackable() + "\tequip=" + d.getEquipSlot() + "\t" + params(d, 2600, 3000));
        }
    }
}

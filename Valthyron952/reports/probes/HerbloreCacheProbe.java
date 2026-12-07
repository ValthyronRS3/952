import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.*;

/** Dumps every item whose production category (param 2640) is Herblore (9), with its recipe params, plus reward-only records. */
public class HerbloreCacheProbe {
    static String params(ItemDefinitions d, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int p = from; p <= to; p++) { int v = d.getCSOpcode(p, 0); if (v != 0) sb.append(p).append('=').append(v).append(' '); }
        return sb.toString();
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int max = args.length > 1 ? Integer.parseInt(args[1]) : 60000;
        Set<Integer> structs = new TreeSet<>();
        int count = 0, rewardOnly = 0;
        for (int id = 0; id < max; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.isNoted()) continue;
            int cat = d.getCSOpcode(2640, 0), rewardCat = d.getCSOpcode(2696, 0);
            if (cat != 9 && rewardCat != 9) continue;
            String opts = Arrays.toString(d.inventoryOptions);
            if (cat == 9) {
                count++;
                int output = d.getCSOpcode(2989, id);
                ItemDefinitions r = ItemDefinitions.getItemDefinitions(output);
                System.out.println("REC " + id + "\t" + d.name + "\t" + opts + "\tlevel=" + d.getCSOpcode(2645, 0) + "\tqty=" + d.getCSOpcode(2653, 1)
                    + "\txp10=" + r.getCSOpcode(2697, -1) + "\tout=" + output + (output != id ? "(" + r.name + ")" : "")
                    + "\t2641=" + d.getCSOpcode(2641, 0) + "\t2698=" + r.getCSOpcode(2698, 0) + "\t2696=" + rewardCat
                    + "\t| " + params(d, 2642, 2700) + "| 2989=" + d.getCSOpcode(2989, 0) + " " + params(d, 2990, 3000));
                for (int i = 0; i < 10; i++) { int s = d.getCSOpcode(2675 + i, 0); if (s > 0) structs.add(s); }
            } else {
                rewardOnly++;
                System.out.println("RWD " + id + "\t" + d.name + "\t" + opts + "\t" + params(d, 2640, 2700));
            }
        }
        System.out.println("records=" + count + " rewardOnly=" + rewardOnly);
        for (int s : structs) {
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(s);
            StringBuilder sb = new StringBuilder("STRUCT " + s + ": ");
            for (int p = 2640; p < 2700; p++) { int v = m.getIntValue(p); if (v != 0 && v != -1) sb.append(p).append('=').append(v).append('(').append(name(v)).append(") "); }
            System.out.println(sb);
        }
        // Grimy herbs, secondaries and dose chains of interest: any params at all?
        for (int id : new int[]{199, 201, 203, 205, 207, 3049, 12174, 209, 14836, 211, 213, 3051, 215, 2485, 217, 219, 21626, 37975, 48243, 249, 251, 253, 48211, 227, 229, 32843, 23191, 48962, 233, 237, 235, 1973, 1975, 121, 2428, 15332, 15333, 15334, 15335, 33210, 55962, 49039, 55965, 13572}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM " + id + "\t" + d.name + "\t" + Arrays.toString(d.inventoryOptions) + "\tstack=" + d.isStackable() + "\t" + params(d, 2600, 2760) + " 2989=" + d.getCSOpcode(2989, 0));
        }
    }
    static String name(int id) { try { ItemDefinitions d = ItemDefinitions.getItemDefinitions(id); return d != null && d.loaded ? d.name : "?"; } catch (Throwable t) { return "?"; } }
}

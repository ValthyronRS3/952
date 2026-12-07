import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Dumps the params of the primal fruits, vials and dust items, and scans every item for a record that outputs Primal fruit pulp (48966) or consumes a fruit. */
public class HerbloreFruitProbe {
    static String params(ItemDefinitions d, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int p = from; p <= to; p++) { int v = d.getCSOpcode(p, 0); if (v != 0) sb.append(p).append('=').append(v).append(' '); }
        return sb.toString();
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] fruits = {48578, 48580, 48582, 48584, 48586, 48588, 48771, 48773, 48897, 48898, 48899, 48900, 48901, 48902, 48903, 48904, 18676, 48966};
        Set<Integer> fruitSet = new HashSet<>(); for (int f : fruits) fruitSet.add(f);
        for (int id : new int[]{48578, 48580, 48582, 48584, 48586, 48588, 48771, 48773, 48897, 48898, 48899, 48900, 48901, 48902, 48903, 48904, 18676, 48966, 227, 229, 9086, 9085, 2389, 2390, 20878, 30363, 1973, 1975, 23191, 32843, 48961, 48960, 5976, 5935, 5974, 6812, 6810, 49123, 1615, 37914, 55340, 55697, 12109, 10148, 10142}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM " + id + "\t" + d.name + "\t" + Arrays.toString(d.inventoryOptions) + "\tstack=" + d.isStackable() + "\tnoted=" + d.isNoted() + "\t" + params(d, 2600, 3000));
        }
        for (int id = 0; id < 60000; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.isNoted()) continue;
            boolean hit = d.getCSOpcode(2989, 0) == 48966;
            for (int p = 2655; p <= 2664 && !hit; p++) hit = fruitSet.contains(d.getCSOpcode(p, 0));
            if (hit) System.out.println("SCAN " + id + "\t" + d.name + "\t" + Arrays.toString(d.inventoryOptions) + "\t" + params(d, 2640, 2700) + " 2989=" + d.getCSOpcode(2989, 0));
        }
        System.out.println("done");
    }
}

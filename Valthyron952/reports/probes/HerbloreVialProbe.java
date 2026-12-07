import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/**
 * Dumps every client-script param of the bomb / powerburst / adrenaline-renewal production records next to
 * reference records whose empty-vial return is already known, and reports the container of every input and
 * output item, so the per-row vial return can be sourced instead of guessed.
 */
public class HerbloreVialProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] records = {
            // bombs
            48954, 48955, 48956, 48957, 48958, 48959, 48951, 48952, 48953,
            // powerbursts
            50880, 50888, 50889, 49095, 49113, 49114, 49087, 49111, 49112,
            49063, 49105, 49106, 49055, 49103, 49104, 49071, 49107, 49108,
            // adrenaline renewal
            49079, 49109, 49110, 51048, 51049, 51050,
            // references with a known return
            15333, 33210, 49115, 121, 39067,
        };
        for (int r : records) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(r);
            System.out.println("RECORD " + r + " " + name(r));
            if (d.clientScriptData == null) { System.out.println("   (no params)"); continue; }
            List<Integer> keys = new ArrayList<Integer>(d.clientScriptData.keySet());
            Collections.sort(keys);
            StringBuilder sb = new StringBuilder("   ");
            for (int k : keys) {
                Object v = d.clientScriptData.get(k);
                sb.append(k).append('=').append(v);
                if (v instanceof Integer) {
                    int iv = ((Integer) v).intValue();
                    if (iv > 0 && iv < 70000) {
                        String n = name(iv);
                        if (n != null && !n.equals("?") && !n.equalsIgnoreCase("null")) sb.append('(').append(n).append(')');
                    }
                }
                sb.append(' ');
            }
            System.out.println(sb);
        }
        System.out.println();
        // Containers of every item the 33 rows name, plus the reference potions.
        int[] items = {
            48960, 48961, 48962, 25501, 25503, 12140, 12142, 6685, 6687, 44077, 44079, 48221, 48223,
            3008, 3010, 39212, 39214, 39230, 48921, 48922, 48923, 48925, 48926, 44828, 49460, 15272,
            44808, 44811, 566, 562, 565, 259, 265, 267, 3000, 48211, 229, 227,
            48954, 48957, 48951, 50880, 49095, 49087, 49063, 49055, 49071, 49079, 39067, 39069,
        };
        for (int id : items) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM " + id + " " + pad(name(id)) + " options=" + Arrays.toString(d.inventoryOptions)
                + " stack=" + d.stackable + " value=" + d.value);
        }
    }

    static String pad(String s) {
        StringBuilder b = new StringBuilder(s == null ? "?" : s);
        while (b.length() < 30) b.append(' ');
        return b.toString();
    }

    static String name(int id) {
        try { ItemDefinitions d = ItemDefinitions.getItemDefinitions(id); return d != null && d.loaded ? d.name : "?"; }
        catch (Throwable t) { return "?"; }
    }
}

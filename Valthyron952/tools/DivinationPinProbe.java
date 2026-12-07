import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.InputStream;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Divination implementation probe.
 *
 * Walks the thirteen native weave grids (production UI catalog categories 7814..7825 and 3300),
 * decodes every product's category-26 production params exactly as the runtime reader will, and
 * emits: (1) the TSV row set, (2) the SHA-256 pin line for every id the reader touches.
 *
 * Pin shifts follow the existing readers: object 16/8, npc 18/7, item 19/8, sequence 20/7,
 * graphic 21/8, struct 22/5; varbits are index 2 archive 69 (Native950FarmingConstructionAssets).
 */
public class DivinationPinProbe {

    static final int[] CATEGORIES = {7814, 7815, 7816, 7817, 7818, 7819, 7820, 7821, 7822, 7823, 7824, 7825, 3300};
    static final int[] TIER_ENERGY = {29313, 29314, 29315, 29316, 29317, 29318, 29319, 29320, 29321, 29322, 29323, 29324, 31312};

    static final TreeSet<Integer> items = new TreeSet<>();
    static final TreeSet<Integer> structs = new TreeSet<>();

    static int index(String kind) {
        return kind.equals("object") ? 16 : kind.equals("npc") ? 18 : kind.equals("item") ? 19
             : kind.equals("graphic") ? 21 : kind.equals("struct") ? 22 : kind.equals("varbit") ? 2 : 20;
    }

    static int shift(int index) { return index == 22 ? 5 : (index == 18 || index == 20) ? 7 : 8; }

    static void pin(String kind, int id) {
        int index = index(kind), shift = shift(index);
        try {
            byte[] raw = kind.equals("varbit") ? Cache.STORE.getIndexes()[2].getFile(69, id)
                       : Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (raw == null) { System.out.println("MISSING " + kind + "." + id); return; }
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
            System.out.println(kind + "." + id + "=" + hash);
        } catch (Exception e) {
            System.out.println("ERROR " + kind + "." + id + " " + e);
        }
    }

    static int[] products(Properties catalog, int category) {
        String raw = catalog.getProperty("category." + category + ".products");
        if (raw == null) throw new IllegalStateException("No category " + category);
        String[] parts = raw.split(",");
        int[] ids = new int[parts.length];
        for (int i = 0; i < parts.length; i++) ids[i] = Integer.parseInt(parts[i].trim());
        return ids;
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("valthyron952.npcSpawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Properties catalog = new Properties();
        try (InputStream in = DivinationPinProbe.class.getResourceAsStream("/native950/production-ui-catalog-950.properties")) {
            catalog.load(in);
        }
        System.out.println("== TSV (energy\tproduct\tlevel\txp\tout\tinputs\talternatives) ==");
        int rows = 0;
        for (int c = 0; c < CATEGORIES.length; c++) {
            int energy = TIER_ENERGY[c];
            for (int product : products(catalog, CATEGORIES[c])) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(product);
                if (d == null || !d.loaded || d.getCSOpcode(2640, -1) != 26) { System.out.println("SKIP\t" + CATEGORIES[c] + "\t" + product + "\tnot category 26"); continue; }
                int level = d.getCSOpcode(2645, 0), out = d.getCSOpcode(2653, 1), xp10 = d.getCSOpcode(2697, -1);
                StringBuilder inputs = new StringBuilder(), alts = new StringBuilder();
                for (int i = 0; i < 10; i++) {
                    int id = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
                    if (id == 0) continue;
                    items.add(id);
                    inputs.append(inputs.length() == 0 ? "" : " ").append(id).append('x').append(amount);
                }
                for (int i = 0; i < 10; i++) {
                    int struct = d.getCSOpcode(2675 + i, 0);
                    if (struct == 0) continue;
                    structs.add(struct);
                    RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
                    alts.append(alts.length() == 0 ? "" : " ").append("struct").append(struct).append(':');
                    for (int n = 0; n < 10; n++) {
                        int id = m.getIntValue(2655 + n), amount = m.getIntValue(2665 + n);
                        if (id == 0) continue;
                        items.add(id);
                        alts.append(' ').append(id).append('x').append(amount);
                    }
                }
                StringBuilder tools = new StringBuilder();
                for (int i = 0; i < 3; i++) { int t = d.getCSOpcode(2650 + i, 0); if (t > 0) { items.add(t); tools.append(' ').append(t); } }
                items.add(product);
                items.add(energy);
                int reward = d.getCSOpcode(2989, product);
                if (reward != product) items.add(reward);
                System.out.println("ROW\t" + energy + "\t" + product + "\t" + d.name + "\t" + level + "\t" + (xp10 / 10.0)
                        + "\t" + out + "\t" + inputs + "\t" + alts + "\ttools:" + tools + "\treward=" + reward
                        + "\tsub2641=" + d.getCSOpcode(2641, -1) + "\tocat2696=" + d.getCSOpcode(2696, -1) + "\tosub2698=" + d.getCSOpcode(2698, -1));
                rows++;
            }
        }
        // Elder tier items and the chronicle-fragment items the fourth pass binds outside the grids.
        for (int id : new int[]{31312, 31325, 31326, 31327, 29293, 51489}) items.add(id);
        System.out.println("== rows=" + rows + " items=" + items.size() + " structs=" + structs.size() + " ==");
        System.out.println("== PIN LINES ==");
        for (int id : new int[]{2571, 2572, 2573, 2574, 16535, 66522, 87306, 87307, 87308, 87309, 87310, 89975, 93489, 93495}) pin("object", id);
        pin("varbit", 52328);
        for (int id : new int[]{13614, 13615, 13616, 13627, 18198, 18204, 18205}) pin("npc", id);
        for (int id : items) pin("item", id);
        for (int id : structs) pin("struct", id);
    }
}

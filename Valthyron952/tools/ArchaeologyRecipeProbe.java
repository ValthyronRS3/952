import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/**
 * Fourth-pass Archaeology audit probe: the authoritative list of every 950 item that
 * declares Archaeology production category 2640=28, plus the Archaeology level/skill
 * params (770/771) carried by materials and soils.
 *
 * args: <cache>
 * Read-only: no server, no listener, no account file, no cache write.
 */
public final class ArchaeologyRecipeProbe {
    static final int MAX_ITEM = 63740;
    static final int CAT = 2640, SUBCAT = 2641, LEVEL = 2645, OUT = 2646, XP10 = 2697,
                     SKILL = 2696, SKILL2 = 2698, XP2 = 2699, ARCHAEOLOGY_CATEGORY = 28;

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        recipes();
        levelParams();
    }

    static ItemDefinitions item(int id) {
        try { ItemDefinitions d = ItemDefinitions.getItemDefinitions(id); return d != null && d.loaded ? d : null; }
        catch (Throwable t) { return null; }
    }
    static int p(ItemDefinitions d, int param) { return d.getCSOpcode(param, Integer.MIN_VALUE); }
    static String name(int id) { ItemDefinitions d = item(id); return d == null || d.name == null ? "?" : d.name; }

    /** Every item whose production category is Archaeology, with its decoded recipe. */
    static void recipes() {
        System.out.println("### SECTION archaeology-recipes: every 950 item with production category 2640=28");
        System.out.println("id\tname\tsubcat2641\tlevel2645\toutCount2646\tskill2696\txp\tskill2698\txp2\tinputs\trawParams");
        int n = 0;
        Map<String, Integer> byOut = new TreeMap<String, Integer>();
        for (int id = 0; id <= MAX_ITEM; id++) {
            ItemDefinitions d = item(id);
            if (d == null || d.name == null || d.name.equals("null")) continue;
            if (d.certTemplateId >= 0 || d.lendTemplateId >= 0 || d.bindTemplateId >= 0 || d.shardTemplateId >= 0) continue;
            if (p(d, CAT) != ARCHAEOLOGY_CATEGORY) continue;
            n++;
            StringBuilder in = new StringBuilder();
            for (int i = 0; i < 10; i++) {
                int it = d.getCSOpcode(2655 + i, 0), am = d.getCSOpcode(2665 + i, 0);
                if (it == 0) continue;
                in.append(in.length() == 0 ? "" : " ").append(it).append('x').append(am).append('(').append(name(it)).append(')');
            }
            StringBuilder raw = new StringBuilder();
            for (int param = 2640; param <= 2700; param++) {
                int v = p(d, param);
                if (v != Integer.MIN_VALUE) raw.append(raw.length() == 0 ? "" : " ").append(param).append('=').append(v);
            }
            int out = d.getCSOpcode(OUT, 0);
            String key = d.getCSOpcode(SUBCAT, -1) + "/out" + out;
            byOut.put(key, (byOut.containsKey(key) ? byOut.get(key) : 0) + 1);
            System.out.println(id + "\t" + d.name + "\t" + d.getCSOpcode(SUBCAT, -1) + "\t" + d.getCSOpcode(LEVEL, -1)
                    + "\t" + out + "\t" + d.getCSOpcode(SKILL, -1) + "\t" + (d.getCSOpcode(XP10, -1) / 10.0)
                    + "\t" + d.getCSOpcode(SKILL2, -1) + "\t" + (d.getCSOpcode(XP2, 0) / 10.0)
                    + "\t" + (in.length() == 0 ? "-" : in) + "\t" + raw);
        }
        System.out.println("# archaeology-category items=" + n);
        for (Map.Entry<String, Integer> e : byOut.entrySet())
            System.out.println("# subcat/outCount " + e.getKey() + " -> " + e.getValue() + " items");
    }

    /** Materials and soils that carry a skill/level requirement param pair (770 skill, 771 level). */
    static void levelParams() {
        System.out.println();
        System.out.println("### SECTION archaeology-level-params: items with param 770=27 (Archaeology) and their 771 level");
        System.out.println("id\tname\tskill770\tlevel771\tstack");
        int n = 0;
        for (int id = 0; id <= MAX_ITEM; id++) {
            ItemDefinitions d = item(id);
            if (d == null || d.name == null || d.name.equals("null")) continue;
            if (d.certTemplateId >= 0 || d.lendTemplateId >= 0 || d.bindTemplateId >= 0 || d.shardTemplateId >= 0) continue;
            if (p(d, 770) != 27) continue;
            n++;
            System.out.println(id + "\t" + d.name + "\t27\t" + d.getCSOpcode(771, -1) + "\t" + d.isStackable());
        }
        System.out.println("# items with Archaeology 770/771 requirement=" + n);
    }
}

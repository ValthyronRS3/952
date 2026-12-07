import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.*;

/** Surveys every dose-suffixed item: options, container kind and the competing same-name ids. */
public class HerbloreContainerProbe {
    static final Pattern DOSE = Pattern.compile("^(.*) [(](\\d)[)]$");
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int id : new int[]{49071,49072,49073,49074,48960,20024,20023,32757,23351,23352,32958,32948,15335,48962,37963,39820,49117,50861,11429,11431,2434,139}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM " + id + "\t" + d.name + "\t" + Arrays.toString(d.inventoryOptions) + "\tstack=" + d.isStackable());
        }
        System.out.println("---- option-signature census of dose-suffixed items ----");
        Map<String,Integer> census = new TreeMap<>();
        Map<String,List<int[]>> fam = new TreeMap<>();
        for (int id = 0; id < 70000; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.name == null || d.isNoted() || d.lendTemplateId >= 0) continue;
            Matcher m = DOSE.matcher(d.name);
            if (!m.matches()) continue;
            String[] o = d.inventoryOptions;
            census.merge(o == null ? "null" : Arrays.toString(o), 1, Integer::sum);
            fam.computeIfAbsent(m.group(1), k -> new ArrayList<>()).add(new int[]{id, Integer.parseInt(m.group(2)), usable(o) ? 1 : 0});
        }
        for (Map.Entry<String,Integer> e : census.entrySet()) System.out.println("SIG " + e.getValue() + "\t" + e.getKey());
        int families = 0, clean = 0;
        for (Map.Entry<String,List<int[]>> e : fam.entrySet()) {
            Map<Integer,List<Integer>> byDose = new TreeMap<>();
            for (int[] row : e.getValue()) if (row[2] == 1) byDose.computeIfAbsent(row[1], k -> new ArrayList<>()).add(row[0]);
            if (byDose.isEmpty()) continue;
            families++;
            boolean amb = false;
            for (List<Integer> ids : byDose.values()) amb |= ids.size() > 1;
            if (!amb) clean++; else System.out.println("AMBIG " + e.getKey() + "\t" + byDose);
        }
        System.out.println("families=" + families + " unambiguous=" + clean);
    }
    static boolean usable(String[] o) {
        if (o == null || o.length < 5) return false;
        return "Drink".equals(o[0]) || "Apply".equals(o[0]) || "Eat".equals(o[0]);
    }
}

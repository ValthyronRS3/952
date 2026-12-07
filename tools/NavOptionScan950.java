import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.util.*;

/** Read-only scan: which 950 objects carry navigation options, and how many. */
public final class NavOptionScan950 {
    static final String[] NAV = {"Open","Close","Climb-up","Climb-down","Climb","Climb up","Climb down",
        "Enter","Exit","Go-through","Walk-through","Squeeze-through","Squeeze-past","Climb-into",
        "Climb-over","Jump-over","Cross","Pass","Board","Travel","Use","Push","Pull","Descend","Ascend"};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(java.nio.file.Paths.get(args[0]));
        int max = args.length > 1 ? Integer.parseInt(args[1]) : 150000;
        Map<String,Integer> counts = new TreeMap<>();
        Map<String,List<String>> samples = new TreeMap<>();
        Map<String,Integer> allOptions = new HashMap<>();
        int loaded = 0, withAnyOption = 0, withNav = 0;
        for (int id = 0; id < max; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || d.options == null) continue;
            loaded++;
            boolean any = false, nav = false;
            for (String o : d.options) {
                if (o == null || o.isEmpty() || "null".equals(o) || "Hidden".equals(o)) continue;
                any = true;
                allOptions.merge(o, 1, Integer::sum);
                for (String n : NAV) if (n.equalsIgnoreCase(o)) {
                    nav = true;
                    counts.merge(n, 1, Integer::sum);
                    List<String> s = samples.computeIfAbsent(n, k -> new ArrayList<>());
                    if (s.size() < 4) s.add(id + " " + d.name);
                }
            }
            if (any) withAnyOption++;
            if (nav) withNav++;
        }
        System.out.println("object definitions loaded with an options array: " + loaded);
        System.out.println("objects with at least one real option: " + withAnyOption);
        System.out.println("objects carrying a navigation option: " + withNav);
        System.out.println();
        System.out.println("-- navigation option counts --");
        counts.entrySet().stream().sorted((a,b) -> b.getValue() - a.getValue())
            .forEach(e -> System.out.println(String.format("%-18s %6d   e.g. %s", e.getKey(), e.getValue(), samples.get(e.getKey()))));
        System.out.println();
        System.out.println("-- top 40 object options overall (for context) --");
        allOptions.entrySet().stream().sorted((a,b) -> b.getValue() - a.getValue()).limit(40)
            .forEach(e -> System.out.println(String.format("%-24s %6d", e.getKey(), e.getValue())));
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.*;
import java.util.*;

/** For each 910-referenced object id, report whether the 950 definition still carries a navigation option. */
public final class NavIdCheck950 {
    static final Set<String> NAV = new HashSet<>(Arrays.asList("open","close","climb-up","climb-down","climb",
        "climb up","climb down","enter","exit","go-through","walk-through","squeeze-through","squeeze-past",
        "climb-into","climb-over","jump-over","cross","pass","board","travel","descend","ascend","use","push","pull"));

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<String> lines = Files.readAllLines(Paths.get(args[1]));
        int total=0, nav=0, noOptions=0, transformOnly=0;
        StringBuilder detail = new StringBuilder();
        for (String line : lines) {
            line = line.trim(); if (line.isEmpty()) continue;
            int id = Integer.parseInt(line); total++;
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { noOptions++; continue; }
            if (d == null) { noOptions++; continue; }
            List<String> opts = new ArrayList<>();
            if (d.options != null) for (String o : d.options)
                if (o != null && !o.isEmpty() && !"null".equals(o) && !"Hidden".equals(o)) opts.add(o);
            boolean isNav = false;
            for (String o : opts) if (NAV.contains(o.toLowerCase())) isNav = true;
            if (isNav) nav++;
            else if (opts.isEmpty()) {
                if (d.transforms != null) transformOnly++; else noOptions++;
                detail.append(String.format("  no-option id=%d name=%s transforms=%s%n", id, d.name, d.transforms!=null));
            } else detail.append(String.format("  non-nav  id=%d name=%-24s opts=%s%n", id, d.name, opts));
        }
        System.out.println("910-referenced ids checked: " + total);
        System.out.println("still carry a navigation option in 950: " + nav);
        System.out.println("carry options but none navigational:    " + (total-nav-noOptions-transformOnly));
        System.out.println("no options, but a transform base:       " + transformOnly);
        System.out.println("no options at all:                      " + noOptions);
        System.out.println();
        System.out.println("-- first 40 non-navigation cases --");
        String[] d = detail.toString().split("\n");
        for (int i = 0; i < Math.min(40, d.length); i++) System.out.println(d[i]);
    }
}

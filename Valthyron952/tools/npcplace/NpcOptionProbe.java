import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** How many 950 NPC definitions carry a 5th option, and what those options are. */
public final class NpcOptionProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int size = 32762, with5 = 0, named = 0, only5 = 0, opt5named = 0;
        TreeMap<String, Integer> fifth = new TreeMap<String, Integer>();
        List<String> samples = new ArrayList<String>();
        for (int id = 0; id <= size; id++) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) continue;
            NPCDefinitions d;
            try { d = NPCDefinitions.decodeStrict947(id, raw, null); } catch (RuntimeException bad) { continue; }
            if (d.name == null || d.name.trim().isEmpty()) continue;
            named++;
            String[] o = d.menuOptions;
            if (o == null || o.length < 5) continue;
            String f = o[4];
            if (f == null || f.isEmpty() || "null".equals(f)) continue;
            with5++;
            opt5named++;
            fifth.put(f, fifth.getOrDefault(f, 0) + 1);
            boolean anyOther = false;
            for (int i = 0; i < 4; i++) if (o[i] != null && !o[i].isEmpty() && !"null".equals(o[i])) anyOther = true;
            if (!anyOther) only5++;
            if (samples.size() < 25) samples.add(id + " " + d.name + " options=[" + String.join("|", o) + "]");
        }
        System.out.println("named definitions: " + named + "  with a 5th option: " + with5
                + "  where it is the only option: " + only5);
        System.out.println("distinct 5th options:");
        fifth.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(30)
                .forEach(e -> System.out.println("  " + e.getValue() + "x  " + e.getKey()));
        System.out.println("samples:");
        for (String s : samples) System.out.println("  " + s);
    }
}

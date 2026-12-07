import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.*;

/** Lists every dose item of the named families with its backpack options, to explain an incomplete ladder. */
public class HerbloreLadderProbe {
    static final Pattern DOSE = Pattern.compile("^(.*) [(](\\d)[)]$");
    static String canonical(String name) {
        String t = name.trim().replaceAll("\\s+", " ");
        return t.endsWith(" potion") ? t.substring(0, t.length() - " potion".length()) : t;
    }
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Set<String> wanted = new TreeSet<>(Arrays.asList(
            "Overload", "Extreme strength", "Extreme defence", "Extreme magic", "Extreme attack",
            "Extreme ranging", "Super antifire", "Adrenaline", "Supreme overload", "Elder overload"));
        Map<String,List<String>> found = new TreeMap<>();
        for (int id = 0; id < 70000; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.name == null || d.isNoted() || d.lendTemplateId >= 0) continue;
            Matcher m = DOSE.matcher(d.name);
            if (!m.matches() || !wanted.contains(canonical(m.group(1)))) continue;
            found.computeIfAbsent(canonical(m.group(1)), k -> new ArrayList<>())
                .add(m.group(2) + " id=" + id + " '" + d.name + "' " + Arrays.toString(d.inventoryOptions));
        }
        for (Map.Entry<String,List<String>> e : found.entrySet())
            for (String line : e.getValue()) System.out.println("FAM " + e.getKey() + "\t" + line);
        for (String name : wanted) if (!found.containsKey(name)) System.out.println("FAM " + name + "\t<absent>");
    }
}

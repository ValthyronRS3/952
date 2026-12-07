import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Every item whose name ends in "XP lamp" with Rub at option 1: id, name, 58, 124, 4242, and whether a router covers it. */
public final class AllLampsProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> generic = new HashSet<>();
        for (String line : java.nio.file.Files.readAllLines(Paths.get("resources/native950/xp-lamps-950.tsv"))) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue; generic.add(Integer.parseInt(line.split("\t")[0]));
        }
        int last = Cache.STORE.getIndexes()[19].getLastArchiveId() * 256 + 255;
        for (int id = 0; id <= last; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException e) { continue; }
            if (d == null || d.getName() == null || !d.getName().toLowerCase().contains("lamp")) continue;
            if (d.inventoryOptions == null || d.inventoryOptions.length == 0 || !"Rub".equalsIgnoreCase(d.inventoryOptions[0])) continue;
            String route = id >= 41350 && id <= 41396 ? "QUESTLAMPS" : generic.contains(id) ? "GENERIC" : "NONE";
            System.out.println(id + "\t" + d.getName() + "\t58=" + d.getCSOpcode(58) + "\t124=" + d.getCSOpcode(124) + "\t4242=" + d.getCSOpcode(4242) + "\t" + route + "\tunnoted=" + (d.certId < 0 || d.certTemplateId < 0));
        }
        System.exit(0);
    }
}

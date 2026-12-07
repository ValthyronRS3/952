import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.player.client.Native950Cooking;
import java.nio.file.Paths;
import java.util.*;

/**
 * Imp Catcher round-1 fix: every object definition the cooking router treats as a cooking station (a named, non-multiloc
 * definition with a Cook / Cook-at / Cook-on option, Native950Cooking.isCookOption), i.e. every range and fire a bowl of
 * water can be heated on (read-only). Prints the ids as one comma-separated line for the module's pinned list.
 */
public final class ImpCatcherHeatCensusProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int files = Cache.STORE.getIndexes()[16].getLastArchiveId() * 256 + 256;
        List<Integer> ids = new ArrayList<>(); Map<String, Integer> names = new TreeMap<>();
        for (int id = 0; id < files; id++) {
            byte[] raw = Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
            if (raw == null) continue;
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.transforms != null || d.name == null || "null".equalsIgnoreCase(d.name) || d.options == null) continue;
            boolean cook = false;
            for (String o : d.options) if (Native950Cooking.isCookOption(o)) cook = true;
            if (!cook) continue;
            ids.add(id); names.merge(d.name, 1, Integer::sum);
            System.out.println("COOK\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\tsize=" + d.sizeX + "x" + d.sizeY);
        }
        System.out.println("NAMES " + names);
        StringBuilder line = new StringBuilder();
        for (int id : ids) { if (line.length() > 0) line.append(','); line.append(id); }
        System.out.println("COUNT " + ids.size() + "\nIDS " + line);
        for (int n : new int[]{706, 16187, 16177}) { NPCDefinitions d = NPCDefinitions.getNPCDefinitions(n); System.out.println("NPC\t" + n + "\t" + d.name + "\t" + Arrays.toString(d.menuOptions)); }
    }
}

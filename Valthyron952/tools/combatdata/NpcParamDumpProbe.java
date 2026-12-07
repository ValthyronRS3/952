import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/** Prints every client-script param of the named NPC definitions, to identify the max-hit stores. */
public class NpcParamDumpProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            StringBuilder s = new StringBuilder(id + "\t" + d.name + "\tlvl=" + d.combatLevel + "\tsize=" + d.size + "\t");
            if (d.clientScriptData != null) {
                Map<Integer, Object> sorted = new TreeMap<Integer, Object>(d.clientScriptData);
                for (Map.Entry<Integer, Object> e : sorted.entrySet()) s.append(e.getKey()).append('=').append(e.getValue()).append(' ');
            }
            System.out.println(s);
        }
    }
}

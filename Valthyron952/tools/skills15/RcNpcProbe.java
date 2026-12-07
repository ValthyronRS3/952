import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 runecrafting: NPC names, options and transforms. */
public class RcNpcProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) for (String s : args[i].split(",")) {
            int id = Integer.parseInt(s.trim());
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("NPC " + id + " name=" + d.getName() + " options=" + Arrays.toString(d.menuOptions));
        }
        System.exit(0);
    }
}

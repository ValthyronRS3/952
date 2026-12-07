import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;

/** Shield of Arrav: Jonny the beard's cache combat params (641 max hit, 14 speed, 29 accuracy, 2865 armour, 26 class, 2848-2852 affinities). */
public final class ArravJonnyParams {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCDefinitions n = NPCDefinitions.getNPCDefinitions(645);
        System.out.println("645 '" + n.name + "' level=" + n.combatLevel + " params=" + n.clientScriptData);
        System.exit(0);
    }
}

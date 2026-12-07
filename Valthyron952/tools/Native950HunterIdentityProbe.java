import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950IdValidity;
import java.nio.file.Paths;

/** One-off: why the skillchompa spawn rows never reach the native world. */
public final class Native950HunterIdentityProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950IdValidity validity = Native950IdValidity.get();
        for (int id : new int[]{19440, 19441, 19442, 19443, 24807, 5073, 5081, 7012}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println(id + "\t" + (d == null ? "null" : d.name) + "\tverdict="
                    + validity.verdict(Native950IdValidity.Kind.NPC, id)
                    + "\tsize=" + (d == null ? -1 : d.size)
                    + "\tdecodeFailure=" + (d == null ? "?" : String.valueOf(d.decodeFailure)));
        }
    }
}

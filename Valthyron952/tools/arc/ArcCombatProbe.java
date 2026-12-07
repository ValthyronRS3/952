import com.rs.cache.Cache;
import com.rs.game.player.client.*;
import java.nio.file.Paths;

public final class ArcCombatProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{23069, 23070, 23071, 23072, 23073, 23074, 23075, 23076, 23362, 23363, 23364, 23365, 23366, 22942, 22987, 23031, 8931, 23377, 22997}) {
            Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(id);
            System.out.println(id + " safe=" + Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, id) + " placed=" + Native950PlacedIdentities.admitted(id)
                    + " profile=" + (r.profile != null) + " reason=" + r.reason);
        }
    }
}

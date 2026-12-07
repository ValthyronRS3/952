import com.rs.cache.Cache;
import com.rs.game.player.client.Native950NpcCombatAnimations;
import com.rs.game.player.client.Native950NpcCombatCatalog;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;

import java.nio.file.Paths;

/** Resolve specific NPC combat ids and report their animation binding state. */
public final class CombatAnimProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            Native950NpcCombatCatalog.Resolution res = Native950NpcCombatCatalog.inspectRunningCache(id);
            if (res.profile == null) {
                System.out.println(id + " REFUSED: " + res.reason);
                continue;
            }
            System.out.println(id + " OK name=" + res.profile.name
                    + " attackAnim=" + res.profile.attackAnim
                    + " blockAnim=" + res.profile.blockAnim
                    + " deathAnim=" + res.profile.deathAnim
                    + " | cycles a=" + Native950NpcCombatAnimations.durationCycles(res.profile.attackAnim)
                    + " b=" + Native950NpcCombatAnimations.durationCycles(res.profile.blockAnim)
                    + " d=" + Native950NpcCombatAnimations.durationCycles(res.profile.deathAnim));
        }
    }
}

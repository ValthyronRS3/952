import com.rs.cache.Cache;
import com.rs.game.player.client.Native950NpcCombatCatalog;
import com.rs.game.player.client.Native950NpcCombatProfile;
import java.nio.file.Paths;

/** Read-only: native combat profiles of candidate creatures for the curse acceptance. */
public class CurseTargetProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        int[] ids = {12353, 41, 81, 86, 7873, 82, 83, 84, 117, 1472, 4291, 2026, 2027, 2881, 2882, 2883, 1611, 6210, 6211, 2025, 100, 101, 102, 103, 104, 105, 1341, 1342, 1343, 3062, 3063, 14261, 14262, 8596, 8597};
        for (int id : ids) {
            Native950NpcCombatProfile p = Native950NpcCombatCatalog.fromRunningCache(id);
            String name = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id).getName();
            if (p == null) { System.out.println(id + " " + name + " NO PROFILE: " + Native950NpcCombatCatalog.inspectRunningCache(id).reason); continue; }
            System.out.println(id + " " + name + " size=" + p.size + " lvl=" + p.combatLevel + " hp=" + p.hp + " maxHit=" + p.maxHit + " style=" + p.attackStyle + " speed=" + p.attackSpeed
                + " atk=" + p.attackLevel + " def=" + p.defenceLevel + " aggressive=" + p.aggressive + " range=" + p.attackRange);
        }
        System.exit(0);
    }
}

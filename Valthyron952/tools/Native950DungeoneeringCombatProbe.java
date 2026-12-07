package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import java.nio.file.Paths;

/** Fourth-pass probe: which Daemonheim monsters the shared native combat service can actually admit. */
public final class Native950DungeoneeringCombatProbe {
    private Native950DungeoneeringCombatProbe() { }

    private static final int[] IDS = {
        10236, 10237, 10238, 10239, 10240, 10241, 10242, 10243, 10244, 10706, 10707, 10708, 10709, 10710, 10711, 10712, 10713, 10714, 10715, 10496, 10497, 10498, 10499, 10500, 10501, 10502, 10503, 10504, 10505, 10246, 10247, 10248, 10249, 10250, 10251, 10252, 10253, 10254, 10255, 10256, 10257, 10258, 10630, 10680
    };

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        System.out.println("=== COMBAT ADMISSION id|verdict|name|cb|size|hp|maxHit|att|def|speed");
        int ok = 0;
        for (int id : IDS) {
            Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(id);
            Native950NpcCombatProfile p = r.profile;
            if (p == null) { System.out.println(id + "|REFUSED: " + r.reason); continue; }
            ok++;
            System.out.println(id + "|OK|" + p.name + "|cb=" + p.combatLevel + "|size=" + p.size
                    + "|hp=" + p.hp + "|maxHit=" + p.maxHit + "|att=" + p.attackLevel
                    + "|def=" + p.defenceLevel + "|speed=" + p.attackSpeed);
        }
        System.out.println("admitted=" + ok + "/" + IDS.length);
    }
}

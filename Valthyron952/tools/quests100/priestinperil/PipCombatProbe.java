package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;

/** Priest in Peril survey: can the native combat catalogue fight these ids? Args: cache ids... */
public final class PipCombatProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(id);
            Native950NpcCombatProfile p = r.profile;
            System.out.println(id + "\t" + (p == null ? "REFUSED " + r.reason : "hp " + p.hp + " lvl " + p.combatLevel + " atk " + p.attackLevel + " def " + p.defenceLevel + " max " + p.maxHit + " speed " + p.attackSpeed + " respawn " + p.respawnTicks + " anims " + p.attackAnim + "/" + p.blockAnim + "/" + p.deathAnim));
        }
        System.exit(0);
    }
}

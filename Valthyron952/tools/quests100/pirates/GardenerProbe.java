package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;

/** Pirate's Treasure: the gardener's (3914) catalogue profile vs the cache combat params the boss recipe reads. */
public final class GardenerProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(3914);
        for (int p : new int[]{641, 14, 29, 2865, 26, 2848}) System.out.println("param " + p + " = " + (d.clientScriptData == null ? null : d.clientScriptData.get(p)));
        Native950NpcCombatProfile c = Native950QuestKills.catalogProfile(3914);
        System.out.println("catalog: " + (c == null ? null : "hp=" + c.hp + " att=" + c.attackLevel + " def=" + c.defenceLevel + " max=" + c.maxHit + " speed=" + c.attackSpeed));
        try { Native950NpcCombatProfile b = Native950QuestKills.bossProfile(3914, 150, 3, 3, Native950CombatStyles.MELEE, 1);
            System.out.println("boss: hp=" + b.hp + " att=" + b.attackLevel + " def=" + b.defenceLevel + " max=" + b.maxHit + " speed=" + b.attackSpeed); }
        catch (RuntimeException e) { System.out.println("boss profile refused: " + e); }
        System.exit(0);
    }
}

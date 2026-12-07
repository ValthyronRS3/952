package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;

/** Stream projectiles round 3: which shipped rows the combat catalogue actually admits. */
public final class ProjectileRowAdmission {
    private ProjectileRowAdmission() { }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        for (Native950Projectiles.Row row : Native950Projectiles.rows().values()) {
            Native950NpcCombatCatalog.Resolution resolution = Native950NpcCombatCatalog.inspectRunningCache(row.npcId);
            System.out.println(row.npcId + "\t" + row.npcName + "\t"
                    + (resolution.profile == null ? "REFUSED: " + resolution.reason
                        : "OK hp=" + resolution.profile.hp + " style=" + resolution.profile.attackStyle
                          + " range=" + resolution.profile.attackRange + " speed=" + resolution.profile.attackSpeed
                          + " maxHit=" + resolution.profile.maxHit + " size=" + resolution.profile.size
                          + " proj=" + resolution.profile.attackProjectile()));
        }
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Stream npccombat (round 6): the Slayer family sweep regenerated against today's catalogue and the
 * round-6 identity rule. One row per 950 NPC definition that carries a Slayer family (param 50),
 * in the column layout of reports/slayer-audit-evidence/slayer-categories.tsv plus tablePlaced.
 *   idSafe       the 910 comparison (Native950IdValidity) calls the id same/restyled
 *   tablePlaced  a pinned wiki overlay table places the id (Native950PlacedIdentities)
 *   profile      today's combat catalogue admits it (informational: the r6 table no longer filters on it)
 * Usage: SlayerSweepProbe <cache> <maxId> <out.tsv>
 */
public final class SlayerSweepProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        int max = Integer.parseInt(args[1]);
        StringBuilder out = new StringBuilder(
                "npcId\tname\tcombatLevel\tslayerCategory\tstyleParam26\tidSafe\tprofile\trefusal\tprofileHp\tbaseXpHp10\ttablePlaced\n");
        int rows = 0;
        for (int id = 0; id <= max; id++) {
            byte[] raw;
            try { raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127); } catch (RuntimeException missing) { continue; }
            if (raw == null) continue;
            NPCDefinitions d;
            try { d = NPCDefinitions.decodeStrict947(id, raw, null); } catch (RuntimeException bad) { continue; }
            Object category = d.clientScriptData == null ? null : d.clientScriptData.get(50);
            if (category == null) continue;
            Object style = d.clientScriptData.get(26);
            boolean safe = Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, id);
            boolean placed = Native950PlacedIdentities.tablePlaced(id);
            Native950NpcCombatCatalog.Resolution r;
            try { r = Native950NpcCombatCatalog.inspectRunningCache(id); } catch (RuntimeException e) { continue; }
            Native950NpcCombatProfile p = r.profile;
            out.append(id).append('\t').append(d.name).append('\t').append(d.combatLevel).append('\t')
               .append(category).append('\t').append(style == null ? "" : style).append('\t')
               .append(safe).append('\t').append(p != null).append('\t').append(r.reason == null ? "" : r.reason)
               .append('\t').append(p == null ? "" : String.valueOf(p.hp))
               .append('\t').append(p == null ? "" : String.valueOf(p.hp / 10))
               .append('\t').append(placed).append('\n');
            rows++;
        }
        Files.write(Paths.get(args[2]), out.toString().getBytes("UTF-8"));
        System.out.println("wrote " + rows + " rows to " + args[2]);
    }
}

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.game.player.client.Native950IdValidity;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;

import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/** Dump the cache combat parameters and row presence for sample NPCs, to decide how much is cache-derivable. */
public final class CombatDataProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        int[] ids = {81, 11232, 117, 5919, 26559, 26562, 1597, 5913, 32622, 648, 546, 55, 20500};
        for (int id : ids) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) { System.out.println(id + " ABSENT"); continue; }
            NPCDefinitions d;
            try { d = NPCDefinitions.decodeStrict947(id, raw, null); } catch (RuntimeException bad) { System.out.println(id + " decode fail"); continue; }
            StringBuilder opts = new StringBuilder();
            if (d.menuOptions != null) for (String o : d.menuOptions) if (o != null) { if (opts.length() > 0) opts.append('|'); opts.append(o); }
            Map<Integer, Object> cs = d.clientScriptData;
            StringBuilder params = new StringBuilder();
            if (cs != null) {
                TreeMap<Integer, Object> sorted = new TreeMap<Integer, Object>(cs);
                for (Map.Entry<Integer, Object> e : sorted.entrySet()) {
                    if (params.length() > 0) params.append(' ');
                    params.append(e.getKey()).append('=').append(e.getValue());
                }
            }
            NPCCombatDefinition cd = NPCCombatDefinitionsDataParser.getNPCCombatDefinitions(id);
            boolean hasCombat = NPCCombatDefinitionsDataParser.getDefinitions().containsKey(id);
            boolean hasStats = NPCStatsDataParser.getDefinitions().containsKey(id);
            System.out.println(id + " " + d.name + " level=" + d.combatLevel + " size=" + d.size
                    + " safe=" + Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, id)
                    + " transform=" + (d.transformTo != null)
                    + " combatRow=" + hasCombat + " statsRow=" + hasStats
                    + " opts=[" + opts + "]");
            System.out.println("    params: " + params);
        }
    }
}

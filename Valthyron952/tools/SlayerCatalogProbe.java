import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950IdValidity;
import com.rs.game.player.client.Native950NpcCombatCatalog;
import com.rs.game.player.client.Native950NpcCombatProfile;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import java.nio.file.*;
import java.util.*;

/**
 * Full 950 NPC sweep for the Slayer audit: cache identity, slayer-category param 50, attack-style param 26,
 * native combat admission and its refusal reason. One row per NPC id that carries a slayer category.
 */
public final class SlayerCatalogProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty("valthyron952.data", "C:/Users/developer/Desktop/950RevTest/Valthyron952/data");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        int max = Integer.parseInt(args[1]);
        boolean all = args.length > 3 && "all".equals(args[3]);
        StringBuilder out = new StringBuilder(
                "npcId\tname\tcombatLevel\tslayerCategory\tstyleParam26\tidSafe\tprofile\trefusal\tprofileHp\tbaseXpHp10\n");
        int rows = 0;
        for (int id = 0; id <= max; id++) {
            byte[] raw;
            try { raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127); }
            catch (RuntimeException missing) { continue; }
            if (raw == null) continue;
            NPCDefinitions d;
            try { d = NPCDefinitions.decodeStrict947(id, raw, null); } catch (RuntimeException bad) { continue; }
            Object category = d.clientScriptData == null ? null : d.clientScriptData.get(50);
            if (category == null && !all) continue;
            Object style = d.clientScriptData == null ? null : d.clientScriptData.get(26);
            boolean safe = Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, id);
            Native950NpcCombatCatalog.Resolution r;
            try { r = Native950NpcCombatCatalog.inspectRunningCache(id); }
            catch (RuntimeException e) { continue; }
            Native950NpcCombatProfile p = r.profile;
            out.append(id).append('\t').append(d.name).append('\t').append(d.combatLevel).append('\t')
               .append(category == null ? "" : category).append('\t').append(style == null ? "" : style).append('\t')
               .append(safe).append('\t').append(p != null).append('\t').append(r.reason == null ? "" : r.reason)
               .append('\t').append(p == null ? "" : String.valueOf(p.hp))
               .append('\t').append(p == null ? "" : String.valueOf(p.hp / 10)).append('\n');
            rows++;
        }
        Files.write(Paths.get(args[2]), out.toString().getBytes("UTF-8"));
        System.out.println("wrote " + rows + " rows to " + args[2]);
    }
}

import com.rs.cache.Cache;
import com.rs.game.player.client.Native950NpcCombatCatalog;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;

import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.file.Paths;
import java.util.TreeMap;

/** How many of the original combat-gap ids now resolve to a fightable profile, and why not. */
public final class CombatResolveProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        int ok = 0, bad = 0;
        TreeMap<String, Integer> reasons = new TreeMap<String, Integer>();
        BufferedReader r = new BufferedReader(new FileReader(args[1]));
        r.readLine();
        for (String line; (line = r.readLine()) != null; ) {
            String[] c = line.split("\t");
            int id = Integer.parseInt(c[0]);
            Native950NpcCombatCatalog.Resolution res = Native950NpcCombatCatalog.inspectRunningCache(id);
            if (res.profile != null) ok++;
            else {
                bad++;
                reasons.put(res.reason, reasons.getOrDefault(res.reason, 0) + 1);
            }
        }
        r.close();
        System.out.println("gap ids resolving to a profile: " + ok + "  still refused: " + bad);
        for (java.util.Map.Entry<String, Integer> e : reasons.entrySet())
            System.out.println("  " + e.getValue() + "x  " + e.getKey());
    }
}

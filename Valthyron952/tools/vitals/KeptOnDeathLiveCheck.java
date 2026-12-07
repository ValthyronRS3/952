package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stream r6-vitals: checks EVERY row of resources/native950/kept-on-death-950.tsv against the live
 * 950 cache name (the table was name-verified against dumps/items.txt when it was derived) and prints
 * the rule counts the death policy acts on. Read-only. Usage: KeptOnDeathLiveCheck &lt;950-flat-cache&gt;
 */
public final class KeptOnDeathLiveCheck {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Map<String, Integer> byRule = new TreeMap<>();
        int rows = 0, live = 0, mismatched = 0;
        for (Native950KeptOnDeath.Row row : Native950KeptOnDeath.table().values()) {
            rows++;
            Native950KeptOnDeath.Rule rule = Native950KeptOnDeath.rule(row.id);
            if (rule == null) { mismatched++; continue; }
            live++;
            byRule.merge(rule.wiki, 1, Integer::sum);
        }
        System.out.println("rows=" + rows + " liveNameMatches=" + live + " mismatched=" + mismatched + " byRule=" + byRule);
        for (int id : new int[] {1265, 590, 1307, 1205, 1351, 303, 556, 526, 121, 946, 203, 201, 45543, 1127})
            System.out.println(id + "\t" + Native950KeptOnDeath.rule(id));
    }
}

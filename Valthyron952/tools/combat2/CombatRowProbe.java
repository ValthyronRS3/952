package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import com.rs.utils.data.parsers.npcs.pojos.NPCStats;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Set;
import java.util.TreeSet;

/**
 * Stream combat2 audit probe. One line per authored combatDefs.json row that the catalogue admits,
 * with the cache identity fields the corrections are guarded on (armour 2865, accuracy 29, speed 14,
 * combat class 26, the three style max-hit stores) and the SHA-256 of the raw index-18 definition
 * so every applied wiki row can be pinned. Writes nothing but the output file.
 *
 * Usage: CombatRowProbe &lt;cache&gt; &lt;out.tsv&gt;
 */
public class CombatRowProbe {
    static Object p(NPCDefinitions d, int key) {
        return d == null || d.clientScriptData == null ? null : d.clientScriptData.get(key);
    }
    static String sha(byte[] data) throws Exception {
        StringBuilder out = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", b & 255));
        return out.toString();
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        Set<Integer> ids = new TreeSet<Integer>(NPCCombatDefinitionsDataParser.getDefinitions().keySet());
        int written = 0;
        PrintWriter w = new PrintWriter(new FileWriter(args[1]));
        try {
            w.println("id\tname\tlevel\tsize\trowStyle\taccepted\treason\thpEngine\tauthoredMaxHit\tmaxHitEngine"
                    + "\texactMaxHit\taggressive\tp14\tp26\tp29\tp2865\tp641\tp643\tp965\tatt\trng\tmag\tdef\tsha256");
            for (int id : ids) {
                NPCDefinitions d;
                try { d = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
                if (d == null) continue;
                byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                if (raw == null) continue;
                NPCCombatDefinition c = NPCCombatDefinitionsDataParser.getDefinitions().get(id);
                NPCStats s = NPCStatsDataParser.getDefinitions().get(id);
                Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(id);
                if (r.profile == null) continue;
                w.println(id + "\t" + d.name + "\t" + d.combatLevel + "\t" + d.size
                        + "\t" + (c == null ? "-" : c.attackStyle) + "\ttrue\t-"
                        + "\t" + r.profile.hp + "\t" + (c == null ? "-" : String.valueOf(c.getMaxHit()))
                        + "\t" + r.profile.maxHit + "\t" + r.profile.exactMaxHit + "\t" + r.profile.aggressive
                        + "\t" + p(d, 14) + "\t" + p(d, 26) + "\t" + p(d, 29) + "\t" + p(d, 2865)
                        + "\t" + p(d, 641) + "\t" + p(d, 643) + "\t" + p(d, 965)
                        + "\t" + (s == null ? "-" : String.valueOf(s.getAttackLevel()))
                        + "\t" + (s == null ? "-" : String.valueOf(s.getRangeLevel()))
                        + "\t" + (s == null ? "-" : String.valueOf(s.getMagicLevel()))
                        + "\t" + (s == null ? "-" : String.valueOf(s.getDefenceLevel()))
                        + "\t" + sha(raw));
                written++;
            }
        } finally { w.close(); }
        System.out.println("written " + written + " rows to " + args[1]);
    }
}

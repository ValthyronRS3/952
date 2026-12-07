package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream projectiles, round 3. Round 2 asked whether an NPC parameter IS a projectile graphic id
 * and measured "no". This probe asks the next question: does an NPC parameter POINT at a struct
 * (cache index 22) that carries the combat profile - a projectile (parameter 2940), an attack
 * range or a weapon speed - the way an item's weapon profile does
 * (protocol-analysis/combat-thrown-950.tsv resolves item profiles through struct ids)?
 *
 * <p>For every parameter on every attackable NPC definition it resolves each integer value as a
 * struct id and reports how many resolve at all, and how many of those carry 2940 or the weapon
 * profile parameters the thrown-weapon table already uses. Read-only; writes one TSV.</p>
 *
 * Usage: NpcParamStructScan &lt;cache&gt; &lt;out.tsv&gt;
 */
public final class NpcParamStructScan {
    private NpcParamStructScan() { }

    private static final class Key {
        int values, resolved, withProjectile, withAnyParam;
        final TreeSet<Integer> sampleStructs = new TreeSet<Integer>();
        final TreeSet<Long> paramsSeen = new TreeSet<Long>();
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: NpcParamStructScan <cache> <out.tsv>");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Map<Integer, Key> keys = new TreeMap<Integer, Key>();
        int npcs = com.rs.utils.Utils.getNPCDefinitionsSize();
        for (int id = 0; id < npcs; id++) {
            NPCDefinitions definition;
            try { definition = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (definition == null || definition.clientScriptData == null || definition.name == null) continue;
            if (!hasAttack(definition)) continue;
            for (Map.Entry<Integer, Object> entry : definition.clientScriptData.entrySet()) {
                if (!(entry.getValue() instanceof Integer)) continue;
                int value = ((Integer) entry.getValue()).intValue();
                if (value <= 0 || value > 100000) continue;
                Key key = keys.get(entry.getKey());
                if (key == null) { key = new Key(); keys.put(entry.getKey(), key); }
                key.values++;
                RS3GeneralRequirementMap map;
                try { map = RS3GeneralRequirementMap.getMap(value); } catch (RuntimeException broken) { continue; }
                if (map == null || map.getValues() == null || map.getValues().isEmpty()) continue;
                key.resolved++;
                if (key.sampleStructs.size() < 4) key.sampleStructs.add(Integer.valueOf(value));
                key.withAnyParam++;
                for (Long param : map.getValues().keySet())
                    if (key.paramsSeen.size() < 40) key.paramsSeen.add(param);
                if (map.getValues().containsKey(Long.valueOf(2940))) key.withProjectile++;
            }
        }
        PrintWriter out = new PrintWriter(args[1], "ISO-8859-1");
        out.println("# stream projectiles round 3: every NPC parameter value resolved as a struct id (cache index 22).");
        out.println("npcParam\tintegerValues\tresolveToStruct\tstructsWith2940\tsampleStructs\tparamsOnThoseStructs");
        for (Map.Entry<Integer, Key> entry : keys.entrySet()) {
            Key key = entry.getValue();
            if (key.resolved == 0) continue;
            out.println(entry.getKey() + "\t" + key.values + "\t" + key.resolved + "\t" + key.withProjectile
                    + "\t" + key.sampleStructs + "\t" + key.paramsSeen);
        }
        out.close();
        System.out.println("parameters with at least one struct-resolving value: " + count(keys));
    }

    private static int count(Map<Integer, Key> keys) {
        int n = 0;
        for (Key key : keys.values()) if (key.resolved > 0) n++;
        return n;
    }

    private static boolean hasAttack(NPCDefinitions definition) {
        if (definition.menuOptions != null) for (String option : definition.menuOptions)
            if ("Attack".equalsIgnoreCase(option)) return true;
        return false;
    }
}

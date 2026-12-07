package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stream projectiles, round 3. NpcParamStructScan found that NPC definition parameter 2098 holds a
 * struct id (cache index 22) and that some of those structs carry a name (parameter 2794) and a
 * projectile (parameter 2940). This probe dumps every one of them in full so the family can be
 * read. Read-only; writes one text file.
 *
 * Usage: NpcAttackStructDump &lt;cache&gt; &lt;out.txt&gt; [param]
 */
public final class NpcAttackStructDump {
    private NpcAttackStructDump() { }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: NpcAttackStructDump <cache> <out.txt> [param]");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int param = args.length > 2 ? Integer.parseInt(args[2]) : 2098;
        PrintWriter out = new PrintWriter(args[1], "ISO-8859-1");
        out.println("# stream projectiles round 3: NPC definition parameter " + param + " resolved as a struct id.");
        Map<Integer, String> structUsers = new TreeMap<Integer, String>();
        int npcs = com.rs.utils.Utils.getNPCDefinitionsSize();
        for (int id = 0; id < npcs; id++) {
            NPCDefinitions definition;
            try { definition = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (definition == null || definition.clientScriptData == null || definition.name == null) continue;
            Object value = definition.clientScriptData.get(Integer.valueOf(param));
            if (!(value instanceof Integer)) continue;
            int structId = ((Integer) value).intValue();
            String users = structUsers.get(Integer.valueOf(structId));
            structUsers.put(Integer.valueOf(structId), (users == null ? "" : users + ", ") + definition.name + "(" + id + ")");
        }
        for (Map.Entry<Integer, String> entry : structUsers.entrySet()) {
            RS3GeneralRequirementMap map;
            try { map = RS3GeneralRequirementMap.getMap(entry.getKey().intValue()); } catch (RuntimeException broken) { map = null; }
            String values = map == null || map.getValues() == null ? "<no struct>" : new TreeMap<Long, Object>(map.getValues()).toString();
            out.println("struct " + entry.getKey() + " <- " + entry.getValue());
            out.println("    " + values);
        }
        out.close();
        System.out.println("distinct struct ids referenced by NPC parameter " + param + ": " + structUsers.size());
    }
}

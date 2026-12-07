package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;

import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stream projectiles2 (TOP50 round 4). Prints the whole client-script parameter map of the NPC
 * definitions named on the command line, so a claim that "no NPC definition publishes an attack
 * projectile" can be re-checked against the exact creatures a player actually fights rather than
 * believed from a summary.
 *
 * <p>Read-only: boots the flat cache, prints to stdout, opens no world and no session.</p>
 *
 * Usage: NpcParamDump &lt;cache&gt; &lt;npcId&gt;...
 */
public final class NpcParamDump {
    private NpcParamDump() { }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: NpcParamDump <cache> <npcId>...");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
            if (definition == null) { System.out.println("npc " + id + " <missing>"); continue; }
            System.out.println("npc " + id + " \"" + definition.name + "\" size=" + definition.size
                    + " combatLevel=" + definition.combatLevel);
            if (definition.clientScriptData == null) { System.out.println("    <no parameters>"); continue; }
            Map<Integer, Object> sorted = new TreeMap<Integer, Object>(definition.clientScriptData);
            StringBuilder body = new StringBuilder();
            for (Map.Entry<Integer, Object> entry : sorted.entrySet()) {
                if (body.length() > 0) body.append(", ");
                body.append(entry.getKey()).append('=').append(String.valueOf(entry.getValue()).replace('\n', ' '));
            }
            System.out.println("    {" + body + "}");
        }
    }
}

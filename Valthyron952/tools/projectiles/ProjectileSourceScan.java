package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.PrintWriter;
import java.nio.file.Paths;

/**
 * Stream projectiles, round 3. Asks the 950 cache the one question round 2 left open: does this
 * revision publish a projectile graphic id anywhere, attached to something the dumps NAME?
 *
 * <p>Round 2 proved the NPC definitions do not (all 119 parameters on 7,822 attackable
 * definitions, split by combat class). This probe looks at the other two carriers of the same
 * RS3 parameter family: ITEM definitions and STRUCTs (cache index 22). The engine's own legacy
 * reader already treats parameter 2940 as "projectile" in two independent places -
 * content/com/rs/game/player/combat/PlayerCombat.java:504 (ranged weapon / ammunition) and :1731
 * (magic spell) - so the probe reports every definition that carries it, with the name the dump
 * or the struct's own name parameter 2794 gives it.</p>
 *
 * <p>Read-only: boots the flat cache, writes one TSV, opens no world and no session.</p>
 *
 * Usage: ProjectileSourceScan &lt;cache&gt; &lt;out.tsv&gt;
 */
public final class ProjectileSourceScan {
    private ProjectileSourceScan() { }

    /** The RS3 combat parameter family the legacy reader already names. */
    private static final int P_PROJECTILE = 2940;
    private static final int P_CAST_GFX = 2920;
    private static final int P_HIT_GFX = 2933;
    private static final int P_NAME = 2794;

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: ProjectileSourceScan <cache> <out.tsv>");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int graphics = com.rs.utils.Utils.getGraphicDefinitionsSize();
        int items = com.rs.utils.Utils.getItemDefinitionsSize();
        PrintWriter out = new PrintWriter(args[1], "ISO-8859-1");
        out.println("# stream projectiles round 3: every carrier of RS3 parameter 2940 on the 950 cache.");
        out.println("# graphic index size=" + graphics + " itemDefinitions=" + items);
        out.println("kind\tid\tname\tparam2940\tinGraphicRange\tparam2920\tparam2933");

        int itemHits = 0;
        for (int id = 0; id < items; id++) {
            ItemDefinitions definition;
            try { definition = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (definition == null || definition.clientScriptData == null) continue;
            Object projectile = definition.clientScriptData.get(Integer.valueOf(P_PROJECTILE));
            if (!(projectile instanceof Integer)) continue;
            int value = ((Integer) projectile).intValue();
            if (value <= 0) continue;
            itemHits++;
            out.println("item\t" + id + "\t" + safe(definition.name) + "\t" + value
                    + "\t" + (value < graphics) + "\t" + intOf(definition.clientScriptData.get(Integer.valueOf(P_CAST_GFX)))
                    + "\t" + intOf(definition.clientScriptData.get(Integer.valueOf(P_HIT_GFX))));
        }

        int structHits = 0;
        for (int id = 0; id < 100000; id++) {
            RS3GeneralRequirementMap map;
            try { map = RS3GeneralRequirementMap.getMap(id); } catch (RuntimeException broken) { continue; }
            if (map == null || map.getValues() == null) continue;
            Object projectile = map.getValues().get(Long.valueOf(P_PROJECTILE));
            if (!(projectile instanceof Integer)) continue;
            int value = ((Integer) projectile).intValue();
            if (value <= 0) continue;
            structHits++;
            Object name = map.getValues().get(Long.valueOf(P_NAME));
            out.println("struct\t" + id + "\t" + (name == null ? "-" : safe(String.valueOf(name))) + "\t" + value
                    + "\t" + (value < graphics) + "\t" + intOf(map.getValues().get(Long.valueOf(P_CAST_GFX)))
                    + "\t" + intOf(map.getValues().get(Long.valueOf(P_HIT_GFX))));
        }

        int npcHits = 0;
        for (int id = 0; id < com.rs.utils.Utils.getNPCDefinitionsSize(); id++) {
            NPCDefinitions definition;
            try { definition = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (definition == null || definition.clientScriptData == null) continue;
            Object projectile = definition.clientScriptData.get(Integer.valueOf(P_PROJECTILE));
            if (projectile == null) continue;
            npcHits++;
            out.println("npc\t" + id + "\t" + safe(definition.name) + "\t" + projectile + "\t-\t-\t-");
        }
        out.println("# items carrying 2940: " + itemHits + "  structs carrying 2940: " + structHits
                + "  npcs carrying 2940: " + npcHits);
        out.close();
        System.out.println("items=" + itemHits + " structs=" + structHits + " npcs=" + npcHits
                + " graphics=" + graphics + " items=" + items);
    }

    private static String intOf(Object value) { return value instanceof Integer ? value.toString() : "-"; }

    private static String safe(String name) {
        if (name == null) return "-";
        return name.replace('\t', ' ').replace('\n', ' ');
    }
}

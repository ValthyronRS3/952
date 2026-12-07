package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream npcanim. Two sweeps over every PLACED creature id (the union of the authored
 * {@code *-npcs-950.tsv} population tables):
 *
 * <ol>
 *   <li>which of them the combat catalogue refuses, and why - the creatures that stand inert;</li>
 *   <li>which of them publish an attack animation through NPC parameter 2816 (typed STRUCT by the
 *       cache) pointing at a weapon struct whose parameter 2914 (typed ANIMATION) is the attack
 *       sequence and 2917 the block sequence - the same two struct fields the shipped player
 *       weapon tables already read.</li>
 * </ol>
 *
 * Usage: PlacedCreatureSweep &lt;cache&gt; &lt;placed-ids.txt&gt; &lt;refusals.tsv&gt; &lt;animations.tsv&gt;
 */
public final class PlacedCreatureSweep {
    private PlacedCreatureSweep() { }

    static final int P_WEAPON_STRUCT = 2816, P_ATTACK_SEQ = 2914, P_BLOCK_SEQ = 2917, P_ATTACK_TYPE = 2853;

    static Integer param(Map<Integer, Object> params, int key) {
        if (params == null) return null;
        Object value = params.get(Integer.valueOf(key));
        return value instanceof Integer ? (Integer) value : null;
    }

    static Integer structParam(RS3GeneralRequirementMap map, int key) {
        if (map == null || map.getValues() == null) return null;
        Object value = map.getValues().get(Long.valueOf(key));
        return value instanceof Integer ? (Integer) value : null;
    }

    static int cycles(int sequence) {
        if (sequence < 0) return -1;
        byte[] raw;
        try { raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127); }
        catch (RuntimeException broken) { return -1; }
        if (raw == null) return -1;
        try {
            AnimationDefinitions d = AnimationDefinitions.decodeStrict947(sequence, raw, null);
            long total = d.modernInt26b;
            if (d.anIntArray2153 != null) for (int c : d.anIntArray2153) total += c;
            return total <= 0 || total > Integer.MAX_VALUE ? -1 : (int) total;
        } catch (RuntimeException invalid) { return -1; }
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        List<Integer> placed = new ArrayList<Integer>();
        BufferedReader reader = new BufferedReader(new FileReader(args[1]));
        for (String line; (line = reader.readLine()) != null; ) {
            line = line.trim();
            if (!line.isEmpty()) placed.add(Integer.valueOf(line));
        }
        reader.close();

        // Which named items use each weapon struct: the struct's own corroboration that it is a
        // weapon family, taken from named item definitions (dumps/items.txt names them too).
        Map<Integer, TreeSet<String>> structItems = new TreeMap<Integer, TreeSet<String>>();
        int items = com.rs.utils.Utils.getItemDefinitionsSize();
        for (int id = 0; id < items; id++) {
            ItemDefinitions item;
            try { item = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (item == null || item.getName() == null || item.clientScriptData == null) continue;
            Object value = item.clientScriptData.get(Integer.valueOf(686));
            if (!(value instanceof Integer)) continue;
            TreeSet<String> names = structItems.get(value);
            if (names == null) { names = new TreeSet<String>(); structItems.put((Integer) value, names); }
            if (names.size() < 6) names.add(item.getName().trim() + "#" + id);
        }

        PrintWriter refusals = new PrintWriter(args[2], "ISO-8859-1");
        refusals.println("# stream npcanim: every PLACED creature the 950 combat catalogue refuses, by reason.");
        refusals.println("npcId\tname\tcombatLevel\thasAttackOption\treason");
        PrintWriter anims = new PrintWriter(args[3], "ISO-8859-1");
        anims.println("# stream npcanim: every PLACED attackable creature whose 950 definition carries parameter");
        anims.println("# 2816 (ScriptVarType STRUCT) naming a weapon struct that publishes 2914 (ScriptVarType");
        anims.println("# ANIMATION, the attack sequence) - the same struct field the shipped player weapon tables read.");
        anims.println("npcId\tname\tcombatLevel\tcombatClass\tstruct\tattackSeq\tattackCycles\tblockSeq\tblockCycles\tattackType\tnamedItemsOnThatStruct");
        Map<String, Integer> reasonCounts = new TreeMap<String, Integer>();
        Map<Integer, Integer> structCounts = new TreeMap<Integer, Integer>();
        int attackable = 0, refused = 0, published = 0;
        for (Integer id : placed) {
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id.intValue()); } catch (RuntimeException broken) { continue; }
            if (d == null || d.name == null) continue;
            boolean attack = false;
            if (d.menuOptions != null) for (String option : d.menuOptions) if ("Attack".equalsIgnoreCase(option)) attack = true;
            Native950NpcCombatCatalog.Resolution resolution;
            try { resolution = Native950NpcCombatCatalog.inspectRunningCache(id.intValue()); }
            catch (RuntimeException broken) { continue; }
            if (attack) attackable++;
            if (resolution.profile == null) {
                if (attack) {
                    refused++;
                    Integer count = reasonCounts.get(resolution.reason);
                    reasonCounts.put(resolution.reason, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
                }
                refusals.println(id + "\t" + d.name + "\t" + d.combatLevel + "\t" + attack + "\t" + resolution.reason);
            }
            if (!attack) continue;
            Integer structId = param(d.clientScriptData, P_WEAPON_STRUCT);
            if (structId == null) continue;
            RS3GeneralRequirementMap map;
            try { map = RS3GeneralRequirementMap.getMap(structId.intValue()); }
            catch (RuntimeException broken) { continue; }
            Integer attackSeq = structParam(map, P_ATTACK_SEQ);
            if (attackSeq == null) continue;
            published++;
            Integer count = structCounts.get(structId);
            structCounts.put(structId, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
            Integer blockSeq = structParam(map, P_BLOCK_SEQ);
            Integer type = structParam(map, P_ATTACK_TYPE);
            Integer combatClass = param(d.clientScriptData, 26);
            TreeSet<String> names = structItems.get(structId);
            anims.println(id + "\t" + d.name + "\t" + d.combatLevel + "\t" + (combatClass == null ? "-" : combatClass)
                    + "\t" + structId + "\t" + attackSeq + "\t" + cycles(attackSeq.intValue()) + "\t"
                    + (blockSeq == null ? "-" : blockSeq.toString()) + "\t"
                    + (blockSeq == null ? "-" : String.valueOf(cycles(blockSeq.intValue()))) + "\t"
                    + (type == null ? "-" : type.toString()) + "\t" + (names == null ? "[]" : names.toString()));
        }
        refusals.close();
        anims.close();
        System.out.println("placedIds=" + placed.size() + " attackable=" + attackable
                + " refusedAttackable=" + refused + " withPublishedAttackSequence=" + published);
        System.out.println("--- refusal reasons (attackable placed creatures) ---");
        for (Map.Entry<String, Integer> e : reasonCounts.entrySet()) System.out.println("  " + e.getValue() + "\t" + e.getKey());
        System.out.println("--- weapon structs used by placed creatures ---");
        List<Map.Entry<Integer, Integer>> structs = new ArrayList<Map.Entry<Integer, Integer>>(structCounts.entrySet());
        Collections.sort(structs, new java.util.Comparator<Map.Entry<Integer, Integer>>() {
            @Override public int compare(Map.Entry<Integer, Integer> a, Map.Entry<Integer, Integer> b) {
                return b.getValue().intValue() - a.getValue().intValue();
            }
        });
        for (Map.Entry<Integer, Integer> e : structs) {
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(e.getKey().intValue());
            System.out.println("  struct " + e.getKey() + " creatures=" + e.getValue()
                    + " 2914=" + structParam(map, P_ATTACK_SEQ) + " 2917=" + structParam(map, P_BLOCK_SEQ)
                    + " 2853=" + structParam(map, P_ATTACK_TYPE)
                    + " items=" + structItems.get(e.getKey()));
        }
        Map<String, Object> unused = new LinkedHashMap<String, Object>();
        unused.clear();
    }
}

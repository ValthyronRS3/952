package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ParamTypeDefinitions;
import com.rs.cache.loaders.ParamTypeDefinitions.ScriptVarType;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stream npcanim2. Round 4 left three NPC-level parameters the cache types ANIMATION but nobody
 * decoded: 2918 (478 attackable definitions, 65 placed), 2098 (211) and 2831 (20). This probe
 * decodes what each SLOT means by measuring it against a creature whose attack sequence is already
 * known from the shipped 2816 -&gt; struct 2914 chain, and dumps the whole parameter map, with the
 * cache's own declared type per parameter, for any ids named on the command line.
 *
 * Usage: NpcAnimParamDecode &lt;cache&gt; [npcId ...]
 */
public final class NpcAnimParamDecode {
    private NpcAnimParamDecode() { }

    static final Map<Integer, ScriptVarType> BY_ID = new TreeMap<Integer, ScriptVarType>();
    static {
        for (ScriptVarType type : ScriptVarType.values()) BY_ID.put(Integer.valueOf(type.getId()), type);
    }

    static final Map<Integer, String> TYPE_CACHE = new TreeMap<Integer, String>();

    static String typeOf(int param) {
        String cached = TYPE_CACHE.get(Integer.valueOf(param));
        if (cached != null) return cached;
        String name;
        try {
            ParamTypeDefinitions defs = ParamTypeDefinitions.getParamTypeDefinitions(param);
            if (defs == null) name = "absent";
            else {
                ScriptVarType type = BY_ID.get(Integer.valueOf(defs.getKey()));
                name = (type == null ? "UNMAPPED" : type.getName()) + "/" + defs.getKey();
            }
        } catch (RuntimeException broken) { name = "unreadable"; }
        TYPE_CACHE.put(Integer.valueOf(param), name);
        return name;
    }

    static boolean isAnimationParam(int param) { return typeOf(param).startsWith("ANIMATION"); }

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

    static Integer structParam(int struct, int key) {
        RS3GeneralRequirementMap map;
        try { map = RS3GeneralRequirementMap.getMap(struct); } catch (RuntimeException broken) { return null; }
        if (map == null || map.getValues() == null) return null;
        Object value = map.getValues().get(Long.valueOf(key));
        return value instanceof Integer ? (Integer) value : null;
    }

    static String structName(int struct) {
        RS3GeneralRequirementMap map;
        try { map = RS3GeneralRequirementMap.getMap(struct); } catch (RuntimeException broken) { return null; }
        if (map == null || map.getValues() == null) return null;
        Object value = map.getValues().get(Long.valueOf(2794));
        return value == null ? null : String.valueOf(value);
    }

    static boolean attackable(NPCDefinitions d) {
        if (d == null || d.menuOptions == null) return false;
        for (String option : d.menuOptions) if ("Attack".equalsIgnoreCase(option)) return true;
        return false;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));

        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { d = null; }
            if (d == null) { System.out.println("npc " + id + " ABSENT"); continue; }
            System.out.println("=== npc " + id + " \"" + d.name + "\" level=" + d.combatLevel
                    + " attackable=" + attackable(d) + " renderEmote=" + d.renderEmote
                    + " size=" + d.size);
            if (d.menuOptions != null) {
                StringBuilder options = new StringBuilder();
                for (String option : d.menuOptions) options.append('[').append(option).append(']');
                System.out.println("    options " + options);
            }
            if (d.clientScriptData == null) { System.out.println("    (no parameters)"); continue; }
            for (Map.Entry<Integer, Object> e : new TreeMap<Integer, Object>(d.clientScriptData).entrySet()) {
                int param = e.getKey().intValue();
                Object value = e.getValue();
                String type = typeOf(param);
                StringBuilder note = new StringBuilder();
                if (isAnimationParam(param) && value instanceof Integer)
                    note.append("  <== ANIMATION seq cycles=").append(cycles(((Integer) value).intValue()));
                if (type.startsWith("STRUCT") && value instanceof Integer) {
                    int struct = ((Integer) value).intValue();
                    note.append("  struct name=").append(structName(struct))
                        .append(" 2914=").append(structParam(struct, 2914))
                        .append(" 2917=").append(structParam(struct, 2917))
                        .append(" 2918=").append(structParam(struct, 2918))
                        .append(" 2919=").append(structParam(struct, 2919));
                }
                System.out.println("    param " + param + " = " + value + "  [" + type + "]" + note);
            }
        }

        // --------------------------------------------------------------------------------
        // Cross-tab: what IS npc parameter 2918 (and 2098, 2831)? Measure it against the
        // creatures whose attack sequence is already known from 2816 -> struct 2914.
        // --------------------------------------------------------------------------------
        int npcs = com.rs.utils.Utils.getNPCDefinitionsSize();
        int attackableCount = 0;
        int both = 0, equalTo2914 = 0, equalTo2917 = 0, equalToStruct2918 = 0, equalToStruct2919 = 0, otherValue = 0;
        Map<String, Integer> pairHistogram = new TreeMap<String, Integer>();
        Map<Integer, Integer> animParamCounts = new TreeMap<Integer, Integer>();
        StringBuilder examples = new StringBuilder();
        int printedExamples = 0;
        for (int id = 0; id < npcs; id++) {
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (!attackable(d) || d.clientScriptData == null) continue;
            attackableCount++;
            for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) {
                int param = e.getKey().intValue();
                if (!isAnimationParam(param)) continue;
                Integer seen = animParamCounts.get(Integer.valueOf(param));
                animParamCounts.put(Integer.valueOf(param), Integer.valueOf(seen == null ? 1 : seen.intValue() + 1));
            }
            Object structValue = d.clientScriptData.get(Integer.valueOf(2816));
            Object anim2918 = d.clientScriptData.get(Integer.valueOf(2918));
            if (!(structValue instanceof Integer) || !(anim2918 instanceof Integer)) continue;
            int struct = ((Integer) structValue).intValue();
            int value = ((Integer) anim2918).intValue();
            Integer attack = structParam(struct, 2914);
            Integer block = structParam(struct, 2917);
            Integer s2918 = structParam(struct, 2918);
            Integer s2919 = structParam(struct, 2919);
            both++;
            if (attack != null && attack.intValue() == value) equalTo2914++;
            else if (block != null && block.intValue() == value) equalTo2917++;
            else if (s2918 != null && s2918.intValue() == value) equalToStruct2918++;
            else if (s2919 != null && s2919.intValue() == value) equalToStruct2919++;
            else {
                otherValue++;
                if (printedExamples < 20) {
                    examples.append("    ").append(d.name).append('#').append(id)
                            .append(" struct=").append(struct).append(" npc2918=").append(value)
                            .append(" struct2914=").append(attack).append(" struct2917=").append(block)
                            .append(" struct2918=").append(s2918).append(" struct2919=").append(s2919)
                            .append('\n');
                    printedExamples++;
                }
            }
            String key = "struct" + struct + " npc2918=" + value + " struct2914=" + attack;
            Integer count = pairHistogram.get(key);
            pairHistogram.put(key, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
        }
        System.out.println();
        System.out.println("attackable definitions with parameters = " + attackableCount);
        System.out.println("--- ANIMATION-typed parameters carried by attackable NPC definitions ---");
        for (Map.Entry<Integer, Integer> e : animParamCounts.entrySet())
            System.out.println("    npc param " + e.getKey() + " on " + e.getValue() + " definitions  ["
                    + typeOf(e.getKey().intValue()) + "]");
        System.out.println("--- npc 2918 vs the weapon struct it also names (2816) ---");
        System.out.println("    carry both 2816 and 2918 : " + both);
        System.out.println("    npc2918 == struct 2914 (attack) : " + equalTo2914);
        System.out.println("    npc2918 == struct 2917 (block)  : " + equalTo2917);
        System.out.println("    npc2918 == struct 2918          : " + equalToStruct2918);
        System.out.println("    npc2918 == struct 2919          : " + equalToStruct2919);
        System.out.println("    npc2918 == something else       : " + otherValue);
        if (examples.length() > 0) System.out.print(examples);
        System.out.println("--- distinct (struct, npc2918) combinations : " + pairHistogram.size() + " ---");
        int printed = 0;
        for (Map.Entry<String, Integer> e : pairHistogram.entrySet()) {
            if (printed++ >= 40) { System.out.println("    ... " + (pairHistogram.size() - 40) + " more"); break; }
            System.out.println("    " + e.getKey() + "  x" + e.getValue());
        }
    }
}

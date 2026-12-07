package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ParamTypeDefinitions;
import com.rs.cache.loaders.ParamTypeDefinitions.ScriptVarType;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream npcanim. The 950 cache publishes the TYPE of every parameter id (cache index 2, group 11).
 * On THIS revision the record uses opcode 101, which
 * {@code ParamTypeDefinitions.readValues} stores as {@code (char) readSmart()} - the
 * {@code ScriptVarType} numeric ID, not its character: 6 = SEQ ("ANIMATION"), 23 = GRAPHIC,
 * 26 = ENUM, 31 = MODEL, 33 = OBJ, 36 = STRING, 37 = SPOTANIM ("GFX"), 73 = STRUCT.
 * This sweep asks the animation question the way the revision itself answers it: which parameters
 * carried by an attackable NPC definition - or by a struct one of those parameters points at - are
 * typed ANIMATION?
 */
public final class ParamTypeSweep {
    private ParamTypeSweep() { }

    // VERIFY fix: on THIS revision the ParamType record uses opcode 101, and
    // ParamTypeDefinitions.readValues stores `(char) readSmart()` there - the ScriptVarType's
    // numeric ID, not its character. Mapping the stored key through ScriptVarType.getC() therefore
    // mislabelled every row: parameter 2816's key 73 (STRUCT) came out as 'I' = COMPONENT and
    // 2914's key 6 (SEQ/ANIMATION) came out as UNMAPPED(6). Map by id.
    static final Map<Integer, ScriptVarType> BY_ID = new TreeMap<Integer, ScriptVarType>();
    static {
        for (ScriptVarType type : ScriptVarType.values()) BY_ID.put(Integer.valueOf(type.getId()), type);
    }

    static String typeName(int paramId) {
        ParamTypeDefinitions defs;
        try { defs = ParamTypeDefinitions.getParamTypeDefinitions(paramId); }
        catch (RuntimeException broken) { return "unreadable"; }
        if (defs == null) return "absent";
        int key = defs.getKey();
        ScriptVarType type = BY_ID.get(Integer.valueOf(key));
        return (type == null ? "UNMAPPED" : type.getName()) + "/" + key;
    }

    static final class Stat {
        int npcs, melee, ranged, magic, necro;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        TreeSet<String> samples = new TreeSet<String>();
        boolean stringValues;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Map<Integer, Stat> npcParams = new TreeMap<Integer, Stat>();
        Map<Integer, Stat> structParams = new TreeMap<Integer, Stat>();
        int attackable = 0;
        int npcs = com.rs.utils.Utils.getNPCDefinitionsSize();
        for (int id = 0; id < npcs; id++) {
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (d == null || d.clientScriptData == null || d.name == null) continue;
            boolean attack = false;
            if (d.menuOptions != null) for (String option : d.menuOptions) if ("Attack".equalsIgnoreCase(option)) attack = true;
            if (!attack) continue;
            attackable++;
            Object classValue = d.clientScriptData.get(Integer.valueOf(26));
            int combatClass = classValue instanceof Integer ? ((Integer) classValue).intValue() : 0;
            for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) {
                record(npcParams, e.getKey().intValue(), e.getValue(), combatClass, d.name + "#" + id);
                if (!(e.getValue() instanceof Integer)) continue;
                int value = ((Integer) e.getValue()).intValue();
                if (value <= 0 || value > 200000) continue;
                RS3GeneralRequirementMap map;
                try { map = RS3GeneralRequirementMap.getMap(value); } catch (RuntimeException broken) { continue; }
                if (map == null || map.getValues() == null || map.getValues().isEmpty()) continue;
                for (Map.Entry<Long, Object> s : map.getValues().entrySet())
                    record(structParams, s.getKey().intValue(), s.getValue(), combatClass,
                            d.name + "#" + id + "->struct" + value);
            }
        }
        PrintWriter out = new PrintWriter(args[1], "ISO-8859-1");
        out.println("# stream npcanim: every parameter on an attackable 950 NPC definition, with the TYPE the");
        out.println("# cache itself publishes for that parameter id. Index 2 group 11; on THIS revision the record");
        out.println("# uses opcode 101, whose smart is the ScriptVarType NUMERIC ID (6 SEQ/ANIMATION, 23 GRAPHIC,");
        out.println("# 26 ENUM, 31 MODEL, 33 OBJ, 36 STRING, 37 SPOTANIM/GFX, 73 STRUCT) - NOT its character.");
        out.println("# attackable NPC definitions = " + attackable);
        out.println("scope\tparam\tcacheType\tnpcs\tmelee\tranged\tmagic\tnecro\tmin\tmax\tsamples");
        dump(out, "npc", npcParams);
        dump(out, "struct", structParams);
        out.close();
        System.out.println("attackable=" + attackable + " npcParams=" + npcParams.size()
                + " structParams=" + structParams.size());
        System.out.println("--- parameters the cache types ANIMATION ---");
        for (Map.Entry<Integer, Stat> e : npcParams.entrySet())
            if (typeName(e.getKey().intValue()).startsWith("ANIMATION"))
                System.out.println("  npc param " + e.getKey() + " " + line(e.getValue()));
        for (Map.Entry<Integer, Stat> e : structParams.entrySet())
            if (typeName(e.getKey().intValue()).startsWith("ANIMATION"))
                System.out.println("  struct param " + e.getKey() + " " + line(e.getValue()));
    }

    static void record(Map<Integer, Stat> into, int param, Object value, int combatClass, String sample) {
        Stat stat = into.get(Integer.valueOf(param));
        if (stat == null) { stat = new Stat(); into.put(Integer.valueOf(param), stat); }
        stat.npcs++;
        if (combatClass == 1) stat.melee++; else if (combatClass == 2) stat.ranged++;
        else if (combatClass == 3) stat.magic++; else if (combatClass == 17) stat.necro++;
        if (value instanceof Integer) {
            int v = ((Integer) value).intValue();
            stat.min = Math.min(stat.min, v); stat.max = Math.max(stat.max, v);
            if (stat.samples.size() < 5) stat.samples.add(sample + "=" + v);
        } else { stat.stringValues = true; if (stat.samples.size() < 5) stat.samples.add(sample + "=" + value); }
    }

    static String line(Stat s) {
        return "npcs=" + s.npcs + " melee=" + s.melee + " ranged=" + s.ranged + " magic=" + s.magic
                + " necro=" + s.necro + " min=" + s.min + " max=" + s.max + " " + s.samples;
    }

    static void dump(PrintWriter out, String scope, Map<Integer, Stat> params) {
        for (Map.Entry<Integer, Stat> e : params.entrySet()) {
            Stat s = e.getValue();
            out.println(scope + "\t" + e.getKey() + "\t" + typeName(e.getKey().intValue()) + "\t" + s.npcs + "\t"
                    + s.melee + "\t" + s.ranged + "\t" + s.magic + "\t" + s.necro + "\t"
                    + (s.stringValues ? "str" : String.valueOf(s.min)) + "\t"
                    + (s.stringValues ? "str" : String.valueOf(s.max)) + "\t" + s.samples);
        }
    }
}

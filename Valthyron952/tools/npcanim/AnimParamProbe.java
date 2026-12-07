package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ParamTypeDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream npcanim. The 950 cache types every parameter id (index 2, group 11). Type id 6 is
 * ScriptVarType.SEQ ("ANIMATION"). This probe collects every ANIMATION-typed parameter reachable
 * from an attackable NPC definition - directly, or through a struct one of its parameters points at
 * - and cross-tabulates each slot against the inherited 910-era authored combat row's
 * attackAnim / defenceAnim / deathAnim, so the SLOT MEANING is measured rather than guessed.
 */
public final class AnimParamProbe {
    private AnimParamProbe() { }

    static final int SEQ_TYPE_ID = 6;
    static final Map<Integer, Boolean> IS_SEQ = new TreeMap<Integer, Boolean>();

    static boolean isSequenceParam(int paramId) {
        Boolean cached = IS_SEQ.get(Integer.valueOf(paramId));
        if (cached != null) return cached.booleanValue();
        boolean seq = false;
        try {
            ParamTypeDefinitions defs = ParamTypeDefinitions.getParamTypeDefinitions(paramId);
            seq = defs != null && defs.getKey() == SEQ_TYPE_ID;
        } catch (RuntimeException broken) { }
        IS_SEQ.put(Integer.valueOf(paramId), Boolean.valueOf(seq));
        return seq;
    }

    /** One (where it came from, which slot) pair. */
    static String slot(int pointer, int param) { return pointer < 0 ? "npc:" + param : "s" + pointer + ":" + param; }

    static final class Tally { int seen, attack, defence, death, other; TreeSet<String> sample = new TreeSet<String>(); }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Map<Integer, NPCCombatDefinition> authored = NPCCombatDefinitionsDataParser.getDefinitions();
        Map<String, Tally> tallies = new TreeMap<String, Tally>();
        int npcs = com.rs.utils.Utils.getNPCDefinitionsSize();
        int attackable = 0, withAnySlot = 0;
        PrintWriter rows = new PrintWriter(args[1], "ISO-8859-1");
        rows.println("# stream npcanim: every ANIMATION-typed (ScriptVarType id 6) parameter reachable from an");
        rows.println("# attackable 950 NPC definition. 'slot' is npc:<param> or s<pointerParam>:<param>.");
        rows.println("npcId\tname\tcombatClass\tslot\tsequence\tauthoredAttack\tauthoredDefence\tauthoredDeath");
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
            NPCCombatDefinition row = authored.get(Integer.valueOf(id));
            Map<String, Integer> found = new LinkedHashMap<String, Integer>();
            for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) {
                if (!(e.getValue() instanceof Integer)) continue;
                int value = ((Integer) e.getValue()).intValue();
                if (isSequenceParam(e.getKey().intValue()))
                    found.put(slot(-1, e.getKey().intValue()), Integer.valueOf(value));
                if (value <= 0 || value > 200000) continue;
                RS3GeneralRequirementMap map;
                try { map = RS3GeneralRequirementMap.getMap(value); } catch (RuntimeException broken) { continue; }
                if (map == null || map.getValues() == null || map.getValues().isEmpty()) continue;
                for (Map.Entry<Long, Object> s : map.getValues().entrySet()) {
                    if (!(s.getValue() instanceof Integer)) continue;
                    int param = s.getKey().intValue();
                    if (!isSequenceParam(param)) continue;
                    found.put(slot(e.getKey().intValue(), param), (Integer) s.getValue());
                }
            }
            if (found.isEmpty()) continue;
            withAnySlot++;
            for (Map.Entry<String, Integer> f : found.entrySet()) {
                Tally t = tallies.get(f.getKey());
                if (t == null) { t = new Tally(); tallies.put(f.getKey(), t); }
                t.seen++;
                int v = f.getValue().intValue();
                if (row != null) {
                    if (row.getAttackAnim() == v) t.attack++;
                    else if (row.getDefenceAnim() == v) t.defence++;
                    else if (row.getDeathAnim() == v) t.death++;
                    else t.other++;
                } else t.other++;
                if (t.sample.size() < 5) t.sample.add(d.name + "#" + id + "=" + v);
                rows.println(id + "\t" + d.name + "\t" + combatClass + "\t" + f.getKey() + "\t" + v + "\t"
                        + (row == null ? "-" : String.valueOf(row.getAttackAnim())) + "\t"
                        + (row == null ? "-" : String.valueOf(row.getDefenceAnim())) + "\t"
                        + (row == null ? "-" : String.valueOf(row.getDeathAnim())));
            }
        }
        rows.close();
        System.out.println("attackable=" + attackable + " withAnimationSlot=" + withAnySlot);
        System.out.println("slot\tnpcs\t=authoredAttack\t=authoredDefence\t=authoredDeath\tother\tsamples");
        List<Map.Entry<String, Tally>> ordered = new ArrayList<Map.Entry<String, Tally>>(tallies.entrySet());
        java.util.Collections.sort(ordered, new java.util.Comparator<Map.Entry<String, Tally>>() {
            @Override public int compare(Map.Entry<String, Tally> a, Map.Entry<String, Tally> b) {
                return b.getValue().seen - a.getValue().seen;
            }
        });
        for (Map.Entry<String, Tally> e : ordered) {
            Tally t = e.getValue();
            System.out.println(e.getKey() + "\t" + t.seen + "\t" + t.attack + "\t" + t.defence + "\t"
                    + t.death + "\t" + t.other + "\t" + t.sample);
        }
    }
}

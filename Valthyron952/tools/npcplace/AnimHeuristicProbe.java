import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.game.player.client.Native950NpcCombatAnimations;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** Coverage of candidate heuristic donation keys for rows still missing an attack animation. */
public final class AnimHeuristicProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        Map<Integer, NPCCombatDefinition> defs = NPCCombatDefinitionsDataParser.getDefinitions();
        Map<Integer, int[]> rows = new TreeMap<Integer, int[]>();
        Map<Integer, NPCDefinitions> decoded = new HashMap<Integer, NPCDefinitions>();
        for (Map.Entry<Integer, NPCCombatDefinition> e : defs.entrySet()) {
            NPCCombatDefinition d = e.getValue();
            rows.put(e.getKey(), new int[]{ d.getAttackAnim(), d.getDefenceAnim(), d.getDeathAnim() });
            decoded.put(e.getKey(), decode(e.getKey()));
        }
        // donors: rows with a verified attack, indexed by renderEmote and by each model id.
        Map<Integer, Integer> byRender = new HashMap<Integer, Integer>();
        Map<Integer, Integer> byModel = new HashMap<Integer, Integer>();
        for (Map.Entry<Integer, int[]> e : rows.entrySet()) {
            int a = e.getValue()[0];
            if (a < 0 || Native950NpcCombatAnimations.durationCycles(a) <= 0) continue;
            NPCDefinitions d = decoded.get(e.getKey());
            if (d == null) continue;
            Integer cur = byRender.get(d.renderEmote);
            if (cur == null || e.getKey() < cur) byRender.put(d.renderEmote, e.getKey());
            if (d.models != null) for (int m : d.models) {
                Integer c = byModel.get(m);
                if (c == null || e.getKey() < c) byModel.put(m, e.getKey());
            }
        }
        int missing = 0, attackable = 0, renderCov = 0, modelCov = 0, humanCov = 0, bothCov = 0;
        java.io.PrintWriter uncovered = new java.io.PrintWriter(args[1], "UTF-8");
        for (Map.Entry<Integer, int[]> e : rows.entrySet()) {
            if (e.getValue()[0] >= 0) continue;
            NPCDefinitions d = decoded.get(e.getKey());
            if (d == null || !attack(d)) continue;
            attackable++;
            boolean r = byRender.containsKey(d.renderEmote);
            boolean m = false;
            if (d.models != null) for (int mm : d.models) if (byModel.containsKey(mm)) { m = true; break; }
            boolean human = false;
            if (d.models != null) for (int mm : d.models) if (isHumanModel(mm)) { human = true; break; }
            if (r) renderCov++;
            if (m) modelCov++;
            if (human) humanCov++;
            if (r || m) bothCov++;
            else uncovered.println(e.getKey() + "\t" + d.renderEmote + "\t" + d.size + "\t"
                    + d.combatLevel + "\t" + (d.models == null ? 0 : d.models.length));
        }
        uncovered.close();
        System.out.println("attackable rows still missing an attack: " + attackable);
        System.out.println("covered by same renderEmote donor: " + renderCov);
        System.out.println("covered by shared model donor:    " + modelCov);
        System.out.println("covered by either:                " + bothCov);
        System.out.println("flagged human by model band:      " + humanCov);
        System.out.println("--- renderEmote values of a few ---");
        for (int id : new int[]{7, 8, 9, 13, 15, 18, 20, 21, 32, 34, 47, 48, 1, 41, 81, 11232}) {
            NPCDefinitions d = decoded.get(id);
            System.out.println(id + " render=" + (d == null ? "?" : d.renderEmote)
                    + " models=" + (d == null || d.models == null ? "-" : Arrays.toString(d.models))
                    + " attackable=" + (d != null && attack(d)));
        }
    }

    /** Coarse human model band: the classic player-kit bodies and heads cluster here. */
    private static boolean isHumanModel(int model) {
        return (model >= 100000 && model <= 115000) || (model >= 20000 && model <= 21000);
    }

    private static boolean attack(NPCDefinitions d) {
        if (d.menuOptions != null) for (String o : d.menuOptions) if ("Attack".equalsIgnoreCase(o)) return true;
        return false;
    }

    private static NPCDefinitions decode(int id) {
        try {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            return raw == null ? null : NPCDefinitions.decodeStrict947(id, raw, null);
        } catch (RuntimeException e) { return null; }
    }
}

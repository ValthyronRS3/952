import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.game.player.client.Native950NpcCombatAnimations;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Tiered donor map for attackable rows still missing an attack animation:
 *   1 same renderEmote; 2 shared model id (max overlap); 3 nearest (size, then level).
 * Emits npcId, donorId, attack, defence, death, tier so a Python applier can back up and revert.
 */
public final class AnimHeuristicDonors {
    private static final class Row {
        final int id, size, combatLevel, render, combatClass;
        final int[] models, anims;
        final boolean attackable, verified;
        Row(int id, NPCDefinitions d, int[] anims) {
            this.id = id; this.anims = anims;
            this.size = d.size; this.combatLevel = d.combatLevel; this.render = d.renderEmote;
            this.models = d.models == null ? new int[0] : d.models;
            Object c = d.clientScriptData == null ? null : d.clientScriptData.get(26);
            this.combatClass = c instanceof Integer ? (Integer) c : 0;
            boolean atk = false;
            if (d.menuOptions != null) for (String o : d.menuOptions) if ("Attack".equalsIgnoreCase(o)) atk = true;
            this.attackable = atk;
            this.verified = anims[0] >= 0 && Native950NpcCombatAnimations.durationCycles(anims[0]) > 0;
        }
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        Map<Integer, Row> rows = new TreeMap<Integer, Row>();
        for (Map.Entry<Integer, NPCCombatDefinition> e : NPCCombatDefinitionsDataParser.getDefinitions().entrySet()) {
            NPCCombatDefinition d = e.getValue();
            NPCDefinitions def = decode(e.getKey());
            if (def == null) continue;
            rows.put(e.getKey(), new Row(e.getKey(), def,
                    new int[]{ d.getAttackAnim(), d.getDefenceAnim(), d.getDeathAnim() }));
        }
        List<Row> donors = new ArrayList<Row>();
        for (Row r : rows.values()) if (r.verified && r.attackable) donors.add(r);

        java.io.PrintWriter out = new java.io.PrintWriter(args[1], "UTF-8");
        int[] tier = new int[4];
        for (Row r : rows.values()) {
            if (r.anims[0] >= 0 || !r.attackable) continue;
            Row best = null; int bestTier = 4;
            for (Row d : donors) { if (d.render == r.render) { best = d; bestTier = 1; break; } }
            if (best == null) {
                int bestShare = 0;
                for (Row d : donors) {
                    int share = 0;
                    for (int m : r.models) for (int n : d.models) if (m == n) { share++; break; }
                    if (share > bestShare || (share == bestShare && share > 0 && best != null && d.id < best.id)) {
                        bestShare = share; if (share > 0) { best = d; bestTier = 2; }
                    }
                }
            }
            if (best == null) {
                long bestScore = Long.MAX_VALUE;
                for (Row d : donors) {
                    if (d.size != r.size) continue;
                    long score = Math.abs((long) d.combatLevel - r.combatLevel) * 4L + (d.combatClass == r.combatClass ? 0 : 1);
                    if (score < bestScore || (score == bestScore && best != null && d.id < best.id)) {
                        bestScore = score; best = d; bestTier = 3;
                    }
                }
            }
            if (best == null) continue;
            tier[bestTier]++;
            out.println(r.id + "\t" + best.id + "\t" + best.anims[0] + "\t" + best.anims[1] + "\t" + best.anims[2] + "\t" + bestTier);
        }
        out.close();
        System.out.println("donors=" + donors.size() + " tier1=" + tier[1] + " tier2=" + tier[2] + " tier3=" + tier[3]);
    }

    private static NPCDefinitions decode(int id) {
        try {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            return raw == null ? null : NPCDefinitions.decodeStrict947(id, raw, null);
        } catch (RuntimeException e) { return null; }
    }
}

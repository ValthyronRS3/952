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

/** How many animation-less combat rows could donate from a same-model creature with a verified attack. */
public final class AnimDonorProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        Map<Integer, int[]> rows = new TreeMap<Integer, int[]>();
        for (Map.Entry<Integer, NPCCombatDefinition> e : NPCCombatDefinitionsDataParser.getDefinitions().entrySet()) {
            NPCCombatDefinition d = e.getValue();
            rows.put(e.getKey(), new int[]{ d.getAttackAnim(), d.getDefenceAnim(), d.getDeathAnim() });
        }
        Map<String, Integer> donorByModel = new HashMap<String, Integer>();
        Map<Integer, String> modelOf = new HashMap<Integer, String>();
        for (Map.Entry<Integer, int[]> e : rows.entrySet()) {
            String key = modelKey(e.getKey());
            modelOf.put(e.getKey(), key);
            if (key == null) continue;
            int a = e.getValue()[0];
            if (a >= 0 && Native950NpcCombatAnimations.durationCycles(a) > 0) {
                Integer cur = donorByModel.get(key);
                if (cur == null || e.getKey() < cur) donorByModel.put(key, e.getKey());
            }
        }
        int need = 0, fix = 0, noDonor = 0, nomodel = 0;
        for (Map.Entry<Integer, int[]> e : rows.entrySet()) {
            if (e.getValue()[0] >= 0) continue;
            need++;
            String key = modelOf.get(e.getKey());
            if (key == null) { nomodel++; continue; }
            if (donorByModel.containsKey(key)) fix++; else noDonor++;
        }
        int attackable = 0;
        for (Map.Entry<Integer, int[]> e : rows.entrySet()) {
            if (e.getValue()[0] >= 0) continue;
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(e.getKey() >>> 7, e.getKey() & 127);
            if (raw == null) continue;
            NPCDefinitions d;
            try { d = NPCDefinitions.decodeStrict947(e.getKey(), raw, null); }
            catch (RuntimeException bad) { continue; }
            if (d.menuOptions != null)
                for (String option : d.menuOptions)
                    if ("Attack".equalsIgnoreCase(option)) { attackable++; break; }
        }
        System.out.println("rows with attackAnim<0: " + need + "  of which attackable: " + attackable);
        System.out.println("fixable by same-model donor: " + fix);
        System.out.println("no same-model donor: " + noDonor + "  (no models: " + nomodel + ")");
        java.io.PrintWriter out = new java.io.PrintWriter(args[1], "UTF-8");
        for (Map.Entry<Integer, int[]> e : rows.entrySet()) {
            if (e.getValue()[0] >= 0) continue;
            String key = modelOf.get(e.getKey());
            Integer donor = key == null ? null : donorByModel.get(key);
            if (donor == null) continue;
            int[] d = rows.get(donor);
            out.println(e.getKey() + "\t" + donor + "\t" + d[0] + "\t" + d[1] + "\t" + d[2]);
        }
        out.close();
        for (int id : new int[]{11232, 81, 9, 7, 47, 3264}) {
            String key = modelOf.get(id);
            System.out.println("model id " + id + " = " + key
                    + " a=" + (rows.containsKey(id) ? rows.get(id)[0] : "none")
                    + " donor=" + (key == null ? "-" : donorByModel.get(key)));
        }
    }

    private static String modelKey(int npcId) {
        byte[] raw;
        try { raw = Cache.STORE.getIndexes()[18].getFile(npcId >>> 7, npcId & 127); }
        catch (RuntimeException e) { return null; }
        if (raw == null) return null;
        NPCDefinitions d;
        try { d = NPCDefinitions.decodeStrict947(npcId, raw, null); }
        catch (RuntimeException e) { return null; }
        if (d.models == null || d.models.length == 0) return null;
        int[] copy = d.models.clone();
        Arrays.sort(copy);
        return Arrays.toString(copy);
    }
}

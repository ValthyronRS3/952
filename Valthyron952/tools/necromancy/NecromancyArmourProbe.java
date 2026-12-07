import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.client.Native950CacheItems;
import java.nio.file.Paths;
import java.util.*;

/**
 * Read-only probe answering one question: how does the 950 cache mark Necromancy equipment?
 *
 * The melee branch proved 2821 melee / 2822 ranged / 2823 magic / 2824 hybrid are the four
 * mutually exclusive armour-class flags and that Deathwarden robes carry none of them. This
 * probe enumerates every item param that appears on Necromancy armour, contrasts its frequency
 * with the frequency on melee/ranged/magic armour, and prints the candidate discriminators.
 */
public final class NecromancyArmourProbe {
    static final int[] DEATHWARDEN_T10 = {55341, 55342, 55343, 55344, 55345};
    static final int[] DEATHWARDEN_T20 = {55346, 55348, 55350, 55352, 55354};
    static final int[] DEATHWARDEN_T90 = {55424, 55426, 55428, 55430, 55432};
    static final int[] DEATHDEALER_T70 = {55438, 55440, 55442, 55444, 55446};
    static final int[] WEAPONS = {55502, 55503, 55504, 55506, 55520, 55522, 55540, 55542};
    static final int[] MELEE_REF = {1163, 1127, 1079, 4131, 4127};       // rune full helm/platebody/legs, ...
    static final int[] RANGED_REF = {2499, 2501, 2503};                   // black d'hide
    static final int[] MAGIC_REF = {6916, 6918, 6920};                    // mystic

    static void dump(String label, int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null) { System.out.println(label + " " + id + " UNRESOLVED"); return; }
        System.out.println(label + " " + id + " '" + d.name + "' slot=" + d.equipSlot
                + " 2821=" + d.getCSOpcode(2821, -1) + " 2822=" + d.getCSOpcode(2822, -1)
                + " 2823=" + d.getCSOpcode(2823, -1) + " 2824=" + d.getCSOpcode(2824, -1)
                + " 2825=" + d.getCSOpcode(2825, -1) + " 2826=" + d.getCSOpcode(2826, -1)
                + " 2827=" + d.getCSOpcode(2827, -1) + " 2828=" + d.getCSOpcode(2828, -1)
                + " 8898=" + d.getCSOpcode(8898, -1) + " 8899=" + d.getCSOpcode(8899, -1)
                + " 2870=" + d.getCSOpcode(2870, -1) + " 641=" + d.getCSOpcode(641, -1)
                + " 3267=" + d.getCSOpcode(3267, -1) + " 4596=" + d.getCSOpcode(4596, -1)
                + " 1326=" + d.getCSOpcode(1326, -1));
        System.out.println("   params=" + new TreeMap<Integer, Object>(
                d.clientScriptData == null ? new HashMap<Integer, Object>() : d.clientScriptData));
    }

    static Set<Integer> paramKeys(int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        Set<Integer> keys = new TreeSet<Integer>();
        if (d != null && d.clientScriptData != null) keys.addAll(d.clientScriptData.keySet());
        return keys;
    }

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        System.out.println("=== Necromancy armour and weapons ===");
        for (int id : DEATHWARDEN_T10) dump("DW10", id);
        for (int id : DEATHWARDEN_T20) dump("DW20", id);
        for (int id : DEATHWARDEN_T90) dump("DW90", id);
        for (int id : DEATHDEALER_T70) dump("DD70", id);
        for (int id : WEAPONS) dump("WPN", id);
        System.out.println("=== reference armour of the three ported classes ===");
        for (int id : MELEE_REF) dump("MELEE", id);
        for (int id : RANGED_REF) dump("RANGED", id);
        for (int id : MAGIC_REF) dump("MAGIC", id);

        // Params common to every Necromancy armour piece sampled.
        Set<Integer> common = null;
        List<Integer> necro = new ArrayList<Integer>();
        for (int[] set : new int[][]{DEATHWARDEN_T10, DEATHWARDEN_T20, DEATHWARDEN_T90, DEATHDEALER_T70})
            for (int id : set) necro.add(id);
        for (int id : necro) {
            Set<Integer> keys = paramKeys(id);
            if (common == null) common = new TreeSet<Integer>(keys); else common.retainAll(keys);
        }
        System.out.println("COMMON-TO-ALL-NECRO-ARMOUR params=" + common);
        Set<Integer> refs = new TreeSet<Integer>();
        for (int[] set : new int[][]{MELEE_REF, RANGED_REF, MAGIC_REF}) for (int id : set) refs.addAll(paramKeys(id));
        Set<Integer> onlyNecro = new TreeSet<Integer>(common);
        onlyNecro.removeAll(refs);
        System.out.println("PRESENT-ON-NECRO-ARMOUR-ONLY (vs melee/ranged/magic reference) =" + onlyNecro);

        // Full-index frequency of every candidate param, restricted to wearable rows.
        int[] candidates = new int[onlyNecro.size() + 9];
        int n = 0;
        for (int key : onlyNecro) candidates[n++] = key;
        for (int key : new int[]{2821, 2822, 2823, 2824, 2825, 2826, 2827, 2828, 8898}) candidates[n++] = key;
        Index index = Cache.STORE.getIndexes()[19];
        Map<Integer, Integer> wearableCount = new TreeMap<Integer, Integer>();
        Map<Integer, List<String>> samples = new TreeMap<Integer, List<String>>();
        Map<Integer, Integer> necroNamed = new TreeMap<Integer, Integer>();
        int wearables = 0;
        for (int group : index.getTable().getValidArchiveIds())
            for (int file : index.getTable().getArchives()[group].getValidFileIds()) {
                int id = (group << 8) | file;
                ItemDefinitions d;
                try { d = Native950CacheItems.definition(id); } catch (RuntimeException e) { continue; }
                if (d == null || !d.loaded || d.clientScriptData == null) continue;
                if (d.equipSlot < 0) continue;
                if (d.certTemplateId >= 0 || d.lendTemplateId >= 0 || d.bindTemplateId >= 0) continue;
                wearables++;
                boolean isNecroName = d.name != null && (d.name.startsWith("Deathwarden")
                        || d.name.startsWith("Deathdealer") || d.name.startsWith("Death guard")
                        || d.name.startsWith("Skull lantern") || d.name.contains("Death Skull"));
                for (int key : candidates) {
                    int v = d.getCSOpcode(key, -1);
                    if (v < 0) continue;
                    wearableCount.put(key, wearableCount.containsKey(key) ? wearableCount.get(key) + 1 : 1);
                    if (isNecroName) necroNamed.put(key, necroNamed.containsKey(key) ? necroNamed.get(key) + 1 : 1);
                    List<String> s = samples.get(key);
                    if (s == null) samples.put(key, s = new ArrayList<String>());
                    if (s.size() < 6) s.add(id + " '" + d.name + "'=" + v);
                }
            }
        System.out.println("WEARABLE ROWS SCANNED=" + wearables);
        for (int key : candidates)
            System.out.println("PARAM " + key + " wearables=" + wearableCount.get(key)
                    + " necromancy-named=" + necroNamed.get(key) + " samples=" + samples.get(key));

        // How many Necromancy-named wearables exist overall, for the denominators above.
        int necroRows = 0;
        for (int group : index.getTable().getValidArchiveIds())
            for (int file : index.getTable().getArchives()[group].getValidFileIds()) {
                int id = (group << 8) | file;
                ItemDefinitions d;
                try { d = Native950CacheItems.definition(id); } catch (RuntimeException e) { continue; }
                if (d == null || !d.loaded || d.equipSlot < 0 || d.name == null) continue;
                if (d.certTemplateId >= 0 || d.lendTemplateId >= 0 || d.bindTemplateId >= 0) continue;
                if (d.name.startsWith("Deathwarden") || d.name.startsWith("Deathdealer")
                        || d.name.startsWith("Death guard") || d.name.startsWith("Skull lantern")) necroRows++;
            }
        System.out.println("NECROMANCY-NAMED WEARABLE ROWS=" + necroRows);
    }
}

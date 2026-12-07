import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.client.Native950CacheItems;
import java.nio.file.Paths;
import java.util.*;

/**
 * Cross-tabulates the equipment class flags over every wearable row in the 950 cache, to settle
 * which param marks Necromancy equipment. Melee's verifier proved 2821 melee / 2822 ranged /
 * 2823 magic / 2824 hybrid are the armour classes and that Necromancy armour carries none.
 */
public final class NecromancyClassProbe {
    static void dump(String label, int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null || !d.loaded) { System.out.println(label + " " + id + " UNRESOLVED"); return; }
        System.out.println(label + " " + id + " '" + d.name + "' slot=" + d.equipSlot + " params="
                + new TreeMap<Integer, Object>(d.clientScriptData == null
                        ? new HashMap<Integer, Object>() : d.clientScriptData));
    }

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int id : new int[]{75, 1075, 1540, 13744, 55189, 55194, 55480, 55482, 20072, 2570, 1712, 55341, 55542})
            dump("SAMPLE", id);

        Index index = Cache.STORE.getIndexes()[19];
        Map<String, Integer> tab = new TreeMap<String, Integer>();
        Map<String, List<String>> ex = new TreeMap<String, List<String>>();
        int both8897and282x = 0, necroArmourNo2824 = 0, necroArmourWith2824 = 0;
        List<String> armour8897only = new ArrayList<String>();
        int slots0to12 = 0;
        for (int group : index.getTable().getValidArchiveIds())
            for (int file : index.getTable().getArchives()[group].getValidFileIds()) {
                int id = (group << 8) | file;
                ItemDefinitions d;
                try { d = Native950CacheItems.definition(id); } catch (RuntimeException e) { continue; }
                if (d == null || !d.loaded || d.clientScriptData == null || d.equipSlot < 0) continue;
                if (d.certTemplateId >= 0 || d.lendTemplateId >= 0 || d.bindTemplateId >= 0) continue;
                slots0to12++;
                boolean m = d.getCSOpcode(2821, 0) == 1, r = d.getCSOpcode(2822, 0) == 1,
                        g = d.getCSOpcode(2823, 0) == 1, h = d.getCSOpcode(2824, 0) == 1,
                        n = d.getCSOpcode(8897, 0) == 1, w = d.getCSOpcode(8898, 0) == 1;
                StringBuilder key = new StringBuilder();
                key.append(m ? "2821 " : "").append(r ? "2822 " : "").append(g ? "2823 " : "")
                   .append(h ? "2824 " : "").append(n ? "8897 " : "").append(w ? "8898 " : "");
                String k = key.length() == 0 ? "(none)" : key.toString().trim();
                tab.put(k, tab.containsKey(k) ? tab.get(k) + 1 : 1);
                List<String> l = ex.get(k);
                if (l == null) ex.put(k, l = new ArrayList<String>());
                if (l.size() < 8) l.add(id + " '" + d.name + "'");
                if (n && (m || r || g)) both8897and282x++;
                if (n && !w) { if (h) necroArmourWith2824++; else { necroArmourNo2824++;
                    if (armour8897only.size() < 20) armour8897only.add(id + " '" + d.name + "' slot=" + d.equipSlot
                            + " 8901=" + d.getCSOpcode(8901, -1) + " 2870=" + d.getCSOpcode(2870, -1)); } }
            }
        System.out.println("WEARABLE ROWS=" + slots0to12);
        for (Map.Entry<String, Integer> e : tab.entrySet())
            System.out.println("CLASSES [" + e.getKey() + "] count=" + e.getValue() + " e.g. " + ex.get(e.getKey()));
        System.out.println("8897 together with 2821/2822/2823 = " + both8897and282x);
        System.out.println("8897 armour rows with 2824 hybrid = " + necroArmourWith2824
                + ", without = " + necroArmourNo2824);
        System.out.println("8897-only armour samples = " + armour8897only);

        // Affinity slot check: does 8901 only ever appear alongside the 2866/2867/2868 trio?
        int with8901 = 0, with8901AndTrio = 0, trioOnly = 0;
        Map<Integer, Integer> values8901 = new TreeMap<Integer, Integer>();
        for (int group : index.getTable().getValidArchiveIds())
            for (int file : index.getTable().getArchives()[group].getValidFileIds()) {
                int id = (group << 8) | file;
                ItemDefinitions d;
                try { d = Native950CacheItems.definition(id); } catch (RuntimeException e) { continue; }
                if (d == null || !d.loaded || d.clientScriptData == null || d.equipSlot < 0) continue;
                boolean trio = d.getCSOpcode(2866, -1) >= 0 && d.getCSOpcode(2867, -1) >= 0
                        && d.getCSOpcode(2868, -1) >= 0;
                int v = d.getCSOpcode(8901, -1);
                if (v >= 0) { with8901++; if (trio) with8901AndTrio++;
                    values8901.put(v, values8901.containsKey(v) ? values8901.get(v) + 1 : 1); }
                else if (trio) trioOnly++;
            }
        System.out.println("8901 rows=" + with8901 + " of which also 2866/2867/2868=" + with8901AndTrio
                + "; trio without 8901=" + trioOnly + "; 8901 value histogram=" + values8901);

        // Weapon stat params: 8879/8881 (necromancy) against 3267/641 (every other class).
        int necroWeapons = 0, necroWith8879 = 0, necroWith3267 = 0, meleeWith3267 = 0, meleeWith8879 = 0;
        for (int group : index.getTable().getValidArchiveIds())
            for (int file : index.getTable().getArchives()[group].getValidFileIds()) {
                int id = (group << 8) | file;
                ItemDefinitions d;
                try { d = Native950CacheItems.definition(id); } catch (RuntimeException e) { continue; }
                if (d == null || !d.loaded || d.clientScriptData == null || d.equipSlot < 0) continue;
                if (d.getCSOpcode(8898, 0) == 1) { necroWeapons++;
                    if (d.getCSOpcode(8879, -1) >= 0) necroWith8879++;
                    if (d.getCSOpcode(3267, -1) >= 0) necroWith3267++; }
                else if (d.getCSOpcode(2825, 0) == 1) {
                    if (d.getCSOpcode(3267, -1) >= 0) meleeWith3267++;
                    if (d.getCSOpcode(8879, -1) >= 0) meleeWith8879++; }
            }
        System.out.println("necromancy weapons(8898)=" + necroWeapons + " with 8879=" + necroWith8879
                + " with 3267=" + necroWith3267 + "; melee weapons with 3267=" + meleeWith3267
                + " with 8879=" + meleeWith8879);
    }
}

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.player.client.Native950CacheItems;
import java.nio.file.Paths;
import java.util.*;

/**
 * Dumps every 950 production record Necromancy owns, straight from the cache:
 * category 29 (glyph drawing, light placement, ghostly ink, ritual candles), category 14/11 with
 * family 62 (Soul-forge Death Skull and robe upgrades) and category 14 with family 29
 * (unensouled bar smelting). Also resolves the alternative-ingredient structs.
 */
public final class NecromancyRecordProbe {
    static String inputs(ItemDefinitions d) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            int in = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
            if (in == 0) continue;
            ItemDefinitions id = ItemDefinitions.getItemDefinitions(in);
            s.append(in).append("x").append(amount).append("('").append(id == null ? "?" : id.name).append("') ");
        }
        for (int i = 0; i < 10; i++) {
            int struct = d.getCSOpcode(2675 + i, 0);
            if (struct == 0) continue;
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
            s.append("ALT").append(struct).append("[");
            if (m != null) for (int n = 0; n < 10; n++) {
                int in = m.getIntValue(2655 + n), amount = m.getIntValue(2665 + n);
                if (in <= 0) continue;
                ItemDefinitions id = ItemDefinitions.getItemDefinitions(in);
                s.append(in).append("x").append(amount).append("('").append(id == null ? "?" : id.name).append("') ");
            }
            s.append("] ");
        }
        return s.toString().trim();
    }

    static void record(String tag, int id, ItemDefinitions d) {
        int out = d.getCSOpcode(2989, id);
        ItemDefinitions reward = ItemDefinitions.getItemDefinitions(out);
        System.out.println(tag + " " + id + " '" + d.name + "' cat=" + d.getCSOpcode(2640, -1)
                + " fam=" + d.getCSOpcode(2641, -1) + " lvl=" + d.getCSOpcode(2645, -1)
                + " gate2646=" + d.getCSOpcode(2646, -1) + " qty=" + d.getCSOpcode(2653, 1)
                + " ticks=" + d.getCSOpcode(5446, -1) + " out=" + out + "('"
                + (reward == null ? "?" : reward.name) + "') outcat=" + (reward == null ? -1 : reward.getCSOpcode(2696, -1))
                + " outfam=" + (reward == null ? -1 : reward.getCSOpcode(2698, -1))
                + " xp10=" + (reward == null ? -1 : reward.getCSOpcode(2697, -1))
                + " tools=" + d.getCSOpcode(2650, 0) + "," + d.getCSOpcode(2651, 0) + "," + d.getCSOpcode(2652, 0)
                + " | " + inputs(d));
    }

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Index index = Cache.STORE.getIndexes()[19];
        List<String> cat29 = new ArrayList<String>();
        for (int group : index.getTable().getValidArchiveIds())
            for (int file : index.getTable().getArchives()[group].getValidFileIds()) {
                int id = (group << 8) | file;
                ItemDefinitions d;
                try { d = Native950CacheItems.definition(id); } catch (RuntimeException e) { continue; }
                if (d == null || !d.loaded || d.clientScriptData == null) continue;
                int cat = d.getCSOpcode(2640, -1), fam = d.getCSOpcode(2641, -1);
                if (cat == 29) record("CAT29", id, d);
                else if (fam == 62 && (cat == 14 || cat == 11)) record("FORGE", id, d);
                else if (fam == 29 && cat == 14) record("BAR", id, d);
                else if (fam == 29 || cat == 29) record("OTHER29", id, d);
            }
        System.out.println("=== alternative / requirement structs ===");
        for (int struct : new int[]{25676, 48426, 48427, 48430, 48431, 48432, 48433, 48434, 48435,
                48436, 48437, 43261, 43262, 43263, 43264, 43265, 43266, 43267, 43268, 43269,
                48398, 48399, 48403, 48406, 48408, 48409, 48416, 48417, 48358, 48359}) {
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
            System.out.println("STRUCT " + struct + " " + (m == null ? "null" : new TreeMap<Object, Object>(m.getValues())));
        }
        System.out.println("=== necroplasm / ink / candle / ectoplasm inventory options ===");
        for (int id : new int[]{55336, 55594, 55595, 55596, 55597, 55598, 55599, 55600, 55601,
                55634, 55635, 55636, 55637, 55602, 55604, 55606, 55608, 55610, 55612, 55614,
                55616, 55618, 55620, 55621, 55622, 55667, 55222, 55191, 56141, 56142}) {
            ItemDefinitions d = Native950CacheItems.definition(id);
            if (d == null) { System.out.println("ITEM " + id + " UNRESOLVED"); continue; }
            System.out.println("ITEM " + id + " '" + d.name + "' stack=" + d.isStackable()
                    + " ops=" + Arrays.toString(d.inventoryOptions) + " value=" + d.value
                    + " cert=" + d.certTemplateId + " params=" + new TreeMap<Integer, Object>(d.clientScriptData));
        }
    }
}

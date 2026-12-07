import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.player.client.Native950CacheItems;
import java.nio.file.Paths;
import java.util.*;

/** Resolves the alternative-ingredient structs and the duplicate (certificate) production rows. */
public final class NecromancyStructProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int id : new int[]{55346, 55347, 55348, 55349, 55504, 55505, 55506, 55507, 55602, 55603,
                55604, 55605, 55606, 55607, 55424, 55425, 55438, 55439}) {
            ItemDefinitions d = Native950CacheItems.definition(id);
            System.out.println("DUP " + id + " '" + (d == null ? "?" : d.name) + "' cert=" + (d == null ? "?" : d.certTemplateId)
                    + " lend=" + (d == null ? "?" : d.lendTemplateId) + " bind=" + (d == null ? "?" : d.bindTemplateId)
                    + " shard=" + (d == null ? "?" : d.shardTemplateId) + " slot=" + (d == null ? "?" : d.equipSlot)
                    + " stack=" + (d == null ? "?" : d.isStackable()) + " 741=" + (d == null ? "?" : d.getCSOpcode(741, -1))
                    + " 2195=" + (d == null ? "?" : d.getCSOpcode(2195, -1)));
        }
        for (int struct : new int[]{25676, 48426, 48427, 48428, 48429, 48430, 48431, 48432, 48433,
                48434, 48435, 48436, 48437, 43261, 43262, 43263, 43265, 43266, 43267, 43268, 43269,
                48398, 48399, 48406, 48408, 48416, 48417, 48358, 48359, 48438, 48441, 48444, 48447}) {
            RS3GeneralRequirementMap m;
            try { m = RS3GeneralRequirementMap.getMap(struct); }
            catch (RuntimeException e) { System.out.println("STRUCT " + struct + " ERR " + e); continue; }
            if (m == null || m.getValues() == null) { System.out.println("STRUCT " + struct + " EMPTY"); continue; }
            StringBuilder s = new StringBuilder();
            for (Object key : new TreeSet<Object>(m.getValues().keySet()))
                s.append(key).append("=").append(m.getValues().get(key)).append(" ");
            System.out.println("STRUCT " + struct + " {" + s.toString().trim() + "}");
        }
    }
}

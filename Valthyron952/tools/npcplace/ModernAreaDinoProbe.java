import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;

import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * Dumps every client-script parameter the 950 cache stores for the eight Anachronia Slayer
 * creatures, so the combat rows added to {@code data/npcs/combatDefs.json} can be cross-checked
 * against the cache rather than taken from the wiki alone. Parameter 14 is the attack speed,
 * 641/643 the melee/ranged max hit (x10 life points), 29 the accuracy rating, 2865 the armour
 * rating, 26 the combat class, 2848 the weakness and 2849..2852 the affinity slots.
 *
 * <p>Usage: {@code ModernAreaDinoProbe <cache-dir> <npcId...>}
 */
public final class ModernAreaDinoProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) { System.out.println("NPC\t" + id + "\tabsent"); continue; }
            NPCDefinitions def = NPCDefinitions.decodeStrict947(id, raw, null);
            StringBuilder options = new StringBuilder();
            if (def.menuOptions != null) for (String o : def.menuOptions) if (o != null) {
                if (options.length() > 0) options.append('|'); options.append(o);
            }
            System.out.println("NPC\t" + id + "\t" + def.name + "\tsize=" + def.size + "\tlevel=" + def.combatLevel
                    + "\toptions=" + options + "\trenderAnimation=" + def.getRenderAnimation());
            Map<Integer, Object> params = new TreeMap<Integer, Object>();
            if (def.clientScriptData != null) for (Map.Entry<Integer, Object> e : def.clientScriptData.entrySet())
                params.put(e.getKey(), e.getValue());
            for (Map.Entry<Integer, Object> e : params.entrySet())
                System.out.println("  PARAM\t" + id + "\t" + e.getKey() + "\t" + e.getValue());
        }
    }
}

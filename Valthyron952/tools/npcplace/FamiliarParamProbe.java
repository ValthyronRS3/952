import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;

import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/** Print the combat-relevant client-script params of summoning familiar NPC definitions. */
public final class FamiliarParamProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) { System.out.println(id + " missing"); continue; }
            NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
            Map<Integer, Object> params = d.clientScriptData == null
                    ? java.util.Collections.<Integer, Object>emptyMap() : new TreeMap<Integer, Object>(d.clientScriptData);
            System.out.println(id + " " + d.name + " level=" + d.combatLevel + " size=" + d.size + " params=" + params);
        }
    }
}

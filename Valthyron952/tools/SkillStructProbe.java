package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/** Dumps every param of the 950 skill structs (enum 7674 slot -> struct) so a jingle/sound
 *  or level-up param, if one exists, is visible. */
public final class SkillStructProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        ClientScriptMap cells = ClientScriptMap.getMap(7674);
        System.out.println("enum7674 size=" + cells.getSize());
        Index audio = Cache.STORE.getIndexes()[40];
        for (Map.Entry<Long, Object> e : new TreeMap<Long, Object>(cells.getValues()).entrySet()) {
            Object v = e.getValue();
            if (!(v instanceof Integer)) continue;
            int struct = (Integer) v;
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
            if (m == null || m.getValues() == null) { System.out.println("slot " + e.getKey() + " struct " + struct + " EMPTY"); continue; }
            StringBuilder s = new StringBuilder("slot " + e.getKey() + " struct " + struct + ":");
            for (Map.Entry<Long, Object> p : new TreeMap<Long, Object>(m.getValues()).entrySet()) {
                Object pv = p.getValue();
                String extra = "";
                if (pv instanceof Integer) {
                    int n = (Integer) pv;
                    if (n > 1000 && n < 100000 && audio.archiveExists(n)) extra = "(audio40!)";
                }
                s.append(" ").append(p.getKey()).append("=").append(pv).append(extra);
            }
            System.out.println(s);
        }
    }
}

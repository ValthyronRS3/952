package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.Map;

/** r6 systemsui: looks for any cache table that maps emote structs or names to sequences (read-only). */
public final class EmoteSequenceScanProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int s : new int[] {1783, 1789, 1796})
            System.out.println("struct " + s + " = " + GeneralRequirementMap.getMap(s).getValues());
        int lastEnumGroup = Cache.STORE.getIndexes()[17].getLastArchiveId();
        int enums = 0;
        for (int g = 0; g <= lastEnumGroup; g++) {
            int lf = Cache.STORE.getIndexes()[17].getLastFileId(g);
            for (int f = 0; f <= lf; f++) {
                int id = (g << 8) | f;
                ClientScriptMap m;
                try { m = ClientScriptMap.getMap(id); } catch (RuntimeException e) { continue; }
                if (m == null || m.getValues() == null) continue;
                enums++;
                boolean has858 = false, has1789 = false, has1783 = false;
                for (Map.Entry<Long, Object> e : m.getValues().entrySet()) {
                    Object v = e.getValue();
                    if (v instanceof Integer) {
                        int iv = (Integer) v;
                        if (iv == 858) has858 = true;
                        if (iv == 1789) has1789 = true;
                        if (iv == 1783) has1783 = true;
                    }
                }
                if ((has858) || has1789) System.out.println("enum " + id + " size=" + m.getSize() + " has858=" + has858 + " has1789=" + has1789 + " has1783=" + has1783
                        + (m.getSize() < 60 ? " " + m.getValues() : ""));
            }
        }
        System.out.println("enums scanned " + enums);
        int lastStructGroup = Cache.STORE.getIndexes()[22].getLastArchiveId();
        int structs = 0;
        for (int g = 0; g <= lastStructGroup; g++) {
            int lf = Cache.STORE.getIndexes()[22].getLastFileId(g);
            for (int f = 0; f <= lf; f++) {
                int id = (g << 5) | f;
                GeneralRequirementMap m;
                try { m = GeneralRequirementMap.getMap(id); } catch (RuntimeException e) { continue; }
                if (m == null || m.getValues() == null) continue;
                structs++;
                for (Map.Entry<Long, Object> e : m.getValues().entrySet()) {
                    Object v = e.getValue();
                    if (v instanceof Integer && ((Integer) v == 858 || (Integer) v == 1789))
                        System.out.println("struct " + id + " param " + e.getKey() + " = " + v + " all=" + m.getValues());
                    if (v instanceof String && ((String) v).toLowerCase().contains("curtsy"))
                        System.out.println("struct " + id + " param " + e.getKey() + " = '" + v + "' all=" + m.getValues());
                }
            }
        }
        System.out.println("structs scanned " + structs);
    }
}

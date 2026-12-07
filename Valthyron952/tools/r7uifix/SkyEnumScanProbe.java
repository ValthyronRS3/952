package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/** r7 uifix: read-only scan for enums that could map skybox/filter rows to renderer ids. */
public final class SkyEnumScanProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id = 14990; id <= 15020; id++) dump(id);
        int groups = -1;
        System.out.println("index17 last archive " + groups);
        for (int id = 0; id < 20000; id++) {
            ClientScriptMap m;
            try { m = ClientScriptMap.getMap(id); } catch (Throwable t) { continue; }
            if (m == null || m.getValues() == null) continue;
            int size = m.getSize();
            if (size != 16 && size != 20 && size != 19 && size != 21 && size != 15 && size != 17) continue;
            boolean dense = true;
            for (int k = 0; k < size; k++) if (!m.getValues().containsKey((long) k)) { dense = false; break; }
            if (!dense) continue;
            if (m.valueType == 115 || m.valueType == 36) continue;
            System.out.println("dense enum " + id + " keyType=" + m.keyType + " valueType=" + m.valueType + " size=" + size + " " + new TreeMap<>(m.getValues()));
        }
        if (args.length > 1) for (int i = 1; i < args.length; i++) dump(Integer.parseInt(args[i]));
    }

    static void dump(int id) {
        try {
            ClientScriptMap m = ClientScriptMap.getMap(id);
            if (m == null) return;
            Map<Long, Object> v = m.getValues();
            System.out.println("enum " + id + " keyType=" + m.keyType + " valueType=" + m.valueType + " size=" + m.getSize()
                    + " default=" + m.getDefaultStringValue() + "/" + m.getDefaultIntValue() + " " + (v == null ? "{}" : new TreeMap<>(v)));
        } catch (Throwable t) {
            System.out.println("enum " + id + " error " + t);
        }
    }
}

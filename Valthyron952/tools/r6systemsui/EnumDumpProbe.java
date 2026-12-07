package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import java.nio.file.Paths;
import java.util.TreeMap;

/** r6 systemsui: dumps the named enums (read-only). Args: cache enumId... */
public final class EnumDumpProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            ClientScriptMap m = ClientScriptMap.getMap(id);
            System.out.println("enum " + id + " keyType=" + m.keyType + " valueType=" + m.valueType + " size=" + m.getSize()
                    + " " + new TreeMap<>(m.getValues()));
        }
    }
}

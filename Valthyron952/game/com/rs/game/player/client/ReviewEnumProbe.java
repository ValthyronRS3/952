package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import java.nio.file.Paths;

/** Throwaway: does enum 7716 actually carry key 1008? */
public final class ReviewEnumProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        ClientScriptMap map = ClientScriptMap.getMap(7716);
        System.out.println("enum 7716 values = " + (map.getValues() == null ? "null" : map.getValues().size()));
        for (int key : new int[]{1007, 1008, 1017, 2, 3}) {
            boolean present = map.getValues() != null && map.getValues().containsKey(Long.valueOf(key));
            System.out.println("  key " + key + " present=" + present
                    + " getIntValue=" + map.getIntValue(key));
        }
    }
}

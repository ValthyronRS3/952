package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import java.nio.file.Paths;

/** r7 uifix: read-only - window slot keys (enum 7716) to struct name/host params. Args: cache key... */
public final class SlotNameProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int key = Integer.parseInt(args[i]);
            int struct = ClientScriptMap.getMap(7716).getIntValue(key);
            GeneralRequirementMap m = struct < 0 ? null : GeneralRequirementMap.getMap(struct);
            System.out.println("slot " + key + " struct " + struct + (m == null ? "" : " name=" + m.getStringValue(3493)
                    + " 3513=" + hash(m.getIntValue(3513)) + " 3505=" + hash(m.getIntValue(3505)) + " 3503=" + hash(m.getIntValue(3503))
                    + " 8098=" + m.getIntValue(8098)));
        }
    }

    static String hash(int h) { return h < 0 ? String.valueOf(h) : (h >>> 16) + ":" + (h & 0xffff); }
}

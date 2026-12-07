package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/** Dumps every root slot in enum 7716 with its struct attach (3505) / wrapper (3503) components. */
public final class LevelUpSlotProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        ClientScriptMap slots = ClientScriptMap.getMap(7716);
        System.out.println("enum7716 size=" + slots.getSize());
        Map<Integer, String> rows = new TreeMap<Integer, String>();
        for (Map.Entry<Long, Object> e : slots.getValues().entrySet()) {
            int key = (int) (long) e.getKey();
            Object v = e.getValue();
            if (!(v instanceof Integer)) { rows.put(key, "value=" + v); continue; }
            int struct = (Integer) v;
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
            int attach = m == null ? -1 : m.getIntValue(3505);
            int wrapper = m == null ? -1 : m.getIntValue(3503);
            String name = null;
            try { name = m == null ? null : m.getStringValue(3504); } catch (RuntimeException ignored) { }
            rows.put(key, "struct=" + struct
                    + " attach=" + (attach > 0 ? (attach >>> 16) + ":" + (attach & 0xffff) : String.valueOf(attach))
                    + " wrapper=" + (wrapper > 0 ? (wrapper >>> 16) + ":" + (wrapper & 0xffff) : String.valueOf(wrapper))
                    + (name == null || name.isEmpty() ? "" : " name='" + name + "'"));
        }
        for (Map.Entry<Integer, String> e : rows.entrySet()) System.out.println("  slot " + e.getKey() + " " + e.getValue());
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.security.MessageDigest;

/**
 * Stream "death2" round 2 (verify follow-up): the HUD slot the gravestone timer interface (1483) mounts
 * in, derived the same way {@code resources/native950/ui-bindings-950.json} derives every other slot -
 * enum <b>7716</b> key -&gt; struct -&gt; param <b>3505</b> (attach) / <b>3503</b> (wrapper), packed as
 * {@code (interface &lt;&lt; 16) | component}.
 *
 * The key and struct are not guessed: interface 1483 component 1 carries
 * {@code onLoad [8420, 97189890, 97189895, 97189891, -1, "", 21259, 1010]}, the same shape the other HUD
 * slots use (struct id then slot key).
 *
 * Usage: DeathHudSlotProbe &lt;950-flat-cache&gt;
 */
public final class DeathHudSlotProbe {
    private static final int SLOT_ENUM = 7716, ATTACH_PARAM = 3505, WRAPPER_PARAM = 3503;

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        RS3ClientScriptMap slots = RS3ClientScriptMap.getMap(SLOT_ENUM);
        System.out.println("=== enum " + SLOT_ENUM + " (HUD slot key -> struct)");
        int[] keys = { 1010, 1026, 0, 1003, 1004, 1007, 1008 };
        for (int key : keys) {
            Object value = slots == null ? null : slots.getValue(key);
            System.out.println("key=" + key + "\tstruct=" + value);
        }
        int[] structs = { 21312, 21259 };
        for (int struct : structs) {
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
            System.out.println("=== struct " + struct + (map == null ? " <absent>" : ""));
            if (map == null) continue;
            Object attach = map.getValue(ATTACH_PARAM), wrapper = map.getValue(WRAPPER_PARAM);
            System.out.println("  param " + ATTACH_PARAM + " (attach)  = " + attach + component(attach));
            System.out.println("  param " + WRAPPER_PARAM + " (wrapper) = " + wrapper + component(wrapper));
            System.out.println("  all params = " + map.getValues());
        }
        System.out.println("=== raw struct bytes (index 22 = struct archive used by RS3GeneralRequirementMap)");
        for (int struct : structs) System.out.println("struct " + struct + " sha256=" + sha(structBytes(struct)));
    }

    private static String component(Object packed) {
        if (!(packed instanceof Integer)) return "";
        int value = ((Integer) packed).intValue();
        return "  -> " + (value >>> 16) + ":" + (value & 0xffff);
    }

    private static byte[] structBytes(int struct) {
        for (int index : new int[] { 22 }) {
            try {
                byte[] raw = Cache.STORE.getIndexes()[index].getFile(struct / 32, struct & 31);
                if (raw != null) return raw;
            } catch (RuntimeException ignored) { /* try the next layout */ }
        }
        return null;
    }

    private static String sha(byte[] raw) throws Exception {
        if (raw == null) return "<absent>";
        StringBuilder text = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw))
            text.append(Character.forDigit((b >> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
        return text.toString();
    }
}

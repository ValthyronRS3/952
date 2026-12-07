package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.security.MessageDigest;

/**
 * Stream "death2" round 2 (verify follow-up): prints the pin lines for the gravestone timer HUD, in the
 * same format as {@code resources/native950/death2-950.properties}.
 *
 * <ul>
 * <li>{@code iface.1483.<file>} - index 3 group 1483, one line per component file.</li>
 * <li>{@code struct.21312}     - index 22, {@code id/32} / {@code id&31} (the HUD slot "Death Status").</li>
 * <li>{@code slotenum.7716}    - index 17, {@code id>>>8} / {@code id&255} (slot key -&gt; struct).</li>
 * <li>{@code varbit.52412}     - index 2 archive 69 (the timer's own definition: varp 10748 bits 21..31).</li>
 * <li>{@code script.<id>}      - index 12 (17112 varp hook, 17113 countdown, 17114 formatter, 17116 draw).</li>
 * </ul>
 *
 * Usage: DeathHudPins &lt;950-flat-cache&gt;
 */
public final class DeathHudPins {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int files = Cache.STORE.getIndexes()[3].getLastFileId(1483) + 1;
        System.out.println("# interface 1483 has " + files + " components");
        for (int file = 0; file < files; file++)
            System.out.println("iface.1483." + file + "=" + sha(Cache.STORE.getIndexes()[3].getFile(1483, file)));
        System.out.println("struct.21312=" + sha(Cache.STORE.getIndexes()[22].getFile(21312 / 32, 21312 & 31)));
        System.out.println("slotenum.7716=" + sha(Cache.STORE.getIndexes()[17].getFile(7716 >>> 8, 7716 & 255)));
        System.out.println("varbit.52412=" + sha(Cache.STORE.getIndexes()[2].getFile(69, 52412)));
        for (int script : new int[] { 17112, 17113, 17114, 17116 })
            System.out.println("script." + script + "=" + sha(Cache.STORE.getIndexes()[12].getFile(script, 0)));

        System.out.println("# derivation re-checked here as well:");
        System.out.println("#   enum 7716 key 1010 -> struct " + RS3ClientScriptMap.getMap(7716).getValue(1010));
        RS3GeneralRequirementMap slot = RS3GeneralRequirementMap.getMap(21312);
        System.out.println("#   struct 21312 name=" + slot.getValue(3493)
                + " attach=" + hash(slot.getValue(3505)) + " wrapper=" + hash(slot.getValue(3503)));
        VarBitDefinitions timer = VarBitDefinitions.getClientVarpBitDefinitions(52412);
        System.out.println("#   varbit 52412 -> varp " + timer.baseVar + " bits " + timer.startBit + ".." + timer.endBit);
    }

    private static String hash(Object packed) {
        if (!(packed instanceof Integer)) return String.valueOf(packed);
        int value = ((Integer) packed).intValue();
        return (value >>> 16) + ":" + (value & 0xffff);
    }

    private static String sha(byte[] raw) throws Exception {
        if (raw == null) return "<absent>";
        StringBuilder text = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw))
            text.append(Character.forDigit((b >> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
        return text.toString();
    }
}

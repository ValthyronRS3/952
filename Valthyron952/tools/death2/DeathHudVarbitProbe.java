package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;

/**
 * Stream "death2" round 2 (verify follow-up): the varbits the client's own gravestone-timer and
 * Items-Kept-on-Death scripts read, with their base varplayer and bit range.
 *
 * Why this exists: the round's report recorded the timer HUD as needing a client-var (varc) transport,
 * because script 17114 reads packed var {@code 0x02032F00} (domain 2, id 815). Script <b>17112</b> - the
 * {@code onVarpTransmit} of interface 1483 component 0, which declares {@code varpTransmit [10748]} -
 * shows the client computes that var ITSELF from a varbit: {@code getvarbit 0x00CCD000} (= varbit 52432),
 * multiplied by 30. So the server side of the HUD is an ordinary varbit write, not a varc.
 *
 * Usage: DeathHudVarbitProbe &lt;950-flat-cache&gt;
 */
public final class DeathHudVarbitProbe {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] ids = { 52412, 52406, 28114, 28115, 28116, 28117, 28118, 28119, 1675 };
        System.out.println("=== varbit definitions (index 2 archive 69)");
        for (int id : ids) {
            VarBitDefinitions definition = VarBitDefinitions.getClientVarpBitDefinitions(id);
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(69, id);
            System.out.println("varbit=" + id
                    + "\tbaseVar=" + definition.baseVar
                    + "\tdomain=" + definition.varDomain
                    + "\tbits=" + definition.startBit + ".." + definition.endBit
                    + "\twidth=" + (definition.endBit - definition.startBit + 1)
                    + "\tmax=" + ((1 << (definition.endBit - definition.startBit + 1)) - 1)
                    + "\tsha256=" + sha(raw));
        }
        System.out.println("=== packing check: (domain << 24) | (id << 8)");
        System.out.println("0x00CCD000 -> domain " + (0x00CCD000 >>> 24) + " id " + ((0x00CCD000 >>> 8) & 0xffff));
        System.out.println("0x00CCC800 -> domain " + (0x00CCC800 >>> 24) + " id " + ((0x00CCC800 >>> 8) & 0xffff));
        System.out.println("0x02032F00 -> domain " + (0x02032F00 >>> 24) + " id " + ((0x02032F00 >>> 8) & 0xffff));
    }

    private static String sha(byte[] raw) throws Exception {
        if (raw == null) return "<absent>";
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(raw);
        StringBuilder text = new StringBuilder(hash.length * 2);
        for (byte b : hash) text.append(Character.forDigit((b >> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
        return text.toString();
    }
}

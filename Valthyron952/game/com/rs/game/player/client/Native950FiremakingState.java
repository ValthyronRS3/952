package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.nio.ByteBuffer;

/**
 * Paused Firemaking effects in the atomic character checkpoint: firelighter time and unused spirit XP; since SKILLS15
 * (version 2) also the burning incense sticks ({@link Native950FiremakingIncense}: "The timer does not decrease while
 * logged out", "not cleared upon death"). Version 1 is written whenever no incense burns, so a profile without incense
 * keeps the original 6-byte layout byte for byte.
 */
public final class Native950FiremakingState {
    public static final int TAG = 181;
    static final int VERSION = 1, LENGTH = 6, VERSION_INCENSE = 2;
    static final long MAX_MILLIS = Native950FiremakingBoosts.FIRELIGHTER_MAX_TICKS * 600L;
    static final int MAX_LOGS = Native950FireSpirit.MAX_BOOSTED_LOGS * 2;
    private Native950FiremakingState() { }

    static byte[] encode(long remainingMillis, int logs) { return encode(remainingMillis,logs,null); }
    /** {@code incense} is the block {@link Native950FiremakingIncense#encode} writes, or null / count 0 for none. */
    static byte[] encode(long remainingMillis, int logs, byte[] incense) {
        if (remainingMillis < 0 || remainingMillis > MAX_MILLIS || logs < 0 || logs > MAX_LOGS)
            throw new IllegalArgumentException("Invalid saved Firemaking effects");
        boolean burning = incense != null && incense.length > 1 && incense[0] != 0;
        ByteBuffer out = ByteBuffer.allocate(LENGTH + (burning ? incense.length : 0))
                .put((byte)(burning ? VERSION_INCENSE : VERSION)).putInt((int)remainingMillis).put((byte)logs);
        if (burning) out.put(incense);
        return out.array();
    }
    public static boolean validSaved(byte[] data) {
        if (data == null || data.length < LENGTH || (data[0] != VERSION && data[0] != VERSION_INCENSE)) return false;
        if (data[0] == VERSION && data.length != LENGTH) return false;
        if (data[0] == VERSION_INCENSE && !Native950FiremakingIncense.valid(data,LENGTH)) return false;
        int millis = ByteBuffer.wrap(data,1,4).getInt();
        return millis >= 0 && millis <= MAX_MILLIS && (data[5] & 255) <= MAX_LOGS;
    }
    public static byte[] capture(Player p) { return capture(p,Utils.currentTimeMillis()); }
    static byte[] capture(Player p, long now) {
        if (p == null) return null;
        byte[] prior = Native950FeatureState.stored(p).get(TAG);
        // Newer-format records remain opaque, with no invented effects or destructive downgrade.
        if (prior != null && !validSaved(prior)) return prior;
        long millis = Native950FiremakingBoosts.firelighterMillis(p,now);
        int logs = Native950FireSpirit.boostedLogs(p);
        byte[] incense = Native950FiremakingIncense.encode(p);
        return millis == 0 && logs == 0 && incense[0] == 0 ? null : encode(millis,logs,incense);
    }
    public static void restore(Player p, byte[] data) { restore(p,data,Utils.currentTimeMillis()); }
    static void restore(Player p, byte[] data, long now) {
        if (p == null) return;
        long millis = validSaved(data) ? ByteBuffer.wrap(data,1,4).getInt() : 0;
        int logs = validSaved(data) ? data[5] & 255 : 0;
        Native950FiremakingBoosts.restoreFirelighter(p,millis,now);
        Native950FireSpirit.restoreBoost(p,logs);
        Native950FiremakingIncense.restore(p,validSaved(data) && data[0] == VERSION_INCENSE ? data : null,LENGTH);
    }
}

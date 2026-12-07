package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.nio.ByteBuffer;

/** Divine fire spirit stacks survive logout/death. The saved field is authoritative, with no transient mirror. */
public final class Native950DivinationBoostState {
    public static final int TAG = 182;
    private static final int VERSION = 1, LENGTH = 5;
    private Native950DivinationBoostState() { }

    static byte[] encode(int logs) {
        if (logs < 0) throw new IllegalArgumentException("Negative divine fire spirit stacks");
        return ByteBuffer.allocate(LENGTH).put((byte) VERSION).putInt(logs).array();
    }
    public static boolean validSaved(byte[] data) {
        return data != null && data.length == LENGTH && data[0] == VERSION && ByteBuffer.wrap(data, 1, 4).getInt() >= 0;
    }
    public static int remaining(Player p) {
        byte[] data = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return validSaved(data) ? ByteBuffer.wrap(data, 1, 4).getInt() : 0;
    }
    /** Each collected divine spirit adds one to three subsequent bonfire logs. */
    static boolean grant(Player p, int logs) {
        if (p == null || logs < 1 || logs > 3) return false;
        byte[] prior = Native950FeatureState.stored(p).get(TAG);
        // Do not replace an unknown future record or grant effects from malformed data.
        if (prior != null && !validSaved(prior)) return false;
        int next = (int) Math.min(Integer.MAX_VALUE, (long) remaining(p) + logs);
        Native950FeatureState.put(p, TAG, encode(next));
        Native950BuffBar.refreshFireSpiritStacks(p);
        return true;
    }
    /** Spend one stack only after a log was successfully added to the bonfire. */
    static boolean consume(Player p) {
        int logs = remaining(p);
        if (logs == 0) return false;
        Native950FeatureState.put(p, TAG, logs == 1 ? null : encode(logs - 1));
        Native950BuffBar.refreshFireSpiritStacks(p);
        return true;
    }
}

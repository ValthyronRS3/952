package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.nio.ByteBuffer;

/**
 * The previous Slayer assignment, for the [[Slayer Rewards]] extend rule: "You cannot extend a task that is
 * the same as your previous task, if the previous task was extended." Recorded whenever an assignment ends
 * (completed, cancelled, blocked or replaced). Persisted in feature tag {@link #TAG}.
 */
public final class Native950SlayerHistory {
    public static final int TAG = 49, VERSION = 1, BYTES = 6;
    private Native950SlayerHistory() { }

    /** Call with the task's category and extend flag before the state clears it. */
    static void ended(Player p, int categoryId, boolean extended) {
        if (p == null || categoryId <= 0) return;
        Native950FeatureState.put(p, TAG, ByteBuffer.allocate(BYTES).put((byte) VERSION).putInt(categoryId)
                .put((byte) (extended ? 1 : 0)).array());
    }
    static int previousCategory(Player p) {
        byte[] raw = raw(p);
        return raw == null ? 0 : ByteBuffer.wrap(raw, 1, 4).getInt();
    }
    static boolean previousExtended(Player p) {
        byte[] raw = raw(p);
        return raw != null && raw[5] == 1;
    }
    private static byte[] raw(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return raw != null && raw.length == BYTES && raw[0] == VERSION ? raw : null;
    }
    /** True when extending the current assignment is refused by the repeat rule. */
    static boolean repeatOfExtended(Player p, int currentCategory) {
        return currentCategory > 0 && previousExtended(p) && previousCategory(p) == currentCategory;
    }
}

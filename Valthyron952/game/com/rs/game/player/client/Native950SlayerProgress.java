package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * The Slayer half of the version-5 skill-progress block: the reward-shop block and prefer lists,
 * the initial assignment amount (needed for Extend's +20 %) and whether the task was extended.
 *
 * <p>Kept out of {@link Native950SkillProgress} so the shared save class only gains four fields and
 * one appended byte block. Every value is bounds-validated here; an out-of-range entry is dropped
 * rather than accepted, and unknown category ids never reach the task tables.
 */
final class Native950SlayerProgress {
    private Native950SlayerProgress() { }
    static final int MAX_LIST = Native950SlayerAssets.BLOCK_SLOTS;

    /** Distinct, known category ids, at most {@link #MAX_LIST}; anything else is discarded. */
    static int[] validateCategories(int[] ids) {
        if (ids == null) return new int[0];
        if (ids.length > MAX_LIST) throw new IllegalArgumentException("Too many Slayer categories.");
        int[] kept = new int[ids.length];
        int size = 0;
        for (int id : ids) {
            if (id < 1 || id > 65535) throw new IllegalArgumentException("Invalid Slayer category id.");
            if (!Native950SlayerAssets.isCategory(id)) continue;
            boolean duplicate = false;
            for (int i = 0; i < size; i++) if (kept[i] == id) { duplicate = true; break; }
            if (!duplicate) kept[size++] = id;
        }
        int[] result = new int[size];
        System.arraycopy(kept, 0, result, 0, size);
        return result;
    }

    static int validateAmount(int amount) {
        if (amount < 0 || amount > Native950SlayerAssets.MAX_AMOUNT)
            throw new IllegalArgumentException("Invalid Slayer assignment amount.");
        return amount;
    }

    static int[] blocked(Player player) {
        return player == null || !player.isNative950() ? new int[0] : player.getNative950Slayer().blockedIds();
    }
    static int[] preferred(Player player) {
        return player == null || !player.isNative950() ? new int[0] : player.getNative950Slayer().preferredIds();
    }
    static int initialAmount(Player player) {
        return player == null || !player.isNative950() ? 0 : player.getNative950Slayer().initialAmount();
    }
    static boolean extended(Player player) {
        return player != null && player.isNative950() && player.getNative950Slayer().extended();
    }
    static void restore(Player player, int[] blocked, int[] preferred, int initialAmount, boolean extended) {
        if (player == null || !player.isNative950()) return;
        player.getNative950Slayer().restoreLists(blocked, preferred, initialAmount, extended);
    }
}

package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * The small bounded Prayer state the fourth pass needs to save: unclaimed ecto-tokens, the
 * powder of burials expiry, the bone grinder's auto setting, the local cremation unlock and the
 * local Wilderness achievement tier. Held per character in the temporary attribute map, exactly
 * like the Farming plots, and written into Native950SkillProgress version 5.
 *
 * Nothing is ever stranded inside a saved machine: the bone grinder is an atomic production
 * recipe (bone in, bonemeal out), so there is no saved hopper or bin content to lose.
 */
public final class Native950PrayerState {
    /** The Ectofuntus holds 2,555 ecto-tokens, 511 worships worth (wiki "Ectofuntus"). */
    public static final int MAX_TOKENS = 2555;
    /** The powder of burials buff stacks up to one hour (wiki "Powder of burials"). */
    public static final long MAX_POWDER_MILLIS = 3600000L;
    public static final int MAX_WILDERNESS_TIER = 4;
    public static final int FIELDS = 5;
    private static final String KEY = "native950.prayer.state";

    private boolean grinderAuto; // "Settings": grind every held bone of one kind instead of one
    private boolean cremation;   // local cremation unlock (retail: a rare ghost drop)
    private int tokens;          // unclaimed ecto-tokens held by the ghost disciples
    private long powderExpiry;   // epoch millis the powder of burials buff runs out, 0 when inactive
    private int wildernessTier;  // local stand-in for the Wilderness achievement tier, 0..4

    private Native950PrayerState() { }

    private static Native950PrayerState of(Player player) {
        if (player == null) return new Native950PrayerState();
        Object value = player.getTemporaryAttributtes().get(KEY);
        if (value instanceof Native950PrayerState) return (Native950PrayerState) value;
        Native950PrayerState fresh = new Native950PrayerState();
        player.getTemporaryAttributtes().put(KEY, fresh);
        return fresh;
    }

    /** Order matters: flags, tokens, expiry high word, expiry low word, Wilderness tier. */
    public static int[] snapshot(Player player) {
        Native950PrayerState state = of(player);
        long expiry = state.powderExpiry <= System.currentTimeMillis() ? 0 : state.powderExpiry;
        return new int[]{(state.grinderAuto ? 1 : 0) | (state.cremation ? 2 : 0), state.tokens,
                (int) (expiry >>> 32), (int) expiry, state.wildernessTier};
    }

    public static int[] validateSnapshot(int[] values) {
        if (values == null || values.length == 0) return new int[FIELDS];
        if (values.length != FIELDS) throw new IllegalArgumentException("Invalid saved Prayer state.");
        int[] result = values.clone();
        if ((result[0] & ~3) != 0) throw new IllegalArgumentException("Invalid saved Prayer flags.");
        if (result[1] < 0 || result[1] > MAX_TOKENS) throw new IllegalArgumentException("Invalid saved ecto-token count.");
        long expiry = ((long) result[2] << 32) | (result[3] & 0xffffffffL);
        if (expiry < 0 || expiry > System.currentTimeMillis() + MAX_POWDER_MILLIS)
            throw new IllegalArgumentException("Invalid saved powder expiry.");
        if (result[4] < 0 || result[4] > MAX_WILDERNESS_TIER) throw new IllegalArgumentException("Invalid saved Wilderness tier.");
        return result;
    }

    /**
     * The saved block as read back from a profile: made safe rather than fatal, and never wider than
     * the one field that actually went wrong. The powder expiry is the only value whose bound depends
     * on the clock, so a host clock that moves backwards (an NTP correction, a resumed VM) can push a
     * perfectly ordinary save out of range; that field alone is then cleared - the player loses at
     * most the remainder of a thirty-minute buff - and the ecto-tokens, the cremation unlock, the
     * grinder setting and the Wilderness tier survive. Only a block that is still invalid with the
     * timer cleared is genuinely corrupt, and only that one decodes to the all-zero default.
     */
    public static int[] decodeSaved(int[] values) {
        try { return validateSnapshot(values); }
        catch (IllegalArgumentException outOfRange) { /* fall through to the narrower repair below */ }
        if (values != null && values.length == FIELDS) {
            int[] withoutTimer = values.clone();
            withoutTimer[2] = 0; withoutTimer[3] = 0;
            try { return validateSnapshot(withoutTimer); }
            catch (IllegalArgumentException corrupt) { /* the block itself is unusable */ }
        }
        return new int[FIELDS];
    }

    public static void restore(Player player, int[] values) {
        int[] safe = validateSnapshot(values);
        Native950PrayerState state = of(player);
        state.grinderAuto = (safe[0] & 1) != 0; state.cremation = (safe[0] & 2) != 0;
        state.tokens = safe[1];
        state.powderExpiry = ((long) safe[2] << 32) | (safe[3] & 0xffffffffL);
        state.wildernessTier = safe[4];
    }

    public static int wildernessTier(Player player) { return of(player).wildernessTier; }
    public static void setWildernessTier(Player player, int tier) {
        if (tier < 0 || tier > MAX_WILDERNESS_TIER) throw new IllegalArgumentException("Wilderness tier is 0 to 4.");
        of(player).wildernessTier = tier;
    }
    public static boolean grinderAuto(Player player) { return of(player).grinderAuto; }
    public static boolean toggleGrinderAuto(Player player) {
        Native950PrayerState state = of(player);
        state.grinderAuto = !state.grinderAuto; return state.grinderAuto;
    }
    public static boolean cremationUnlocked(Player player) { return of(player).cremation; }
    public static void setCremationUnlocked(Player player, boolean unlocked) { of(player).cremation = unlocked; }

    /** Remaining powder of burials time in milliseconds; zero when the buff is not running. */
    public static long powderRemaining(Player player) {
        long remaining = of(player).powderExpiry - System.currentTimeMillis();
        return remaining > 0 ? Math.min(remaining, MAX_POWDER_MILLIS) : 0;
    }
    public static boolean powderActive(Player player) { return powderRemaining(player) > 0; }
    /** Scattering one powder adds 30 minutes, stacking to at most one hour. */
    public static long addPowder(Player player, long millis) {
        if (millis < 1 || millis > MAX_POWDER_MILLIS) throw new IllegalArgumentException("Invalid powder duration.");
        Native950PrayerState state = of(player);
        long now = System.currentTimeMillis();
        state.powderExpiry = Math.min(Math.max(state.powderExpiry, now) + millis, now + MAX_POWDER_MILLIS);
        return state.powderExpiry - now;
    }

    public static int tokens(Player player) { return of(player).tokens; }
    public static boolean addTokens(Player player, int amount) {
        Native950PrayerState state = of(player);
        if (amount < 0 || state.tokens + amount > MAX_TOKENS) return false;
        state.tokens += amount; return true;
    }
    public static int claimTokens(Player player) {
        Native950PrayerState state = of(player);
        int claimed = state.tokens; state.tokens = 0; return claimed;
    }
}

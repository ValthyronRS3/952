package com.rs.game.player.client;

/**
 * The current RS3 Woodcutting success mechanic, exactly as Module:SkillUtils documents it
 * (https://runescape.wiki/w/Woodcutting#Mechanics). Everything is integer arithmetic in 1/10000
 * units so the result is reproducible:
 *
 * <pre>
 * chop  = tree chance * 10000                 (the chance10000 column of woodcutting-trees-950.tsv)
 * low   = chop + floor(floor(chop/2) * (power - 100) / 100)
 * high  = floor(low * ratio / 10000)
 * roll  = floor(low * (99 - level) / 98) + floor(high * (level - 1) / 98)
 * P     = min(1, (roll + 1) / (256 * 10000))
 * </pre>
 *
 * The level is the visible (boosted) Woodcutting level and is NOT capped at 99: above 99 the first
 * term goes negative, which is why every division must be a true floor (Math.floorDiv) rather than
 * Java's truncating integer division.
 */
public final class Native950WoodcuttingRates {
    /** 256 * 10000: the denominator of the wiki's success probability. */
    public static final int DENOMINATOR = 2560000;
    /** Every tree in the current game uses a four-tick chop attempt. */
    public static final int ATTEMPT_TICKS = 4;

    private Native950WoodcuttingRates() { }

    public static int low(int chance10000, int power) {
        int usable = Math.max(100, power);
        return chance10000 + (int) Math.floorDiv((long) (chance10000 / 2) * (usable - 100), 100L);
    }

    public static int high(int chance10000, int ratio10000, int power) {
        return (int) Math.floorDiv((long) low(chance10000, power) * ratio10000, 10000L);
    }

    /** The interpolated 1/2560000 roll for a visible level; 1..120 is clamped, 0 is treated as 1. */
    public static int roll(int chance10000, int ratio10000, int power, int level) {
        int visible = Math.max(1, Math.min(120, level));
        long low = low(chance10000, power), high = high(chance10000, ratio10000, power);
        long value = Math.floorDiv(low * (99 - visible), 98L) + Math.floorDiv(high * (visible - 1), 98L);
        if (value < 0) value = 0;
        if (value > DENOMINATOR - 1) value = DENOMINATOR - 1;
        return (int) value;
    }

    /**
     * The same roll with the wiki's "Buffs": {@code highMultipliers1000} multiply the high chance one at a time,
     * each followed by a floor (in these 1/10000 units); then the familiar's invisible levels add
     * {@code floor(levels * floor(10 * (high - low) / 98) / 10)} (in the wiki's /256 units) to both chances.
     */
    public static int roll(int chance10000, int ratio10000, int power, int level, int[] highMultipliers1000, int familiarLevels) {
        long low = low(chance10000, power), high = high(chance10000, ratio10000, power);
        if (highMultipliers1000 != null) for (int m : highMultipliers1000) high = Math.floorDiv(high * m, 1000L);
        if (familiarLevels > 0) {
            long spread = Math.floorDiv(10L * (high - low), 98L * 10000L);
            long buff = Math.floorDiv(familiarLevels * spread, 10L) * 10000L;
            low += buff; high += buff;
        }
        int visible = Math.max(1, Math.min(120, level));
        long value = Math.floorDiv(low * (99 - visible), 98L) + Math.floorDiv(high * (visible - 1), 98L);
        if (value < 0) value = 0;
        if (value > DENOMINATOR - 1) value = DENOMINATOR - 1;
        return (int) value;
    }

    /** P(success) for one four-tick attempt, in [0,1]. */
    public static double chance(int chance10000, int ratio10000, int power, int level) {
        return Math.min(1.0, (roll(chance10000, ratio10000, power, level) + 1.0) / DENOMINATOR);
    }

    /** True when the supplied 0..2559999 sample is a success. */
    public static boolean succeeds(int sample, int chance10000, int ratio10000, int power, int level) {
        return sample <= roll(chance10000, ratio10000, power, level);
    }
}

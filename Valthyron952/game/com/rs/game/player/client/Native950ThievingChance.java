package com.rs.game.player.client;

/**
 * The published RS3 Thieving success model (wiki "Thieving" #Core mechanics -> Success chance).
 *
 * <p>A fresh target starts at 75% at the level the target unlocks and gains 1% per level above it,
 * capped at 100%. On top of that most targets carry a flat "level boost" for a fixed number of
 * attempts; once that many attempts have been made on the same target the chance falls by 0.25%
 * per further attempt until the player fails or switches target, which resets the counter.</p>
 *
 * <p>Pure arithmetic only, so it is unit-testable without a cache or a world.</p>
 */
public final class Native950ThievingChance {

    /** Wiki: the base success rate at the level a target unlocks. */
    public static final double BASE_PERCENT = 75.0;
    /** Wiki: the per-attempt decay once the fresh-target boost has been spent. */
    public static final double DECAY_PER_ATTEMPT = 0.25;
    /** Wiki "Thieving" #Thievable chests: a lockpick adds 3%, the master thief's lockpick 7%. */
    public static final double LOCKPICK_PERCENT = 3.0, MASTER_LOCKPICK_PERCENT = 7.0;
    public static final int LOCKPICK = 1523, MASTER_THIEFS_LOCKPICK = 42617;

    private Native950ThievingChance() {
    }

    /**
     * @param level          the player's current Thieving level.
     * @param requirement    the target's level requirement.
     * @param attempts       attempts already made against this exact target since the last reset.
     * @param boostPercent   the target's fresh-target boost.
     * @param boostAttempts  how many attempts keep the full boost.
     * @param itemBonus      additive equipment/relic bonus in percent.
     * @return the success chance in percent, clamped to [0,100].
     */
    public static double percent(int level, int requirement, int attempts, double boostPercent,
                                 int boostAttempts, double itemBonus) {
        double base = Math.min(100.0, BASE_PERCENT + (level - requirement));
        int spent = Math.max(0, attempts - boostAttempts + 1);
        double bonus = boostPercent - DECAY_PER_ATTEMPT * spent;
        double total = base + bonus + itemBonus;
        return total < 0 ? 0 : total > 100 ? 100 : total;
    }

    /** Basis points (0..10000), so a success roll can be an integer comparison. */
    public static int basisPoints(int level, int requirement, int attempts, double boostPercent,
                                  int boostAttempts, double itemBonus) {
        return (int) Math.round(percent(level, requirement, attempts, boostPercent, boostAttempts, itemBonus) * 100.0);
    }

    /**
     * Highest multiple-loot tier the wiki publishes for a target: tier n needs Thieving
     * {@code requirement + 10*(n-1)} and Agility {@code requirement + 10*(n-2)}
     * (wiki "Thieving" #Pickpocketing multiple loot). {@code maxTier} carries the rows the wiki
     * marks N/A, so no tier is invented beyond the published table.
     */
    public static int multiLootTier(int level, int agility, int requirement, int maxTier) {
        int tier = 1;
        for (int n = 2; n <= Math.min(4, maxTier); n++) {
            if (level >= requirement + 10 * (n - 1) && agility >= requirement + 10 * (n - 2)) tier = n;
        }
        return tier;
    }

    /** Thieving level needed for tier n, or 0 when the target publishes no such tier. */
    public static int tierThievingLevel(int requirement, int tier, int maxTier) {
        return tier < 2 || tier > Math.min(4, maxTier) ? 0 : requirement + 10 * (tier - 1);
    }

    /** Agility level needed for tier n, or 0 when the target publishes no such tier. */
    public static int tierAgilityLevel(int requirement, int tier, int maxTier) {
        return tier < 2 || tier > Math.min(4, maxTier) ? 0 : requirement + 10 * (tier - 2);
    }

    /**
     * The engine's generic skilling success function (wiki "Skilling success chance"), used by the
     * actions whose article publishes a {@code low}/{@code high} pair instead of the Thieving
     * pickpocket curve: {@code interpolate = low + floor((high-low)*(level-1)/98)} and
     * {@code chance = 10000 * interpolate / 2550001}. The level input is deliberately not clamped at
     * 99, which is what lets a 120 skill keep improving.
     *
     * @return the chance in basis points (0..10000).
     */
    public static int statRandomBasisPoints(int level, int low, int high) {
        return statRandomBasisPoints(level, low, high, 0.0);
    }

    /**
     * The same function with the wiki's boost rule (wiki "Thieving" #Boost types and stacking:
     * "All of the boosts here are additive to each other, then applied as a single multiplier to the
     * interpolated value from the skilling success chance formula"), so a +5% item multiplies the
     * interpolated value by 1.05 before the 10,000/2,550,001 scaling.
     *
     * @param boostPercent the summed additive boost, in percent (0 for none).
     */
    public static int statRandomBasisPoints(int level, int low, int high, double boostPercent) {
        int interpolated = low + (int) Math.floor((high - low) * (level - 1) / 98.0);
        if (interpolated < 0) interpolated = 0;
        double boosted = interpolated * (1.0 + boostPercent / 100.0);
        long points = Math.round(Math.floor(10000.0 * boosted) * 10000.0 / 2550001.0);
        return points < 0 ? 0 : points > 10000 ? 10000 : (int) points;
    }

    /** Wiki-stated respawn seconds converted to engine ticks (0.6 s per tick). */
    public static int respawnTicks(double seconds) {
        return Math.max(1, (int) Math.round(seconds / 0.6));
    }
}

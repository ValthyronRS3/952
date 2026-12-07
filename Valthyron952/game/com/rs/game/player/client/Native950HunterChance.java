package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11 hunter: the RS3 skilling success function (wiki "Skilling success chance", "stat_random"):
 * interpolate(level) = low + floor((high - low) * (level - 1) / 98); the value is scaled by 10,000, boosts are applied,
 * and it is compared with a random number 0..2,550,000 (a chance out of 2,550,001). The level is not clamped to 99.
 *
 * <p>Used by the techniques whose low/high values the wiki publishes (Rabbit snaring's "Hunter success calculator":
 * retrieving the ferret 192/256, catching a rabbit 56/368, with smoke 57/379). Hunter's worn success boosts
 * ({@link Native950HunterBoosts#successBonus}) are applied as a multiplier, as the page's "Boosts" section describes.
 */
public final class Native950HunterChance {
    private Native950HunterChance() { }

    public static int interpolate(int low, int high, int level) {
        return low + (int) Math.floor((double) (high - low) * (level - 1) / 98.0);
    }

    /** Success threshold out of 2,550,001 for a level and a percentage boost. */
    public static long threshold(int low, int high, int level, int boostPercent) {
        return (long) Math.floor(10000.0 * interpolate(low, high, level) * (1.0 + boostPercent / 100.0));
    }

    /** Probability in [0,1] (for tests/reporting). */
    public static double chance(int low, int high, int level) {
        return Math.min(1.0, threshold(low, high, level, 0) / 2550001.0);
    }

    /** One roll: {@code rolls.applyAsInt(2550001)} is the random number 0..2,550,000. */
    public static boolean roll(Player p, int low, int high, IntUnaryOperator rolls) {
        int level = Native950HunterBoosts.effectiveLevel(p);
        return rolls.applyAsInt(2550001) < threshold(low, high, level, Native950HunterBoosts.successBonus(p));
    }
}

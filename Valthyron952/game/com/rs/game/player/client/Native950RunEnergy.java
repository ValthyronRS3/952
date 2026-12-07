package com.rs.game.player.client;

/**
 * Run-energy rates from the RS3 wiki "Energy" page, replacing the pre-port constants that ignored
 * Agility on the drain side and over-rewarded it on the recovery side.
 *
 * <p>Drain: "A player with 1 Agility will be able to run for about 1:26 before running out of energy,
 * and at level 99 Agility will be able to run for about 2:00". Both endpoints are exact wiki values;
 * the levels between them are interpolated linearly (the page's "1 game tick per level" wording does
 * not reconcile the two endpoints, so the endpoints win). Weight scales the duration by the page's
 * efficiency equation {@code E = 0.92^(W/10)}.</p>
 *
 * <p>Recovery: walking/standing 1:15 at level 1 to 0:55 at level 99, resting 0:35 to 0:15, listening
 * to a musician 0:25 to 0:15, again linear between the published endpoints. "Weight does not have any
 * impact on energy recovery."</p>
 */
public final class Native950RunEnergy {
    private Native950RunEnergy() { }

    /** Game ticks per second; a tick is 600 ms. */
    private static final double TICKS_PER_SECOND = 1000.0 / 600.0;

    /** Running from 100% lasts this many seconds at 0 kg. */
    static final double DRAIN_SECONDS_LEVEL_1 = 86, DRAIN_SECONDS_LEVEL_99 = 120;
    static final double WALK_SECONDS_LEVEL_1 = 75, WALK_SECONDS_LEVEL_99 = 55;
    static final double REST_SECONDS_LEVEL_1 = 35, REST_SECONDS_LEVEL_99 = 15;
    static final double MUSICIAN_SECONDS_LEVEL_1 = 25, MUSICIAN_SECONDS_LEVEL_99 = 15;

    /** Run is re-enabled automatically once energy reaches this percentage. */
    public static final int AUTO_RUN_ENERGY = 40;

    private static double between(int level, double atOne, double atNinetyNine) {
        int l = level < 1 ? 1 : level > 99 ? 99 : level;
        return atOne + (atNinetyNine - atOne) * (l - 1) / 98.0;
    }

    /** Efficiency multiplier on the run duration: heavier players run for less time. */
    public static double weightEfficiency(double weightKg) {
        double w = weightKg < 0 ? 0 : weightKg > 64 ? 64 : weightKg;
        return Math.pow(0.92, w / 10.0);
    }

    /** Percentage points of energy lost per game tick while running. */
    public static double drainPerTick(int agilityLevel, double weightKg) {
        double seconds = between(agilityLevel, DRAIN_SECONDS_LEVEL_1, DRAIN_SECONDS_LEVEL_99) * weightEfficiency(weightKg);
        return 100.0 / (seconds * TICKS_PER_SECOND);
    }

    /** Percentage points of energy regained per game tick while not running. */
    public static double recoverPerTick(int agilityLevel, boolean resting, boolean musician) {
        double seconds = musician ? between(agilityLevel, MUSICIAN_SECONDS_LEVEL_1, MUSICIAN_SECONDS_LEVEL_99)
                : resting ? between(agilityLevel, REST_SECONDS_LEVEL_1, REST_SECONDS_LEVEL_99)
                : between(agilityLevel, WALK_SECONDS_LEVEL_1, WALK_SECONDS_LEVEL_99);
        return 100.0 / (seconds * TICKS_PER_SECOND);
    }

    /** Game ticks a full energy bar lasts; used by the unit tests and the report. */
    public static double runTicks(int agilityLevel, double weightKg) {
        return 100.0 / drainPerTick(agilityLevel, weightKg);
    }

    /** Game ticks to recover from 0% to 100%. */
    public static double recoveryTicks(int agilityLevel, boolean resting, boolean musician) {
        return 100.0 / recoverPerTick(agilityLevel, resting, musician);
    }
}

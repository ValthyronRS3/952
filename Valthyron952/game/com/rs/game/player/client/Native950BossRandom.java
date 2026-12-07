package com.rs.game.player.client;

import java.util.List;
import java.util.SplittableRandom;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

/**
 * BOSSES foundation (C0, complete): the ONLY randomness a boss may use (FOUNDATION 2.2, BOSS-AUTHORING 1).
 *
 * <p>Three kinds: {@link #live()} (the production source, or the acceptance kit's override when one is installed
 * with {@link #overrideForTests}), {@link #scripted(double...)} (a fixed cycle of unit samples: acceptances pin
 * every boss decision with it) and {@link #seeded(long)} (deterministic pseudo-random draws for the statistical
 * JUnit frequency tests, obligation W).
 *
 * <p>Consumption rules (so a scripted cycle is predictable): {@link #unit()}, {@link #chance(double)} and
 * {@link #weighted} consume exactly one sample; {@link #between(int, int)} and {@link #pick(List)} consume one sample
 * unless the range has a single value, in which case they consume nothing; {@link #round()} of a scripted source
 * consumes nothing and answers 1.0 (always round down, the pinned-roll convention of
 * {@code Native950CombatUnits.engine}); live and seeded sources draw a sample for it.
 *
 * <p>This class deliberately draws from {@link SplittableRandom} (one per thread for {@code live}) rather than the
 * JDK's other generators, so the boss source-rules scan can ban every other randomness API in boss files.
 */
final class Native950BossRandom {
    private interface Source { double next(); }

    private static final ThreadLocal<SplittableRandom> THREAD = ThreadLocal.withInitial(SplittableRandom::new);
    private static final Native950BossRandom LIVE = new Native950BossRandom(() -> THREAD.get().nextDouble(), false, "live");
    private static volatile Supplier<Native950BossRandom> override;

    private final Source source;
    private final boolean scripted;
    private final String description;

    private Native950BossRandom(Source source, boolean scripted, String description) {
        this.source = source; this.scripted = scripted; this.description = description;
    }

    /** The production source, or the kit's override when one is installed (and supplies a non-null source). */
    static Native950BossRandom live() {
        Supplier<Native950BossRandom> supplier = override;
        if (supplier != null) {
            Native950BossRandom pinned = supplier.get();
            if (pinned != null) return pinned;
        }
        return LIVE;
    }

    /** A fixed cycle of unit samples, each in [0, 1). */
    static Native950BossRandom scripted(double... units) {
        if (units == null || units.length == 0) throw new IllegalArgumentException("A scripted boss random needs at least one sample");
        final double[] cycle = units.clone();
        for (double u : cycle)
            if (!(u >= 0.0D && u < 1.0D)) throw new IllegalArgumentException("Scripted boss random samples must be in [0,1): " + u);
        final int[] at = {0};
        return new Native950BossRandom(() -> { double u = cycle[at[0]]; at[0] = (at[0] + 1) % cycle.length; return u; }, true,
                "scripted" + java.util.Arrays.toString(cycle));
    }

    /** Deterministic pseudo-random samples (statistical JUnit, obligation W). */
    static Native950BossRandom seeded(long seed) {
        final SplittableRandom random = new SplittableRandom(seed);
        return new Native950BossRandom(random::nextDouble, false, "seeded(" + seed + ")");
    }

    /** Kit seam: every later {@link #live()} answers the supplier's source; {@code null} restores the production source. */
    static void overrideForTests(Supplier<Native950BossRandom> supplier) { override = supplier; }

    /** True while {@link #overrideForTests} holds a supplier. */
    static boolean overridden() { return override != null; }

    /** A uniform sample in [0, 1). */
    double unit() {
        double u = source.next();
        if (!(u >= 0.0D && u < 1.0D)) throw new IllegalStateException("Boss random source produced " + u + " (" + description + ")");
        return u;
    }

    /** A uniform integer in [low, high]; consumes nothing when {@code low == high}. */
    int between(int lowInclusive, int highInclusive) {
        if (highInclusive < lowInclusive) throw new IllegalArgumentException("Empty range " + lowInclusive + ".." + highInclusive);
        if (highInclusive == lowInclusive) return lowInclusive;
        long span = (long) highInclusive - lowInclusive + 1L;
        long offset = (long) Math.floor(unit() * span);
        if (offset >= span) offset = span - 1L;
        return (int) (lowInclusive + offset);
    }

    /** True with probability {@code p}; always consumes one sample. */
    boolean chance(double p) {
        if (Double.isNaN(p)) throw new IllegalArgumentException("Chance is NaN");
        return unit() < p;
    }

    /** A uniformly chosen element. */
    <T> T pick(List<T> list) {
        if (list == null || list.isEmpty()) throw new IllegalArgumentException("Cannot pick from an empty list");
        return list.get(between(0, list.size() - 1));
    }

    /** A weighted choice ({@code attacks.tsv} weights); weights are non-negative with a positive sum. */
    <T> T weighted(List<T> items, double[] weights) {
        if (items == null || weights == null || items.isEmpty() || items.size() != weights.length)
            throw new IllegalArgumentException("Weighted choice needs one weight per item");
        double total = 0.0D;
        for (double w : weights) {
            if (!(w >= 0.0D) || Double.isInfinite(w)) throw new IllegalArgumentException("Invalid weight " + w);
            total += w;
        }
        if (!(total > 0.0D)) throw new IllegalArgumentException("Weights must have a positive sum");
        double target = unit() * total, cumulative = 0.0D;
        int last = -1;
        for (int i = 0; i < weights.length; i++) {
            if (weights[i] <= 0.0D) continue;
            last = i;
            cumulative += weights[i];
            if (target < cumulative) return items.get(i);
        }
        return items.get(last);
    }

    /** The LP -> engine rounding sample of scripted hits ({@code Native950CombatUnits.engine}); 1.0 for scripted sources. */
    double round() { return scripted ? 1.0D : unit(); }

    /** Adapter for the drop tables' roll interface (C/Native950DropTables.java:44-54). */
    Native950DropTables.Rolls dropRolls() {
        final Native950BossRandom self = this;
        return new Native950DropTables.Rolls() {
            public double unit() { return self.unit(); }
            public int between(int low, int high) { return low >= high ? low : self.between(low, high); }
        };
    }

    /** Adapter for {@code Native950Clues}' package overload (C/Native950Clues.java:165): {@code bound -> [0, bound)}. */
    IntUnaryOperator clueRolls() {
        final Native950BossRandom self = this;
        return bound -> bound <= 1 ? 0 : self.between(0, bound - 1);
    }

    boolean isScripted() { return scripted; }

    @Override public String toString() { return "Native950BossRandom[" + description + "]"; }
}

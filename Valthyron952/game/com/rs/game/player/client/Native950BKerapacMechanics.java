package com.rs.game.player.client;

import java.util.ArrayList;
import java.util.List;

/**
 * Kerapac, the bound (BOSSES10, module 146): the pure rules of the fight, kept free of NPCs and sessions so JUnit can pin
 * them. Every number comes from {@code resources/native950/bosses/kerapac/attacks.tsv} (cited rows; APPROXIMATED rows carry
 * an {@code APX-kerapac-*} id) through {@link #A}.
 */
final class Native950BKerapacMechanics {
    static final String KEY = "kerapac";
    static final Native950BossAttacks A = Native950BossAttacks.load(KEY);

    /** One step of the phase 1-3 rotation (Strategies "The attack rotation is the same for the first three phases"). */
    enum Step { AUTO, SHATTER, SLAM, LIGHTNING }

    private Native950BKerapacMechanics() { }

    /** 3 autos, Shatter, 3 autos, Jumping Slam, 3 autos, Lightning Strike, 4 autos, repeat. */
    static List<Step> rotation() {
        List<Step> steps = new ArrayList<Step>();
        for (int i = 0; i < A.constant("autosBeforeShatter"); i++) steps.add(Step.AUTO);
        steps.add(Step.SHATTER);
        for (int i = 0; i < A.constant("autosBeforeSlam"); i++) steps.add(Step.AUTO);
        steps.add(Step.SLAM);
        for (int i = 0; i < A.constant("autosBeforeLightning"); i++) steps.add(Step.AUTO);
        steps.add(Step.LIGHTNING);
        for (int i = 0; i < A.constant("autosAfterLightning"); i++) steps.add(Step.AUTO);
        return steps;
    }

    /** The rotation step at {@code index} (wrapping). */
    static Step step(int index) { List<Step> r = rotation(); return r.get(Math.floorMod(index, r.size())); }

    /** Phase start LP: phases 1-3 at full health, phase 4 at 75,000 (normal) / 200,000 (hard). */
    static int phaseStartLp(int phase, boolean hard) {
        if (phase >= 4) return A.constant(hard ? "phase4LpHard" : "phase4Lp");
        return A.constant(hard ? "phaseStartLpHard" : "phaseStartLp");
    }

    /** Phases 1-3 end when he falls to 50,000; phase 4 ends at 0. */
    static int phaseEndLp(int phase) { return phase >= 4 ? 0 : A.constant("phaseEndLp"); }

    /** LP a player hit may remove before the phase floor (the remainder of the hit is lost - "invincible ... for a few seconds"). */
    static double clampToPhase(int phase, int currentLp, double incoming) {
        int floor = phaseEndLp(phase);
        return Math.max(0D, Math.min(incoming, currentLp - floor));
    }

    /** Lightning walls: one in phase 1, "an additional wall" per phase (2 in phase 2, 3 in phase 3). */
    static int lightningWalls(int phase) { return Math.max(1, Math.min(3, phase)); }

    /** Echoes per special: none in phase 1, one in phase 2, two in phase 3 (Strategies "Time-threads"). */
    static int echoes(int phase) { return Math.max(0, Math.min(2, phase - 1)); }

    // ------------------------------------------------------------------ Kerapac's Fury

    static int furyAfterAuto(int fury) { return Math.min(A.constant("furyMax"), fury + A.constant("furyPerAuto")); }

    /** "Each stack increases damage output by 1%". */
    static int furyDamage(int baseLp, int fury) {
        return (int) Math.round(baseLp * (1D + fury * A.constant("furyDamagePercentPerStack") / 100D));
    }

    /** "breaks through protection prayers by 0.25%" per stack: 200 stacks leave Deflect/Protect at half effectiveness. */
    static double furyPrayer(double basePrayer, int fury) {
        return Math.max(0D, basePrayer * (1D - fury * A.constant("furyPrayerHundredthsPerStack") / 10000D));
    }

    // ------------------------------------------------------------------ Jumping Slam root

    /** Rooted strike LP after {@code previousHits} earlier strikes of the same root ("intensify in strength"). */
    static int rootStrike(int previousHits) {
        int base = A.attack("Rooted strike").maxLifePoints();
        return (int) Math.round(base * (1D + previousHits * A.constant("rootIntensifyPercent") / 100D));
    }

    /** "The first two slams will root Kerapac in place ... Kerapac does not root himself after the third slam." */
    static boolean roots(int slamNumber) { return slamNumber >= 1 && slamNumber <= A.constant("rootedSlams"); }

    // ------------------------------------------------------------------ geometry (plain ints: source or world, same frame)

    /** Chebyshev distance from (x,y) to a size x size footprint whose south-west tile is (fx,fy); 0 inside. */
    static int distance(int x, int y, int fx, int fy, int size) {
        int dx = x < fx ? fx - x : Math.max(0, x - (fx + size - 1));
        int dy = y < fy ? fy - y : Math.max(0, y - (fy + size - 1));
        return Math.max(dx, dy);
    }

    /** "standing directly underneath Kerapac (centre of his 3x3 tiles)". */
    static boolean underCentre(int x, int y, int fx, int fy, int size) { return x == fx + size / 2 && y == fy + size / 2; }

    /** The tear "behind the player": {@code tearDistance} tiles further along the Kerapac-centre to player direction. */
    static int[] tearTile(int px, int py, int cx, int cy) {
        int d = A.constant("tearDistance");
        int dx = Integer.signum(px - cx), dy = Integer.signum(py - cy);
        if (dx == 0 && dy == 0) dy = -1;
        return new int[]{px + dx * d, py + dy * d};
    }

    /** True when (x,y) is within one tile of the straight segment a-b (the rift energy's path toward Kerapac). */
    static boolean nearSegment(int x, int y, int ax, int ay, int bx, int by) {
        int steps = Math.max(Math.abs(bx - ax), Math.abs(by - ay));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0D : (double) i / steps;
            int sx = (int) Math.round(ax + (bx - ax) * t), sy = (int) Math.round(ay + (by - ay) * t);
            if (Math.max(Math.abs(x - sx), Math.abs(y - sy)) <= 1) return true;
        }
        return false;
    }

    /**
     * A lightning wall entering from {@code side} (0 north, 1 east, 2 south, 3 west) of the box minX..maxX x minY..maxY,
     * {@code advanced} ticks after it appeared: true when (x,y) is inside the band.
     */
    static boolean inWall(int side, int advanced, int x, int y, int minX, int minY, int maxX, int maxY) {
        int width = A.constant("lightningWidth");
        if (x < minX || x > maxX || y < minY || y > maxY) return false;
        int front;
        switch (side) {
            case 0: front = maxY - advanced; return y <= front + width - 1 && y >= front;
            case 1: front = maxX - advanced; return x <= front + width - 1 && x >= front;
            case 2: front = minY + advanced; return y >= front - width + 1 && y <= front;
            default: front = minX + advanced; return x >= front - width + 1 && x <= front;
        }
    }

    /** Ticks a wall needs to cross the box. */
    static int wallTicks(int side, int minX, int minY, int maxX, int maxY) {
        int span = side == 0 || side == 2 ? maxY - minY : maxX - minX;
        return (span + A.constant("lightningWidth")) * A.constant("lightningStepTicks");
    }

    // ------------------------------------------------------------------ Time threads (echo replay)

    /**
     * The slams an echo repeats: "the echoes will follow his previous phase's pattern until they strike a position in which he
     * was kept in place or all three slams were performed" and "If Kerapac is not moved at all ... for the first slam, no echoes
     * will appear". {@code landings} are the recorded south-west landing tiles; {@code start} is his tile before the first slam.
     */
    static List<int[]> echoSlams(int[] start, List<int[]> landings) {
        List<int[]> out = new ArrayList<int[]>();
        int[] previous = start;
        for (int[] landing : landings) {
            if (previous != null && previous[0] == landing[0] && previous[1] == landing[1]) break;
            out.add(landing.clone());
            previous = landing;
        }
        return out;
    }

    // ------------------------------------------------------------------ rewards

    /**
     * Which participant receives each of the three piles: "In solo encounters, the player receives all three drops. In duo
     * encounters, the leftover drop is awarded to the top damaging player. In trio encounters, every player gets their own
     * drop." {@code rankedCount} participants ordered by damage (index 0 = top damager).
     */
    static int[] pileOwners(int rankedCount) {
        int piles = 3;
        int[] owners = new int[piles];
        for (int i = 0; i < piles; i++) owners[i] = rankedCount <= 0 ? -1 : i < rankedCount ? i : 0;
        return owners;
    }

    /**
     * Hard-mode staff piece: "If the player has never had a staff component drop before or has equal numbers of each piece on
     * their drop log, a random component of the three ... is dropped; the drop will be the next piece missing in the sequence
     * of shaft, gem, symbol." {@code counts} = drop-log counts of shaft, gem, symbol; {@code randomIndex} used when all equal.
     */
    static int staffPiece(int[] counts, int randomIndex) {
        int min = Math.min(counts[0], Math.min(counts[1], counts[2]));
        if (counts[0] == counts[1] && counts[1] == counts[2]) return randomIndex;
        for (int i = 0; i < 3; i++) if (counts[i] == min) return i;
        return randomIndex;
    }

    /** Boss pets threshold rule: (1 + min(floor(K / threshold), 9)) / D. */
    static double petChance(int kills, int denominator, int threshold) {
        return (1D + Math.min(kills / Math.max(1, threshold), 9)) / denominator;
    }

    /** Effigy: 1/256, "decreased for every effigy owned, up to four effigies" (Template:DropsLineEffigy: roll*100/(100-20n)). */
    static double effigyChance(int owned, int roll) {
        if (owned >= 5) return 0D;
        return (100D - 20D * owned) / (roll * 100D);
    }
}

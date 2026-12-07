package com.rs.game.player.client;

/**
 * Pure Agility failure mathematics.
 *
 * <p>{@link #chartSuccess} is the RS3 skilling success chart (Module:Skilling success chart):
 * {@code chance = (floor(low*(99-level)/98) + floor(high*(level-1)/98)) / 255}. The wiki publishes
 * explicit low/high pairs only for the Anachronia island course (200/240) and Bandos's Throne Room
 * (225/255); for every other failable course it states only a "cannot fail from level N" threshold,
 * so {@link #rampSuccess} is used there - a linear ramp from {@link #BASE_SUCCESS} at the course's
 * own level requirement to a certainty at the published no-fail level. That ramp is a local
 * approximation and is recorded as such in reports/agility.md.</p>
 *
 * <p>Damage formulas are the ones printed on Wilderness Agility Course/Obstacles and
 * Anachronia Agility Course.</p>
 */
public final class Native950AgilityFailure {
    private Native950AgilityFailure() { }

    /** Success probability at a course's own level requirement for courses without a published chart. */
    public static final double BASE_SUCCESS = 0.75;

    public static final int NONE = 0;          // obstacle cannot be failed
    public static final int RETRY_PIT = 1;     // fail: damage floor(lp/7.75)+8 (skulled floor(lp*0.15)+10), redo the obstacle
    public static final int RETRY_STONES = 2;  // fail: damage floor(lp/5.8125)+8 (skulled floor(lp*0.2)+10), redo the obstacle
    public static final int RETRY_SAFE = 3;    // fail: no damage, redo the obstacle (Burthorpe log beam / low wall)
    public static final int PASS_PERCENT5 = 4; // fail: 5% of current life points, obstacle still passed (Anachronia)
    public static final int PASS_NOLAP = 5;    // fail: obstacle still passed but the lap earns no bonus (advanced Gnome signpost)
    public static final int PASS_ONE_XP = 6;   // fail: obstacle still passed for 1 XP and a lap-bonus stack (Het's Oasis)
    /** SKILLS11 agility: fail: obstacle still passed for a reduced reward (Werewolf deathslide 180/160/140). */
    public static final int PASS_REDUCED = 7;
    /** SKILLS11 agility: fail: course-specific fall (Ape Atoll waterfall, Agility Pyramid levels; Native950AgilitySkills11). */
    public static final int FALL = 8;

    public static int mode(String name) {
        if (name == null) return NONE;
        if (name.equals("RETRY_PIT")) return RETRY_PIT;
        if (name.equals("RETRY_STONES")) return RETRY_STONES;
        if (name.equals("RETRY_SAFE")) return RETRY_SAFE;
        if (name.equals("PASS_PERCENT5")) return PASS_PERCENT5;
        if (name.equals("PASS_NOLAP")) return PASS_NOLAP;
        if (name.equals("PASS_ONE_XP")) return PASS_ONE_XP;
        if (name.equals("PASS_REDUCED")) return PASS_REDUCED;
        if (name.equals("FALL")) return FALL;
        return NONE;
    }

    /** True when the obstacle is traversed anyway and only the reward/health changes. */
    public static boolean passesAnyway(int mode) { return mode == PASS_PERCENT5 || mode == PASS_NOLAP || mode == PASS_ONE_XP || mode == PASS_REDUCED; }

    /** RS3 skilling success chart. Levels are clamped to 1..99 exactly as the chart is defined. */
    public static double chartSuccess(int level, int low, int high) {
        int l = level < 1 ? 1 : level > 99 ? 99 : level;
        return ((int) Math.floor(low * (99.0 - l) / 98.0) + (int) Math.floor(high * (l - 1.0) / 98.0)) / 255.0;
    }

    /**
     * Linear ramp used where the wiki publishes only a no-fail level. Below {@code required} the
     * obstacle is unreachable anyway, at {@code required} the success chance is {@link #BASE_SUCCESS}
     * and from {@code noFail} upwards it is certain.
     */
    public static double rampSuccess(int level, int required, int noFail) {
        if (noFail <= required || level >= noFail) return 1;
        if (level <= required) return BASE_SUCCESS;
        return BASE_SUCCESS + (1 - BASE_SUCCESS) * (level - required) / (double) (noFail - required);
    }

    /** Damage for a failed obstacle; never reduces a player below one life point (the caller clamps). */
    public static int damage(int mode, int lifePoints, boolean skulled) {
        if (lifePoints <= 0) return 0;
        switch (mode) {
            case RETRY_PIT: return skulled ? (int) Math.floor(lifePoints * 0.15) + 10 : (int) Math.floor(lifePoints / 7.75) + 8;
            case RETRY_STONES: return skulled ? (int) Math.floor(lifePoints * 0.2) + 10 : (int) Math.floor(lifePoints / 5.8125) + 8;
            case PASS_PERCENT5: return (int) Math.floor(lifePoints * 0.05);
            // Werewolf deathslide: "a fall can cause over 300 life points". APPROX (wiki silent on the formula): 30% of current.
            case PASS_REDUCED: return (int) Math.floor(lifePoints * 0.3);
            default: return 0;
        }
    }
}

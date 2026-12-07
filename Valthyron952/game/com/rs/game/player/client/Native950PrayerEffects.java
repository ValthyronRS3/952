package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Rapid Restore (normal prayer 7, catalogue row 9; SKILLS11 prayer pass). RS3 wiki "Rapid Restore" (fetched
 * 28 Sep 2026): "2x restore rate for all skills except Constitution, Prayer and Summoning"; "The downside to
 * this prayer is that it restores boosted stats at a 2x rate as well."
 *
 * <p>The world's once-a-minute stat task ({@code World.addRestoreSkillsTask}) used to double only the
 * recovery of DRAINED stats, left boosted stats decaying at 1x under the prayer, and doubled Prayer and
 * Constitution too. For a native player these two step counts replace that: boosted stats fall two levels a
 * minute and drained stats recover two (plus the resting step the task already adds), except Prayer and
 * Constitution, which the prayer never touches. Summoning and Invention are skipped by the task itself.
 * Legacy players keep the task's original arithmetic exactly (decay 1, restore as passed in).
 */
public final class Native950PrayerEffects {
    /** Engine normal-prayer number of Rapid Restore. */
    public static final int RAPID_RESTORE = 7;

    private Native950PrayerEffects() { }

    static boolean rapidRestore(Player player) {
        return player != null && player.isNative950() && player.getPrayer() != null && !player.getPrayer().isAncientCurses()
                && player.getPrayer().getPrayerpoints() > 0 && player.getPrayer().usingPrayer(0, RAPID_RESTORE);
    }

    /** Skills whose restore rate Rapid Restore changes. */
    public static boolean affected(int skill) {
        return skill != Skills.HITPOINTS && skill != Skills.PRAYER && skill != Skills.SUMMONING;
    }

    /**
     * Recovery steps this minute for a drained stat. {@code taskSteps} is what the world task computed (1,
     * +1 for Rapid Restore, +1 resting); a native Prayer or Constitution stat loses the Rapid Restore step.
     */
    public static int restoreSteps(Player player, int skill, int taskSteps) {
        if (player == null || !player.isNative950()) return taskSteps;
        boolean onBook = player.getPrayer() != null && player.getPrayer().usingPrayer(0, RAPID_RESTORE);
        return onBook && !affected(skill) ? Math.max(1, taskSteps - 1) : taskSteps;
    }

    /**
     * Prayer cape "Boost" (RS3 wiki "Prayer points": "The prayer cape's special ability will raise maximum prayer
     * points from 990 to 1000"; "Prayer cape": "The 'operate cape' boost will have no effect if the player's prayer
     * is not full when activated"). Called after the cape has raised the Prayer level by one.
     */
    public static boolean capeBoost(Player player, int baseLevel) {
        if (player == null || player.getPrayer() == null) return false;
        int points = player.getPrayer().getPrayerpoints();
        if (points < baseLevel * 10) return false;
        player.getPrayer().setPrayerpoints(Math.max(points, (baseLevel + 1) * 10));
        player.getPrayer().refreshPrayerPoints();
        return true;
    }

    /** Decay steps this minute for a boosted stat: 2 under Rapid Restore for an affected native stat, else 1. */
    public static int decaySteps(Player player, int skill) {
        return rapidRestore(player) && affected(skill) ? 2 : 1;
    }
}

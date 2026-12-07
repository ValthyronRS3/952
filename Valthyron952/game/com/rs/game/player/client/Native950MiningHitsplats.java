package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.player.Player;

/**
 * SKILLS15 mining: the retail Mining hitsplats. RS3 shows a critical swing and a rockertunity swing as hitsplats on the
 * miner, not as chat lines (wiki Mining "Critical swing": "A popup occurs whenever a critical swing is hit"; wiki
 * Settings, Patch Notes 21 January 2019: "Players now have the option to turn off Mining hitsplats for Critical
 * Swings and Rockertunities").
 *
 * <p>CACHE-PROVEN ids (config archive 2/46, English rows; 240-242 / 244-246 are the PT/FR/DE copies):
 * hitmark 243 text "Critical swing!", hitmark 239 text "x%1 damage!" (%1 = the rockertunity multiplier). Both use the
 * skilling sprites 23378/23379/23380 and font 269, like Archaeology's 287 "x%1 precision!". The toggle is the Settings >
 * Skills &amp; XP > Mining row "Mining hitsplats" (struct 4124, varbit 27189, inverted: 0 = shown).</p>
 */
public final class Native950MiningHitsplats {
    public static final int CRITICAL_SWING = 243, ROCKERTUNITY = 239;
    /** Settings > Skills &amp; XP > Mining > "Mining hitsplats" (wiki: "Display the critical and multiplier hitsplats when mining"). */
    public static final int SETTING = 4124;

    private Native950MiningHitsplats() { }

    /** The hitmark type for one of the two Mining display kinds (all viewers see the same mark). */
    static int type(Native950BossHitDisplay.Kind kind) {
        return kind == Native950BossHitDisplay.Kind.MINING_ROCKERTUNITY ? ROCKERTUNITY : CRITICAL_SWING;
    }

    public static boolean shown(Player player) {
        return player != null && Native950GameSettings.enabled(player, SETTING);
    }

    /** "Critical swing!" on the miner. Returns whether a hitsplat was queued. */
    public static boolean critical(Player player) {
        return queue(player, Native950BossHitDisplay.Kind.MINING_CRITICAL, 0);
    }

    /** "x4 damage!" (x4..x8) on the miner. Returns whether a hitsplat was queued. */
    public static boolean rockertunity(Player player, int multiplier) {
        return multiplier > 0 && queue(player, Native950BossHitDisplay.Kind.MINING_ROCKERTUNITY, multiplier);
    }

    private static boolean queue(Player player, Native950BossHitDisplay.Kind kind, int value) {
        if (player == null || !player.isNative950() || !shown(player) || player.getNextHits() == null) return false;
        // Display only: the hit joins this tick's update list and never passes through applyHit/life points.
        Hit hit = new Hit(player, value, Hit.HitLook.REGULAR_DAMAGE, 0);
        Native950BossHitDisplay.mark(hit, kind);
        player.getNextHits().add(hit);
        return true;
    }
}

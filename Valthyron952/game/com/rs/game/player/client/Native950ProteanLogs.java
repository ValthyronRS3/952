package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Protean logs (item 34528; wiki: <i>Protean logs</i>, 26 Sep 2026): Firemaking experience by level band, burn time 6
 * minutes, a 66-minute bonfire life-point boost, 8 ticks per log on a bonfire.
 *
 * <p>The "Line Firemaking" column of the page's experience table is complete for members and is used verbatim for
 * a log lit on the ground. The "Bonfire" column is marked incomplete; the members values used are the published
 * ones (60-74: 455, 75-81: 542.5, 82-99: 787.5) plus the F2P column where the F2P and members line values are
 * identical (1-14: 70, 30-34: 183.7, 45-49: 305). Stated approximations: 15-29 uses 148.6, the portable-brazier
 * value 170 divided by the brazier's 1.144 (the same ratio every published pair shows, e.g. 520.5 / 455); 35-44 and
 * 50-59 use the previous published band; levels 100-110 use the 82-99 row because the table stops at 99. The
 * page's automation of "up to 60 protean logs at a time" is not modelled: each Light is one log, lit on the
 * ground like any other log.
 */
public final class Native950ProteanLogs {
    public static final int ITEM = 34528, UNSTABLE_ITEM = 56649, FIRE = 96599, UNSTABLE_FIRE = 128811, BONFIRE_TICKS = 8, BOOST_MINUTES = 66;
    private static final int[] BANDS = {1, 15, 30, 35, 42, 45, 50, 58, 60, 75, 82};
    private static final double[] LINE = {70.0, 105.0, 157.4, 183.6, 218.6, 236.2, 275.6, 338.6, 354.2, 531.6, 760.0};
    private static final double[] BONFIRE = {70.0, 148.6, 183.7, 183.7, 183.7, 305.0, 305.0, 305.0, 455.0, 542.5, 787.5};

    private Native950ProteanLogs() { }

    public static boolean available() {
        return Native950FiremakingCatalog.pinned("item", ITEM) && Native950FiremakingCatalog.pinned("object", FIRE);
    }
    public static boolean protean(com.rs.game.player.actions.firemaking.defs.Log log) { return log!=null&&protean(log.getLogId()); }
    public static boolean protean(int id) { return id==ITEM||id==UNSTABLE_ITEM; }
    public static boolean available(com.rs.game.player.actions.firemaking.defs.Log log) {
        return protean(log)&&Native950FiremakingCatalog.pinned("item",log.getLogId())&&Native950FiremakingCatalog.pinned("object",log.getFireId());
    }
    /** Wiki's general unstable +10% rule; its sparse Firemaking table remains incomplete. */
    public static double unstable(double base) { return Math.floor(base*11+1e-7)/10; }
    public static double lineExperience(Player p,com.rs.game.player.actions.firemaking.defs.Log log) { return log.getLogId()==UNSTABLE_ITEM?unstable(lineExperience(p)):lineExperience(p); }
    public static double bonfireExperience(Player p,com.rs.game.player.actions.firemaking.defs.Log log) { return log.getLogId()==UNSTABLE_ITEM?unstable(bonfireExperience(p)):bonfireExperience(p); }
    private static int band(int level) {
        int band = 0;
        for (int i = 0; i < BANDS.length; i++) if (level >= BANDS[i]) band = i;
        return band;
    }
    public static double lineExperience(int level) { return LINE[band(level)]; }
    public static double bonfireExperience(int level) { return BONFIRE[band(level)]; }
    public static double lineExperience(Player p) { return lineExperience(level(p)); }
    public static double bonfireExperience(Player p) { return bonfireExperience(level(p)); }
    private static int level(Player p) { return p == null ? 1 : p.getSkills().getLevelForXp(Skills.FIREMAKING); }
}

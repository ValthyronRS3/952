package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * BOSSES foundation (C0 skeleton; the gwd1-dungeon wave-3 pre-step fills; API fixed now, FOUNDATION 2.26): GWD1 faction
 * kill count, the boss chamber refusal and 40-KC deduction ("Entering the boss chamber or starting an instance deducts
 * 40 KC", wiki), and Zaros (Ancient Prison) access. The system module {@code Native950BSysGwd1Dungeon} is separate.
 *
 * <p><b>C0 behaviour.</b> Every entry throws "gwd1-dungeon not landed".
 */
final class Native950BossGwd1 {
    enum Faction { ARMADYL, BANDOS, SARADOMIN, ZAMORAK, ZAROS }

    private Native950BossGwd1() { }
    private static IllegalStateException notLanded() { return new IllegalStateException("gwd1-dungeon not landed"); }

    static int killcount(Player p, Faction f) { throw notLanded(); }
    static String chamberRefusal(Player p, Faction f) { throw notLanded(); }
    static boolean consumeChamberEntry(Player p, Faction f) { throw notLanded(); }
    /** KC or ceremonial robes (Ancient Prison). */
    static boolean zarosAccess(Player p) { throw notLanded(); }
}

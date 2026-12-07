package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * BOSSES foundation (C0 skeleton; the heart-of-gielinor wave-5 pre-step fills; API fixed now, FOUNDATION 2.26): the
 * Heart of Gielinor (GWD2) - ancient sigil, faction reputation and kill count, barrier refusals. The system module
 * {@code Native950BSysHeartOfGielinor} is separate.
 *
 * <p><b>C0 behaviour.</b> Every entry throws "heart-of-gielinor not landed".
 */
final class Native950BossHeart {
    enum Faction { ARMADYL, BANDOS, SARADOMIN, ZAMORAK }

    private Native950BossHeart() { }
    private static IllegalStateException notLanded() { return new IllegalStateException("heart-of-gielinor not landed"); }

    static boolean hasAncientSigil(Player p) { throw notLanded(); }
    static int reputation(Player p, Faction f) { throw notLanded(); }
    static int killcount(Player p, Faction f) { throw notLanded(); }
    static String barrierRefusal(Player p, Faction f) { throw notLanded(); }
}

package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * Anachronia league tasks whose action already exists.
 *
 * <p>An id belongs in {@link #hooked} only when the action that finishes it is in this class.
 * {@code ;;nxt leagues status} reads that list for the area you are standing in.
 */
public final class Native950LeaguesAnachronia {
    /** Helping Laniakea (miniquest), catalogue key 298. The league row is achievement 251, varbit 59002, 10 points. */
    private static final int HELPING_LANIAKEA = 251, QUEST = 298;
    /** Raksha, the Shadow Colossus, catalogue key 304. The league row is achievement 3250, varbit 59003, 10 points. */
    private static final int RAKSHA = 3250, RAKSHA_QUEST = 304;
    /** Setting The Foundation. The league row is achievement 1846, varbit 58998, 10 points. */
    private static final int FOUNDATION = 1846;

    private Native950LeaguesAnachronia() { }

    /** True when a gameplay action completes this league task. */
    static boolean hooked(int achievement) { return achievement == HELPING_LANIAKEA || achievement == RAKSHA || achievement == FOUNDATION; }

    /** Helping Laniakea when the miniquest is actually complete, and Raksha when that quest is. */
    static void quest(Player player, int key) {
        if (key == QUEST) finish(player, HELPING_LANIAKEA);
        else if (key == RAKSHA_QUEST) finish(player, RAKSHA);
    }

    /** Setting The Foundation, when the base camp Town Hall has actually been built. */
    static void foundation(Player player) { finish(player, FOUNDATION); }

    private static void finish(Player player, int achievement) {
        if (!Native950Leagues.enabled() || player == null) return;
        if (Native950Leagues.claimAchievement(player, achievement)) Native950Leagues.recount(player);
    }
}

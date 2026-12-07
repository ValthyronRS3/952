package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * Misthalin league auto-completions that unlock Dig Site content without walking those quests.
 *
 * <p>Wiki Equilibrium League / Misthalin automatically completed quests: The Dig Site and
 * The Temple at Senntisten complete when Misthalin is available (a starter region here). Dig Site
 * is native; Temple at Senntisten is marked complete via its catalogue row until that quest lands.
 */
public final class Native950LeaguesMisthalin {
    /** Catalogue key 157, definition 333; varbit 11105 {started=10, completed=90}. */
    static final int TEMPLE_AT_SENNTISTEN = 157, TEMPLE_VARBIT = 11105, TEMPLE_COMPLETE = 90;

    private Native950LeaguesMisthalin() { }

    /** Called from {@link Native950Leagues#prepare} while Misthalin is open. */
    static void prepare(Player player) {
        if (!Native950Leagues.enabled() || player == null) return;
        Native950QTheDigSite.completeForLeague(player);
        completeTempleAtSenntisten(player);
    }

    /**
     * Quiet league auto-complete for The Temple at Senntisten (Ancient Curses gate, altar use).
     * No module yet: a saved completed row is enough for {@link Native950QuestRegistry#status} and varbit 11105.
     */
    static void completeTempleAtSenntisten(Player player) {
        if (!Native950Leagues.enabled() || player == null) return;
        if (Native950QuestRegistry.status(player, TEMPLE_AT_SENNTISTEN) == 2) return;
        Native950QuestProgress.set(player, TEMPLE_AT_SENNTISTEN, TEMPLE_COMPLETE, 0);
        Native950QuestBase.writeBit(player, TEMPLE_VARBIT, TEMPLE_COMPLETE);
        Native950QuestCatalog.Quest def = Native950QuestCatalog.get(TEMPLE_AT_SENNTISTEN);
        if (def != null) Native950QuestRegistry.sendState(player, def);
    }
}

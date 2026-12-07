package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * Sanctum of Rebirth normal-mode death rules for Nakatra's encounter (wiki "Sanctum of Rebirth" rev 37184986):
 * "the player is revived on the spot as long as they have Divine Protection stacks remaining and temporarily cannot
 * receive damage, though they will deal 75% less damage for a short duration due to Resurrection Sickness. Each revive
 * consumes a Divine Protection stack, and each attempt at each of the bosses starts with three stacks; the fourth death
 * (or the instant kill from the Avatar of Amascut in Nakatra's fight) will result in Icthlarin bringing the player back
 * to safety outside the dungeon." Hard mode "follows normal death rules".
 *
 * <p>{@link #revive} is called from the one lethal policy point ({@code Native950MeleeCombat.playerDied}, marked
 * {@code BOSSES10 nakatra}) before any death is committed.
 */
final class Native950BNakatraDeath {
    private Native950BNakatraDeath() { }

    /** True when the player was revived on the spot (a Divine Protection stack was consumed). */
    static boolean revive(Player p) {
        if (p == null || !p.isNative950() || !p.isDead()) return false;
        Native950BNakatraFight fight = Native950BNakatra.fightOf(p);
        return fight != null && fight.divineRevive(p);
    }

    /** Non-null = the normal-mode safe death (Icthlarin's rescue); the message the ledger shows. */
    static String safeDeath(Player p) {
        Native950BNakatraFight fight = Native950BNakatra.sessionFight(p);
        return fight != null && !fight.hard ? Native950BNakatraFight.RESCUE_MESSAGE : null;
    }
}

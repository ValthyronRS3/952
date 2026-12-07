package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/** Boss death defaults, after owner-first module answers. Ordinary players keep the ordinary policy. */
final class Native950BossDeath {
    // APPROXIMATED wording approved by DECISIONS addendum 3; safe-death policy follows wiki Instance.
    static final String PRACTICE_SAFE = "Your items have been kept in practice mode.";
    private Native950BossDeath() { }
    static WorldTile graveTile(Player p) { return Native950BossInstances.graveTile(p); }
    static WorldTile respawnTile(Player p) {
        return Native950BossInstances.of(p) == null ? null : Native950Death.hub(p);
    }
    static String safeDeath(Player p) {
        Native950BossInstances.Session session = Native950BossInstances.of(p);
        if (session != null && session.settings().practice) return PRACTICE_SAFE;
        Native950BossBattle battle = Native950BossBattle.ofMember(p);
        return battle != null && battle.practice() && (battle.arena() == null || battle.arena().contains(p)) ? PRACTICE_SAFE : null;
    }
    static String teleportRefusal(Player p) { return Native950BossStatus.teleportRefusal(p); }
}
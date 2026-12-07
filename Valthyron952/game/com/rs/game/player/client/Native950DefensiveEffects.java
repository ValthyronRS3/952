package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.player.Player;

/**
 * Defensive effects on a native player who is being hit.
 *
 * <p>Native combat writes life points directly ({@code Native950MeleeCombat.damage} calls
 * {@code setHitpoints}); it never passes through {@code Player.applyHit}, so every legacy defensive
 * block there is dead for a native player. This class is the one explicit seam: {@code damage()} calls
 * {@link #beforePlayerDamage} once per hit on a player target, after the hit has been clamped to the
 * target's life points and immediately before it is subtracted.
 *
 * <p>Today it carries the portents of restoration ({@link Native950Portents}). The Defence cape's
 * sign-of-life perk is a death-boundary effect and lives with the other life items in
 * {@link Native950LifeSigns#revive}, on the same tag-16 cooldown.
 */
public final class Native950DefensiveEffects {
    private Native950DefensiveEffects() { }

    /**
     * @param damage the engine damage {@code damage()} is about to subtract (already clamped)
     * @return the engine damage to subtract (unchanged: the hit splat keeps the full hit)
     */
    public static int beforePlayerDamage(Entity source, Player target, int damage) {
        if (target == null || damage <= 0) return Math.max(0, damage);
        int hp = target.getHitpoints();
        int landed = Math.min(damage, Math.max(0, hp));
        // A portent heals AFTER the hit ("when a player's life points drop below 50%"). Adding the heal
        // before the caller subtracts the hit gives exactly min(max, hp - hit + heal): the portent
        // clamps its heal to the room left below the maximum once the hit has landed.
        int healed;
        try { healed = Native950Portents.afterHit(target, hp - landed, landed); if (healed == 0) healed = Native950DivinationPortents.afterHit(target, hp - landed, landed); } // SKILLS11 divination: portents of degradation
        catch (IllegalStateException unverified) { healed = 0; } // never let a failed cache check break a combat tick
        if (healed > 0) target.setHitpoints(hp + healed);
        return landed;
    }
}

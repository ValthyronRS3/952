package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * BOSSES foundation (C0, complete interface): the script of one fighting boss NPC (FOUNDATION 1.1, 2.3). It is attached
 * to that NPC's Fighter by the combat owner ({@code Native950BossBattle.spawn/adopt}) and run through the
 * {@link Native950BossFight} facade, its only handle on combat. The combat-seam stream invokes the callbacks at the
 * positions of FOUNDATION 2.3 (the table "Where each callback runs") and 1.3 (tick order); every callback is isolated
 * (a throw skips that callback for the tick, is counted in {@code Native950BossHooks.failures()}, and three consecutive
 * failures abort the battle; it never reaches {@code failEncounter}).
 */
interface Native950BossEncounter {
    /** RS3 PvM is multicombat (wiki "Multicombat area"). */
    default boolean multi() { return true; }
    /** Authored stationary aquatic/lava actor only; requires a live owning battle and bounded arena. */
    default boolean allowsBlockedHome() { return false; }
    default void attached(Native950BossFight f) { }
    /** null = LEASH 16 from home. */
    default Native950BossAreas.Area arena(Native950BossFight f) { return f.battle() == null ? null : f.battle().arena(); }
    default boolean aggressive(Native950BossFight f) { return f.profile().aggressive; }
    /** true: tick/move even while the battle is idle (FOUNDATION 1.3). */
    default boolean wantsIdleTicks(Native950BossFight f) { return false; }
    default Player selectTarget(Native950BossFight f, java.util.List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        return current != null ? current : f.nearest(eligible); }
    /** false = provoke immunity (Vorago phase 5). */
    default boolean provokable(Native950BossFight f, Player p) { return true; }
    /** An Attack click; non-null refuses with that text. */
    default String attackRequested(Native950BossFight f, Player p) { return null; }
    /** A validated ground/Attack click may struggle out of a scripted restraint; null NPC means ground. */
    default boolean escapeClick(Native950BossFight f, Player p, com.rs.game.npc.NPC clicked) { return false; }
    /** A temporary scripted player form may replace auto attacks; true consumes this player combat step. */
    default boolean playerCombatStep(Native950BossFight f, Player p) { return false; }
    /** -1 retains equipment reach; a nonnegative value uses projectile line of sight. */
    default int playerAttackRange(Native950BossFight f, Player p) { return -1; }
    /** Every tick (step 3); true = the script moved/held the NPC, no engine follow. */
    default boolean move(Native950BossFight f) { return false; }
    /** Every tick (step 6c); true lets the profile swing run at 6(d). */
    default boolean tick(Native950BossFight f) { return true; }
    /** Adjust / absorb / redirect (R7 for hits). */
    default void incoming(Native950BossFight f, Native950BossFight.Incoming hit) { }
    /** 0 = die; N >= 1 = survive at N LP. */
    default int lethal(Native950BossFight f, Native950BossFight.Incoming hit) { return 0; }
    default void died(Native950BossFight f, Player credited) { }
    /** ENGINE or MODULE respawn completed. */
    default void respawned(Native950BossFight f) { }
    /** From H27, both lethal paths. */
    default void playerDied(Native950BossFight f, Player p) { }
    /** A successful life-saving revival; engagement remains active. */
    default void playerRevived(Native950BossFight f, Player p) { }
    default void left(Native950BossFight f, Player p, Native950BossFight.Leave why) { }
    /** No engagement and no roster member left. */
    default void reset(Native950BossFight f) { }
    /** A new stun or bind was accepted, never repeated while that status is still active. */
    default void statusApplied(Native950BossFight f, Player source, Native950BossFight.StatusKind kind, int ticks) { }
    /** A player stun/bind on an immune NPC. */
    default void statusResisted(Native950BossFight f, Player source, Native950BossFight.StatusKind kind) { }
    /** Ability-layer event (player-effects), e.g. Freedom. */
    default void playerAbility(Native950BossFight f, Player p, String abilityName) { }
    default String attackRefusal(Native950BossFight f, Player p) { return null; }
}

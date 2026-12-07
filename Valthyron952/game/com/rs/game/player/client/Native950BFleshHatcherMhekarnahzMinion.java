package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.List;

/**
 * A warped flesh sac (32510) of one player's minion phase: it does not attack; after the blue bar ("approximately 10
 * seconds", const sacTimerTicks) it "will turn into a Warped Seeker and will begin attacking with magic" (Strategies
 * revid 37088392). "The health of the Warped Seeker is proportional to the health that the warped flesh sac had when
 * transforming" (Warped Seeker revid 37143093): the sac's percentage is carried onto the seeker's 6,500 LP.
 */
final class Native950BFleshHatcherMhekarnahzMinion implements Native950BossEncounter {
    static final String SEEKER_ATTACK = "Warped Seeker magic";
    final Native950BFleshHatcherMhekarnahzEncounter parent;
    Native950BossFight fight;
    long transformAt;
    boolean seeker, gone;
    int casts;

    Native950BFleshHatcherMhekarnahzMinion(Native950BFleshHatcherMhekarnahzEncounter parent) { this.parent = parent; }

    public void attached(Native950BossFight f) {
        fight = f;
        f.setDefences(Native950BossProfiles.defences(Native950BFleshHatcherMhekarnahz.KEY, Native950BFleshHatcherMhekarnahz.SAC));
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        transformAt = f.now() + Native950BFleshHatcherMhekarnahzEncounter.attacks().constant("sacTimerTicks");
    }

    public boolean wantsIdleTicks(Native950BossFight f) { return true; }
    public boolean aggressive(Native950BossFight f) { return seeker; }

    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        return seeker && eligible.contains(parent.player) ? parent.player : null;
    }

    public String attackRequested(Native950BossFight f, Player p) { return p == parent.player ? null : "That is another adventurer's encounter."; }
    public String attackRefusal(Native950BossFight f, Player p) { return attackRequested(f, p); }
    public boolean provokable(Native950BossFight f, Player p) { return p == parent.player; }

    /** APPROXIMATED (APX-mhek-minion-tiles): sacs and seekers hold their tile; seekers cast from range. */
    public boolean move(Native950BossFight f) { return true; }

    public boolean tick(Native950BossFight f) {
        if (gone || parent.complete) return false;
        if (!seeker) {
            if (f.now() >= transformAt) transform(f);
            else Native950BossPresentation.bar(f.npc(), Native950BFleshHatcherMhekarnahzEncounter.BAR_SAC_TIMER, timerFill(transformAt - f.now(), Native950BFleshHatcherMhekarnahzEncounter.attacks().constant("sacTimerTicks"))); // BOSSAUTH solak: the blue bar above the sac
            return false;
        }
        if (f.now() < f.nextAttackTick() || !parent.engageable()) return false;
        Native950BossAttacks a = Native950BFleshHatcherMhekarnahzEncounter.attacks();
        // VISUALS: the seeker is the boss model 138070 on the boss render 4834 - the same cast, orb and impact.
        Native950BFleshHatcherMhekarnahzVisuals.cast(f, parent.battle, parent.player, a.telegraphTicks(SEEKER_ATTACK), () -> !gone && parent.live());
        f.hitLater(parent.player, a.attack(SEEKER_ATTACK), a.telegraphTicks(SEEKER_ATTACK));
        casts++;
        f.setNextAttack(a.cooldownTicks(SEEKER_ATTACK));
        return false;
    }

    /** Fill of the sac's timer bar with {@code left} ticks to go out of {@code total}. */
    static int timerFill(long left, int total) { return (int) Math.max(0, Math.min(255, (total - left) * 255L / Math.max(1, total))); }

    void transform(Native950BossFight f) {
        int seekerLp = Native950BFleshHatcherMhekarnahzEncounter.attacks().constant("seekerLifePoints");
        // VISUALS: the sac bursts (8908) as the seeker hatches - a members-only MAP_ANIM on its tile: the three sacs hatch on
        // the same tick and the framework's per-Graphics allow-list mark is keyed by value, so three equal NPC spotanims in one
        // tick would refuse all but the last (reported as a foundation gap).
        Native950BossPresentation.memberTileGraphic(parent.battle, new com.rs.game.WorldTile(f.npc()), Native950BFleshHatcherMhekarnahzVisuals.SPOT_HATCH, 0);
        // Scale the sac to the seeker's pool keeping its percentage, then change form keeping those life points.
        f.setProfile(Native950BossProfiles.derive(Native950BFleshHatcherMhekarnahz.KEY, Native950BFleshHatcherMhekarnahz.SAC,
            new Native950BossProfiles.Scale().lifePoints(seekerLp)), true);
        f.transform(Native950BFleshHatcherMhekarnahz.SEEKER, true);
        seeker = true;
        f.setTarget(parent.player);
        f.face(parent.player);
        f.aggress(parent.player);
        f.setNextAttack(Native950BFleshHatcherMhekarnahzEncounter.attacks().cooldownTicks(SEEKER_ATTACK));
    }

    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (hit.source() != parent.player) hit.setLifePoints(0);
    }

    public void died(Native950BossFight f, Player credited) {
        if (gone) return;
        gone = true;
        parent.minionGone(f.npc());
    }
}

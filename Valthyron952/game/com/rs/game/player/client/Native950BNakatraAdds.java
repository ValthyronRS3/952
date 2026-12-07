package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Nakatra's minions (numbers in attacks.tsv): corrupted scarab healer and volatile scarab akh (Summon Scarabs), Nefthys,
 * the Split Soul (phase 3), Shadowsands feline and gorilla akhs (phase 4). Adds pay no rewards
 * ({@code AddRewards.NONE}: their wiki pages list no drops).
 */
final class Native950BNakatraAdds implements Native950BossEncounter {
    enum Kind { HEALER, VOLATILE, NEFTHYS, FELINE, GORILLA }

    final Native950BNakatraFight owner;
    final Kind kind;
    final Player bound;
    Native950BossFight f;
    long spawnedAt;
    boolean susceptible, arrived;
    long chargeEndsAt = -1;
    int howl;
    boolean howlDisrupted;
    WorldTile start;

    Native950BNakatraAdds(Native950BNakatraFight owner, Kind kind, Player bound) { this.owner = owner; this.kind = kind; this.bound = bound; }

    static int c(String name) { return Native950BNakatraFight.c(name); }
    long now() { return Native950BossClock.now(); }

    public void attached(Native950BossFight fight) {
        f = fight;
        spawnedAt = now();
        start = owner.source(fight.npc());
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        f.setDefences(Native950BossProfiles.defences(Native950BNakatraFight.KEY, fight.npc().getId()));
        f.setNextAttack(kind == Kind.NEFTHYS ? 2 : 1);
        if (kind == Kind.VOLATILE) chargeEndsAt = spawnedAt + c("volatileStart") + (owner.hard ? c("volatileChargeHard") : c("volatileCharge"));
        if (kind == Kind.FELINE && bound != null) f.aggress(bound);
    }

    public boolean wantsIdleTicks(Native950BossFight fight) { return true; }
    public boolean aggressive(Native950BossFight fight) { return kind == Kind.FELINE || kind == Kind.GORILLA || kind == Kind.NEFTHYS; }
    /** Felines and gorillas "have the Provoke Immune status". */
    public boolean provokable(Native950BossFight fight, Player p) { return kind != Kind.FELINE && kind != Kind.GORILLA; }

    public Player selectTarget(Native950BossFight fight, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        switch (kind) {
            case FELINE: return eligible.contains(bound) ? bound : null;
            case GORILLA: {
                List<Player> inside = new ArrayList<Player>();
                for (Player p : eligible) if (owner.inSands(p)) inside.add(p);
                if (current != null && inside.contains(current)) return current;
                return fight.randomOf(inside);
            }
            case NEFTHYS: {
                List<Player> adjacent = adjacent(fight, eligible);
                if (current != null && adjacent.contains(current)) return current;
                return adjacent.isEmpty() ? null : adjacent.get(0);
            }
            default: return null;
        }
    }

    static List<Player> adjacent(Native950BossFight fight, List<Player> players) {
        List<Player> out = new ArrayList<Player>();
        for (Player p : players) if (fight.distance(p) == 1) out.add(p);
        return out;
    }

    public boolean move(Native950BossFight fight) {
        if (kind == Kind.FELINE) return false; // chase the releaser
        if (kind == Kind.HEALER && !arrived) {
            walkToNakatra(fight);
            return true;
        }
        if (fight.target() != null) fight.face(fight.target());
        return true;
    }

    /** "After spawning, it takes 15 ticks to reach Nakatra if not interrupted" - paced walk down to her north side. */
    void walkToNakatra(Native950BossFight fight) {
        if (fight.npc().isStunned() || fight.npc().isFrozen()) return;
        int walk = c("scarabHealerWalk");
        long elapsed = now() - spawnedAt;
        int targetY = Native950BNakatraGeometry.CY + 2;
        int distance = Math.max(0, start.getY() - targetY);
        int wanted = (int) Math.min(distance, (elapsed * distance + walk - 1) / walk);
        WorldTile goal = owner.tile(new WorldTile(start.getX(), start.getY() - wanted, start.getPlane()));
        if (goal != null && (fight.npc().getX() != goal.getX() || fight.npc().getY() != goal.getY())) {
            fight.npc().resetWalkSteps();
            fight.npc().addWalkSteps(goal.getX(), goal.getY(), 1, false);
        }
        if (elapsed >= walk) {
            arrived = true;
            chargeEndsAt = now() + (owner.hard ? c("scarabHealerChargeHard") : c("scarabHealerCharge"));
        }
    }

    public boolean tick(Native950BossFight fight) {
        if (!owner.live() || fight.npc().isDead()) return false;
        switch (kind) {
            case HEALER:
                // BOSSAUTH sanctum: "it will beginning charging the bar" - the blue charge bar (headbar 49, INFERRED)
                if (arrived && chargeEndsAt >= 0) bar(fight, chargeEndsAt, owner.hard ? c("scarabHealerChargeHard") : c("scarabHealerCharge"));
                if (arrived && chargeEndsAt >= 0 && now() >= chargeEndsAt) {
                    chargeEndsAt = -1;
                    owner.sacrifice(fight.npc(), fight.lifePoints());
                    owner.battle.kill(fight.npc(), true);
                }
                return false;
            case VOLATILE:
                // BOSSAUTH sanctum: "2 ticks after spawning, it will charge up with a blue bar" (headbar 49, INFERRED)
                if (chargeEndsAt >= 0 && now() >= spawnedAt + c("volatileStart")) bar(fight, chargeEndsAt, owner.hard ? c("volatileChargeHard") : c("volatileCharge"));
                if (chargeEndsAt >= 0 && now() >= chargeEndsAt) {
                    chargeEndsAt = -1;
                    fight.animate(Native950BNakatraVisuals.VOLATILE_EXPLODE);
                    owner.explode(fight);
                    owner.battle.kill(fight.npc(), true);
                }
                return false;
            case NEFTHYS: nefthysTick(fight); return false;
            case FELINE: case GORILLA: {
                Player t = fight.target();
                if (t == null || fight.now() < fight.nextAttackTick() || fight.npc().isStunned()) return false;
                if (kind == Kind.FELINE && !fight.inMelee(t)) return false;
                if (kind == Kind.GORILLA && !owner.inSands(t)) return false;
                fight.face(t);
                fight.animate(kind == Kind.FELINE ? Native950BNakatraVisuals.FELINE_ATTACK : Native950BNakatraVisuals.GORILLA_ATTACK);
                fight.hit(t, owner.scaled(Native950BNakatraFight.A.attack(kind == Kind.FELINE ? "Feline akh melee" : "Gorilla akh melee"), false, false));
                fight.setNextAttack(Native950BNakatraFight.A.cooldownTicks(kind == Kind.FELINE ? "Feline akh melee" : "Gorilla akh melee"));
                return false;
            }
            default: return false;
        }
    }

    /**
     * Howl: from 2 ticks after appearing the bar fills in 24 ticks, then +25 Devourer's Corruption (HM 50) and another
     * howl starts. "Standing next to a Nefthys causes the bar to disappear, and moving away causes it to start filling
     * from empty again." Nefthys attacks adjacent players with melee.
     */
    void nefthysTick(Native950BossFight fight) {
        List<Player> near = adjacent(fight, owner.fighters());
        if (!near.isEmpty()) {
            if (!howlDisrupted) for (Player p : near) p.sendMessage("You grab attention of Nefthys, the Split Soul and disrupt the howling.");
            howlDisrupted = true;
            howl = 0;
            // "Standing next to a Nefthys causes the bar to disappear": an empty bar (the facade sends no headbar removal - LIMIT)
            Native950BossPresentation.bar(fight.npc(), Native950BNakatraFight.CHARGE_BAR, 0);
            Player t = fight.target();
            if (t != null && near.contains(t) && fight.now() >= fight.nextAttackTick()) {
                fight.face(t);
                fight.animate(Native950BNakatraVisuals.NEFTHYS_ATTACK);
                fight.hit(t, owner.scaled(Native950BNakatraFight.A.attack("Nefthys melee"), false, false));
                if (fight.random().chance(c("nefthysDisableChance") / 100.0D)) t.getPrayer().closeProtectionPrayers();
                fight.setNextAttack(Native950BNakatraFight.A.cooldownTicks("Nefthys melee"));
            }
            return;
        }
        howlDisrupted = false;
        if (now() - spawnedAt < c("howlStart")) return;
        // BOSSAUTH sanctum: "signified by a blue progress bar above them" (headbar 49, INFERRED); it fills in 24 ticks
        Native950BossPresentation.bar(fight.npc(), Native950BNakatraFight.CHARGE_BAR, Math.min(255, (howl + 1) * 255 / c("howlTicks")));
        if (++howl >= c("howlTicks")) {
            howl = 0;
            fight.say("RAAR!");
            fight.animate(Native950BNakatraVisuals.NEFTHYS_HOWL);
            owner.howled();
        }
    }

    /** The blue charge bar of a charge that ends on {@code endsAt} after {@code ticks}. */
    void bar(Native950BossFight fight, long endsAt, int ticks) {
        long start = endsAt - ticks;
        Native950BossPresentation.bar(fight.npc(), Native950BNakatraFight.CHARGE_BAR, (int) Math.max(0, Math.min(255, (now() - start) * 255 / Math.max(1, ticks))));
    }

    boolean howling() { return kind == Kind.NEFTHYS && !howlDisrupted && now() - spawnedAt >= c("howlStart"); }

    public void incoming(Native950BossFight fight, Native950BossFight.Incoming hit) {
        Player src = hit.source();
        double lp = hit.lifePoints();
        if (src != null) lp *= owner.damageFactor(src);
        if ((kind == Kind.HEALER || kind == Kind.VOLATILE) && !susceptible) { hit.setLifePoints(0); return; }
        if (kind == Kind.NEFTHYS && src != null) {
            int d = fight.distance(src);
            lp *= distanceMultiplier(d);
            if (d > 1 && howling()) src.sendMessage("<col=FF0000>Nefthys, the Split Soul is taking greatly reduced damage while howling. Move closer to stop it!</col>");
        }
        hit.setLifePoints(lp);
    }

    /** "Similarly to the Legiones": 10 % less per tile beyond melee range, at least 10 % (APX-nakatra-nefthys-distance). */
    static double distanceMultiplier(int distance) {
        return Math.max(0.1D, 1.0D - c("nefthysDistanceStep") / 100.0D * Math.max(0, distance - 1));
    }

    /** "Both are immune to damage initially unless hit with a stun". */
    public void statusApplied(Native950BossFight fight, Player source, Native950BossFight.StatusKind statusKind, int ticks) {
        if (statusKind != Native950BossFight.StatusKind.STUN || susceptible || (kind != Kind.HEALER && kind != Kind.VOLATILE)) return;
        susceptible = true;
        if (source != null) source.sendMessage("Stunning the " + (kind == Kind.HEALER ? "Corrupted scarab healer" : "Volatile scarab akh") + " has made it susceptible to damage.");
    }

    public void died(Native950BossFight fight, Player credited) {
        if (kind == Kind.NEFTHYS) owner.nefthysDied();
        if (kind == Kind.FELINE && bound != null) owner.felineDied(bound);
    }
}

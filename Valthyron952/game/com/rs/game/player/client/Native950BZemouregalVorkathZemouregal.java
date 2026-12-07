package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Zemouregal (30692), Necromancy, single target, "around 8 or so tiles" of range (Strategies rev 37180371, section
 * Attacks/Zemouregal). Soul Sap builds Residual Souls; Soul Strike (phases 1-2) spends one; Volley of Souls fires at three;
 * Finger of Death, Blood Siphon and Death Skulls join from phase 3. Bone Spikes follow Vorkath's Zonal Ice Breath (phases 1-2)
 * and the first dragonfire of the phase-3 loop; the other phase-3 specials are lined up with Vorkath as the wiki lists.
 * His barrier: "full immunity during phase 1, or around 90% reduction afterwards" while Vorkath is present; lifted while
 * Vorkath is away for the Ice Barrage and in phase 4.
 */
final class Native950BZemouregalVorkathZemouregal implements Native950BossEncounter {
    enum Special { BONE_SPIKES, VOLLEY, BLOOD_SIPHON, DEATH_SKULLS }

    final Native950BZemouregalVorkathFight fight;
    Native950BossFight f;
    int souls, step;
    long pausedUntil, siphonUntil;
    long nextTaunt; // BOSSAUTH citadel: the next tick a Necromancy taunt may be said
    boolean soulStrikeNext;
    final List<Special> queued = new ArrayList<Special>();

    Native950BZemouregalVorkathZemouregal(Native950BZemouregalVorkathFight fight) { this.fight = fight; }

    public void attached(Native950BossFight f) {
        this.f = f;
        f.setDefences(Native950BossProfiles.defences(Native950BZemouregalVorkath.KEY, Native950BZemouregalVorkathFight.ZEMOUREGAL));
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        f.setProfile(fight.scaled(Native950BZemouregalVorkathFight.ZEMOUREGAL, fight.scaledPlayers), false);
        f.setNextAttack(fight.A.cooldownTicks("Necromancy"));
    }

    /** "He will stop attacking for ~4 seconds after this occurs." */
    void pause(int ticks) { pausedUntil = Native950BossClock.now() + ticks; }
    void signal(Special s) { if (!queued.contains(s)) queued.add(s); }

    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        List<Player> inArena = fight.arenaPlayers();
        if (current != null && inArena.contains(current)) return current;
        return inArena.isEmpty() ? null : f.nearest(inArena);
    }

    public boolean move(Native950BossFight f) {
        Player t = f.target();
        if (t != null && f.lineOfSight(t, fight.c("zemouregalRange"))) { f.face(t); return true; }
        return false;
    }

    public boolean tick(Native950BossFight f) {
        if (fight.stage != Native950BZemouregalVorkathFight.Stage.BOSS) return false;
        if (f.now() < pausedUntil || f.now() < f.nextAttackTick()) return false;
        Player t = f.target();
        if (t == null) { List<Player> arena = fight.arenaPlayers(); if (arena.isEmpty()) return false; t = f.nearest(arena); f.setTarget(t); }
        if (t == null || !f.lineOfSight(t, fight.c("zemouregalRange"))) return false;
        f.setNextAttack(f.profile().attackSpeed);
        if (fight.phase == 4 && queued.isEmpty()) ownPhaseFourCycle();
        Special special = queued.isEmpty() ? null : queued.remove(0);
        if (special != null && perform(f, t, special)) {
            // Once Vorkath leaves, this counter also drives Zemouregal's own special slots.
            // Consume that slot or step 4 schedules Bone Spikes forever, starving Siphon and Skulls.
            if (fight.phase == 4) step++;
            return false;
        }
        if (souls >= fight.c("volleySouls")) { volley(f, t); return false; }
        if (fight.phase <= 2 && soulStrikeNext && souls > 0) { soulStrikeNext = false; souls--; soulStrike(f, t); return false; }
        step++;
        if (fight.phase >= 3 && step % 6 == 2) { fingerOfDeath(f, t); return false; }
        if (step % 2 == 0) {   // "Generates a Residual Soul stack for Zemouregal."
            souls++; fight.event("soulsap");
            Native950BZemouregalVorkathVisuals.animate(f, "zemouregal.soulsap");
            Native950BZemouregalVorkathVisuals.graphic(f, f.npc(), "zemouregal.soulsap.cast");
            hit(f, t, "Soul Sap", "zemouregal.soulsap.impact");
        } else {
            fight.event("necro");
            Native950BZemouregalVorkathVisuals.animate(f, "zemouregal.necromancy");
            Native950BZemouregalVorkathVisuals.graphic(f, f.npc(), "zemouregal.necromancy.cast");
            hit(f, t, "Necromancy", "zemouregal.necromancy.impact");
        }
        necromancyTaunt(f, t);
        return false;
    }

    /**
     * BOSSAUTH citadel: Transcript:Zemouregal &amp; Vorkath, "If using Necromancy" - against a target wielding a Necromancy
     * weapon his basic attacks occasionally carry one of the five Necromancy taunts (chat, overhead and voice). The chance and
     * the spacing are unpublished (APX-zv-lines; 15 Jan 2024: "He will now shout at you less!").
     */
    void necromancyTaunt(Native950BossFight f, Player t) {
        if (t == null || f.now() < nextTaunt || !wieldsNecromancy(t)) return;
        if (!f.random().chance(fight.c("necromancyLinePercent") / 100.0)) return;
        nextTaunt = f.now() + fight.c("necromancyLineGapTicks");
        fight.say(f.npc(), fight.pick(Native950BZemouregalVorkathFight.NECROMANCY_LINES));
    }

    /** BOSSAUTH citadel: a Necromancy weapon in the weapon slot (item param 8898 = 1, Native950CombatStyles). */
    static boolean wieldsNecromancy(Player p) {
        int weapon = p.getEquipment().getWeaponId();
        com.rs.cache.loaders.ItemDefinitions d = weapon < 0 ? null : Native950CacheItems.definition(weapon);
        return d != null && Native950CombatStyles.classify(d) == Native950CombatStyles.NECROMANCY;
    }

    /** Soul Strike: cast, a soul flies to the target, the stun and bind land with it. */
    void soulStrike(Native950BossFight f, Player t) {
        fight.event("soulstrike");
        Native950BZemouregalVorkathVisuals.animate(f, "zemouregal.soulstrike");
        Native950BZemouregalVorkathVisuals.graphic(f, f.npc(), "zemouregal.soulstrike.cast");
        Native950BossAttack a = Native950BZemouregalVorkathVisuals.impact(f, scaled(fight.A.attack("Soul Strike"), factor(t)), "zemouregal.soulstrike.impact");
        int ticks = Math.max(1, a.telegraphTicks());
        Native950BZemouregalVorkathVisuals.projectile(f, t, "zemouregal.soulstrike.projectile", ticks);
        f.hitLater(t, a, ticks);
    }

    /** Phase 4: Vorkath no longer lines the specials up; Zemouregal keeps "his attack pattern from the previous phase". */
    void ownPhaseFourCycle() {
        int s = step % 12;
        if (s == 4) signal(Special.BONE_SPIKES);
        else if (s == 6) signal(Special.BLOOD_SIPHON);
        else if (s == 9) signal(Special.DEATH_SKULLS);
    }

    boolean perform(Native950BossFight f, Player t, Special s) {
        switch (s) {
            case BONE_SPIKES:
                if (!fight.boneSpikesAllowed()) return false;
                boneSpikes(f); return true;
            case VOLLEY: if (souls <= 0) return false; volley(f, t); return true;
            case BLOOD_SIPHON: if (fight.phase < 3) return false; bloodSiphon(f, t); return true;
            case DEATH_SKULLS: if (fight.phase < 3) return false; deathSkulls(f, t); return true;
            default: return false;
        }
    }

    /** Mode factor (APPROXIMATED from the infobox necromancy maxima) times Zemouregal's Empowerment on that player. */
    double factor(Player p) {
        double mode = fight.mode == Native950BZemouregalVorkathFight.Mode.STORY ? fight.c("storyDamagePercent") / 100.0
                : fight.mode == Native950BZemouregalVorkathFight.Mode.HARD ? fight.c("hardZemouregalPercent") / 100.0 : 1.0;
        return mode * (1 + fight.empowerment(p) / 100.0);
    }

    Native950BossFight.Pending hit(Native950BossFight f, Player p, String name) { return hit(f, p, name, null); }
    /** A hit whose landing shows {@code impactRole} on the player (null: none). */
    Native950BossFight.Pending hit(Native950BossFight f, Player p, String name, String impactRole) {
        Native950BossAttack a = scaled(fight.A.attack(name), factor(p));
        if (impactRole != null) a = Native950BZemouregalVorkathVisuals.impact(f, a, impactRole);
        return f.hitLater(p, a, Math.max(1, a.telegraphTicks()));
    }

    void fingerOfDeath(Native950BossFight f, Player t) {
        fight.event("fod");
        if (f.random().chance(1 / 3.0)) fight.say(f.npc(), "DIE!");   // "He may occasionally yell it with the phrase DIE!" (chance APX)
        Native950BZemouregalVorkathVisuals.animate(f, "zemouregal.fod");
        String name = fight.hard() ? "Finger of Death (hard)" : "Finger of Death";
        double mode = fight.mode == Native950BZemouregalVorkathFight.Mode.STORY ? fight.c("storyDamagePercent") / 100.0 : 1.0;
        Native950BossAttack a = Native950BZemouregalVorkathVisuals.impact(f, scaled(fight.A.attack(name), mode * (1 + fight.empowerment(t) / 100.0)), "zemouregal.fod.impact");
        f.hitLater(t, a, a.telegraphTicks());
    }

    void volley(Native950BossFight f, Player t) {
        fight.event("volley");
        Native950BZemouregalVorkathVisuals.animate(f, "zemouregal.volley");
        int hits = Math.max(1, souls);
        souls = 0;
        for (int i = 0; i < hits; i++) {
            Native950BossAttack a = Native950BZemouregalVorkathVisuals.impact(f, scaled(fight.A.attack("Volley of Souls"), factor(t)), "zemouregal.volley.impact");
            // one soul a tick, each flying for the attack's telegraph and landing with its own hit
            final int flight = Math.max(1, a.telegraphTicks());
            if (i == 0) Native950BZemouregalVorkathVisuals.projectile(f, t, "zemouregal.volley.projectile", flight);
            else fight.battle.after(i, "zemouregal volley soul", b -> {
                if (!f.npc().isDead() && !f.npc().hasFinished() && fight.stage == Native950BZemouregalVorkathFight.Stage.BOSS)
                    Native950BZemouregalVorkathVisuals.projectile(f, t, "zemouregal.volley.projectile", flight);
            });
            f.hitLater(t, a, a.telegraphTicks() + i);
        }
    }

    /** "conjure bone spikes from the ground on all players ... in a 7x7 area" after the grey telegraph. */
    void boneSpikes(Native950BossFight f) {
        fight.event("bonespikes");
        // BOSSAUTH citadel: "One of the following is occasionally shown" (Transcript, Bone Spikes); 15 Jan 2024 "He will now
        // shout at you less!" - the same occasional chance as DIE! (APX-zv-lines).
        if (f.random().chance(fight.c("boneSpikeLinePercent") / 100.0)) fight.say(f.npc(), fight.pick(Native950BZemouregalVorkathFight.BONE_SPIKE_LINES));
        String name = fight.hard() ? "Bone spikes (hard)" : "Bone spikes";
        Native950BossAttack a = fight.A.attack(name);
        final List<WorldTile> centres = new ArrayList<WorldTile>();
        for (Player p : fight.arenaPlayers()) { WorldTile c = new WorldTile(p); centres.add(c); f.areaHit(c, fight.c("boneSpikesRadius"), a, a.telegraphTicks()); }
        // "A few seconds later, a large amount of spikes will burst forth": the spikes erupt on the damage tick.
        fight.battle.after(a.telegraphTicks(), "zemouregal bone spikes burst", b -> {
            if (fight.stage == Native950BZemouregalVorkathFight.Stage.BOSS) Native950BZemouregalVorkathVisuals.tiles(f, centres, "zemouregal.bonespikes.burst");
        });
        souls++;
        if (fight.phase <= 2) soulStrikeNext = true;   // "Zemouregal will always use Soul Strike after Bone Spikes"
        f.setNextAttack(a.telegraphTicks());
    }

    /** "calling any combat minions in the arena to him. He will drain health from them and any player in melee range." */
    void bloodSiphon(Native950BossFight f, Player t) {
        fight.event("siphon");
        Native950BZemouregalVorkathVisuals.animate(f, "zemouregal.bloodsiphon");
        Native950BZemouregalVorkathVisuals.graphic(f, f.npc(), "zemouregal.bloodsiphon.cast");
        List<NPC> minions = fight.combatMinions();
        siphonUntil = f.now() + 4;   // "During this time, neither will directly attack the player"
        for (NPC m : minions) { Native950BossFight mf = fight.battle.fight(m); if (mf != null && mf.encounter() instanceof Native950BZemouregalVorkathMinion) ((Native950BZemouregalVorkathMinion) mf.encounter()).siphonUntil = siphonUntil; }
        fight.battle.after(4, "zemouregal blood siphon", b -> {
            if (f.npc().isDead() || f.npc().hasFinished() || fight.stage != Native950BZemouregalVorkathFight.Stage.BOSS) return;
            int drained = 0;
            for (NPC m : fight.combatMinions()) if (gap(f.npc(), m) <= 1)
                drained += f.damageNpc(m, fight.c("combatMinionLp") / 10.0, com.rs.game.Hit.HitLook.MAGIC_DAMAGE) * 10;
            for (Player p : fight.arenaPlayers()) if (f.inMelee(p)) {
                Native950BossFight.Result r = f.hit(p, scaled(fight.A.attack("Blood Siphon"), factor(p)));
                if (r.applied()) drained += r.lifePoints();
            }
            Player target = f.target() != null ? f.target() : t;
            Native950BossAttack base = fight.A.attack("Blood Siphon");
            int max = (int) Math.min(Native950BossAttack.OVERSIZED_MAX, Math.round(base.maxLifePoints() * factor(target)) + drained);
            Native950BossAttack.Builder built = Native950BossAttack.of(base.type()).name(base.name()).range(base.minLifePoints(), max)
                    .accuracy(base.accuracy()).prayer(base.prayer()).telegraphTicks(base.telegraphTicks());
            if (max > Native950BossAttack.DISPLAY_MAX) built.oversized();
            Native950BossAttack sent = built.build();
            f.hitLater(target, sent, base.telegraphTicks());
        });
        f.setNextAttack(4 + f.profile().attackSpeed);
    }

    /** Death Skulls: "it will bounce to anyone within six tiles of the struck target ... for a maximum of three times." */
    void deathSkulls(Native950BossFight f, Player t) {
        fight.event("skulls");
        Native950BZemouregalVorkathVisuals.animate(f, "zemouregal.deathskulls");
        Native950BZemouregalVorkathVisuals.graphic(f, f.npc(), "zemouregal.deathskulls.cast");
        bounce(f, t, null, 0);
    }
    void bounce(Native950BossFight f, Player on, Player from, int bounces) {
        Native950BossAttack a = scaled(fight.A.attack("Death Skulls"), factor(on));
        // the skulls fly from Zemouregal, then from each struck player to the next
        if (from == null) Native950BZemouregalVorkathVisuals.projectile(f, on, "zemouregal.deathskulls.projectile", Math.max(1, a.telegraphTicks()));
        else Native950BZemouregalVorkathVisuals.projectile(new WorldTile(from), new WorldTile(on), "zemouregal.deathskulls.projectile", Math.max(1, a.telegraphTicks()));
        f.hitLater(on, a, a.telegraphTicks());
        if (bounces >= fight.c("deathSkullsBounces")) return;
        fight.battle.after(a.telegraphTicks(), "death skulls bounce", b -> {
            if (f.npc().isDead() || fight.stage != Native950BZemouregalVorkathFight.Stage.BOSS) return;
            List<Player> near = new ArrayList<Player>();
            for (Player p : fight.arenaPlayers()) if (p != on && p != from && Math.max(Math.abs(p.getX() - on.getX()), Math.abs(p.getY() - on.getY())) <= fight.c("deathSkullsRadius")) near.add(p);
            if (!near.isEmpty()) bounce(f, near.get(f.random().between(0, near.size() - 1)), on, bounces + 1);
        });
    }

    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (fight.vorkathScript != null && fight.vorkathScript.turning) return;   // Vorkath turning on him (10,000)
        boolean shielded = fight.vorkathPresent() && !fight.vorkathAway();
        if (!shielded) return;
        if (fight.phase <= 1) hit.setLifePoints(0);   // "full immunity during phase 1"
        else hit.setLifePoints(hit.lifePoints() * (1 - fight.c("barrierReduction") / 100.0));
    }

    public void died(Native950BossFight f, Player credited) { fight.completed(credited); }

    public void playerDied(Native950BossFight f, Player p) {
        if (fight.stage == Native950BZemouregalVorkathFight.Stage.BOSS && !f.npc().isDead()) fight.say(f.npc(), fight.pick(Native950BZemouregalVorkathFight.KILL_LINES));
    }

    /** Chebyshev gap between two NPC footprints (0 = overlapping). */
    static int gap(NPC a, NPC b) {
        int ax2 = a.getX() + Math.max(1, a.getSize()) - 1, ay2 = a.getY() + Math.max(1, a.getSize()) - 1, bx2 = b.getX() + Math.max(1, b.getSize()) - 1, by2 = b.getY() + Math.max(1, b.getSize()) - 1;
        int dx = Math.max(0, Math.max(a.getX() - bx2, b.getX() - ax2)), dy = Math.max(0, Math.max(a.getY() - by2, b.getY() - ay2));
        return a.getPlane() != b.getPlane() ? Integer.MAX_VALUE : Math.max(dx, dy);
    }

    /** Rebuilds an attack with its maximum scaled (every other property kept). */
    static Native950BossAttack scaled(Native950BossAttack a, double factor) {
        if (factor == 1.0) return a;
        int min = (int) Math.round(a.minLifePoints() * factor), max = (int) Math.min(Native950BossAttack.OVERSIZED_MAX, Math.round(a.maxLifePoints() * factor));
        Native950BossAttack.Builder b = Native950BossAttack.of(a.type()).name(a.name()).range(Math.min(min, max), max).accuracy(a.accuracy())
                .telegraphTicks(a.telegraphTicks()).resolveAt(a.resolve());
        if (a.type() == Native950BossAttack.Type.TYPELESS) b.hardness(a.hardness()); else if (a.dragonfire()) b.dragonfire(a.dragonfireTier()); else b.prayer(a.prayer());
        if (a.accuracyValue() > 0) b.accuracyValue(a.accuracyValue());
        if (max > Native950BossAttack.DISPLAY_MAX) b.oversized();
        for (java.util.function.Consumer<Native950BossFight.Landing> land : a.onLand()) b.onLand(land);
        for (Native950BossAttack.Effect e : a.effects()) {
            if (e.kind == Native950BossAttack.Effect.Kind.STUN) b.stuns(e.value);
            else if (e.kind == Native950BossAttack.Effect.Kind.BIND) b.binds(e.value);
        }
        return b.build();
    }
}

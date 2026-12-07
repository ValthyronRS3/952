package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * BOSSES foundation (C0 skeleton; combat-seam + combat-mechanics + player-effects fill): the ONLY handle an encounter
 * script has on the combat owner (FOUNDATION 2.3). One facade per attached NPC, created by
 * {@code Native950BossCombat.attach} when a battle spawns or adopts a fighting NPC.
 *
 * <p><b>C0 behaviour (neutral).</b> Every signature exists. The facade's own state is real: context ({@link #npc},
 * {@link #profile}, {@link #battle}, {@link #random}, {@link #now}), {@link #home}/{@link #setHome},
 * {@link #target}/{@link #setTarget}, {@link #nextAttackTick}/{@link #setNextAttack}, {@link #defences}, the state flags
 * ({@link #setUntargetable}, {@link #setInvulnerable}, {@link #state}), the respawn policy, the list helpers
 * ({@link #nearest}, {@link #farthest}, {@link #randomOf}), geometry ({@link #distance}, {@link #inMelee}) and life
 * points. Everything that needs an owner stream delegates to it and answers neutrally until that stream lands: combat
 * context ({@link #engaged}, {@link #eligible}, {@link #threat}, {@link #topDamager}) and NPC state changes
 * ({@link #transform}, {@link #setProfile}, {@link #teleport}, {@link #setRun}, {@link #respawn}, {@link #retire}) go to
 * {@code Native950BossCombat} (combat-seam); damage, DoTs and heals to {@code Native950BossDamage} (combat-mechanics;
 * a hit answers a {@link Result} with {@link Result#NOT_LANDED}); player effects to {@code Native950BossStatus} /
 * {@code Native950BossPlayer} (player-effects); presentation shortcuts to {@code Native950BossPresentation}
 * (data-presentation; the allow-list refuses everything until it lands).
 */
final class Native950BossFight {
    private final NPC npc;
    private Native950NpcCombatProfile profile;
    private final Native950BossBattle battle;
    private final Native950BossEncounter encounter;
    private WorldTile home;
    private Player target;
    private long nextAttackTick;
    private Native950BossDefences defences = Native950BossDefences.NOTHING;
    private boolean untargetable, invulnerable, hidden, dying;
    private Respawn respawn = Respawn.ENGINE;

    Native950BossFight(NPC npc, Native950NpcCombatProfile profile, Native950BossBattle battle, Native950BossEncounter encounter) {
        if (npc == null || encounter == null) throw new IllegalArgumentException("A boss fight needs an NPC and an encounter");
        this.npc = npc; this.profile = profile; this.battle = battle; this.encounter = encounter;
        this.home = new WorldTile(npc);
    }

    // ---------------------------------------------------------------- context
    NPC npc() { return npc; }
    Native950MeleeCombat owner() { return Native950BossCombat.owner(this); }
    Native950NpcCombatProfile profile() { return profile; }
    Native950BossBattle battle() { return battle; }
    Native950BossEncounter encounter() { return encounter; }
    Native950BossRandom random() { return battle != null ? battle.random() : Native950BossRandom.live(); }
    /** {@code Native950BossClock.now()}. */
    long now() { return Native950BossClock.now(); }
    /** IDLE, ENGAGED, UNTARGETABLE, INVULNERABLE, DYING, HIDDEN. */
    State state() {
        if (hidden) return State.HIDDEN;
        if (dying) return State.DYING;
        if (untargetable) return State.UNTARGETABLE;
        if (invulnerable) return State.INVULNERABLE;
        return engaged().isEmpty() && target == null ? State.IDLE : State.ENGAGED;
    }
    WorldTile home() { return new WorldTile(home); }
    void setHome(WorldTile tile) { if (tile == null) throw new IllegalArgumentException("null home"); this.home = new WorldTile(tile); }
    /** What the profile swing hits; scripts may retarget any tick. */
    Player target() { return target; }
    void setTarget(Player p) { this.target = p; }
    /** Players whose attacking engagement is this NPC (combat-seam). */
    List<Player> engaged() { return Native950BossCombat.engaged(this); }
    /** Ends attack slots and aggression for this actor without wiping encounter credit, roster or health. */
    void disengage() { Native950BossCombat.disengage(this); }
    /** Alive, visible, in arena, same plane, not relocating (combat-seam). */
    List<Player> eligible() { return Native950BossCombat.eligible(this); }
    Player nearest(List<Player> ps) { return extreme(ps, true); }
    Player farthest(List<Player> ps) { return extreme(ps, false); }
    Player randomOf(List<Player> ps) { return ps == null || ps.isEmpty() ? null : random().pick(ps); }
    /** The battle participant with the most LP dealt, or null. */
    Player topDamager() {
        if (battle == null) return null;
        Player best = null; int most = 0;
        for (java.util.Map.Entry<Player, Integer> e : battle.participants().entrySet()) if (e.getValue() > most) { most = e.getValue(); best = e.getKey(); }
        return best;
    }
    Threat threat() { return Native950BossCombat.threat(this); }
    long nextAttackTick() { return nextAttackTick; }
    void setNextAttack(int ticksFromNow) {
        if (ticksFromNow < 0) throw new IllegalArgumentException("ticksFromNow must be >= 0: " + ticksFromNow);
        nextAttackTick = now() + ticksFromNow;
    }
    /** True when p stands next to the NPC's footprint (Chebyshev 1, same plane). */
    boolean inMelee(Player p) { return distance(p) == 1; }
    /** Chebyshev distance from p to the nearest tile of the NPC's footprint; 0 inside it; -1 on another plane or null. */
    int distance(Player p) {
        if (p == null || p.getPlane() != npc.getPlane()) return -1;
        int size = Math.max(1, npc.getSize());
        int dx = p.getX() < npc.getX() ? npc.getX() - p.getX() : Math.max(0, p.getX() - (npc.getX() + size - 1));
        int dy = p.getY() < npc.getY() ? npc.getY() - p.getY() : Math.max(0, p.getY() - (npc.getY() + size - 1));
        return Math.max(dx, dy);
    }
    /** Projectile line of sight within {@code range} (combat-seam; C0: distance only). */
    boolean lineOfSight(Player p, int range) { return Native950BossCombat.lineOfSight(this, p, range); }
    /** LP (engine HP x 10). */
    int lifePoints() { return npc.getHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP; }
    int maxLifePoints() { return npc.getMaxHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP; }
    /** 0..100, rounded down. */
    int percent() { int max = maxLifePoints(); return max <= 0 ? 0 : (int) Math.max(0L, Math.min(100L, (long) lifePoints() * 100L / max)); }

    // ---------------------------------------------------------------- NPC -> player damage (combat-mechanics)
    Result hit(Player p, Native950BossAttack attack) { return Native950BossDamage.hit(this, p, attack); }
    Pending hitLater(Player p, Native950BossAttack attack, int ticks) { return Native950BossDamage.hitLater(this, p, attack, ticks); }
    /** Flight from the projectile. */
    Pending projectileHit(Player p, Native950BossAttack attack, int graphic, Native950BossPresentation.Geometry g) { return Native950BossDamage.projectileHit(this, p, attack, graphic, g); }
    /** Whoever stands there at landing. */
    Pending tileHit(Collection<WorldTile> tiles, Native950BossAttack attack, int ticks) { return Native950BossDamage.tileHit(this, tiles, attack, ticks); }
    /** Chebyshev radius at landing. */
    Pending areaHit(WorldTile centre, int radius, Native950BossAttack attack, int ticks) { return Native950BossDamage.areaHit(this, centre, radius, attack, ticks); }
    /** "divided between the players". */
    List<Result> splitHit(Collection<Player> players, Native950BossAttack attack) { return Native950BossDamage.splitHit(this, players, attack); }
    Dot dot(Player p, Native950BossDot spec) { return Native950BossDamage.dot(this, p, spec); }
    Dot dot(Player p, String key) { return Native950BossDamage.dot(this, p, key); }
    void clearDot(Player p, String key) { Native950BossDamage.clearDot(this, p, key); }
    /** Numbers from attacks.tsv. */
    Dot poison(Player p, int startLifePoints, int cadenceTicks, Native950BossDot.Decay decay) { return Native950BossDamage.poison(this, p, startLifePoints, cadenceTicks, decay); }
    /** NPC -> battle NPC: no new player credit; lethal preserves any existing contributor ledger. */
    int damageNpc(NPC other, double lifePoints, Hit.HitLook look) { return Native950BossDamage.damageNpc(this, other, lifePoints, look); }
    /** Player-applied bleeds/DoTs on THIS NPC ("clears any damage-over-time effects"). */
    void clearPlayerDots() { Native950BossPlayer.clearDotsOn(npc); }
    /** Removes true bleeds while retaining detached channelled attacks such as Greater Barge Assault. */
    void clearPlayerBleeds() { Native950BossCombat.clearBleeds(npc); }

    // ---------------------------------------------------------------- player effects (player-effects)
    void stun(Player p, int ticks) { Native950BossStatus.stun(p, ticks); }
    void bind(Player p, int ticks) { Native950BossStatus.bind(p, ticks); }
    /** No walk/eat/teleport/attack, hittable. */
    void freeze(Player p, int ticks) { Native950BossStatus.freeze(p, ticks); }
    Native950BossStatus.Effect effect(Player p, String key, int stacks, int durationTicks, Native950BossStatus.Spec spec) { return Native950BossStatus.apply(p, key, stacks, durationTicks, spec); }
    void drainSkill(Player p, int skill, int levels) { Native950BossPlayer.drainSkill(p, skill, levels); }
    void drainPrayer(Player p, int points) { Native950BossPlayer.drainPrayer(p, points); }
    void disablePrayers(Player p, int ticks) { Native950BossPlayer.disablePrayers(p, ticks); }
    /** Tenths: 1000 = 100 %. */
    void addAdrenaline(Player p, int tenths) { Native950BossPlayer.addAdrenaline(p, tenths); }
    void scaleAdrenaline(Player p, double factor) { Native950BossPlayer.scaleAdrenaline(p, factor); }
    void drainAdrenaline(Player p, int tenths) { Native950BossPlayer.drainAdrenaline(p, tenths); }
    void drainSummoning(Player p, int points) { Native950BossPlayer.drainSummoning(p, points); }
    void drainRunEnergy(Player p, int percent) { Native950BossPlayer.drainRunEnergy(p, percent); }
    void drainPotionTimers(Player p, int ticks) { Native950BossPlayer.drainPotionTimers(p, ticks); }
    void resetPotionEffects(Player p) { Native950BossPlayer.resetPotionEffects(p); }
    void defensiveReset(Player p, int cooldownTicks) { Native950BossPlayer.defensiveReset(p, cooldownTicks); }
    void lockAbilities(Player p, Native950BossPlayer.AbilityClass c, int ticks) { Native950BossPlayer.lockAbilities(p, c, ticks); }
    /** Boss-initiated force movement (existing player encoder). */
    void knockback(Player p, WorldTile to, int ticks) { Native950BossCombat.knockback(this, p, to, ticks); }
    /** TELEPORT or FORCE_WALK; the participant stays engaged (not a Leave). */
    void relocate(Player p, WorldTile to, Relocate how) { Native950BossCombat.relocate(this, p, to, how); }
    /** THIS NPC attacks p without taking p's attack slot (bodyguards, adds). */
    void aggress(Player p) { Native950BossCombat.aggress(this, p); }

    // ---------------------------------------------------------------- NPC state (combat-seam / combat-mechanics)
    void heal(int lifePoints) { Native950BossDamage.heal(this, npc, lifePoints); }
    void heal(NPC other, int lifePoints) { Native950BossDamage.heal(this, other, lifePoints); }
    void setDefences(Native950BossDefences d) { if (d == null) throw new IllegalArgumentException("null defences"); this.defences = d; npc.setStunImmune(d.stunImmune()); npc.setFreezeImmune(d.bindImmune()); }
    Native950BossDefences defences() { return defences; }
    /** Same size; profile swap; allow-listed transform mask. */
    void transform(int npcId, boolean keepLifePoints) { Native950BossCombat.transform(this, npcId, keepLifePoints); }
    /** Native950BossProfiles.derive (Telos enrage LP, Vorago armour drop). */
    void setProfile(Native950NpcCombatProfile derived, boolean keepPercent) { Native950BossCombat.setProfile(this, derived, keepPercent); }
    /** No new attacks, swings do not fire; stays engaged. */
    void setUntargetable(boolean on) { this.untargetable = on; }
    /** Hittable, damage 0 (blocked splat), timers and adrenaline advance. */
    void setInvulnerable(boolean on) { this.invulnerable = on; }
    boolean untargetable() { return untargetable; }
    boolean invulnerable() { return invulnerable; }
    void teleport(WorldTile tile) { Native950BossCombat.teleport(this, tile); }
    /** Authored stationary forms may occupy lava/water; the battle and instance bounds still apply. */
    void teleportScripted(WorldTile tile) { Native950BossCombat.teleportScripted(this, tile); }
    /** NPC walk/run speed (RotS "reduced to walking speed"). */
    void setRun(boolean running) { Native950BossCombat.setRun(this, running); }
    /** "Cannot be walked through"; false = no engine route yet (combat-seam investigates; boss reports LIMIT). */
    boolean setBlocksTiles(boolean on) { return Native950BossCombat.setBlocksTiles(this, on); }
    void setRespawn(Respawn policy) { if (policy == null) throw new IllegalArgumentException("null respawn policy"); this.respawn = policy; }
    Respawn respawnPolicy() { return respawn; }
    void respawn() { Native950BossCombat.respawn(this); }
    void retire() { Native950BossCombat.retire(this); }

    // ---------------------------------------------------------------- presentation shortcuts (allow-list enforced)
    void animate(int sequence) { Native950BossPresentation.animate(npc, sequence, battle); }
    void graphic(int spotanim) { Native950BossPresentation.graphic(npc, spotanim, battle); }
    void graphic(Entity on, int spotanim) { Native950BossPresentation.graphic(on, spotanim, battle); }
    void say(String text) { Native950BossPresentation.say(npc, text, battle); }
    void face(Entity e) { Native950BossPresentation.face(npc, e, battle); }
    void faceTile(WorldTile t) { Native950BossPresentation.faceTile(npc, t, battle); }
    /** Visual only; returns flight ticks. */
    int projectile(Entity to, int graphic, Native950BossPresentation.Geometry g) { return Native950BossPresentation.projectile(npc, to, graphic, g); }
    void tileGraphic(WorldTile t, int graphic) { Native950BossPresentation.tileGraphic(t, graphic); }

    // ---------------------------------------------------------------- internal state for the combat owner
    boolean hidden(){return hidden;}
    void setHidden(boolean on) { this.hidden = on; }
    void setDying(boolean on) { this.dying = on; }
    void replaceProfile(Native950NpcCombatProfile profile) { if (profile == null) throw new IllegalArgumentException("null profile"); this.profile = profile; }

    private Player extreme(List<Player> ps, boolean nearest) {
        if (ps == null || ps.isEmpty()) return null;
        Player best = null; int bestDistance = 0;
        for (Player p : ps) {
            int d = distance(p);
            if (d < 0) continue;
            if (best == null || (nearest ? d < bestDistance : d > bestDistance)) { best = p; bestDistance = d; }
        }
        return best;
    }

    @Override public String toString() { return "Native950BossFight[" + npc.getId() + " @" + npc.getX() + "," + npc.getY() + "," + npc.getPlane() + "]"; }

    // ================================================================ nested types

    /** Mutable during {@code incoming()}; LP as double. Built by the combat owner for each player -> boss hit. */
    static final class Incoming {
        private final Player source;
        private final NPC npcSource;
        private double lifePoints;
        private boolean absorbed;
        private boolean immune; // BOSSAUTH citadel: this zero is the NPC's immunity (the "Immune" hitsplat)
        private final Hit.HitLook look;
        private final int style;
        private final Kind kind;
        private final String ability;
        private final boolean special;
        private final int weaponId;
        private final Native950Magic.Spell spell;
        private final int ammunitionId;

        /** style: 0 melee, 1 ranged, 2 magic, 3 necromancy, -1 other. */
        Incoming(Player source, NPC npcSource, double lifePoints, Hit.HitLook look, int style, Kind kind, String ability, boolean special, int weaponId) {
            this(source,npcSource,lifePoints,look,style,kind,ability,special,weaponId,null);
        }
        Incoming(Player source, NPC npcSource, double lifePoints, Hit.HitLook look, int style, Kind kind, String ability, boolean special, int weaponId, Native950Magic.Spell spell) {
            this(source,npcSource,lifePoints,look,style,kind,ability,special,weaponId,spell,-1);
        }
        Incoming(Player source, NPC npcSource, double lifePoints, Hit.HitLook look, int style, Kind kind, String ability, boolean special, int weaponId, Native950Magic.Spell spell, int ammunitionId) {
            if (style < -1 || style > 3) throw new IllegalArgumentException("style must be -1..3: " + style);
            if (kind == null) throw new IllegalArgumentException("null kind");
            this.source = source; this.npcSource = npcSource; this.lifePoints = Math.max(0.0D, lifePoints); this.look = look;
            this.style = style; this.kind = kind; this.ability = ability; this.special = special; this.weaponId = weaponId; this.spell = spell; this.ammunitionId = ammunitionId;
        }
        Player source() { return source; }
        NPC npcSource() { return npcSource; }
        double lifePoints() { return lifePoints; }
        void setLifePoints(double lp) {
            if (Double.isNaN(lp) || Double.isInfinite(lp)) throw new IllegalArgumentException("Incoming LP must be finite: " + lp);
            this.lifePoints = Math.max(0.0D, lp);
        }
        /** The splat shows, HP is unchanged, the amount is still reported to the script. */
        void absorb() { this.absorbed = true; }
        boolean absorbed() { return absorbed; }
        /** BOSSAUTH citadel: show this hit as the "Immune" hitsplat when it lands as 0 (wiki Hitsplat: "Immune text (no symbol) - the monster is currently immune"). */
        void showImmune() { this.immune = true; }
        boolean immuneShown() { return immune; }
        Hit.HitLook look() { return look; }
        int style() { return style; }
        Kind kind() { return kind; }
        /** The ability behind the hit when the combat owner knows it, else null. */
        String ability() { return ability; }
        boolean special() { return special; }
        int weaponId() { return weaponId; }
        /** Spell captured when this attack was accepted; never the current autocast selection. */
        Native950Magic.Spell spell() { return spell; }
        /** Actual ammunition captured in the paid primary flight, or -1 for non-ammunition damage. */
        int ammunitionId() { return ammunitionId; }
    }

    enum Kind { BASIC, ABILITY, DOT, FAMILIAR, CONJURE, REFLECTED, SPLASH, RETRIBUTION, NPC, HAZARD }
    enum Leave { LEASH, TELEPORT, LOGOUT, DEATH, DESPAWN }
    enum Respawn { ENGINE, MODULE, NEVER }
    enum State { IDLE, ENGAGED, UNTARGETABLE, INVULNERABLE, DYING, HIDDEN }
    enum Relocate { TELEPORT, FORCE_WALK }
    enum StatusKind { STUN, BIND }

    interface Threat { int damageSince(Player p, long mark); boolean provokeRequested(Player p); long aggressionTicks(Player p); }
    interface Pending { void cancel(); void retarget(Player p); boolean landed(); long dueTick(); }
    interface Dot { void cancel(); int hitsLanded(); boolean active(); }

    /** The outcome of one scripted hit. {@link #reason()} names why a hit did not apply (kit-visible). */
    static final class Result {
        /** Applied (or missed after a roll). */
        static final int OK = 0;
        /** The owning stream (combat-mechanics) has not landed: nothing was resolved. */
        static final int NOT_LANDED = 1;
        /** Validity (chain step 1): the target is dead, gone, on another plane or outside the battle. */
        static final int INVALID_TARGET = 2;
        /** The NPC is dead or has left the world. */
        static final int SOURCE_GONE = 3;
        /** The hit was cancelled before landing. */
        static final int CANCELLED = 4;

        private final boolean applied, missed, killed, revived;
        private final int lifePoints, reason;

        Result(boolean applied, boolean missed, int lifePoints, boolean killed, boolean revived, int reason) {
            this.applied = applied; this.missed = missed; this.lifePoints = lifePoints; this.killed = killed; this.revived = revived; this.reason = reason;
        }
        /** A hit that did not apply for {@code reason}. */
        static Result refused(int reason) { return new Result(false, false, 0, false, false, reason); }
        boolean applied() { return applied; }
        boolean missed() { return missed; }
        /** LP applied (after every reduction; before the engine conversion rounding). */
        int lifePoints() { return lifePoints; }
        boolean killed() { return killed; }
        /** The target survived through a revive effect (Redemption, life signs). */
        boolean revived() { return revived; }
        int reason() { return reason; }
        @Override public String toString() { return "Result[applied=" + applied + " missed=" + missed + " lp=" + lifePoints + " killed=" + killed + " reason=" + reason + "]"; }
    }

    /** Where and when a hit lands; handed to {@code lifePoints(...)}, {@code onLand(...)} and DoT callbacks. */
    static final class Landing {
        private final Native950BossFight fight;
        private final Player target;
        private final WorldTile tile;
        private final long tick, launchedAt;
        private Result result;

        Landing(Native950BossFight fight, Player target, WorldTile tile, long tick, long launchedAt) {
            this.fight = fight; this.target = target; this.tile = tile == null ? null : new WorldTile(tile); this.tick = tick; this.launchedAt = launchedAt;
        }
        Native950BossFight fight() { return fight; }
        Player target() { return target; }
        WorldTile tile() { return tile == null ? null : new WorldTile(tile); }
        long tick() { return tick; }
        long launchedAt() { return launchedAt; }
        /** Native players (alive, same plane) within Chebyshev {@code radius} of the landing tile, in world index order. */
        List<Player> playersWithin(int radius) {
            if (tile == null || radius < 0) return Collections.emptyList();
            List<Player> out = new ArrayList<Player>();
            for (Player p : World.getPlayers()) {
                if (p == null || p.hasFinished() || !p.isNative950() || p.isDead() || p.getPlane() != tile.getPlane()) continue;
                if (Math.max(Math.abs(p.getX() - tile.getX()), Math.abs(p.getY() - tile.getY())) <= radius) out.add(p);
            }
            return out;
        }
        /** Chebyshev distance from the landing tile to the NPC's footprint; -1 without a fight/tile or on another plane. */
        int distanceToNpc() {
            if (fight == null || tile == null) return -1;
            NPC n = fight.npc();
            if (n.getPlane() != tile.getPlane()) return -1;
            int size = Math.max(1, n.getSize());
            int dx = tile.getX() < n.getX() ? n.getX() - tile.getX() : Math.max(0, tile.getX() - (n.getX() + size - 1));
            int dy = tile.getY() < n.getY() ? n.getY() - tile.getY() : Math.max(0, tile.getY() - (n.getY() + size - 1));
            return Math.max(dx, dy);
        }
        /** The hit's result once resolved (null inside {@code lifePoints(...)}). */
        Result result() { return result; }
        void setResult(Result result) { this.result = result; }
    }
}

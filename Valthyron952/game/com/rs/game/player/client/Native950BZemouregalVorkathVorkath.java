package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Vorkath (30690): a stationary undead dragon whose every attack hits every player in the arena (Strategies rev 37180371).
 * Rotation: phases 1-2 are unpublished (APPROXIMATED: autos then Zonal Ice Breath; phase 2 adds Pools "a few auto-attacks
 * later"); phase 3 is the published loop "2 auto-attacks, Ice Barrage, 1 auto-attack, Dragonfire (in conjunction with
 * Spikes), Auto-attacks, Zonal Ice Breath, Auto-attacks, Pools, Auto-attacks, Dragonfire, Auto-attacks, Zonal Ice Breath,
 * Auto-attacks, Pools, Loops from top". Damage scales with the power meter; each attack adds one Empowerment stack.
 *
 * <p>Presentation (bosses10 visuals, {@link Native950BZemouregalVorkathVisuals}): every action plays its sequence on the tick
 * it starts and lands on the tick its animation delivers it (the {@code APX-zv-visuals} constants in attacks.tsv come from the
 * animaya clips: Zonal Ice Breath 13 ticks with the slam at 12, dragonfire exhale at 4, pools spat at 3, and so on). The Ice
 * Barrage is a flight: take-off (visible, untargetable), away (hidden from every viewer by the module's {@code visible}),
 * then the return (visible again) - the barrage cast, or the ballista shot and crash - until touchdown.
 */
final class Native950BZemouregalVorkathVorkath implements Native950BossEncounter {
    enum Action { AUTO, ICE_BREATH, POOLS, BARRAGE, DRAGONFIRE }
    /** Ice Barrage flight: NONE on the ground; TAKEOFF visible; AWAY hidden; DESCENT visible until touchdown. */
    enum Flight { NONE, TAKEOFF, AWAY, DESCENT }

    final Native950BZemouregalVorkathFight fight;
    Native950BossFight f;
    int step, dragonfires;
    long awayUntil = -1, stunnedUntil, hideAt, touchdownAt;
    int shotDownDamage = -1;
    boolean turning;
    Flight flight = Flight.NONE;
    final List<Action> rotation = new ArrayList<Action>();

    Native950BZemouregalVorkathVorkath(Native950BZemouregalVorkathFight fight) { this.fight = fight; }

    /** Flying for the Ice Barrage (take-off, away or descending): untargetable, no attacks, Zemouregal's barrier lifted. */
    boolean away() { return flight != Flight.NONE; }
    /** Out of the arena in the sky: hidden from every viewer. */
    boolean hidden() { return flight == Flight.AWAY; }

    public void attached(Native950BossFight f) {
        this.f = f;
        f.setDefences(Native950BossProfiles.defences(Native950BZemouregalVorkath.KEY, Native950BZemouregalVorkathFight.VORKATH));
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        f.setProfile(fight.scaled(Native950BZemouregalVorkathFight.VORKATH, fight.scaledPlayers), false);
        phaseChanged();
        f.setNextAttack(fight.A.cooldownTicks("Auto attack"));
    }

    void phaseChanged() {
        rotation.clear(); step = 0; dragonfires = 0;
        rotation.addAll(rotation(fight.phase, fight.c("vorkathAutosPerCycle")));
    }

    /** The Vorkath action loop of a phase (phase 3 is the wiki's published loop; phases 1-2 APPROXIMATED). */
    static List<Action> rotation(int phase, int autos) {
        List<Action> r = new ArrayList<Action>();
        int few = Math.max(1, autos / 2);
        if (phase <= 1) { for (int i = 0; i < autos; i++) r.add(Action.AUTO); r.add(Action.ICE_BREATH); }
        else if (phase == 2) {
            for (int i = 0; i < autos; i++) r.add(Action.AUTO); r.add(Action.ICE_BREATH);
            for (int i = 0; i < few; i++) r.add(Action.AUTO); r.add(Action.POOLS);
        } else {
            r.add(Action.AUTO); r.add(Action.AUTO); r.add(Action.BARRAGE); r.add(Action.AUTO); r.add(Action.DRAGONFIRE);
            Action[] rest = {Action.ICE_BREATH, Action.POOLS, Action.DRAGONFIRE, Action.ICE_BREATH, Action.POOLS};
            for (Action a : rest) { for (int i = 0; i < few; i++) r.add(Action.AUTO); r.add(a); }
        }
        return r;
    }

    public boolean move(Native950BossFight f) { return true; }
    /**
     * In the sky nobody stays engaged with him (he is not drawn), yet the flight must run to its return, and after it he attacks
     * "all players" in the arena again whether or not anyone re-engaged ({@link #tick} still needs players in the arena).
     */
    public boolean wantsIdleTicks(Native950BossFight f) { return fight.stage == Native950BZemouregalVorkathFight.Stage.BOSS && !fight.vorkathGone; }
    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        List<Player> inArena = fight.arenaPlayers();
        if (current != null && inArena.contains(current)) return current;
        return inArena.isEmpty() ? null : f.nearest(inArena);
    }

    public boolean tick(Native950BossFight f) {
        if (fight.stage != Native950BZemouregalVorkathFight.Stage.BOSS || fight.vorkathGone) return false;
        if (away()) { flightTick(f); return false; }
        fight.checkPhase();
        if (f.now() < f.nextAttackTick() || f.now() < stunnedUntil) return false;
        if (fight.zemouregalScript != null && f.now() < fight.zemouregalScript.siphonUntil) return false;   // Blood Siphon: "neither will directly attack"
        List<Player> targets = fight.arenaPlayers();
        if (targets.isEmpty()) return false;
        Action action = rotation.get(step % rotation.size());
        step++;
        f.setNextAttack(f.profile().attackSpeed);
        if (targets.size() > 0 && f.target() == null) f.setTarget(targets.get(0));
        if (f.target() != null) f.face(f.target());   // back from Zemouregal after a turn
        switch (action) {
            case AUTO: auto(f, targets); break;
            case ICE_BREATH: iceBreath(f, targets); break;
            case POOLS: pools(f, targets); break;
            case BARRAGE: barrage(f); break;
            case DRAGONFIRE: dragonfire(f, targets); break;
        }
        return false;
    }

    /** Vorkath's damage "will increase via the power meter" (APPROXIMATED as linear in the meter). */
    Native950BossAttack powered(String name, int base) { return Native950BZemouregalVorkathZemouregal.scaled(fight.A.attack(name), fight.power / (double) base * fight.storyFactor()); }
    Native950BossAttack attack(String name) { return Native950BZemouregalVorkathZemouregal.scaled(fight.A.attack(name), fight.storyFactor()); }

    void auto(Native950BossFight f, List<Player> targets) {
        fight.event("auto");
        Native950BZemouregalVorkathVisuals.animate(f, "vorkath.auto");
        Native950BossAttack a = powered("Auto attack", fight.c("autoPowerBase"));
        for (Player p : targets) { f.hitLater(p, a, a.telegraphTicks()); fight.empower(p); }
    }

    void dragonfire(Native950BossFight f, List<Player> targets) {
        fight.event("dragonfire");
        dragonfires++;
        Native950BZemouregalVorkathVisuals.animate(f, "vorkath.dragonfire");
        Native950BossAttack a = powered(fight.hard() ? "Dragon breath (hard)" : "Dragon breath", fight.c("dragonfirePowerBase"));
        for (Player p : targets) { f.hitLater(p, a, a.telegraphTicks()); fight.empower(p); }
        f.setNextAttack(Math.max(f.profile().attackSpeed, fight.c("dragonfireTicks")));
        // P3: the first dragonfire comes "in conjunction with Spikes"; the one after the pools brings Death Skulls.
        if (fight.zemouregalScript != null) fight.zemouregalScript.signal(dragonfires % 2 == 1 ? Native950BZemouregalVorkathZemouregal.Special.BONE_SPIKES : Native950BZemouregalVorkathZemouregal.Special.DEATH_SKULLS);
    }

    /**
     * Zonal Ice Breath (animation 35699, 13 ticks: hover, breath, slam): the first set of 3x3 spikes (it stuns) is marked under
     * every player {@code iceBreathWindupTicks} into the hover and erupts after its telegraph; the second set is marked
     * {@code iceWaveTicks} later where the players then stand; the slam lands on {@code iceSlamTicks}, when the dragon comes down.
     */
    void iceBreath(Native950BossFight f, List<Player> targets) {
        fight.event("icebreath");
        Native950BZemouregalVorkathVisuals.animate(f, "vorkath.icebreath");
        int windup = fight.c("iceBreathWindupTicks"), wave = fight.c("iceWaveTicks");
        fight.battle.after(windup, "vorkath ice spikes 1", b -> spikes(f, true));
        fight.battle.after(windup + wave, "vorkath ice spikes 2", b -> spikes(f, false));
        int slamTelegraph = fight.A.telegraphTicks("Ice slam");
        fight.battle.after(Math.max(0, fight.c("iceSlamTicks") - slamTelegraph), "vorkath ice slam", b -> {
            if (!fight.vorkathGone && fight.stage == Native950BZemouregalVorkathFight.Stage.BOSS) f.tileHit(slamTiles(f), attack("Ice slam"), slamTelegraph);
        });
        for (Player p : targets) fight.empower(p);
        f.setNextAttack(Math.max(fight.c("iceSlamTicks") + 1, fight.c("iceBreathTicks")));
        if (fight.zemouregalScript != null) fight.zemouregalScript.signal(fight.phase >= 3 ? Native950BZemouregalVorkathZemouregal.Special.VOLLEY : Native950BZemouregalVorkathZemouregal.Special.BONE_SPIKES);
    }

    /** One set of ice spikes: a 3x3 area under every player in the arena, telegraphed on the ground, erupting on landing. */
    void spikes(Native950BossFight f, boolean first) {
        if (fight.vorkathGone || fight.stage != Native950BZemouregalVorkathFight.Stage.BOSS) return;
        String name = first ? "Ice spikes (first)" : "Ice spikes", set = first ? "vorkath.icespikes.first." : "vorkath.icespikes.second.";
        int radius = fight.c("iceSpikesRadius"), telegraph = fight.A.telegraphTicks(name);
        final List<WorldTile> tiles = new ArrayList<WorldTile>();
        for (Player p : fight.arenaPlayers()) tiles.add(new WorldTile(p));
        for (WorldTile t : tiles) f.areaHit(t, radius, attack(name), telegraph);
        Native950BZemouregalVorkathVisuals.tiles(f, tiles, set + "warning");
        fight.battle.after(telegraph, "vorkath ice spikes erupt", b -> {
            if (fight.stage != Native950BZemouregalVorkathFight.Stage.BOSS) return;
            Native950BZemouregalVorkathVisuals.tiles(f, tiles, set + "burst");
            Native950BZemouregalVorkathVisuals.tiles(f, tiles, set + "shards");
        });
    }

    List<WorldTile> slamTiles(Native950BossFight f) {
        List<WorldTile> out = new ArrayList<WorldTile>();
        int r = fight.c("iceSlamRadius"), size = Math.max(1, f.npc().getSize());
        for (int x = f.npc().getX() - r; x < f.npc().getX() + size + r; x++)
            for (int y = f.npc().getY() - r; y < f.npc().getY() + size + r; y++) out.add(new WorldTile(x, y, f.npc().getPlane()));
        return out;
    }

    void pools(Native950BossFight f, List<Player> targets) {
        fight.event("pools");
        Native950BZemouregalVorkathVisuals.animate(f, "vorkath.pools");
        List<WorldTile> tiles = new ArrayList<WorldTile>();
        int count = fight.c("poolTiles");
        for (Player p : targets) {
            tiles.add(new WorldTile(p));
            for (int i = 1; i < count; i++) tiles.add(new WorldTile(p.getX() + fight.battle.random().between(-3, 3), p.getY() + fight.battle.random().between(-3, 3), p.getPlane()));
            fight.empower(p);
        }
        fight.addPools(tiles);
        f.setNextAttack(Math.max(f.profile().attackSpeed, fight.c("poolsTicks")));
        if (fight.zemouregal != null && !fight.zemouregal.isDead()) fight.say(fight.zemouregal, fight.pick(Native950BZemouregalVorkathFight.POOL_LINES));
        if (fight.phase >= 3 && fight.zemouregalScript != null) fight.zemouregalScript.signal(Native950BZemouregalVorkathZemouregal.Special.BLOOD_SIPHON);
    }

    /** P3: Vorkath flies out of the arena; the ballista shoots him down on his return, otherwise the arena-wide barrage lands. */
    void barrage(Native950BossFight f) {
        fight.event("barrage");
        flight = Flight.TAKEOFF;
        Native950BZemouregalVorkathVisuals.animate(f, "vorkath.takeoff");
        hideAt = f.now() + fight.c("takeoffTicks");
        awayUntil = f.now() + fight.c("barrageAwayTicks");
        f.setUntargetable(true);
        fight.ballistaPrimed = false;
        if (fight.zemouregal != null && !fight.zemouregal.isDead()) fight.say(fight.zemouregal, fight.pick(Native950BZemouregalVorkathFight.BARRAGE_LINES));
        // "A set of minions are guaranteed to spawn before Vorkath returns."
        if (fight.minionsAllowed()) fight.summonMinions(true);
    }

    /** One tick of the Ice Barrage flight (in Vorkath's own step, so the barrage lands on the tick it is cast). */
    void flightTick(Native950BossFight f) {
        long now = f.now();
        if (flight == Flight.TAKEOFF && now >= hideAt) flight = Flight.AWAY;
        if (flight == Flight.AWAY && now >= awayUntil) { land(f); return; }
        if (flight != Flight.DESCENT) return;
        if (strikeAt >= 0 && now >= strikeAt) { strikeAt = -1; if (shotDown) shot(f); else cast(f); }
        if (now >= touchdownAt) touchdown(f);
    }
    long strikeAt = -1;
    boolean shotDown;

    /** Back over the arena: visible again. Shot down by a prepared ballista, or the barrage is cast from the air. */
    void land(Native950BossFight f) {
        flight = Flight.DESCENT;
        shotDown = fight.ballistaPrimed;
        if (shotDown) {
            fight.ballistaPrimed = false;
            Native950BZemouregalVorkathVisuals.animate(f, "vorkath.shotdown");
            fight.event("shotdown");
            strikeAt = f.now() + fight.c("shotDownHitTicks");
            touchdownAt = f.now() + fight.c("shotDownCrashTicks");
            stunnedUntil = f.now() + fight.c("ballistaStunTicks");
            f.setNextAttack(fight.c("ballistaStunTicks"));
        } else {
            Native950BZemouregalVorkathVisuals.animate(f, "vorkath.barrage");
            strikeAt = f.now() + fight.c("barrageCastTicks");
            touchdownAt = f.now() + fight.c("barrageLandTicks");
            f.setNextAttack(Math.max(fight.c("barrageLandTicks"), fight.c("barrageTicks")));
        }
    }
    /** The prepared ballista bolt strikes him in mid-air (10,000, "stuns it briefly"). */
    void shot(Native950BossFight f) {
        Native950BossFight source = fight.zemouregal == null ? null : fight.battle.fight(fight.zemouregal);
        f.setUntargetable(false);   // the bolt strikes him in the air; he stays untargetable until he crashes
        try { if (source != null) shotDownDamage = source.damageNpc(f.npc(), fight.c("ballistaDamage"), com.rs.game.Hit.HitLook.RANGE_DAMAGE) * 10; }
        finally { if (away()) f.setUntargetable(true); }
        if (fight.zemouregal != null && !fight.zemouregal.isDead()) fight.say(fight.zemouregal, fight.pick(Native950BZemouregalVorkathFight.SHOT_DOWN_LINES));
    }
    /** The unanswered Ice Barrage: arena-wide magic from the air. */
    void cast(Native950BossFight f) {
        fight.event("icebarrage");
        Native950BossAttack a = attack("Ice barrage");
        for (Player p : fight.arenaPlayers()) { f.hit(p, a); fight.empower(p); }
    }

    /** "upon landing (or crash-landing), can be targeted" */
    void touchdown(Native950BossFight f) {
        flight = Flight.NONE;
        awayUntil = -1;
        f.setUntargetable(false);
    }

    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        int shielders = fight.shielders();
        if (shielders > 0) hit.setLifePoints(hit.lifePoints() * Math.max(0, 1 - shielders * fight.c("shielderReduction") / 100.0));
    }

    /** Phases 1-2 cannot end Vorkath; at 0 LP in phase 3 he flies off (phase 4). */
    public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (fight.phase < 3) return 1;
        fight.battle.after(0, "vorkath flees", b -> fight.vorkathFlees());
        return 1;
    }
}

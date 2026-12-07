package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950BZamorakRules.Mode;
import com.rs.game.player.client.Native950BZamorakRules.Special;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BOSSES10 zamorak: one Zamorak, Lord of Chaos encounter inside its instance (the boss's encounter and the battle
 * script). Wiki structure (Strategies rev 37163315, dossier section 5): six pre-fight channellers -> phases 1-6 (grey
 * bar -> rune pad -> red bar -> green bar to the next threshold -> "HEED MY CALL!" + channeler in Infernus) -> at 100 %+
 * enrage the phase-7 last stand in Infernus -> banishment, World Guardian's treasure.
 *
 * <p>The secondary (grey/red) bar is a counter of this class: while it is up, player hits are absorbed by it (the splat
 * shows, Zamorak's life points do not move - wiki "Secondary Health Bar"). The boss HUD cannot show it (DECISIONS #5,
 * LIMIT); its state changes are announced with the wiki transcript lines.
 */
final class Native950BZamorakFight implements Native950BossEncounter, Native950BossBattle.Script {
    enum Stage { PREFIGHT, FIGHT, LAST_STAND, DONE }
    enum Bar { NONE, GREY, RED, GREEN }

    static final int BOSS = 23762, DORMANT = 23164, CHANNELLER = 29295, WITCH = 25650, DEMON = 25086,
            LIFEWEAVER = 29229, PROTECTOR = 29230, RUNE = 29231, SWORD = 23965, TREASURE = 124310, PORTAL = 124299;
    static final int SEQ_DESTRUCTION = 34903, SEQ_TOMB = 34904, SEQ_CAGE = 34905, SEQ_FLAMES = 34910, SEQ_DECIMATE = 34911;
    static final String[] PAD_LINES = {null,
        "That's your plan? The Edicts? HA!",
        "You actually think that this will work, don't you? That Guthix's old tricks will stop me again?",
        "This is no longer amusing. Mortals should not play with power meant for gods.",
        "This has gone on long enough. It's time you learn your place, vermin.",
        "You dare defy me? I, who commanded the greatest armies in history? I, who laid low Zaros?"};
    static final String[] KILL_LINES = {"So eager to meet your end.", "Die. And be forgotten.", "The weak will be culled.", "Worthless, as expected."};

    final Native950BZamorak module;
    final Native950BossInstances.Session session;
    final Native950BossBattle battle;
    final Mode mode;
    final int enrage;
    final Native950BossAttacks table = Native950BZamorakRules.table();
    final Native950BZamorakMechanics mech;

    int team = 1;
    Stage stage = Stage.PREFIGHT;
    Bar bar = Bar.NONE;
    int phase;                 // 0 before the first pad, then 1..6
    int phaseOneLp, shieldLp, shieldMax;
    long greyStart;
    boolean atThreshold;
    NPC boss, dormant, sword;
    Native950BossFight fight;
    final List<NPC> channellers = new ArrayList<NPC>();
    long startTick = -1;
    int epoch;
    final java.util.Set<String> started = new java.util.HashSet<String>();

    // special rotation
    Special lastSpecial;
    int autosToSpecial = -1;
    int autosSinceSpecial, autosAtGrey;
    long pauseUntil;

    Native950BZamorakFight(Native950BZamorak module, Native950BossInstances.Session session, Native950BossBattle battle, Mode mode, int enrage) {
        this.module = module; this.session = session; this.battle = battle; this.mode = mode; this.enrage = mode == Mode.HARD ? enrage : 0;
        this.mech = new Native950BZamorakMechanics(this);
    }

    // ================================================================= geometry and membership
    long now() { return Native950BossClock.now(); }
    int c(String name) { return table.constant(name); }
    WorldTile tile(WorldTile source) { return battle.tile(source); }
    WorldTile source(WorldTile t) { return battle.instance() == null ? new WorldTile(t) : Native950BossAreas.sourceOf(battle.instance(), t); }
    boolean in(Native950BossAreas.Area area, WorldTile t) { WorldTile s = t == null ? null : source(t); return s != null && area.contains(s); }
    boolean inCrater(Player p) { return live(p) && in(Native950BZamorakArena.CRATER, p); }
    boolean inInfernus(Player p) { return live(p) && in(Native950BZamorakArena.INFERNUS, p); }
    boolean inLastStand(Player p) { return live(p) && in(Native950BZamorakArena.LAST_STAND, p); }
    boolean live(Player p) {
        return p != null && !p.hasFinished() && !p.isDead() && battle.instance() != null && !battle.instance().released()
            && Native950Instances.of(p) == battle.instance();
    }
    List<Player> members() {
        List<Player> out = new ArrayList<Player>();
        for (Player p : session.members()) if (live(p)) out.add(p);
        return out;
    }
    List<Player> crater() { List<Player> out = new ArrayList<Player>(); for (Player p : members()) if (inCrater(p)) out.add(p); return out; }
    List<Player> infernus() { List<Player> out = new ArrayList<Player>(); for (Player p : members()) if (inInfernus(p)) out.add(p); return out; }
    List<Player> lastStand() { List<Player> out = new ArrayList<Player>(); for (Player p : members()) if (inLastStand(p)) out.add(p); return out; }
    void tell(String text) { for (Player p : members()) p.sendMessage(text); }
    boolean complete() { return stage == Stage.DONE; }
    boolean open() { return !battle.closed() && stage != Stage.DONE; }

    // ================================================================= set-up (spec.onBuilt)
    void build() {
        dormant = battle.place(DORMANT, Native950BZamorakArena.BOSS_HOME);
        sword = battle.place(SWORD, Native950BZamorakArena.SWORD);
        team = Math.max(1, Math.min(5, session.members().size()));
        for (WorldTile pad : Native950BZamorakArena.PADS) channellers.add(battle.spawn(CHANNELLER, pad, profile(CHANNELLER, Native950BZamorakRules.channellerLp(team)), new Native950BZamorakAdds.Channeller(this)));
        battle.setScript(this);
        battle.setManualCredit(true);
        battle.setRecordTime(true);
        battle.setAddRewards(WITCH, Native950BossBattle.AddRewards.NONE);   // "the witch in the fight does not award drops" (Chaos witch channeler)
        battle.setLootPolicy(Native950BossLoot.Policy.custom((b, killed, kit) -> Native950BZamorakRewards.allocate(this, kit)));
        battle.setState(this);
    }

    Native950NpcCombatProfile profile(int id, int lp) {
        return Native950BossProfiles.derive(Native950BZamorakRules.KEY, id, new Native950BossProfiles.Scale().lifePoints(Math.max(10, lp)));
    }

    /** A late joiner before the start raises the channellers' pool by 7,500 each (wiki). */
    void rescaleTeam() {
        if (stage != Stage.PREFIGHT) return;
        int now = Math.max(1, Math.min(5, session.members().size()));
        if (now <= team) return;
        team = now;
        for (NPC n : channellers) {
            Native950BossFight f = battle.fight(n);
            if (f != null && !n.isDead()) f.setProfile(profile(CHANNELLER, Native950BZamorakRules.channellerLp(team)), true);
        }
    }

    void channellerDied(NPC n) {
        channellers.remove(n);
        if (stage != Stage.PREFIGHT) return;
        for (NPC other : channellers) if (!other.isDead() && !other.hasFinished()) return;
        startFight();
    }

    void startFight() {
        if (stage != Stage.PREFIGHT) return;
        team = Math.max(1, Math.min(5, members().size()));
        phaseOneLp = Native950BZamorakRules.phaseOneLp(mode, enrage, team);
        if (dormant != null) battle.remove(dormant);
        dormant = null;
        boss = battle.spawn(BOSS, Native950BZamorakArena.BOSS_HOME, profile(BOSS, phaseOneLp), this);
        stage = Stage.FIGHT;
        startTick = now();
        for (Player p : members()) started.add(p.getUsername().toLowerCase(java.util.Locale.ROOT));
    }

    boolean participated(Player p) { return p != null && started.contains(p.getUsername().toLowerCase(java.util.Locale.ROOT)); }

    // ================================================================= boss encounter
    public void attached(Native950BossFight f) {
        if (f.npc().getId() != BOSS) return;
        boss = f.npc();
        fight = f;
        Native950BossHud.track(battle, boss, 46256);
        Native950BossHud.enrage(battle, enrage);
        Native950BossHud.phase(battle, 0);
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        f.setDefences(Native950BossProfiles.defences(Native950BZamorakRules.KEY, BOSS));
        Native950BZamorakVoice.say(this, "You made it. But this is as far as you go.");   // BOSSAUTH zamorak: + voice 54903
        battle.startClock();
        enterGrey(true);
        f.setNextAttack(c("autoSpeed"));
    }
    public boolean wantsIdleTicks(Native950BossFight f) { return true; }
    public boolean aggressive(Native950BossFight f) { return true; }
    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        if (stage == Stage.LAST_STAND) { List<Player> here = lastStand(); if (current != null && here.contains(current)) return current; return here.isEmpty() ? null : f.nearest(here); }
        List<Player> arena = crater();
        if (current != null && arena.contains(current)) return current;
        return arena.isEmpty() ? null : f.nearest(arena);
    }
    public boolean move(Native950BossFight f) { if (f.target() != null) f.face(f.target()); return true; }   // he stays over the crater
    public boolean provokable(Native950BossFight f, Player p) { return true; }

    public boolean tick(Native950BossFight f) {
        if (f != fight || !open()) return false;
        if (stage == Stage.LAST_STAND) { mech.lastStandTick(); return false; }
        if (mech.last != Native950BZamorakMechanics.Last.NONE) return false;
        if (mech.busy() || now() < pauseUntil || now() < f.nextAttackTick()) return false;
        if (crater().isEmpty()) return false;
        boolean shield = bar == Bar.GREY || bar == Bar.RED;
        if (bar != Bar.GREY && autosToSpecial == 0 && phase >= 1) {
            special();
            return false;
        }
        int cadence = shield ? c("autoSpeedShield") : c("autoSpeed");
        auto(cadence, true);
        autosSinceSpecial++;
        if (autosToSpecial > 0) autosToSpecial--;
        f.setNextAttack(cadence);
        return false;
    }

    /**
     * Magic (left-hand fireball) or ranged (right-hand spikes); "will hit all players in a 15-tile range from him".
     * BOSSES10-VIS: the cast (sequence + hand effect of the cadence's speed variant) plays on this tick and each target's
     * fireball / spikes arrive on the tick the hit lands ({@link Native950BZamorakVisuals#autoProjectile}).
     */
    void auto(int cadence, boolean animate) {
        boolean magic = battle.random().chance(0.5);
        String name = magic ? "Magic auto-attack" : "Ranged auto-attack";
        int land = table.telegraphTicks(name);
        if (animate) Native950BZamorakVisuals.autoCast(fight, magic, cadence);
        for (Player p : crater()) if (fight.distance(p) <= c("autoRangeTiles")) {
            fight.hitLater(p, mech.attack(name), land);
            Native950BZamorakVisuals.autoProjectile(fight, p, magic, cadence, land);
        }
    }

    void special() {
        Special s = Native950BZamorakRules.next(lastSpecial, phase);
        lastSpecial = s;
        autosSinceSpecial = 0;
        autosToSpecial = bar == Bar.GREEN ? c("greenBetweenSpecials") : c("redBetweenSpecials");
        switch (s) {
            case FLAMES: mech.flames(); break;
            case TOMB: mech.tomb(); break;
            case CAGE: mech.cage(bar == Bar.RED); break;
            case DECIMATE: mech.decimate(false); break;
            case DESTRUCTION: mech.destruction(); break;
        }
        fight.setNextAttack(bar == Bar.RED ? c("autoSpeedShield") : c("autoSpeed"));
    }

    // ================================================================= health bars
    void enterGrey(boolean opening) {
        bar = Bar.GREY;
        shieldMax = Native950BZamorakRules.greyLp(enrage, team);
        shieldLp = shieldMax;
        greyStart = now();
        atThreshold = false;
        if (!opening) {
            Native950BZamorakVoice.say(this, "HEED MY CALL!");
            tell("Zamorak enters a stage of rage... Drawing upon the power of the corrupt edicts.");
            tell("<col=ff0000>Zamorak begins to draw power and energy from something within Infernus.</col>");
            mech.summonWitch();
        }
    }

    /** A rune pad finished charging: the grey bar turns red with whatever it has left; the next phase begins. */
    void padCharged(int pad, Player by) {
        phase++;
        bar = Bar.RED;
        autosToSpecial = Native950BZamorakRules.firstRedSpecialAfter(phase, autosAtGrey);
        pauseUntil = now() + c("padPauseTicks");
        epoch++;
        if (phase >= 2 && phase - 1 < PAD_LINES.length) Native950BZamorakVoice.say(this, PAD_LINES[phase - 1]);
    }

    void enterGreen() {
        bar = Bar.GREEN;
        shieldLp = 0;
        autosToSpecial = c("greenFirstSpecial");
    }

    int floor() { return Native950BZamorakRules.phaseFloor(phaseOneLp, Math.max(1, phase)); }

    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (f != fight) return;
        double lp = hit.lifePoints();
        if (!open() || stage == Stage.PREFIGHT) { hit.setLifePoints(0); return; }
        lp = mech.outgoing(hit.source(), lp, true);
        if (stage == Stage.LAST_STAND) { hit.setLifePoints(mech.stumbling() ? lp : 0); return; }
        if (bar == Bar.GREY || bar == Bar.RED) {
            lp = Math.min(lp, c("shieldDamageCap"));
            shieldLp = (int) Math.max(0, shieldLp - Math.round(lp));
            hit.setLifePoints(lp);
            hit.absorb();
            mech.decimateDamage(hit.source(), lp);
            if (bar == Bar.RED && shieldLp <= 0) enterGreen();
            return;
        }
        if (bar != Bar.GREEN || lp <= 0) { hit.setLifePoints(lp); return; }
        mech.decimateDamage(hit.source(), lp);
        if (phase < 6) {
            int floor = floor();
            if (atThreshold) { hit.setLifePoints(0); heed(); return; }
            if (f.lifePoints() - lp <= floor) { lp = Math.max(0, f.lifePoints() - floor); atThreshold = true; }
        }
        hit.setLifePoints(lp);
    }

    /** "To trigger the next phase, Zamorak must reach the damage threshold and then be successfully hit again" (Nex-like). */
    void heed() {
        if (bar != Bar.GREEN) return;
        epoch++;
        autosAtGrey = autosSinceSpecial;
        mech.cancelSpecials();
        enterGrey(false);
    }

    public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (f != fight) return 0;
        if (stage == Stage.FIGHT) {
            if (phase < 6 || bar != Bar.GREEN) return Math.max(1, floor());
            if (mode == Mode.HARD && enrage >= c("enragePhase7")) { mech.startLastStand(); return 1; }
            return 0;
        }
        if (stage == Stage.LAST_STAND) return 0;
        return 1;
    }

    public void died(Native950BossFight f, Player credited) {
        if (f != fight || stage == Stage.DONE) return;
        Native950BZamorakVisuals.defeat(f);   // BOSSES10-VIS: staggers, then leaps for the portal (seq 34913 + spot 7745)
        banish(credited);
    }

    void banish(Player credited) {
        stage = Stage.DONE;
        Native950BossHud.close(battle);
        epoch++;
        mech.clearAll();
        Native950BZamorakVoice.say(this, "NO GIELINOR WILL BURN! CHAOS WILL RAIN!");
        long ticks = battle.elapsedTicks();
        List<Player> team = members();
        for (Player p : team) if (!inCrater(p)) p.setNextWorldTile(tile(Native950BZamorakArena.ARRIVAL));
        battle.placeObject(TREASURE, 10, 0, Native950BZamorakArena.TREASURE, 0);
        Native950BZamorakRewards.completed(this, team, ticks);
        battle.creditKill(boss, credited);
    }

    public void playerDied(Native950BossFight f, Player p) {
        if (f == fight && open()) Native950BZamorakVoice.say(this, KILL_LINES[battle.random().between(0, KILL_LINES.length - 1)]);
        mech.forget(p);
    }
    public void left(Native950BossFight f, Player p, Native950BossFight.Leave why) { if (why == Native950BossFight.Leave.LOGOUT) mech.forget(p); }
    public void statusApplied(Native950BossFight f, Player source, Native950BossFight.StatusKind kind, int ticks) {
        if (f == fight && kind == Native950BossFight.StatusKind.STUN) mech.decimateStun(source);
    }

    // ================================================================= battle script (every tick after the fighters)
    public void tick(Native950BossBattle b) {
        if (battle.closed()) return;
        if (open()) Native950BossHud.phase(battle, stage == Stage.LAST_STAND ? 6 : Math.max(0, phase - 1));
        rescaleTeam();
        if (stage == Stage.FIGHT && bar == Bar.GREY) regenerate();
        mech.tick();
        hudBars();
        mech.buffs(stage == Stage.DONE);   // BOSSAUTH zamorak: buff-bar entries
    }

    /**
     * BOSSAUTH zamorak: the second health bar on the retail boss bar (HUD struct 46256). Strategies "Secondary Health Bar":
     * "Zamorak possesses two health bars; his actual health and a secondary red or grey bar"; patch notes 23 Sep 2024 "Fixed
     * an issue that was preventing Zamorak's health UI from appearing red." The cache draws it as bar 3 (CS2 17545: varbits
     * 53297/53298 replace the life bar while both are above 0, coloured by struct 46256 param 8861 = 0xFF3737 red, or by varp
     * 10945). Grey = the override {@link Native950BZamorakVisuals#GREY_BAR} (INFERRED: param 8861's own default colour).
     * Phase 7 (Transcript): "A red bar showing how much damage Zamorak's charged attack will do also replaces his current life
     * points bar" while he charges (charge / the 100,000 cap) and "Zamorak's life points bar returns" once severed.
     */
    void hudBars() {
        if (fight == null || battle.closed() || stage == Stage.PREFIGHT || stage == Stage.DONE) return;
        if (stage == Stage.LAST_STAND) {
            boolean charging = mech.last == Native950BZamorakMechanics.Last.CHARGING;
            Native950BossHud.thirdColour(battle, -1);
            Native950BossHud.bar(battle, 3, charging ? mech.charge : 0, charging ? c("phase7ChargeCap") : 0);
            return;
        }
        boolean shield = bar == Bar.GREY || bar == Bar.RED;
        Native950BossHud.thirdColour(battle, bar == Bar.GREY ? Native950BZamorakVisuals.GREY_BAR : -1);
        Native950BossHud.bar(battle, 3, shield ? shieldLp : 0, shield ? shieldMax : 0);
    }

    /** Grey bar: "rapidly heal for small amounts of health every tick, slowly increasing over time" (APX-zamorak-11). */
    void regenerate() {
        if (shieldLp >= shieldMax) return;
        long elapsed = now() - greyStart;
        double permille = c("greyHealPermille") + elapsed * c("greyHealGrowthTenthPermille") / 10.0;
        if (enrage >= c("enrageGreyHarder")) permille *= 1.0 + (enrage - c("enrageGreyHarder")) / 100.0;
        shieldLp = (int) Math.min(shieldMax, shieldLp + Math.max(1, Math.round(shieldMax * permille / 1000.0)));
    }

    public void closed(Native950BossBattle b) { epoch++; mech.clearAll(); }

    String describe() {
        return "stage=" + stage + " phase=" + phase + " bar=" + bar + " shield=" + shieldLp + "/" + shieldMax
            + (fight == null ? "" : " lp=" + fight.lifePoints() + "/" + fight.maxLifePoints()) + " enrage=" + enrage + " mode=" + mode + " team=" + team;
    }

    // ---- small helpers used by the mechanics
    Map<Player, Integer> snapshot(Map<Player, Integer> m) { return Collections.unmodifiableMap(new LinkedHashMap<Player, Integer>(m)); }
    static <K, V> Map<K, V> identity() { return new IdentityHashMap<K, V>(); }
    Hit.HitLook look() { return Hit.HitLook.REGULAR_DAMAGE; }
}

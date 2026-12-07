package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;
// BOSSES10 visuals pass: sequences, spot animations and the lightning-bolt NPC, each with its grade and evidence
import static com.rs.game.player.client.Native950BKerapacVisuals.*;

/**
 * Kerapac, the bound (BOSSES10, module 146): one colosseum fight - the drain start, the phase 1-3 rotation (autos,
 * Shatter, Jumping Slam with its root, Lightning Strike), the time-thread echoes that replay the previous phases, the
 * phase transitions, normal-mode phase 4 (Kerapac's Fury) and the hard-mode tears; hard-mode phase 4 lives in
 * {@link Native950BKerapacTimeThreads}. Wiki: "Kerapac, the bound" 37182367 and "/Strategies" 37174287; every number is an
 * {@code attacks.tsv} row (see {@link Native950BKerapacMechanics}). Geometry is kept in SOURCE coordinates of the colosseum
 * map and mapped through the battle's instance.
 */
final class Native950BKerapacEncounter implements Native950BossEncounter, Native950BossBattle.Script {
    static final Native950BossAttacks A = Native950BKerapacMechanics.A;
    static final int KERAPAC = 28069, FLYER = 28068, ECHO = 28070, TEAR = 28072;
    /** Arena box (source): the colosseum floor circle x 334..366, y 142..177 (floor probe of map square 1282). */
    static final int MIN_X = 334, MIN_Y = 142, MAX_X = 366, MAX_Y = 177;
    /** Landing zone south-west corner (centre 350,159 = the drain; APPROXIMATED, APX-kerapac-drain). */
    static final int[] LANDING = {349, 158};
    /** Hard-mode phase 4: "fly to the eastern edge of the arena" (south-west corner; APPROXIMATED). */
    static final int[] EAST_EDGE = {362, 158};
    static final String[] SLAM_LINES = {"You will break beneath me.", "I will put you in your place."};
    static final String[] KILL_LINES = {"Pitiful.", "Inevitable.", "We will all be free.", "Your timeline ends here."};
    /** The voice of KILL_LINES[line]; "Pitiful." and "Your timeline ends here." have two in-game takes. */
    int killVoice(int line) {
        switch (line) {
            case 0: return VOICE_PITIFUL[battle.random().between(0, 1)];
            case 1: return VOICE_INEVITABLE;
            case 2: return VOICE_FREE;
            default: return VOICE_TIMELINE[battle.random().between(0, 1)];
        }
    }

    final Native950BKerapac module;
    final Native950BossBattle battle;
    final boolean hard;
    NPC flyer, npc;
    Native950BossFight fight;
    /** 0 = waiting at the drain, 1..4 = fight phases. */
    int phase, stepIndex, epoch, fury, startPlayers = 1;
    boolean transition, complete, armed;
    Player tank;
    long busyUntil;
    // Jumping Slam
    int slam, rootHits;
    boolean rooted;
    long rootUntil, nextRootHit;
    // time threads: one recorded pattern per completed phase (1-3), replayed by echoes
    final List<Pattern> patterns = new ArrayList<Pattern>();
    Pattern current = new Pattern();
    final List<NPC> echoes = new ArrayList<NPC>();
    final List<Tear> tears = new ArrayList<Tear>();
    final List<Wall> walls = new ArrayList<Wall>();
    final Set<Player> shatterStunned = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
    final Map<Player, Warp> warps = new IdentityHashMap<Player, Warp>();
    final Set<Player> achievementLightning = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
    final Set<Player> achievementWarp = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
    final Set<Player> achievementThread = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
    long nextTearPulse;
    Native950BKerapacTimeThreads threads;
    /** Last special performed (tests, describe). */
    String lastSpecial = "";

    static final class Pattern {
        int[] shatterAt, shatterTear, slamStart;
        final List<int[]> slams = new ArrayList<int[]>();
    }
    static final class Tear { final NPC npc; final boolean fighter; Tear(NPC n, boolean f) { npc = n; fighter = f; } }
    static final class Wall { final int side; final long start; Wall(int s, long t) { side = s; start = t; } }
    static final class Warp { WorldTile tile; int hp, prayer, adrenaline; long due = -1, cooldownUntil, lastClick = Long.MIN_VALUE / 2; boolean active; }

    Native950BKerapacEncounter(Native950BKerapac module, Native950BossBattle battle) {
        this.module = module; this.battle = battle; this.hard = battle.hardMode();
    }

    // ------------------------------------------------------------------ helpers

    long now() { return Native950BossClock.now(); }
    WorldTile real(int x, int y) { return battle.tile(new WorldTile(x, y, 0)); }
    WorldTile real(int[] xy) { return real(xy[0], xy[1]); }
    int[] src(WorldTile t) {
        if (t == null) return null;
        WorldTile s = battle.instance() == null ? t : Native950BossAreas.sourceOf(battle.instance(), t);
        return s == null ? null : new int[]{s.getX(), s.getY()};
    }
    int[] sw() { return src(npc); }
    int[] centre() { int[] s = sw(); return new int[]{s[0] + 1, s[1] + 1}; }
    boolean live() { return !complete && !battle.closed(); }
    void later(int ticks, String label, Runnable action) {
        final int generation = epoch;
        battle.after(ticks, label, b -> { if (epoch == generation && live() && !transition) action.run(); });
    }
    List<Player> players() {
        List<Player> out = new ArrayList<Player>();
        if (battle.closed()) return out;
        for (Player p : battle.roster().members())
            if (p != null && !p.hasFinished() && !p.isDead() && battle.arena().contains(p)) out.add(p);
        return out;
    }
    boolean floor(int x, int y, int size) {
        if (x < MIN_X || y < MIN_Y || x + size - 1 > MAX_X || y + size - 1 > MAX_Y) return false;
        WorldTile t = real(x, y);
        return t != null && Native950BossAreas.floorFree(t, size);
    }
    /** The nearest free south-west tile for a size x size body to (x, y), within the arena box. */
    int[] freeNear(int x, int y, int size) {
        for (int r = 0; r <= 12; r++)
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                if (floor(x + dx, y + dy, size)) return new int[]{x + dx, y + dy};
            }
        return size == 3 ? LANDING.clone() : new int[]{LANDING[0] + 1, LANDING[1] + 1};
    }
    static void message(List<Player> to, String text) { for (Player p : to) p.sendMessage(text); }
    /**
     * "The following is seen as both chat and overhead message" (Transcript:Nodon Front): the overhead line, the coloured chat
     * line and (BOSSAUTH fronts) the voice-over take that plays in game.
     */
    void say(String text, int voice) {
        NPC who = npc != null && !npc.hasFinished() ? npc : flyer;
        if (who != null) Native950BossPresentation.say(who, text, battle);
        for (Player p : players()) p.sendMessage(chat(text));
        if (voice > 0) Native950BossPresentation.voice(battle, voice);
    }

    // ------------------------------------------------------------------ the drain start (Strategies "Entrance")

    /** The flying Kerapac waits over the landing zone until a player reaches the drain. */
    void arm() {
        armed = true;
        flyer = battle.place(FLYER, new WorldTile(LANDING[0], LANDING[1], 0));
    }
    /** "The player who first runs to the drain will be assigned as the tank, and Kerapac will leap down". */
    void checkDrain() {
        if (phase != 0 || !armed || npc != null) return;
        int radius = A.constant("drainRadius");
        for (Player p : players()) {
            int[] s = src(p);
            if (s != null && Native950BKerapacMechanics.distance(s[0], s[1], LANDING[0] + 1, LANDING[1] + 1, 1) <= radius) { begin(p); return; }
        }
    }
    void begin(Player first) {
        tank = first;
        startPlayers = Math.max(1, players().size());
        say("No... Always you... Can't you just let it be, World Guardian?", VOICE_START);
        armed = false;
        battle.after(2, "Kerapac leaps down", b -> {
            if (battle.closed()) return;
            if (flyer != null) { battle.remove(flyer); flyer = null; }
            Native950NpcCombatProfile profile = Native950BossProfiles.derive(Native950BKerapacMechanics.KEY, KERAPAC,
                    new Native950BossProfiles.Scale().lifePoints(Native950BKerapacMechanics.phaseStartLp(1, hard)));
            npc = battle.spawn(KERAPAC, new WorldTile(LANDING[0], LANDING[1], 0), profile, this);
        });
    }

    // ------------------------------------------------------------------ encounter callbacks

    public void attached(Native950BossFight f) {
        fight = f;
        npc = f.npc();
        Native950BossHud.track(battle, npc, 45409);
        Native950BossHud.mode(battle, hard ? 2 : 1);
        Native950BossHud.phase(battle, 0);
        f.setDefences(Native950BossProfiles.defences(Native950BKerapacMechanics.KEY, KERAPAC));
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        phase = 1;
        battle.setPhase(1);
        stepIndex = 0;
        if (tank != null) f.setTarget(tank);
        // He lands and "begin[s] attacking" once the entrance animation ends (APX-kerapac-entrance, the sequence's 12 ticks).
        // A spawned (fighting) NPC first reaches the client on the next NPC_INFO, so the entrance plays there; a placed echo
        // is published on its placement tick and animates at once.
        f.setNextAttack(A.constant("entranceTicks") + 1);
        battle.after(1, "Kerapac entrance", b -> { if (!complete && fight == f) { f.animate(SEQ_ENTRANCE); f.setNextAttack(A.constant("entranceTicks")); } });
    }

    public boolean wantsIdleTicks(Native950BossFight f) { return true; }
    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        if (eligible.isEmpty()) return null;
        // "the tank can be reassigned using Provoke when Kerapac is not performing a special attack"
        if (threat != null && slam == 0 && now() >= busyUntil)
            for (Player p : eligible) if (p != tank && threat.provokeRequested(p)) { tank = p; break; }
        if (tank != null && eligible.contains(tank)) return tank;
        // "will always aggro them in all phases": a tank who is only momentarily ineligible (moving) keeps the role
        if (tank == null || !players().contains(tank)) tank = f.nearest(eligible);
        return eligible.contains(tank) ? tank : f.nearest(eligible);
    }
    public boolean move(Native950BossFight f) {
        if (f.target() != null && !transition) f.face(f.target());
        return true; // he only moves by Jumping Slam (Strategies: echoes track "the locations" of his slams)
    }
    public boolean tick(Native950BossFight f) {
        if (phase == 0 || transition || complete || rooted || slam > 0) return false;
        Player t = victim();
        if (t == null || now() < busyUntil || now() < f.nextAttackTick()) return false;
        if (hard && phase == 4) { auto(t); return false; }
        if (phase == 4) { auto(t); return false; }
        Native950BKerapacMechanics.Step step = Native950BKerapacMechanics.step(stepIndex++);
        switch (step) {
            case AUTO: auto(t); break;
            case SHATTER: shatter(); break;
            case SLAM: startSlams(); break;
            default: lightning(); break;
        }
        return false;
    }
    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (phase == 0 || transition || complete) { hit.setLifePoints(0); return; }
        if (threads != null && !threads.kerapacVulnerable()) { hit.setLifePoints(0); return; }
        double lp = hit.lifePoints();
        if (rooted) lp = lp * (100 - A.constant("rootDamageTakenPercent")) / 100D;
        if (phase <= 3 && f.lifePoints() - lp <= Native950BKerapacMechanics.phaseEndLp(phase)) {
            lp = Native950BKerapacMechanics.clampToPhase(phase, f.lifePoints(), lp);
            startTransition();
        }
        hit.setLifePoints(lp);
    }
    public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) {
        return phase >= 4 && !transition ? 0 : Math.max(1, Native950BKerapacMechanics.phaseEndLp(Math.min(3, Math.max(1, phase))));
    }
    public void died(Native950BossFight f, Player credited) {
        complete = true;
        Native950BossHud.close(battle);
        epoch++;
        say("NO! Let me die! JUST LET ME DIE!", VOICE_DIE);
        clearHazards(true);
        module.scheduleRearm(battle);
    }
    public void playerDied(Native950BossFight f, Player p) {
        if (!complete && npc != null) { int line = battle.random().between(0, KILL_LINES.length - 1); say(KILL_LINES[line], killVoice(line)); }
        if (p == tank) tank = null;
        forget(p);
    }
    /** A leash or teleport that stays inside the arena keeps the tank; leaving, logging out or dying hands the role on. */
    public void left(Native950BossFight f, Player p, Native950BossFight.Leave why) {
        boolean stays = why == Native950BossFight.Leave.LEASH || why == Native950BossFight.Leave.TELEPORT;
        if (stays && battle.arena().contains(p.getNextWorldTile() == null ? p : p.getNextWorldTile())) return;
        if (p == tank) tank = null;
        forget(p);
    }
    /** The tank, else the current target, else the nearest player in the arena. */
    Player victim() {
        Player t = fight == null ? null : fight.target();
        List<Player> here = players();
        if (tank != null && here.contains(tank)) return tank;
        if (t != null && here.contains(t)) return t;
        return here.isEmpty() ? null : fight.nearest(here);
    }
    public void reset(Native950BossFight f) {
        if (!complete && players().isEmpty()) module.scheduleRearm(battle);
    }
    public void statusResisted(Native950BossFight f, Player source, Native950BossFight.StatusKind kind) { }
    void forget(Player p) { warps.remove(p); shatterStunned.remove(p); if (threads != null) threads.forget(p); }

    // ------------------------------------------------------------------ auto-attack and Kerapac's Fury

    Native950BossAttack autoAttack() {
        Native950BossAttack base = A.attack("Magic auto-attack");
        if (fury <= 0) return base;
        return Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name(base.name())
                .range(0, Native950BKerapacMechanics.furyDamage(base.maxLifePoints(), fury))
                .prayer(Native950BKerapacMechanics.furyPrayer(base.prayer(), fury))
                .accuracy(Native950BossAttack.Accuracy.ROLL).telegraphTicks(base.telegraphTicks()).build();
    }
    void auto(Player t) {
        fight.animate(SEQ_AUTO); // the cast, on the tick the attack starts; the hit lands with the flight (2 ticks)
        fight.hitLater(t, autoAttack(), A.telegraphTicks("Magic auto-attack"));
        if (phase == 4 && !hard) fury = Native950BKerapacMechanics.furyAfterAuto(fury);
        fight.setNextAttack(A.cooldownTicks("Magic auto-attack"));
    }

    // ------------------------------------------------------------------ Shatter

    void shatter() {
        lastSpecial = "Shatter";
        say("I'll tear right through you.", VOICE_SHATTER);
        shatterStunned.clear();
        int pulses = A.constant("riftPulses"), gap = A.constant("riftPulseTicks"), windup = A.telegraphTicks("Shatter");
        busyUntil = now() + windup + pulses * gap + 1;
        fight.setNextAttack(windup + pulses * gap + 1);
        final int[] from = sw();
        current.shatterAt = from.clone();
        fight.animate(SEQ_SHATTER); // raises the staff on the shout; the slam lands after the wind-up
        // echoes replay the most recent Shatter of each earlier phase (Strategies "Time-threads")
        for (Pattern p : replaying()) if (p.shatterAt != null && p.shatterTear != null) echoShatter(p);
        later(windup, "Kerapac Shatter", this::shatterSlam);
    }
    List<Pattern> replaying() {
        int n = Native950BKerapacMechanics.echoes(phase);
        return patterns.subList(Math.max(0, patterns.size() - n), patterns.size());
    }
    void shatterSlam() {
        int[] s = sw(), c = centre();
        boolean recorded = false;
        List<Player> hitPlayers = new ArrayList<Player>();
        for (Player p : players()) {
            int[] ps = src(p);
            // "Successfully dodging by walking under Kerapac ... No rifts are launched."
            if (ps == null || Native950BKerapacMechanics.underCentre(ps[0], ps[1], s[0], s[1], 3)) continue;
            fight.hit(p, A.attack("Shatter"));
            stunOnce(p);
            hitPlayers.add(p);
            int[] tear = Native950BKerapacMechanics.tearTile(ps[0], ps[1], c[0], c[1]);
            tear = freeNear(tear[0], tear[1], 1);
            if (!recorded || p == tank) { current.shatterTear = new int[]{tear[0] - s[0], tear[1] - s[1]}; recorded = true; }
            rift(tear, c);
        }
    }
    void stunOnce(Player p) {
        if (!shatterStunned.add(p)) return;
        int ticks = A.constant("shatterStunTicks");
        fight.stun(p, ticks);
        fight.bind(p, ticks);
    }
    /** A rift behind the player; Kerapac "starts to siphon from the rift" - five pulses along the rift-to-Kerapac line. */
    void rift(final int[] tear, final int[] toward) {
        boolean persistent = hard && tears.stream().filter(t -> t.fighter).count() < 64L;
        NPC n = persistent ? battle.spawn(TEAR, new WorldTile(tear[0], tear[1], 0), new TearEncounter())
                : battle.place(TEAR, new WorldTile(tear[0], tear[1], 0));
        final Tear t = new Tear(n, persistent);
        tears.add(t);
        if (persistent && nextTearPulse == 0) nextTearPulse = now() + A.constant("tearCadenceTicks");
        int pulses = A.constant("riftPulses"), gap = A.constant("riftPulseTicks");
        for (int i = 1; i <= pulses; i++) {
            final boolean last = i == pulses;
            later(i * gap, "Kerapac rift energy", () -> {
                for (Player p : players()) {
                    int[] ps = src(p);
                    if (ps != null && Native950BKerapacMechanics.nearSegment(ps[0], ps[1], tear[0], tear[1], toward[0], toward[1])) {
                        fight.hit(p, A.attack("Rift energy"));
                        stunOnce(p);
                    }
                }
                if (last && !t.fighter) removeTear(t); // normal mode: "the tear is not considered an NPC"
            });
        }
    }
    void echoShatter(Pattern p) {
        final NPC echo = battle.place(ECHO, new WorldTile(p.shatterAt[0], p.shatterAt[1], 0));
        echoes.add(echo);
        animate(battle, echo, SEQ_SHATTER); // "perform the special in the same position and direction that he did"
        final int[] tear = freeNear(p.shatterAt[0] + p.shatterTear[0], p.shatterAt[1] + p.shatterTear[1], 1);
        final int[] toward = {p.shatterAt[0] + 1, p.shatterAt[1] + 1};
        later(A.telegraphTicks("Shatter"), "Echo of Kerapac Shatter", () -> {
            rift(tear, toward);
            removeEcho(echo); // "The clone disappears immediately after assisting in the attack."
        });
    }
    void removeTear(Tear t) {
        tears.remove(t);
        if (t.npc != null && Native950BossBattle.of(t.npc) == battle && !t.npc.hasFinished()) battle.remove(t.npc);
    }
    void removeEcho(NPC echo) {
        echoes.remove(echo);
        if (echo != null && Native950BossBattle.of(echo) == battle && !echo.hasFinished()) battle.remove(echo);
    }
    /** Hard mode: "As long as one tear is present in the arena, all players will take up to 500 soft typeless damage every few ticks." */
    void tearPulse() {
        boolean any = false;
        for (Tear t : tears) if (t.fighter && t.npc != null && !t.npc.isDead() && !t.npc.hasFinished()) any = true;
        if (!any) { nextTearPulse = 0; return; }
        if (now() < nextTearPulse) return;
        nextTearPulse = now() + A.constant("tearCadenceTicks");
        for (Player p : players()) battle.hazardHit(p, A.attack("Time thread tear energy"));
    }
    final class TearEncounter implements Native950BossEncounter {
        public void attached(Native950BossFight f) {
            f.setDefences(Native950BossProfiles.defences(Native950BKerapacMechanics.KEY, TEAR));
            f.setRespawn(Native950BossFight.Respawn.NEVER);
        }
        public boolean aggressive(Native950BossFight f) { return false; }
        public boolean move(Native950BossFight f) { return true; }
        public boolean tick(Native950BossFight f) { return false; }
        public void died(Native950BossFight f, Player credited) { for (Tear t : new ArrayList<Tear>(tears)) if (t.npc == f.npc()) tears.remove(t); }
    }

    // ------------------------------------------------------------------ Jumping Slam

    void startSlams() {
        lastSpecial = "Jumping Slam";
        int line = battle.random().between(0, SLAM_LINES.length - 1);
        say(SLAM_LINES[line], line == 0 ? VOICE_BREAK : VOICE_PLACE);
        current.slamStart = sw();
        current.slams.clear();
        slam = 0;
        busyUntil = Long.MAX_VALUE;
        for (Pattern p : replaying()) echoSlams(p);
        if (hard && phase >= 2) personalEchoes();
        jump();
    }
    /**
     * Hard mode: "one echo will act similarly to Kerapac himself for non-targeted players if Kerapac was able to perform this
     * ability at least once in the previous phase" - a personal echo dives at each other player (no root; APPROXIMATED cadence).
     */
    void personalEchoes() {
        Pattern previous = patterns.isEmpty() ? null : patterns.get(patterns.size() - 1);
        if (previous == null || previous.slams.isEmpty()) return;
        Player target = victim();
        int delay = A.telegraphTicks("Jumping Slam"), count = A.constant("slamCount");
        for (final Player other : players()) {
            if (other == target) continue;
            int[] os = src(other);
            int[] start = freeNear(os[0] - 1, os[1] - 1, 3);
            final NPC echo = battle.place(ECHO, new WorldTile(start[0], start[1], 0));
            echoes.add(echo);
            for (int i = 0; i < count; i++) {
                final boolean last = i == count - 1;
                later(i * (delay + 1), "Personal echo leap", () -> {
                    if (!players().contains(other)) { if (last) removeEcho(echo); return; }
                    animate(battle, echo, SEQ_SLAM);
                    int[] ps = src(other);
                    final int[] at = freeNear(ps[0] - 1, ps[1] - 1, 3); // aimed at launch, like Kerapac's own dive
                    later(delay, "Personal echo slam", () -> {
                        if (Native950BossBattle.of(echo) == battle && !echo.hasFinished()) echo.setNextWorldTile(real(at));
                        slamAt(at);
                        if (last) removeEcho(echo);
                    });
                });
            }
        }
    }
    void jump() {
        slam++;
        rooted = false;
        Player t = victim();
        if (t == null || slam > A.constant("slamCount")) { endSlams(); return; }
        int[] ts = src(t);
        final int[] aim = ts == null ? sw() : freeNear(ts[0] - 1, ts[1] - 1, 3);
        fight.animate(SEQ_SLAM); // the jump, hover and dive; the dive lands (and hits) after the telegraph
        later(A.telegraphTicks("Jumping Slam"), "Kerapac Jumping Slam", () -> land(aim));
    }
    void land(int[] aim) {
        fight.teleport(real(aim));
        current.slams.add(aim.clone());
        slamAt(aim);
        if (Native950BKerapacMechanics.roots(slam)) {
            rooted = true;
            rootHits = 0;
            rootUntil = now() + A.constant("rootMaxTicks");
            nextRootHit = now() + A.cooldownTicks("Rooted strike");
        } else endSlams();
    }
    /** "dealing melee damage to anyone within 2 spaces of him (covering a 7x7 AoE) that also applies a stun and bind for 3 seconds". */
    void slamAt(int[] at) {
        int radius = A.constant("slamRadius");
        // the 7x7 impact on the landing (damage) tick, centred on the 3x3 body
        if (fight != null) fight.tileGraphic(real(at[0] + 1, at[1] + 1), SPOT_SLAM_IMPACT);
        for (Player p : players()) {
            int[] ps = src(p);
            if (ps == null || Native950BKerapacMechanics.distance(ps[0], ps[1], at[0], at[1], 3) > radius) continue;
            // "Attempting to use Devotion against this attack will prompt Kerapac to yell ... and remove its effects."
            if (Native950DefensiveAbilities.effectRemaining(p, 14) > 0) {
                say("Your godly devotion won't save you here, " + p.getDisplayName() + ".", VOICE_DEVOTION);
                Native950DefensiveAbilities.cancelDevotion(p);
            }
            boolean antiStun = Native950Abilities.stunImmune(p);
            Native950BossFight.Result r = fight.hit(p, A.attack("Jumping Slam"));
            if (r == null || !r.applied()) continue;
            // "Using Freedom or Anticipation beforehand will block the stun, but Kerapac will remove its effects afterwards."
            // Transcript:Nodon Front colours both lines #FF0000
            if (antiStun) { p.sendMessage("<col=ff0000>The force of the impact knocks off your anti-stun effects.</col>"); Native950Abilities.cancelAntiStun(p); }
            else p.sendMessage("<col=ff0000>You've been stunned!</col>");
        }
    }
    void rootTick() {
        if (!rooted || now() < nextRootHit) return;
        if (now() >= rootUntil) { rooted = false; later(1, "Kerapac leaps again", this::jump); return; }
        int radius = A.constant("rootRadius");
        int[] s = sw();
        List<Player> near = new ArrayList<Player>();
        for (Player p : players()) {
            int[] ps = src(p);
            if (ps != null && Native950BKerapacMechanics.distance(ps[0], ps[1], s[0], s[1], 3) <= radius) near.add(p);
        }
        if (near.isEmpty()) { rooted = false; later(1, "Kerapac leaps again", this::jump); return; }
        int lp = Native950BKerapacMechanics.rootStrike(rootHits++);
        fight.animate(SEQ_ROOT_STRIKE);
        Native950BossAttack strike = Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Rooted strike").range(lp, lp)
                .prayer(A.attack("Rooted strike").prayer()).accuracy(Native950BossAttack.Accuracy.ALWAYS).build();
        for (Player p : near) fight.hit(p, strike);
        nextRootHit = now() + A.cooldownTicks("Rooted strike");
    }
    void endSlams() {
        slam = 0;
        rooted = false;
        busyUntil = now();
        fight.setNextAttack(A.cooldownTicks("Magic auto-attack"));
    }
    /** An echo replays an earlier phase's slams "until they strike a position in which he was kept in place" (APPROXIMATED cadence). */
    void echoSlams(Pattern p) {
        final List<int[]> path = Native950BKerapacMechanics.echoSlams(p.slamStart, p.slams);
        if (path.isEmpty()) return;
        final NPC echo = battle.place(ECHO, new WorldTile(path.get(0)[0], path.get(0)[1], 0));
        echoes.add(echo);
        int delay = A.telegraphTicks("Jumping Slam");
        for (int i = 0; i < path.size(); i++) {
            final int[] at = path.get(i);
            final boolean last = i == path.size() - 1;
            // each leap starts one tick after the previous landing (the first on the tick the echo appears)
            if (i == 0) animate(battle, echo, SEQ_SLAM);
            else later(i * (delay + 1), "Echo of Kerapac leap", () -> animate(battle, echo, SEQ_SLAM));
            later(delay + i * (delay + 1), "Echo of Kerapac slam", () -> {
                if (Native950BossBattle.of(echo) == battle && !echo.hasFinished()) echo.setNextWorldTile(real(at));
                slamAt(at);
                if (last) removeEcho(echo);
            });
        }
    }

    // ------------------------------------------------------------------ Lightning Strike

    void lightning() {
        lastSpecial = "Lightning Strike";
        say("Witness the power of the Staff.", VOICE_LIGHTNING);
        fight.animate(SEQ_LIGHTNING); // raises the Staff and channels; the walls appear when the channel ends
        int channel = A.telegraphTicks("Lightning Strike");
        busyUntil = now() + channel;
        fight.setNextAttack(channel + 1);
        final int count = Native950BKerapacMechanics.lightningWalls(phase);
        later(channel, "Kerapac lightning walls", () -> {
            List<Integer> sides = new ArrayList<Integer>(Arrays.asList(0, 1, 2, 3));
            for (int i = 0; i < count; i++) {
                Wall w = new Wall(sides.remove(battle.random().between(0, sides.size() - 1)), now());
                walls.add(w);
                showWall(w, 0);
            }
        });
    }
    /**
     * The visible wall: every tick, the lightning bolt (spot 7500 = NPC 28071's model 123005 and looping sequence 34222) strikes
     * one tile in every few along the band's front, so the wall sweeps with the damage and keeps its "visual gaps".
     */
    void showWall(Wall w, int advanced) {
        int front = front(w.side, advanced, MIN_X, MIN_Y, MAX_X, MAX_Y);
        boolean ns = w.side == 0 || w.side == 2;
        if (front < (ns ? MIN_Y : MIN_X) || front > (ns ? MAX_Y : MAX_X)) return; // the front has left the arena
        for (int lane : lanes(w.side, MIN_X, MIN_Y, MAX_X, MAX_Y)) fight.tileGraphic(tile(battle, boltTile(w.side, lane, front)), SPOT_LIGHTNING_BOLT);
    }
    void wallTick() {
        if (walls.isEmpty()) return;
        Native950BossAttack bolt = A.attack("Lightning Strike");
        int step = Math.max(1, A.constant("lightningStepTicks"));
        for (Iterator<Wall> it = walls.iterator(); it.hasNext(); ) {
            Wall w = it.next();
            int advanced = (int) ((now() - w.start) / step);
            if (advanced > Native950BKerapacMechanics.wallTicks(w.side, MIN_X, MIN_Y, MAX_X, MAX_Y)) { it.remove(); continue; }
            if (now() > w.start) showWall(w, advanced); // the appearing tick was drawn by the channel's end
            for (Player p : players()) {
                int[] ps = src(p);
                // Kerapac's own attack (not a battle hazard), so Debilitate on Kerapac "reduces the wall's damage"
                if (ps != null && Native950BKerapacMechanics.inWall(w.side, advanced, ps[0], ps[1], MIN_X, MIN_Y, MAX_X, MAX_Y)) {
                    Native950BossFight.Result hit=fight.hit(p, bolt);
                    if(hit.applied()&&!hit.missed())achievementLightning.add(p);
                }
            }
        }
    }

    // ------------------------------------------------------------------ phases

    /** The Wiki gives only "a few seconds"; preserve the pinned transition clip before combat resumes. */
    int transitionTicks() {
        int sequence = phase < 3 ? SEQ_TRANSITION : hard ? SEQ_OVERCHARGE : SEQ_ENRAGE;
        return Math.max(A.constant("transitionTicks"), sequenceTicks(sequence));
    }

    void startTransition() {
        if (transition || complete || phase >= 4) return;
        transition = true;
        epoch++;
        // the hit that crossed the threshold still lands (to exactly 50,000); invulnerable from the next step on
        battle.after(0, "Kerapac invulnerable", b -> { if (transition) fight.setInvulnerable(true); });
        clearHazards(false);
        patterns.add(current);
        current = new Pattern();
        final int next = phase + 1;
        if (next == 2) say("No. I control the threads of time.", VOICE_CONTROL);
        // Transcript:Nodon Front prints "ALL. {{Sic|IT'S}}. POWER." - the in-game spelling, flagged sic by the wiki
        else if (next == 3) say("I... can... contain... ALL. IT'S. POWER.", VOICE_CONTAIN);
        else if (hard) say("Look at what you've done! You've fractured the threads of time!", VOICE_FRACTURED);
        // phases 2-3: he communes with the Needle; normal phase 4: takes up the Staff of Armadyl; hard phase 4: the Overcharge
        if (next <= 3) fight.animate(SEQ_TRANSITION);
        else if (!hard) fight.animate(SEQ_ENRAGE);
        else { fight.animate(SEQ_OVERCHARGE); fight.graphic(SPOT_OVERCHARGE); }
        // 34199/34200/34201 last 12/8/16 ticks in this cache. The former five-tick approximation
        // let an auto overwrite all three clips before their end. Keep invulnerability, healing,
        // the enrage message and the immediate post-transition attack on the same boundary.
        battle.after(transitionTicks(), "Kerapac phase " + next, b -> {
            if (battle.closed() || complete) return;
            phase = next;
            battle.setPhase(next);
            Native950BossHud.phase(battle, next - 1);
            int target = Native950BKerapacMechanics.phaseStartLp(next, hard);
            if (fight.lifePoints() < target) fight.heal(target - fight.lifePoints());
            stepIndex = 0;
            transition = false;
            busyUntil = now();
            if (next <= 3) {
                fight.setInvulnerable(false);
                List<Player> all = players();
                if (next == 2) {
                    message(all, "<col=ffd700>Kerapac overcharging the needle grants you some of its power.</col>"); // transcript #FFD700
                    message(all, "<col=ffd700>Use Warp Time to create a snapshot in time, then rewind yourself back to your prior state..</col>");
                }
                say("The time threads have split!", VOICE_SPLIT);
                fight.setNextAttack(1);
            } else if (!hard) {
                fight.setInvulnerable(false);
                fury = A.constant("furyStart");
                message(players(), "<col=00ff00>Kerapac becomes enraged!</col>"); // transcript #00FF00
                say("If the needle won't heed my command. Then I'll use a greater weapon... The staff of Armadyl.", VOICE_NEEDLE);
                fight.setNextAttack(1);
            } else {
                fight.teleport(real(EAST_EDGE));
                threads = new Native950BKerapacTimeThreads(this);
                threads.start(players());
                message(players(), "<col=00ff00>Kerapac becomes enraged!</col>");
                // The east-edge teleport removes this retained NPC for one publication tick.
                // Cast when it is re-added, otherwise that first auto's animation is discarded.
                fight.setNextAttack(2);
            }
        });
    }
    /** Walls, echoes and normal-mode tears end with the phase; hard-mode tears "last indefinitely" (until the kill). */
    void clearHazards(boolean everything) {
        walls.clear();
        rooted = false;
        slam = 0;
        for (NPC e : new ArrayList<NPC>(echoes)) removeEcho(e);
        for (Tear t : new ArrayList<Tear>(tears)) if (everything || !t.fighter) removeTear(t);
        if (everything && threads != null) threads.clear();
    }

    // ------------------------------------------------------------------ Warp Time (extra action button, phase 2 onward)

    /**
     * "Capture the player's state ... Start a timer that after 10 seconds, will restore the player back"; a second click
     * "will teleport the player back to the spot it was used on, but does not restore anything"; ~30 s cooldown; 1.2 s anti-spam.
     */
    String warpTime(Player p) {
        if (complete || phase < 2 || !battle.roster().contains(p)) return "Warp Time is not available right now.";
        Warp w = warps.get(p);
        if (w == null) { w = new Warp(); warps.put(p, w); }
        long t = now();
        if (t - w.lastClick < A.constant("warpAntiSpamTicks")) return null;
        w.lastClick = t;
        if (w.active) { w.active = false; Native950BossPresentation.clearBuff(p, BUFF_WARP_TIME); fight.relocate(p, w.tile, Native950BossFight.Relocate.TELEPORT); return null; }
        if (t < w.cooldownUntil) return "Warp Time is not ready yet.";
        w.tile = new WorldTile(p);
        w.hp = p.getHitpoints();
        w.prayer = p.getPrayer().getPrayerpoints();
        w.adrenaline = Native950Abilities.adrenaline(p);
        w.due = t + A.constant("warpTicks");
        w.cooldownUntil = t + A.constant("warpCooldownTicks");
        w.active = true;
        // BOSSAUTH fronts: the snapshot's own buff-bar entry with its ten-second countdown (struct 45399, 8112)
        Native950BossPresentation.buff(p, BUFF_WARP_TIME, A.constant("warpTicks"));
        achievementWarp.add(p);
        return null;
    }
    void warpTick() {
        for (Map.Entry<Player, Warp> e : new ArrayList<Map.Entry<Player, Warp>>(warps.entrySet())) {
            Warp w = e.getValue();
            Player p = e.getKey();
            if (!w.active || now() < w.due) continue;
            w.active = false;
            Native950BossPresentation.clearBuff(p, BUFF_WARP_TIME);
            if (p.hasFinished() || p.isDead() || !battle.arena().contains(p)) continue;
            p.setHitpoints(Math.min(w.hp, p.getMaxHitpoints()));
            p.getPrayer().setPrayerpoints(w.prayer);
            Native950Abilities.setAdrenaline(p, w.adrenaline);
            fight.relocate(p, w.tile, Native950BossFight.Relocate.TELEPORT);
        }
    }

    // ------------------------------------------------------------------ battle script

    public void tick(Native950BossBattle b) {
        if (phase == 0) { checkDrain(); return; }
        warpTick();
        if (complete || fight == null) return;
        wallTick();
        if (hard) tearPulse();
        rootTick();
        if (threads != null) threads.tick();
    }
    public void closed(Native950BossBattle b) { epoch++; walls.clear(); warps.clear(); }

    String describe() {
        return "phase=" + phase + " lp=" + (fight == null ? -1 : fight.lifePoints()) + " fury=" + fury + " hard=" + hard + " step=" + stepIndex
                + " last=" + lastSpecial + " slam=" + slam + " rooted=" + rooted + " tears=" + tears.size() + " walls=" + walls.size()
                + " echoes=" + echoes.size() + (threads == null ? "" : " " + threads.describe());
    }
}

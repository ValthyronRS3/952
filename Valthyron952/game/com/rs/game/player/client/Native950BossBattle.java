package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * BOSSES foundation (C0, complete): one fight - a public lair (while its region is populated) or one stage of an
 * instance session (FOUNDATION 1.1, 2.2). It owns its NPCs (fighting and placed), the arena, the roster, the participants
 * ledger, the hard/practice flags, the phase, the kill clock, the timeline, the battle {@link Script}, hazards, arena
 * objects, the loot policy, the {@link Native950BossRandom} and the module's state.
 *
 * <p><b>World mutations (R5).</b> {@link #spawn}, {@link #place}, {@link #remove} and {@link #kill} requested while the
 * combat owner iterates its fighters (between {@link #beginPass()} and {@link #endPass()}, which combat-seam calls around
 * encounter passes A and B) are queued and applied right after the pass, in request order. A deferred spawn still answers
 * its NPC at once: the object exists (and {@link #of} knows it) but enters the world only when the queue is applied.
 * Outside a pass every mutation applies immediately.
 *
 * <p><b>Placement.</b> A fighting NPC is created from the installed 950 cache ({@code NPC.createNative950Diagnostic}) and
 * placed through the authored channel {@code Native950World.addAuthoredNpc(npc, profile, 0)} (which registers its ordinary
 * Fighter), then its encounter is attached through the combat owner ({@code Native950MeleeCombat.attachEncounter}, which
 * delegates to {@code Native950BossCombat.attach}; removal detaches through {@code detachEncounter}). A {@link #place placed} NPC has NO Fighter:
 * it enters the world and the native roster directly (never the combat catalogue). Instance battles map every source tile
 * through the session's instance ({@link #tile}). {@link #forTests} battles register with the JUnit combat owner and never
 * touch the world.
 *
 * <p><b>Timeline (step 6).</b> {@link #runCombatStep()} - called by combat-seam after the battle's fighters in pass B, and
 * by JUnit directly - runs the timers due (FIFO by due tick, then creation), then the battle {@link Script}, then the
 * battle's hazard hits due ({@code Native950BossDamage.battleStep}). {@code every} timers re-arm after running while their
 * predicate answers true. A timer created during a step first runs at a later step. Every callback is isolated
 * ({@code Native950BossHooks.failed}); three consecutive failing steps abort the battle ("The encounter has been
 * interrupted."). {@link #tickAll()} (from {@code Native950BossHooks.worldTick}, step 0) is bookkeeping only (R3).
 *
 * <p><b>Participants</b> come from the engine's received-damage ledger ({@code Entity.getReceivedDamage}, fed by
 * {@code damage()} with familiar damage already credited to the owner), filtered to players, in LP;
 * {@link #participantsSince} and {@link #aggressionTicks} read the battle's own event log that combat-seam feeds
 * ({@link #recordDamage}, {@link #recordAggressionTick}).
 */
final class Native950BossBattle {
    interface Script { void tick(Native950BossBattle b); default void closed(Native950BossBattle b) { } }
    interface Timer { void cancel(); boolean done(); String name(); long dueTick(); }
    interface Roster { void admit(Player p); void release(Player p); boolean contains(Player p); List<Player> members(); List<Player> atStart(); }
    enum AddRewards { ORDINARY, TASKS_ONLY, NONE }

    /** The abort text of three consecutive failing steps (R2). */
    static final String INTERRUPTED = "The encounter has been interrupted.";
    /** Bound of the per-battle damage event log (participantsSince). */
    static final int DAMAGE_EVENT_BOUND = 4096;

    private static final Object LOCK = new Object();
    private static final List<Native950BossBattle> LIVE = new ArrayList<Native950BossBattle>();
    private static final Map<NPC, Native950BossBattle> BY_NPC = new IdentityHashMap<NPC, Native950BossBattle>();
    private static final ArrayDeque<Runnable> DEFERRED = new ArrayDeque<Runnable>();
    private static int passDepth;

    private final Native950BossModule owner;
    private final Native950BossKey key;
    private final Native950BossInstances.Session session;
    private final Native950Instances.Instance instance;
    private final Native950BossAreas.Area arena;
    private final Native950BossRandom random;
    /** The JUnit combat owner of a {@link #forTests} battle; null in production. */
    private final Native950MeleeCombat testCombat;

    private final List<NPC> npcs = new ArrayList<NPC>();
    private final Map<NPC, Boolean> placedOnly = new IdentityHashMap<NPC, Boolean>();
    private boolean hardMode, practice, closed, spawnedAny, manualCredit;
    private long startTick = -1L;
    private long attemptGeneration;
    private long elapsedOffset;
    private boolean recordTime=true;
    private int phase;
    private Object state;
    Native950AchievementHeart.Trace achievementHeart;
    Native950AchievementCombat.Trace achievementCombat;
    private final RosterImpl roster = new RosterImpl();
    private final List<TimerImpl> timers = new ArrayList<TimerImpl>();
    private long timerSequence;
    private Script script;
    private Native950BossLoot.Policy lootPolicy = Native950BossLoot.Policy.mostDamage();
    private final Map<Integer, AddRewards> addRewards = new HashMap<Integer, AddRewards>();
    private final Map<String, Integer> refusals = new LinkedHashMap<String, Integer>();
    private int refusalTotal;
    private final ArrayDeque<DamageEvent> damageEvents = new ArrayDeque<DamageEvent>();
    private final Map<Player, long[]> aggression = new IdentityHashMap<Player, long[]>();
    private int consecutiveFailures;
    private boolean stepFailed;

    private Native950BossBattle(Native950BossModule owner, Native950BossKey key, Native950BossInstances.Session session,
                                Native950BossAreas.Area arenaInSourceCoords, Native950BossRandom random, Native950MeleeCombat testCombat) {
        if (owner == null) throw new IllegalArgumentException("A battle needs its owning module");
        if (random == null) throw new IllegalArgumentException("A battle needs its random source");
        this.owner = owner; this.key = key; this.session = session; this.random = random; this.testCombat = testCombat;
        this.instance = session == null ? null : session.instance();
        this.arena = arenaInSourceCoords == null ? null : instance == null ? arenaInSourceCoords : arenaInSourceCoords.mapped(instance);
    }

    // ================================================================ creation and lookup

    static Native950BossBattle open(Native950BossModule owner, Native950BossKey key, Native950BossInstances.Session sessionOrNull,
                                    Native950BossAreas.Area arenaInSourceCoords, Native950BossRandom random) {
        Native950BossBattle b = new Native950BossBattle(owner, key, sessionOrNull, arenaInSourceCoords, random, null);
        synchronized (LOCK) { LIVE.add(b); }
        return b;
    }

    /** JUnit (FakeAccess): a battle whose NPCs register with {@code combat} and never enter the world. */
    static Native950BossBattle forTests(Native950MeleeCombat combat, Native950BossKey key, Native950BossRandom random) {
        if (combat == null) throw new IllegalArgumentException("forTests needs the JUnit combat owner");
        final String ownerKey = key == null ? "test:battle" : key.key;
        Native950BossModule testOwner = new Native950BossModule() {
            public String key() { return ownerKey; }
            @Override public String toString() { return "test owner " + ownerKey; }
        };
        Native950BossBattle b = new Native950BossBattle(testOwner, key, null, null, random, combat);
        synchronized (LOCK) { LIVE.add(b); }
        return b;
    }

    /** The open battle an NPC belongs to, or null. */
    static Native950BossBattle of(NPC npc) {
        if (npc == null) return null;
        synchronized (LOCK) { return BY_NPC.isEmpty() ? null : BY_NPC.get(npc); }
    }

    /** The first open battle (open order) whose roster or participants ledger holds the player, or null. */
    static Native950BossBattle ofMember(Player p) {
        if (p == null) return null;
        for (Native950BossBattle b : live()) if (b.roster.contains(p) || b.participants().containsKey(p)) return b;
        return null;
    }

    /** Every open battle, in open order. */
    static List<Native950BossBattle> live() {
        synchronized (LOCK) { return LIVE.isEmpty() ? Collections.<Native950BossBattle>emptyList() : Collections.unmodifiableList(new ArrayList<Native950BossBattle>(LIVE)); }
    }

    /** How many battles are open (a cheap hot-path test). */
    static int liveCount() { synchronized (LOCK) { return LIVE.size(); } }

    // ================================================================ NPCs (R5)

    /** A fighting NPC with the profile {@code Native950BossProfiles.profile(key, id)}; a hard-mode battle spawns the HM form. */
    NPC spawn(int npcId, WorldTile sourceTile, Native950BossEncounter encounter) {
        checkOpen();
        if (key == null) throw new IllegalStateException("A battle without an identity must pass a profile to spawn");
        int id = npcId;
        if (hardMode) { int hm = key.hardModeForm(npcId); if (hm >= 0) id = hm; }
        return spawn(id, sourceTile, Native950BossProfiles.profile(key.key, id), encounter);
    }

    /** A fighting NPC with an explicit profile (the id is used as given). */
    NPC spawn(int npcId, WorldTile sourceTile, Native950NpcCombatProfile profile, Native950BossEncounter encounter) {
        checkOpen();
        if (profile == null || encounter == null) throw new IllegalArgumentException("spawn needs a profile and an encounter");
        final WorldTile tile = mapped(sourceTile);
        final NPC npc = create(npcId, tile, profile.size);
        remember(npc, false);
        spawnedAny = true;
        mutate(() -> placeFighting(npc, profile, encounter), npc);
        return npc;
    }

    /** A battle NPC with NO Fighter (dormant boss, font, portal, face NPC); clicks reach the module's handlesNpc. */
    NPC place(int npcId, WorldTile sourceTile) {
        checkOpen();
        final WorldTile tile = mapped(sourceTile);
        final NPC npc = create(npcId, tile, 1);
        remember(npc, true);
        spawnedAny = true;
        mutate(() -> placeWithoutFighter(npc), npc);
        return npc;
    }

    /** Takes over an ADOPT row's placed NPC: wander 0, the encounter attached (combat-seam replaces the catalogue profile). */
    NPC adopt(NPC standing, Native950BossEncounter encounter) {
        checkOpen();
        if (standing == null || encounter == null) throw new IllegalArgumentException("adopt needs the placed NPC and an encounter");
        if (of(standing) != null) throw new IllegalStateException("NPC " + standing.getId() + " already belongs to a battle");
        if (key == null) throw new IllegalStateException("A battle without an identity cannot adopt (no profile)");
        Native950NpcCombatProfile profile = Native950BossProfiles.profile(key.key, standing.getId());
        if (testCombat == null) standing.setNative950Wander(0);
        remember(standing, false);
        spawnedAny = true;
        try { Native950BossCombat.adopt(combatOwner(), standing, profile, encounter, this); }
        catch (RuntimeException | Error failure) { forget(standing); throw failure; }
        return standing;
    }

    /** Leaves the world, no death. */
    void remove(NPC npc) {
        if (npc == null || of(npc) != this) throw new IllegalArgumentException("Not an NPC of this battle: " + npc);
        mutate(() -> removeNow(npc), null);
    }

    /** Dies with no credit and no rewards (QBD final artefact: "all souls and worms die"). */
    void kill(NPC npc, boolean deathAnimation) {
        if (npc == null || of(npc) != this) throw new IllegalArgumentException("Not an NPC of this battle: " + npc);
        mutate(() -> { if (!Native950BossCombat.kill(this, npc, deathAnimation)) removeNow(npc); }, null);
    }

    /** The battle's NPCs (fighting and placed) in spawn order. */
    List<NPC> npcs() { synchronized (LOCK) { return Collections.unmodifiableList(new ArrayList<NPC>(npcs)); } }

    /** The facade of a fighting NPC of this battle, or null. */
    Native950BossFight fight(NPC npc) { return of(npc) == this ? Native950BossCombat.fight(npc) : null; }

    /** FOUNDATION 2.22 (world-seam; objects are not deferred here - the objects owner applies R5). */
    Native950BossObjects.Handle placeObject(int id, int type, int rotation, WorldTile sourceTile, int lifetimeTicksOr0) {
        checkOpen();
        return Native950BossObjects.place(this, id, type, rotation, sourceTile, lifetimeTicksOr0);
    }

    // ================================================================ context

    Native950BossModule owner() { return owner; }
    Native950BossKey key() { return key; }
    Native950BossInstances.Session session() { return session; }
    Native950Instances.Instance instance() { return instance; }
    Native950BossAreas.Area arena() { return arena; }
    /** instance.tileOf(source), or source for a public battle; null when the source tile is outside the instance. */
    WorldTile tile(WorldTile source) {
        if (source == null) return null;
        return instance == null ? new WorldTile(source) : instance.tileOf(source);
    }
    Native950BossRandom random() { return random; }
    boolean hardMode() { return hardMode; }
    /** Only before the first spawn. */
    void setHardMode(boolean on) {
        if (spawnedAny) throw new IllegalStateException("Hard mode is chosen before the first spawn");
        hardMode = on;
    }
    /** Practice mode: safe deaths, no rewards (wiki "Instance"). */
    boolean practice() { return practice; }
    void setPractice(boolean on) { practice = on; }
    /** The kill-clock start on the boss clock, or -1 before it started. */
    long startTick() { return startTick; }
    long attemptGeneration() { return attemptGeneration; }
    long elapsedTicks() { return startTick < 0 ? 0L : Math.max(0L, Native950BossClock.now() - startTick) + elapsedOffset; }
    /** Starts the kill clock once (first damage) and freezes {@code roster().atStart()}. */
    void setRecordTime(boolean eligible){recordTime=eligible;}
    long recordTicks(){return recordTime?elapsedTicks():-1L;}
    void startClock() { if (startTick < 0) { startTick = Native950BossClock.now(); roster.freeze(); Native950AchievementGwd1.started(this); Native950AchievementHeart.started(this); Native950AchievementCombat.started(this); Native950AchievementAraxxor.started(this); } }
    /** GWD bodyguard damage must not start the general's timer or whole-kill equipment requirements. */
    void startClock(NPC source) {
        if(state instanceof Native950Gwd1Encounter.Family && ((Native950Gwd1Encounter.Family)state).npcs[0]!=source)return;
        if(!Native950AchievementHeart.startsClock(this,source))return;
        if(!Native950AchievementCombat.startsClock(this,source))return;
        startClock();
    }
    void resumeClock(long elapsed){if(elapsed<0)throw new IllegalArgumentException("Negative saved elapsed time");startClock();elapsedOffset=elapsed;}
    void restartClock() { attemptGeneration++;elapsedOffset=0;startTick = Native950BossClock.now(); roster.freeze(); }
    int phase() { return phase; }
    void setPhase(int phase) { this.phase = phase; }
    <T> T state(Class<T> type) {
        if (state == null) return null;
        if (!type.isInstance(state)) throw new ClassCastException("Battle state is " + state.getClass().getName() + ", not " + type.getName());
        return type.cast(state);
    }
    void setState(Object moduleState) { this.state = moduleState; }

    // ================================================================ roster and participants

    /** Explicit membership (accepted challenge, entered arena); KC stays damage-based. */
    Roster roster() { return roster; }
    /** Includes anyone admitted or dealing damage during this attempt, even after leaving or despawning. */
    boolean soloAttempt(Player p) {
        if (!roster.solo(p)) return false;
        for (Player other : participants().keySet()) if (other != p) return false;
        return true;
    }
    /** Counts distinct participants throughout the attempt, including people who have left. */
    boolean partyAtMost(Player p,int maximum) {
        if(maximum<1||!roster.atMost(p,maximum))return false;
        for(Player participant:participants().keySet())roster.observe(participant);
        return roster.atMost(p,maximum);
    }

    /** LP dealt since the last reset, union over npcs(); familiar damage is already the owner's; NPC sources excluded. */
    Map<Player, Integer> participants() {
        Map<Player, Integer> out = new LinkedHashMap<Player, Integer>();
        for (NPC npc : npcs()) {
            Map<Entity, Integer> ledger = npc.getReceivedDamage();
            if (ledger == null) continue;
            for (Map.Entry<Entity, Integer> e : ledger.entrySet()) {
                if (!(e.getKey() instanceof Player) || e.getValue() == null || e.getValue() <= 0) continue;
                Player p = (Player) e.getKey();
                long lp = (long) e.getValue() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
                Integer before = out.get(p);
                out.put(p, (int) Math.min(Integer.MAX_VALUE, lp + (before == null ? 0 : before)));
            }
        }
        return out;
    }

    /** LP each player dealt from boss-clock tick {@code mark} on (the battle's event log; combat-seam feeds it). */
    Map<Player, Integer> participantsSince(long mark) {
        Map<Player, Integer> out = new LinkedHashMap<Player, Integer>();
        synchronized (damageEvents) {
            for (DamageEvent e : damageEvents) {
                if (e.tick < mark) continue;
                Integer before = out.get(e.player);
                out.put(e.player, (int) Math.min(Integer.MAX_VALUE, (long) e.lifePoints + (before == null ? 0 : before)));
            }
        }
        return out;
    }

    /** Roster members (at the clock start once it started) and participants who are alive and inside the arena. */
    List<Player> survivors() {
        List<Player> candidates = new ArrayList<Player>(startTick >= 0 ? roster.atStart() : roster.members());
        for (Player p : participants().keySet()) if (!containsIdentity(candidates, p)) candidates.add(p);
        List<Player> out = new ArrayList<Player>();
        for (Player p : candidates)
            if (p != null && !p.hasFinished() && !p.isDead() && (arena == null || arena.contains(p))) out.add(p);
        return out;
    }

    /** Ticks p was the target of any battle NPC (AoD "held aggression the longest"); combat-seam feeds it. */
    long aggressionTicks(Player p) {
        synchronized (aggression) { long[] ticks = aggression.get(p); return ticks == null ? 0L : ticks[0]; }
    }

    /** Clears the received-damage ledger of every battle NPC and the battle's event logs (full reset, respawn). */
    void resetParticipants() {
        attemptGeneration++;startTick = -1L;elapsedOffset=0;
        roster.unfreeze();Native950AchievementGwd1.reset(this);achievementHeart=null;achievementCombat=null;
        Native950BossRewards.reset(this);
        for (NPC npc : npcs()) if (npc.getReceivedDamage() != null) npc.getReceivedDamage().clear();
        synchronized (damageEvents) { damageEvents.clear(); }
        synchronized (aggression) { aggression.clear(); }
    }

    /** combat-seam: one player hit on a battle NPC, in LP (feeds {@link #participantsSince}); bounded. */
    void recordDamage(Player p, int lifePoints) {
        if (p == null || lifePoints <= 0) return;
        roster.observe(p);
        synchronized (damageEvents) {
            damageEvents.addLast(new DamageEvent(p, Native950BossClock.now(), lifePoints));
            while (damageEvents.size() > DAMAGE_EVENT_BOUND) damageEvents.removeFirst();
        }
    }

    /** combat-seam: p was the target of a battle NPC this tick. */
    void recordAggressionTick(Player p) {
        if (p == null) return;
        synchronized (aggression) { long[] ticks = aggression.get(p); if (ticks == null) aggression.put(p, ticks = new long[1]); ticks[0]++; }
    }

    // ================================================================ script, timeline, hazards

    /** Script.tick runs at step 6 after the battle's fighters; null removes it. */
    void setScript(Script script) { this.script = script; }
    Script script() { return script; }

    Timer after(int ticks, String name, Consumer<Native950BossBattle> action) {
        checkOpen();
        if (ticks < 0 || name == null || action == null) throw new IllegalArgumentException("after(ticks >= 0, name, action)");
        TimerImpl t = new TimerImpl(timerSequence++, name, Native950BossClock.now() + ticks, action, null, 0);
        timers.add(t);
        return t;
    }

    Timer every(int intervalTicks, String name, Predicate<Native950BossBattle> keepGoing) {
        checkOpen();
        if (intervalTicks < 1 || name == null || keepGoing == null) throw new IllegalArgumentException("every(interval >= 1, name, keepGoing)");
        TimerImpl t = new TimerImpl(timerSequence++, name, Native950BossClock.now() + intervalTicks, null, keepGoing, intervalTicks);
        timers.add(t);
        return t;
    }

    /** Timers not yet done or cancelled (tests, audits). */
    List<Timer> timers() { return Collections.<Timer>unmodifiableList(new ArrayList<TimerImpl>(timers)); }

    /** Source = the battle: no aggression, no retaliation, no KC. */
    Native950BossFight.Result hazardHit(Player p, Native950BossAttack attack) { return Native950BossDamage.hazardHit(this, p, attack); }
    Native950BossFight.Pending hazardTiles(Collection<WorldTile> tiles, Native950BossAttack attack, int ticks) { return Native950BossDamage.hazardTiles(this, tiles, attack, ticks); }
    Native950BossFight.Pending hazardArea(WorldTile centre, int radius, Native950BossAttack attack, int ticks) { return Native950BossDamage.hazardArea(this, centre, radius, attack, ticks); }

    /**
     * Step 6 after this battle's fighters: timers due (FIFO), the battle Script, the battle's hazard hits due. Isolated;
     * three consecutive failing steps abort the battle.
     */
    void runCombatStep() {
        if (closed) return;
        stepFailed = false;
        long now = Native950BossClock.now();
        List<TimerImpl> due = new ArrayList<TimerImpl>();
        for (TimerImpl t : timers) if (!t.finished && t.due <= now) due.add(t);
        Collections.sort(due, BY_DUE);
        for (TimerImpl t : due) {
            if (closed) return;
            if (t.finished) continue;
            try {
                if (t.action != null) { t.finished = true; t.action.accept(this); }
                else {
                    boolean keep = t.keepGoing.test(this);
                    if (keep && !t.finished) t.due = Native950BossClock.now() + t.interval; else t.finished = true;
                }
            } catch (Throwable failure) {
                if (!isolated(failure)) throw failure;
                t.finished = true;
                if (callbackFailed(owner, "timer " + t.name, failure)) return;
            }
        }
        timers.removeIf(t -> t.finished);
        Script current = script;
        if (current != null && !closed) {
            try { current.tick(this); }
            catch (Throwable failure) { if (!isolated(failure)) throw failure; if (callbackFailed(current, "script.tick", failure)) return; }
        }
        if (!closed) {
            try { Native950BossDamage.battleStep(this); }
            catch (Throwable failure) { if (!isolated(failure)) throw failure; if (callbackFailed(this, "hazards", failure)) return; }
        }
        if (!stepFailed) consecutiveFailures = 0;
    }

    /**
     * An isolated callback of this battle failed (script, timer, encounter): counted in {@code Native950BossHooks.failures()};
     * the third consecutive failing step aborts the battle. Answers true when the battle was aborted.
     */
    boolean callbackFailed(Object source, String hook, Throwable failure) {
        Native950BossHooks.failed(source, hook, failure);
        if (!stepFailed) { stepFailed = true; consecutiveFailures++; }
        if (consecutiveFailures >= 3 && !closed) { abort(INTERRUPTED); return true; }
        return false;
    }

    /** A step with no failure (combat-seam, after an encounter pass): resets the consecutive-failure count. */
    void callbackSucceeded() { if (!stepFailed) consecutiveFailures = 0; }

    // ================================================================ rewards

    /** Default MOST_DAMAGE. */
    void setLootPolicy(Native950BossLoot.Policy policy) { if (policy == null) throw new IllegalArgumentException("null loot policy"); this.lootPolicy = policy; }
    Native950BossLoot.Policy lootPolicy() { return lootPolicy; }
    /** true: kill ids pay nothing on death; only creditKill() pays. */
    void setManualCredit(boolean manual) { this.manualCredit = manual; }
    boolean manualCredit() { return manualCredit; }
    void creditKill(NPC killedOrNull, Player credited) { Native950BossRewards.kill(this, killedOrNull, credited); }
    /** Non-kill-id battle NPCs: ORDINARY (default: the ordinary death chain) or NONE (dossier citation required). */
    void setAddRewards(int npcId, AddRewards rule) { if (rule == null) throw new IllegalArgumentException("null rule"); addRewards.put(npcId, rule); }
    AddRewards addRewards(int npcId) { AddRewards r = addRewards.get(npcId); return r == null ? AddRewards.ORDINARY : r; }

    // ================================================================ refusals (H46)

    void recordRefusal(String reason, int n) {
        if (n <= 0) return;
        String r = reason == null ? "unspecified" : reason;
        synchronized (refusals) { Integer before = refusals.get(r); refusals.put(r, (before == null ? 0 : before) + n); refusalTotal += n; }
    }
    int refusalCount() { synchronized (refusals) { return refusalTotal; } }
    Map<String, Integer> refusalReasons() { synchronized (refusals) { return Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(refusals)); } }

    // ================================================================ lifecycle

    /** Removes the NPCs, tells the roster and participants, keeps the instance. */
    void abort(String message) {
        if (closed) return;
        if (message != null && !message.isEmpty()) {
            List<Player> told = new ArrayList<Player>(roster.members());
            for (Player p : participants().keySet()) if (!containsIdentity(told, p)) told.add(p);
            for (Player p : told) {
                try { if (p != null && !p.hasFinished()) p.sendMessage(message); }
                catch (RuntimeException unreachable) { Native950BossHooks.failed(this, "abort message", unreachable); }
            }
        }
        close();
    }

    /** Cancels the timeline, tells the Script, drops pending hazards and arena objects, removes every NPC (R5-deferred inside a pass). */
    void close() {
        if (closed) return;
        closed = true;
        for (TimerImpl t : timers) t.finished = true;
        timers.clear();
        Script current = script;
        if (current != null) {
            try { current.closed(this); } catch (Throwable failure) { if (!isolated(failure)) throw failure; Native950BossHooks.failed(current, "script.closed", failure); }
        }
        try { Native950BossDamage.battleClosed(this); } catch (Throwable failure) { if (!isolated(failure)) throw failure; Native950BossHooks.failed(this, "damage.battleClosed", failure); }
        try { Native950BossObjects.battleClosed(this); } catch (Throwable failure) { if (!isolated(failure)) throw failure; Native950BossHooks.failed(this, "objects.battleClosed", failure); }
        final List<NPC> leaving = npcs();
        Runnable removal = () -> { for (NPC npc : leaving) { try { removeNow(npc); } catch (Throwable failure) { if (!isolated(failure)) throw failure; Native950BossHooks.failed(this, "close.remove", failure); } } };
        synchronized (LOCK) {
            LIVE.remove(this);
            if (passDepth > 0) { DEFERRED.addLast(removal); return; }
        }
        removal.run();
    }

    boolean closed() { return closed; }

    /** From {@code Native950BossHooks.worldTick} (step 0): bookkeeping only (R3) - forgets NPCs that left the world by other means. */
    static void tickAll() {
        for (Native950BossBattle b : live()) {
            for (NPC npc : b.npcs()) {
                if (b.testCombat == null && npc.hasFinished() && !World.containsNPC(npc)) {
                    Native950BossCombat.detach(npc);
                    b.forget(npc);
                }
            }
        }
    }

    /** H39: every NPC is about to vanish; close every live battle (their NPCs are removed with the roster). */
    static void worldCleared() {
        for (Native950BossBattle b : live()) {
            try { b.close(); } catch (Throwable failure) { if (!isolated(failure)) throw failure; Native950BossHooks.failed(b, "worldCleared", failure); }
        }
        synchronized (LOCK) { LIVE.clear(); BY_NPC.clear(); }
    }

    // ================================================================ combat passes (R5), called by combat-seam

    /** An encounter pass starts: world mutations are queued until the matching {@link #endPass()}. */
    static void beginPass() { synchronized (LOCK) { passDepth++; } }

    /** An encounter pass ended: when no pass remains open, the queued mutations are applied in request order. */
    static void endPass() {
        synchronized (LOCK) { if (passDepth == 0) throw new IllegalStateException("endPass without beginPass"); passDepth--; if (passDepth > 0) return; }
        while (true) {
            Runnable next;
            synchronized (LOCK) { if (passDepth > 0 || DEFERRED.isEmpty()) return; next = DEFERRED.pollFirst(); }
            try { next.run(); } catch (Throwable failure) { if (!isolated(failure)) throw failure; Native950BossHooks.failed(Native950BossBattle.class, "deferred mutation", failure); }
        }
    }

    /** True while an encounter pass is open. */
    static boolean inPass() { synchronized (LOCK) { return passDepth > 0; } }

    // ================================================================ internals

    private void checkOpen() { if (closed) throw new IllegalStateException("This battle is closed"); }

    private WorldTile mapped(WorldTile sourceTile) {
        if (sourceTile == null) throw new IllegalArgumentException("null source tile");
        WorldTile tile = tile(sourceTile);
        if (tile == null) throw new IllegalArgumentException("Source tile " + sourceTile.getX() + "," + sourceTile.getY() + "," + sourceTile.getPlane() + " is outside the battle's instance");
        return tile;
    }

    private NPC create(int npcId, WorldTile tile, int size) {
        if (npcId < 0) throw new IllegalArgumentException("Negative NPC id " + npcId);
        return testCombat != null ? NPC.createNative950(npcId, tile, Math.max(1, size)) : NPC.createNative950Diagnostic(npcId, tile);
    }

    private void remember(NPC npc, boolean placed) {
        synchronized (LOCK) {
            npcs.add(npc);
            BY_NPC.put(npc, this);
            if (placed) placedOnly.put(npc, Boolean.TRUE);
        }
    }

    private void forget(NPC npc) {
        synchronized (LOCK) {
            npcs.remove(npc);
            if (BY_NPC.get(npc) == this) BY_NPC.remove(npc);
            placedOnly.remove(npc);
        }
    }

    /** Applies a world mutation now, or queues it while a pass is open. {@code created} is forgotten if an immediate placement fails. */
    void mutateObject(Runnable mutation) { mutate(mutation, null); }

    private void mutate(Runnable mutation, NPC created) {
        synchronized (LOCK) {
            if (passDepth > 0) {
                DEFERRED.addLast(() -> {
                    try { mutation.run(); }
                    catch (RuntimeException | Error failure) { if (created != null) forget(created); throw failure; }
                });
                return;
            }
        }
        try { mutation.run(); }
        catch (RuntimeException | Error failure) { if (created != null) forget(created); throw failure; }
    }

    Native950MeleeCombat combatOwner() { return testCombat != null ? testCombat : Native950BossCombat.worldCombat(); }

    private void placeFighting(NPC npc, Native950NpcCombatProfile profile, Native950BossEncounter encounter) {
        if (closed) { forget(npc); return; }
        if (testCombat != null) testCombat.register(npc, profile);
        else Native950World.getInstance().addAuthoredNpc(npc, profile, 0);
        try { combatOwner().attachEncounter(npc, profile, encounter, this); }
        catch (RuntimeException | Error failure) { removeFromWorld(npc, false); throw failure; }
    }

    private void placeWithoutFighter(NPC npc) {
        if (closed) { forget(npc); return; }
        if (testCombat != null) return;
        Native950World world = Native950World.getInstance();
        if (!world.hasAuthoredNpcCapacity()) throw new IllegalStateException("The native world has no room for another boss NPC");
        World.getRegion(npc.getRegionId(), true);
        World.addNative950Npc(npc);
        try {
            World.updateEntityRegion(npc);
            world.nativeNpcs().add(npc);
        } catch (RuntimeException failure) { World.removeNative950Npc(npc); throw failure; }
    }

    private void removeNow(NPC npc) {
        boolean placed;
        synchronized (LOCK) { placed = placedOnly.containsKey(npc); }
        combatOwner().detachEncounter(npc);
        forget(npc);
        removeFromWorld(npc, placed);
    }

    private void removeFromWorld(NPC npc, boolean placed) {
        if (testCombat != null) return;
        Native950World world = Native950World.getInstance();
        if (placed) world.nativeNpcs().remove(npc);
        else world.removeAuthoredNpc(npc);
        World.removeNative950Npc(npc);
    }

    private static boolean containsIdentity(List<Player> list, Player p) { for (Player q : list) if (q == p) return true; return false; }

    static boolean isolated(Throwable t) {
        return t instanceof RuntimeException || t instanceof LinkageError || t instanceof AssertionError || t instanceof StackOverflowError;
    }

    @Override public String toString() {
        return "Native950BossBattle[" + (key == null ? owner.key() : key.key) + (session == null ? " public" : " instance") + (closed ? " closed" : "") + "]";
    }

    // ================================================================ nested implementations

    private static final Comparator<TimerImpl> BY_DUE = (a, b) -> a.due != b.due ? Long.compare(a.due, b.due) : Long.compare(a.sequence, b.sequence);

    private static final class TimerImpl implements Timer {
        final long sequence;
        final String name;
        long due;
        final Consumer<Native950BossBattle> action;
        final Predicate<Native950BossBattle> keepGoing;
        final int interval;
        boolean finished;
        TimerImpl(long sequence, String name, long due, Consumer<Native950BossBattle> action, Predicate<Native950BossBattle> keepGoing, int interval) {
            this.sequence = sequence; this.name = name; this.due = due; this.action = action; this.keepGoing = keepGoing; this.interval = interval;
        }
        public void cancel() { finished = true; }
        public boolean done() { return finished; }
        public String name() { return name; }
        public long dueTick() { return due; }
        @Override public String toString() { return "Timer[" + name + " due " + due + (finished ? " done" : "") + "]"; }
    }

    private static final class RosterImpl implements Roster {
        private final List<Player> members = new ArrayList<Player>();
        private List<Player> atStart;
        private Player observed;
        private boolean multiple;
        private final Map<Player,Boolean> observedParty=new IdentityHashMap<Player,Boolean>();
        public synchronized void admit(Player p) { if (p != null && !containsIdentity(members, p)) members.add(p); if(atStart != null) observe(p); }
        public synchronized void release(Player p) { for (int i = 0; i < members.size(); i++) if (members.get(i) == p) { members.remove(i); return; } }
        public synchronized boolean contains(Player p) { return p != null && containsIdentity(members, p); }
        public synchronized List<Player> members() { return Collections.unmodifiableList(new ArrayList<Player>(members)); }
        /** Frozen when the kill clock starts ("n is the player count at the beginning of the fight"); the members before that. */
        public synchronized List<Player> atStart() { return atStart != null ? atStart : members(); }
        synchronized void unfreeze() { atStart = null; observed = null; multiple = false; observedParty.clear(); }
        synchronized void freeze() { observed = null; multiple = false; observedParty.clear(); atStart = Collections.unmodifiableList(new ArrayList<Player>(members)); for(Player p:members) observe(p); }
        synchronized void observe(Player p) { if(p==null)return; if(observed==null)observed=p;else if(observed!=p)multiple=true; if(observedParty.size()<=200)observedParty.put(p,Boolean.TRUE); }
        synchronized boolean solo(Player p) { return atStart!=null && observed==p && !multiple; }
        synchronized boolean atMost(Player p,int maximum){return atStart!=null&&observedParty.containsKey(p)&&observedParty.size()<=maximum&&observedParty.size()<=200;}
    }

    private static final class DamageEvent {
        final Player player; final long tick; final int lifePoints;
        DamageEvent(Player player, long tick, int lifePoints) { this.player = player; this.tick = tick; this.lifePoints = lifePoints; }
    }
}

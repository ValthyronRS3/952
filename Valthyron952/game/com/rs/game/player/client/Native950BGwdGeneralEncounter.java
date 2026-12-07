package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * BOSSAUTH gwd1 (4 Oct 2026): the general (role 0) of Bandos's Stronghold, Saradomin's Encampment and Zamorak's
 * Fortress. Kree'arra (agent zaros) and every bodyguard keep the shared {@link Native950Gwd1Encounter}; this subclass
 * replaces its role-0 callbacks for General Graardor, Commander Zilyana and K'ril Tsutsaroth, so the shared file keeps
 * Kree'arra's behaviour byte for byte. Every number is a row of {@code R/bosses/<key>/attacks.tsv} with its wiki page,
 * revision and quote (APPROXIMATED rows carry an {@code APX-gwd1-*} id, listed in temp/bossauth/status/gwd1-report.md).
 *
 * <p>Shared rules implemented here (each boss adds its own attacks and specials):
 * <ul>
 *   <li>Respawn after death follows the instance's spawn speed - "Standard: 72 seconds, Fast: 50 seconds, Fastest: 27
 *       seconds" (wiki Instance rev 37158127, "Players can now select the respawn rate of instanced God Wars Dungeon
 *       bosses") - and the public room the Standard time (DECISIONS #12, unpublished: APPROXIMATED). The general is a
 *       MODULE respawn so the timer counts from the death, not from the end of the death animation.</li>
 *   <li>Hard mode "stand under" stomp: 250 damage and a bind of the boss's own duration (Graardor 3 ticks, Zilyana the
 *       same shared rule, K'ril 3.6 seconds per wiki Bind rev 36991033).</li>
 *   <li>Battle cries with their voice-over: every line the wiki's Quotes section lists, played on the speech channel
 *       with the sound id the wiki's Bucket {@code sound_id} gives for the line's .ogg (CACHE-PROVEN via evidence c).</li>
 *   <li>The retail boss bar (structs 4929-4936) and the achievement observers of the shared family.</li>
 * </ul>
 */
abstract class Native950BGwdGeneralEncounter extends Native950Gwd1Encounter {
    final Family family;
    final Native950BossAttacks A;
    final boolean hardMode;
    private int respawnGeneration;
    private long nextStomp;

    Native950BGwdGeneralEncounter(Family family) {
        super(family, 0);
        this.family = family;
        this.A = Native950BossAttacks.load(family.room.key);
        this.hardMode = family.battle.hardMode();
        family.brain = this;
    }

    /** The encounter for {@code role} of {@code family}: gwd1's three generals, otherwise the shared encounter (Kree'arra, all bodyguards). */
    static Native950Gwd1Encounter create(Family family, int role) {
        if (role == 0) switch (family.room.faction) {
            case 0: return new Native950BGeneralGraardorEncounter(family);
            case 1: return new Native950BCommanderZilyanaEncounter(family);
            case 3: return new Native950BKrilTsutsarothEncounter(family);
            default: break;
        }
        return new Native950Gwd1Encounter(family, role);
    }

    // ------------------------------------------------------------------ per boss
    /** Battle cries (wiki Quotes) and their cache voice ids (wiki Bucket sound_id), index for index. */
    abstract String[] cries();
    abstract int[] voices();
    /** Per-tick scripted mechanics (specials, hazards); runs every tick before the attack decision. */
    void script(Native950BossFight f) { }
    /** True while a special suppresses the general's auto-attacks. */
    boolean busy(Native950BossFight f) { return false; }
    /** True while the general must not move by engine follow (default: whenever busy). */
    boolean holds(Native950BossFight f) { return busy(f); }
    /** Whether the general may attack {@code p} this turn (reach rule). */
    abstract boolean canAttack(Native950BossFight f, Player p);
    /** Starts a special instead of the auto-attack; false = attack normally. */
    boolean special(Native950BossFight f, Player p) { return false; }
    /** The auto-attack. */
    abstract void attack(Native950BossFight f, Player p);
    /** Clears every special/hazard of the current life (death, respawn, reset). */
    void clearState(Native950BossFight f) { }
    /** Hard-mode special API (Native950Gwd1HardMechanics.begin delegates here; type as the shared numbering). */
    void beginSpecial(Native950BossFight f, int type) { }
    int special() { return 0; }

    // ------------------------------------------------------------------ encounter callbacks
    @Override public void attached(Native950BossFight f) {
        f.setDefences(Native950BossProfiles.defences(family.room.key, f.npc().getId()));
        f.setRespawn(Native950BossFight.Respawn.MODULE);
        hud(f);
        spawned(f);
    }
    /** A (re)spawn of this life: the boss's spawn presentation. */
    void spawned(Native950BossFight f) { }
    @Override public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        return current != null && eligible.contains(current) ? current : f.nearest(eligible);
    }
    @Override public boolean move(Native950BossFight f) {
        if (holds(f)) return true;                                       // scripted (charge) or stationary specials
        // Hard mode: a player under the general is stomped, so he stays put instead of stepping off them first.
        boolean under = hardMode && anyoneUnder(f);
        if (under || f.target() != null && f.inMelee(f.target())) { f.npc().resetWalkSteps(); return true; }
        return f.target() == null;
    }
    @Override public boolean wantsIdleTicks(Native950BossFight f) { return hardMode; }
    @Override public boolean tick(Native950BossFight f) {
        if (family.achievement.started) for (Player member : f.battle().roster().members()) Native950AchievementGwd1.equipment(family.achievement, member);
        if (f.npc().isDead() || f.state() == Native950BossFight.State.HIDDEN) return false;
        script(f);
        if (hardMode && !f.npc().isDead() && !f.invulnerable() && f.now() >= nextStomp && anyoneUnder(f)) {   // "Running under Graardor will result in ..."
            standUnder(f);
            nextStomp = f.now() + f.profile().attackSpeed;
        }
        if (f.npc().isDead() || busy(f) || f.npc().isStunned() || f.now() < f.nextAttackTick()) return false;
        Player p = f.target();
        if (p == null || !canAttack(f, p)) return false;
        f.setNextAttack(f.profile().attackSpeed);
        family.guards(true);
        f.face(p);
        if (!special(f, p)) {
            cry(f);
            attack(f, p);
        }
        return false;
    }
    @Override public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) { }
    @Override public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) { return 0; }
    @Override public void died(Native950BossFight f, Player killer) {
        Native950BossHud.untrack(f.battle(), f.npc());
        family.deadAt[0] = f.now();
        clearState(f);
        scheduleRespawn(f);
    }
    @Override public void respawned(Native950BossFight f) {
        clearState(f);
        hud(f);
        family.battle.resetParticipants();
        family.guards(false);
        spawned(f);
    }
    @Override public void reset(Native950BossFight f) {
        clearState(f);
        f.heal(f.maxLifePoints());
    }

    // ------------------------------------------------------------------ shared mechanics
    private void hud(Native950BossFight f) {
        int[] normal = {4929, 4931, 4935, 4933};
        Native950BossHud.track(f.battle(), f.npc(), normal[family.room.faction] + (hardMode ? 1 : 0));
        Native950BossHud.mode(f.battle(), hardMode ? 2 : 1);
    }
    /** Hard mode: every player under the general is stomped for 250 and bound (on the general's attack turns). */
    void standUnder(Native950BossFight f) {
        Native950BossAttack stomp = A.attack("Standing-under bind");
        int bind = A.constant("standUnderBindTicks");
        for (Player p : f.eligible()) if (f.distance(p) == 0) {
            Native950BossFight.Result r = f.hit(p, stomp);
            if (r.applied() && !r.missed() && !p.isDead()) f.bind(p, bind);
        }
    }
    boolean anyoneUnder(Native950BossFight f) { for (Player p : f.eligible()) if (f.distance(p) == 0) return true; return false; }
    /** A battle cry with its voice-over (one sample decides, a second picks the line). */
    void cry(Native950BossFight f) {
        if (!f.random().chance(A.constant("cryChancePercent") / 100.0)) return;
        int line = f.random().between(0, cries().length - 1);
        f.say(cries()[line]);
        Native950BossPresentation.voice(f.battle(), voices()[line]);
    }
    /** Postpones the next auto-attack to at least {@code ticks} from now (never brings a later one forward). */
    static void later(Native950BossFight f, int ticks) { if (f.nextAttackTick() < f.now() + ticks) f.setNextAttack(ticks); }
    /** Death -> respawn on the instance's spawn speed (or the public room's Standard time). */
    int respawnTicks() {
        Native950BossInstances.Session s = family.battle.session();
        if (s == null) return A.constant("respawnPublic");
        int speed = s.settings().spawnSpeed;
        return A.constant(speed == 2 ? "respawnFastest" : speed == 1 ? "respawnFast" : "respawnStandard");
    }
    private void scheduleRespawn(Native950BossFight f) {
        final int generation = ++respawnGeneration;
        if (family.battle.closed()) return;
        family.battle.after(respawnTicks(), "gwd1 general respawn", b -> tryRespawn(f, generation));
    }
    private void tryRespawn(Native950BossFight f, int generation) {
        Native950BossBattle b = family.battle;
        if (generation != respawnGeneration || b.closed() || f.state() != Native950BossFight.State.HIDDEN) return;
        if (b.session() != null && b.session().expired()) return;      // "the boss will not respawn after it is killed"
        f.respawn();
        if (f.state() == Native950BossFight.State.HIDDEN && !b.closed()) b.after(1, "gwd1 general respawn retry", x -> tryRespawn(f, generation));
    }

    /** A builder pre-filled with a loaded attack's cited fields, for per-hit additions (on-land graphics, scaling, poison). */
    static Native950BossAttack.Builder copy(Native950BossAttack a) {
        Native950BossAttack.Builder b = Native950BossAttack.of(a.type()).name(a.name()).range(a.minLifePoints(), a.maxLifePoints())
                .accuracy(a.accuracy()).telegraphTicks(a.telegraphTicks());
        if (a.typeless()) b.hardness(a.hardness()); else b.prayer(a.prayer());
        if (a.oversized()) b.oversized();
        return b;
    }
    /** A copy whose maximum is scaled by {@code factor} (Zilyana's blood-spell power). */
    static Native950BossAttack.Builder scaled(Native950BossAttack a, double factor) {
        Native950BossAttack.Builder b = copy(a);
        if (factor != 1.0) b.range(a.minLifePoints(), (int) Math.min(Native950BossAttack.DISPLAY_MAX, Math.round(a.maxLifePoints() * factor)));
        return b;
    }
    /** Every eligible player in the arena gets a red game message (the wiki's in-game notices). */
    static void notice(Native950BossFight f, String text) {
        for (Player p : f.eligible()) p.sendMessage("<col=ff0000>" + text + "</col>");
    }

    // ------------------------------------------------------------------ geometry (pure; JUnit)
    /** The side of a {@code size} footprint starting at {@code origin} that {@code to} lies on along one axis: -1 before, +1 after, 0 within its span. */
    static int axis(int origin, int size, int to) { return to < origin ? -1 : to > origin + size - 1 ? 1 : 0; }
    /**
     * The {@code depth}-deep band directly in front of a {@code size} footprint at (nx, ny) facing (dx, dy): per axis,
     * +1 -> [n+size, n+size+depth-1], -1 -> [n-depth, n-1], 0 -> the footprint's own span.
     */
    static boolean inFront(int nx, int ny, int size, int dx, int dy, int depth, int px, int py) {
        if (dx == 0 && dy == 0) return false;
        return within(nx, size, dx, depth, px) && within(ny, size, dy, depth, py);
    }
    private static boolean within(int n, int size, int d, int depth, int p) {
        if (d > 0) return p >= n + size && p <= n + size + depth - 1;
        if (d < 0) return p >= n - depth && p <= n - 1;
        return p >= n && p <= n + size - 1;
    }
    static boolean inFront(NPC n, int dx, int dy, int depth, WorldTile p) {
        return p != null && p.getPlane() == n.getPlane() && inFront(n.getX(), n.getY(), n.getSize(), dx, dy, depth, p.getX(), p.getY());
    }
    static boolean under(NPC n, WorldTile p) {
        return p != null && p.getPlane() == n.getPlane() && p.getX() >= n.getX() && p.getY() >= n.getY()
                && p.getX() < n.getX() + n.getSize() && p.getY() < n.getY() + n.getSize();
    }
    /** Eligible players in front of the general toward (dx, dy). */
    static List<Player> front(Native950BossFight f, int dx, int dy, int depth) {
        List<Player> out = new ArrayList<Player>();
        for (Player p : f.eligible()) if (inFront(f.npc(), dx, dy, depth, p)) out.add(p);
        return out;
    }
}

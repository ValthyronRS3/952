package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSES10 kezalam: Kezalam, the Wanderer's fight (wiki "Sanctum of Rebirth/Strategies" rev 37180951, hard mode rev
 * 37176137, "Kezalam, the Wanderer" rev 37170886). Every number comes from resources/native950/bosses/kezalam/attacks.tsv;
 * geometry that the wiki describes only in words is flagged APPROXIMATED there and in the report.
 *
 * <p>All geometry is in SOURCE coordinates of region 21783 (plane 1) and mapped through the battle.
 */
final class Native950BKezalamEncounter implements Native950BossEncounter, Native950BossBattle.Script {
    static final String KEY = Native950BKezalam.KEY;
    static final Native950BossAttacks A = Native950BossAttacks.load(KEY);
    /** BOSSAUTH sanctum: headbars (presentation.tsv BAR rows, INFERRED): 7 = the boss adrenaline bar (gold over grey), 49 = the blue charge bar. */
    static final int ADRENALINE_BAR = 7, CHARGE_BAR = 49;
    // BOSSES10-VIS kezalam: every sequence / telegraph spot is a visuals.tsv role played through Native950BKezalamVisuals.

    enum Special { SCATTERED, TARGETED, LINE, PRISON, SCARABS, SCATTERED_OR_TARGETED }
    /** The wiki "Attack rotation" tables (identical in hard mode). */
    static final Special[][] ROTATION = {
        {Special.SCATTERED, Special.PRISON, Special.TARGETED, Special.SCATTERED, Special.SCARABS, Special.TARGETED},
        {Special.TARGETED, Special.PRISON, Special.LINE, Special.TARGETED, Special.SCARABS, Special.LINE},
        {Special.SCATTERED_OR_TARGETED, Special.PRISON, Special.LINE, Special.SCATTERED_OR_TARGETED, Special.PRISON, Special.LINE}};

    final Native950BKezalam module;
    final Native950BossBattle battle;
    final boolean hard;
    Native950BossFight fight;
    NPC kezalam;
    final NPC[] obelisks = new NPC[2];
    final boolean[] obeliskAlive = {true, true};
    int phase = 1, autos, specialIndex, teamSize = 1, generation, sweepsLeft;
    boolean started, siphoning, sweeping, siphonClamp, defeated;
    long next, siphonEnd, nextHeal, nextSweep, siphonShown;
    String lastSpecial = "none", lastYell = "";
    final List<Blast> blasts = new ArrayList<Blast>();
    final List<Bomb> bombs = new ArrayList<Bomb>();
    final Map<NPC, Native950BKezalamAdds.Scarab> scarabs = new IdentityHashMap<NPC, Native950BKezalamAdds.Scarab>();
    final Map<Long, NPC> shards = new HashMap<Long, NPC>();
    /** Everyone present at the kill (members and damagers): the group that continues to Nakatra together. */
    final Set<Player> party = new LinkedHashSet<Player>();

    Native950BKezalamEncounter(Native950BKezalam module, Native950BossBattle battle, boolean hard) {
        this.module = module; this.battle = battle; this.hard = hard;
        autos = A.constant("autosPerSpecial");   // "Phase 1: Sanctum Blast (scattered)" opens the fight
    }

    // ------------------------------------------------------------------ setup
    static Native950NpcCombatProfile profile(boolean hard, int teamSize) {
        int base = hard ? A.constant("lifePointsHard") : Native950BossProfiles.row(KEY, Native950BKezalam.KEZALAM).lifePoints;
        Native950BossProfiles.Scale s = new Native950BossProfiles.Scale().lifePoints(base * Math.max(1, teamSize));
        if (hard) s.affinity(1, A.constant("affMeleeHard")).affinity(2, A.constant("affRangedHard")).affinity(3, A.constant("affMagicHard"));
        return Native950BossProfiles.derive(KEY, Native950BKezalam.KEZALAM, s);
    }
    static Native950NpcCombatProfile addProfile(int npcId, String lpConstant) {
        return Native950BossProfiles.derive(KEY, npcId, new Native950BossProfiles.Scale().lifePoints(A.constant(lpConstant)));
    }
    /** Spawns Kezalam (dormant until engaged) and both obelisks (immune until the siphon). */
    void spawn() {
        kezalam = battle.spawn(Native950BKezalam.KEZALAM, Native950BKezalam.HOME, profile(hard, 1), this);
        obelisks[0] = battle.spawn(Native950BKezalam.OBELISK_N, Native950BKezalam.OBELISK_NORTH,
                addProfile(Native950BKezalam.OBELISK_N, hard ? "obeliskLpHard" : "obeliskLp"), new Native950BKezalamAdds.Obelisk(this, 0));
        obelisks[1] = battle.spawn(Native950BKezalam.OBELISK_S, Native950BKezalam.OBELISK_SOUTH,
                addProfile(Native950BKezalam.OBELISK_S, hard ? "obeliskLpHard" : "obeliskLp"), new Native950BKezalamAdds.Obelisk(this, 1));
    }

    public void attached(Native950BossFight f) {
        fight = f;
        f.setDefences(Native950BossProfiles.defences(KEY, Native950BKezalam.KEZALAM));
        f.setRespawn(Native950BossFight.Respawn.NEVER);   // a dungeon boss: the next attempt is a new instance
    }
    /**
     * Aggressive ("aggressive = Yes"), but the obelisks can be reached before the fight ("Just be careful not to get too
     * close to Kezalam when attempting to reach the obelisks"): she picks up a player who attacks her or who comes within
     * const:aggroRange tiles (APPROXIMATED radius).
     */
    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        if (current != null && eligible.contains(current)) return current;
        List<Player> engaged = f.engaged(), candidates = new ArrayList<Player>();
        for (Player p : eligible) if (engaged.contains(p) || started || f.distance(p) >= 0 && f.distance(p) <= A.constant("aggroRange")) candidates.add(p);
        return f.nearest(candidates);
    }
    public boolean move(Native950BossFight f) { Player t = f.target(); if (t != null) f.face(t); return true; }   // "stays there the entire fight"
    public boolean tick(Native950BossFight f) { return false; }

    // ------------------------------------------------------------------ helpers
    long now() { return Native950BossClock.now(); }
    int autoTicks() { return A.constant(hard ? "autoTicksHard" : "autoTicks"); }
    int blastTelegraph() { return A.constant(hard ? "blastTelegraphTicksHard" : "blastTelegraphTicks"); }
    int targetedGap() { return A.constant(hard ? "targetedGapHard" : "targetedGap"); }
    WorldTile world(WorldTile source) { return battle.tile(source); }
    WorldTile source(WorldTile world) {
        if (world == null) return null;
        if (battle.instance() == null) return new WorldTile(world);
        WorldTile s = Native950BossAreas.sourceOf(battle.instance(), world);
        return s == null ? new WorldTile(world) : s;
    }
    static boolean onFloor(int x, int y) { return x >= Native950BKezalam.FLOOR_X1 && x <= Native950BKezalam.FLOOR_X2 && y >= Native950BKezalam.FLOOR_Y1 && y <= Native950BKezalam.FLOOR_Y2; }
    /** Roster members standing on the arena floor, alive. */
    List<Player> arenaPlayers() {
        List<Player> out = new ArrayList<Player>();
        for (Player p : battle.roster().members()) {
            if (p == null || p.isDead() || p.hasFinished() || kezalam == null || p.getPlane() != kezalam.getPlane()) continue;
            WorldTile s = source(p);
            if (s != null && onFloor(s.getX(), s.getY())) out.add(p);
        }
        return out;
    }
    int threshold() {
        int divisor = A.constant("phaseDivisor"), max = fight.maxLifePoints();
        return phase == 1 ? (int) ((long) max * (divisor - 1) / divisor) : phase == 2 ? max / divisor : 0;
    }
    void later(int ticks, String name, Runnable action) {
        final int expected = generation;
        if (ticks <= 0) { action.run(); return; }
        battle.after(ticks, name, b -> { if (expected == generation && !defeated && kezalam != null && !kezalam.hasFinished()) action.run(); });
    }
    /** Every Kezalam damage source skips a Recently Resurrected player (rev 36795594 "Immunity to damage"). */
    void hit(Native950BossFight source, Player p, String attack) {
        if (p == null || p.isDead() || Native950BKezalamSanctum.immune(p)) return;
        source.hit(p, A.attack(attack));
    }
    void yell(String text) {
        lastYell = text;
        fight.say(text);
        // BOSSAUTH sanctum: the transcript's chat row - "Kezalam, the Wanderer" in #458391, the yell in #99FF99.
        Native950BKezalamSanctum.chatRow("Kezalam, the Wanderer", Native950BKezalamSanctum.NAME_COLOUR, text, battle.roster().members());
    }
    void announce(String text) { for (Player p : battle.roster().members()) if (p != null && !p.hasFinished()) p.sendMessage(text); }

    // ------------------------------------------------------------------ the battle script
    public void tick(Native950BossBattle b) {
        // BOSSES10-VIS: expired Recently Resurrected / Resurrection Sickness countdowns come off the buff bars.
        if (!hard) for (Player p : battle.roster().members()) if (p != null && !p.hasFinished()) Native950BKezalamVisuals.expire(p, Native950BKezalamSanctum.immune(p), Native950BKezalamSanctum.sick(p));
        if (fight == null || kezalam == null || defeated || kezalam.isDead() || kezalam.hasFinished()) return;
        long now = now();
        tickBlasts(now); tickBombs(now); tickSiphon(now);
        if (!started) { if (!f_engaged()) return; start(); }
        // BOSSAUTH sanctum: the adrenaline bar above her head (headbar 7, INFERRED): "Each auto-attack fills 25% of her adrenaline
        // bar, and the special attacks drain the bar fully"; "Kezalam's adrenaline carries over between phases".
        Native950BossPresentation.bar(kezalam, ADRENALINE_BAR, Math.min(255, autos * 255 / A.constant("autosPerSpecial")));
        if (siphoning || sweeping || now < next) return;
        if (kezalam.isStunned()) { next = now + 1; return; }   // "Kezalam is susceptible to stuns": a stunned NPC does not act
        Player t = target();
        if (t == null) return;
        if (autos >= A.constant("autosPerSpecial")) special(t); else auto(t);
    }
    private boolean f_engaged() { return fight.target() != null || !fight.engaged().isEmpty() || !battle.participants().isEmpty(); }
    Player target() {
        Player t = fight.target();
        List<Player> in = arenaPlayers();
        if (t != null && in.contains(t)) return t;
        t = fight.nearest(in);
        fight.setTarget(t);
        return t;
    }
    void start() {
        started = true;
        Native950BossHud.track(battle, kezalam, 49996);
        Native950BossHud.mode(battle, hard ? 1 : 0); // 17553: Sanctum's own Normal/Hard switch
        Native950BossHud.phase(battle, phase - 1);
        List<Player> members = battle.roster().members();
        teamSize = Math.max(1, Math.min(A.constant("maxPlayers"), members.size()));
        // "the enemies' health being scaled accordingly to team size" (Strategies overview table: 600k per player)
        if (teamSize > 1) fight.setProfile(profile(hard, teamSize), false);
        next = now();
    }

    void auto(Player t) {
        autos++;
        next = now() + autoTicks();
        fight.face(t);
        if (fight.inMelee(t)) { Native950BKezalamVisuals.animate(fight, "boss.auto.melee"); hit(fight, t, "Melee auto"); return; }
        Native950BKezalamVisuals.animate(fight, "boss.auto.magic");
        final Player victim = t;
        later(A.telegraphTicks("Magic auto"), "Kezalam magic auto", () -> hit(fight, victim, "Magic auto"));
    }

    void special(Player t) {
        Special s = ROTATION[phase - 1][specialIndex];
        specialIndex = (specialIndex + 1) % ROTATION[phase - 1].length;
        autos = 0;
        if (s == Special.SCATTERED_OR_TARGETED)
            s = "Sanctum Blast (scattered)".equals(A.pick(fight.random(), "phase3")) ? Special.SCATTERED : Special.TARGETED;
        // "Destroying both obelisks will prevent volatile scarab akhs ... replaced by Moonstone Prison + Soul Bomb"
        if (s == Special.SCARABS && !obeliskAlive[0] && !obeliskAlive[1]) s = Special.PRISON;
        lastSpecial = s.name();
        int busy = 0;
        switch (s) {
            case SCATTERED: {
                int count = hard ? 1 + A.constant("blastExtraHard") : 1;
                for (int i = 0; i < count; i++) later(i * targetedGap(), "Kezalam scattered blast", this::scattered);
                busy = (count - 1) * targetedGap();
                break;
            }
            case TARGETED: {
                int count = A.constant("targetedCount") + (hard ? A.constant("blastExtraHard") : 0);
                for (int i = 0; i < count; i++) later(i * targetedGap(), "Kezalam targeted blast", this::targeted);
                busy = (count - 1) * targetedGap();
                break;
            }
            // BOSSES10-VIS: "Fixed an issue where Kezalam's line attack didn't apply an attack delay, resulting in the
            // animation being cut short" (5 Aug 2024): the line's own delay covers its 7-tick animation.
            case LINE: line(t); busy = Math.max(0, A.constant("lineAttackDelayTicks") - autoTicks()); break;
            case PRISON: prison(); break;
            case SCARABS: scarabs(); break;
            default: throw new IllegalStateException("unmapped special " + s);
        }
        next = now() + busy + autoTicks();
    }

    // ------------------------------------------------------------------ Sanctum Blast
    static final class Blast {
        final List<int[]> squares; final long telegraph, land; final String attack; final int size; long shownAt = -1;
        Blast(List<int[]> squares, long telegraph, long land, String attack, int size) { this.squares = squares; this.telegraph = telegraph; this.land = land; this.attack = attack; this.size = size; }
        boolean covers(int x, int y) { for (int[] q : squares) if (x >= q[0] && x <= q[2] && y >= q[1] && y <= q[3]) return true; return false; }
    }
    static int[] square(int cx, int cy, int size) { int lo = -(size / 2), hi = lo + size - 1; return new int[]{cx + lo, cy + lo, cx + hi, cy + hi}; }
    void blast(List<int[]> squares, int messageToTelegraph, int telegraphToDamage, String attack, int size) {
        long t = now() + messageToTelegraph;
        Blast b = new Blast(squares, t, t + telegraphToDamage, attack, size);
        blasts.add(b);
        if (messageToTelegraph <= 0) show(b, now());   // "no time from message to telegraphing": this tick, not the next
    }
    /**
     * BOSSES10-VIS: one spot per square on the telegraph tick; its own sequence lasts exactly until the landing (visuals.tsv
     * tele.*). A square whose centre lies past the floor edge (APX scattered geometry) is drawn from the nearest floor tile.
     */
    void show(Blast b, long now) {
        if (b.shownAt >= 0 || now < b.telegraph || now >= b.land) return;
        b.shownAt = now;
        for (int[] q : b.squares) {
            int cx = Math.max(Native950BKezalam.FLOOR_X1, Math.min(Native950BKezalam.FLOOR_X2, (q[0] + q[2] + 1) / 2));
            int cy = Math.max(Native950BKezalam.FLOOR_Y1, Math.min(Native950BKezalam.FLOOR_Y2, (q[1] + q[3] + 1) / 2));
            Native950BKezalamVisuals.telegraph(fight, world(new WorldTile(cx, cy, Native950BKezalam.CENTRE.getPlane())), b.size, (int) (b.land - b.telegraph));
        }
    }
    /**
     * "Dhaaarken" - "large 7x7 grid with a gap between tiles; gap is smaller if closer to the boss" (APPROXIMATED
     * geometry, APX-kezalam-scattered-geometry): 7x7 squares centred on the boss and at offsets 8 (one-tile gap) and 17
     * (two-tile gap) along each axis, clipped to the floor.
     */
    static List<int[]> scatteredSquares() {
        int size = A.constant("scatteredSize"), cx = Native950BKezalam.CENTRE.getX(), cy = Native950BKezalam.CENTRE.getY();
        int[] xs = {-8, 0, 8}, ys = {-17, -8, 0, 8, 17};
        List<int[]> out = new ArrayList<int[]>();
        for (int dx : xs) for (int dy : ys) out.add(square(cx + dx, cy + dy, size));
        return out;
    }
    void scattered() {
        yell("Dhaaarken");
        Native950BKezalamVisuals.animate(fight, "boss.blast.scattered");
        blast(scatteredSquares(), A.constant("blastMessageTicks"), blastTelegraph(), "Sanctum Blast (scattered)", A.constant("scatteredSize"));
    }
    /** "Graaah" (someone within 2 tiles), "Kyaaa" (3-6 tiles) or "Hrrrr" (further), decided when each blast triggers. */
    void targeted() {
        List<Player> in = arenaPlayers();
        if (in.isEmpty()) return;
        int nearest = Integer.MAX_VALUE;
        for (Player p : in) { int d = fight.distance(p); if (d >= 0) nearest = Math.min(nearest, d); }
        int cx = Native950BKezalam.CENTRE.getX(), cy = Native950BKezalam.CENTRE.getY();
        List<int[]> squares = new ArrayList<int[]>();
        if (nearest <= A.constant("graaahRange")) {
            yell("Graaah");
            Native950BKezalamVisuals.animate(fight, "boss.blast.graaah");
            squares.add(square(cx, cy, A.constant("graaahSize")));
            blast(squares, 0, blastTelegraph(), "Sanctum Blast (targeted)", A.constant("graaahSize"));
        } else if (nearest <= A.constant("kyaaaRange")) {
            yell("Kyaaa");
            Native950BKezalamVisuals.animate(fight, "boss.blast.targeted");
            int size = A.constant("kyaaaSize");
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) squares.add(square(cx + dx * size, cy + dy * size, size));
            blast(squares, A.constant("blastMessageTicks"), blastTelegraph(), "Sanctum Blast (targeted)", size);
        } else {
            yell("Hrrrr");
            Native950BKezalamVisuals.animate(fight, "boss.blast.targeted");
            int size = A.constant("hrrrrSize");
            for (Player p : in) if (fight.distance(p) > A.constant("kyaaaRange")) { WorldTile s = source(p); squares.add(square(s.getX(), s.getY(), size)); }
            blast(squares, A.constant("blastMessageTicks"), blastTelegraph(), "Sanctum Blast (targeted)", size);
        }
    }
    /** "Paiiin" - 3x3 squares along the row or column through the target, from both edges to the middle, one step per tick. */
    void line(Player t) {
        yell("Paiiin");
        Native950BKezalamVisuals.animate(fight, "boss.line");
        WorldTile s = source(t);
        boolean row = fight.random().chance(0.5);   // row/column choice unpublished: even odds (APX-kezalam-line-axis)
        List<List<int[]>> steps = lineSteps(s.getX(), s.getY(), row);
        for (int k = 0; k < steps.size(); k++)
            blast(steps.get(k), k * A.constant("lineStepTicks"), A.constant("lineTelegraphTicks"), "Sanctum Blast (line)", A.constant("lineSize"));
    }
    static List<List<int[]>> lineSteps(int px, int py, boolean row) {
        int size = A.constant("lineSize");
        int lo = row ? Native950BKezalam.FLOOR_X1 : Native950BKezalam.FLOOR_Y1, hi = row ? Native950BKezalam.FLOOR_X2 : Native950BKezalam.FLOOR_Y2;
        int bandLo = Math.max(row ? Native950BKezalam.FLOOR_Y1 : Native950BKezalam.FLOOR_X1, (row ? py : px) - size / 2);
        int bandHi = Math.min(row ? Native950BKezalam.FLOOR_Y2 : Native950BKezalam.FLOOR_X2, bandLo + size - 1);
        int count = (hi - lo + 1) / size;
        List<List<int[]>> steps = new ArrayList<List<int[]>>();
        for (int a = 0, b = count - 1; a <= b; a++, b--) {
            List<int[]> step = new ArrayList<int[]>();
            for (int i : a == b ? new int[]{a} : new int[]{a, b}) {
                int s1 = lo + i * size, s2 = s1 + size - 1;
                step.add(row ? new int[]{s1, bandLo, s2, bandHi} : new int[]{bandLo, s1, bandHi, s2});
            }
            steps.add(step);
        }
        return steps;
    }
    void tickBlasts(long now) {
        for (Iterator<Blast> it = blasts.iterator(); it.hasNext(); ) {
            Blast b = it.next();
            show(b, now);
            if (now < b.land) continue;
            it.remove();
            for (Player p : arenaPlayers()) { WorldTile s = source(p); if (b.covers(s.getX(), s.getY())) hit(fight, p, b.attack); }
        }
    }

    // ------------------------------------------------------------------ Moonstone Prison + Soul Bomb
    static final class Bomb {
        final WorldTile centre; final long land; final List<NPC> prison;
        Bomb(WorldTile centre, long land, List<NPC> prison) { this.centre = centre; this.land = land; this.prison = prison; }
    }
    void prison() {
        // BOSSAUTH sanctum: "a quick filling blue bar will appear ... lasting only 3 ticks" / "Use Anticipation before the blue
        // bar (above yourself) fills up": the blue charge headbar 49 over every player in the arena, full on the trap tick (INFERRED).
        int barTicks = A.constant("prisonBarTicks");
        for (int t = 0; t < barTicks; t++) {
            final int fill = (t + 1) * 255 / barTicks;
            later(t, "Kezalam prison bar", () -> { for (Player p : arenaPlayers()) Native950BossPresentation.bar(p, CHARGE_BAR, fill); });
        }
        Native950BKezalamVisuals.animate(fight, "boss.prison");
        later(A.constant("prisonBarTicks"), "Kezalam moonstone prison", () -> { for (Player p : arenaPlayers()) trap(p); });
    }
    void trap(Player p) {
        WorldTile at = source(p);
        if (fight.distance(p) <= 1) {   // "Players within melee range of Kezalam will get knocked back one tile"
            int k = A.constant("prisonKnockback");
            int dx = Integer.signum(at.getX() - Native950BKezalam.CENTRE.getX()), dy = Integer.signum(at.getY() - Native950BKezalam.CENTRE.getY());
            WorldTile to = new WorldTile(at.getX() + dx * k, at.getY() + dy * k, at.getPlane());
            if (onFloor(to.getX(), to.getY()) && Native950BossAreas.floorFree(world(to), 1)) { fight.knockback(p, world(to), 1); at = to; }
        }
        int ticks = A.constant("prisonStunTicks");
        fight.stun(p, ticks); fight.bind(p, ticks);
        List<NPC> prison = new ArrayList<NPC>();
        int variant = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (dx == 0 && dy == 0) continue;
            WorldTile t = new WorldTile(at.getX() + dx, at.getY() + dy, at.getPlane());
            NPC shard = shard(t, variant++ % 6);
            if (shard != null) prison.add(shard);
        }
        bombs.add(new Bomb(at, now() + A.constant("bombTicks"), prison));
    }
    static long tileKey(WorldTile t) { return ((long) t.getX() << 20) | ((long) t.getY() << 2) | t.getPlane(); }
    /** A new shard, or the existing one with stacked life points ("the shards' life points will stack"). */
    NPC shard(WorldTile source, int variant) {
        if (!onFloor(source.getX(), source.getY())) return null;
        NPC existing = shards.get(tileKey(source));
        String lp = hard ? "shardLpHard" : "shardLp";
        if (existing != null && !existing.isDead() && !existing.hasFinished()) {
            Native950BossFight sf = battle.fight(existing);
            if (sf != null) {
                int hp = existing.getHitpoints();
                sf.setProfile(Native950BossProfiles.derive(KEY, existing.getId(), new Native950BossProfiles.Scale().lifePoints(sf.maxLifePoints() + A.constant(lp))), false);
                existing.setHitpoints(hp + A.constant(lp) / 10);
            }
            return existing;
        }
        WorldTile w = world(source);
        if (w == null || !Native950BossAreas.floorFree(w, 1)) return null;
        int id = Native950BKezalam.SHARD_FIRST + variant;
        NPC n = battle.spawn(id, source, addProfile(id, lp), new Native950BKezalamAdds.Shard(this, source));
        shards.put(tileKey(source), n);
        return n;
    }
    void shardGone(WorldTile source, NPC n) { if (shards.get(tileKey(source)) == n) shards.remove(tileKey(source)); }
    void tickBombs(long now) {
        for (Iterator<Bomb> it = bombs.iterator(); it.hasNext(); ) {
            Bomb b = it.next();
            if (now < b.land) continue;
            it.remove();
            int r = A.constant("bombRadius");
            for (Player p : arenaPlayers()) {
                WorldTile s = source(p);
                if (Math.max(Math.abs(s.getX() - b.centre.getX()), Math.abs(s.getY() - b.centre.getY())) <= r) hit(fight, p, "Soul Bomb");
            }
            // Normal mode: the bomb destroys the shards near it; hard mode: "no longer destroys the moonstone shards".
            if (!hard) for (NPC n : b.prison) if (!n.isDead() && !n.hasFinished()) { removeShard(n); }
        }
    }
    void removeShard(NPC n) {
        for (Iterator<Map.Entry<Long, NPC>> it = shards.entrySet().iterator(); it.hasNext(); ) if (it.next().getValue() == n) it.remove();
        battle.remove(n);
    }

    // ------------------------------------------------------------------ Unstable Scarabs
    void scarabs() {
        int per = A.constant("scarabsPerPlayer"), players = Math.max(1, arenaPlayers().size());
        List<Integer> from = new ArrayList<Integer>();
        for (int i = 0; i < 2; i++) if (obeliskAlive[i]) from.add(i);
        if (from.isEmpty()) { prison(); return; }
        Native950BKezalamVisuals.animate(fight, "boss.scarabs");
        for (int n = 0; n < per * players; n++) {
            int o = from.get(n % from.size());
            WorldTile tile = freeNear(o == 0 ? Native950BKezalam.OBELISK_NORTH : Native950BKezalam.OBELISK_SOUTH);
            if (tile == null) continue;
            Native950BKezalamAdds.Scarab s = new Native950BKezalamAdds.Scarab(this);
            NPC npc = battle.spawn(Native950BKezalam.SCARAB, tile, addProfile(Native950BKezalam.SCARAB, hard ? "scarabLpHard" : "scarabLp"), s);
            scarabs.put(npc, s);
        }
    }
    WorldTile freeNear(WorldTile centre) {
        for (int r = 1; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            WorldTile t = new WorldTile(centre.getX() + dx, centre.getY() + dy, centre.getPlane());
            if (!onFloor(t.getX(), t.getY())) continue;
            WorldTile w = world(t);
            if (w != null && Native950BossAreas.floorFree(w, 1) && !occupied(w)) return t;
        }
        return null;
    }
    boolean occupied(WorldTile w) { for (NPC n : battle.npcs()) if (!n.hasFinished() && !n.isDead() && n.getX() == w.getX() && n.getY() == w.getY() && n.getPlane() == w.getPlane()) return true; return false; }
    int scarabChargeTicks() { return A.constant(hard ? "scarabChargeTicksHard" : "scarabChargeTicks"); }

    // ------------------------------------------------------------------ Moonstone Obelisks
    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (Native950BKezalamSanctum.sick(hit.source())) hit.setLifePoints(hit.lifePoints() * (100 - A.constant("sicknessPercent")) / 100.0);
        // "Kezalam will become immune to attacks, siphoning from the Moonstone Obelisks"
        if (siphoning || sweeping || siphonClamp) { hit.setLifePoints(0); return; }
        int threshold = threshold();
        if (threshold > 0 && f.lifePoints() - hit.lifePoints() <= threshold) {
            hit.setLifePoints(Math.max(0, f.lifePoints() - threshold));
            siphonClamp = true;
        }
    }
    void tickSiphon(long now) {
        if (!siphoning && !sweeping && started && (siphonClamp || threshold() > 0 && fight.lifePoints() <= threshold())) startSiphon(now);
        if (siphoning) {
            if (now >= nextHeal) { nextHeal = now + A.constant("obeliskHealTicks"); fight.heal(A.constant("obeliskHeal")); }
            // BOSSAUTH sanctum: "indicated by the progress bar temporarily replacing the boss's life points on the top of the
            // interface" - the HUD's second bar (script 17545 draws varbits 53295/53296 in place of the life points while both
            // are positive) counts the 40 ticks down (direction APX-kezalam-obelisk-timer-direction).
            Native950BossHud.bar(battle, 2, (int) Math.max(1, siphonEnd - now), A.constant("obeliskTimerTicks"));
            // The siphon channel is replayed whenever its sequence has run out (visuals.tsv boss.siphon).
            int channel = Native950BKezalamVisuals.id("boss.siphon");
            if (channel >= 0 && now - siphonShown >= Native950BKezalamVisuals.ticks(channel)) { siphonShown = now; fight.animate(channel); }
            if (now >= siphonEnd) timeout(now);
        }
        if (sweeping && now >= nextSweep) {
            sweepsLeft--;
            sweep();
            if (sweepsLeft > 0) { nextSweep = now + A.constant("sweepDelayTicks"); Native950BKezalamVisuals.animate(fight, "boss.sweep.second"); }
            else { sweeping = false; next = now + autoTicks(); }
        }
    }
    void startSiphon(long now) {
        siphonClamp = false; siphoning = true;
        siphonEnd = now + A.constant("obeliskTimerTicks");
        nextHeal = now + A.constant("obeliskHealTicks");
        siphonShown = now;
        Native950BKezalamVisuals.animate(fight, "boss.siphon");
        for (int i = 0; i < 2; i++) setObeliskVulnerable(i, obeliskAlive[i]);
        announce("Kezalam is pulling power from the obelisks. Destroy them!");
    }
    void setObeliskVulnerable(int i, boolean on) {
        if (obelisks[i] == null || obelisks[i].isDead() || obelisks[i].hasFinished()) return;
        Native950BossFight of = battle.fight(obelisks[i]);
        if (of != null) of.setInvulnerable(!on);
    }
    boolean obeliskVulnerable(int i) { Native950BossFight of = obelisks[i] == null ? null : battle.fight(obelisks[i]); return of != null && !of.invulnerable(); }
    /** "it will become invulnerable and Kezalam will unleash a massive sanctum blast ... twice". */
    void timeout(long now) {
        siphoning = false;
        Native950BossHud.bar(battle, 2, 0, 0); // BOSSAUTH sanctum: the life points return
        for (int i = 0; i < 2; i++) setObeliskVulnerable(i, false);
        sweeping = true; sweepsLeft = 2;
        nextSweep = now + A.constant("sweepDelayTicks");
        // Each sweep's sequence starts sweepDelayTicks before its blast (blast frame ~2.3 ticks in; visuals.tsv boss.sweep.*).
        Native950BKezalamVisuals.animate(fight, "boss.sweep.first");
    }
    /** No floor telegraph; "the areas north and south of each respective obelisk being safe spots". */
    boolean sweepSafe(WorldTile s) {
        if (obeliskAlive[0] && s.getY() > Native950BKezalam.OBELISK_NORTH.getY() && Math.abs(s.getX() - Native950BKezalam.OBELISK_NORTH.getX()) <= 1) return true;
        return obeliskAlive[1] && s.getY() < Native950BKezalam.OBELISK_SOUTH.getY() && Math.abs(s.getX() - Native950BKezalam.OBELISK_SOUTH.getX()) <= 1;
    }
    void sweep() {
        for (Player p : arenaPlayers()) if (!sweepSafe(source(p))) hit(fight, p, "Obelisk sweep");
    }
    /** "The siphoning ends and next phase begins when one of the obelisks is destroyed." */
    void obeliskDestroyed(int i) {
        obeliskAlive[i] = false;
        if (!siphoning) return;
        siphoning = false;
        Native950BossHud.bar(battle, 2, 0, 0); // BOSSAUTH sanctum: the life points return
        for (int j = 0; j < 2; j++) setObeliskVulnerable(j, false);
        phase = Math.min(3, phase + 1);
        Native950BossHud.phase(battle, phase - 1);
        next = now() + autoTicks();
    }

    // ------------------------------------------------------------------ lifecycle
    public void statusApplied(Native950BossFight f, Player source, Native950BossFight.StatusKind kind, int ticks) {
        if (kind == Native950BossFight.StatusKind.STUN) next = Math.max(next, now() + ticks);
    }
    public void died(Native950BossFight f, Player credited) {
        defeated = true; generation++;
        Native950BossHud.close(battle);
        blasts.clear(); bombs.clear();
        for (NPC n : new ArrayList<NPC>(battle.npcs())) if (n != kezalam && !n.hasFinished()) battle.remove(n);
        scarabs.clear(); shards.clear();
        module.defeated(this);
    }
    public void left(Native950BossFight f, Player p, Native950BossFight.Leave why) {
        if (why == Native950BossFight.Leave.LOGOUT) Native950BKezalamSanctum.clear(p);
    }
    public void reset(Native950BossFight f) { if (started && !defeated) restart(); }
    /** Nobody is left: the attempt starts again from full health, both obelisks standing. */
    void restart() {
        Native950BossHud.bar(battle, 2, 0, 0); // BOSSAUTH sanctum: no obelisk timer carries into the next attempt
        Native950BossHud.close(battle);
        generation++;
        started = siphoning = sweeping = siphonClamp = false;
        phase = 1; specialIndex = 0; autos = A.constant("autosPerSpecial"); teamSize = 1;
        blasts.clear(); bombs.clear();
        for (NPC n : new ArrayList<NPC>(scarabs.keySet())) battle.remove(n);
        for (NPC n : new ArrayList<NPC>(shards.values())) battle.remove(n);
        scarabs.clear(); shards.clear();
        fight.setProfile(profile(hard, 1), false);
        for (int i = 0; i < 2; i++) {
            if (obeliskAlive[i] && obelisks[i] != null && !obelisks[i].hasFinished()) {
                Native950BossFight of = battle.fight(obelisks[i]);
                if (of != null) { obelisks[i].setHitpoints(obelisks[i].getMaxHitpoints()); of.setInvulnerable(true); }
                continue;
            }
            obeliskAlive[i] = true;
            int id = i == 0 ? Native950BKezalam.OBELISK_N : Native950BKezalam.OBELISK_S;
            obelisks[i] = battle.spawn(id, i == 0 ? Native950BKezalam.OBELISK_NORTH : Native950BKezalam.OBELISK_SOUTH,
                    addProfile(id, hard ? "obeliskLpHard" : "obeliskLp"), new Native950BKezalamAdds.Obelisk(this, i));
        }
        battle.resetParticipants();
    }
    public void closed(Native950BossBattle b) { generation++; blasts.clear(); bombs.clear(); scarabs.clear(); shards.clear(); }
}

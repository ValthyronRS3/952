package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * One player's own Flesh-hatcher Mhekarnahz (solo-together): the boss NPC's script and the battle script of that player's
 * fight battle. Numbers come from {@code attacks.tsv}; the wiki cycle (Strategies "Attack rotation", revid 37088392) is
 * "4 auto-attacks | Square Telegraph | 4 auto-attacks | 1st | 2nd | 3rd Telegraph | Repeat | Minions" with "After every four
 * auto-attacks ... the boss executes a special attack" (main page): {@link Rotation}.
 */
final class Native950BFleshHatcherMhekarnahzEncounter implements Native950BossEncounter, Native950BossBattle.Script {
    static final String AUTO = "Magic auto-attack", SQUARE = "Square telegraph", INNER = "Inner telegraph", MIDDLE = "Middle telegraph", OUTER = "Outer telegraph";
    /** Transcript:Flesh-hatcher Mhekarnahz (revid 36894228), "During the fight". */
    static final String SHOUT_SQUARE = "SKREEEEHHHHhhhkkhh!", SHOUT_SERIES = "HhkkrrrRRRRAAAHHHhhhhh!", SHOUT_MINIONS = "Srrrhhhhhhhhh!";
    /** APPROXIMATED (APX-mhek-minion-tiles): three sac tiles in the middle ring (west, east, north of the boss). */
    static final WorldTile[] SAC_TILES = {new WorldTile(2586, 6177, 0), new WorldTile(2598, 6177, 0), new WorldTile(2592, 6184, 0)};

    static Native950BossAttacks attacks() { return Native950BossAttacks.load(Native950BFleshHatcherMhekarnahz.KEY); }

    final Native950BFleshHatcherMhekarnahz module;
    final Native950BossBattle battle;
    final Player player;
    final Rotation rotation = new Rotation();
    final List<String> series = new ArrayList<String>();
    final List<NPC> minions = new ArrayList<NPC>();
    /** Owner damage by style (0 melee .. 3 necromancy), LP, for the wiki's 50 % combat-experience boost. */
    final long[] styleDamage = new long[4];
    NPC boss, corpse;
    Native950BossFight fight;
    boolean minionPhase, complete;
    long startedTick;
    String lastAction = "-";

    Native950BFleshHatcherMhekarnahzEncounter(Native950BFleshHatcherMhekarnahz module, Native950BossBattle battle, Player player) {
        this.module = module; this.battle = battle; this.player = player;
    }

    long now() { return Native950BossClock.now(); }

    void start() {
        battle.setState(this);
        battle.setScript(this);
        battle.setLootPolicy(Native950BossLoot.Policy.custom(Native950BFleshHatcherMhekarnahzRewards::allocate));
        battle.setAddRewards(Native950BFleshHatcherMhekarnahz.SAC, Native950BossBattle.AddRewards.TASKS_ONLY);
        battle.setAddRewards(Native950BFleshHatcherMhekarnahz.SEEKER, Native950BossBattle.AddRewards.TASKS_ONLY);
        battle.roster().admit(player);
        startedTick = now();
        player.setNextWorldTile(battle.tile(Native950BFleshHatcherMhekarnahz.LANDING));
        boss = battle.spawn(Native950BFleshHatcherMhekarnahz.BOSS, Native950BFleshHatcherMhekarnahz.HOME, this);
        module.owners.put(boss, player);
        // "the boss timer will not start until the player jumps down from the ledge" (Mysterious entrance page)
        battle.startClock();
        // BOSSAUTH solak: wiki "Flesh-hatcher Mhekarnahz (music track)" (37193344, id 1610 = cache music enum 1345/1351 -> archive
        // 84946): "This track unlocks during the Flesh-hatcher Mhekarnahz boss fight" - it plays (and so unlocks) in this battle.
        Native950BossPresentation.music(battle, MUSIC_TRACK);
    }

    // ------------------------------------------------------------------ encounter callbacks (the boss)

    public void attached(Native950BossFight f) {
        fight = f;
        Native950BossHud.track(battle, f.npc(), 956);
        Native950BossHud.mode(battle, 1);
        f.setDefences(Native950BossProfiles.defences(Native950BFleshHatcherMhekarnahz.KEY, Native950BFleshHatcherMhekarnahz.BOSS));
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        // Wiki page category "NPCs that block game squares" (every copy shares the one arena-centre footprint).
        f.setBlocksTiles(true);
        f.setTarget(player);
        f.face(player);
        f.aggress(player);
        f.setNextAttack(attacks().cooldownTicks(AUTO));
    }

    public boolean wantsIdleTicks(Native950BossFight f) { return true; }

    /** The stationary boss stands on its 5x5 arena-centre marker loc 134739, whose clip border blocks the footprint (cache). */
    public boolean allowsBlockedHome() { return true; }

    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        return eligible.contains(player) ? player : null;
    }

    public String attackRequested(Native950BossFight f, Player p) { return p == player ? null : "That is another adventurer's encounter."; }
    public String attackRefusal(Native950BossFight f, Player p) { return attackRequested(f, p); }
    public boolean provokable(Native950BossFight f, Player p) { return p == player; }

    /** Stationary: "Flesh-hatcher Mhekarnahz is stationary within its arena" (wiki "Solo-together"). */
    public boolean move(Native950BossFight f) { return true; }

    public boolean tick(Native950BossFight f) {
        if (complete || minionPhase || f.now() < f.nextAttackTick() || !engageable()) return false;
        Native950BossAttacks a = attacks();
        if (!series.isEmpty()) { zone(series.remove(0)); return false; }
        String action = rotation.next(a.constant("autosPerSpecial"));
        lastAction = action;
        abilityBar();
        if (Rotation.AUTO.equals(action)) auto();
        else if (Rotation.SQUARE.equals(action)) square();
        else if (Rotation.SERIES.equals(action)) {
            shout(SHOUT_SERIES);
            series.clear();
            series.addAll(seriesOrder(f.random()));
            zone(series.remove(0));
        } else minions();
        return false;
    }

    boolean engageable() {
        return !battle.closed() && !player.isDead() && !player.hasFinished() && Native950BFleshHatcherMhekarnahz.ARENA.mapped(battle.instance()).contains(player);
    }

    /** The fight is still on for this player's copy (guards the delayed visuals). */
    boolean live() { return !complete && !battle.closed() && !player.isDead() && !player.hasFinished(); }

    void auto() {
        Native950BossAttacks a = attacks();
        // VISUALS: cast 37211, orb 8909 landing on the damage tick, impact 8912 (Native950BFleshHatcherMhekarnahzVisuals).
        Native950BFleshHatcherMhekarnahzVisuals.cast(fight, battle, player, a.telegraphTicks(AUTO), this::live);
        fight.hitLater(player, a.attack(AUTO), a.telegraphTicks(AUTO));
        fight.setNextAttack(a.cooldownTicks(AUTO));
    }

    /** "A small 3x3 floor telegraph will appear from underneath the player" - aimed at the tile the player stands on now. */
    void square() {
        Native950BossAttacks a = attacks();
        shout(SHOUT_SQUARE);
        int r = a.constant("squareRadius");
        WorldTile centre = new WorldTile(player);
        List<WorldTile> tiles = new ArrayList<WorldTile>();
        for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++)
            tiles.add(new WorldTile(player.getX() + dx, player.getY() + dy, player.getPlane()));
        // VISUALS: "A thin blue projectile will be thrown at the spot your character is standing to mark the telegraph centre",
        // the 3x3 fills, then "Flesh-hatcher Mhekarnahz will throw a massive fireball" landing on the damage tick.
        Native950BFleshHatcherMhekarnahzVisuals.square(fight, battle, centre, tiles, a.telegraphTicks(SQUARE), this::live);
        fight.tileHit(tiles, a.attack(SQUARE), a.telegraphTicks(SQUARE));
        fight.setNextAttack(a.telegraphTicks(SQUARE) + a.cooldownTicks(SQUARE));
    }

    void zone(String name) {
        Native950BossAttacks a = attacks();
        lastAction = name;
        // VISUALS: the zone's floor telegraph, then "Flesh-hatcher Mhekarnahz will slam down" on the damage tick.
        Native950BFleshHatcherMhekarnahzVisuals.zone(fight, battle, name, a.telegraphTicks(name), this::live);
        fight.tileHit(zoneTiles(name), a.attack(name), a.telegraphTicks(name));
        fight.setNextAttack(a.telegraphTicks(name) + a.cooldownTicks(name));
    }

    /** The arena tiles of one zone, as world tiles of this battle (instance-mapped). */
    List<WorldTile> zoneTiles(String name) {
        Native950BossAttacks a = attacks();
        int inner = a.constant("innerMaxDistance"), middle = a.constant("middleMaxDistance"), outer = a.constant("outerMaxDistance");
        int want = INNER.equals(name) ? 0 : MIDDLE.equals(name) ? 1 : 2;
        List<WorldTile> out = new ArrayList<WorldTile>();
        for (int x = Native950BFleshHatcherMhekarnahz.ARENA_X1; x <= Native950BFleshHatcherMhekarnahz.ARENA_X2; x++)
            for (int y = Native950BFleshHatcherMhekarnahz.ARENA_Y1; y <= Native950BFleshHatcherMhekarnahz.ARENA_Y2; y++) {
                WorldTile real = battle.tile(new WorldTile(x, y, 0));
                if (real == null) continue;
                int[] d = axisDistance(real.getX(), real.getY(), boss.getX(), boss.getY(), boss.getSize());
                if (zoneOf(d[0], d[1], inner, middle, outer) == want) out.add(real);
            }
        return out;
    }

    /**
     * The zone of a tile at per-axis distances (dx, dy) from the footprint: 0 inner (1..inner), 1 middle (..middle), 2 outer
     * (middle+1..outer on one axis, within the middle ring's span on the other - the arena's side strips between its corner
     * blocks), -1 under the boss or outside every telegraph. The shapes are the cache telegraph models (VISUALS pass):
     * 11x11 ring around the 5x5 footprint, 17x17 ring around it, four 3x17 strips.
     */
    static int zoneOf(int dx, int dy, int inner, int middle, int outer) {
        int d = Math.max(dx, dy);
        if (d <= 0) return -1;
        if (d <= inner) return 0;
        if (d <= middle) return 1;
        return d <= outer && Math.min(dx, dy) <= middle ? 2 : -1;
    }

    static int footprintDistance(WorldTile t, NPC n) { return footprintDistance(t.getX(), t.getY(), n.getX(), n.getY(), n.getSize()); }

    /** Chebyshev distance from (x,y) to the square footprint at (nx,ny); 0 inside it. */
    static int footprintDistance(int x, int y, int nx, int ny, int size) {
        int[] d = axisDistance(x, y, nx, ny, size);
        return Math.max(d[0], d[1]);
    }

    /** Per-axis distances {dx, dy} from (x,y) to the square footprint at (nx,ny); 0 on an axis the footprint spans. */
    static int[] axisDistance(int x, int y, int nx, int ny, int size) {
        size = Math.max(1, size);
        int dx = x < nx ? nx - x : Math.max(0, x - (nx + size - 1));
        int dy = y < ny ? ny - y : Math.max(0, y - (ny + size - 1));
        return new int[]{dx, dy};
    }

    /** "The 3 telegraphs will change what order they go in, but the zones will not repeat during a single rotation." */
    static List<String> seriesOrder(Native950BossRandom random) {
        List<String> order = new ArrayList<String>(Arrays.asList(INNER, MIDDLE, OUTER));
        for (int i = order.size() - 1; i > 0; i--) Collections.swap(order, i, random.between(0, i));
        return order;
    }

    /** "Srrrhhhhhhhhh!" - immune to all damage; three warped flesh sacs for this player. */
    void minions() {
        shout(SHOUT_MINIONS);
        fight.animate(Native950BFleshHatcherMhekarnahzVisuals.SEQ_SUMMON); // VISUALS: the summon (37206)
        minionPhase = true;
        fight.setInvulnerable(true);
        int count = attacks().constant("sacsPerPlayer");
        for (int i = 0; i < count && i < SAC_TILES.length; i++) {
            NPC sac = battle.spawn(Native950BFleshHatcherMhekarnahz.SAC, SAC_TILES[i], new Native950BFleshHatcherMhekarnahzMinion(this));
            module.owners.put(sac, player);
            minions.add(sac);
        }
    }

    /** "These minions must be defeated before the boss can be damaged again". */
    void minionGone(NPC n) {
        minions.remove(n);
        if (minionPhase && minions.isEmpty() && !complete) {
            minionPhase = false;
            fight.setInvulnerable(false);
            fight.setNextAttack(attacks().cooldownTicks(AUTO));
        }
    }

    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        // Solo-together: "Damage dealt by other players does not contribute to another player's kill".
        if (hit.source() != player || minionPhase || complete) { hit.setLifePoints(0); return; }
        double lp = Math.min(hit.lifePoints(), f.lifePoints());
        if (hit.style() >= 0 && hit.style() <= 3 && lp > 0) styleDamage[hit.style()] += (long) lp;
    }

    public void died(Native950BossFight f, Player credited) {
        if (complete) return;
        complete = true;
        Native950BossHud.close(battle);
        minionPhase = false;
        series.clear();
        long elapsed = battle.elapsedTicks();
        long previous = Native950BossKillCount.bestTicks(player, Native950BFleshHatcherMhekarnahz.KEY, false);
        if (!battle.practice()) {
            player.sendMessage(completionMessage(elapsed, previous));
            bonusExperience(f);
        }
        int delay = Native950BossProfiles.row(Native950BFleshHatcherMhekarnahz.KEY, Native950BFleshHatcherMhekarnahz.BOSS).deathTicks;
        battle.after(delay, "Mhekarnahz corpse platform", b -> toPlatform());
    }

    /** "The player is transported to a new platform with Flesh-hatcher Mhekarnahz' corpse." */
    void toPlatform() {
        if (battle.closed() || player.isDead() || player.hasFinished()) return;
        player.setNextWorldTile(battle.tile(Native950BFleshHatcherMhekarnahz.PLATFORM));
        corpse = battle.place(Native950BFleshHatcherMhekarnahz.CORPSE, Native950BFleshHatcherMhekarnahz.CORPSE_TILE);
        module.owners.put(corpse, player);
    }

    /** Transcript "Defeating": "Completion Time: [time] - New Personal Record! An improvement of [number] seconds!" / "Completion Time: [time]". */
    /** BOSSAUTH solak: Transcript "During the fight" - the shout is said above the boss and printed in the owner's chat box as
     *  "Flesh-hatcher Mhekarnahz" (#FFFF00) ": " line (#99FF99). */
    void shout(String text) {
        fight.say(text);
        player.sendMessage(chatLine(text));
    }
    static String chatLine(String text) { return "<col=ffff00>Flesh-hatcher Mhekarnahz</col>: <col=99ff99>" + text + "</col>"; }

    /** BOSSAUTH solak: the ability bar above the boss (wiki "FleshAbilityBar.png"): headbar 43 = NPC param 9115 (tan fill sprite
     *  34027 on grey 34026), filled by the autos of the current segment ("After every four auto-attacks, the ability bar is
     *  completed"); the warped flesh sac's blue timer is headbar 46 (param 9116, cyan 34030 on teal 34029). */
    static final int BAR_ABILITY = 43, BAR_SAC_TIMER = 46, MUSIC_TRACK = 1610;
    long barSent = Long.MIN_VALUE;
    static int abilityFill(int autos, int perSpecial) { return Math.max(0, Math.min(255, autos * 255 / Math.max(1, perSpecial))); }
    void abilityBar() {
        if (fight == null || complete || boss == null || boss.hasFinished()) return;
        Native950BossPresentation.bar(boss, BAR_ABILITY, abilityFill(rotation.autos, attacks().constant("autosPerSpecial")));
        barSent = now();
    }

    static String completionMessage(long ticks, long previousBestTicks) {
        String time = formatTime(ticks);
        if (previousBestTicks < 0) return "<col=f8d918>Completion Time: " + time + " - New Personal Record!</col>";
        if (ticks < previousBestTicks) {
            long improvement = Math.round((previousBestTicks - ticks) * 0.6D);
            return "<col=f8d918>Completion Time: " + time + " - New Personal Record! An improvement of " + improvement + " seconds!</col>";
        }
        return "<col=2dba14>Completion Time:</col> " + time;
    }

    /** APPROXIMATED (APX-mhek-time-format): minutes:seconds of the 0.6 s tick count. */
    static String formatTime(long ticks) {
        long tenths = ticks * 6L;
        long seconds = tenths / 10L;
        return String.format("%d:%02d.%d", seconds / 60L, seconds % 60L, tenths % 10L);
    }

    /** "It also offers a unique 50% boost in combat experience": the kill's style pools again at xpBoostPercent. */
    void bonusExperience(Native950BossFight f) {
        int percent = attacks().constant("xpBoostPercent");
        int maxEngine = Math.max(1, f.maxLifePoints() / Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP);
        for (int style = 0; style < 4; style++) {
            int engine = (int) Math.min(Integer.MAX_VALUE, styleDamage[style] / Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP);
            int boosted = bonusShare(engine, percent);
            if (boosted > 0) Native950CombatExperience.awardKill(player, f.npc(), maxEngine, boosted, style);
        }
    }

    /** The kill pool is half the damage share (engine HP); paying it for {@code damage * percent / 100} adds that percentage. */
    static int bonusShare(int engineDamage, int percent) { return (int) ((long) engineDamage * percent / 100L); }

    public void playerDied(Native950BossFight f, Player p) { if (p == player) playerLost(); }

    void playerLost() { if (!complete) close(); }

    public void left(Native950BossFight f, Player p, Native950BossFight.Leave why) {
        if (p != player || why == Native950BossFight.Leave.DESPAWN) return;
        if (complete && why == Native950BossFight.Leave.LEASH) return;
        if (why == Native950BossFight.Leave.TELEPORT) {
            // A relocation inside the fight area (the jump, the corpse platform) is not leaving the encounter.
            WorldTile to = p.getNextWorldTile() == null ? p : p.getNextWorldTile();
            if (battle.arena().contains(to)) return;
        }
        close();
    }

    public void reset(Native950BossFight f) { if (!complete) close(); }

    // ------------------------------------------------------------------ battle script

    public void tick(Native950BossBattle b) { if (!complete && now() - barSent >= 5) abilityBar(); } // BOSSAUTH solak: keep the ability bar shown

    public void closed(Native950BossBattle b) { forget(); }

    /** Module sweep (world tick): the owner left the fight or the reward platform by any route. */
    void sweep() {
        if (player.hasFinished() || !player.isActive()) { close(); return; }
        if (now() - startedTick <= 2) return;
        if (!battle.arena().contains(player) && player.getNextWorldTile() == null) close();
    }

    void close() { if (!battle.closed()) battle.close(); else forget(); }

    void forget() {
        if (module.fights.get(player) == this) module.fights.remove(player);
        if (boss != null) module.owners.remove(boss);
        if (corpse != null) module.owners.remove(corpse);
        for (NPC n : new ArrayList<NPC>(battle.npcs())) module.owners.remove(n);
        for (NPC n : minions) module.owners.remove(n);
    }

    String describe() {
        return "lp=" + (fight == null ? -1 : fight.lifePoints()) + " last=" + lastAction + " minions=" + minions.size()
            + (minionPhase ? " IMMUNE" : "") + (complete ? " COMPLETE" : "");
    }

    /** The wiki cycle as a pure state machine (JUnit): AUTO x4, SQUARE, AUTO x4, SERIES, AUTO x4, MINIONS, repeat. */
    static final class Rotation {
        static final String AUTO = "auto", SQUARE = "square", SERIES = "series", MINIONS = "minions";
        static final String[] SPECIALS = {SQUARE, SERIES, MINIONS};
        int autos, special;
        String next(int autosPerSpecial) {
            if (autos < autosPerSpecial) { autos++; return AUTO; }
            autos = 0;
            String s = SPECIALS[special];
            special = (special + 1) % SPECIALS.length;
            return s;
        }
    }
}

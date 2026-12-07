package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Nakatra, Devourer Eternal: the whole encounter (Nakatra herself plus the battle script). Every number comes from
 * {@code R/bosses/nakatra/attacks.tsv} (wiki citations there); every chat line and message is verbatim from
 * Transcript:Nakatra, Devourer Eternal (rev 37033700). Rotations: Sanctum of Rebirth/Strategies rev 37180951 "Attack
 * rotation" (and the Hard Mode page rev 37176137).
 *
 * <p>Phases: 0 dormant (before anyone crosses the gap), 1..4 as the wiki, 5 defeated.
 */
final class Native950BNakatraFight implements Native950BossEncounter, Native950BossBattle.Script {
    static final String KEY = Native950BNakatra.KEY;
    static final Native950BossAttacks A = Native950BossAttacks.load(KEY);
    /** Transcript:Sanctum of Rebirth "Dying in normal mode without the Divine Protection buff". */
    static final String RESCUE_MESSAGE = "Icthlarin brings you to safety.";

    enum Step { AUTO, SOULFIRE, OBLITERATE, SOULFIRE_SCARABS, HIEROGLYPHS2, OBLITERATE_SOULFIRE, HIEROGLYPHS3, NEFTHYS, CROSSWAVE, DEVOUR, SHOCKWAVE }

    static final Step[] P1_OPENING = {Step.AUTO, Step.AUTO};
    static final Step[] P1 = {Step.SOULFIRE, Step.AUTO, Step.AUTO, Step.AUTO, Step.OBLITERATE, Step.AUTO, Step.AUTO, Step.AUTO,
        Step.SOULFIRE, Step.AUTO, Step.AUTO, Step.AUTO, Step.SOULFIRE_SCARABS, Step.AUTO};
    static final Step[] P2 = {Step.HIEROGLYPHS2, Step.AUTO, Step.AUTO, Step.AUTO, Step.OBLITERATE_SOULFIRE, Step.AUTO, Step.AUTO, Step.AUTO,
        Step.HIEROGLYPHS2, Step.AUTO, Step.AUTO, Step.AUTO, Step.SOULFIRE_SCARABS, Step.AUTO, Step.AUTO, Step.AUTO};
    static final Step[] P3 = {Step.NEFTHYS, Step.CROSSWAVE, Step.SOULFIRE, Step.CROSSWAVE, Step.SOULFIRE};
    static final Step[] P4 = {Step.DEVOUR, Step.SHOCKWAVE, Step.OBLITERATE, Step.HIEROGLYPHS3, Step.SOULFIRE, Step.HIEROGLYPHS3};

    /** Per-player encounter state. */
    static final class PlayerState {
        int divine;
        long resurrectedUntil, sicknessUntil;
        boolean avatarKill;
        int drags;
        WorldTile draggedFrom;
        Native950BNakatraGeometry.Puzzle puzzle;
        long sandsDeadline;
        boolean inSands, released, escaped;
        /** The Avatar of Amascut has started devouring this player (visual lead before the instant kill). */
        boolean avatarLunged;
        NPC storm;
        final List<NPC> felines = new ArrayList<NPC>();
        final List<NPC> fragments = new ArrayList<NPC>();
        int felinesKilled, recovered;
        long reducedMessageAt = -100;
    }

    final Native950BNakatra module;
    final Native950BossBattle battle;
    final boolean hard;
    final Map<Player, PlayerState> states = new IdentityHashMap<Player, PlayerState>();
    Native950BossFight fight;
    NPC boss;
    int phase;
    int stacks;
    boolean magic = true;
    Step[] steps = P1_OPENING;
    int stepAt;
    long nextAction = Long.MAX_VALUE;
    long immuneUntil;
    int groupSize = 1;
    boolean nefthysSummoned;
    long nefthysSummonedAt;
    int epoch;
    boolean waiting;
    int shockLandings;
    boolean lastAutoMagic = true;
    int barragesPending;
    long barrageLaunchedAt = -1;
    long stunnedUntil, lastBarrage = -1;
    NPC avatar;
    final List<Native950BossObjects.Handle> displayGlyphs = new ArrayList<Native950BossObjects.Handle>();
    final List<NPC> gorillas = new ArrayList<NPC>();
    final List<NPC> nefthys = new ArrayList<NPC>();
    final List<NPC> scarabs = new ArrayList<NPC>();
    Native950BossObjects.Handle chest, portal;
    NPC mekhat;
    boolean complete;
    long startedAt = -1;
    /** Live visual check ({@code ;;nxt boss nakatra-step <step>}, Native950BNakatraVisuals): performed once at the next action, then the table resumes. */
    Step forced;
    /** BOSSAUTH sanctum: the adrenaline bar above her head (headbar 7, INFERRED), 0..1; the tick of the last special. */
    double adrenaline; long lastSpecialAt;
    static final int ADRENALINE_BAR = 7, CHARGE_BAR = 49;
    /** The last performed rotation steps (acceptance evidence of the wiki order). */
    final List<Step> history = new ArrayList<Step>();

    Native950BNakatraFight(Native950BNakatra module, Native950BossBattle battle) {
        this.module = module; this.battle = battle; this.hard = battle.hardMode();
    }

    // ------------------------------------------------------------------ lines (BOSSAUTH sanctum)
    /** Nakatra's voice-over per transcript line (R/bosses/nakatra/voice.tsv: the wiki File pages' {{Voice license|id=}}). */
    static final Map<String, Integer> VOICE = voices();
    static Map<String, Integer> voices() {
        Map<String, Integer> out = new LinkedHashMap<String, Integer>();
        for (Map<String, String> m : Native950BossDataTable.load(KEY, "voice.tsv")) out.put(Native950BossDataTable.required(m, "line"), Native950BossDataTable.integer(m, "soundId"));
        return Collections.unmodifiableMap(out);
    }
    /** Fight members outside the Shadowsands: the players who see and hear her. */
    List<Player> listeners() {
        List<Player> out = new ArrayList<Player>();
        for (Map.Entry<Player, PlayerState> e : states.entrySet()) if (e.getKey() != null && !e.getKey().hasFinished() && !e.getValue().inSands) out.add(e.getKey());
        return out;
    }
    /**
     * Every Nakatra line: overhead, the transcript's chat row (her name #458391, the line #99FF99) and its voice-over ("Added in
     * a number of new VO voicelines for Nakatra", 26 Aug 2025).
     */
    void line(String text) {
        fight.say(text);
        List<Player> audience = listeners();
        Native950BKezalamSanctum.chatRow("Nakatra, Devourer Eternal", Native950BKezalamSanctum.NAME_COLOUR, text, audience);
        Integer voice = VOICE.get(text);
        if (voice != null) for (Player p : audience) Native950BossPresentation.voice(p, voice);
    }
    /** Transcript: the Soulfire and Hieroglyph lines are "seen occasionally" (rate unpublished: APX-nakatra-occasional-line). */
    boolean occasionally() { return random().chance(c("occasionalLinePercent") / 100.0D); }

    // ------------------------------------------------------------------ numbers
    static int c(String name) { return A.constant(name); }
    int autoTicks() { return hard ? c("autoTicksHard") : c("autoTicks"); }
    long now() { return Native950BossClock.now(); }
    Native950BossRandom random() { return battle.random(); }
    double corruption() { return 1.0D + Math.min(stacks, c("corruptionCap")) / 100.0D; }
    void addStacks(int n) { stacks = Math.min(c("corruptionCap"), stacks + n); }

    // ------------------------------------------------------------------ geometry helpers
    WorldTile tile(int x, int y, int z) { return battle.tile(new WorldTile(x, y, z)); }
    WorldTile tile(WorldTile source) { return battle.tile(source); }
    WorldTile source(WorldTile real) { return battle.instance() == null ? new WorldTile(real) : Native950BossAreas.sourceOf(battle.instance(), real); }
    List<WorldTile> mapped(List<WorldTile> sources) {
        List<WorldTile> out = new ArrayList<WorldTile>(sources.size());
        for (WorldTile s : sources) { WorldTile t = tile(s); if (t != null) out.add(t); }
        return out;
    }
    boolean inMainArena(Player p) { WorldTile s = source(p); return s != null && Native950BNakatraGeometry.inArena(s); }
    boolean inSands(Player p) { WorldTile s = source(p); return s != null && Native950BNakatra.SANDS.contains(s); }

    /** Living fight members (crossed the gap, still inside the instance's fight areas). */
    List<Player> fighters() {
        List<Player> out = new ArrayList<Player>();
        for (Player p : new ArrayList<Player>(states.keySet()))
            if (p != null && !p.hasFinished() && !p.isDead() && Native950Instances.of(p) == battle.instance() && (inMainArena(p) || inSands(p))) out.add(p);
        return out;
    }
    /** A fight member still alive inside this instance (a crossing player's teleport may still be pending). */
    boolean anyoneLeft() {
        for (Player p : states.keySet()) if (p != null && !p.hasFinished() && !p.isDead() && Native950Instances.of(p) == battle.instance()) return true;
        return false;
    }
    List<Player> arenaPlayers() { List<Player> out = new ArrayList<Player>(); for (Player p : fighters()) if (inMainArena(p)) out.add(p); return out; }
    PlayerState state(Player p) { return states.get(p); }

    // ------------------------------------------------------------------ lifecycle
    void build() {
        WorldTile home = hard ? new WorldTile(Native950BNakatraGeometry.CX, Native950BNakatraGeometry.CY, 1) : new WorldTile(Native950BNakatraGeometry.CX - 1, Native950BNakatraGeometry.CY - 1, 1);
        boss = battle.spawn(Native950BNakatra.NAKATRA, home, this);
        battle.setScript(this);
        battle.setState(this);
    }

    public void attached(Native950BossFight f) {
        fight = f; boss = f.npc();
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        f.setDefences(Native950BossProfiles.defences(KEY, boss.getId()));
        f.setUntargetable(true);
    }
    public boolean wantsIdleTicks(Native950BossFight f) { return true; }
    public boolean aggressive(Native950BossFight f) { return phase >= 1 && phase <= 4; }
    public String attackRequested(Native950BossFight f, Player p) { return phase == 0 ? "Nakatra has not noticed you yet." : null; }
    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        List<Player> arena = new ArrayList<Player>();
        for (Player p : eligible) if (states.containsKey(p) && inMainArena(p)) arena.add(p);
        if (current != null && arena.contains(current)) return current;
        return f.nearest(arena);
    }
    /** "Nakatra is in the centre of the arena and stays in the same position for the entire fight." */
    public boolean move(Native950BossFight f) { if (f.target() != null) f.face(f.target()); return true; }

    /** A player crosses the gap: the first crossing starts the attempt (group size fixed then; APX-nakatra-group-size). */
    void admit(Player p) {
        if (complete) return;
        PlayerState s = states.get(p);
        if (s == null) { s = new PlayerState(); states.put(p, s); }
        if (!hard) { s.divine = c("divineStacks"); Native950BKezalamVisuals.divine(p, s.divine); } // BOSSAUTH sanctum: the Divine Protection buff (struct 50063) with its stacks
        battle.roster().admit(p);
        if (phase == 0) start();
    }

    void start() {
        groupSize = Math.max(1, Math.min(4, battle.session() == null ? states.size() : battle.session().members().size()));
        int lp = (hard ? 1200000 : c("groupLifePoints")) * groupSize;
        fight.setProfile(Native950BossProfiles.derive(KEY, boss.getId(), new Native950BossProfiles.Scale().lifePoints(lp)), false);
        phase = 1; battle.setPhase(1);
        Native950BossHud.track(battle, boss, 49997);
        Native950BossHud.mode(battle, hard ? 1 : 0); // 17553: Sanctum's own Normal/Hard switch
        Native950BossHud.phase(battle, 0);
        stacks = hard ? c("hardStartStacks") : 0;
        magic = true; steps = P1_OPENING; stepAt = 0;
        fight.setUntargetable(false);
        line("I'm afraid this is where your story ends.");
        nextAction = now() + autoTicks();
        startedAt = now();
        battle.startClock();
    }

    // ------------------------------------------------------------------ damage taken
    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        Player src = hit.source();
        double lp = hit.lifePoints();
        if (src != null) lp *= damageFactor(src);
        if (phase < 1 || phase > 4 || now() < immuneUntil || phase == 3) { hit.setLifePoints(0); return; }
        if (barragesPending > 0 && barrageLaunchedAt < 0) {
            lp *= 1.0D - c("barrageReductionPercent") / 100.0D;
            PlayerState s = src == null ? null : states.get(src);
            if (s != null && now() - s.reducedMessageAt >= 10) { s.reducedMessageAt = now(); src.sendMessage("<col=FF0000>Nakatra is taking greatly reduced damage while she holds a connection to the Devourer</col>"); }
        }
        int life = f.lifePoints(), max = f.maxLifePoints();
        if (phase == 1 || phase == 2) {
            int floor = (int) ((long) max * c(phase == 1 ? "phase2Percent" : "phase3Percent") / 100L);
            if (life - lp <= floor) { lp = Math.max(0, life - floor); nextPhase(); }
        }
        hit.setLifePoints(lp);
    }
    public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) { return phase == 4 ? 0 : 1; }

    /** Resurrection Sickness: "Reduces the player's damage output by 75%". */
    double damageFactor(Player p) {
        PlayerState s = states.get(p);
        return s != null && now() < s.sicknessUntil ? 1.0D - c("sicknessPercent") / 100.0D : 1.0D;
    }

    void nextPhase() {
        if (phase == 1) {
            phase = 2; battle.setPhase(2); epoch++;
            Native950BossHud.phase(battle, 1);
            immuneUntil = Math.max(now() + c("thresholdImmuneTicks"), Math.min(nextAction, now() + 12));
            line("The Sanctum is mine to control.");
            steps = P2; stepAt = 0; nextAction = immuneUntil;
        } else if (phase == 2) {
            phase = 3; battle.setPhase(3); epoch++;
            Native950BossHud.phase(battle, 2);
            line("The Sanctum will protect me while I only grow stronger.");
            // the threshold hit itself still lands (clamped); "Nakatra is immune to damage for the whole phase" from the next tick
            battle.after(1, "Nakatra immune", b -> { if (phase == 3) fight.setInvulnerable(true); });
            steps = P3; stepAt = 0; nextAction = now() + c("thresholdImmuneTicks");
        } else if (phase == 3) {
            phase = 4; battle.setPhase(4); epoch++;
            Native950BossHud.phase(battle, 3);
            fight.setInvulnerable(false);
            line("Suffer the full power of the Sanctum!");
            spawnGorillas();
            steps = P4; stepAt = 0; waiting = false; nextAction = now() + 2;
        }
    }

    // ------------------------------------------------------------------ the rotation
    public boolean tick(Native950BossFight f) {
        if (phase < 1 || phase > 4 || complete || waiting) return false;
        if (now() < nextAction || now() < stunnedUntil) return false;
        if (arenaPlayers().isEmpty() && phase != 4) { nextAction = now() + 1; return false; }
        if (forced != null) { Step once = forced; forced = null; perform(once); return false; }
        Step step = steps[stepAt];
        stepAt++;
        if (stepAt >= steps.length) { stepAt = 0; if (steps == P1_OPENING) steps = P1; }
        perform(step);
        return false;
    }

    void perform(Step step) {
        if (history.size() >= 256) history.remove(0);
        history.add(step);
        int auto = autoTicks();
        if (step != Step.AUTO) { adrenaline = 0; lastSpecialAt = now(); } // "depletes fully when performing most special attacks"
        switch (step) {
            case AUTO: autoAttack(magic, false); nextAction = now() + auto; return;
            case SOULFIRE: soulfire(); if (phase == 3) nextAction = now() + c("phase3SpecialGap"); else special(hard ? c("soulfireHardGap") + 3 : 3); return;
            case OBLITERATE: obliterate(); special(A.telegraphTicks("Obliterate") + (hard ? c("obliterateHardHits") - 1 : 0)); return;
            case OBLITERATE_SOULFIRE: obliterate(); battle.after(c("obliterateSecondMessage"), "Nakatra soulfire", b -> { if (live()) soulfire(false); }); // she is charging: no cast animation
                special(A.telegraphTicks("Obliterate") + (hard ? c("obliterateHardHits") - 1 : 0)); return;
            case SOULFIRE_SCARABS: soulfire(); summonScarabs(); special(hard ? c("soulfireHardGap") + 3 : 3); return;
            case HIEROGLYPHS2: special(hieroglyphs(2)); return;
            case HIEROGLYPHS3: special(hieroglyphs(3)); return;
            case NEFTHYS:
                if (!nefthysSummoned) summonNefthys();
                else if (now() - nefthysSummonedAt >= c("healNefthysStart")) healNefthys();
                nextAction = now() + c("phase3SpecialGap"); return;
            case CROSSWAVE: crosswave(); nextAction = now() + c("phase3SpecialGap"); return;
            case DEVOUR: devour(); return;
            case SHOCKWAVE: shockwave(); return;
            default: throw new IllegalStateException("step " + step);
        }
    }

    /** After a special: the style switches, then autos resume at the auto cadence (APX-nakatra-special-recovery). */
    void special(int duration) {
        magic = !magic;
        nextAction = now() + Math.max(autoTicks(), duration);
    }

    boolean live() { return !battle.closed() && !complete && phase >= 1 && phase <= 4; }

    // ------------------------------------------------------------------ attacks
    /** Every Nakatra hit: Devourer's Corruption scaling and the Recently Resurrected immunity, at landing. */
    Native950BossAttack scaled(Native950BossAttack a, boolean corrupt, boolean soulSplit) {
        final double factor = corrupt ? corruption() : 1.0D;
        final int min = a.minLifePoints(), max = a.maxLifePoints();
        Native950BossAttack.Builder b = Native950BossAttack.of(a.type()).name(a.name())
            .lifePoints((landing, r) -> immune(landing.target()) ? 0 : r.between(min, max) * factor)
            .range(min, max).accuracy(a.accuracy()).telegraphTicks(a.telegraphTicks());
        if (a.type() == Native950BossAttack.Type.TYPELESS) b.hardness(a.hardness()); else b.prayer(a.prayer());
        if (max * factor > Native950BossAttack.DISPLAY_MAX) b.oversized();
        for (Native950BossAttack.Effect e : a.effects()) if (e.kind == Native950BossAttack.Effect.Kind.DEFENSIVE_RESET) b.defensiveReset(e.value);
        for (java.util.function.Consumer<Native950BossFight.Landing> on : a.onLand()) b.onLand(on);
        // Soulfire: "Barricade will not block this mechanic" (its removal of Barricade is a LIMIT: no native route);
        // Barrage: "cannot be blocked by defensives such as Barricade" (Immortality still works through the revive path).
        if (a.name().startsWith("Soulfire")) b.interactions(Native950PlayerDefensives.Interaction.DEBILITATE, Native950PlayerDefensives.Interaction.REFLECT, Native950PlayerDefensives.Interaction.DEVOTION);
        else if ("Barrage".equals(a.name())) b.interactions(Native950PlayerDefensives.Interaction.RESONANCE_NONE);
        if (soulSplit) b.onLand(l -> { if (phase == 4 && l.result() != null) fight.heal(soulSplitHeal(l.result().lifePoints())); });
        return b.build();
    }

    boolean immune(Player p) { PlayerState s = p == null ? null : states.get(p); return s != null && now() < s.resurrectedUntil; }

    /** Soul Split (Full Manual): 10 % of damage up to 2,000, 5 % of 2,000..4,000, 1.25 % above (wiki "Soul Split"). */
    static int soulSplitHeal(int damage) {
        double heal = Math.min(damage, 2000) * 0.10 + Math.max(0, Math.min(damage, 4000) - 2000) * 0.05 + Math.max(0, damage - 4000) * 0.0125;
        return (int) Math.floor(heal);
    }

    void autoAttack(boolean useMagic, boolean p4Burst) {
        Player t = fight.target();
        if (t == null || !inMainArena(t)) return;
        // "This fills for each auto-attack she performs (a third in the first 2 phases and a seventh in Phase 4)"
        adrenaline = Math.min(1.0D, adrenaline + 1.0D / (p4Burst ? (hard ? c("p4AutosHard") : c("p4Autos")) : c("adrenalineAutos")));
        lastAutoMagic = useMagic;
        fight.face(t);
        // Cast animation on the launch tick, impact flash on the landing tick (Native950BNakatraVisuals; no projectile can be
        // tied to her - LIMIT). The hit lands one tick later (APX-nakatra-auto-flight).
        fight.animate(useMagic ? Native950BNakatraVisuals.MAGIC_AUTO : Native950BNakatraVisuals.RANGED_AUTO);
        fight.hitLater(t, scaled(A.attack(useMagic ? "Magic auto" : "Ranged auto"), true, true), 1);
        impactLater(t, 1);
    }

    /** The impact flash on {@code t} when a direct hit lands {@code ticks} from now. */
    void impactLater(final Player t, int ticks) {
        battle.after(ticks, "Nakatra impact", b -> { if (live() && inMainArena(t) && !t.isDead()) fight.graphic(t, Native950BNakatraVisuals.IMPACT); });
    }

    /** Draws floor telegraphs (source tiles) for everyone who can see them. */
    void telegraph(List<Native950BNakatraVisuals.Mark> marks) {
        for (Native950BNakatraVisuals.Mark m : marks) { WorldTile real = tile(m.tile); if (real != null) fight.tileGraphic(real, m.spot); }
    }

    void soulfire() { soulfire(true); }

    void soulfire(boolean cast) {
        Player t = fight.target();
        if (t == null) { List<Player> a = arenaPlayers(); t = a.isEmpty() ? null : a.get(0); }
        final boolean alongX = Native950BNakatraGeometry.travelAlongX(t == null ? null : source(t));
        if (occasionally()) line("The soulfire erases all.");
        if (cast) fight.animate(Native950BNakatraVisuals.SOULFIRE_CAST);
        String first = A.pick(random(), "soulfireVariant");
        castSoulfire(first, alongX, 0);
        if (hard) castSoulfire(first.contains("centre") ? "Soulfire waves (sides)" : "Soulfire waves (centre)", alongX, c("soulfireHardGap"));
    }

    /** One wave: the lanes are telegraphed at {@code delay} and burn {@code telegraphTicks} later. */
    void castSoulfire(String name, boolean alongX, int delay) {
        final boolean centre = name.contains("centre");
        final List<WorldTile> tiles = Native950BNakatraGeometry.soulfireTiles(centre, alongX);
        if (delay <= 0) telegraph(Native950BNakatraVisuals.soulfireMarks(centre, alongX));
        else battle.after(delay, name + " telegraph", b -> { if (live()) telegraph(Native950BNakatraVisuals.soulfireMarks(centre, alongX)); });
        battle.after(delay + A.telegraphTicks(name), name, b -> { if (live()) strike(tiles, scaled(A.attack(name), true, false), false); });
    }

    void crosswave() {
        final List<WorldTile> tiles = Native950BNakatraGeometry.crosswaveTiles();
        fight.animate(Native950BNakatraVisuals.SOULFIRE_CAST);
        telegraph(Native950BNakatraVisuals.crosswaveMarks());
        battle.after(A.telegraphTicks("Soulfire crosswave"), "Soulfire crosswave", b -> { if (live()) strike(tiles, scaled(A.attack("Soulfire crosswave"), true, false), false); });
    }

    /**
     * Hits every arena player standing on {@code sources} now; the others dodged. {@code dodgeReward}: "Successfully
     * dodging these attacks will reset the player's Dive, Surge, Bladed Dive, and Escape cooldowns."
     */
    void strike(List<WorldTile> sources, Native950BossAttack attack, boolean dodgeReward) {
        Set<WorldTile> hitTiles = new java.util.HashSet<WorldTile>(mapped(sources));
        for (Player p : arenaPlayers()) {
            if (hitTiles.contains(new WorldTile(p))) fight.hit(p, attack);
            else if (dodgeReward) {
                resetMovementCooldowns(p);
                p.sendMessage("<col=00FF00>Avoiding the attack gives you a rush of energy, resetting your movement ability cooldowns.</col>");
            }
        }
    }

    static void resetMovementCooldowns(Player p) {
        Native950OffensiveAbilities.resetCooldown(p, Native950AbilityBook.MAGIC, 2);
        Native950OffensiveAbilities.resetCooldown(p, Native950AbilityBook.RANGED, 3);
        Native950OffensiveAbilities.setCooldown(p, Native950MeleeAbilityExpansion.DIVE, 0);
        Native950OffensiveAbilities.setCooldown(p, Native950MeleeAbilityExpansion.BLADED, 0);
    }

    /** Sanctum Hieroglyphs: {@code casts} grids (west, east, then north in phase 4), each landing after its telegraph. */
    int hieroglyphs(int casts) {
        if (occasionally()) line(random().chance(0.5) ? "Face judgement foul wretch." : "Feel the power beneath your feet!");
        fight.animate(Native950BNakatraVisuals.HIEROGLYPH_CAST);
        final String name = hard ? "Sanctum hieroglyphs (hard)" : "Sanctum hieroglyphs";
        final int delay = A.telegraphTicks(name);
        for (int i = 0; i < casts; i++) {
            final Set<Integer> safe = Native950BNakatraGeometry.safeSquares(random(), c("hieroglyphSafeSquares"));
            final List<WorldTile> tiles = Native950BNakatraGeometry.hieroglyphTiles(safe);
            final List<Native950BNakatraVisuals.Mark> marks = Native950BNakatraVisuals.hieroglyphMarks(safe, hard);
            // each grid is telegraphed when the previous one bursts, and bursts {@code delay} ticks later
            if (i == 0) telegraph(marks);
            else battle.after(delay * i, name + " telegraph", b -> { if (live()) telegraph(marks); });
            battle.after(delay * (i + 1), name, b -> {
                if (!live()) return;
                if (phase == 4) addStacks(hard ? c("hieroStacksP4Hard") : c("hieroStacksP4"));
                strike(tiles, scaled(A.attack(name), true, false), true);
            });
        }
        return delay * casts;
    }

    void obliterate() {
        final Player t = fight.target();
        if (t == null) return;
        line("Prepare for death...");
        // charge from the first line; the 2-tick release ends on the damage tick
        fight.animate(Native950BNakatraVisuals.CHARGE);
        battle.after(A.telegraphTicks("Obliterate") - 2, "Obliterate release", b -> { if (live()) fight.animate(Native950BNakatraVisuals.CHARGE_RELEASE); });
        battle.after(c("obliterateSecondMessage"), "Be obliterated", b -> { if (live()) line("Be obliterated!"); });
        int hits = hard ? c("obliterateHardHits") : 1;
        for (int i = 0; i < hits; i++)
            battle.after(A.telegraphTicks("Obliterate") + i, "Obliterate", b -> {
                if (live() && inMainArena(t)) { fight.hit(t, scaled(A.attack("Obliterate"), true, false)); fight.graphic(t, Native950BNakatraVisuals.IMPACT); }
            });
    }

    // ------------------------------------------------------------------ scarabs (P1/P2)
    void summonScarabs() {
        List<Player> players = arenaPlayers();
        for (int i = 0; i < players.size(); i++) {
            Player owner = players.get(i);
            // "appear to the north": the healer north of Nakatra, the volatile akh at the north edge (APX-nakatra-scarab-tiles)
            scarabs.add(spawnAdd(Native950BNakatra.HEALER, new WorldTile(Native950BNakatraGeometry.CX - 3 + 2 * i, 1381, 1), new Native950BNakatraAdds(this, Native950BNakatraAdds.Kind.HEALER, owner)));
            scarabs.add(spawnAdd(Native950BNakatra.VOLATILE, new WorldTile(Native950BNakatraGeometry.X0 + 2 + 7 * i, 1382, 1), new Native950BNakatraAdds(this, Native950BNakatraAdds.Kind.VOLATILE, owner)));
        }
    }

    NPC spawnAdd(int id, WorldTile source, Native950BossEncounter encounter) {
        Native950NpcCombatProfile profile = Native950BossProfiles.profile(KEY, id);
        if (hard && id != Native950BNakatra.NEFTHYS) {
            int lp = Native950BossProfiles.row(KEY, id).lifePoints * 3 / 2; // "the life points of all enemies is increased by 50%"
            profile = Native950BossProfiles.derive(KEY, id, new Native950BossProfiles.Scale().lifePoints(lp));
        } else if (hard) {
            id = Native950BNakatra.NEFTHYS_HARD;
            profile = Native950BossProfiles.profile(KEY, id);
        }
        battle.setAddRewards(id, Native950BossBattle.AddRewards.NONE);
        return battle.spawn(id, source, profile, encounter);
    }

    /** "the scarab is sacrificed and Nakatra is healed for double its remaining life points". */
    void sacrifice(NPC healer, int remaining) {
        if (!live() || boss.isDead()) return;
        fight.heal(remaining * c("scarabHealMultiplier"));
    }

    /** "it will explode and deal over 6,000 damage each to players in the arena". */
    void explode(Native950BossFight scarab) {
        Native950BossAttack a = scaled(A.attack("Volatile explosion"), false, false);
        for (Player p : arenaPlayers()) scarab.hit(p, a);
    }

    // ------------------------------------------------------------------ Nefthys (P3)
    static final int[][] NEFTHYS_TILES = {{5654, 1374}, {5670, 1374}, {5654, 1360}, {5670, 1360}, {5662, 1377}, {5662, 1358}, {5654, 1367}, {5670, 1367}};

    void summonNefthys() {
        nefthysSummoned = true; nefthysSummonedAt = now();
        line("Nefthys!");
        fight.animate(Native950BNakatraVisuals.CALL);
        int count = c("nefthysPerPlayer") * groupSize;
        for (int i = 0; i < count && i < NEFTHYS_TILES.length; i++) {
            int[] t = NEFTHYS_TILES[i];
            nefthys.add(spawnAdd(Native950BNakatra.NEFTHYS, new WorldTile(t[0] + (hard ? 1 : 0), t[1] + (hard ? 1 : 0), 1), new Native950BNakatraAdds(this, Native950BNakatraAdds.Kind.NEFTHYS, null)));
        }
    }

    void healNefthys() {
        String[] lines = {"Be healed!", "Nefthys, be restored!", "We are eternal."};
        line(lines[random().between(0, 2)]);
        fight.animate(Native950BNakatraVisuals.CALL);
        int amount = hard ? c("healNefthysHard") : c("healNefthys");
        for (NPC n : nefthys) if (!n.isDead() && !n.hasFinished()) fight.heal(n, amount);
    }

    void howled() {
        addStacks(hard ? c("howlStacksHard") : c("howlStacks"));
        for (Player p : fighters()) {
            p.sendMessage("<col=FF0000>Nefthys finishes howling and greatly empowers Nakatra.</col>");
            // BOSSAUTH sanctum: the transcript's order - the red line, Nefthys' RAAR! row (#458391), then the second red line
            p.sendMessage(Native950BKezalamSanctum.chatRow("Nefthys, the Split Soul", Native950BKezalamSanctum.NAME_COLOUR, "RAAR!"));
            p.sendMessage("<col=FF0000>The crushing power tears through your defences.</col>");
        }
    }

    void nefthysDied() {
        for (NPC n : nefthys) if (!n.isDead() && !n.hasFinished()) return;
        if (phase == 3) nextPhase();
    }

    // ------------------------------------------------------------------ Shadowsands Devour + Barrage (P4)
    static final WorldTile SANDS_ARRIVAL = new WorldTile(5669, 1495, 0), AVATAR = new WorldTile(5669, 1509, 0);
    static final int[][] STORMS = {{5669, 1500}, {5666, 1500}, {5672, 1500}, {5669, 1502}};
    static final int[][] GORILLAS = {{5657, 1506}, {5680, 1506}};
    static final int[][] DISPLAY = {{5666, 1506}, {5672, 1506}, {5663, 1506}, {5675, 1506}};

    void spawnGorillas() {
        for (int[] g : GORILLAS) gorillas.add(spawnAdd(Native950BNakatra.GORILLA, new WorldTile(g[0], g[1], 0), new Native950BNakatraAdds(this, Native950BNakatraAdds.Kind.GORILLA, null)));
        if (avatar == null) avatar = battle.place(Native950BNakatra.AVATAR, AVATAR);
        for (int i = 0; i < Native950BNakatraGeometry.DISPLAY_GLYPH_LOCS.length; i++)
            displayGlyphs.add(battle.placeObject(Native950BNakatraGeometry.DISPLAY_GLYPH_LOCS[i], 10, 0, new WorldTile(DISPLAY[i][0], DISPLAY[i][1], 0), 0));
    }

    void devour() {
        String[] lines = {"The Devourer will consume your soul!", "Face her!", "You would have made a fine addition to our order."};
        line(lines[random().between(0, 2)]);
        fight.animate(Native950BNakatraVisuals.DEVOUR_CAST);
        waiting = true;
        barragesPending = 0; barrageLaunchedAt = -1;
        List<Player> dragged = arenaPlayers();
        int index = 0;
        for (Player p : dragged) { drag(p, index++); barragesPending++; }
        if (barragesPending == 0) waiting = false;
    }

    void drag(Player p, int index) {
        PlayerState s = states.get(p);
        s.drags++;
        s.draggedFrom = source(p);
        boolean big = hard && s.drags >= c("glyphsHardDrag");
        s.puzzle = Native950BNakatraGeometry.puzzle(random(), big ? 5 : 3);
        s.inSands = true; s.released = false; s.escaped = false; s.felinesKilled = 0; s.recovered = 0; s.avatarLunged = false;
        s.felines.clear(); s.fragments.clear();
        s.sandsDeadline = now() + c("shadowsandsTicks");
        addStacks(hard ? c("sandsStacksHard") : c("sandsStacks"));
        showPuzzle(p, s.puzzle);
        fight.relocate(p, tile(SANDS_ARRIVAL.getX() + (index % 2 == 0 ? -index : index), SANDS_ARRIVAL.getY(), 0), Native950BossFight.Relocate.TELEPORT);
        p.sendMessage("Release and recover soul fragments to escape the Shadowsands before your soul is devoured!");
        int[] at = STORMS[Math.min(index, STORMS.length - 1)];
        s.storm = battle.place(Native950BNakatra.SOUL_STORM, new WorldTile(at[0], at[1], 0));
        module.owners.put(s.storm, p);
        // the transcript gives the Avatar's line only as a chat row (its name in #DE3163), to the dragged player
        if (avatar != null) Native950BKezalamSanctum.chatRow("Avatar of Amascut", Native950BKezalamSanctum.AVATAR_COLOUR, "YOUR SOUL IS MINE!", Collections.singletonList(p));
    }

    void showPuzzle(Player p, Native950BNakatraGeometry.Puzzle puzzle) {
        if (p == null || p.hasFinished() || !p.isNative950()) return;
        for (int i = 0; i < Native950BNakatraGeometry.FLOOR_GLYPH_VARBITS.length; i++)
            Native950BossLairState.set(p, Native950BNakatraGeometry.FLOOR_GLYPH_VARBITS[i], puzzle != null && i < puzzle.floor.length ? puzzle.floor[i] : 0);
        for (int i = 0; i < Native950BNakatraGeometry.DISPLAY_GLYPH_VARBITS.length; i++)
            Native950BossLairState.set(p, Native950BNakatraGeometry.DISPLAY_GLYPH_VARBITS[i], puzzle != null && i < puzzle.shown.length ? puzzle.shown[i] : 0);
    }

    /** Soul storm "Release": two feline akhs aggressive to the releaser. */
    void release(Player p, NPC storm) {
        PlayerState s = states.get(p);
        if (s == null || !s.inSands || s.released || s.storm != storm) return;
        s.released = true;
        p.sendMessage("As you attempt to release the soul fragments, defending devourers appear!");
        WorldTile at = source(storm);
        module.owners.remove(storm);
        battle.remove(storm);
        s.storm = null;
        for (int i = 0; i < 2; i++) {
            NPC cat = spawnAdd(Native950BNakatra.FELINE, new WorldTile(at.getX() + (i == 0 ? -2 : 2), at.getY() + 1, 0), new Native950BNakatraAdds(this, Native950BNakatraAdds.Kind.FELINE, p));
            s.felines.add(cat);
            module.owners.put(cat, p);
        }
    }

    void felineDied(Player owner) {
        PlayerState s = states.get(owner);
        if (s == null || !s.inSands) return;
        if (++s.felinesKilled < 2) return;
        owner.sendMessage("Defeating the devourers releases their hold on your soul.");
        WorldTile centre = new WorldTile(STORMS[0][0], STORMS[0][1], 0);
        int[][] offsets = {{-2, -2}, {2, -2}, {0, 2}};
        for (int[] o : offsets) {
            NPC fragment = battle.place(Native950BNakatra.SOUL_FRAGMENT, new WorldTile(centre.getX() + o[0], centre.getY() + o[1], 0));
            s.fragments.add(fragment);
            module.owners.put(fragment, owner);
        }
    }

    /** Soul fragment "Recover"; the third one returns the player to the arena and arms their Barrage. */
    void recover(Player p, NPC fragment) {
        PlayerState s = states.get(p);
        if (s == null || !s.inSands || !s.fragments.remove(fragment)) return;
        module.owners.remove(fragment);
        battle.remove(fragment);
        if (++s.recovered < 3) return;
        p.sendMessage("You recover fragments of your soul and escape the Shadowsands.");
        s.inSands = false; s.escaped = true;
        WorldTile back = s.draggedFrom != null && Native950BNakatraGeometry.inArena(s.draggedFrom) ? s.draggedFrom : new WorldTile(5663, 1360, 1);
        fight.relocate(p, tile(back), Native950BossFight.Relocate.TELEPORT);
        String[] lines = {"HOW?", "Impossible...", "WHAT ARE YOU?"};
        line(lines[random().between(0, 2)]);
        p.sendMessage("<col=EB2F2F>Nakatra is preparing to unleash a fatal attack! Protect yourself by standing on the hieroglyph missing from the Shadowsands.</col>");
        final Player target = p;
        // "Nakatra will charge an attack": the charge once the returning player can see her (the teleport lands next tick),
        // the 2-tick release ending on the damage tick
        battle.after(1, "Barrage charge", b -> { if (live()) fight.animate(Native950BNakatraVisuals.CHARGE); });
        battle.after(c("barrageDelay") - 2, "Barrage release", b -> { if (live()) fight.animate(Native950BNakatraVisuals.CHARGE_RELEASE); });
        battle.after(c("barrageDelay"), "Nakatra barrage", b -> barrage(target));
    }

    void barrage(Player p) {
        if (!live()) return;
        PlayerState s = states.get(p);
        if (barrageLaunchedAt < 0) {
            line("Your death is inevitable.");
            if (hard) addStacks(c("barrageStacksHard"));
        }
        barrageLaunchedAt = now();
        lastBarrage = now();
        if (s != null && s.puzzle != null && !p.isDead() && inMainArena(p)) {
            WorldTile safe = tile(s.puzzle.safeTile());
            if (safe != null && safe.getX() == p.getX() && safe.getY() == p.getY() && safe.getPlane() == p.getPlane())
                p.sendMessage("<col=00FF00>The missing Shadowsands hieroglyph protects you from Nakatra's barrage!</col>");
            else { for (int i = 0; i < c("barrageHits"); i++) fight.hit(p, scaled(A.attack("Barrage"), true, false)); fight.graphic(p, Native950BNakatraVisuals.IMPACT); }
        }
        if (s != null) { s.puzzle = null; showPuzzle(p, null); }
        barrageDone();
    }

    void barrageDone() {
        if (--barragesPending > 0) return;
        barragesPending = 0;
        line("Arghh!");
        int stun = hard ? c("stunTicksHard") : c("stunTicks");
        stunnedUntil = now() + stun;
        barrageLaunchedAt = -1;
        waiting = false;
        nextAction = stunnedUntil;
        // "disoriented": the held loop, and the one-tick recovery ending as she can act again
        fight.animate(Native950BNakatraVisuals.STUNNED);
        final long until = stunnedUntil;
        battle.after(stun - 1, "Nakatra recovers", b -> { if (live() && stunnedUntil == until) fight.animate(Native950BNakatraVisuals.STUN_RECOVER); });
    }

    /**
     * The Avatar of Amascut reaches for a player whose 50 ticks are nearly up: its devour sequence rises for
     * {@link Native950BNakatraVisuals#AVATAR_LEAD} ticks so the grab lands with the instant kill, then it returns to idle.
     */
    void avatarLunge() {
        final NPC a = avatar;
        if (a == null || a.hasFinished()) return;
        Native950BossPresentation.animate(a, Native950BNakatraVisuals.AVATAR_DEVOUR, battle);
        battle.after(6, "Avatar returns", b -> { if (!battle.closed() && !a.hasFinished() && avatar == a) Native950BossPresentation.animate(a, Native950BNakatraVisuals.AVATAR_RETURN, battle); });
    }

    /** A dragged player failed, died or left: the avatar's instant kill, or the Shadowsands state is dropped. */
    void leaveSands(Player p, boolean devoured) {
        PlayerState s = states.get(p);
        if (s == null || !s.inSands) return;
        s.inSands = false;
        if (s.storm != null) { module.owners.remove(s.storm); if (!s.storm.hasFinished()) battle.remove(s.storm); s.storm = null; }
        for (NPC n : s.felines) { module.owners.remove(n); if (!n.hasFinished() && !n.isDead()) battle.remove(n); }
        for (NPC n : s.fragments) { module.owners.remove(n); if (!n.hasFinished()) battle.remove(n); }
        s.felines.clear(); s.fragments.clear();
        s.puzzle = null; showPuzzle(p, null);
        if (devoured) {
            s.avatarKill = true;
            Native950BossAttack kill = Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Devoured").hardness(Native950BossAttack.Hardness.HARD)
                .instakill().bypass(Native950BossAttack.Bypass.LIFE_SIGNS, Native950BossAttack.Bypass.IMMORTALITY).build();
            battle.hazardHit(p, kill);
        }
        barrageDone();
    }

    // ------------------------------------------------------------------ Sanctum Shockwave (P4)
    void shockwave() {
        line("You cannot stop me!");
        fight.animate(Native950BNakatraVisuals.SHOCKWAVE_CAST);
        fight.graphic(Native950BNakatraVisuals.SHOCKWAVE_BURST);
        battle.after(1, "Shockwave line", b -> { if (live()) line(random().chance(0.5) ? "Enough!" : "This is over!"); });
        waiting = true;
        shockLandings = 0;
        final int spacing = hard ? 1 : c("shockSpacing");
        final int rings = c("shockRings");
        final int burstGap = rings * spacing + 4;
        for (int burst = 0; burst < 2; burst++) for (int ring = 0; ring < rings; ring++) {
            final List<WorldTile> tiles = Native950BNakatraGeometry.shockwaveRing(ring);
            final List<Native950BNakatraVisuals.Mark> mark = Collections.singletonList(Native950BNakatraVisuals.shockwaveMark(ring));
            int telegraphAt = burst * burstGap + ring * spacing;
            if (telegraphAt == 0) telegraph(mark);
            else battle.after(telegraphAt, "Shockwave telegraph", b -> { if (live()) telegraph(mark); });
            battle.after(telegraphAt + A.telegraphTicks("Sanctum shockwave"), "Sanctum shockwave", b -> {
                if (!live()) return;
                if (shockLandings++ < (hard ? c("shockTimesHard") : c("shockTimes"))) addStacks(hard ? c("shockStacksHard") : c("shockStacks"));
                strike(tiles, scaled(A.attack("Sanctum shockwave"), true, false), false);
            });
        }
        // "she only uses one combat style (always the different one from the last time auto-attacks were used)"
        final boolean style = !lastAutoMagic;
        final int autos = hard ? c("p4AutosHard") : c("p4Autos"), every = c("p4AutoTicks");
        for (int i = 0; i < autos; i++) battle.after(every * (i + 1), "Nakatra auto", b -> { if (live()) autoAttack(style, true); });
        battle.after(every * autos + 1, "Shockwave done", b -> { if (live()) { waiting = false; nextAction = now(); } });
    }

    // ------------------------------------------------------------------ death, revive, leaving
    boolean divineRevive(Player p) {
        PlayerState s = states.get(p);
        if (hard || s == null) return false;
        if (s.avatarKill) { s.avatarKill = false; return false; }
        if (s.divine <= 0) return false;
        s.divine--;
        p.setHitpoints(p.getMaxHitpoints());
        p.addHitBars();
        Native950Abilities.resurrect(p);
        p.refreshHitPoints();
        s.resurrectedUntil = now() + c("resurrectedTicks");
        s.sicknessUntil = now() + c("sicknessTicks");
        // BOSSAUTH sanctum: Divine Protection (stacks), Recently Resurrected (5 t) and Resurrection Sickness (20 t) on the buff bars
        Native950BKezalamVisuals.revived(p, s.divine, c("resurrectedTicks"), c("sicknessTicks"));
        return true;
    }

    public void playerDied(Native950BossFight f, Player p) { forget(p); }
    public void left(Native950BossFight f, Player p, Native950BossFight.Leave why) {
        if (why == Native950BossFight.Leave.LOGOUT) forget(p); // teleports inside the instance keep the player; the script prunes leavers
    }

    void forget(Player p) {
        PlayerState s = states.get(p);
        if (s == null) return;
        if (s.inSands) leaveSands(p, false);
        showPuzzle(p, null);
        Native950BKezalamVisuals.clearBuffs(p); // BOSSAUTH sanctum: "Until all stacks are used or the player leaves the boss fight"
        if (!complete) states.remove(p);
        battle.roster().release(p);
    }

    public void died(Native950BossFight f, Player credited) {
        if (complete) return;
        complete = true; phase = 5; battle.setPhase(5); epoch++;
        Native950BossHud.close(battle);
        line(random().chance(0.5) ? "For... the order." : "This isn't over.");
        for (NPC n : new ArrayList<NPC>(battle.npcs())) if (n != boss && !n.isDead() && !n.hasFinished()) battle.remove(n);
        module.owners.keySet().removeIf(n -> Native950BossBattle.of(n) == battle || n.hasFinished());
        for (Native950BossObjects.Handle h : displayGlyphs) if (h.live()) h.remove();
        chest = battle.placeObject(Native950BNakatra.CHEST_INSIDE, 10, 0, Native950BNakatra.CHEST_TILE, 0);
        portal = battle.placeObject(Native950BNakatra.PORTAL, 10, 0, Native950BNakatra.PORTAL_TILE, 0);
        mekhat = battle.place(Native950BNakatra.MEKHAT, Native950BNakatra.MEKHAT_TILE);
        List<Player> members = new ArrayList<Player>(states.keySet());
        for (Player p : members) { showPuzzle(p, null); Native950BKezalamVisuals.clearBuffs(p); module.completed(p, hard, battle.elapsedTicks()); }
    }

    public void reset(Native950BossFight f) { }

    /** Battle script: Shadowsands deadlines and a wiped team resetting the attempt. */
    public void tick(Native950BossBattle b) {
        if (fight == null || complete) return;
        for (Map.Entry<Player, PlayerState> e : new ArrayList<Map.Entry<Player, PlayerState>>(states.entrySet())) {
            PlayerState s = e.getValue();
            Player p = e.getKey();
            if (p == null || p.hasFinished() || Native950Instances.of(p) != battle.instance()) { forget(p); continue; }
            if (!hard) Native950BKezalamVisuals.expire(p, now() < s.resurrectedUntil, now() < s.sicknessUntil); // BOSSAUTH sanctum: expired countdowns leave the bar
            if (s.inSands && !s.avatarLunged && now() >= s.sandsDeadline - Native950BNakatraVisuals.AVATAR_LEAD) { s.avatarLunged = true; avatarLunge(); }
            if (s.inSands && now() >= s.sandsDeadline) leaveSands(e.getKey(), true);
        }
        if (phase >= 1 && phase <= 4 && !anyoneLeft()) resetAttempt();
        if (phase >= 1 && phase <= 4 && boss != null && !boss.hasFinished()) {
            // phase 3: "where she doesn't perform auto-attacks, the bar fills rapidly without attacking" (between her specials)
            double fill = phase == 3 ? Math.min(1.0D, (now() - lastSpecialAt) / (double) Math.max(1, c("phase3SpecialGap"))) : adrenaline;
            Native950BossPresentation.bar(boss, ADRENALINE_BAR, (int) Math.round(fill * 255));
        }
    }

    /** Everyone died or left: the attempt resets (the dungeon's progress resets only once Nakatra is defeated). */
    void resetAttempt() {
        epoch++;
        for (NPC n : new ArrayList<NPC>(battle.npcs())) if (n != boss && !n.hasFinished()) battle.remove(n);
        module.owners.keySet().removeIf(n -> Native950BossBattle.of(n) == battle || n.hasFinished());
        for (Native950BossObjects.Handle h : displayGlyphs) if (h.live()) h.remove();
        displayGlyphs.clear(); gorillas.clear(); nefthys.clear(); scarabs.clear(); avatar = null;
        for (Player p : new ArrayList<Player>(states.keySet())) showPuzzle(p, null);
        states.clear();
        phase = 0; battle.setPhase(0); stacks = 0; waiting = false; nefthysSummoned = false; barragesPending = 0; barrageLaunchedAt = -1;
        Native950BossHud.close(battle);
        stunnedUntil = 0; immuneUntil = 0; nextAction = Long.MAX_VALUE;
        fight.setInvulnerable(false);
        fight.setUntargetable(true);
        fight.setTarget(null);
        fight.disengage();
        boss.setHitpoints(boss.getMaxHitpoints());
        battle.resetParticipants();
    }

    public void closed(Native950BossBattle b) { epoch++; for (Player p : new ArrayList<Player>(states.keySet())) showPuzzle(p, null); }

    List<NPC> living(List<NPC> list) { List<NPC> out = new ArrayList<NPC>(); for (NPC n : list) if (!n.isDead() && !n.hasFinished()) out.add(n); return out; }
    @Override public String toString() { return "NakatraFight[phase=" + phase + " stacks=" + stacks + " hard=" + hard + "]"; }
    static List<Step> list(Step[] s) { return Collections.unmodifiableList(Arrays.asList(s)); }
    static Map<String, Integer> snapshot(Native950BNakatraFight f) { Map<String, Integer> m = new LinkedHashMap<String, Integer>(); m.put("phase", f.phase); m.put("stacks", f.stacks); return m; }
}

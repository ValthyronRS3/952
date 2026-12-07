package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Rasial, the First Necromancer (wiki "/Strategies" revid 37145543, sections Attacks and Phases).
 *
 * <p>Rasial's timeline (conjures at the 26 s mark, Shadow Step around 1:18) runs on {@link #clock}, which only advances
 * while he is not stunned ("if not stunned"). Every number comes from {@code attacks.tsv}; the auto rotation order
 * ({@link #ROTATION}) is APPROXIMATED (the wiki gives no order - APX-rasial-rotation in the report).
 */
final class Native950BRasialEncounter implements Native950BossEncounter, Native950BossBattle.Script {
    static final Native950BossAttacks A = Native950BossAttacks.load(Native950BRasial.KEY);
    static final int PHASE2 = A.constant("phase2"), PHASE3 = A.constant("phase3"), PHASE4 = A.constant("phase4");
    static final int SPARK = A.constant("sparkStacks"), SPARK_PRAYER = A.constant("sparkPrayerTicks"), NECROSIS = A.constant("necrosisPerTouch");
    static final int VOLLEY_SOULS = A.constant("volleySouls"), VOLLEY_HITS = A.constant("volleyHits"), SCYTHE_RANGE = A.constant("scytheRange");
    static final int CONJURE_FIRST = A.constant("conjureFirstTicks"), CONJURE_PERIOD = A.constant("conjurePeriodTicks");
    static final int SKELETONS = A.constant("skeletons"), ZOMBIES = A.constant("zombies");
    static final int SHADOW = A.constant("shadowStepTicks"), SHADOW_SAFE = A.constant("shadowStepSafeTiles"), SHADOW_PRAYER = A.constant("shadowStepPrayerTicks");
    static final int OBELISKS = A.constant("obelisks"), OBELISK_CHARGE = A.constant("obeliskChargeTicks"), OBELISK_RETURN = A.constant("obeliskReturnTicks");
    static final int GHOSTS = A.constant("ghosts"), GHOST_OFFSET = A.constant("ghostOffset"), GHOST_LIFETIME = A.constant("ghostLifetimeTicks");
    static final int GHOST_PERIOD = A.constant("ghostWallPeriodTicks"), EXPLOSIONS = A.constant("explosions");
    /** Rasial's auto rotation between his specials (APPROXIMATED order; one Soul Sap per cycle fills five souls in ~1 minute). */
    static final String[] ROTATION = {"Soul Sap", "Necromancy", "Touch of Death", "Necromancy", "Necromancy", "Necromancy"};
    /** Overhead lines, verbatim from Transcript:Rasial, the First Necromancer (revid 37138006). */
    static final String SAY_PHASE2 = "You've come a long way, but clearly not far enough.", SAY_PHASE4 = "Ha! No more games!",
        SAY_SCYTHE = "I shall reap your soul!", SAY_VOLLEY = "This is true power!", SAY_CONJURE = "Rise, my minions!",
        SAY_DIVE = "Hahahahaha. Nowhere near.", SAY_FINGER = "Suffer at my hand!", SAY_GHOSTS = "Join us....in death!";
    static final String[] SAY_AVOIDED = {"URGH!", "HA, HARAR!"};

    // ------------------------------------------------------------------ presentation (BOSSES10 visuals, v-rasial)
    // Every id is a presentation.tsv row; grade and evidence per id in temp/bosses10/status/v-rasial-report.md.
    // Rasial's own body sequences (his necromancy set 35632-35644) are legacy-frame and fail the render gate of his
    // animaya BAS 2687, so he plays none; his ability graphics come from his allocation block 8030-8064 (casters, on him)
    // and the player abilities' typed impact graphics (p2933, on the target). Caster ids go on him on the attack tick,
    // impact ids on the player on the landing tick (through the hit's onLand).
    /** Necromancy auto: caster 8030 (Rasial block, model of 7853) / impact 7854 (p2933 of 35449 and of 35632). */
    static final int GFX_AUTO = 8030, GFX_AUTO_HIT = 7854;
    /** Death Spark discharge auto: caster 8031 (model of 7855, p2920 of 35633) / impact 7856 (the 7855 pair's target half). */
    static final int GFX_SPARK = 8031, GFX_SPARK_HIT = 7856;
    /** Touch of Death: caster 8033 (model of 7859) / impact 7860 (struct 48296 "Touch of Death" p2933). */
    static final int GFX_TOUCH = 8033, GFX_TOUCH_HIT = 7860;
    /** Soul Sap: caster 8035 (model of 8045) / impact 8046 (Rasial's Soul Sap target, sequence 35463 of struct 48298's 7864). */
    static final int GFX_SAP = 8035, GFX_SAP_HIT = 8046;
    /** Finger of Death: caster 8034 (model of 7861) / impact 7862 (struct 48297 "Finger of Death" p2933); phase-4 autos look like it. */
    static final int GFX_FINGER = 8034, GFX_FINGER_HIT = 7862;
    /** Volley of Souls: projectile 8062 (Rasial's copy of 35469 p2940=7880) and impact 8061 (of 35469 p2933=7879). */
    static final int PROJ_VOLLEY = 8062, GFX_VOLLEY_HIT = 8061;
    /** Level-1 Spectral Scythe swipe (struct 48311 -> 35489 p2920, and 35643 p2920) and the conjure cast (Rasial block, model of 8063). */
    static final int GFX_SCYTHE = 7893, GFX_CONJURE = 8042;
    /** Adds: the same BAS as the player's conjure spirits 30265/30266/30267, so the shipped Native950ConjurePresentation ids. */
    static final int SEQ_SKELETON_SPAWN = 35216, GFX_SKELETON_SPAWN = 7815, SEQ_SKELETON_ATTACK = 35204, GFX_SKELETON_DEATH = 7811;
    static final int SEQ_ZOMBIE_SPAWN = 35256, GFX_ZOMBIE_SPAWN = 7819, SEQ_ZOMBIE_ATTACK = 35249;
    static final int SEQ_GHOST_SPAWN = 24724, GFX_GHOST_FADE = 5187;
    /** Volley souls leave Rasial after this many client cycles (20 ms); the flight is fitted to land on the damage tick. */
    static final int VOLLEY_LAUNCH_CYCLES = 20, VOLLEY_START_HEIGHT = 40, VOLLEY_END_HEIGHT = 31;

    final Native950BRasial module;
    final Native950BossBattle battle;
    Native950BossFight f;
    int phase = 1, sparkStacks, necrosis, souls, rotation, autosSinceTouch;
    /** Rasial's timeline in ticks; paused while he is stunned. */
    long clock, conjureAt = CONJURE_FIRST, shadowAt = SHADOW, ghostAt;
    boolean ghostForced, conjureNext, stepping, dead;
    /** What Rasial has done this fight (describe(), live checks and the acceptance). */
    int empowered, fingers, volleys, conjures, dives, scythes, shadowSteps, shadowHits, ghostWalls, explosionCasts;
    final List<NPC> minions = new ArrayList<NPC>(), obelisks = new ArrayList<NPC>(), ghosts = new ArrayList<NPC>();
    /** Player tiles at the end of the previous battle tick (ghost-wall contact direction) and their last contact tick. */
    final Map<Player, WorldTile> lastTile = new IdentityHashMap<Player, WorldTile>();
    final Map<Player, Long> ghostContact = new IdentityHashMap<Player, Long>();

    Native950BRasialEncounter(Native950BRasial module, Native950BossBattle battle) { this.module = module; this.battle = battle; }

    // ------------------------------------------------------------------ attachment, state, reset

    public void attached(Native950BossFight fight) {
        f = fight;
        Native950BossHud.track(battle, f.npc(), 47805);
        Native950BossHud.mode(battle, 1);
        Native950BossHud.phase(battle, 0);
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        defences(false);
    }

    /** Poison immune (profile); stun immune only in phase 4 ("becoming immobile and stun immune"). */
    void defences(boolean stunImmune) {
        Native950BossDefences base = Native950BossProfiles.defences(Native950BRasial.KEY, Native950BRasial.RASIAL);
        f.setDefences(Native950BossDefences.builder().poisonImmune(base.poisonImmune()).drainImmune(base.drainImmune())
            .deflectImmune(base.deflectImmune()).stunImmune(stunImmune).bindImmune(stunImmune).build());
    }

    String describe() {
        return "phase=" + phase + " lp=" + (f == null ? -1 : f.lifePoints()) + " clock=" + clock + " spark=" + sparkStacks + " necrosis=" + necrosis
            + " souls=" + souls + " minions=" + alive(minions) + " obelisks=" + alive(obelisks) + " ghosts=" + alive(ghosts)
            + " casts[spark=" + empowered + " finger=" + fingers + " volley=" + volleys + " conjure=" + conjures + " dive=" + dives + " scythe=" + scythes
            + " step=" + shadowSteps + "/" + shadowHits + " ghostwall=" + ghostWalls + " explosions=" + explosionCasts + "]";
    }

    static int alive(List<NPC> npcs) { int n = 0; for (NPC x : npcs) if (x != null && !x.isDead() && !x.hasFinished()) n++; return n; }

    /** No player is left in the chamber: the encounter starts over for the next visit. */
    public void reset(Native950BossFight fight) {
        Native950BossHud.phase(battle, 0);
        if (dead) return;
        clearAdds(false);
        for (NPC o : new ArrayList<NPC>(obelisks)) battle.remove(o);
        obelisks.clear();
        phase = 1; sparkStacks = necrosis = souls = rotation = autosSinceTouch = 0;
        clock = 0; conjureAt = CONJURE_FIRST; shadowAt = SHADOW; ghostAt = 0; ghostForced = conjureNext = stepping = false;
        defences(false);
        if (f.lifePoints() < f.maxLifePoints()) f.heal(f.maxLifePoints() - f.lifePoints());
        if (!sameTile(f.npc(), battle.tile(Native950BRasial.HOME))) relocate(battle.tile(Native950BRasial.HOME));
    }

    public void died(Native950BossFight fight, Player credited) {
        dead = true;
        Native950BossHud.close(battle);
        clearAdds(false);
        for (NPC o : new ArrayList<NPC>(obelisks)) battle.remove(o);
        obelisks.clear();
        module.died(battle.session());                         // BOSSAUTH citadel: respawn after the instance spawn speed
    }

    /** Conjures (and ghosts) die; "Any minions that are still alive when Rasial reaches phase 4 ... will immediately die." */
    void clearAdds(boolean deathAnimation) {
        for (NPC n : new ArrayList<NPC>(minions)) if (!n.isDead() && !n.hasFinished()) { if (deathAnimation) battle.kill(n, true); else battle.remove(n); }
        minions.clear();
        for (NPC g : new ArrayList<NPC>(ghosts)) if (!g.hasFinished()) battle.remove(g);
        ghosts.clear();
    }

    // ------------------------------------------------------------------ movement and damage taken

    /** Rasial stands his ground (he only relocates by Dive, Shadow Step and the phase-4 teleport). */
    public boolean move(Native950BossFight fight) {
        Player p = fight.target();
        if (p != null) fight.face(p);
        return true;
    }

    /** "Rasial can only be attacked with necromancy, though he is not immune to indirect damage such as reflected damage." */
    public void incoming(Native950BossFight fight, Native950BossFight.Incoming hit) {
        // BOSSAUTH citadel: "Like Hermod, Rasial can only be attacked with necromancy" - the same "Immune" hitsplat
        if (hit.style() >= 0 && hit.style() <= 2 && direct(hit.kind())) { hit.setLifePoints(0); hit.showImmune(); }
    }

    static boolean direct(Native950BossFight.Kind kind) {
        return kind == Native950BossFight.Kind.BASIC || kind == Native950BossFight.Kind.ABILITY || kind == Native950BossFight.Kind.DOT
            || kind == Native950BossFight.Kind.SPLASH;
    }

    // ------------------------------------------------------------------ the attack loop

    public boolean tick(Native950BossFight fight) {
        if (dead) return false;
        phaseCheck();
        boolean stunned = f.npc().isStunned();
        if (!stunned && phase < 4) clock++;
        Player p = target();
        if (p == null || stunned || stepping || f.now() < f.nextAttackTick()) return false;
        f.face(p);
        f.setNextAttack(f.profile().attackSpeed);
        if (phase == 4) { phaseFour(p); return false; }
        if (ghostForced) { ghostForced = false; ghostAt = clock + GHOST_PERIOD; ghostWall(p); return false; }
        if (conjureNext) { conjureNext = false; conjure(); return false; }
        if (phase >= 2 && clock >= shadowAt) { shadowAt = clock + SHADOW; shadowStep(p); return false; }
        if (clock >= conjureAt) { conjureAt = clock + CONJURE_PERIOD; conjure(); return false; }
        if (f.distance(p) >= 0 && f.distance(p) <= SCYTHE_RANGE) {
            if ("Dive".equals(A.pick(f.random(), "near"))) dive(p); else scythe(p);
            return false;
        }
        if (phase >= 2 && souls >= VOLLEY_SOULS) { volley(p); return false; }
        if (phase == 3 && clock >= ghostAt) { ghostAt = clock + GHOST_PERIOD; ghostWall(p); return false; }
        if (necrosis > 0 && autosSinceTouch >= 2) { finger(p); return false; }
        auto(p);
        return false;
    }

    Player target() {
        Player p = f.target();
        if (p != null && !p.isDead() && !p.hasFinished() && p.getPlane() == f.npc().getPlane() && battle.arena().contains(p)) return p;
        p = f.nearest(f.eligible());
        if (p != null) f.setTarget(p);
        return p;
    }

    /** Phase thresholds (700,000 / 400,000 / 200,000 LP); a single large hit walks through each phase in order. */
    void phaseCheck() {
        while (!dead && phase < 4 && f.lifePoints() <= threshold(phase + 1)) enter(phase + 1);
    }

    static int threshold(int phase) { return phase == 2 ? PHASE2 : phase == 3 ? PHASE3 : PHASE4; }

    void enter(int next) {
        phase = next;
        battle.setPhase(next);
        Native950BossHud.phase(battle, next - 1);
        if (next == 2) {
            say(SAY_PHASE2);
            spawnObelisk(Native950BRasial.OBELISK_WEST);
            if (OBELISKS > 1) spawnObelisk(Native950BRasial.OBELISK_EAST);
        } else if (next == 3) {
            // "He will immediately use it upon starting phase 3, overriding any previous attacks"
            ghostForced = true;
            f.setNextAttack(0);
        } else {
            say(SAY_PHASE4);
            clearAdds(true);
            conjureNext = ghostForced = stepping = false;
            defences(true);
            WorldTile perch = battle.tile(Native950BRasial.PERCH);
            if (!relocate(perch)) relocate(nearestFree(perch, 2));
            f.setNextAttack(f.profile().attackSpeed);
        }
    }

    /** Basic auto-attacks are Necromancy abilities; each grants a Death Spark stack, the seventh is empowered. */
    void auto(Player p) {
        String name = ROTATION[rotation++ % ROTATION.length];
        boolean empowered = sparkStacks >= SPARK;
        if (empowered) sparkStacks = 0; else sparkStacks++;
        if ("Touch of Death".equals(name)) { necrosis += NECROSIS; autosSinceTouch = 0; }
        else if ("Soul Sap".equals(name)) souls = Math.min(VOLLEY_SOULS, souls + 1);
        else if (necrosis > 0) autosSinceTouch++;
        if (empowered) this.empowered++;
        Native950BossAttack a = empowered ? spark() : A.attack(name);
        int caster = empowered ? GFX_SPARK : "Touch of Death".equals(name) ? GFX_TOUCH : "Soul Sap".equals(name) ? GFX_SAP : GFX_AUTO;
        int impact = empowered ? GFX_SPARK_HIT : "Touch of Death".equals(name) ? GFX_TOUCH_HIT : "Soul Sap".equals(name) ? GFX_SAP_HIT : GFX_AUTO_HIT;
        f.graphic(caster);
        f.hitLater(p, impact(a, impact), a.telegraphTicks());
    }

    /**
     * The attack with its impact spotanim on the target when (and only when) it lands on a player still in the fight (a
     * hit can land on the tick a player's Exit released him from the roster: no graphic is queued for a non-member).
     */
    Native950BossAttack impact(Native950BossAttack a, int spot) {
        return derive(a, l -> { if (inFight(l.target())) f.graphic(l.target(), spot); });
    }

    boolean inFight(Player p) { return p != null && (battle.roster().contains(p) || battle.participants().containsKey(p)); }

    /**
     * BOSSAUTH citadel: a transcript line - overhead, in the chatbox as "Rasial: <line>" (#2EE295 / #99FF99) and voiced (the
     * presentation.tsv SOUND row of that line: wiki File "Voice license|Rasial, the First Necromancer|id=", Bucket sound_id).
     */
    void say(String line) { Native950BRasialLines.shout(f, "Rasial", Native950BRasialLines.RASIAL, line); }

    /**
     * Volley geometry: launch after {@link #VOLLEY_LAUNCH_CYCLES}, speed chosen so the flight (the facade's
     * {@code launchDelay + distance * 30 / (speed / 10)} client cycles) ends within the damage tick {@code ticks}.
     */
    Native950BossPresentation.Geometry volleyGeometry(Player p, int ticks) {
        int dx = p.getX() - f.npc().getX(), dy = p.getY() - f.npc().getY();
        int distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        return new Native950BossPresentation.Geometry(VOLLEY_START_HEIGHT, VOLLEY_END_HEIGHT, VOLLEY_LAUNCH_CYCLES, volleySpeed(distance, ticks));
    }

    /** The smallest speed (a multiple of 10) whose flight over {@code distance} tiles ends by the end of tick {@code ticks}. */
    static int volleySpeed(int distance, int ticks) {
        int travel = Math.max(1, ticks * 30 - VOLLEY_LAUNCH_CYCLES);
        return Math.max(1, (Math.max(0, distance) * 30 + travel - 1) / travel) * 10;
    }

    /** "his next auto-attack will deal double damage and disable overhead prayers/curses for 1 second if they are not stun immune" */
    Native950BossAttack spark() {
        return derive(A.attack("Death Spark"), l -> { if (!stunImmune(l.target())) disableOverheads(l.target(), SPARK_PRAYER); });
    }

    void finger(Player p) {
        say(SAY_FINGER);
        fingers++;
        necrosis = 0; autosSinceTouch = 0;
        Native950BossAttack a = A.attack("Finger of Death");
        f.graphic(GFX_FINGER);
        f.hitLater(p, impact(a, GFX_FINGER_HIT), a.telegraphTicks());
    }

    /** "launching all 5 souls at once": one soul projectile, five hits landing with it on the telegraph tick. */
    void volley(Player p) {
        say(SAY_VOLLEY);
        volleys++;
        souls = 0;
        Native950BossAttack a = A.attack("Volley of Souls");
        int flight = f.projectile(p, PROJ_VOLLEY, volleyGeometry(p, a.telegraphTicks()));
        int ticks = Math.max(flight, a.telegraphTicks());
        for (int i = 0; i < VOLLEY_HITS; i++) f.hitLater(p, i == 0 ? impact(a, GFX_VOLLEY_HIT) : a, ticks);
    }

    void scythe(Player p) {
        say(SAY_SCYTHE);
        scythes++;
        Native950BossAttack a = A.attack("Spectral Scythe");
        f.graphic(GFX_SCYTHE);
        f.hitLater(p, a, a.telegraphTicks());
    }

    /** Dive to a random area of the arena, always followed by conjures. */
    void dive(Player p) {
        List<WorldTile> tiles = floorTiles(p, 5);
        WorldTile to = null;
        for (int i = 0; i < 6 && to == null && !tiles.isEmpty(); i++) { WorldTile t = tiles.remove(f.random().between(0, tiles.size() - 1)); if (relocate(t)) to = t; }
        if (to == null) { scythe(p); return; }
        say(SAY_DIVE);
        dives++;
        conjureNext = true;
    }

    void conjure() {
        say(SAY_CONJURE);
        f.graphic(GFX_CONJURE);
        conjures++;
        List<WorldTile> free = around(new WorldTile(f.npc()), 2);
        int wanted = SKELETONS + (phase == 3 ? ZOMBIES : 0);
        for (int i = 0; i < wanted && !free.isEmpty(); i++) {
            WorldTile at = free.remove(f.random().between(0, free.size() - 1));
            int id = i < SKELETONS ? Native950BRasial.SKELETON : Native950BRasial.ZOMBIE;
            NPC n = battle.spawn(id, source(at), new Minion(id == Native950BRasial.SKELETON ? "Skeleton warrior" : "Putrid zombie"));
            if (n != null) minions.add(n);
        }
    }

    /** Shadow Step: a pause, then Rasial steps to where the player stood; staying within three tiles is punished. */
    void shadowStep(Player p) {
        final WorldTile from = new WorldTile(p);
        final Native950BossAttack a = derive(A.attack("Shadow Step"), l -> disableOverheads(l.target(), SHADOW_PRAYER));
        stepping = true;
        shadowSteps++;
        battle.after(a.telegraphTicks(), "Rasial shadow step", b -> {
            stepping = false;
            if (dead || phase == 4 || p.isDead() || p.hasFinished() || !battle.arena().contains(p)) return;
            WorldTile landing = nearestFree(from, 1);
            relocate(landing);
            if (p.getPlane() == from.getPlane() && Utils.getDistance(p, from) < SHADOW_SAFE) { shadowHits++; f.hit(p, a); }
            else say(SAY_AVOIDED[f.random().between(0, SAY_AVOIDED.length - 1)]);
            // "Rasial will always follow with a single use of Spectral Scythe if the player is within two tiles"
            if (f.distance(p) >= 0 && f.distance(p) <= SCYTHE_RANGE) scythe(p);
            f.setNextAttack(f.profile().attackSpeed);
        });
    }

    // ------------------------------------------------------------------ phase 2: soul obelisks

    void spawnObelisk(WorldTile source) {
        if (dead) return;
        NPC n = battle.spawn(Native950BRasial.OBELISK, source, new Obelisk(source));
        if (n != null) obelisks.add(n);
    }

    // ------------------------------------------------------------------ phase 3: the ghost wall

    /** Seven ghosts two tiles behind the player, advancing the way the player faces (towards Rasial). */
    void ghostWall(Player p) {
        say(SAY_GHOSTS);
        ghostWalls++;
        int[] d = facing(p);
        int px = -d[1], py = d[0];
        WorldTile behind = new WorldTile(p.getX() - d[0] * GHOST_OFFSET, p.getY() - d[1] * GHOST_OFFSET, p.getPlane());
        for (int i = -(GHOSTS / 2); i <= GHOSTS / 2; i++) {
            WorldTile t = new WorldTile(behind.getX() + px * i, behind.getY() + py * i, behind.getPlane());
            if (!onFloor(t)) continue;
            NPC g = battle.spawn(Native950BRasial.GHOST, source(t), new Ghost(d));
            if (g != null) ghosts.add(g);
        }
    }

    /** The unit direction from the player to Rasial (the way an attacking player faces). */
    int[] facing(Player p) {
        int dx = Integer.signum(f.npc().getX() - p.getX()), dy = Integer.signum(f.npc().getY() - p.getY());
        if (dx == 0 && dy == 0) dy = 1;
        return new int[]{dx, dy};
    }

    /** Battle script: ghost-wall contact ("up to 4,000 soft typeless damage every few ticks"). */
    public void tick(Native950BossBattle b) {
        if (b != battle) return;
        ghosts.removeIf(g -> g == null || g.hasFinished());
        for (Player p : battle.roster().members()) {
            WorldTile before = lastTile.put(p, new WorldTile(p));
            if (dead || ghosts.isEmpty() || p.isDead()) continue;
            for (NPC g : ghosts) {
                Native950BossFight gf = battle.fight(g);
                if (gf == null || !(gf.encounter() instanceof Ghost) || !sameTile(g, p)) continue;
                Ghost ghost = (Ghost) gf.encounter();
                // running towards the wall (against its advance) passes through it
                if (before != null && (p.getX() - before.getX()) * ghost.dir[0] + (p.getY() - before.getY()) * ghost.dir[1] < 0) continue;
                Long last = ghostContact.get(p);
                if (last != null && Native950BossClock.now() - last < A.cooldownTicks("Ghost wall")) continue;
                ghostContact.put(p, Native950BossClock.now());
                battle.hazardHit(p, A.attack("Ghost wall"));
                break;
            }
        }
    }

    // ------------------------------------------------------------------ phase 4

    /** Permanently Death Spark-imbued autos, and necrotic explosions: one always on the player's tile. */
    void phaseFour(Player p) {
        // "While he appears to use a Finger of Death animation, he only launches auto-attacks" (Strategies, Phase 4)
        f.graphic(GFX_FINGER);
        f.hitLater(p, impact(spark(), GFX_FINGER_HIT), A.telegraphTicks("Death Spark"));
        List<WorldTile> tiles = new ArrayList<WorldTile>();
        tiles.add(new WorldTile(p));
        List<WorldTile> near = floorTiles(p, 0);
        for (int i = 1; i < EXPLOSIONS && !near.isEmpty(); i++) {
            WorldTile t = near.remove(f.random().between(0, near.size() - 1));
            if (Utils.getDistance(t, p) <= 4 && !contains(tiles, t)) tiles.add(t); else i--;
        }
        explosionCasts++;
        f.tileHit(tiles, A.attack("Necrotic explosion"), A.telegraphTicks("Necrotic explosion"));
    }

    // ------------------------------------------------------------------ live-check preview (;;nxt boss rasialfx <set>)

    static final String PREVIEW_SETS = "auto, spark, touch, sap, finger, volley, scythe, conjure";

    /**
     * The visual set of one attack on the live fight, through the facade and without its damage (live checks only). Both
     * halves run on the battle timeline (cast on the next tick, impact the attack's telegraph later) so the spacing is the
     * fight's whatever phase of the tick the command arrives in.
     */
    String preview(Player p, String set) {
        if (dead || f == null || p == null) return "Rasial is not fighting.";
        int caster, impact = -1, delay = 1;
        boolean volley = false;
        switch (set == null ? "" : set) {
            case "auto": caster = GFX_AUTO; impact = GFX_AUTO_HIT; break;
            case "spark": caster = GFX_SPARK; impact = GFX_SPARK_HIT; break;
            case "touch": caster = GFX_TOUCH; impact = GFX_TOUCH_HIT; break;
            case "sap": caster = GFX_SAP; impact = GFX_SAP_HIT; break;
            case "finger": caster = GFX_FINGER; impact = GFX_FINGER_HIT; delay = A.telegraphTicks("Finger of Death"); break;
            case "scythe": caster = GFX_SCYTHE; break;
            case "conjure": caster = GFX_CONJURE; break;
            case "volley": caster = -1; impact = GFX_VOLLEY_HIT; delay = A.telegraphTicks("Volley of Souls"); volley = true; break;
            default: return "Usage: ;;nxt boss rasialfx <" + PREVIEW_SETS + ">. Minion sequences: ;;npcanim <id> Skeleton warrior.";
        }
        final int cast = caster, hit = impact, ticks = delay;
        final boolean souls = volley;
        battle.after(1, "Rasial preview cast", b -> {
            if (dead || p.hasFinished()) return;
            if (cast >= 0) f.graphic(cast);
            if (souls) f.projectile(p, PROJ_VOLLEY, volleyGeometry(p, ticks));
        });
        if (hit >= 0) battle.after(1 + ticks, "Rasial preview impact", b -> { if (!dead && inFight(p)) f.graphic(p, hit); });
        return "Rasial " + set + ": caster " + caster + ", impact " + impact + (hit >= 0 ? " " + delay + " tick(s) later" : "") + (volley ? ", projectile " + PROJ_VOLLEY : "") + ".";
    }

    // ------------------------------------------------------------------ helpers

    /** Moves Rasial when the destination is clear (an add may stand there); false leaves him in place. */
    boolean relocate(WorldTile to) {
        if (to == null) return false;
        try { f.teleport(to); return true; } catch (IllegalArgumentException blocked) { return false; }
    }

    static boolean stunImmune(Player p) { return p != null && (p.isStunImmune() || Native950Abilities.stunImmune(p)); }

    /**
     * BOSSAUTH citadel: the player debuff "Protection prayers and deflection curses disabled" (wiki buff id 37423: debuff,
     * timer; cache struct 37423 8109 = 1, 8112 = 1, its countdown cases in CS2 4252/11073), shown for as long as Rasial's
     * Death Spark / Shadow Step block lasts and cleared when it ends.
     */
    static final int DEBUFF_OVERHEADS = 37423;
    /** Boss-clock tick each player's overhead block ends (the icon's countdown). */
    final Map<Player, Long> overheadsBlockedUntil = new IdentityHashMap<Player, Long>();

    /** Closes and blocks overhead (protection) prayers only, like the "injured" protection block, with the debuff icon. */
    void disableOverheads(Player p, int ticks) {
        if (p == null || ticks <= 0) return;
        Object old = p.getTemporaryAttributtes().get("PrayerBlocked");
        long until = Utils.currentTimeMillis() + ticks * 600L;
        if (old instanceof Long && (Long) old > until) until = (Long) old;
        p.getTemporaryAttributtes().put("PrayerBlocked", until);
        p.getPrayer().closeProtectionPrayers();
        long now = Native950BossClock.now();
        Long previous = overheadsBlockedUntil.get(p);
        long end = Math.max(now + ticks, previous == null ? 0 : previous);
        overheadsBlockedUntil.put(p, end);
        if (!inFight(p)) return;
        Native950BossPresentation.clearBuff(p, DEBUFF_OVERHEADS);           // re-arm the countdown of an earlier block
        Native950BossPresentation.buff(p, DEBUFF_OVERHEADS, (int) (end - now));
        battle.after((int) (end - now), "Rasial overheads restored", b -> {
            Long last = overheadsBlockedUntil.get(p);
            if (last != null && last <= Native950BossClock.now()) { overheadsBlockedUntil.remove(p); Native950BossPresentation.clearBuff(p, DEBUFF_OVERHEADS); }
        });
    }

    /** A copy of a table attack with an extra landing effect (the table's own landing effects are kept). */
    static Native950BossAttack derive(Native950BossAttack base, Consumer<Native950BossFight.Landing> extra) {
        Native950BossAttack.Builder b = Native950BossAttack.of(base.type()).name(base.name()).range(base.minLifePoints(), base.maxLifePoints())
            .prayer(base.prayer()).accuracy(base.accuracy()).resolveAt(base.resolve()).telegraphTicks(base.telegraphTicks());
        if (base.typeless()) b.hardness(base.hardness());
        if (base.oversized()) b.oversized();
        for (Consumer<Native950BossFight.Landing> c : base.onLand()) b.onLand(c);
        b.onLand(extra);
        return b.build();
    }

    WorldTile source(WorldTile world) { return Native950BossAreas.sourceOf(battle.instance(), world); }

    boolean onFloor(WorldTile world) {
        WorldTile s = source(world);
        return s != null && Native950BRasial.FLOOR.contains(s) && Native950BossAreas.floorFree(world, 1);
    }

    /** Chamber floor tiles (world coordinates) at least {@code minDistance} from the player. */
    List<WorldTile> floorTiles(Player p, int minDistance) {
        List<WorldTile> out = new ArrayList<WorldTile>();
        for (int x = 853; x <= 875; x++) for (int y = 1746; y <= 1773; y++) {
            WorldTile t = battle.tile(new WorldTile(x, y, 1));
            if (t == null || !Native950BossAreas.floorFree(t, 1) || sameTile(t, p)) continue;
            if (minDistance > 0 && Utils.getDistance(t, p) < minDistance) continue;
            out.add(t);
        }
        return out;
    }

    List<WorldTile> around(WorldTile centre, int radius) {
        List<WorldTile> out = new ArrayList<WorldTile>();
        for (int dx = -radius; dx <= radius; dx++) for (int dy = -radius; dy <= radius; dy++) {
            if (dx == 0 && dy == 0) continue;
            WorldTile t = new WorldTile(centre.getX() + dx, centre.getY() + dy, centre.getPlane());
            if (onFloor(t)) out.add(t);
        }
        return out;
    }

    WorldTile nearestFree(WorldTile around, int maxRadius) {
        for (int r = 0; r <= maxRadius; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            WorldTile t = new WorldTile(around.getX() + dx, around.getY() + dy, around.getPlane());
            if (r > 0 && onFloor(t)) return t;
        }
        return null;
    }

    static boolean sameTile(WorldTile a, WorldTile b) { return a != null && b != null && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane(); }
    static boolean contains(List<WorldTile> tiles, WorldTile t) { for (WorldTile x : tiles) if (sameTile(x, t)) return true; return false; }

    // ------------------------------------------------------------------ adds

    /** Skeleton warriors and putrid zombies: plain conjured melee; persist until killed or phase 4. */
    final class Minion implements Native950BossEncounter {
        final String attack;
        final boolean skeleton;
        Minion(String attack) { this.attack = attack; this.skeleton = "Skeleton warrior".equals(attack); }
        public void attached(Native950BossFight m) {
            m.setRespawn(Native950BossFight.Respawn.NEVER);
            m.setDefences(Native950BossProfiles.defences(Native950BRasial.KEY, m.npc().getId()));
            // the conjure rises (the player's conjure spirits share this BAS and these spawn ids)
            m.animate(skeleton ? SEQ_SKELETON_SPAWN : SEQ_ZOMBIE_SPAWN);
            m.graphic(skeleton ? GFX_SKELETON_SPAWN : GFX_ZOMBIE_SPAWN);
            Player p = target();
            if (p != null) { m.setTarget(p); m.aggress(p); }
        }
        public boolean tick(Native950BossFight m) {
            Player p = m.target();
            if (p == null) { p = m.nearest(m.eligible()); m.setTarget(p); }
            if (p == null || m.now() < m.nextAttackTick() || !m.inMelee(p)) return false;
            m.setNextAttack(A.cooldownTicks(attack));
            m.face(p);
            m.animate(skeleton ? SEQ_SKELETON_ATTACK : SEQ_ZOMBIE_ATTACK);
            m.hit(p, A.attack(attack));
            return false;
        }
        /** The death sequence itself is the profile's deathAnim (35206 / 35251); the skeleton's crumble also has a spotanim. */
        public void died(Native950BossFight m, Player credited) {
            if (skeleton) m.graphic(GFX_SKELETON_DEATH);
        }
    }

    /** Soul obelisk: charges a Residual Soul for Rasial in phases 2 and 3; returns shortly after being destroyed. */
    final class Obelisk implements Native950BossEncounter {
        final WorldTile home;
        long chargedAt;
        Obelisk(WorldTile home) { this.home = home; }
        public boolean allowsBlockedHome() { return true; }
        public void attached(Native950BossFight o) {
            o.setRespawn(Native950BossFight.Respawn.NEVER);
            o.setDefences(Native950BossProfiles.defences(Native950BRasial.KEY, Native950BRasial.OBELISK));
            chargedAt = o.now() + OBELISK_CHARGE;
        }
        public boolean aggressive(Native950BossFight o) { return false; }
        public boolean move(Native950BossFight o) { return true; }
        public boolean tick(Native950BossFight o) {
            if (dead || o.now() < chargedAt) return false;
            chargedAt = o.now() + OBELISK_CHARGE;
            // "they each grant Rasial a stack of Residual Soul"; "During the final phase ... no longer grant"
            if (phase == 2 || phase == 3) souls = Math.min(VOLLEY_SOULS, souls + 1);
            return false;
        }
        public void died(Native950BossFight o, Player credited) {
            obelisks.remove(o.npc());
            if (!dead && phase < 4) battle.after(OBELISK_RETURN, "Soul obelisk returns", b -> { if (!dead && phase < 4) spawnObelisk(home); });
        }
    }

    /** One ghost of the wall: walks one tile per tick along {@link #dir} until blocked, then fades. */
    final class Ghost implements Native950BossEncounter {
        final int[] dir;
        int age;
        boolean fading;
        Ghost(int[] dir) { this.dir = dir; }
        public void attached(Native950BossFight g) {
            g.setRespawn(Native950BossFight.Respawn.NEVER);
            g.setUntargetable(true);
            g.setDefences(Native950BossProfiles.defences(Native950BRasial.KEY, Native950BRasial.GHOST));
            g.animate(SEQ_GHOST_SPAWN);
        }
        public boolean aggressive(Native950BossFight g) { return false; }
        public boolean wantsIdleTicks(Native950BossFight g) { return true; }
        public boolean move(Native950BossFight g) {
            if (fading) return true;
            NPC n = g.npc();
            WorldTile next = new WorldTile(n.getX() + dir[0], n.getY() + dir[1], n.getPlane());
            if (++age > GHOST_LIFETIME || !onFloor(next)) { fade(g); return true; }
            n.addWalkSteps(next.getX(), next.getY(), 1, false);
            return true;
        }
        /** Leaves the wall (no more contact) and vanishes with the profile's deathAnim 24727 and the spotanim 5187. */
        void fade(Native950BossFight g) {
            fading = true;
            ghosts.remove(g.npc());
            g.graphic(GFX_GHOST_FADE);
            battle.kill(g.npc(), true);
        }
        public boolean tick(Native950BossFight g) { return false; }
    }
}

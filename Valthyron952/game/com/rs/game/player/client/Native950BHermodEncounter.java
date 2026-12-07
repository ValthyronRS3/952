package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

/**
 * BOSSES10 hermod: Hermod's fight (wiki "Hermod, the Spirit of War/Strategies" rev 37163991, section Mechanics).
 *
 * <p>"He starts the fight with four basic attacks and then cycles through a smash attack, basic attack, smash attack, three
 * basic attacks, summon, and two basic attacks before repeating." Basic attacks are Necromancy (max 1,750); the smash is
 * Obliterate ("slowly draw back his sword and then smash it down on the player's former location, inflicting up to 2,250 damage
 * in a 3x3 area and disabling any protection or deflect prayers"); the summon brings two armoured phantoms and Hermod "become[s]
 * immune to damage until the phantoms are killed". He "can only be damaged using Necromancy attacks" and "cannot be damaged by
 * Summoning familiars, dreadnips, melee, ranged, or magic attacks". Every number comes from attacks.tsv / profiles.tsv.
 */
final class Native950BHermodEncounter implements Native950BossEncounter {
    static final String KEY = Native950BHermod.KEY;
    private static final Native950BossAttacks A = Native950BossAttacks.load(KEY);
    /** BOSSAUTH citadel: the fight's music track (attacks.tsv const:musicTrack). */
    static final int A_MUSIC = A.constant("musicTrack");
    static final String BASIC = "Necromancy", SMASH = "Obliterate", SUMMON = "Summon", PHANTOM_MELEE = "Phantom melee";
    /** The repeating part of the rotation after the opening basics (Strategies, Mechanics). */
    static final String[] CYCLE = {SMASH, BASIC, SMASH, BASIC, BASIC, BASIC, SUMMON, BASIC, BASIC};
    /**
     * Sequences on Hermod's skeleton 5215 (presentation.tsv; roles inferred, APX-hermod-8, re-derived by the v-hermod visuals
     * pass). Only five of his sequences carry the action marker (sequence opcode 24, which every cache-proven attack of other
     * bosses carries and stand/walk/fidgets do not): basic 20943 (4.0 t cast, no sword sound, released at 1.73-1.90 t),
     * Obliterate 21654 (5.0 t: draw back 0.33 t, smash 2.87 t), summon 21652 (2.0 t, opens with the sound of the player's
     * Conjure animation 35502), death 21650 (the profile's deathAnim) and 21651 (7.0 t, not played: spawn candidate).
     */
    static final int SEQ_BASIC = 20943, SEQ_SMASH = 21654, SEQ_SUMMON = 21652;
    /**
     * Obliterate floor effects (presentation.tsv): the green smoke 7833 on the aimed tile when the wind-up starts (wiki: "The
     * location of the attack is indicated by green smoke on the ground") and the impact 7835 on the tick the smash lands. Both
     * are Hermod's green floor particle carriers (models 132361/132360 on his effect rig 5231); roles inferred.
     */
    static final int SPOT_SMOKE = 7833, SPOT_IMPACT = 7835;
    /** Armoured phantom (Hermod) swing: the two-handed sword family's attack (struct 14930 p2914; render 2692 = its p2955). */
    static final int SEQ_PHANTOM_ATTACK = 37372;
    /** Transcript:Hermod, the Spirit of War - the smash lines (variant 1 is spoken in two parts). */
    static final String[][] SMASH_LINES = {{"Grrr..", "..arrrh!"}, {"Ooorh!"}, {"Pr..arf!"}};

    private final Native950BHermod module;
    private final Native950BossInstances.Session session;
    private Native950BossFight fight;
    private int step;
    private boolean dead;

    Native950BHermodEncounter(Native950BHermod module, Native950BossInstances.Session session) {
        this.module = module; this.session = session;
    }

    // ------------------------------------------------------------------ pure rules (JUnit)

    /** The action of rotation step {@code step} (0-based count of actions Hermod has taken this spawn). */
    static String action(int step) {
        int opening = A.constant("openingBasics");
        if (step < 0) throw new IllegalArgumentException("negative rotation step");
        return step < opening ? BASIC : CYCLE[(step - opening) % CYCLE.length];
    }

    /** "200,000 life points for each player present in the instance when he spawns, up to a maximum of 1,000,000". */
    static int scaledLifePoints(int playersPresent) {
        int perPlayer = A.constant("lifePointsPerPlayer"), maximum = A.constant("maximumLifePoints");
        return (int) Math.min((long) maximum, (long) perPlayer * Math.max(1, playersPresent));
    }

    static Native950NpcCombatProfile scaledProfile(int playersPresent) {
        return Native950BossProfiles.derive(KEY, Native950BHermod.HERMOD, new Native950BossProfiles.Scale().lifePoints(scaledLifePoints(playersPresent)));
    }

    /** Instance spawn speed (Settings.spawnSpeed 0/1/2) -> ticks (wiki "Instance": 72 s / 50 s / 27 s). */
    static int respawnTicks(int spawnSpeed) {
        return A.constant(spawnSpeed == 2 ? "respawnFastest" : spawnSpeed == 1 ? "respawnFast" : "respawnStandard");
    }

    /** Where the two phantoms appear: either side of Hermod's footprint (APX-hermod-3). Source coordinates. */
    static WorldTile[] phantomSources() {
        int offset = A.constant("phantomSpawnOffset"), size = Native950BossProfiles.row(KEY, Native950BHermod.HERMOD).size;
        WorldTile h = Native950BHermod.HOME;
        return new WorldTile[]{new WorldTile(h.getX() - offset, h.getY() + size / 2, h.getPlane()),
            new WorldTile(h.getX() + size - 1 + offset, h.getY() + size / 2, h.getPlane())};
    }

    /** Obliterate with its on-land effect: protection and deflect prayers are turned off (Strategies, Mechanics). */
    static Native950BossAttack obliterate() {
        Native950BossAttack base = A.attack(SMASH);
        return Native950BossAttack.of(base.type()).name(base.name()).range(base.minLifePoints(), base.maxLifePoints())
            .prayer(base.prayer()).accuracy(base.accuracy()).resolveAt(base.resolve()).telegraphTicks(base.telegraphTicks())
            .onLand(l -> { if (l.target() != null) l.target().getPrayer().closeDamageProtectionPrayers(); }).build();
    }

    static void verifyData() {
        for (String name : new String[]{BASIC, SMASH, PHANTOM_MELEE}) A.attack(name);
        for (int s = 0; s < A.constant("openingBasics") + CYCLE.length; s++) action(s);
        obliterate();
        if (scaledLifePoints(A.constant("maximumLifePoints") / A.constant("lifePointsPerPlayer") + 1) != A.constant("maximumLifePoints"))
            throw new IllegalStateException("Hermod life point cap");
    }

    // ------------------------------------------------------------------ encounter

    public void attached(Native950BossFight f) {
        fight = f;
        Native950BossHud.track(f.battle(), f.npc(), 47804);
        Native950BossHud.mode(f.battle(), Math.max(1, f.maxLifePoints() / A.constant("lifePointsPerPlayer")));
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        f.setDefences(defences());
    }

    /** Profile flags plus the Strategies immunities (no zeroed affinities: the infobox values stay in profiles.tsv). */
    static Native950BossDefences defences() {
        Native950BossProfiles.Row r = Native950BossProfiles.row(KEY, Native950BHermod.HERMOD);
        return Native950BossDefences.builder()
            .immune(Native950BossDefences.MELEE, Native950BossDefences.RANGED, Native950BossDefences.MAGIC).immuneToFamiliars(true)
            .stunImmune(r.immuneStun).bindImmune(r.immuneBind).poisonImmune(r.immunePoison).drainImmune(r.immuneDrain)
            .deflectImmune(r.immuneDeflect).build();
    }

    /**
     * BOSSAUTH citadel: "He cannot be damaged by Summoning familiars, dreadnips, melee, ranged, or magic attacks; Immune will
     * appear when hits land" (Strategies rev 37163991) - the zero those styles land as shows the "Immune" hitsplat.
     */
    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (hit.style() >= 0 && hit.style() <= 2 || hit.kind() == Native950BossFight.Kind.FAMILIAR) hit.showImmune();
    }

    public boolean tick(Native950BossFight f) {
        Player t = f.target();
        if (dead || t == null || f.now() < f.nextAttackTick()) return false;
        String action = action(step);
        if (!SUMMON.equals(action) && !f.lineOfSight(t, f.profile().attackRange)) return false;   // the engine closes in
        f.face(t);
        if (BASIC.equals(action)) basic(f, t);
        else if (SMASH.equals(action)) smash(f, t);
        else summon(f);
        step++;
        f.setNextAttack(A.cooldownTicks(BASIC));
        return false;
    }

    private void basic(Native950BossFight f, Player t) {
        f.animate(SEQ_BASIC);
        f.hitLater(t, A.attack(BASIC), A.telegraphTicks(BASIC));
    }

    private void smash(Native950BossFight f, Player t) {
        WorldTile aimed = new WorldTile(t);                                     // "the player's former location"
        f.faceTile(aimed);
        f.animate(SEQ_SMASH);
        String[] line = SMASH_LINES[f.random().between(0, SMASH_LINES.length - 1)];
        say(f, line[0]);
        if (line.length > 1) f.battle().after(A.constant("obliterateLineTicks"), "Hermod smash line", b -> { if (!dead) say(f, line[1]); });
        f.tileGraphic(aimed, SPOT_SMOKE);
        f.areaHit(aimed, A.constant("obliterateRadius"), obliterate(), A.telegraphTicks(SMASH));
        f.battle().after(A.telegraphTicks(SMASH), "Hermod Obliterate impact", b -> { if (!dead) f.tileGraphic(aimed, SPOT_IMPACT); });
    }

    /**
     * BOSSAUTH citadel: Transcript:Hermod (rev 36235842) - "(The following are also shown as regular overhead message:)"
     * {@code {{Colour|#893143|Hermod}}: {{Colour|#9f9|Grrr..}}}: overhead plus the chat line; the wiki has no voice files
     * for these grunts (his sequences' own sound tables carry his voice).
     */
    static void say(Native950BossFight f, String line) { Native950BRasialLines.shout(f, "Hermod", Native950BRasialLines.HERMOD, line); }

    private void summon(Native950BossFight f) {
        f.animate(SEQ_SUMMON);
        if (!Native950BHermod.phantoms(f.battle()).isEmpty()) return;           // the previous pair still stands (APX-hermod-6)
        int n = A.constant("phantomsPerSummon");
        WorldTile[] tiles = phantomSources();
        for (int i = 0; i < n; i++) f.battle().spawn(Native950BHermod.PHANTOM, tiles[i % tiles.length], new Phantom(this));
        f.setInvulnerable(true);
    }

    void phantomDied(NPC dying) {
        if (fight == null || dead) return;
        for (NPC n : Native950BHermod.phantoms(fight.battle())) if (n != dying) return;
        fight.setInvulnerable(false);
    }

    public void died(Native950BossFight f, Player credited) {
        dead = true;
        Native950BossHud.close(f.battle());
        for (NPC n : Native950BHermod.phantoms(f.battle())) f.battle().remove(n);
        f.setInvulnerable(false);
        module.died(session);
    }

    boolean dead() { return dead; }
    int step() { return step; }
    Native950BossFight fight() { return fight; }

    String describe() {
        if (fight == null) return "Hermod not attached";
        return "Hermod " + fight.lifePoints() + "/" + fight.maxLifePoints() + " LP, step " + step + " (next " + action(step) + "), "
            + (fight.invulnerable() ? "immune while phantoms live" : "vulnerable") + (dead ? ", dead" : "");
    }

    /** Armoured phantom (Hermod) 30164: aggressive melee add; Hermod is immune until both are dead. */
    static final class Phantom implements Native950BossEncounter {
        private final Native950BHermodEncounter hermod;
        Phantom(Native950BHermodEncounter hermod) { this.hermod = hermod; }

        public void attached(Native950BossFight a) {
            a.setRespawn(Native950BossFight.Respawn.NEVER);
            a.setDefences(Native950BossProfiles.defences(KEY, Native950BHermod.PHANTOM));
            Player t = hermod.fight == null ? null : hermod.fight.target();
            if (t == null) t = a.nearest(a.eligible());
            if (t != null) a.aggress(t);
        }

        public boolean tick(Native950BossFight a) {
            Player p = a.target();
            if (p == null || a.now() < a.nextAttackTick() || !a.inMelee(p)) return false;
            a.face(p);
            a.animate(SEQ_PHANTOM_ATTACK);
            a.hit(p, A.attack(PHANTOM_MELEE));
            a.setNextAttack(A.cooldownTicks(PHANTOM_MELEE));
            return false;
        }

        public void died(Native950BossFight a, Player credited) { hermod.phantomDied(a.npc()); }
    }

    static List<NPC> livePhantoms(Native950BossBattle b) { return Native950BHermod.phantoms(b); }
}

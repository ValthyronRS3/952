package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * BOSSAUTH gwd1: General Graardor (6260 normal, 17098 hard mode) - wiki "General Graardor" rev 37171419 and
 * "General Graardor/Strategies" rev 37170751; numbers in {@code R/bosses/general-graardor/attacks.tsv}.
 *
 * <p>Normal mode: a melee arm thrust on his primary target and a ranged shockwave that hits every player in the chamber.
 * Hard mode adds the stand-under stomp and the three specials, used only when his target is in reach ("he cannot use
 * his special attacks while chasing after a player"):
 * <ul>
 *   <li><b>Graardor mad!</b> - stationary, 5 punches every 2 ticks into the 2 tiles in front of him toward his main
 *       target; he takes 10 % more damage meanwhile and keeps an attack-stat (accuracy) boost for the rest of the
 *       fight.</li>
 *   <li><b>Graardor protect!</b> - 2 ticks after the shout he takes 12.5 % of each hit and reflects 50 % of its initial
 *       damage to the attacker; bleeds on him are cleared at the shout and the moment they are applied in the stance.</li>
 *   <li><b>Graardor smash!</b> - the fists hit (never miss) the 3x3 in front of him, he takes 25 % more damage and
 *       clears bleeds while they are on the ground; then 7 waves of rocks fall around his main target (the area follows
 *       the target), each rock telegraphed by its falling shadow and hitting the 3x3 where it lands (hard typeless).</li>
 * </ul>
 * He resumes his auto-attacks when the fists come up, while the rocks keep falling ("You should still be watching out
 * for Graardor").
 */
final class Native950BGeneralGraardorEncounter extends Native950BGwdGeneralEncounter {
    static final String[] CRIES = {"Death to our enemies!", "Brargh!", "Break their bones!", "Split their skulls!",
            "We feast on the bones of our enemies tonight!", "CHAAARGE!", "Crush them underfoot!", "All glory to Bandos!",
            "GRRRAAAAAR!", "For the glory of Big High War God!"};
    /** Wiki Bucket sound_id of "File:General Graardor - <line>.ogg", index for index with {@link #CRIES}. */
    static final int[] VOICES = {3219, 3216, 3221, 3229, 3206, 3220, 3224, 3205, 3207, 3228};
    static final int SEQ_MELEE = 17389, SEQ_RANGED = 17391, SEQ_PROTECT = 19844, SEQ_SMASH = 19843;
    static final int PROJ_SHOCKWAVE = 1200, SPOT_ROCK_FALL = 3863, SPOT_ROCK_IMPACT = 3862;
    /** Legacy 910 shockwave geometry (start 41, end 16, delay 41, speed 35). */
    static final Native950BossPresentation.Geometry SHOCKWAVE = new Native950BossPresentation.Geometry(41, 16, 41, 35);
    static final int MAD = 1, PROTECT = 2, SMASH = 3;

    private int special;
    private long began = -1;
    private int faceX, faceY;
    private int madBoosts;
    private Player main;
    private WorldTile mainTile;

    Native950BGeneralGraardorEncounter(Family family) { super(family); }

    String[] cries() { return CRIES; }
    int[] voices() { return VOICES; }
    @Override int special() { return special; }
    int madBoosts() { return madBoosts; }

    /** He attacks his target in melee reach with either style, and with the shockwave from anywhere in the chamber. */
    boolean canAttack(Native950BossFight f, Player p) { return f.eligible().contains(p); }

    @Override boolean busy(Native950BossFight f) {
        if (special == 0) return false;
        long age = f.now() - began;
        return special == MAD ? age <= (long) A.constant("madHits") * A.constant("madInterval")
                : special == PROTECT ? age < A.constant("protectTicks") : age < A.constant("smashFistsDownTicks");
    }

    void attack(Native950BossFight f, Player p) {
        boolean reach = f.inMelee(p);
        String pool = hardMode ? (reach ? "hardInReach" : "hardOutOfReach") : (reach ? "inReach" : "outOfReach");
        String name = A.pick(f.random(), pool);
        Native950BossAttack a = boosted(f, A.attack(name));
        if (name.startsWith("Melee")) {
            f.animate(SEQ_MELEE);
            f.hit(p, a);
        } else {
            f.animate(SEQ_RANGED);
            for (Player q : f.eligible()) f.projectileHit(q, a, PROJ_SHOCKWAVE, SHOCKWAVE);
        }
    }

    /** "Graardor boosts his attack stats (that remains for the rest of the fight)": his rolled accuracy after a Mad. */
    Native950BossAttack boosted(Native950BossFight f, Native950BossAttack a) {
        if (madBoosts == 0 || a.accuracy() != Native950BossAttack.Accuracy.ROLL) return a;
        int base = Native950BossProfiles.accuracy(f.profile(), a.style());
        if (base <= 0) return a;
        int accuracy = (int) Math.round(base * (1.0 + A.constant("madAccuracyBoostPercent") / 100.0));
        return Native950BossAttack.of(a.type()).name(a.name()).range(a.minLifePoints(), a.maxLifePoints()).prayer(a.prayer())
                .accuracy(Native950BossAttack.Accuracy.ROLL).accuracyValue(accuracy).telegraphTicks(a.telegraphTicks()).build();
    }

    @Override boolean special(Native950BossFight f, Player p) {
        if (!hardMode || special != 0 || !f.inMelee(p)) return false;     // never while chasing, never two at once
        if (!f.random().chance(1.0 / A.constant("specialChanceDenominator"))) return false;
        beginSpecial(f, f.random().between(MAD, SMASH));
        return true;
    }

    @Override void beginSpecial(Native950BossFight f, int type) {
        special = type;
        began = f.now();
        main = f.target();
        mainTile = main == null ? new WorldTile(f.npc()) : new WorldTile(main);
        faceX = axis(f.npc().getX(), f.npc().getSize(), mainTile.getX());
        faceY = axis(f.npc().getY(), f.npc().getSize(), mainTile.getY());
        if (faceX == 0 && faceY == 0) faceY = 1;
        f.npc().resetWalkSteps();
        if (main != null) f.face(main);
        if (type == MAD) f.say("Graardor mad!");
        else if (type == PROTECT) { f.say("Graardor protect!"); f.animate(SEQ_PROTECT); f.clearPlayerDots(); }
        else { f.say("Graardor smash!"); f.animate(SEQ_SMASH); f.clearPlayerDots(); }
        int hold = type == MAD ? A.constant("madHits") * A.constant("madInterval") + 1
                : type == PROTECT ? A.constant("protectTicks") : A.constant("smashFistsDownTicks");
        later(f, hold + f.profile().attackSpeed - 1);
    }

    @Override void script(Native950BossFight f) {
        if (special == 0) return;
        long age = f.now() - began;
        if (special == MAD) {
            int interval = A.constant("madInterval"), hits = A.constant("madHits");
            if (age > 0 && age % interval == 0 && age <= (long) hits * interval) {
                f.animate(SEQ_MELEE);
                Native950BossAttack punch = A.attack("Graardor mad!");
                for (Player p : front(f, faceX, faceY, A.constant("madReach"))) f.hit(p, punch);
            }
            if (age >= (long) hits * interval) { madBoosts = 1; special = 0; }
        } else if (special == PROTECT) {
            if (age < A.constant("protectTicks")) f.clearPlayerDots();             // bleeds applied in the stance are cleared at once
            else special = 0;
        } else {
            int fist = A.telegraphTicks("Graardor smash!"), down = A.constant("smashFistsDownTicks");
            if (age == fist) for (Player p : front(f, faceX, faceY, 3)) f.hit(p, A.attack("Graardor smash!"));
            if (age >= fist && age < down) f.clearPlayerDots();
            int first = A.constant("rockFirstWave"), interval = A.constant("rockWaveInterval"), waves = A.constant("rockWaves");
            if (age >= first && (age - first) % interval == 0 && (age - first) / interval < waves) rocks(f);
            if (age >= first + (long) (waves - 1) * interval) special = 0;
        }
    }

    /** One wave: rocks within the 9x11 around the main target's CURRENT tile, each with its falling shadow, landing 2 ticks later on a 3x3. */
    private void rocks(Native950BossFight f) {
        if (main != null && f.eligible().contains(main)) mainTile = new WorldTile(main);
        if (mainTile == null) return;
        int players = Math.max(1, f.eligible().size());
        int count = A.constant("rocksPerWave") + A.constant("rocksPerExtraPlayer") * (players - 1);
        int halfW = A.constant("rockAreaWidth") / 2, halfH = A.constant("rockAreaHeight") / 2, radius = A.constant("rockRadius");
        int fall = A.telegraphTicks("Falling rock");
        Native950BossAttack rock = A.attack("Falling rock");
        for (int i = 0; i < count; i++) {
            WorldTile tile = mainTile.transform(f.random().between(-halfW, halfW), f.random().between(-halfH, halfH), 0);
            if (!family.battle.arena().contains(tile) || !Native950BossAreas.floorFree(tile, 1)) continue;
            f.tileGraphic(tile, SPOT_ROCK_FALL);
            List<WorldTile> area = new ArrayList<WorldTile>();
            for (int x = -radius; x <= radius; x++) for (int y = -radius; y <= radius; y++) area.add(tile.transform(x, y, 0));
            f.tileHit(area, rock, fall);
            final WorldTile landing = tile;
            family.battle.after(fall, "graardor rock impact", b -> Native950BossPresentation.tileGraphic(landing, SPOT_ROCK_IMPACT));
        }
    }

    @Override public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (special == 0 || !hardMode) return;
        long age = f.now() - began;
        if (special == MAD) hit.setLifePoints(hit.lifePoints() * A.constant("madDamageTakenPercent") / 100.0);
        else if (special == PROTECT && age >= A.constant("protectDelay") && age < A.constant("protectTicks")) {
            final double original = hit.lifePoints();
            hit.setLifePoints(original * A.constant("protectTakenPermille") / 1000.0);
            if (hit.source() != null && original > 0) {
                final double reflected = original * A.constant("protectReflectPercent") / 100.0;
                f.hit(hit.source(), Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Graardor protect! reflection")
                        .lifePoints((l, r) -> reflected).hardness(Native950BossAttack.Hardness.HARD).oversized().build());
            }
        } else if (special == SMASH && age >= A.telegraphTicks("Graardor smash!") && age < A.constant("smashFistsDownTicks"))
            hit.setLifePoints(hit.lifePoints() * A.constant("smashDamageTakenPercent") / 100.0);
    }

    @Override void clearState(Native950BossFight f) {
        special = 0; began = -1; madBoosts = 0; main = null; mainTile = null;
    }
}

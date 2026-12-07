package com.rs.game.player.client;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * r6 combatmath: the life-point resolution of native combat and the RS3 NPC hit chance, as pure
 * arithmetic against the RS3 wiki. Every distribution below is at least 10,000 seeded rolls.
 */
public class Native950CombatUnitsTest {
    private static final int ROLLS = 20000;

    /** floor(LP/10) plus one with probability equal to the remainder: the mean is LP/10 exactly. */
    @Test public void probabilisticRoundingHasAnExactExpectedValue() {
        Random random = new Random(950L);
        for (double lp : new double[] {0.9, 1.0, 3.2, 8.0, 17.3, 55.5, 99.99, 786.5}) {
            long sum = 0;
            for (int i = 0; i < ROLLS; i++) sum += Native950CombatUnits.engine(lp, random.nextDouble());
            double mean = sum / (double) ROLLS;
            // Bernoulli variance <= 1/4, so 5 sigma of the mean is 5 x 0.5 / sqrt(20000) = 0.018.
            assertEquals("mean engine HP for " + lp + " LP", lp / 10.0, mean, 0.018);
            int low = (int) Math.floor(lp / 10.0);
            for (int i = 0; i < 200; i++) {
                int e = Native950CombatUnits.engine(lp, random.nextDouble());
                assertTrue(lp + " LP rounds only to its two neighbours: " + e, e == low || e == low + 1);
            }
        }
        assertEquals("1.0 is the old floor", 0, Native950CombatUnits.engine(9.99, 1.0));
        assertEquals(1, Native950CombatUnits.engine(9.99, 0.0));
        assertEquals(0, Native950CombatUnits.engine(-5, 0.0));
        assertEquals(0, Native950CombatUnits.engine(Double.NaN, 0.0));
    }

    /** Bare hands at Strength 1 (AD 3, Ability damage) against a Man (hit chance 0.279): about one swing in ten shows 10 LP. */
    @Test public void unarmedStrengthOneLandsTenLifePointsAboutOneSwingInTen() {
        Random random = new Random(7873L);
        double ad = Native950OffensiveAbilities.baseDamage(1, 0, 0, false, 0);
        assertEquals("floor(2.5 f(1)) + floor(9.6 x 0) = 3 (Ability damage, Melee)", 3.0, ad, 1e-9);
        int tens = 0; long lpSum = 0;
        for (int i = 0; i < ROLLS; i++) {
            double lp = Native950OffensiveAbilities.hitLifePoints(ad, 0.279, random.nextDouble(), random.nextDouble(), 0.10, 1, 110, 130, 1, 1);
            int engine = Native950CombatUnits.engine(lp, random.nextDouble());
            assertTrue("an unarmed Strength-1 punch is 0 or 10 LP", engine == 0 || engine == 1);
            tens += engine;
        }
        double rate = tens / (double) ROLLS;
        // E[LP] = 3 x 1.2 x 0.279 x (1 + 10% x 10% crit) = 1.0145 LP -> 10.1% of swings show 10 LP.
        assertEquals(0.10145, rate, 0.0107);
    }

    /** Bronze 2h, Strength 1 (AD_2h = 3 + 1 + 14 = 18) against a Man: every swing 16-21 LP before rounding. */
    @Test public void bronzeTwoHandStrengthOneBasicAttackDistribution() {
        double ad = Native950OffensiveAbilities.baseDamage(1, 5, 0, true, 0);
        assertEquals("AD_2h = floor(2.5 f(1)) + floor(1.25 f(1)) + floor(14.4 min(5,1)) = 3 + 1 + 14", 18.0, ad, 1e-9);
        Random random = new Random(1307L);
        double h = 0.802, min = Double.MAX_VALUE, max = 0, sum = 0;
        int[] counts = new int[4];
        for (int i = 0; i < ROLLS; i++) {
            double lp = Native950OffensiveAbilities.hitLifePoints(ad, h, random.nextDouble(), random.nextDouble(), 0.10, 1, 110, 130, 1, 1);
            min = Math.min(min, lp); max = Math.max(max, lp); sum += lp;
            counts[Native950CombatUnits.engine(lp, random.nextDouble())]++;
        }
        assertTrue("110% floor: " + min, min >= 18 * 1.10 * h - 1e-9);
        assertTrue("130% x the level-1 critical (+10%) ceiling: " + max, max <= 18 * 1.30 * h * 1.10 + 1e-9);
        // Uniform window mean 120%, 10% of swings x1.10 (Critical strike, level 1: 10%).
        assertEquals(18 * 1.20 * h * 1.01, sum / ROLLS, 0.05);
        assertEquals("a Strength-1 bronze 2h swing is never under 10 LP", 0, counts[0]);
        assertTrue("and shows 10 or 20 LP, occasionally 30 on a critical: " + java.util.Arrays.toString(counts),
                counts[1] > 0 && counts[2] > counts[1]);
    }

    /** A creature's hit rolled in LP (0..max, uniform) and rounded: the mean is max/2 LP, exactly. */
    @Test public void npcHitsAreRolledInLifePoints() {
        Random random = new Random(100L);
        int maxLp = 100; long sum = 0; int[] counts = new int[11];
        for (int i = 0; i < ROLLS; i++) {
            int lp = random.nextInt(maxLp + 1);
            int engine = Native950CombatUnits.engine(lp, random.nextDouble());
            counts[engine]++; sum += engine;
        }
        assertEquals(5.0, sum / (double) ROLLS, 0.05);
        for (int e = 0; e <= 10; e++) assertTrue("every 10-LP step occurs: " + e, counts[e] > 0);
        // P(100 LP shown) = (0.1 + 0.2 + ... + 1.0) / 101 = 5.5 / 101 = 5.45%, not the old 50%.
        assertEquals(5.5 / 101, counts[10] / (double) ROLLS, 0.006);
    }

    @Test public void npcMaxHitLifePointsPreservesAuthoredResolution() {
        assertEquals("exact row: engine HP x 10", 40, Native950CombatUnits.npcMaxHitLifePoints(profile(4, true)));
        assertEquals("legacy Man 7873, authored 10: 100 LP", 100, Native950CombatUnits.npcMaxHitLifePoints(profile(10, false)));
        assertEquals("legacy 15 retains its remainder", 150, Native950CombatUnits.npcMaxHitLifePoints(profile(15, false)));
        assertEquals("legacy under 10 is no longer suppressed", 80, Native950CombatUnits.npcMaxHitLifePoints(profile(8, false)));
        assertEquals(0, Native950CombatUnits.npcMaxHitLifePoints(null));
    }

    /** Affinity, Player affinity and style bonus: the armour-weighted class affinities, 60 with nothing worn. */
    @Test public void playerAffinityIsTheArmourWeightedAverage() {
        double[] none = {0, 0, 0, 0};
        for (int style = 0; style <= 2; style++)
            assertEquals(60.0, Native950CombatUnits.playerAffinity(none, style), 1e-9);
        double[] melee = {100, 0, 0, 0};
        assertEquals(60.0, Native950CombatUnits.playerAffinity(melee, Native950CombatStyles.MELEE), 1e-9);
        assertEquals(50.0, Native950CombatUnits.playerAffinity(melee, Native950CombatStyles.RANGED), 1e-9);
        assertEquals(70.0, Native950CombatUnits.playerAffinity(melee, Native950CombatStyles.MAGIC), 1e-9);
        double[] ranged = {0, 100, 0, 0};
        assertEquals(70.0, Native950CombatUnits.playerAffinity(ranged, Native950CombatStyles.MELEE), 1e-9);
        assertEquals(60.0, Native950CombatUnits.playerAffinity(ranged, Native950CombatStyles.RANGED), 1e-9);
        assertEquals(50.0, Native950CombatUnits.playerAffinity(ranged, Native950CombatStyles.MAGIC), 1e-9);
        double[] magic = {0, 0, 100, 0};
        assertEquals(50.0, Native950CombatUnits.playerAffinity(magic, Native950CombatStyles.MELEE), 1e-9);
        assertEquals(70.0, Native950CombatUnits.playerAffinity(magic, Native950CombatStyles.RANGED), 1e-9);
        assertEquals(60.0, Native950CombatUnits.playerAffinity(magic, Native950CombatStyles.MAGIC), 1e-9);
        // A bronze helm (30) with a leather body (34.5) against melee: (60 x 30 + 70 x 34.5) / 64.5.
        double[] mixed = {30, 34.5, 0, 0};
        assertEquals((60 * 30 + 70 * 34.5) / 64.5, Native950CombatUnits.playerAffinity(mixed, Native950CombatStyles.MELEE), 1e-9);
        assertEquals(60.0, Native950CombatUnits.playerAffinity(new double[] {0, 0, 0, 50}, Native950CombatStyles.RANGED), 1e-9);
    }

    /** Hit chance: H = Aff x a / (armour + f(Defence)), capped at 100 %. */
    @Test public void npcHitChanceFollowsTheWikiFormula() {
        // Man 7873 (accuracy 120) against Defence 1 and no armour: 60 x 120 / 44 = 164% -> 100%.
        assertEquals(1.0, Native950CombatUnits.hitChance(60, 120, Native950MeleeFormulas.armourRating(0, 1)), 1e-9);
        // The same Man against Defence 40 and a bronze full helm, platebody and platelegs (30 + 34.5 + 33).
        int d = Native950MeleeFormulas.armourRating(97.5, 40);
        assertEquals(97 + Native950MeleeFormulas.levelBonus(40), d);
        assertEquals(60.0 * 120 / (100.0 * d), Native950CombatUnits.hitChance(60, 120, d), 1e-12);
        assertEquals(0.0, Native950CombatUnits.hitChance(60, 0, d), 0.0);
        assertEquals(1.0, Native950CombatUnits.hitChance(60, 5, 0), 0.0);
    }

    @Test public void monsterAccuracyFallbackIsTwoAndAHalfTimesTheLevelBonus() {
        // Cache param 29 for Man 7873 (Attack 2) is 120 and for Guard 5920 (Attack 18) 292 (R6CmParamProbe);
        // the fallback reproduces both.
        assertEquals(120, Math.round(2.5 * Native950CombatUnits.levelBonusExact(2)));
        assertEquals(292, Math.round(2.5 * Native950CombatUnits.levelBonusExact(18)));
    }

    /** The accuracy parameter per damage type (R6CmParamProbe against the wiki infoboxes). */
    @Test public void accuracyParamsFollowTheDamageType() {
        assertEquals(29, Native950CombatUnits.accuracyParam(Native950CombatStyles.MELEE));
        assertEquals(4, Native950CombatUnits.accuracyParam(Native950CombatStyles.RANGED));
        assertEquals(3, Native950CombatUnits.accuracyParam(Native950CombatStyles.MAGIC));
    }

    private static Native950NpcCombatProfile profile(int maxHit, boolean exact) {
        return new Native950NpcCombatProfile(7873, 1, 2, 10, 2, 2, maxHit, 4, 3, 30, -1, -1, -1, 12, 12,
                "Man", true, true, true, 0, 120, 120, 1, -1, null, Native950CombatStyles.MELEE, 1, false, exact);
    }
}

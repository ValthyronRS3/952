package com.rs.game.player.client;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure melee arithmetic against the RuneScape Wiki's own worked examples and the 950 cache
 * figures quoted in reports/melee-audit.md. No cache, no world and no player is required.
 */
public class Native950MeleeFormulasTest {
    private static final int MAIN = Native950MeleeFormulas.MAIN_HAND,
            OFF = Native950MeleeFormulas.OFF_HAND, TWO = Native950MeleeFormulas.TWO_HAND;
    private static final int STAB = Native950MeleeFormulas.STAB, SLASH = Native950MeleeFormulas.SLASH,
            CRUSH = Native950MeleeFormulas.CRUSH;
    private static final int MELEE = Native950MeleeFormulas.CLASS_MELEE,
            RANGED = Native950MeleeFormulas.CLASS_RANGED, MAGIC = Native950MeleeFormulas.CLASS_MAGIC;

    /** Hit chance, Level bonus: f(x) = x^3/1250 + 4x + 40 rounded down; f(99) = 1212, f(120) = 1902. */
    @Test public void levelBonusMatchesTheWikiTable() {
        assertEquals(44, Native950MeleeFormulas.levelBonus(1));
        assertEquals(80, Native950MeleeFormulas.levelBonus(10));
        assertEquals(126, Native950MeleeFormulas.levelBonus(20));
        assertEquals(340, Native950MeleeFormulas.levelBonus(50));
        assertEquals(594, Native950MeleeFormulas.levelBonus(70));
        assertEquals(1212, Native950MeleeFormulas.levelBonus(99));
        assertEquals(1902, Native950MeleeFormulas.levelBonus(120));
        assertEquals(40, Native950MeleeFormulas.levelBonus(0));
    }

    /** Equipment tier, Weapon accuracy: every value equals the 950 cache's item param 3267. */
    @Test public void weaponAccuracyReproducesEveryCachedMetalTier() {
        assertEquals(150, Native950MeleeFormulas.weaponAccuracyForTier(5));    // bronze
        assertEquals(202, Native950MeleeFormulas.weaponAccuracyForTier(10));   // iron
        assertEquals(316, Native950MeleeFormulas.weaponAccuracyForTier(20));   // steel
        assertEquals(381, Native950MeleeFormulas.weaponAccuracyForTier(25));   // black/white
        assertEquals(454, Native950MeleeFormulas.weaponAccuracyForTier(30));   // mithril
        assertEquals(628, Native950MeleeFormulas.weaponAccuracyForTier(40));   // adamant
        assertEquals(850, Native950MeleeFormulas.weaponAccuracyForTier(50));   // rune
        assertEquals(1132, Native950MeleeFormulas.weaponAccuracyForTier(60));  // dragon
        assertEquals(1486, Native950MeleeFormulas.weaponAccuracyForTier(70));  // necronium/whip
        assertEquals(1694, Native950MeleeFormulas.weaponAccuracyForTier(75));  // bane/godswords
        assertEquals(1924, Native950MeleeFormulas.weaponAccuracyForTier(80));  // elder rune/chaotic
        assertEquals(2178, Native950MeleeFormulas.weaponAccuracyForTier(85));
        assertEquals(2458, Native950MeleeFormulas.weaponAccuracyForTier(90));  // drygore/noxious
        assertEquals(2577, Native950MeleeFormulas.weaponAccuracyForTier(92));
        assertEquals(3031, Native950MeleeFormulas.weaponAccuracyForTier(99));  // primal
        assertEquals(3100, Native950MeleeFormulas.weaponAccuracyForTier(100)); // masterwork
    }

    /** Hit chance: the abyssal demon's rating is 1,608 armour + f(70) = 2,202. */
    @Test public void armourRatingAddsTheDefenceLevelBonus() {
        assertEquals(2202, Native950MeleeFormulas.armourRating(1608, 70));
        assertEquals(154, Native950MeleeFormulas.armourRating(110, 1));   // chicken
        assertEquals(192, Native950MeleeFormulas.armourRating(120, 8));   // goblin (level 2)
        assertEquals(230, Native950MeleeFormulas.armourRating(150, 10));  // giant rat (level 7)
    }

    /** Hit chance, Accuracy: f(99) + 2.5 f(92) = 3,789 is the wiki's own worked example. */
    @Test public void accuracyAddsTheLevelAndWeaponBonusesAndSubtractsTheHybridPenalty() {
        assertEquals(3789, Native950MeleeFormulas.accuracy(99, 2577, 0));
        assertEquals(1212, Native950MeleeFormulas.accuracy(99, 0, 0));        // unarmed at 99 Attack
        assertEquals(1190, Native950MeleeFormulas.accuracy(50, 850, 0));      // rune scimitar at 50
        assertEquals(194, Native950MeleeFormulas.accuracy(1, 150, 0));        // bronze at 1
        // Leather body (ranged class, armour 8.4) costs 1.5 x 8.4 = 12.6 accuracy.
        assertEquals(1177, Native950MeleeFormulas.accuracy(50, 850, 12.6));
        assertEquals(0, Native950MeleeFormulas.accuracy(1, 0, 10000));
    }

    /**
     * Affinity, Monster affinity. The abyssal demon is a melee creature weak to slash and its
     * wiki infobox reads aff_weakness 90, aff_melee 60, aff_ranged 50, aff_magic 70 - which is
     * exactly the role order of cache params 2849..2852.
     */
    @Test public void affinityFollowsTheWeaknessThenTheCombatTriangle() {
        int[] defaults = {-1, -1, -1, -1};
        assertEquals(90, Native950MeleeFormulas.affinity(SLASH, MELEE, MELEE, SLASH, defaults));
        assertEquals(60, Native950MeleeFormulas.affinity(SLASH, MELEE, MELEE, STAB, defaults));
        assertEquals(60, Native950MeleeFormulas.affinity(SLASH, MELEE, MELEE, CRUSH, defaults));
        assertEquals(70, Native950MeleeFormulas.affinity(SLASH, MELEE, MAGIC, -1, defaults));
        assertEquals(50, Native950MeleeFormulas.affinity(SLASH, MELEE, RANGED, -1, defaults));
        // Melee against a ranged creature is the "weak class" case; against a mage, "strong class".
        assertEquals(70, Native950MeleeFormulas.affinity(CRUSH, RANGED, MELEE, STAB, defaults));
        assertEquals(50, Native950MeleeFormulas.affinity(8, MAGIC, MELEE, STAB, defaults));
        assertEquals(90, Native950MeleeFormulas.affinity(CRUSH, RANGED, MELEE, CRUSH, defaults));
        // A creature with an elemental weakness gives melee the neutral value (chicken: fire).
        assertEquals(60, Native950MeleeFormulas.affinity(4, MELEE, MELEE, SLASH, new int[]{90, 70, 60, 50}));
        // Custom sets are honoured slot for slot (TzHaar-Xil 2605 stores 90/10/75/40).
        assertEquals(75, Native950MeleeFormulas.affinity(SLASH, MELEE, MELEE, STAB, new int[]{90, 10, 75, 40}));
        assertEquals(90, Native950MeleeFormulas.affinity(SLASH, MELEE, MELEE, SLASH, new int[]{90, 10, 75, 40}));
    }

    @Test public void hitChanceIsAffinityTimesAccuracyOverArmourCappedAtOneHundredPercent() {
        assertEquals(0.7558441558D, Native950MeleeFormulas.hitChance(60, 194, 154), 1e-9);
        assertEquals(1.0D, Native950MeleeFormulas.hitChance(90, 2905, 2202), 1e-9);
        assertEquals(0.5060869565D, Native950MeleeFormulas.hitChance(60, 194, 230), 1e-9);
        assertEquals(0.0D, Native950MeleeFormulas.hitChance(0, 194, 154), 0);
    }

    /** Below one percent every attack misses; between one and a hundred the damage is scaled. */
    @Test public void damagePotentialMissesBelowOnePercent() {
        assertEquals(0.0D, Native950MeleeFormulas.damagePotential(0.009D), 0);
        assertEquals(0.01D, Native950MeleeFormulas.damagePotential(0.01D), 0);
        assertEquals(0.5D, Native950MeleeFormulas.damagePotential(0.5D), 0);
        assertEquals(1.0D, Native950MeleeFormulas.damagePotential(1.4D), 0);
    }

    /** Combat Stats, Damage: weapon + skill bonus + scaled strength bonus, per hand and speed. */
    @Test public void loadoutDamageMatchesTheCachedWeaponFigures() {
        // Rune scimitar 45528: param 641 = 4800 -> 480.0 life points, fastest main hand.
        assertEquals(605.0D, Native950MeleeFormulas.loadoutDamage(4800, MAIN, 4, 50, 0), 1e-9);
        // Rune 2h sword 45538: 11175 -> 1117.5, average speed two-hand skill bonus 5.625L.
        assertEquals(1398.75D, Native950MeleeFormulas.loadoutDamage(11175, TWO, 6, 50, 0), 1e-9);
        // Rune off hand scimitar 45529 stores the main-hand 4800; the client halves it to 240.0.
        assertEquals(302.5D, Native950MeleeFormulas.loadoutDamage(4800, OFF, 4, 50, 0), 1e-9);
        // Rune defender 8850 stores 2400 -> 120.0 off hand.
        assertEquals(182.5D, Native950MeleeFormulas.loadoutDamage(2400, OFF, 4, 50, 0), 1e-9);
        // Bronze longsword 1291: 613 -> 61.3, fast speed main-hand skill bonus 3.125L.
        assertEquals(64.425D, Native950MeleeFormulas.loadoutDamage(613, MAIN, 5, 1, 0), 1e-9);
        // Unarmed: no weapon damage, 2.5L only.
        assertEquals(247.5D, Native950MeleeFormulas.loadoutDamage(0, MAIN, 4, 99, 0), 1e-9);
    }

    @Test public void strengthBonusIsScaledByHandednessAndSpeed() {
        assertEquals(26.2D, Native950MeleeFormulas.strengthBonusScaled(26.2D, MAIN, 4), 1e-9);
        assertEquals(31.44D, Native950MeleeFormulas.strengthBonusScaled(26.2D, MAIN, 5), 1e-9);
        assertEquals(39.3D, Native950MeleeFormulas.strengthBonusScaled(26.2D, MAIN, 6), 1e-9);
        assertEquals(15.72D, Native950MeleeFormulas.strengthBonusScaled(26.2D, OFF, 5), 1e-9);
        assertEquals(58.95D, Native950MeleeFormulas.strengthBonusScaled(26.2D, TWO, 6), 1e-9);
        assertEquals(0, Native950MeleeFormulas.speedClass(4));
        assertEquals(1, Native950MeleeFormulas.speedClass(5));
        assertEquals(2, Native950MeleeFormulas.speedClass(6));
    }

    /**
     * r6 combatmath: replaces the Legacy (230 %, 33 % floor) and EoC (20 %-100 %) auto-attack window
     * tests. Both windows left the game on 2 March 2026 ("auto-attacks were removed from the game and
     * replaced by basic attacks", Auto-attack; Classic Modes: "The unique damage bonus and damage range
     * of legacy combat mode was removed"). The swing is the basic attack: Attack 110 %-130 % and
     * Ranged/Magic 90 %-110 % of ability damage (Attack (ability), Ranged (ability), Magic (ability)).
     */
    @Test public void basicAttackWindowsFollowTheirWikiPages() {
        assertEquals(110, Native950BasicAttack.minPercent(Native950CombatStyles.MELEE));
        assertEquals(130, Native950BasicAttack.maxPercent(Native950CombatStyles.MELEE));
        assertEquals(90, Native950BasicAttack.minPercent(Native950CombatStyles.RANGED));
        assertEquals(110, Native950BasicAttack.maxPercent(Native950CombatStyles.RANGED));
        assertEquals(90, Native950BasicAttack.minPercent(Native950CombatStyles.MAGIC));
        assertEquals(110, Native950BasicAttack.maxPercent(Native950CombatStyles.MAGIC));
        assertEquals("fixed 1.8 second global cooldown", 3, Native950BasicAttack.TICKS);
    }

    /** The window x damage potential in life points, then the engine rounding (1.0 = the old floor). */
    @Test public void basicAttackScalesByDamagePotentialAndRoundsToEngineHp() {
        // 605 AD: 130 % = 786.5 LP, 110 % = 665.5 LP; at 50 % hit chance half of each.
        assertEquals(786.5D, Native950OffensiveAbilities.hitLifePoints(605, 1.0, 1.0, 1.0, 0.1, 50, 110, 130, 1, 1), 1e-9);
        assertEquals(665.5D, Native950OffensiveAbilities.hitLifePoints(605, 1.0, 0.0, 1.0, 0.1, 50, 110, 130, 1, 1), 1e-9);
        assertEquals(393.25D, Native950OffensiveAbilities.hitLifePoints(605, 0.5, 1.0, 1.0, 0.1, 50, 110, 130, 1, 1), 1e-9);
        assertEquals(78, Native950CombatUnits.engine(786.5D, 1.0));
        assertEquals(79, Native950CombatUnits.engine(786.5D, 0.64));
        assertEquals("under one percent hit chance always misses",
                0.0D, Native950OffensiveAbilities.hitLifePoints(605, 0.009, 1.0, 1.0, 0.1, 50, 110, 130, 1, 1), 1e-9);
        assertEquals(0, Native950CombatUnits.engine(0.0D, 0.0));
    }

    /**
     * Experience, Combat experience: 50 experience per 1,000 life points by damage share, and
     * Constitution, Training: experience x 0.33 truncated to a tenth.
     */
    @Test public void killExperienceIsFiftyPerThousandLifePointsByDamageShare() {
        assertEquals(25.0D, Native950MeleeFormulas.killExperience(50, 50), 1e-9);      // goblin, 500 LP
        assertEquals(10.0D, Native950MeleeFormulas.killExperience(50, 20), 1e-9);
        assertEquals(25.0D, Native950MeleeFormulas.killExperience(50, 500), 1e-9);     // never over one kill
        assertEquals(12.5D, Native950MeleeFormulas.killExperience(25, 25), 1e-9);      // chicken, 250 LP
        assertEquals(425.0D, Native950MeleeFormulas.killExperience(850, 850), 1e-9);   // abyssal demon
        assertEquals(225.0D, Native950MeleeFormulas.killExperience(450, 450), 1e-9);   // hill giant
        assertEquals(0.0D, Native950MeleeFormulas.killExperience(50, 0), 0);
        assertEquals(0.0D, Native950MeleeFormulas.killExperience(0, 10), 0);
    }

    @Test public void constitutionTakesAThirdTruncatedToATenth() {
        assertEquals(8.2D, Native950MeleeFormulas.constitutionExperience(25.0D), 1e-9);
        assertEquals(140.2D, Native950MeleeFormulas.constitutionExperience(425.0D), 1e-9);
        assertEquals(4.1D, Native950MeleeFormulas.constitutionExperience(12.5D), 1e-9);
        assertEquals(74.2D, Native950MeleeFormulas.constitutionExperience(225.0D), 1e-9);
        assertEquals(0.0D, Native950MeleeFormulas.constitutionExperience(0.0D), 0);
        // A quarter of the grand total, to within the truncation.
        double pool = 425.0D, constitution = Native950MeleeFormulas.constitutionExperience(pool);
        assertEquals(0.25D, constitution / (pool + constitution), 3e-3);
    }

    @Test public void theSkillPoolIsSplitEquallyAmongTheSelectedSkills() {
        assertEquals(25.0D / 3, Native950MeleeFormulas.experiencePerSelectedSkill(25.0D, 3), 1e-9);
        assertEquals(25.0D, Native950MeleeFormulas.experiencePerSelectedSkill(25.0D, 1), 1e-9);
        assertEquals(0.0D, Native950MeleeFormulas.experiencePerSelectedSkill(25.0D, 0), 0);
    }

    /** Equipment tier, Armour life points bonus: 10t head, 15t body/legs, 5t hands/feet, 35(t-69) shields. */
    @Test public void tankArmourLifePointsFollowTheSlotFormula() {
        assertEquals(500, Native950MeleeFormulas.tankLifePoints(0, 50));   // rune full helm
        assertEquals(50, Native950MeleeFormulas.tankLifePoints(0, 5));     // bronze full helm
        assertEquals(250, Native950MeleeFormulas.tankLifePoints(0, 25));   // black full helm
        assertEquals(750, Native950MeleeFormulas.tankLifePoints(4, 50));
        assertEquals(750, Native950MeleeFormulas.tankLifePoints(7, 50));
        assertEquals(250, Native950MeleeFormulas.tankLifePoints(9, 50));   // rune gauntlets
        assertEquals(250, Native950MeleeFormulas.tankLifePoints(10, 50));  // rune armoured boots
        assertEquals(0, Native950MeleeFormulas.tankLifePoints(5, 50));     // rune kiteshield: t < 70
        assertEquals(35, Native950MeleeFormulas.tankLifePoints(5, 70));    // necronium kiteshield
        assertEquals(1050, Native950MeleeFormulas.tankLifePoints(5, 99));  // primal kiteshield
        assertEquals(0, Native950MeleeFormulas.tankLifePoints(1, 50));     // capes carry none
    }

    @Test public void tiersInvertCleanlyFromTheCachedAccuracyAndArmourValues() {
        assertEquals(50, Native950MeleeFormulas.tierFromAccuracy(850));
        assertEquals(75, Native950MeleeFormulas.tierFromAccuracy(1694));
        assertEquals(80, Native950MeleeFormulas.tierFromAccuracy(1924));
        assertEquals(99, Native950MeleeFormulas.tierFromAccuracy(3031));
        assertEquals(100, Native950MeleeFormulas.tierFromAccuracy(3100));
        assertEquals(-1, Native950MeleeFormulas.tierFromAccuracy(851));
        assertEquals(50, Native950MeleeFormulas.tierFromArmour(0, 1700));  // rune full helm
        assertEquals(50, Native950MeleeFormulas.tierFromArmour(4, 1955));  // rune platebody
        assertEquals(50, Native950MeleeFormulas.tierFromArmour(7, 1870));  // rune platelegs
        assertEquals(50, Native950MeleeFormulas.tierFromArmour(5, 1700));  // rune kiteshield
        assertEquals(50, Native950MeleeFormulas.tierFromArmour(9, 425));   // rune gauntlets
        assertEquals(25, Native950MeleeFormulas.tierFromArmour(0, 762));   // black full helm
        assertEquals(5, Native950MeleeFormulas.tierFromArmour(0, 300));    // bronze full helm
        assertEquals(-1, Native950MeleeFormulas.tierFromArmour(1, 300));   // capes are not tiered
    }

    /**
     * Settings, Combat XP: any non-empty selection is legal, an empty one is not. Bits 4 and 5
     * carry the Ranged/Defence selection, which is validated the same way (reports/ranged.md).
     */
    @Test public void combatSettingsKeepAtLeastOneSelectedSkill() {
        int ranged = Native950CombatSettings.RANGED_XP | Native950CombatSettings.RANGED_DEFENCE_XP;
        assertEquals(15 | ranged, Native950CombatSettings.validate(15 | ranged));
        assertEquals(7 | ranged, Native950CombatSettings.validate(0));
        assertEquals(15 | ranged, Native950CombatSettings.validate(8));
        assertEquals(2 | ranged, Native950CombatSettings.validate(2));
        assertEquals("unknown bits are dropped", 10 | ranged, Native950CombatSettings.validate(0xFA & ~ranged));
        assertEquals("a lone Ranged entry is kept", 2 | Native950CombatSettings.RANGED_XP,
                Native950CombatSettings.validate(2 | Native950CombatSettings.RANGED_XP));
    }

    /** The version-5 block is one byte appended after the version-4 toolbelt block. */
    @Test public void savedCombatSettingsSurviveAnEncodeDecodeRoundTrip() throws Exception {
        for (int bits : new int[]{15, 7, 2, 9, 4, 1}) {
            Native950SkillProgress saved = progress(bits);
            byte[] encoded = saved.encode();
            Native950SkillProgress restored = Native950SkillProgress.decode(
                    new DataInputStream(new ByteArrayInputStream(encoded)));
            assertEquals(Native950CombatSettings.validate(bits), restored.combatSettings);
            assertArrayEquals(encoded, restored.encode());
        }
    }

    /** Versions 1-4 carry no byte, so an older save keeps all three skills and auto-retaliate. */
    @Test public void olderSavesDefaultToTheRetailSelection() throws Exception {
        byte[] version5 = progress(15).encode();
        byte[] version4 = new byte[version5.length - 1];
        System.arraycopy(version5, 0, version4, 0, version4.length);
        version4[3] = 4;
        Native950SkillProgress restored = Native950SkillProgress.decode(
                new DataInputStream(new ByteArrayInputStream(version4)));
        assertEquals(Native950CombatSettings.DEFAULT, restored.combatSettings);
    }

    private static Native950SkillProgress progress(int combatSettings) {
        return new Native950SkillProgress(new int[128], new int[64],
                Collections.<Native950Farming.Plot>emptyList(), 0, 0, false, new int[2], 0,
                new boolean[12], new int[2], new int[0],
                0, combatSettings, new int[0],
                Native950RunecraftingPouches.defaults(), new int[2],
                Native950RunecraftingCombination.NECKLACE_CHARGES, Native950RunecraftingHood.DEFAULT_UNLOCKS,
                new int[0], new int[0], new int[]{0}, new int[0]);
    }
}

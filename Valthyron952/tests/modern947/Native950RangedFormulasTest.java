package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure Ranged arithmetic: the ammunition damage cap, loadout damage, the chinchompa explosion,
 * the break chance, the dual-wield range and the ammunition recovery policy. No cache and no
 * engine, so every number here is checked against the RuneScape Wiki by hand.
 */
public class Native950RangedFormulasTest {

    /**
     * "If a tier 50 bow is used with tier 60 arrows, the damage added by the arrows will be tier 50"
     * (Weapon/Ranged weapons, Arrows). Cache param 643 stores 96 x tier, so the cap is arithmetic.
     */
    @Test public void ammunitionDamageIsCappedAtTheLowerOfTheTwoTiers() {
        // Rune arrows (tier 50, 4800) on a tier-50 bow keep all of their damage.
        assertEquals(4800, Native950RangedFormulas.ammunitionDamage(50, 4800));
        // The same arrows on a shortbow (cache tier 5) only add tier-5 damage: bronze arrow damage.
        assertEquals(480, Native950RangedFormulas.ammunitionDamage(5, 4800));
        // A tier-60 bow with tier-50 arrows still only gets the arrows' own damage.
        assertEquals(4800, Native950RangedFormulas.ammunitionDamage(60, 4800));
        // The wiki example verbatim: tier 50 weapon, tier 60 arrows -> tier 50 worth of damage.
        assertEquals(96 * 50, Native950RangedFormulas.ammunitionDamage(50, 96 * 60));
        assertEquals(0, Native950RangedFormulas.ammunitionDamage(50, 0));
        assertEquals(0, Native950RangedFormulas.ammunitionDamage(0, 4800));
        // The cap never runs past the level ceiling.
        assertEquals(96 * Native950RangedFormulas.MAXIMUM_LEVEL,
                Native950RangedFormulas.ammunitionDamage(9999, 96 * 500));
    }

    /** Ammunition damage in the cache is exactly 9.6 life points per tier. */
    @Test public void cacheAmmunitionDamageIsNinetySixPerTier() {
        assertEquals(480, Native950RangedFormulas.AMMUNITION_DAMAGE_PER_TIER * 5);    // bronze arrow
        assertEquals(4800, Native950RangedFormulas.AMMUNITION_DAMAGE_PER_TIER * 50);  // rune arrow
        assertEquals(9600, Native950RangedFormulas.AMMUNITION_DAMAGE_PER_TIER * 100); // primal arrow
        assertEquals(2688, Native950RangedFormulas.AMMUNITION_DAMAGE_PER_TIER * 28);  // bone bolts
        assertEquals(6720, Native950RangedFormulas.AMMUNITION_DAMAGE_PER_TIER * 70);  // bolt rack
    }

    /**
     * Loadout damage = weapon damage + capped ammunition damage + skill bonus + scaled equipment
     * bonus (Combat Stats, Damage). The off hand halves the first two and the last two
     * (Dual wielding); a two-handed weapon's cache damage already carries its 1.5x.
     */
    @Test public void loadoutDamageAddsWeaponAmmunitionSkillAndEquipment() {
        // Magic shortbow (658.1) + rune arrows (480.0) at Ranged 99, two handed, 5 ticks.
        assertEquals(658.1 + 480.0 + 3.125 * 99 * 1.5,
                Native950RangedFormulas.loadoutDamage(6581, 4800, Native950MeleeFormulas.TWO_HAND, 5, 99, 0), 1e-9);
        // Rune crossbow: no weapon damage at all, bolts carry it; main hand, 4 ticks -> 2.5L.
        assertEquals(480.0 + 2.5 * 99,
                Native950RangedFormulas.loadoutDamage(0, 4800, Native950MeleeFormulas.MAIN_HAND, 4, 99, 0), 1e-9);
        // The off hand halves the weapon, the ammunition and the skill bonus.
        assertEquals(240.0 + 240.0 + 2.5 * 99 * 0.5,
                Native950RangedFormulas.loadoutDamage(4800, 4800, Native950MeleeFormulas.OFF_HAND, 4, 99, 0), 1e-9);
        // The equipment damage bonus is scaled by handedness and speed class (1.5 x 1.5 two handed).
        assertEquals(658.1 + 480.0 + 3.125 * 99 * 1.5 + 33.7 * 1.5 * 1.2,
                Native950RangedFormulas.loadoutDamage(6581, 4800, Native950MeleeFormulas.TWO_HAND, 5, 99, 33.7), 1e-9);
    }

    /** "up to 9 extra targets ... dealing 90-110% of the damage" (Chinchompa (weapon)). */
    @Test public void chinchompaSplashCoversNinetyToOneHundredAndTenPercent() {
        assertEquals(90, Native950RangedFormulas.chinchompaSplash(100, 0.0));
        assertEquals(100, Native950RangedFormulas.chinchompaSplash(100, 0.5));
        assertEquals(110, Native950RangedFormulas.chinchompaSplash(100, 1.0));
        assertEquals(0, Native950RangedFormulas.chinchompaSplash(0, 1.0));
        assertEquals(0, Native950RangedFormulas.chinchompaSplash(-5, 1.0));
        // Out-of-range samples are clamped rather than extrapolated.
        assertEquals(90, Native950RangedFormulas.chinchompaSplash(100, -1.0));
        assertEquals(110, Native950RangedFormulas.chinchompaSplash(100, 2.0));
        assertEquals(9, Native950RangedFormulas.CHINCHOMPA_EXTRA_TARGETS);
    }

    /** 15 % break chance per shot; the 2024 rule this cache shipped with was 20 % (Arrows). */
    @Test public void ammunitionBreaksFifteenPercentOfTheTime() {
        assertTrue(Native950RangedFormulas.breaks(0.0));
        assertTrue(Native950RangedFormulas.breaks(0.1499));
        assertFalse(Native950RangedFormulas.breaks(0.15));
        assertFalse(Native950RangedFormulas.breaks(1.0));
        assertEquals(0.15, Native950RangedFormulas.BREAK_CHANCE, 0);
        assertEquals(0.20, Native950RangedFormulas.BREAK_CHANCE_2024, 0);
    }

    /** "the attack range will be that of the shorter weapon" (Attack range). */
    @Test public void dualWieldRangeIsTheShorterWeapon() {
        assertEquals(4, Native950RangedFormulas.dualRange(5, 4));
        assertEquals(4, Native950RangedFormulas.dualRange(4, 7));
        assertEquals(7, Native950RangedFormulas.dualRange(7, 0));  // no off hand
        assertEquals(7, Native950RangedFormulas.dualRange(7, 7));
    }

    /** The family split comes from the weapon struct, never from an item allow-list. */
    @Test public void weaponFamiliesComeFromTheWeaponStruct() {
        assertEquals(Native950RangedFormulas.FAMILY_ARROW, Native950RangedWeapons.family(14939, false));
        assertEquals(Native950RangedFormulas.FAMILY_CHARGE, Native950RangedWeapons.family(14940, false));
        assertEquals(Native950RangedFormulas.FAMILY_BOLT, Native950RangedWeapons.family(14941, false));
        assertEquals(Native950RangedFormulas.FAMILY_BOLT, Native950RangedWeapons.family(14942, false));
        for (int struct : new int[]{14943, 14944, 14945, 14946}) {
            assertEquals(Native950RangedFormulas.FAMILY_THROWN, Native950RangedWeapons.family(struct, true));
            assertEquals(Native950RangedFormulas.FAMILY_POWERED, Native950RangedWeapons.family(struct, false));
        }
        assertEquals(Native950RangedFormulas.FAMILY_CHINCHOMPA, Native950RangedWeapons.family(14947, true));
        assertEquals(Native950RangedFormulas.FAMILY_POWERED, Native950RangedWeapons.family(31925, false));
        assertEquals("a melee weapon struct is not a ranged family", 0, Native950RangedWeapons.family(14937, false));
    }

    /**
     * Recovery policy (Arrows, Bolts, Bolt rack, Weapon/Ranged weapons Salamanders,
     * Chinchompa (weapon)). The ids come from ranged-ammunition-rules-950.tsv.
     */
    @Test public void recoveryFollowsTheWikiExceptions() {
        assertEquals(Native950RangedShots.Fate.DESTROYED, Native950RangedShots.fate(882, false, 0.0));
        assertEquals(Native950RangedShots.Fate.DROPPED, Native950RangedShots.fate(882, false, 0.9));
        assertEquals(Native950RangedShots.Fate.RETURNED, Native950RangedShots.fate(882, true, 0.9));
        // A bolt rack skips the ground drop, device or not, but still "has a 15% chance to be
        // destroyed with each shot" (Bolt rack); the same for hand cannon shot (Hand cannon shot).
        assertEquals(Native950RangedShots.Fate.RETURNED, Native950RangedShots.fate(4740, false, 0.9));
        assertEquals(Native950RangedShots.Fate.RETURNED, Native950RangedShots.fate(4740, true, 0.9));
        assertEquals(Native950RangedShots.Fate.DESTROYED, Native950RangedShots.fate(4740, false, 0.0));
        assertEquals(Native950RangedShots.Fate.RETURNED, Native950RangedShots.fate(15243, false, 0.9));
        assertEquals(Native950RangedShots.Fate.DESTROYED, Native950RangedShots.fate(15243, false, 0.0));
        // Salamander tar and chinchompas are never retrievable, device or not.
        for (int gone : new int[]{10142, 10143, 10144, 10145, 10033, 10034, 60791, 36391}) {
            assertEquals("id " + gone, Native950RangedShots.Fate.DESTROYED,
                    Native950RangedShots.fate(gone, true, 0.9));
            assertEquals("id " + gone, Native950RangedShots.Fate.DESTROYED,
                    Native950RangedShots.fate(gone, false, 0.0));
        }
    }
}

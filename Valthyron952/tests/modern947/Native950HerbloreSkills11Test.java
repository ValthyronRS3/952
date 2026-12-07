package com.rs.game.player.client;

import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** SKILLS11 herblore: pure-table checks against the RS3 wiki values (no cache, no world). */
public class Native950HerbloreSkills11Test {

    /** Template:Barbarian Potions table: name -> {level, XP x10, heal LP}. */
    private static final Object[][] WIKI_MIXES = {
        {"Attack mix", 4, 80, 300}, {"Ranging mix", 5, 80, 300}, {"Magic mix", 7, 80, 300}, {"Relicym's mix", 9, 140, 300},
        {"Strength mix", 9, 170, 300}, {"Defence mix", 11, 250, 600}, {"Antipoison mix", 15, 12, 300}, {"Restore mix", 24, 210, 300},
        {"Energy mix", 29, 230, 300}, {"Agility mix", 37, 270, 600}, {"Combat mix", 40, 280, 300}, {"Prayer mix", 42, 290, 600},
        {"Super attack mix", 47, 330, 600}, {"Super antipoison mix", 51, 350, 600}, {"Fishing mix", 53, 380, 600},
        {"Super energy mix", 56, 390, 600}, {"Hunting mix", 58, 400, 600}, {"Super strength mix", 59, 420, 600},
        {"Magic essence mix", 61, 430, 600}, {"Super restore mix", 67, 480, 600}, {"Super defence mix", 71, 500, 600},
        {"Antipoison+ mix", 74, 520, 600}, {"Antifire mix", 75, 530, 600}, {"Super ranging mix", 80, 540, 600},
        {"Super magic mix", 83, 570, 600}, {"Zamorak mix", 85, 580, 600}};

    @Test public void everyMixHealsTheWikiAmount() {
        Map<String, Native950HerbloreMixes.Mix> all = Native950HerbloreMixes.all();
        assertEquals(26, all.size());
        for (Object[] row : WIKI_MIXES) {
            Native950HerbloreMixes.Mix m = all.get((String) row[0]);
            assertNotNull("missing " + row[0], m);
            assertEquals("heal of " + row[0], ((Integer) row[3]).intValue(), m.healLp);
            assertSame(m, Native950HerbloreMixes.mix(m.two)); assertSame(m, Native950HerbloreMixes.mix(m.one));
        }
    }

    @Test public void everyMixRecipeRowCarriesTheWikiLevelAndExperience() {
        Map<Integer, Native950HerbloreAssets.Row> byRecord = new HashMap<Integer, Native950HerbloreAssets.Row>();
        for (Native950HerbloreAssets.Row r : Native950HerbloreAssets.rows()) if (r.group.equals("mix")) byRecord.put(r.record, r);
        assertEquals(26, byRecord.size());
        for (Object[] row : WIKI_MIXES) {
            Native950HerbloreMixes.Mix m = Native950HerbloreMixes.all().get((String) row[0]);
            Native950HerbloreAssets.Row r = byRecord.get(m.two);
            assertNotNull("no recipe row for " + row[0], r);
            assertEquals("level of " + row[0], ((Integer) row[1]).intValue(), r.level);
            assertEquals("xp of " + row[0], ((Integer) row[2]) / 10.0, r.xp, 1e-9);
            assertEquals("mixes return no vial", 0, r.returns);
            assertEquals("mix cadence", 1, r.delay);
        }
    }

    @Test public void weaponPoisonTiersFollowThePoisonPage() {
        // Poisonous (status): 2.5, 5, 10 and 12 minutes = 250, 500, 1000, 1200 ticks.
        assertArrayEquals(new int[]{0, 250, 500, 1000, 1200}, Native950WeaponPoison.DURATION_TICKS);
        assertEquals(0.125, Native950WeaponPoison.PROC_CHANCE, 0);
        assertEquals(16, Native950WeaponPoison.INTERVAL_TICKS); // 9.6 seconds
        assertEquals(18, Native950WeaponPoison.HITS);
        // Poison table: tier minimum / average / maximum of ability damage.
        double[][] table = {{13, 19.5, 26}, {16.25, 24.375, 32.5}, {19.5, 29.25, 39}, {22.75, 34.125, 45.5}};
        for (int tier = 1; tier <= 4; tier++) {
            assertEquals(table[tier - 1][0] * 10, Native950WeaponPoison.lifePoints(1000, tier, 0, 0), 1e-9);
            assertEquals(table[tier - 1][1] * 10, Native950WeaponPoison.lifePoints(1000, tier, 0, 0.5), 1e-9);
            assertEquals(table[tier - 1][2] * 10, Native950WeaponPoison.lifePoints(1000, tier, 0, 1), 1e-9);
        }
        // "The minimum damage is reduced by 1.5 percentage points and the maximum is reduced by 3 percentage points".
        assertEquals(1000 * 0.20 * 0.62, Native950WeaponPoison.lifePoints(1000, 1, 2, 0), 1e-9);
        assertEquals(1000 * 0.20 * 1.24, Native950WeaponPoison.lifePoints(1000, 1, 2, 1), 1e-9);
        assertEquals(0, Native950WeaponPoison.lifePoints(1000, 0, 0, 1), 0);
    }

    @Test public void herbloreSaveFlagValidation() {
        assertEquals(150, Native950HerbloreBoosts.TAG);
        assertTrue(Native950HerbloreBoosts.validSaved(new byte[]{1}));
        assertTrue(Native950HerbloreBoosts.validSaved(new byte[]{0}));
        assertFalse(Native950HerbloreBoosts.validSaved(new byte[]{2}));
        assertFalse(Native950HerbloreBoosts.validSaved(new byte[]{1, 0}));
        assertFalse(Native950HerbloreBoosts.validSaved(null));
    }

    @Test public void boostConstantsMatchTheWiki() {
        assertEquals(0.01, Native950HerbloreBoosts.PIECE_BONUS, 0);   // Botanist's outfit: 1% per piece
        assertEquals(0.06, Native950HerbloreBoosts.SET_BONUS, 0);     // 6% for the set
        assertEquals(0.10, Native950HerbloreBoosts.WELL_BONUS, 0);    // Portable well: 10% more XP
        assertEquals(0.05, Native950HerbloreBoosts.WELL_EXTRA, 0);    // 5% extra potion
        assertEquals(0.05, Native950HerbloreBoosts.MASK_EXTRA, 0);    // modified mask: 5% duplicate
        assertEquals(0.10, Native950HerbloreBoosts.WASTELESS_SAVE, 0);// scroll of cleansing: 1 in 10
        assertEquals(1100, Native950HerbloreJuju.PERFECT_FISHING_MULTIPLIER); // perfect juju fishing +10%
        assertEquals(0.10, Native950HerbloreJuju.SPIRIT_CHANCE, 0);   // juju mining 10%
        assertEquals(1.0 / 3.0, Native950HerbloreJuju.BARON_CHANCE, 0); // juju fishing 1/3
    }
}

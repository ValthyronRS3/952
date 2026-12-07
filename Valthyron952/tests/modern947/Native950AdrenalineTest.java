package com.rs.game.player.client;

import com.rs.game.player.client.Native950AbilityBook.Ability;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Cache-free arithmetic for the r5 adrenaline contract: the wiki's 9% per basic attack expressed in
 * this cache's 0..1000 units, its interaction with the out-of-combat drain, and the fact that no
 * basic row - the class the basic attack belongs to - can ever require adrenaline to start.
 */
public class Native950AdrenalineTest {

    /** RS3 wiki, Basic attacks: "they generate 9% adrenaline per cast"; the meter is 0..1000. */
    @Test public void ninePercentIsNinetyUnitsOfThePublishedScale() {
        assertEquals(1000, Native950AdrenalineMeter.MAX);
        assertEquals(679, Native950AdrenalineMeter.VARP);
        assertEquals(90, Native950AdrenalineMeter.BASIC_ATTACK_GAIN);
        assertEquals(9, 100 * Native950AdrenalineMeter.BASIC_ATTACK_GAIN / Native950AdrenalineMeter.MAX);
    }

    /** RS3 wiki, Basic attacks: "a fixed 1.8 second global cooldown" = three 0.6 s game ticks. */
    @Test public void theCastCadenceIsThreeTicks() {
        assertEquals(3, Native950AdrenalineMeter.BASIC_ATTACK_TICKS);
        assertEquals(Native950AbilityBook.GLOBAL_TICKS, Native950AdrenalineMeter.BASIC_ATTACK_TICKS);
    }

    @Test public void theGainIsClampedToBothEnds() {
        assertEquals(90, Native950AdrenalineMeter.afterBasicAttack(0));
        assertEquals(180, Native950AdrenalineMeter.afterBasicAttack(90));
        assertEquals(1000, Native950AdrenalineMeter.afterBasicAttack(910));
        assertEquals(1000, Native950AdrenalineMeter.afterBasicAttack(911));
        assertEquals(1000, Native950AdrenalineMeter.afterBasicAttack(1000));
        assertEquals(0, Native950AdrenalineMeter.afterBasicAttack(-1000));
    }

    /** Twelve casts fill an empty bar and it never overflows (1000 / 90 = 11.1, so the 12th caps). */
    @Test public void twelveCastsFillAnEmptyBar() {
        int bar = 0, casts = 0;
        while (bar < Native950AdrenalineMeter.MAX && casts < 100) { bar = Native950AdrenalineMeter.afterBasicAttack(bar); casts++; }
        assertEquals(12, casts);
        assertEquals(1000, bar);
    }

    /** A cast marks combat, so the 17-tick stance restarts and the 5%-per-two-ticks drain cannot bite. */
    @Test public void aCastKeepsTheBarOutOfTheDrainWindow() {
        assertEquals(900, Native950AbilityBook.drained(900, 0));
        assertEquals(900, Native950AbilityBook.drained(900, Native950AbilityBook.STANCE_TICKS));
        assertEquals(850, Native950AbilityBook.drained(900, Native950AbilityBook.STANCE_TICKS + 1));
    }

    /**
     * The path out of the deadlock: the basic attack is a basic ability, and no basic in this cache's
     * registry requires adrenaline, so a player at 0% can always start one.
     */
    @Test public void noBasicRowRequiresAdrenaline() {
        int basics = 0;
        for (Ability a : Native950AbilityBook.all()) {
            if (a.kind != Native950AbilityBook.BASIC) continue;
            basics++;
            assertEquals(a.name + " requires no adrenaline", 0, a.requirement());
            assertNull(a.name + " is usable at 0%", Native950AbilityBook.adrenalineRefusal(a, 0));
        }
        assertTrue("the registry still holds basic rows", basics > 0);
    }

    /**
     * The unit anchor: every registered basic row of this cache carries the same 90 the wiki calls
     * 9%, except the one the Adrenaline page itself names ("Adaptive Strike grants 12% instead").
     */
    @Test public void everyRegisteredBasicCarriesTheSameNinetyUnits() {
        for (Ability a : Native950AbilityBook.all()) {
            if (a.kind != Native950AbilityBook.BASIC) continue;
            int expected = "Adaptive Strike".equals(a.name) ? 120 : Native950AdrenalineMeter.BASIC_ATTACK_GAIN;
            assertEquals(a.name + " gain", expected, a.gain);
        }
    }

    /** Enhanced and ultimate rows still require and spend exactly their struct 2798 cost. */
    @Test public void enhancedAndUltimateRowsStillPayTheirOwnCost() {
        Ability hurricane = Native950AbilityBook.byName("hurricane");
        assertEquals(250, hurricane.requirement());
        assertNull(Native950AbilityBook.adrenalineRefusal(hurricane, 250));
        assertEquals("You need 25% adrenaline to use Hurricane.", Native950AbilityBook.adrenalineRefusal(hurricane, 249));
        // Three basic attacks (270) are enough; two (180) are not.
        assertNull(Native950AbilityBook.adrenalineRefusal(hurricane, 3 * Native950AdrenalineMeter.BASIC_ATTACK_GAIN));
        assertTrue(Native950AbilityBook.adrenalineRefusal(hurricane, 2 * Native950AdrenalineMeter.BASIC_ATTACK_GAIN) != null);
        Ability overpower = Native950AbilityBook.byName("overpower");
        assertEquals(600, overpower.requirement());
        assertEquals(0, Native950AbilityBook.afterActivation(overpower, 600));
        // Seven casts (630) reach an ultimate from an empty bar; six (540) do not.
        assertNull(Native950AbilityBook.adrenalineRefusal(overpower, 7 * Native950AdrenalineMeter.BASIC_ATTACK_GAIN));
        assertTrue(Native950AbilityBook.adrenalineRefusal(overpower, 6 * Native950AdrenalineMeter.BASIC_ATTACK_GAIN) != null);
    }
}

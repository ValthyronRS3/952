package com.rs.game.player.client;

import com.rs.game.player.client.Native950CookingTable.Kind;
import com.rs.game.player.client.Native950CookingTable.Row;
import com.rs.game.player.client.Native950CookingTable.Station;
import org.junit.Test;
import static org.junit.Assert.*;

/** SKILLS15 Cooking pure logic: Fort kitchen chart rounding, brewing state and varbit forms, gnome chart, drinks, burn lines. */
public final class Native950CookingSkills15Test {
    private static Row charted(int low, int high, int raw) {
        return new Row(raw, 2, 3, 2, 1, 30, 30, Station.ANY, 4, 34, 34, 34, 34, 0, new int[0], "test", low, high, false, false, false, false, 0, 0);
    }

    @Test public void fortKitchenRaisesTheChartValuesWithIntegerRounding() {
        assertEquals(131, Native950CookingTable.fortKitchen(128));
        assertEquals(527, Native950CookingTable.fortKitchen(512));
        assertEquals(121, Native950CookingTable.fortKitchen(118));
        assertEquals(506, Native950CookingTable.fortKitchen(492));
        Row shrimp = charted(128, 512, 317);
        double plain = Native950CookingTable.burnChance(shrimp, 1, Kind.RANGE, false, false, false);
        double kitchen = Native950CookingTable.burnChance(shrimp, 1, Kind.RANGE, false, false, true);
        assertEquals(100 * (1 - 128 / 255.0001), plain, 1e-9);
        assertEquals(100 * (1 - 131 / 255.0001), kitchen, 1e-9);
        assertNotEquals(plain * 0.97, kitchen, 1e-6);
        // The cape still wins, and the kitchen never makes a food burn more.
        assertEquals(0, Native950CookingTable.burnChance(shrimp, 1, Kind.RANGE, false, true, true), 1e-9);
        for (int level = 1; level <= 99; level++)
            assertTrue(Native950CookingTable.burnChance(shrimp, level, Kind.RANGE, false, false, true)
                    <= Native950CookingTable.burnChance(shrimp, level, Kind.RANGE, false, false, false) + 1e-9);
    }

    @Test public void gnomeFoodStopsBurningAtThirtyEight() {
        assertEquals(1, Native950CookingTable.successChance(Native950CookingGnome.LOW, Native950CookingGnome.HIGH, 38), 1e-12);
        // 37 interpolates to exactly 255 (a 1-in-2,550,001 burn the table treats as certain, as for the published stops);
        // 36 (251) still burns.
        assertTrue(Native950CookingTable.successChance(Native950CookingGnome.LOW, Native950CookingGnome.HIGH, 36) < 1);
        assertTrue(Native950CookingTable.successChance(Native950CookingGnome.LOW, Native950CookingGnome.HIGH, 10) < 0.6);
    }

    @Test public void brewingStateRoundTripsAndRejectsCorruption() {
        Native950CookingBrewing.State s = new Native950CookingBrewing.State();
        assertNull("an idle brewery saves nothing", s.encode());
        Native950CookingBrewing.Vat v = s.vats[1];
        v.brew = 9; v.stuff = true; v.outcome = 1; v.start = 123456789L; v.stages = 12; v.barrelKind = 2; v.barrelBrew = 4; v.doses = 5;
        Native950CookingBrewing.State back = Native950CookingBrewing.State.decode(s.encode());
        Native950CookingBrewing.Vat w = back.vats[1];
        assertEquals(9, w.brew); assertTrue(w.stuff); assertEquals(1, w.outcome); assertEquals(123456789L, w.start);
        assertEquals(12, w.stages); assertEquals(2, w.barrelKind); assertEquals(4, w.barrelBrew); assertEquals(5, w.doses);
        assertTrue(back.vats[0].empty());
        byte[] bad = s.encode(); bad[2] = 99; // brew index out of range
        assertTrue(Native950CookingBrewing.State.decode(bad).vats[1].empty());
        assertTrue(Native950CookingBrewing.State.decode(new byte[]{7, 2}).vats[1].empty());
    }

    @Test public void vatAndBarrelVarbitsFollowTheMultilocForms() {
        long cycle = Native950CookingBrewing.CYCLE_MS, start = 1000 * cycle + 5;
        Native950CookingBrewing.Vat v = new Native950CookingBrewing.Vat();
        assertEquals(0, Native950CookingBrewing.vatValue(v, start));
        v.brew = 1; v.start = start; v.stages = 3; v.outcome = 0;
        assertEquals("Asgarnian ale fermenting (7450)", 11, Native950CookingBrewing.vatValue(v, start));
        assertEquals("second fermenting form (7451)", 12, Native950CookingBrewing.vatValue(v, start + cycle));
        assertEquals(12, Native950CookingBrewing.vatValue(v, start + 2 * cycle));
        assertEquals("done (7452)", 13, Native950CookingBrewing.vatValue(v, start + 3 * cycle));
        v.outcome = 1; assertEquals("mature (7453)", 14, Native950CookingBrewing.vatValue(v, start + 3 * cycle));
        v.outcome = 2; assertEquals("bad ale (7439)", 64, Native950CookingBrewing.vatValue(v, start + 3 * cycle));
        v.brew = 9; assertEquals("bad cider (7440)", 65, Native950CookingBrewing.vatValue(v, start + 3 * cycle));
        // A brew started one minute before a 640-minute boundary is done 1,281 minutes later (Brewing: "at minimum 1,281 minutes").
        v.brew = 1; v.outcome = 0; v.start = 1001 * cycle - 60_000L;
        assertFalse(v.done(v.start + 1280 * 60_000L)); assertTrue(v.done(v.start + 1281 * 60_000L));
        Native950CookingBrewing.Vat b = new Native950CookingBrewing.Vat();
        b.barrelKind = 1; b.barrelBrew = 1; b.doses = 8; assertEquals(8 + 8 + 7, Native950CookingBrewing.barrelValue(b));
        b.barrelKind = 2; b.doses = 1; assertEquals(144 + 8, Native950CookingBrewing.barrelValue(b));
        b.barrelKind = 3; b.barrelBrew = 9; assertEquals(2, Native950CookingBrewing.barrelValue(b));
        b.barrelKind = 4; assertEquals(4, Native950CookingBrewing.barrelValue(b));
    }

    @Test public void drinksCarryTheItemPageValues() {
        Native950CookingDrinks.Drink asgarnian = Native950CookingDrinks.drink(1905), keg = Native950CookingDrinks.drink(5785);
        assertEquals(240, asgarnian.healLp);
        assertArrayEquals(new int[]{com.rs.game.player.Skills.STRENGTH, 2, 1}, asgarnian.boosts[0]);
        assertArrayEquals(new int[]{com.rs.game.player.Skills.ATTACK, 2, 5}, asgarnian.drains[0]);
        assertEquals(240, keg.healLp);
        assertEquals("Asgarnian ale (4) leaves (3)", 5783, keg.leftover);
        assertEquals("the last pint leaves the calquat keg", 5769, Native950CookingDrinks.drink(5779).leftover);
        assertEquals(1919, asgarnian.leftover);
        assertEquals(925, Native950CookingDrinks.drink(2064).healLp);
    }

    @Test public void burnLinesAndFailureExperience() {
        Row karambwanji = charted(0, 0, Native950Cooking.RAW_KARAMBWANJI), chompy = charted(200, 254, Native950Cooking.SKEWERED_CHOMPY);
        assertEquals("You accidentally burn the karambwanji to ashes.", Native950Cooking.burnMessage(karambwanji));
        assertEquals("Oops! You accidentally burn the food.", Native950Cooking.burnMessage(chompy));
        assertEquals(2.5, Native950Cooking.failureExperience(chompy), 1e-12);
        assertEquals(0, Native950Cooking.failureExperience(karambwanji), 1e-12);
    }
}

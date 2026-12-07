package com.rs.game.player.client;

import com.rs.game.player.client.Native950CookingTable.Kind;
import com.rs.game.player.client.Native950CookingTable.Row;
import com.rs.game.player.client.Native950CookingTable.Station;
import org.junit.Test;
import static org.junit.Assert.*;

/** Pure fourth-pass Cooking logic: burn interpolation, station rules and the skilling-success chart. */
public final class Native950CookingTableTest {
    private static Row row(int level, Station station, int ticks, int stopRange, int stopGauntlets,
                           int stopFire, int stopFireGauntlets, int stopLumbridge, int burnt) {
        return new Row(1, 2, burnt, 2, level, 30, station, ticks, stopRange, stopGauntlets, stopFire,
                stopFireGauntlets, stopLumbridge, new int[0], "test");
    }

    @Test public void burnChanceFallsLinearlyFromTheRequirementToTheWikiStopLevel() {
        Row trout = row(15, Station.ANY, 4, 49, 49, 49, 49, 46, 343);
        assertEquals(50, Native950CookingTable.burnChance(trout, 15, Kind.RANGE, false, false), 1e-9);
        assertEquals(55, Native950CookingTable.burnChance(trout, 15, Kind.FIRE, false, false), 1e-9);
        assertEquals(25, Native950CookingTable.burnChance(trout, 32, Kind.RANGE, false, false), 1e-9);
        assertEquals(0, Native950CookingTable.burnChance(trout, 49, Kind.RANGE, false, false), 1e-9);
        assertEquals(0, Native950CookingTable.burnChance(trout, 120, Kind.FIRE, false, false), 1e-9);
        // The Lumbridge Castle range stops three levels earlier for trout.
        assertEquals(0, Native950CookingTable.burnChance(trout, 46, Kind.LUMBRIDGE, false, false), 1e-9);
        assertTrue(Native950CookingTable.burnChance(trout, 46, Kind.RANGE, false, false) > 0);
    }

    @Test public void cookingGauntletsAndCapeOnlyEverReduceBurning() {
        Row swordfish = row(45, Station.ANY, 4, 86, 80, 86, 80, 0, 375);
        assertEquals(0, Native950CookingTable.burnChance(swordfish, 80, Kind.RANGE, true, false), 1e-9);
        assertTrue(Native950CookingTable.burnChance(swordfish, 80, Kind.RANGE, false, false) > 0);
        assertEquals(0, Native950CookingTable.burnChance(swordfish, 45, Kind.FIRE, false, true), 1e-9);
        assertTrue(Native950CookingTable.burnChance(swordfish, 45, Kind.RANGE, true, false)
                <= Native950CookingTable.burnChance(swordfish, 45, Kind.RANGE, false, false));
    }

    @Test public void foodsThatNeverStopBurningKeepADocumentedResidualChance() {
        Row shark = row(80, Station.ANY, 4, 0, 94, 0, 94, 0, 387);
        assertTrue(Native950CookingTable.burnChance(shark, 99, Kind.RANGE, false, false) > 0);
        assertEquals(Native950CookingTable.NEVER_STOP_FLOOR,
                Native950CookingTable.burnChance(shark, 120, Kind.RANGE, false, false), 1e-9);
        assertTrue(Native950CookingTable.burnChance(shark, 99, Kind.RANGE, false, false)
                < Native950CookingTable.burnChance(shark, 85, Kind.RANGE, false, false));
        assertEquals(0, Native950CookingTable.burnChance(shark, 94, Kind.RANGE, true, false), 1e-9);
    }

    @Test public void foodWithNoBurntResultNeverBurns() {
        Row lavaEel = row(53, Station.ANY, 4, 0, 0, 0, 0, 0, 0);
        assertFalse(lavaEel.burns());
        assertEquals(0, Native950CookingTable.burnChance(lavaEel, 1, Kind.FIRE, false, false), 1e-9);
        assertEquals(0, Native950CookingTable.burnChance(null, 99, Kind.RANGE, false, false), 1e-9);
    }

    @Test public void stationRuleMatchesTheWikiFacilityColumn() {
        assertFalse(Native950Cooking.eligible(row(1, Station.RANGE, 4, 34, 34, 34, 34, 0, 3), true));
        assertTrue(Native950Cooking.eligible(row(1, Station.RANGE, 4, 34, 34, 34, 34, 0, 3), false));
        assertTrue(Native950Cooking.eligible(row(1, Station.FIRE, 4, 0, 0, 0, 0, 0, 3), true));
        assertFalse(Native950Cooking.eligible(row(1, Station.FIRE, 4, 0, 0, 0, 0, 0, 3), false));
        assertTrue(Native950Cooking.eligible(row(1, Station.ANY, 4, 34, 34, 34, 34, 0, 3), true));
        assertTrue(Native950Cooking.eligible(row(1, Station.ANY, 4, 34, 34, 34, 34, 0, 3), false));
    }

    @Test public void outputsCarryEveryReturnedVesselForBothResults() {
        Row cake = new Row(1889, 1891, 1903, 1891, 40, 180, Station.RANGE, 4, 74, 74, 74, 74, 71,
                new int[]{1887}, "cake");
        assertEquals(1891, cake.outputs(false)[0].getId());
        assertEquals(1887, cake.outputs(false)[1].getId());
        assertEquals(1903, cake.outputs(true)[0].getId());
        assertEquals(1887, cake.outputs(true)[1].getId());
    }

    @Test public void skillingSuccessChartMatchesTheWikiInterpolation() {
        // RS wiki: interpolate(level) = low + floor((high - low) * (level - 1) / 98)
        assertEquals(48, Native950CookingItems.interpolate(48, 352, 1));
        assertEquals(255, Native950CookingItems.interpolate(48, 352, 68));
        assertEquals(104, Native950CookingItems.interpolate(40, 175, 48));
        assertEquals(175, Native950CookingItems.interpolate(40, 175, 99));
        assertEquals(1.0, Native950CookingItems.successChance(48, 352, 68), 1e-3);
        assertTrue(Native950CookingItems.successChance(48, 352, 35) < 0.6);
        assertTrue(Native950CookingItems.successChance(40, 175, 99) > Native950CookingItems.successChance(40, 175, 48));
        assertTrue(Native950CookingItems.successChance(40, 175, 99) <= 1.0);
    }

    @Test public void sliceOptionOnlyMatchesTheCheeseWheelMenu() {
        assertTrue(Native950CookingItems.isSliceOption(18789, "Slice"));
        assertTrue(Native950CookingItems.isSliceOption(18789, "Slice-all"));
        assertTrue(Native950CookingItems.isSliceOption(18789, "slice all"));
        assertFalse(Native950CookingItems.isSliceOption(2309, "Slice"));
        assertFalse(Native950CookingItems.isSliceOption(18789, "Eat"));
        assertFalse(Native950CookingItems.isSliceOption(18789, null));
    }

    @Test public void churnOptionIsExactAndCookOptionAcceptsEveryRetailSpelling() {
        assertTrue(Native950Churning.isChurnOption("Churn"));
        assertFalse(Native950Churning.isChurnOption("Churn-all"));
        assertFalse(Native950Churning.isChurnOption(null));
        assertTrue(Native950Cooking.isCookOption("Cook at"));
        assertTrue(Native950Cooking.isCookOption("cook-on"));
        assertFalse(Native950Cooking.isCookOption("Cook-o-Matic"));
    }

    @Test public void healValuesConvertLifePointsToEngineHitPoints() {
        Native950CookingFood.Row shark = new Native950CookingFood.Row(385, 2000, 0, 0, 0, 0, 0, 1800, "Shark");
        assertEquals(200, Native950CookingFood.heal(shark, null));
        assertEquals(0, Native950CookingFood.extra(shark, null));
        Native950CookingFood.Row tiger = new Native950CookingFood.Row(21521, 2375, 0, 0, 1000, 0, 0, 1800, "Tiger shark");
        assertEquals(237, Native950CookingFood.heal(tiger, null));
        assertEquals(100, Native950CookingFood.extra(tiger, null));
        Native950CookingFood.Row pie = new Native950CookingFood.Row(2325, 100, 0, 0, 0, 0, 2333, 600, "Redberry pie");
        assertEquals(10, Native950CookingFood.heal(pie, null));
        assertEquals(600, pie.delayMs);
        assertEquals(2333, pie.newId);
    }

    // ---- RS wiki pass (26 Sep 2026) ----------------------------------------------------------------
    private static Row charted(int level, int low, int high, boolean rangeOnly, boolean noReduce, boolean always,
                               boolean capeFails, int stopLumbridge) {
        return new Row(1, 2, 3, 2, level, 30, 30, Station.ANY, 4, 34, 34, 34, 34, stopLumbridge, new int[0], "test",
                low, high, rangeOnly, noReduce, always, capeFails, 0, 0);
    }

    @Test public void publishedChartUsesTheWikiSkillingSuccessFormula() {
        Row chicken = charted(1, 128, 512, false, false, false, false, 0);
        assertEquals(100 * (1 - 128 / 255.0001), Native950CookingTable.burnChance(chicken, 1, Kind.RANGE, false, false), 1e-9);
        assertEquals(100 * (1 - 128 / 255.0001), Native950CookingTable.burnChance(chicken, 1, Kind.FIRE, false, false), 1e-9);
        // 128 + floor(384 * 32 / 98) = 253 at 33, 257 at 34: the Cooking level up table's stop level.
        assertEquals(100 * (1 - 253 / 255.0001), Native950CookingTable.burnChance(chicken, 33, Kind.RANGE, false, false), 1e-9);
        assertEquals(0, Native950CookingTable.burnChance(chicken, 34, Kind.RANGE, false, false), 1e-9);
        assertEquals(1.0, Native950CookingTable.successChance(78, 412, 53), 1e-12);
        assertTrue(Native950CookingTable.successChance(78, 412, 52) < 1);
    }

    @Test public void rangeOnlyChartLeavesTheFireOnTheLinearModelAndLumbridgeTakesTheLowerBurn() {
        Row shrimps = charted(1, 128, 512, true, false, false, false, 30);
        assertEquals(55, Native950CookingTable.burnChance(shrimps, 1, Kind.FIRE, false, false), 1e-9);
        assertEquals(0, Native950CookingTable.burnChance(shrimps, 30, Kind.LUMBRIDGE, false, false), 1e-9);
        assertTrue(Native950CookingTable.burnChance(shrimps, 30, Kind.RANGE, false, false) > 0);
    }

    @Test public void noReduceIgnoresGauntletsCapeAndLumbridge() {
        Row tea = charted(20, 78, 412, false, true, false, false, 0);
        double plain = Native950CookingTable.burnChance(tea, 20, Kind.RANGE, false, false);
        assertTrue(plain > 0);
        assertEquals(plain, Native950CookingTable.burnChance(tea, 20, Kind.LUMBRIDGE, true, true), 1e-9);
        assertEquals(plain, Native950CookingTable.burnChance(tea, 20, Kind.FIRE, false, false), 1e-9);
    }

    @Test public void alwaysBurningFoodIgnoresTheCookingCape() {
        Row oomlie = charted(50, 0, 0, false, false, true, true, 0);
        assertEquals(100, Native950CookingTable.burnChance(oomlie, 120, Kind.RANGE, true, true), 1e-9);
        Row ordinary = charted(50, 0, 0, false, false, false, false, 0);
        assertEquals(0, Native950CookingTable.burnChance(ordinary, 40, Kind.RANGE, false, true), 1e-9);
    }

    @Test public void fireExperienceCanDifferFromTheRangeValue() {
        Row belt = new Row(1, 2, 3, 2, 72, 180, 165, Station.ANY, 4, 0, 90, 0, 90, 0, new int[0], "beltfish",
                0, 0, false, false, false, false, 0, 0);
        assertEquals(180, belt.xp(Kind.RANGE), 1e-9);
        assertEquals(180, belt.xp(Kind.LUMBRIDGE), 1e-9);
        assertEquals(165, belt.xp(Kind.FIRE), 1e-9);
    }

    @Test public void cookingUrnTableMatchesTheWikiUrnsPage() {
        int[] fill = {20000, 27500, 47500, 52500, 77375, 112300}, teleport = {4000, 5500, 9500, 10500, 15475, 28075};
        for (int t = 0; t < 6; t++) {
            assertEquals(fill[t], Native950CookingBoosts.URNS[t][4]);
            assertEquals(teleport[t], Native950CookingBoosts.URNS[t][5]);
        }
        assertTrue(Native950CookingBoosts.accepts(0, 10));
        assertFalse(Native950CookingBoosts.accepts(0, 11));
        assertTrue(Native950CookingBoosts.accepts(4, 99));
    }

    @Test public void preparationTicksFollowTheWikiInfoboxes() {
        assertEquals(1, Native950CookingRecipes.ticks(2283));
        assertEquals(3, Native950CookingRecipes.ticks(2293));
        assertEquals(2, Native950CookingRecipes.ticks(2315));
    }
}

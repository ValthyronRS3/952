package com.rs.game.player.client;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/** POH pass 2 pure rules (no cache): portal table, arrival side, floor-style table, tutorial grant, save round trip. */
public class Native950HousingPohTest {
    @Test public void ninePortalsWithWikiLevelsAndFees() {
        List<Native950HousingPortals.Portal> all = Native950HousingPortals.all();
        assertEquals(9, all.size());
        int[] levels = { 1, 1, 20, 30, 40, 50, 50, 60, 75 }, fees = { 5000, 5000, 7500, 10000, 15000, 25000, 50000, 50000, 50000 };
        Set<Integer> locs = new HashSet<Integer>();
        for (int i = 0; i < 9; i++) {
            assertEquals(levels[i], all.get(i).level); assertEquals(fees[i], all.get(i).fee); assertTrue(locs.add(all.get(i).loc));
            assertTrue(all.get(i).loc >= 139150 && all.get(i).loc <= 139158);
        }
        assertEquals("Prifddinas", Native950HousingPortals.byLoc(139156).name);
        assertEquals(1, Native950HousingPortals.byLoc(139156).z);
        assertEquals("Plague's End", Native950HousingPortals.byIndex(8).quest);
    }

    @Test public void arrivalIsInFrontOfTheHousePortalByRotation() {
        Native950HousingState s = Native950HousingState.EMPTY.withOwned(true);
        s = s.putFurniture(new Native950HousingState.Furniture(1, 61881, 23, 14, 0, 2));
        assertArrayEquals(new int[] { 23, 16, 0 }, Native950HousingPortals.houseArrivals(s).get(0));
        Native950HousingState south = Native950HousingState.EMPTY.withOwned(true).putFurniture(new Native950HousingState.Furniture(1, 61881, 23, 14, 0, 0));
        assertArrayEquals(new int[] { 23, 13, 0 }, Native950HousingPortals.houseArrivals(south).get(0));
        assertTrue(Native950HousingPortals.houseArrivals(Native950HousingState.EMPTY).isEmpty());
    }

    @Test public void fourteenFloorStylesCoverEveryEnumKeyOnce() {
        List<Native950HousingCosmetics.FloorStyle> styles = Native950HousingCosmetics.floorStyles();
        assertEquals(14, styles.size());
        Set<Integer> keys = new HashSet<Integer>();
        for (Native950HousingCosmetics.FloorStyle f : styles) assertTrue(keys.add(f.key));
        for (int k = 0; k < 14; k++) assertTrue(keys.contains(k));
        assertEquals("Wood plank", Native950HousingCosmetics.floorStyle(0).name);
        assertEquals(10000, Native950HousingCosmetics.floorStyle(6).price);
        assertEquals(Native950HousingCosmetics.TEMPLE_PLANS, Native950HousingCosmetics.floorStyle(10).planItem);
    }

    @Test public void tutorialPlotHasSevenJunkPiecesAndAHousePortal() {
        Native950HousingState s = Native950HousingTutorial.grant(Native950HousingState.EMPTY.withTutorial(1));
        int junk = 0; for (Native950HousingState.Furniture f : s.furniture()) if (Native950HousingTutorial.junk(f.itemId)) junk++;
        assertEquals(7, junk); assertTrue(Native950HousingTutorial.hasHousePortal(s)); assertEquals(2, s.tutorialStage); assertEquals(1, s.rooms().size());
        assertFalse(Native950HousingTutorial.junk(Native950HousingTutorial.CHAIR));
    }

    @Test public void passTwoCountersRoundTripInVersionOne() throws Exception {
        Native950HousingState s = Native950HousingState.EMPTY.withOwned(true).withCounter("portal_default", 4).withCounter("portal_last", 2)
            .withCounter("attune_7", 1).withCounter("floorplan_63491", 1);
        byte[] bytes = s.encode(); assertEquals(1, bytes[0]);
        Native950HousingState back = Native950HousingState.decode(bytes);
        assertEquals(4, back.counter("portal_default")); assertEquals(1, back.counter("attune_7")); assertEquals(1, back.counter("floorplan_63491"));
    }

    @Test public void attunedPortalVariantsAndStaves() {
        Native950HousingCatalog.Furniture teak = Native950HousingCatalog.furniture(Native950HousingTeleports.TEAK);
        assertTrue(Native950HousingTeleports.matches(teak, teak.objectId + 1)); assertTrue(Native950HousingTeleports.matches(teak, teak.objectId + 7));
        assertFalse(Native950HousingTeleports.matches(teak, teak.objectId)); assertFalse(Native950HousingTeleports.matches(teak, teak.objectId + 8));
        assertArrayEquals(new int[] { 1, 0 }, Native950HousingServices.staff(1397));
        assertNull(Native950HousingServices.staff(1391));
        assertTrue(Native950HousingTea.handlesUse(7738, 7702)); assertTrue(Native950HousingTea.handlesUse(7724, 7691)); assertTrue(Native950HousingTea.drinkable(7736));
        assertFalse(Native950HousingTea.handlesUse(7738, 7738));
    }
}

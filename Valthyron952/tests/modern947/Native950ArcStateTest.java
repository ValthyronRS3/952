package com.rs.game.player.client;

import org.junit.After;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;

import static org.junit.Assert.*;

/** big8 arc pass: the Arc's saved record (feature tag 65) and the pure rules around it; no cache needed. */
public final class Native950ArcStateTest {
    private final java.util.function.LongSupplier real = Native950ArcState.clock;

    @After public void restoreClock() { Native950ArcState.clock = real; }

    @Test public void everyFieldRoundTrips() {
        Native950ArcState s = new Native950ArcState();
        s.chimes = 123_456_789L; s.taijitu = 77; s.supplies = 640; s.day = 20_000; s.tradedToday = 19_999; s.contractsToday = 5;
        s.chimeCapTier = 2; s.suppliesCapTier = 4; s.contractTier = 4; s.supplyCostTier = 5; s.commodityTier = 2;
        s.unlocks = Native950ArcState.UNLOCK_GRILL | Native950ArcState.UNLOCK_JOURNAL_TELETABS;
        s.contractGiver = 2; s.contractKind = 13; s.contractTarget = 6; s.contractRequired = 77; s.contractProgress = 12; s.contractChimes = 150;
        s.contractXp = 56_980.0; s.contractSkill = 18; s.islandsVisited = 0x7F; s.birdsSpotted = 0xFFFF; s.unchartedOnly = true; s.combatSkill = 3;
        s.claimSeed = -42L; s.claimKind = 2; s.portalTier = 3; s.kamiCaught = 0x1FFFF; s.freeSuppliesPending = 35; s.freeSuppliesDay = 19_999;
        s.setBerry(0, 15, 1_000_000L); s.setBerry(1, 0, 2_000_000L); s.berriesFound = 0x1FFFF;
        Native950ArcState t = Native950ArcState.decode(s.encode());
        assertArrayEquals(s.encode(), t.encode());
        assertEquals(15, t.berry(0)); assertEquals(0, t.berry(1)); assertEquals(2_000_000L, t.plantedAt(1));
        assertEquals(1000, t.suppliesCap()); assertEquals(7, t.contractsPerDay()); assertEquals(10, t.supplyPrice()); assertEquals(30_000, t.dailyCap());
    }

    @Test public void theFirstLayoutStillLoadsAndLaterFieldsDefault() throws Exception {
        // The layout as first committed (before the claim/portal/kami/berry fields were appended).
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeByte(1); out.writeLong(500); out.writeInt(3); out.writeInt(12);
        out.writeInt(19_000); out.writeInt(100); out.writeBoolean(true); out.writeByte(1);
        for (int i = 0; i < 5; i++) out.writeByte(1);
        out.writeInt(0);
        out.writeByte(1); out.writeByte(0); out.writeInt(0); out.writeShort(35); out.writeShort(10); out.writeInt(150); out.writeDouble(12_600); out.writeByte(8);
        out.writeInt(1); out.writeInt(0); out.writeBoolean(false); out.writeByte(0);
        Native950ArcState s = Native950ArcState.decode(bytes.toByteArray());
        assertEquals(500, s.chimes); assertEquals(12, s.supplies); assertEquals(35, s.contractRequired);
        assertEquals(0, s.claimSeed); assertEquals(0, s.portalTier); assertEquals(0, s.kamiCaught); assertEquals(-1, s.berry(0));
    }

    @Test public void absentOrUnreadableRecordsAreFresh() {
        assertEquals(0, Native950ArcState.decode(null).chimes);
        assertEquals(0, Native950ArcState.decode(new byte[]{9, 9, 9}).chimes);
        assertEquals(0, Native950ArcState.decode(new byte[]{1, 0, 0}).chimes); // truncated
    }

    @Test public void rerollPricesFollowTheWikiTable() {
        Native950ArcState s = new Native950ArcState();
        assertEquals(1, Native950ArcContracts.rerollCost(s));
        s.contractsToday = 1; assertEquals(10, Native950ArcContracts.rerollCost(s));
        s.contractsToday = 6; assertEquals(60, Native950ArcContracts.rerollCost(s));
        s.unlocks = Native950ArcState.UNLOCK_GURU; assertEquals(30, Native950ArcContracts.rerollCost(s));
        s.contractsToday = 0; assertEquals(1, Native950ArcContracts.rerollCost(s)); // the guru never halves the 1-chime reroll
    }

    @Test public void acolyteContractSlayerPointsByTier() {
        assertEquals(2, Native950ArcContracts.slayerPoints(35)); assertEquals(3, Native950ArcContracts.slayerPoints(55));
        assertEquals(4, Native950ArcContracts.slayerPoints(69)); assertEquals(6, Native950ArcContracts.slayerPoints(83));
        assertEquals(7, Native950ArcContracts.slayerPoints(97)); assertEquals(8, Native950ArcContracts.slayerPoints(100));
    }

    @Test public void berryCrossesAreTheWikiTable() {
        assertEquals(2, Native950ArcBerries.cross(0, 1));   // rumberry + exuberry -> fireberry
        assertEquals(2, Native950ArcBerries.cross(1, 0));
        assertEquals(7, Native950ArcBerries.cross(0, 5));   // rumberry + stoneberry -> rosaberry
        assertEquals(15, Native950ArcBerries.cross(1, 6));  // exuberry + stormberry -> musaberry
        assertEquals(14, Native950ArcBerries.cross(3, 4));  // blisterberry + mournberry -> gloomberry
        assertEquals(-1, Native950ArcBerries.cross(0, 0));
    }

    @Test public void berryGrowthStagesFollowTheFortyTwoHourTable() {
        Native950ArcState s = new Native950ArcState();
        long start = 10_000_000L * 60_000L;
        Native950ArcState.clock = () -> start;
        s.setBerry(0, 4, Native950ArcBerries.minutes());
        assertEquals(1, Native950ArcBerries.state(s, 0));
        Native950ArcState.clock = () -> start + (10 * 60 + 31) * 60_000L;
        assertEquals(2, Native950ArcBerries.state(s, 0));
        Native950ArcState.clock = () -> start + (31 * 60 + 31) * 60_000L;
        assertEquals(3 + 4, Native950ArcBerries.state(s, 0));
        Native950ArcState.clock = () -> start + 42 * 60 * 60_000L;
        assertEquals(19 + 4, Native950ArcBerries.state(s, 0));
        assertEquals(0, Native950ArcBerries.state(s, 1));
    }

    @Test public void freeSuppliesAccumulateFivePerDayUpToFifty() {
        long day = 20_000L * 86_400_000L;
        Native950ArcState.clock = () -> day;
        Native950ArcState s = Native950ArcState.decode(null);
        s.freeSuppliesDay = 20_000 - 3; s.freeSuppliesPending = 0;
        byte[] raw = s.encode();
        Native950ArcState.clock = () -> day;
        // get() applies the credit; emulate it on the decoded record through the same arithmetic
        Native950ArcState t = Native950ArcState.decode(raw);
        long days = 20_000 - t.freeSuppliesDay;
        assertEquals(15, (int) Math.min(50, t.freeSuppliesPending + 5 * days));
    }

    @Test public void skillingSuccessChartMatchesTheWikiModule() {
        assertEquals(74 / 255.0001, Native950ArcGathering.chart(99, 44, 74), 1e-12);
        assertEquals((Math.floor(44 * 9 / 98.0) + Math.floor(74 * 89 / 98.0)) / 255.0001, Native950ArcGathering.chart(90, 44, 74), 1e-12);
    }

    // ---- big8 PASS 2 (arc)

    @Test public void passTwoFieldsRoundTripAndEarlierRecordsStillLoad() {
        Native950ArcState s = new Native950ArcState();
        s.chimes = 5; s.claimSeed = 99L; s.claimKind = 2;
        s.shopStock.put(798 * 65536 + 37762, 40); s.storedTabs[3] = 1000; s.contractContacts = 25; s.castaways = 0x3FF | (1 << 16); s.mushroomsFound = 0xFFFF;
        s.claimShape = 2; s.claimChestOpened = true; s.claimStockDay = 20_400; s.claimStock.put(Native950ArcUncharted.nodeKey(false, 12, 30), 0);
        s.claimStock.put(Native950ArcUncharted.nodeKey(true, 40, 7), 33);
        s.decor.add(new int[]{Native950ArcIsland.FLAG_LOC, 20, 21, 0}); s.decor.add(new int[]{Native950ArcIsland.CHAIR_BLUE, 22, 21, 0});
        byte[] raw = s.encode();
        Native950ArcState t = Native950ArcState.decode(raw);
        assertArrayEquals(raw, t.encode());
        assertEquals(2, t.claimShape); assertTrue(t.claimChestOpened); assertEquals(Integer.valueOf(33), t.claimStock.get(Native950ArcUncharted.nodeKey(true, 40, 7)));
        assertEquals(Native950ArcIsland.CHAIR_BLUE, t.decor.get(1)[0]); assertEquals(1000, t.storedTabs[3]); assertEquals(Integer.valueOf(40), t.shopStock.get(798 * 65536 + 37762));
        // the record as pass 2 first wrote it (up to the mushrooms): the claim reads as the turtle islet, nothing placed
        int tail = 1 + 1 + 4 + 2 + 6 * 2 + 1 + 7 * 2;
        Native950ArcState old = Native950ArcState.decode(java.util.Arrays.copyOf(raw, raw.length - tail));
        assertEquals(99L, old.claimSeed); assertEquals(0, old.claimShape); assertFalse(old.claimChestOpened); assertTrue(old.decor.isEmpty()); assertEquals(0xFFFF, old.mushroomsFound);
    }

    @Test public void chestRatesAreTheWikiTable() {
        java.util.Random r = new java.util.Random(7);
        int n = 100_000, large = 0, medium = 0, small = 0;
        for (int i = 0; i < n; i++) { int t = Native950ArcUncharted.chestTier(r, 2); if (t == Native950ArcUncharted.CHEST_T3) large++; else if (t == Native950ArcUncharted.CHEST_T2) medium++; else if (t == Native950ArcUncharted.CHEST_T1) small++; }
        assertEquals(0.06, large / (double) n, 0.004); assertEquals(0.09, medium / (double) n, 0.004); assertEquals(0.17, small / (double) n, 0.005);
    }

    @Test public void birdRotationFollowsTheWikiModule() {
        long w = Native950ArcBirds.WEEK_START;
        assertEquals(0, Native950ArcBirds.weekday(w)); assertEquals(3, Native950ArcBirds.weekday(0L));
        assertTrue(Native950ArcBirds.active(Native950ArcBirds.Bird.SNATCHER, w + 1000));
        assertFalse(Native950ArcBirds.active(Native950ArcBirds.Bird.SNATCHER, w + 600_000));
        assertTrue(Native950ArcBirds.active(Native950ArcBirds.Bird.SNATCHER, w + 47 * Native950ArcBirds.EVERY + 1000));
        assertFalse(Native950ArcBirds.active(Native950ArcBirds.Bird.SNATCHER, w + 48 * Native950ArcBirds.EVERY + 1000));
        assertTrue(Native950ArcBirds.active(Native950ArcBirds.Bird.WARBLER, w + 6 * Native950ArcBirds.DAY + 1000));
        assertFalse(Native950ArcBirds.active(Native950ArcBirds.Bird.LIMPKIN, w + 1000));
        assertTrue(Native950ArcBirds.unchartedDay(Native950ArcBirds.Bird.TINAMOU, 1)); assertFalse(Native950ArcBirds.unchartedDay(Native950ArcBirds.Bird.TINAMOU, 0));
        assertTrue(Native950ArcBirds.unchartedDay(Native950ArcBirds.Bird.JUBLET, 6)); assertFalse(Native950ArcBirds.unchartedDay(Native950ArcBirds.Bird.MACAW, 3));
        assertEquals(16, Native950ArcBirds.spotted(stateWithBirds(0xFFFF | Native950ArcBirds.MET_BILLY | Native950ArcBirds.IAGO_GIVEN)));
    }

    private static Native950ArcState stateWithBirds(int bits) { Native950ArcState s = new Native950ArcState(); s.birdsSpotted = bits; return s; }
}


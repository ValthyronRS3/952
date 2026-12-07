package com.rs.game.player.client;

import org.junit.Test;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import static org.junit.Assert.*;

/** BIG8P2 dnd: the pure rules pass 2 added (wiki formulas, schedules, tables). No cache, no world. */
public class Native950DndPass2Test {
    static long utc(int y, int m, int d, int h, int mi) { return ZonedDateTime.of(y, m, d, h, mi, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli(); }

    @Test public void supplyRunsEveryTwelveHoursForTwentyMinutes() {
        assertEquals(Long.MIN_VALUE, Native950DndSupplyRun.runAt(utc(2026, 9, 29, 0, 4)));
        assertNotEquals(Long.MIN_VALUE, Native950DndSupplyRun.runAt(utc(2026, 9, 29, 0, 5)));
        assertNotEquals(Long.MIN_VALUE, Native950DndSupplyRun.runAt(utc(2026, 9, 29, 12, 24)));
        assertEquals(Long.MIN_VALUE, Native950DndSupplyRun.runAt(utc(2026, 9, 29, 12, 25)));
        assertEquals(60_000L, Native950DndSupplyRun.untilNext(utc(2026, 9, 29, 12, 4)));
        // wiki: s x (L^2/2 - L + 50); 10 supplies at 99 = 48,515
        assertEquals(48_515.0, Native950DndSupplyRun.xp(10, 99), 1e-9);
        assertEquals(49.5, Native950DndSupplyRun.xp(1, 1), 1e-9);
    }

    @Test public void herbyWerbyTablesAreCompleteAndMonotoneAtTheLevelSteps() {
        assertEquals(120, Native950DndHerbyWerby.TAKE_XP.length);
        assertEquals(14, Native950DndHerbyWerby.takeXp(1), 1e-9);
        assertEquals(889.2, Native950DndHerbyWerby.takeXp(99), 1e-9);
        assertEquals(1482, Native950DndHerbyWerby.takeXp(120), 1e-9);
        assertEquals(36.9, Native950DndHerbyWerby.takeXp(36), 1e-9);      // interpolated wiki gap
        assertEquals(444.6, Native950DndHerbyWerby.burnHerbloreXp(99), 1e-9); // the wiki's 99 row
        assertEquals(555.7, Native950DndHerbyWerby.burnHerbloreXp(105), 1e-9);
        assertEquals(126.7, Native950DndHerbyWerby.burnFiremakingXp(99), 1e-9);
        assertEquals(107.6, Native950DndHerbyWerby.burnFiremakingXp(83), 1e-9);
        assertEquals(11, Native950DndHerbyWerby.PLANTS.length);
        int bugged = 0; for (int[] p : Native950DndHerbyWerby.PLANTS) bugged += p[6];
        assertEquals("exactly one never-corrupting cluster (wiki)", 1, bugged);
    }

    @Test public void trollRepairSuccessChart() {
        // Module:Skilling success chart: (floor(low(99-L)/98) + floor(high(L-1)/98)) x 10000 / 2550001
        assertEquals(103 * 10000.0 / 2550001, Native950DndTrollRepair.chance(1, 0), 1e-12);
        double late = Native950DndTrollRepair.chance(50, 950), early = Native950DndTrollRepair.chance(50, 0);
        assertTrue("success falls after 9 minutes", late < early);
        assertEquals(Math.min(1, (Math.floor(84 * 49 / 98.0) + Math.floor(359 * 49 / 98.0)) * 10000.0 / 2550001), early, 1e-12);
    }

    @Test public void effigyAndDragonkinXp() {
        assertEquals(10740, Native950DndEffigy.dragonkinXp(com.rs.game.player.Skills.PRAYER, 60), 1e-9);
        assertEquals(48029, Native950DndEffigy.dragonkinXp(com.rs.game.player.Skills.PRAYER, 99), 1e-9);
        assertEquals(600_000, Native950DndEffigy.FULL_TENTHS);
        for (Native950DndEffigy.Effigy e : Native950DndEffigy.Effigy.values()) assertEquals(4, e.skills.length);
    }

    @Test public void jadinkoRewardFormula() {
        assertEquals(2 * 99 * 99 - 4 * 99 + 200, Native950DndJadinko.rewardXp(99), 1e-9);
        assertEquals(10, Native950DndJadinko.REGULAR.length);
        assertEquals(10, Native950DndJadinko.REGULAR_VARBITS.length);
        assertEquals(3, Native950DndJadinko.GOD_VARBITS.length);
    }

    @Test public void wispsTranslateTheWikiPinsIntoTheGrove() {
        for (int[][] colour : Native950DndWisps.PINS) for (int[] pin : colour)
            assertTrue("pin " + pin[0] + "," + pin[1], Native950DndWisps.inGrove(Native950DndWisps.game(pin)));
        assertEquals(5, Native950DndWisps.CATCHABLE.length);
    }

    @Test public void guthixianCacheRewards() {
        // Module:Chart data/guthixian cache: XP per point at 35 = 47, 50 = 104, 99 = 367 (= cache enum 9394)
        assertEquals(65, Native950DndGuthixianCache.XP_PER_POINT.length);
        assertEquals(0, Native950DndGuthixianCache.xpPerPoint(34));
        assertEquals(47, Native950DndGuthixianCache.xpPerPoint(35));
        assertEquals(104, Native950DndGuthixianCache.xpPerPoint(50));
        assertEquals(367, Native950DndGuthixianCache.xpPerPoint(99));
        assertEquals(367, Native950DndGuthixianCache.xpPerPoint(120));
        assertEquals(36_700, Native950DndGuthixianCache.rewardXp(99, 100), 1e-9);
        assertEquals(36_700, Native950DndGuthixianCache.rewardXp(99, 140), 1e-9); // 100-point cap
        // benefits: points / 20 minutes, at most 5; outfit: 0.5% a point
        assertEquals(60_000L, Native950DndGuthixianCache.boostMillis(20));
        assertEquals(300_000L, Native950DndGuthixianCache.boostMillis(100));
        assertEquals(0.5, Native950DndGuthixianCache.outfitChance(100), 1e-12);
        assertEquals(0.4, Native950DndGuthixianCache.outfitChance(80), 1e-12);
        int ancient = 0, confused = 0, enraged = 0;
        for (Object[] row : Native950DndGuthixianCache.AUTOMATONS) {
            if (row[0] == Native950DndGuthixianCache.Kind.ANCIENT) ancient++;
            if (row[0] == Native950DndGuthixianCache.Kind.CONFUSED) confused++;
            if (row[0] == Native950DndGuthixianCache.Kind.ENRAGED) enraged++;
        }
        assertEquals("wiki: eight ancient, two confused, two enraged", "8/2/2", ancient + "/" + confused + "/" + enraged);
    }

    @Test public void trackerClocks() {
        assertEquals(1, Native950DndTrackerVars.ticksToMinutes(1));
        assertEquals(1, Native950DndTrackerVars.ticksToMinutes(100));
        assertEquals(2, Native950DndTrackerVars.ticksToMinutes(101));
        assertEquals(7, Native950DndTrackerVars.cap(9, 3));
        assertEquals(0, Native950DndTrackerVars.cap(-4, 3));
    }
}

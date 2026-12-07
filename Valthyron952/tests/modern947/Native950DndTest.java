package com.rs.game.player.client;

import org.junit.Test;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.*;

/** BIG8 dnd: the Distractions and Diversions core (reset clock, tag-90 codec) and the pure wiki formulas. */
public class Native950DndTest {
    static long utc(int y, int m, int d, int h) { return ZonedDateTime.of(y, m, d, h, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli(); }

    @Test public void weeklyResetIsWednesdayMidnightUtc() {
        long tuesdayLate = utc(2026, 9, 29, 23), wednesday = utc(2026, 9, 30, 0);
        assertEquals(Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, tuesdayLate) + 1, Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, wednesday));
        assertEquals(Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, wednesday), Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, utc(2026, 10, 6, 23)));
        assertEquals(3_600_000L, Native950Dnd.untilReset(Native950Dnd.Period.WEEKLY, tuesdayLate));
    }

    @Test public void dailyAndMonthlyResets() {
        assertEquals(Native950Dnd.periodIndex(Native950Dnd.Period.DAILY, utc(2026, 9, 27, 23)) + 1, Native950Dnd.periodIndex(Native950Dnd.Period.DAILY, utc(2026, 9, 28, 0)));
        assertEquals(Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, utc(2026, 12, 31, 23)) + 1, Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, utc(2027, 1, 1, 0)));
        assertEquals(3_600_000L, Native950Dnd.untilReset(Native950Dnd.Period.MONTHLY, utc(2026, 9, 30, 23)));
    }

    @Test public void stateCodecRoundTripsAndToleratesGarbage() {
        Map<String, Long> m = new TreeMap<>();
        m.put("penguins.points", 250L); m.put("star.buffMs", 900_000L); m.put("tears.xp", Long.MAX_VALUE);
        assertEquals(m, Native950Dnd.decode(Native950Dnd.encode(m)));
        assertNull(Native950Dnd.encode(new TreeMap<>()));
        assertTrue(Native950Dnd.decode(new byte[]{1, 0, 5, 0}).isEmpty());
        assertTrue(Native950Dnd.decode(new byte[]{2, 0, 0}).isEmpty());
    }

    @Test public void wikiFormulas() {
        assertEquals(8.0 * (50 * 50 - 100 + 100), Native950DndTrollInvasion.bookXp(50, 1000), 1e-9);
        assertEquals(6.0 * 30, Native950DndTearsOfGuthix.xpPerTear(99, false), 1e-9);
        assertEquals(6.0 * 50, Native950DndTearsOfGuthix.xpPerTear(99, true), 1e-9);
        assertEquals(270.4, Native950DndEvilTree.bonfireXp(120), 1e-9);
        assertEquals(9125, Native950DndSkeletalHorror.slayerXp(72), 1e-9);
        assertEquals(10000, Native950DndSkeletalHorror.prayerXp(99), 1e-9);
        assertEquals(6966, Native950DndGiantOyster.fishXp(99));
        assertEquals(2124, Native950DndGiantOyster.farmXp(97));
        assertEquals(150 + 50 * 9, Native950DndShootingStar.Star.layerTicks(1));
    }

    @Test public void starAndTreeTablesMatchTheWiki() {
        assertEquals(10, Native950DndShootingStar.SWING_XP.length - 1);
        assertEquals(739.5, Native950DndShootingStar.SWING_XP[10], 1e-9);
        assertEquals(112907, Native950DndShootingStar.STAR[1]);
        assertEquals(131939, Native950DndShootingStar.STAR[10]);
        assertEquals(7, Native950DndEvilTree.TYPES.length);
        assertEquals(730, Native950DndEvilTree.TYPES[6].nurtureXp, 1e-9);
        assertEquals(162.5, Native950DndEvilTree.TYPES[6].treeXp, 1e-9);
    }

    @Test public void penguinWeekIsDeterministicAndBalanced() {
        int[][] a = Native950DndPenguins.choose(3000), b = Native950DndPenguins.choose(3000);
        assertArrayEquals(a[0], b[0]);
        int ones = 0; for (int i : a[0]) if (Native950DndPenguins.SPAWNS.get(i).points == 1) ones++;
        assertEquals(5, ones);
        assertEquals(11, a[0].length);
    }

    @Test public void circusRotationAndTrackerEntries() {
        assertEquals(0, Native950DndCircus.cityFor(utc(2026, 3, 25, 1)));
        assertEquals(12, Native950DndCircus.cityFor(utc(2026, 3, 25, 1) + 12 * 7 * Native950Dnd.DAY_MS));
        assertEquals(0, Native950DndCircus.cityFor(utc(2026, 3, 25, 1) + 13 * 7 * Native950Dnd.DAY_MS));
        assertNotNull(Native950DndTracker.entry("tears"));
        assertEquals(Native950Dnd.Period.MONTHLY, Native950DndTracker.entry("statues").period);
        assertEquals(2, Native950DndTracker.entry("agoroth").limit);
    }
}

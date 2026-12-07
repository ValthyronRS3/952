package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * SKILLS15 thieving: cache-free regressions - the tag-390 codec (lock-outs and hanky points), the Thieves' Guild formulas
 * against the RS3 wiki tables ("Thieves' Guild/Training", "Hanky points", "Coshing volunteer"), the Wednesday 00:00 UTC
 * hanky week, and the Pyramid Plunder tables ("Pyramid Plunder" #Rooms, #Experience, #Damage).
 */
public class Native950ThievingSkills15Test {
    private Player p; private EmbeddedChannel c;
    @Before public void setup() { c = new EmbeddedChannel(); p = Player.createNative950("thieving-skills15", new WorldTile(3217, 3258, 0), c); p.setActive(true); }
    @After public void close() { c.finishAndReleaseAll(); }

    @Test public void freshPlayerHasEmptyState() {
        Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
        assertFalse(s.foreign); assertEquals(0, s.flags); assertEquals(0, s.hanky); assertEquals(0, s.redeemed); assertEquals(-1, s.redeemedWeek);
        for (int i = 0; i < 8; i++) { assertEquals(0, s.clanStrikes[i]); assertEquals(0L, s.clanUnlock[i]); }
        assertNull(Native950FeatureState.stored(p).get(Native950ThievingSkills15State.TAG));
    }
    @Test public void tag390RoundTripsEveryField() {
        Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
        s.flags = Native950ThievingSkills15State.PP_TALKED | Native950ThievingSkills15Guild.GUILD_TALKED;
        s.clanStrikes[2] = 2; s.clanUnlock[5] = 123_456_789_012L; s.clanDecay[7] = 42L;
        s.floorTicks[0] = 200; s.floorTicks[3] = 7;
        s.islandCatches[1] = 3; s.islandUnlock[0] = 99L; s.islandDecay[1] = 5L;
        s.hanky = 60; s.redeemed = 44; s.redeemedWeek = 3029;
        Native950ThievingSkills15State.write(p, s);
        Native950ThievingSkills15State.State back = Native950ThievingSkills15State.read(p);
        assertFalse(back.foreign);
        assertEquals(s.flags, back.flags); assertEquals(2, back.clanStrikes[2]); assertEquals(123_456_789_012L, back.clanUnlock[5]); assertEquals(42L, back.clanDecay[7]);
        assertEquals(200, back.floorTicks[0]); assertEquals(7, back.floorTicks[3]); assertEquals(3, back.islandCatches[1]); assertEquals(99L, back.islandUnlock[0]); assertEquals(5L, back.islandDecay[1]);
        assertEquals(60, back.hanky); assertEquals(44, back.redeemed); assertEquals(3029, back.redeemedWeek);
        assertEquals(1 + 4 + 8 * 17 + 4 * 4 + 2 * 17 + 12, Native950FeatureState.stored(p).get(Native950ThievingSkills15State.TAG).length);
    }
    @Test public void unknownVersionOrTruncatedFieldIsForeignAndNeverOverwritten() {
        Native950FeatureState.put(p, Native950ThievingSkills15State.TAG, new byte[]{9, 1, 2, 3});
        Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
        assertTrue(s.foreign); assertEquals(0, s.hanky);
        s.hanky = 50; Native950ThievingSkills15State.write(p, s);
        assertArrayEquals(new byte[]{9, 1, 2, 3}, Native950FeatureState.stored(p).get(Native950ThievingSkills15State.TAG));
        Native950FeatureState.put(p, Native950ThievingSkills15State.TAG, new byte[]{1, 0, 0, 0});
        assertTrue(Native950ThievingSkills15State.read(p).foreign);
    }
    @Test public void setFlagIsIdempotent() {
        Native950ThievingSkills15State.setFlag(p, Native950ThievingSkills15State.PP_TALKED);
        byte[] once = Native950FeatureState.stored(p).get(Native950ThievingSkills15State.TAG);
        Native950ThievingSkills15State.setFlag(p, Native950ThievingSkills15State.PP_TALKED);
        assertArrayEquals(once, Native950FeatureState.stored(p).get(Native950ThievingSkills15State.TAG));
        assertEquals(Native950ThievingSkills15State.PP_TALKED, Native950ThievingSkills15State.flags(p));
    }

    // ------------------------------------------------------------------ Thieves' Guild formulas
    /** Wiki "Thieves' Guild/Training" #Pickpocketing "Experience per Pickpocket by level" (sample rows). */
    @Test public void volunteerExperienceMatchesTheWikiTable() {
        int[][] rows = {{1, 13}, {2, 27}, {10, 131}, {30, 351}, {34, 388}, {50, 513}, {67, 603}, {70, 615}, {85, 653}, {92, 660}, {97, 660}, {99, 660}};
        for (int[] r : rows) assertEquals("level " + r[0], r[1], Native950ThievingSkills15Guild.volunteerXpTenths(r[0]));
    }
    /** Wiki "Thieves' Guild/Training" #Blackjacking and "Coshing volunteer" (x 2.7). */
    @Test public void coshingExperienceMatchesTheWikiTable() {
        int[][] rows = {{40, 1187}, {45, 1291}, {50, 1385}, {60, 1543}, {70, 1661}, {80, 1740}, {90, 1780}, {99, 1782}};
        for (int[] r : rows) assertEquals("level " + r[0], r[1], Native950ThievingSkills15Guild.coshXpTenths(r[0]));
    }
    /** Wiki "Hanky points": "4 x (10 + floor(thieving_level/9))" and the experience table's rows. */
    @Test public void hankyCapAndWeeklyExperienceFollowTheWikiTable() {
        assertEquals(44, Native950ThievingSkills15Guild.maxPoints(9)); assertEquals(48, Native950ThievingSkills15Guild.maxPoints(18)); assertEquals(60, Native950ThievingSkills15Guild.maxPoints(50));
        assertEquals(76, Native950ThievingSkills15Guild.maxPoints(85)); assertEquals(84, Native950ThievingSkills15Guild.maxPoints(99)); assertEquals(84, Native950ThievingSkills15Guild.maxPoints(120));
        assertEquals(40, Native950ThievingSkills15Guild.maxPoints(1));
        assertEquals(10080, Native950ThievingSkills15Guild.weeklyXp(99)); assertEquals(2700, Native950ThievingSkills15Guild.weeklyXp(50)); assertEquals(176, Native950ThievingSkills15Guild.weeklyXp(9));
        assertEquals(1092, Native950ThievingSkills15Guild.weeklyXp(30)); assertEquals(7448, Native950ThievingSkills15Guild.weeklyXp(85)); assertEquals(10080, Native950ThievingSkills15Guild.weeklyXp(120));
        assertEquals(160, Native950ThievingSkills15Guild.weeklyXp(1)); // APPROX extension: the level-9 rate (4 XP a point) on 40 points
        assertEquals(27000, Native950ThievingSkills15Guild.claimXpTenths(60, 50)); assertEquals(4500, Native950ThievingSkills15Guild.claimXpTenths(10, 50));
        assertEquals(100800, Native950ThievingSkills15Guild.claimXpTenths(84, 99)); assertEquals(1200, Native950ThievingSkills15Guild.claimXpTenths(1, 99));
    }
    /** "resets on Wednesdays at 00:00 UTC": Tue 6 Oct 2026 23:59 and Wed 7 Oct 2026 00:00 are different weeks; Wed and the following Tue the same. */
    @Test public void hankyWeeksTurnOverOnWednesdayMidnightUtc() {
        long wed = 1_791_331_200_000L; // 2026-10-07T00:00:00Z
        assertNotEquals(Native950ThievingSkills15Guild.weekOf(wed - 1), Native950ThievingSkills15Guild.weekOf(wed));
        assertEquals(Native950ThievingSkills15Guild.weekOf(wed), Native950ThievingSkills15Guild.weekOf(wed + 6 * 86_400_000L + 86_399_999L));
        assertNotEquals(Native950ThievingSkills15Guild.weekOf(wed), Native950ThievingSkills15Guild.weekOf(wed + 7 * 86_400_000L));
        assertEquals(Native950ThievingSkills15Guild.weekOf(wed) + 1, Native950ThievingSkills15Guild.weekOf(wed + 7 * 86_400_000L));
    }
    @Test public void regionalMusicNamesForThePyramidAndTheGuildCopies() {
        assertEquals("Tomb Raider", Native950ThievingSkills15Guild.areaMusic(7749)); assertEquals("Tomb Raider", Native950ThievingSkills15Guild.areaMusic(7750));
        assertEquals("Thieves' Guild IV", Native950ThievingSkills15Guild.areaMusic(19034)); assertEquals("Thieves' Guild I", Native950ThievingSkills15Guild.areaMusic(18524));
        assertEquals("Thieves' Guild II", Native950ThievingSkills15Guild.areaMusic(19036)); assertEquals("Thieves' Guild III", Native950ThievingSkills15Guild.areaMusic(18522));
        assertNull(Native950ThievingSkills15Guild.areaMusic(12850));
        assertEquals(19034, new WorldTile(4768, 5792, 0).getRegionId()); assertEquals(18524, new WorldTile(4664, 5902, 0).getRegionId());
        assertEquals(19036, new WorldTile(4768, 5918, 0).getRegionId()); assertEquals(18522, new WorldTile(4640, 5792, 0).getRegionId());
    }
    @Test public void guildGeometryIndexesAndDoorSides() {
        assertEquals(0, Native950ThievingSkills15Guild.chestIndex(135674)); assertEquals(5, Native950ThievingSkills15Guild.chestIndex(135679)); assertEquals(-1, Native950ThievingSkills15Guild.chestIndex(135667));
        assertEquals(0, Native950ThievingSkills15Guild.doorIndex(135667)); assertEquals(3, Native950ThievingSkills15Guild.doorIndex(135670)); assertEquals(-1, Native950ThievingSkills15Guild.doorIndex(135674));
        assertFalse(Native950ThievingSkills15Guild.south(2)); assertTrue(Native950ThievingSkills15Guild.south(3));
        // a north cell door (wall rotation 3) faces the corridor to its south; a south cell door (rotation 1) faces north
        com.rs.game.WorldObject north = new com.rs.game.WorldObject(135667, 0, 3, 4776, 5789, 0), south = new com.rs.game.WorldObject(135670, 0, 1, 4776, 5786, 0);
        assertTrue(Native950ThievingSkills15Guild.outside(north).matches(new WorldTile(4776, 5788, 0)));
        assertTrue(Native950ThievingSkills15Guild.outside(south).matches(new WorldTile(4776, 5787, 0)));
        assertEquals(8, Native950ThievingSkills15Guild.npcIds().length); assertEquals(15, Native950ThievingSkills15Guild.objectIds().length);
        assertTrue(Native950ThievingSkills15Guild.authoredRow(11282, 4762, 5796, 0)); assertFalse(Native950ThievingSkills15Guild.authoredRow(11282, 4762, 5796, 1));
    }

    // ------------------------------------------------------------------ Pyramid Plunder tables
    /** Wiki "Pyramid Plunder": rooms need 21 + 10 per room; the XP columns; damage 1,1,1,1,1.5,1.5,2,3% of maximum life points. */
    @Test public void pyramidPlunderTablesMatchTheWiki() {
        for (int room = 1; room <= 8; room++) assertEquals(21 + 10 * (room - 1), Native950ThievingPyramidPlunder.level(room));
        assertEquals(91, Native950ThievingPyramidPlunder.level(8));
        assertArrayEquals(new int[]{20, 30, 50, 70, 100, 150, 225, 275}, Native950ThievingPyramidPlunder.CHECK_XP);
        assertArrayEquals(new int[]{60, 90, 150, 215, 300, 450, 675, 825}, Native950ThievingPyramidPlunder.SEARCH_XP);
        assertArrayEquals(new int[]{40, 60, 100, 140, 200, 300, 450, 550}, Native950ThievingPyramidPlunder.CHARMED_XP);
        assertArrayEquals(new int[]{40, 60, 100, 140, 200, 300, 450, 500}, Native950ThievingPyramidPlunder.CHEST_XP);
        assertArrayEquals(new int[]{20, 30, 50, 70, 100, 150, 225, 275}, Native950ThievingPyramidPlunder.STRENGTH_XP);
        assertArrayEquals(new int[]{40, 60, 100, 140, 200, 300, 450}, Native950ThievingPyramidPlunder.DOOR_XP);
        assertArrayEquals(new int[]{10, 10, 10, 10, 15, 15, 20, 30}, Native950ThievingPyramidPlunder.DAMAGE_PERMILLE);
        assertEquals(500, Native950ThievingPyramidPlunder.ROUND_TICKS);
        for (int i = 0; i < 8; i++) {
            Native950ThievingPyramidPlunder.Room r = Native950ThievingPyramidPlunder.ROOMS[i];
            assertEquals(i + 1, r.number); assertEquals(4, r.doors.length); assertEquals(4, r.traps.length);
            assertTrue("room " + r.number + " urns", r.urns.length >= 12 && r.urns.length <= 13);
            assertTrue("room " + r.number + " arrival inside its box", r.contains(r.arrival.getX(), r.arrival.getY()));
            assertTrue(Native950ThievingPyramidPlunder.inPyramid(r.arrival));
        }
        assertNotNull(Native950ThievingPyramidPlunder.ROOMS[7].engraved); assertNull(Native950ThievingPyramidPlunder.ROOMS[0].engraved);
        assertEquals(2, Native950ThievingPyramidPlunder.ROOMS[6].hidden.length); assertEquals(2, Native950ThievingPyramidPlunder.ROOMS[7].hidden.length);
        assertTrue(Native950ThievingPyramidPlunder.inLobby(Native950ThievingPyramidPlunder.LOBBY)); assertFalse(Native950ThievingPyramidPlunder.inPyramid(Native950ThievingPyramidPlunder.OUTSIDE));
    }
    /** Wiki "Thieving" #Lock-out period: the eight clans, the two Arc islands, 20 and 5 minutes, two minutes of logged-in ticks. */
    @Test public void lockOutConstantsMatchTheWiki() {
        assertEquals(8, Native950ThievingSkills15LockOut.CLANS.length); assertEquals(8, Native950ThievingSkills15LockOut.CLAN_STRUCTS.length);
        assertEquals(20 * 60_000L, Native950ThievingSkills15LockOut.CLAN_LOCK_MS); assertEquals(5 * 60_000L, Native950ThievingSkills15LockOut.ISLAND_LOCK_MS);
        assertEquals(200, Native950ThievingSkills15LockOut.FLOOR_LOCK_TICKS); assertEquals(30_000L, Native950ThievingSkills15LockOut.ALERT_MS);
        assertTrue(Native950ThievingSkills15LockOut.inCastle(new WorldTile(3284, 3929, 0))); assertFalse(Native950ThievingSkills15LockOut.inCastle(new WorldTile(3222, 3222, 0)));
    }
}

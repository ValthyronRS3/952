package com.rs.game.player.client;

import com.rs.game.route.Flags;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Round 7 stream {@code reach}: the counter rule of {@link Native950NpcReach} on synthetic collision, so
 * each clause is pinned independently of the 950 map (the acceptance proves it on the real Varrock West
 * booths and the Grand Exchange desk).
 *
 * <p>Layout: the NPC stands at (10,10); the counter candidate at (11,10); the player at (12,10). The
 * clip array is the route finder's graph-local one (base 0,0).</p>
 */
public class Native950NpcReachTest {

    private static int[][] open() { return new int[128][128]; }

    private static boolean exits(int[][] clip, int px, int py, int nx, int ny, int size) {
        return new Native950NpcReach.CounterStrategy(nx, ny, size).canExit(px, py, 1, clip, 0, 0);
    }

    @Test public void bankBoothBetweenIsReachable() {
        int[][] clip = open();
        clip[11][10] = Flags.OBJ | Flags.OBJ_BLOCKSWALK_ALTERNATIVE; // booth 782: OBJ, no OBJ_BLOCKSFLY
        assertTrue(exits(clip, 12, 10, 10, 10, 1));
        assertFalse("no booth on the west side", exits(clip, 8, 10, 10, 10, 1));
        clip[9][10] = Flags.OBJ;
        assertTrue("a booth on the west side", exits(clip, 8, 10, 10, 10, 1));
    }

    @Test public void exchangeDeskFloorDecorationIsACounter() {
        int[][] clip = open();
        clip[10][11] = Flags.FLOORDECO_BLOCKSWALK; // the Grand Exchange desk ring
        assertTrue("player north of the NPC", exits(clip, 10, 12, 10, 10, 1));
        clip[10][9] = Flags.FLOORDECO_BLOCKSWALK;
        assertTrue("player south of the NPC", exits(clip, 10, 8, 10, 10, 1));
        clip[9][10] = Flags.FLOORDECO_BLOCKSWALK;
        assertTrue("player west of the NPC", exits(clip, 8, 10, 10, 10, 1));
    }

    @Test public void projectileBlockingObjectIsNotACounter() {
        int[][] clip = open();
        clip[11][10] = Flags.OBJ | Flags.OBJ_BLOCKSFLY; // a wall-like solid (a bookcase, a pillar)
        assertFalse(exits(clip, 12, 10, 10, 10, 1));
    }

    @Test public void impassableFloorIsNotACounter() {
        int[][] clip = open();
        clip[11][10] = Flags.FLOOR_BLOCKSWALK | Flags.OBJ; // water or void under an object
        assertFalse(exits(clip, 12, 10, 10, 10, 1));
    }

    @Test public void openFloorTwoTilesAwayIsNotReach() {
        // Nothing between: the player must walk up and touch the NPC, exactly as before.
        assertFalse(exits(open(), 12, 10, 10, 10, 1));
    }

    @Test public void touchingIsStillReach() {
        assertTrue(exits(open(), 11, 10, 10, 10, 1));
        assertFalse("diagonal contact never counts", exits(open(), 11, 11, 10, 10, 1));
    }

    @Test public void aWallOnTheLineRefuses() {
        int[][] clip = open();
        clip[11][10] = Flags.OBJ;
        clip[12][10] = Flags.WALLOBJ_WEST; // wall on the player's side of the counter
        assertFalse(exits(clip, 12, 10, 10, 10, 1));
        clip[12][10] = 0; clip[11][10] = Flags.OBJ | Flags.WALLOBJ_WEST_BLOCKSWALK_ALTERNATIVE;
        assertFalse("wall on the NPC's side of the counter", exits(clip, 12, 10, 10, 10, 1));
        clip[11][10] = Flags.OBJ; clip[10][10] = Flags.WALLOBJ_EAST;
        assertFalse("wall on the NPC's own tile edge", exits(clip, 12, 10, 10, 10, 1));
        clip[10][10] = Flags.WALLOBJ_NORTH;
        assertTrue("a wall on another edge is irrelevant (the Varrock booths carry a north wall)", exits(clip, 12, 10, 10, 10, 1));
    }

    @Test public void diagonalAndFartherAreRefused() {
        int[][] clip = open();
        clip[11][11] = Flags.OBJ;
        assertFalse("across a corner", exits(clip, 12, 12, 10, 10, 1));
        clip[11][10] = Flags.OBJ; clip[12][10] = Flags.OBJ;
        assertFalse("two counter tiles between", exits(clip, 13, 10, 10, 10, 1));
    }

    @Test public void unloadedMapIsNeverACounter() {
        int[][] clip = open();
        clip[11][10] = -1;
        assertFalse(exits(clip, 12, 10, 10, 10, 1));
        assertFalse(Native950NpcReach.counter(-1));
    }

    @Test public void largeNpcUsesAnyOverlappingLane() {
        int[][] clip = open();
        // A 2x2 NPC at (10,10)-(11,11); counter column x=12 only in lane y=11.
        clip[12][11] = Flags.OBJ;
        assertTrue(exits(clip, 13, 11, 10, 10, 2));
        assertFalse("lane y=10 has no counter", exits(clip, 13, 10, 10, 10, 2));
    }

    @Test public void veteranCapeDayCount() {
        long day = 86_400_000L, now = 1_790_000_000_000L; // 22 Sep 2026-ish
        assertEquals(Long.MIN_VALUE, Native950NpcAnswers.daysUntilFiveYears(0, now));
        assertEquals(Long.MIN_VALUE, Native950NpcAnswers.daysUntilFiveYears(now + day, now));
        long fresh = Native950NpcAnswers.daysUntilFiveYears(now, now);
        assertTrue("a new account has about five years to go: " + fresh, fresh >= 1826 && fresh <= 1827);
        assertEquals(0, Native950NpcAnswers.daysUntilFiveYears(now - 6 * 366 * day, now));
        assertEquals(1, Native950NpcAnswers.daysUntilFiveYears(now - (fresh - 1) * day, now));
    }

    @Test public void signpostDirections() {
        assertTrue(Native950Signposts.direction("South-west:"));
        assertTrue(Native950Signposts.direction("North:"));
        assertFalse(Native950Signposts.direction("South-west"));
        assertFalse(Native950Signposts.direction("Read"));
        assertFalse(Native950Signposts.direction(null));
    }
}

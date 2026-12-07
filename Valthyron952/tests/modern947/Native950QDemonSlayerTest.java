package com.rs.game.player.client;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QDemonSlayer.*;
import static org.junit.Assert.*;

/**
 * Demon Slayer (key 2) rules that need no cache: the legal rows (every row the module writes, nothing else), the trial and
 * skeleton transitions, the cultist rows, Gideon's multi-NPC table (19501) and the scroll multiloc (91692) against the
 * stages, and the Trial of Faith's invisible path (the wiki's 3 N, 2 E, 3 N, 2 W, 1 S, 2 W, 4 N and the transcript's
 * sixteen spoken directions).
 */
public final class Native950QDemonSlayerTest {
    private final Native950QDemonSlayer q = new Native950QDemonSlayer();

    @Test public void legalRowsAreExactlyTheWrittenOnes() {
        for (int stage : new int[]{0, STARTED, TRIALS_PASSED, BARRIER_BROKEN, SILVERLIGHT_CLAIMED, DELRITH_SLAIN, COMPLETE}) {
            assertTrue(q.legal(stage, 0));
            assertFalse(q.legal(stage, 1));
        }
        assertFalse("5 is never written", q.legal(5, 0));
        assertFalse(q.legal(10, 0));
        assertFalse(q.legal(-1, 0));
        // stage 2: any two trials, kill counts 0..9 without the Body bit, 10 only with it
        assertTrue(q.legal(SPIRITS, 0));
        assertTrue(q.legal(SPIRITS, MIND | FAITH));
        assertTrue(q.legal(SPIRITS, MIND | (9 << BODY_SHIFT)));
        assertTrue(q.legal(SPIRITS, BODY | (10 << BODY_SHIFT)));
        assertFalse("all three trials are stage 3", q.legal(SPIRITS, MIND | FAITH | BODY | (10 << BODY_SHIFT)));
        assertFalse("the Body bit needs ten kills", q.legal(SPIRITS, BODY));
        assertFalse("ten kills need the Body bit", q.legal(SPIRITS, 10 << BODY_SHIFT));
        assertFalse("more than ten skeletons", q.legal(SPIRITS, 11 << BODY_SHIFT));
        assertFalse("unknown bits", q.legal(SPIRITS, 0x80));
        // stage 7: 0..9 cultists; the summoning only after the ninth
        for (int k = 0; k <= CULTISTS; k++) assertTrue(q.legal(SCROLL_READ, k));
        assertTrue(q.legal(SCROLL_READ, CULTISTS | DENATH_SEEN));
        assertFalse(q.legal(SCROLL_READ, 10));
        assertFalse(q.legal(SCROLL_READ, 8 | DENATH_SEEN));
        assertFalse(q.legal(SCROLL_READ, 0x20));
    }

    @Test public void trialsAndSkeletonsReachStageThree() {
        assertArrayEquals(new int[]{SPIRITS, MIND}, afterTrial(0, MIND));
        assertArrayEquals(new int[]{SPIRITS, MIND | FAITH}, afterTrial(MIND, FAITH));
        int flags = MIND | FAITH;
        for (int kill = 1; kill < SKELETONS; kill++) {
            int[] next = afterSkeleton(flags);
            assertArrayEquals(new int[]{SPIRITS, MIND | FAITH | (kill << BODY_SHIFT)}, next);
            assertTrue(q.legal(next[0], next[1]));
            flags = next[1];
        }
        assertArrayEquals("the tenth skeleton passes the last trial", new int[]{TRIALS_PASSED, 0}, afterSkeleton(flags));
        // the Body first: the tenth kill leaves stage 2 with the Body bit and ten kills
        int[] bodyFirst = afterSkeleton(9 << BODY_SHIFT);
        assertArrayEquals(new int[]{SPIRITS, BODY | (10 << BODY_SHIFT)}, bodyFirst);
        assertTrue(q.legal(bodyFirst[0], bodyFirst[1]));
        assertArrayEquals(new int[]{TRIALS_PASSED, 0}, afterTrial(bodyFirst[1] | MIND, FAITH));
        for (int[] row : new int[][]{afterTrial(0, FAITH), afterTrial(BODY | (10 << BODY_SHIFT), MIND)}) assertTrue(q.legal(row[0], row[1]));
    }

    @Test public void gideonAndTheScrollFollowTheCacheTables() {
        // multi-NPC 19501: 0-5 and 8-9 -> 19502, 6-7 hidden; multiloc 91692: 6-7 -> the scroll
        int[] multi = {GIDEON, GIDEON, GIDEON, GIDEON, GIDEON, GIDEON, -1, -1, GIDEON, GIDEON};
        int[] loc = {-1, -1, -1, -1, -1, -1, SCROLL, SCROLL, -1, -1};
        for (int stage = 0; stage <= COMPLETE; stage++) {
            assertEquals("Gideon at stage " + stage, multi[stage] == GIDEON, gideonInChurch(stage));
            assertEquals("scroll at stage " + stage, loc[stage] == SCROLL, scrollDrawn(stage));
        }
    }

    @Test public void theInvisiblePathIsTheWikis() {
        int[][] path = Native950QDemonSlayerSilverlight.PATH;
        assertEquals(18, path.length);
        StringBuilder moves = new StringBuilder();
        for (int i = 1; i < path.length; i++) {
            int dx = path[i][0] - path[i - 1][0], dy = path[i][1] - path[i - 1][1];
            assertEquals("one orthogonal step at " + i, 1, Math.abs(dx) + Math.abs(dy));
            moves.append(dy > 0 ? 'N' : dy < 0 ? 'S' : dx > 0 ? 'E' : 'W');
        }
        assertEquals("3 north, 2 east, 3 north, 2 west, 1 south, 2 west, 4 north", "NNNEENNNWWSWWNNNN", moves.toString());
        List<String> spoken = new ArrayList<>();
        for (int i = 1; i <= 15; i++) spoken.add(Native950QDemonSlayerSilverlight.direction(path[i], path[i + 1]));
        assertEquals("the transcript's directions after 'Step into the chasm.'", "[Step north., Step north., Step east., Step east., Step north., Step north., Step north., "
                + "Step west., Step west., Step south., Step west., Step west., Step north., Step north., Step north.]", spoken.toString());
        for (int i = 1; i < path.length - 1; i++) assertTrue("path tile " + i + " is in the chasm", Native950QDemonSlayerSilverlight.chasm(path[i][0], path[i][1]));
        assertFalse("the step is outside the chasm", Native950QDemonSlayerSilverlight.chasm(path[0][0], path[0][1]));
        assertFalse("the far ledge is outside the chasm", Native950QDemonSlayerSilverlight.chasm(path[17][0], path[17][1]));
    }

    @Test public void onlyThePathAdvances() {
        int[][] path = Native950QDemonSlayerSilverlight.PATH;
        for (int i = 0; i + 1 < path.length; i++)
            assertEquals(i + 1, Native950QDemonSlayerSilverlight.advance(i, path[i + 1][0], path[i + 1][1], path[i][0], path[i][1]));
        // a run covers two path tiles in one tick
        assertEquals(5, Native950QDemonSlayerSilverlight.advance(3, path[5][0], path[5][1], path[3][0], path[3][1]));
        // two tiles ahead without running (a teleport of one tile further) is a fall; so is any tile off the path
        assertEquals(-1, Native950QDemonSlayerSilverlight.advance(3, 2591, 5997, 2592, 5997));
        assertEquals(-1, Native950QDemonSlayerSilverlight.advance(0, 2593, 5995, 2592, 5994));
        assertEquals(-1, Native950QDemonSlayerSilverlight.advance(-1, path[1][0], path[1][1], path[0][0], path[0][1]));
        assertEquals("nothing after the ledge", -1, Native950QDemonSlayerSilverlight.advance(17, 2590, 6004, 2590, 6003));
        // walking back along the path is off it
        assertEquals(-1, Native950QDemonSlayerSilverlight.advance(4, path[3][0], path[3][1], path[4][0], path[4][1]));
    }
}

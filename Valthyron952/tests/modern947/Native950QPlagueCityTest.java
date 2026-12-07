package com.rs.game.player.client;

import org.junit.Test;

import static com.rs.game.player.client.Native950QPlagueCity.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Plague City's pure rules (no cache): the legal rows and the varp 2387 varbits each stage publishes. */
public class Native950QPlagueCityTest {
    private static final int[] STAGES = {0, STARTED, MASK, SOFTEN, 4, 5, 6, SOFT, SEWER, ROPE, GRILL_OFF, CITY, BOOK, RETURNED, PARENTS, MILLI_TOLD,
            DOOR_TRIED, ANNOUNCED, NOTE, CURED, WARRANT, INSIDE, UNLOCKED, FREED, COMPLETE};

    @Test public void everyStageIsLegalWithoutFlagsAndStagesAreMonotonicInsideTheCacheRange() {
        int previous = -1;
        for (int s : STAGES) {
            assertTrue("stage " + s, rows(s, 0));
            assertTrue("monotonic at " + s, s > previous);
            assertTrue("inside [0, 29] at " + s, s >= 0 && s <= COMPLETE);
            previous = s;
        }
    }

    @Test public void onlyTheDocumentedFlagsAreLegal() {
        assertTrue(rows(SEWER, GRILL_TRIED));
        assertTrue(rows(COMPLETE, SCROLL_READ));
        for (int s : STAGES) {
            for (int f = 1; f < 64; f++) {
                boolean expected = s == SEWER && f == GRILL_TRIED || s == COMPLETE && f == SCROLL_READ;
                assertEquals("row " + s + "/" + f, expected, rows(s, f));
            }
        }
        for (int s = 0; s <= 40; s++) {
            boolean used = false;
            for (int u : STAGES) used |= u == s;
            if (!used) assertFalse("unused stage " + s, rows(s, 0));
        }
    }

    @Test public void theCacheVarbitsFollowTheStage() {
        for (int s : STAGES) {
            assertEquals("Edmond below at " + s, s >= SEWER && s < COMPLETE ? 1 : 0, edmondBelowValue(s));
            assertEquals("hole at " + s, s >= SEWER ? 1 : 0, holeDugValue(s));
            assertEquals("Elena freed at " + s, s >= FREED ? 1 : 0, elenaFreedValue(s));
            assertEquals("grill at " + s, s >= GRILL_OFF ? 2 : s == ROPE ? 1 : 0, grillValue(s));
        }
        // a malformed row is shown as the started value: nothing below ground, the grill in place, Elena in her cell
        assertEquals(0, edmondBelowValue(STARTED) + holeDugValue(STARTED) + elenaFreedValue(STARTED) + grillValue(STARTED));
    }
}

package com.rs.game.player.client;

import org.junit.Test;

import static org.junit.Assert.*;

/** Imp Catcher's pure rules without a cache: the per-imp flag packing, the legal rows, the race schedule. */
public class Native950QImpCatcherTest {
    private final Native950QImpCatcher q = new Native950QImpCatcher();

    @Test public void fieldsPackThreeBitsPerImpInFlagsOrder() {
        int f = 0;
        f = Native950QImpCatcher.with(f, Native950QImpCatcher.PHLEG, 2);
        f = Native950QImpCatcher.with(f, Native950QImpCatcher.CHOL, 3);
        f = Native950QImpCatcher.with(f, Native950QImpCatcher.MELAN, 4);
        f = Native950QImpCatcher.with(f, Native950QImpCatcher.SANG, 5);
        assertEquals(2 | 3 << 3 | 4 << 6 | 5 << 9, f);
        for (int imp = 0; imp < Native950QImpCatcher.IMPS; imp++) assertEquals(imp + 2, Native950QImpCatcher.field(f, imp));
        assertEquals(0, Native950QImpCatcher.field(Native950QImpCatcher.with(f, Native950QImpCatcher.CHOL, 0), Native950QImpCatcher.CHOL));
        assertEquals(5, Native950QImpCatcher.field(Native950QImpCatcher.with(f, Native950QImpCatcher.CHOL, 0), Native950QImpCatcher.SANG));
        assertTrue("the four fields stay inside bits 0-11", (f >>> Native950QImpCatcher.IMP_BITS) == 0);
    }

    @Test public void legalRowsAreExactlyTheWrittenOnes() {
        assertTrue(q.legal(0, 0));
        assertFalse(q.legal(0, 1));
        assertTrue(q.legal(Native950QImpCatcher.COMPLETE, 0));
        assertFalse(q.legal(Native950QImpCatcher.COMPLETE, 5));
        assertFalse(q.legal(3, 0));
        int legalStarted = 0;
        for (int f = 0; f < 1 << 13; f++) {
            boolean expected = (f >>> 12) == 0;
            for (int imp = 0; imp < 4 && expected; imp++) {
                int v = Native950QImpCatcher.field(f, imp);
                expected = v == 0 || v == 3 || v == 4 || v == 5 || v == 2 && imp != Native950QImpCatcher.MELAN;
            }
            assertEquals("flags " + f, expected, q.legal(Native950QImpCatcher.STARTED, f));
            if (expected) legalStarted++;
        }
        assertEquals("5 x 5 x 4 x 5 started rows", 5 * 5 * 4 * 5, legalStarted);
        assertFalse(q.legal(Native950QImpCatcher.STARTED, -1));
    }

    @Test public void frameworkBitOnlyAtTheCompletedStage() {
        // legalRow needs the catalogue (completed()); here the rule is checked on legal alone: DELIVERED is never a quest flag.
        assertFalse(q.legal(Native950QImpCatcher.STARTED, Native950QuestRewards.DELIVERED));
        assertFalse(q.legal(Native950QImpCatcher.COMPLETE, Native950QuestRewards.DELIVERED));
    }

    @Test public void theImpTiresSoARunnerCanWin() {
        int[] legs = Native950QImpCatcherRace.IMP_LEG_TICKS;
        assertEquals(Native950QImpCatcherRace.TOTAL, legs.length);
        int total = 0;
        for (int i = 0; i < legs.length; i++) { total += legs[i]; if (i > 0) assertTrue("never speeds up", legs[i] >= legs[i - 1]); }
        assertTrue("starts fast", legs[0] <= 3);
        assertEquals(100, total);
        assertEquals(Native950QImpCatcherRace.TOTAL - 1, Native950QImpCatcherRace.IMP_COUNT.length);
        assertEquals(4, Native950QImpCatcherRace.CHECKPOINTS.length);
    }
}

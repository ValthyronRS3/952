package com.rs.game.player.client;

import org.junit.Test;

import static com.rs.game.player.client.Native950QShieldOfArrav.*;
import static org.junit.Assert.*;

/**
 * Shield of Arrav rules that need no cache: every legal (stage, flags) row the module writes, the gang-flag
 * dependencies, and the rows the malformed-row policy must refuse.
 */
public class Native950QShieldOfArravTest {
    private final Native950QShieldOfArrav q = new Native950QShieldOfArrav();

    @Test public void stagesBeforeJoiningCarryNoFlags() {
        for (int s = 0; s <= STRAVEN_TASK; s++) {
            assertTrue("stage " + s + " flags 0", q.legal(s, 0));
            for (int f = 1; f <= ALL_FLAGS; f++) assertFalse("stage " + s + " flags " + f, q.legal(s, f));
        }
    }

    @Test public void gangFlagsFollowTheQuickGuideOrder() {
        int[] walk = {0, HALF_PAID, CHARLIE, CHARLIE | KATRINE_TASK, CHARLIE | KATRINE_TASK | BLACK_ARM | CURRENT_BLACK_ARM, CHARLIE | KATRINE_TASK | BLACK_ARM};
        for (int f : walk) assertTrue("stage 6 flags " + f, q.legal(PHOENIX, f));
        assertFalse("paid half and told", q.legal(PHOENIX, HALF_PAID | CHARLIE));
        assertFalse("Katrine's task before Charlie", q.legal(PHOENIX, KATRINE_TASK));
        assertFalse("initiated without the task", q.legal(PHOENIX, CHARLIE | BLACK_ARM));
        assertFalse("allegiance without initiation", q.legal(PHOENIX, CHARLIE | KATRINE_TASK | CURRENT_BLACK_ARM));
        assertFalse("an unknown bit", q.legal(PHOENIX, 32));
    }

    @Test public void completedRowsKeepTheAllegianceButNeverAHalfPayment() {
        assertTrue(q.legal(COMPLETE, 0));
        assertTrue(q.legal(COMPLETE, CHARLIE | KATRINE_TASK | BLACK_ARM));
        assertTrue(q.legal(COMPLETE, CHARLIE | KATRINE_TASK | BLACK_ARM | CURRENT_BLACK_ARM));
        assertFalse(q.legal(COMPLETE, HALF_PAID));
        assertFalse(q.legal(COMPLETE + 1, 0));
        assertFalse(q.legal(-1, 0));
        int[] done = q.completedState();
        assertEquals(COMPLETE, done[0]);
        assertTrue("the tooling's completed row is legal", q.legal(done[0], done[1] & ~Native950QuestRewards.DELIVERED));
        assertTrue("DELIVERED is set on the tooling row", (done[1] & Native950QuestRewards.DELIVERED) != 0);
    }

    @Test public void everyConsistentWordIsExactlyTheDependencyClosure() {
        int legal = 0;
        for (int f = 0; f <= ALL_FLAGS; f++) if (consistent(f)) legal++;
        // 0, HALF, CHARLIE, CHARLIE|KATRINE, +BLACK_ARM, +CURRENT
        assertEquals(6, legal);
    }
}

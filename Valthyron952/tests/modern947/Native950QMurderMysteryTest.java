package com.rs.game.player.client;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static com.rs.game.player.client.Native950QMurderMystery.*;
import static org.junit.Assert.*;

/**
 * Murder Mystery rules that need no cache: the legal (stage, flags) rows (every row a playthrough writes is legal, the
 * evidence flags only in their wiki order), the suspect tables (thread colour from the transcript's trouser lines, silver
 * item / dusted form / print ids in suspect order), and the murderer pick folding any source value into the six suspects.
 */
public final class Native950QMurderMysteryTest {
    private final Native950QMurderMystery q = new Native950QMurderMystery();

    @Test public void everyPlaythroughRowIsLegal() {
        for (int m = 0; m < SUSPECTS; m++) {
            int[] path = {m, m | THREAD, m | THREAD | SALESMAN_TOLD, m | THREAD | SALESMAN_TOLD | asked(m), m | THREAD | SALESMAN_TOLD | asked(m) | PROOF,
                    m | THREAD | SALESMAN_TOLD | asked(m) | PROOF | HANDED};
            for (int f : path) assertTrue("started row " + f, q.legal(STARTED, f));
            int all = m | SALESMAN_TOLD;
            for (int s = 0; s < SUSPECTS; s++) all |= asked(s);
            assertTrue("every Sinclair asked", q.legal(STARTED, all));
            assertTrue("completed keeps the murderer", q.legal(COMPLETE, m));
        }
        assertTrue(q.legal(0, 0));
    }

    @Test public void evidenceOnlyInOrder() {
        assertFalse("no row before the start carries flags", q.legal(0, 1));
        assertFalse("a seventh suspect", q.legal(STARTED, 6) || q.legal(STARTED, 7) || q.legal(COMPLETE, 6));
        assertFalse("asked before the salesman", q.legal(STARTED, BOB | asked(BOB)));
        assertFalse("proof without asking the murderer", q.legal(STARTED, BOB | SALESMAN_TOLD | asked(CAROL) | PROOF));
        assertFalse("handed without the thread", q.legal(STARTED, BOB | SALESMAN_TOLD | asked(BOB) | PROOF | HANDED));
        assertFalse("handed without the proof", q.legal(STARTED, BOB | THREAD | HANDED));
        assertFalse("no bit above the layout", q.legal(STARTED, BOB | 1 << FLAG_BITS));
        assertFalse("completed carries only the murderer", q.legal(COMPLETE, BOB | THREAD));
        assertFalse("no stage between started and completed", q.legal(3, 0) || q.legal(-1, 0));
        assertFalse("the framework bit is not a quest flag", q.legal(STARTED, BOB | Native950QuestRewards.DELIVERED));
    }

    @Test public void suspectTables() {
        assertArrayEquals(new String[]{"Anna", "Bob", "Carol", "David", "Elizabeth", "Frank"}, NAMES);
        // Transcript: Anna/David green, Bob/Carol red, Elizabeth/Frank blue (each "the same material as my trousers")
        assertArrayEquals(new int[]{THREAD_GREEN, THREAD_RED, THREAD_RED, THREAD_GREEN, THREAD_BLUE, THREAD_BLUE}, THREAD_OF);
        assertArrayEquals(new int[]{1808, 1809, 1810}, new int[]{THREAD_RED, THREAD_GREEN, THREAD_BLUE});
        Set<Integer> ids = new HashSet<>();
        for (int i = 0; i < SUSPECTS; i++) {
            assertEquals(1796 + 2 * i, SILVER[i]);
            assertEquals(1816 + i, PRINTS[i]);
            assertEquals(i, silverIndex(SILVER[i]));
            assertEquals(i, dustedIndex(SILVER[i] + 1));
            assertEquals(i, printIndex(PRINTS[i]));
            assertTrue(ids.add(BARRELS[i]) && ids.add(SITES[i]));
        }
        assertEquals(-1, silverIndex(DAGGER));
        assertEquals(-1, printIndex(KILLERS_PRINT));
        for (int id = FIRST_QUEST_ITEM; id <= LAST_QUEST_ITEM; id++) assertTrue(questItem(id));
        assertFalse(questItem(POT_OF_FLOUR) || questItem(EMPTY_POT) || questItem(COINS));
    }

    @Test public void theMurdererPickIsFoldedIntoTheSix() {
        for (int v : new int[]{-13, -1, 0, 5, 6, 99, Integer.MAX_VALUE, Integer.MIN_VALUE}) {
            int m = Math.floorMod(v, SUSPECTS);
            assertTrue(m >= 0 && m < SUSPECTS);
            assertTrue(q.legal(STARTED, m));
        }
    }
}

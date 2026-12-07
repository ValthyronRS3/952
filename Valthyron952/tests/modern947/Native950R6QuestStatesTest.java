package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Pure rules of the round-6 quests, without a cache: the legal saved rows of Ernest the Chicken (varp 2183,
 * started 1 / completed 3) and Gertrude's Cat (varp 2175, started 1 / completed 6), the strict treatment of
 * every other row, the save-codec validation of their rows, and the Draynor Manor lever rule against the
 * wiki's published solution (every crossing it makes is open; door 2 never opens; door 9 opens in exactly
 * the solution's final state).
 */
public class Native950R6QuestStatesTest {
    private Player player;
    private EmbeddedChannel channel;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("r6-quest-states", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
    }
    @After public void teardown() { channel.finishAndReleaseAll(); }

    @Test public void ernestLegalRowsFollowTheCacheThresholds() {
        assertTrue(Native950ErnestTheChicken.legal(0, 0));
        assertEquals(0, Native950ErnestTheChicken.status(0, 0));
        for (int stage : new int[]{1, 2}) for (int flags : new int[]{0, 1}) {
            assertTrue(Native950ErnestTheChicken.legal(stage, flags));
            assertEquals(1, Native950ErnestTheChicken.status(stage, flags));
            assertEquals(stage, Native950ErnestTheChicken.publishedStage(stage, flags));
        }
        for (int flags : new int[]{0, 2}) { assertTrue(Native950ErnestTheChicken.legal(3, flags)); assertEquals(2, Native950ErnestTheChicken.status(3, flags)); }
    }
    @Test public void ernestMalformedRowsAreNeverComplete() {
        int[][] bad = {{0, 1}, {1, 2}, {2, 3}, {3, 1}, {3, 3}, {4, 0}, {9, 2}, {100, 0}};
        for (int[] row : bad) {
            assertFalse(row[0] + "/" + row[1], Native950ErnestTheChicken.legal(row[0], row[1]));
            assertTrue(Native950ErnestTheChicken.status(row[0], row[1]) != 2);
            assertTrue(Native950ErnestTheChicken.publishedStage(row[0], row[1]) < 3);
        }
    }
    @Test public void gertrudeLegalRowsFollowTheCacheThresholds() {
        int[][] good = {{0, 0}, {1, 0}, {2, 0}, {2, 4}, {3, 0}, {4, 0}, {4, 1}, {4, 2}, {4, 3}, {5, 0}, {5, 8}, {6, 0}};
        for (int[] row : good) {
            assertTrue(row[0] + "/" + row[1], Native950GertrudesCat.legal(row[0], row[1]));
            assertEquals(row[0] == 0 ? 0 : row[0] == 6 ? 2 : 1, Native950GertrudesCat.status(row[0], row[1]));
            assertEquals(row[0], Native950GertrudesCat.publishedStage(row[0], row[1]));
        }
    }
    @Test public void gertrudeMalformedRowsAreNeverComplete() {
        int[][] bad = {{0, 4}, {1, 1}, {2, 1}, {3, 4}, {4, 4}, {5, 1}, {6, 1}, {6, 8}, {7, 0}};
        for (int[] row : bad) {
            assertFalse(row[0] + "/" + row[1], Native950GertrudesCat.legal(row[0], row[1]));
            assertTrue(Native950GertrudesCat.status(row[0], row[1]) != 2);
            assertTrue(Native950GertrudesCat.publishedStage(row[0], row[1]) < 6);
        }
    }
    @Test public void savedRowsSurviveTheValidator() {
        Native950QuestProgress.set(player, Native950ErnestTheChicken.QUEST_KEY, 2, 1);
        Native950QuestProgress.set(player, Native950GertrudesCat.QUEST_KEY, 4, 3);
        int[] snapshot = Native950QuestProgress.snapshot(player);
        assertArrayEquals(new int[]{5, 2, 1, 52, 4, 3}, snapshot);
        assertArrayEquals(snapshot, Native950QuestProgress.validateSnapshot(snapshot.clone()));
    }

    // ---- the lever puzzle ----------------------------------------------------------------------------
    private static final int A = 1, B = 2, C = 4, D = 8, E = 16, F = 32;
    private static int[] door(int number) { return Native950ErnestTheChicken.DOORS[number - 1]; }
    private static boolean open(int levers, int number) { return Native950ErnestTheChicken.open(levers, door(number)); }

    @Test public void theWikiCheatSheetWorksDoorByDoor() {
        int s = 0;
        for (int d = 1; d <= 9; d++) assertFalse("all levers down: door " + d, open(s, d));
        s |= A | B;                      assertTrue(open(s, 1));                                   // A, B up; door 1
        s |= D;                          assertTrue(open(s, 1));                                   // D up; door 1 back
        s &= ~(A | B);                   assertTrue(open(s, 3)); assertTrue(open(s, 4)); assertTrue(open(s, 5));
        s |= E | F;                      assertTrue(open(s, 6)); assertTrue(open(s, 7));           // E, F up; doors 6, 7
        s |= C;                          assertTrue(open(s, 7)); assertTrue(open(s, 6));           // C up; doors 7, 6
        s &= ~E;                         assertTrue(open(s, 6)); assertTrue(open(s, 8)); assertTrue(open(s, 3));
        assertTrue("door 9 at the end of the published solution", open(s, 9));
        assertEquals(C | D | F, s);
    }
    @Test public void doorTwoNeverOpensAndDoorNineOnlyInTheSolutionState() {
        for (int s = 0; s < 64; s++) {
            assertFalse("door 2 in state " + s, open(s, 2));
            assertEquals("door 9 in state " + s, s == (C | D | F), open(s, 9));
        }
    }
    @Test public void doorTableIsTheWikiNumbering() {
        int[] ids = {144, 2373, 145, 140, 143, 138, 137, 2374, 141};
        for (int n = 1; n <= 9; n++) { assertEquals(n, door(n)[0]); assertEquals(ids[n - 1], door(n)[1]); }
    }
}

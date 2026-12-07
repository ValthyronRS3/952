package com.rs.game.player.client;

import com.rs.game.WorldTile;
import org.junit.Test;

import static com.rs.game.player.client.Native950QDragonSlayer.*;
import static org.junit.Assert.*;

/**
 * Dragon Slayer rules that need no cache: the legal (stage, flags) rows, the flag bit layout, the wall-door sides the maze
 * doors pass between, and the one-way exit doors' inner side.
 */
public final class Native950QDragonSlayerTest {
    private final Native950QDragonSlayer q = new Native950QDragonSlayer();

    @Test public void stagesAndFlags() {
        assertTrue(q.legal(0, 0));
        assertFalse("nothing is flagged before the briefing", q.legal(0, TOLD_SHIP));
        assertTrue(q.legal(STARTED, 0)); assertFalse(q.legal(STARTED, TOLD_MELZAR));
        assertTrue(q.legal(OZIACH_TASK, 0)); assertFalse(q.legal(OZIACH_TASK, NED_ASKED));
        for (int s = BRIEFED; s <= NED_ABOARD; s++) {
            assertTrue(q.legal(s, 0)); assertTrue(q.legal(s, EARLY));
            assertFalse("a second repair only happens after the wreck", q.legal(s, REPAIRED_AGAIN));
            assertFalse("the secret door is found on Crandor", q.legal(s, SECRET_DOOR));
        }
        assertTrue(q.legal(ON_CRANDOR, EARLY | REPAIRED_AGAIN)); assertTrue(q.legal(ON_CRANDOR, EARLY | SECRET_DOOR));
        assertFalse("the passage and a second voyage exclude each other", q.legal(ON_CRANDOR, REPAIRED_AGAIN | SECRET_DOOR));
        // after the wreck the ship can be repaired and sailed again at 8, 9 and 10 - never together with the passage
        for (int s = ON_CRANDOR; s <= COMPLETE; s++) {
            assertTrue(q.legal(s, EARLY | SECRET_DOOR)); assertTrue(q.legal(s, EARLY | REPAIRED_AGAIN));
            assertFalse("the passage and a second voyage exclude each other", q.legal(s, REPAIRED_AGAIN | SECRET_DOOR));
        }
        assertFalse(q.legal(11, 0)); assertFalse(q.legal(-1, 0)); assertFalse(q.legal(BRIEFED, -1));
        assertFalse("bit 13 and above are never written", q.legal(BRIEFED, 1 << 13));
        assertEquals("flags stay inside bits 0-12 (bit 30 is the framework's)", 0, (EARLY | REPAIRED_AGAIN | SECRET_DOOR) & ~((1 << 13) - 1));
        assertEquals(DOOR_BOMB | DOOR_SILK | DOOR_CAGE | DOOR_BOWL, DOOR_ITEMS);
        assertEquals("every flag is its own bit", 13, Integer.bitCount(EARLY | REPAIRED_AGAIN | SECRET_DOOR));
    }

    @Test public void wallDoorSides() {
        tile(2896, 9589, 0, across(2897, 9589, 0, 0)); // west edge
        tile(2895, 9586, 2, across(2895, 9585, 2, 1)); // north edge
        tile(2913, 9584, 0, across(2912, 9584, 0, 2)); // east edge
        tile(2929, 9651, 0, across(2929, 9652, 0, 3)); // south edge
        for (int[] door : COLOURED_DOORS) {
            WorldTile[] s = sides(door);
            assertEquals(1, Math.abs(s[0].getX() - s[1].getX()) + Math.abs(s[0].getY() - s[1].getY()));
            assertTrue("every coloured door names its own key", door[5] >= KEY_RED && door[5] <= KEY_GREEN && door[0] - RED_DOOR == door[5] - KEY_RED);
        }
        for (int[] door : EXIT_DOORS) assertEquals("exit doors lead west out of the maze rooms", door[1] - 1, sides(door)[1].getX());
    }

    private static void tile(int x, int y, int plane, WorldTile t) { assertEquals(x + "," + y + "," + plane, t.getX() + "," + t.getY() + "," + t.getPlane()); }

    @Test public void climbsAndDrops() {
        for (int[] climb : CLIMBS) assertTrue("every climb lands on its own plane band", climb[7] == 0 ? climb[5] > 9600 : climb[5] < 9600);
        for (int[] climb : CLIMBS) assertNotEquals("the outside trapdoor only opens from below", TRAPDOOR, climb[0]);
        for (int[] drop : KEY_DROPS) assertTrue(drop[1] >= KEY_RED && drop[1] <= KEY_GREEN);
        assertEquals(6, KEY_DROPS.length);
    }
}

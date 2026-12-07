package com.rs.game.player.client;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Kerapac visuals (BOSSES10 visuals pass): the pure wall geometry and the id table (cache facts are pinned by the acceptance). */
public final class Native950BKerapacVisualsTest {
    static final int MIN_X = 334, MIN_Y = 142, MAX_X = 366, MAX_Y = 177;

    @Test public void theWallFrontIsTheDamageBandsFrontEveryStep() {
        for (int side = 0; side < 4; side++)
            for (int advanced = 0; advanced <= 30; advanced++) {
                int front = Native950BKerapacVisuals.front(side, advanced, MIN_X, MIN_Y, MAX_X, MAX_Y);
                for (int lane : Native950BKerapacVisuals.lanes(side, MIN_X, MIN_Y, MAX_X, MAX_Y)) {
                    int[] t = Native950BKerapacVisuals.boltTile(side, lane, front);
                    if (t[0] < MIN_X || t[0] > MAX_X || t[1] < MIN_Y || t[1] > MAX_Y) continue;
                    assertTrue("bolt on the damaging band side " + side + " step " + advanced,
                            Native950BKerapacMechanics.inWall(side, advanced, t[0], t[1], MIN_X, MIN_Y, MAX_X, MAX_Y));
                }
            }
    }

    @Test public void boltsLeaveVisualGaps() {
        List<Integer> northSouth = Native950BKerapacVisuals.lanes(0, MIN_X, MIN_Y, MAX_X, MAX_Y);
        List<Integer> eastWest = Native950BKerapacVisuals.lanes(1, MIN_X, MIN_Y, MAX_X, MAX_Y);
        assertEquals(11, northSouth.size());
        assertEquals(12, eastWest.size());
        for (int i = 1; i < northSouth.size(); i++) assertEquals(Native950BKerapacVisuals.BOLT_SPACING, northSouth.get(i) - northSouth.get(i - 1));
        assertTrue("gaps between the 2-tile bolts", Native950BKerapacVisuals.BOLT_SPACING > 2);
    }

    @Test public void idTableKeepsTheGradedRoles() {
        // CACHE-PROVEN (Beasts ability-guide structs 45412-45415, param 4835/4836)
        assertEquals(34198, Native950BKerapacVisuals.SEQ_SHATTER);
        assertEquals(34193, Native950BKerapacVisuals.SEQ_SLAM);
        assertEquals(34197, Native950BKerapacVisuals.SEQ_LIGHTNING);
        assertEquals(34201, Native950BKerapacVisuals.SEQ_OVERCHARGE);
        assertEquals(34218, Native950BKerapacVisuals.SEQ_OVERCHARGE_EFFECT);
        assertEquals(7497, Native950BKerapacVisuals.SPOT_OVERCHARGE);
        // INFERRED: every NPC sequence stays inside Kerapac's own block 34184-34201
        Set<Integer> seen = new HashSet<Integer>();
        for (int seq : Native950BKerapacVisuals.npcSequences()) {
            assertTrue("in Kerapac's block: " + seq, seq >= 34184 && seq <= 34201);
            assertTrue("one role per sequence: " + seq, seen.add(seq));
        }
        assertEquals(10, seen.size());
        assertEquals(12, Native950BKerapacMechanics.A.constant("entranceTicks"));
    }
}

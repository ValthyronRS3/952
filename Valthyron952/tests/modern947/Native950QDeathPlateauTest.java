package com.rs.game.player.client;

import com.rs.game.WorldTile;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static com.rs.game.player.client.Native950QDeathPlateau.*;
import static org.junit.Assert.*;

/**
 * Death Plateau rules that need no cache: every (stage, flags) row the module writes is legal and nothing else is, the
 * flag packing round-trips, the stage values are exactly the resting values of the cache's Sabbot multi-NPC, the supply
 * run and lamp ids follow the wiki's versions, and the tunnel's obstacle table is well formed.
 */
public final class Native950QDeathPlateauTest {
    private final Native950QDeathPlateau q = new Native950QDeathPlateau();

    @Test public void stagesAreTheSabbotRestingValues() {
        int[] expected = {0, 5, 10, 15, 30, 35, 40, 45, 50, 55, 60};
        assertArrayEquals(expected, RESTING);
        for (int stage = 0; stage <= 127; stage++) {
            boolean resting = false; for (int v : RESTING) resting |= v == stage;
            assertEquals("stage " + stage, resting || stage == COMPLETE, q.legal(stage, 0));
        }
        assertFalse("20 and 25 hide Sabbot and are never written", q.legal(20, 0) || q.legal(25, 0));
    }

    @Test public void flagsOnlyWhereTheyMeanSomething() {
        for (int stage : new int[]{0, STARTED, SABBOT_HELPED, BOOTS, SPIKED, SURVEY, SURVEY_READ}) {
            assertFalse("no sandwiches before the cavern at " + stage, q.legal(stage, SANDWICHES));
            assertFalse(q.legal(stage, 1 << 20));
        }
        for (int stage : new int[]{WALL_MINED, MET_MAP, MAP_ANGRY, MAP_KILLED}) {
            assertTrue(q.legal(stage, 0)); assertTrue(q.legal(stage, SANDWICHES));
            assertFalse("no lamps or runs before completion at " + stage, q.legal(stage, withRuns(0, 1)) || q.legal(stage, withQuestLamps(0, 1)));
            assertTrue("the tunnel crossings paid, from the cavern on, at " + stage, q.legal(stage, SANDWICHES | TUNNEL_MASK));
        }
        for (int stage : new int[]{0, STARTED, SABBOT_HELPED, BOOTS, SPIKED, SURVEY, SURVEY_READ}) assertFalse("no tunnel XP before the cavern", q.legal(stage, 1 << TUNNEL_SHIFT));
        assertTrue(q.legal(COMPLETE, SANDWICHES | TUNNEL_MASK | withQuestLamps(0, 3)));
        assertTrue(q.legal(COMPLETE, SANDWICHES | withQuestLamps(0, 3)));
        assertTrue(q.legal(COMPLETE, withRunLamps(withRuns(SANDWICHES, 5), 5, 3)));
        assertFalse("six runs", q.legal(COMPLETE, withRuns(0, 6)));
        assertFalse("lamps rubbed from a run not yet delivered", q.legal(COMPLETE, withRunLamps(withRuns(0, 1), 2, 1)));
        assertFalse("bits above the tunnel crossings", q.legal(COMPLETE, 1 << (TUNNEL_SHIFT + TUNNEL_CROSSINGS)));
        assertEquals("the tunnel bits sit right above the run lamps", 0, TUNNEL_MASK & (SANDWICHES | QUEST_LAMPS_MASK | RUNS_MASK | RUN_LAMPS_MASK));
        assertTrue("inside the module's bits 0-29", TUNNEL_MASK >>> 30 == 0);
        assertFalse(q.legal(70, 0)); assertFalse(q.legal(-5, 0));
    }

    @Test public void flagPackingRoundTrips() {
        int flags = SANDWICHES;
        for (int run = 1; run <= MAX_RUNS; run++) {
            flags = withRuns(flags, run);
            flags = withRunLamps(flags, run, run % 4);
            assertEquals(run, runs(flags));
        }
        for (int run = 1; run <= MAX_RUNS; run++) assertEquals(run % 4, runLampsRubbed(flags, run));
        flags = withQuestLamps(flags, 2);
        assertEquals(2, questLampsRubbed(flags));
        assertEquals(SANDWICHES, flags & SANDWICHES);
        assertTrue("everything stays inside bits 0-16", (flags & ~((1 << 17) - 1)) == 0);
        assertTrue(q.legal(COMPLETE, flags));
    }

    @Test public void runIdsFollowTheWikiVersions() {
        assertEquals(23091, supplies(1)); assertEquals(23095, supplies(5));
        assertEquals(23086, runLamp(1)); assertEquals(23090, runLamp(5));
        assertEquals(0, Native950QDeathPlateauLamps.run(QUEST_LAMP));
        assertEquals(3, Native950QDeathPlateauLamps.run(runLamp(3)));
        assertEquals(100, Native950QDeathPlateauLamps.xp(QUEST_LAMP), 0);
        assertEquals(180, Native950QDeathPlateauLamps.xp(runLamp(5)), 0);
        assertArrayEquals(new int[]{10, 12, 14, 16, 18}, RUN_COMBAT);
    }

    @Test public void obstacleTableIsWellFormed() {
        Set<String> seen = new HashSet<>();
        Set<Integer> routes = new HashSet<>();
        double routeXp = 0;
        for (Obstacle o : OBSTACLES) {
            assertTrue("one row per object tile", seen.add(o.id + "@" + o.x + "," + o.y + "," + o.plane));
            assertFalse("two distinct stand tiles", o.a.matches(o.b));
            assertTrue("stand tiles beside the obstacle (the stepping stones span six tiles)", near(o.a, o) && near(o.b, o));
            assertTrue("a route crossing pays 8 once, anything else nothing", o.xp == (o.route >= 0 ? CROSSING_XP : 0));
            assertTrue("a jump down is never a paying crossing", o.id != CLIFF_DOWN || o.route < 0);
            if (o.route >= 0) assertTrue("each route crossing once, 0-5", o.route < TUNNEL_CROSSINGS && routes.add(o.route));
            if (!o.oneWay) assertEquals("two-way obstacles stay on their plane", o.a.getPlane(), o.b.getPlane());
            assertTrue(o.to(o.a).matches(o.b) && o.to(o.b).matches(o.a));
        }
        // the wiki route: cliff down, gap, crevice, rope swing, stepping stones, gap, cliffside = 48 XP
        for (int[] step : new int[][]{{CLIFF_DOWN, 3406, 4281}, {GAP, 3421, 4280}, {CREVICE, 3434, 4276}, {ROPE_SWING, 3432, 4261},
                {STEPPING_STONES, 3421, 4260}, {GAP, 3417, 4253}, {CLIFF_UP, 3422, 4237}})
            for (Obstacle o : OBSTACLES) if (o.id == step[0] && o.x == step[1] && o.y == step[2]) routeXp += o.xp;
        assertEquals(48, routeXp, 0);
        assertEquals("six paying crossings", TUNNEL_CROSSINGS, routes.size());
    }
    private static boolean near(WorldTile t, Obstacle o) { return Math.abs(t.getX() - o.x) <= 6 && Math.abs(t.getY() - o.y) <= 6; }
}

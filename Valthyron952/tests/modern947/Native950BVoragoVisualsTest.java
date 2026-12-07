package com.rs.game.player.client;

import com.rs.game.WorldTile;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Vorago visuals (BOSS AV pass, av-vorago): the projectile landing geometry, the role table and the profile fix. The cache
 * facts themselves (skeletons, presentation pins) are verified by Native950BVoragoVisuals.verify() in the acceptance.
 */
public final class Native950BVoragoVisualsTest {

    /** The presentation's own duration formula (Native950BossPresentation.projectile): delay + floor(dist)*30/(speed/10). */
    static int end(WorldTile from, WorldTile to, Native950BossPresentation.Geometry g) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        return g.launchDelay + distance * 30 / Math.max(1, g.speed / 10);
    }

    @Test public void everyFlightLandsOnItsDamageTick() {
        WorldTile from = new WorldTile(3104, 6112, 0);
        for (int dx = -20; dx <= 20; dx++)
            for (int dy = -20; dy <= 20; dy++)
                for (int ticks = 1; ticks <= 6; ticks++) {
                    WorldTile to = new WorldTile(from.getX() + dx, from.getY() + dy, 0);
                    Native950BossPresentation.Geometry g = Native950BVoragoVisuals.landing(from, to, ticks, 70, 23, 20);
                    assertEquals("lands on tick " + ticks + " for " + dx + "," + dy, ticks * 30, end(from, to, g));
                    assertTrue("leaves no earlier than the launch spot", g.launchDelay >= Math.min(20, ticks * 30) || dx == 0 && dy == 0);
                    assertTrue("speed is a whole number of tiles per 30 cycles", g.speed >= 10 && g.speed % 10 == 0);
                }
    }

    @Test public void roleTableKeepsTheGuideRolesAndKinds() {
        // CACHE-PROVEN: Beasts struct 28659 p4831 -> enum 9805 (the boss ability guide)
        int[][] guide = {{20355}, {20356, 4015}, {20371, 4022}, {20363, 4018}, {20319, 4011}, {20365, 4019}, {20369, 4021}, {20328, 4026},
                {20322}, {20323, 4013}, {25434}, {20344}, {18015}};
        String[][] roles = {{"melee"}, {"magic", "magicLaunch"}, {"explosive", "explosiveLaunch"}, {"destroyTank", "destroyTankGfx"}, {"targetLink", "targetLinkGfx"},
                {"jump", "jumpGfx"}, {"ceiling", "ceilingGfx"}, {"vitalis", "vitalisLaunch"}, {"charge"}, {"blast", "blastGfx"}, {"theEnd"}, {"scopulusEnrage"}, {"cloneSpawn"}};
        for (int i = 0; i < guide.length; i++) for (int j = 0; j < guide[i].length; j++) assertEquals(roles[i][j], guide[i][j], Native950BVoragoVisuals.fx(roles[i][j]));
        assertEquals(4268, Native950BVoragoVisuals.fx("greenLaunch"));
        for (String role : Native950BVoragoVisuals.FX.stringPropertyNames()) {
            if (role.endsWith("Height") || "launchDelay".equals(role)) {
                int v = Native950BVoragoVisuals.fx(role);
                assertTrue(role + " fits the signed height byte", v >= -128 && v <= 127);
                continue;
            }
            assertNotNull("role has a kind: " + role, Native950BVoragoVisuals.kind(role));
        }
        // Vorago's own sequences are all in his 20316-20383 / 25432-25440 allocation
        for (String role : Native950BVoragoVisuals.VORAGO_SEQ) {
            int id = Native950BVoragoVisuals.fx(role);
            assertTrue(role + "=" + id, id >= 20316 && id <= 20383 || id >= 25432 && id <= 25440);
        }
    }

    @Test public void voragoHasNoPlayerSkeletonBlockSequence() {
        // Root cause 1 of "nothing shows": 20338 is a player-skeleton knockback; every damaging hit played it over his attacks.
        for (Map<String, String> row : Native950BossDataTable.load("vorago", "profiles.tsv")) {
            int id = Integer.parseInt(row.get("npcId"));
            if (id == 17182 || id == 17183 || id == 17184 || id == 14416) assertEquals("blockAnim of " + id, "-1", row.get("blockAnim"));
        }
        assertEquals(20338, Native950BVoragoVisuals.fx("knockback"));
        assertTrue(Native950BVoragoVisuals.PLAYER_SEQ.contains("knockback"));
    }
}

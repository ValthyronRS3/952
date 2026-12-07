package com.rs.game.player.client;

import com.rs.game.WorldTile;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * BOSSAUTH vorago: Dagannoth Kings pure rules - projectile flights landing on the hit's tick, the spinolyp rows and pins (wiki
 * Spinolyp 37143989, Dagannoth Kings/Strategies 37112626), and the 1:1 spinolyp attack choice (seeded frequency).
 */
public final class Native950BDagannothKingsTest {
    static int end(WorldTile from, WorldTile to, Native950BossPresentation.Geometry g) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        return g.launchDelay + distance * 30 / Math.max(1, g.speed / 10);
    }

    @Test public void kingProjectilesLandOnTheHitTick() {
        WorldTile from = new WorldTile(2912, 4452, 0);
        for (int dx = -9; dx <= 9; dx++) for (int dy = -9; dy <= 9; dy++) for (int ticks = 1; ticks <= 3; ticks++) {
            Native950BossPresentation.Geometry g = Native950BDagannothKingFx.landing(from, new WorldTile(from.getX() + dx, from.getY() + dy, 0), ticks, 41, 16, 10);
            assertEquals(dx + "," + dy + " in " + ticks, ticks * 30, end(from, new WorldTile(from.getX() + dx, from.getY() + dy, 0), g));
        }
        // the Kings' flights use the attacks.tsv telegraph (APX-dk-legacy-flight)
        Native950BossAttacks a = Native950BossAttacks.load(Native950BDagannothKings.KEY);
        assertEquals(1, a.telegraphTicks("Dagannoth Supreme"));
        assertEquals(1, a.telegraphTicks("Dagannoth Prime"));
    }

    @Test public void spinolypPinsAndNumbers() {
        assertEquals(10, Native950BDagannothKingSpinolyp.PINS.length);
        // wiki pins (mapID 16) + (2664, 4424) - the same offset that places the Kings' pins on their cache homes
        int[][] wiki = {{234, 31}, {236, 11}, {239, 40}, {242, 8}, {246, 8}, {252, 42}, {255, 42}, {258, 42}, {265, 38}, {268, 35}};
        for (int i = 0; i < wiki.length; i++) {
            assertEquals(wiki[i][0] + 2664, Native950BDagannothKingSpinolyp.PINS[i][1]);
            assertEquals(wiki[i][1] + 4424, Native950BDagannothKingSpinolyp.PINS[i][2]);
            assertTrue("an islet-adjacent water tile inside the battle area", Native950BDagannothKings.ARENA.contains(new WorldTile(Native950BDagannothKingSpinolyp.PINS[i][1], Native950BDagannothKingSpinolyp.PINS[i][2], 0)));
        }
        Native950BossAttacks a = Native950BossAttacks.load(Native950BDagannothKings.KEY);
        assertEquals("max_magic = 100", 100, a.attack("Spinolyp magic").maxLifePoints());
        assertEquals(4, a.cooldownTicks("Spinolyp magic"));
        assertEquals("5 minutes", 500, a.constant("spinolypDespawnMinTicks"));
        assertEquals("10 minutes", 1000, a.constant("spinolypDespawnMaxTicks"));
    }

    @Test public void spinolypAttackChoiceIsEven() {
        Native950BossAttacks a = Native950BossAttacks.load(Native950BDagannothKings.KEY);
        Native950BossRandom r = Native950BossRandom.seeded(950L);
        int magic = 0, n = 20000;
        for (int i = 0; i < n; i++) if ("Spinolyp magic".equals(a.pick(r, "spinolyp"))) magic++;
        assertEquals("1:1 (APX-dk-spinolyp-1/2)", 0.5, magic / (double) n, 0.02);
    }
}

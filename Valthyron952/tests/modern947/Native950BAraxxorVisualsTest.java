package com.rs.game.player.client;

import com.rs.game.WorldTile;
import org.junit.Test;
import static org.junit.Assert.*;

/** av-araxxor (BOSS AV): pure checks of the Araxxor presentation roles and the projectile geometry (no cache needed). */
public class Native950BAraxxorVisualsTest {

    /** The facade's own duration formula (Native950BossPresentation.projectile): delay + floor(euclid)*30/(speed/10). */
    static int end(WorldTile from, WorldTile to, Native950BossPresentation.Geometry g) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        return g.launchDelay + distance * 30 / Math.max(1, g.speed / 10);
    }

    @Test public void everyProjectileLandsExactlyOnItsDamageTick() {
        WorldTile from = new WorldTile(3200, 3200, 1);
        for (int dx = -12; dx <= 12; dx++) for (int dy = -12; dy <= 12; dy++) for (int ticks = 1; ticks <= 6; ticks++) for (int flight : new int[]{1, 20, 30, 60, 120, 400}) {
            WorldTile to = new WorldTile(3200 + dx, 3200 + dy, 1);
            Native950BossPresentation.Geometry g = Native950BAraxxorVisuals.landing(from, to, ticks, 60, 30, flight);
            assertEquals("end cycle " + dx + "," + dy + " ticks " + ticks + " flight " + flight, ticks * 30, end(from, to, g));
            assertTrue("launch delay never negative", g.launchDelay >= 0);
            assertTrue("heights fit the signed MAP_PROJANIM bytes", g.startHeight <= 127 && g.endHeight <= 127);
            assertEquals("the facade rounds the same end up to the same tick count", ticks, (end(from, to, g) + 29) / 30);
        }
    }

    @Test public void ceilingHeightsAreClampedToTheWireRange() {
        Native950BossPresentation.Geometry g = Native950BAraxxorVisuals.landing(new WorldTile(0, 0, 0), new WorldTile(5, 0, 0), 1, 196, 200, 30);
        assertEquals(127, g.startHeight);
        assertEquals(127, g.endHeight);
    }

    @Test public void everyRoleHasAKindAndEveryNumberIsSane() {
        assertFalse("fx.properties loaded", Native950BAraxxorVisuals.FX.isEmpty());
        for (String role : Native950BAraxxorVisuals.FX.stringPropertyNames()) {
            assertNotNull("kind of " + role, Native950BAraxxorVisuals.kind(role));
            assertTrue(role + " is an integer", Native950BAraxxorVisuals.fx(role) >= -1);
        }
        assertTrue(Native950BAraxxorVisuals.fx("ceilingStartHeight") <= 127 && Native950BAraxxorVisuals.fx("projectileStartHeight") <= 127);
    }

    @Test public void chargeDirectionsMatchTheDodgeButtonsAndThePairedSequences() {
        // 1515:31..34 carry the cache ops Dodge-Right, Dodge-Left, Dodge-Down, Dodge-Up
        assertArrayEquals(new int[]{31, 32, 33, 34}, Native950BAraxxorHud.DODGE);
        assertArrayEquals(new String[]{"RIGHT", "LEFT", "DOWN", "UP"}, Native950BAraxxorEncounter.DIRECTIONS);
        int[] charge = new int[4], dodge = new int[4];
        for (int d = 0; d < 4; d++) { charge[d] = Native950BAraxxorVisuals.fx(Native950BAraxxorEncounter.CHARGE[d]); dodge[d] = Native950BAraxxorVisuals.fx(Native950BAraxxorEncounter.DODGES[d]); }
        assertArrayEquals("910 pairing {24111,24099,24101,24113}", new int[]{24111, 24099, 24101, 24113}, charge);
        assertArrayEquals("910 pairing {24112,24100,24102,24114}", new int[]{24112, 24100, 24102, 24114}, dodge);
        assertEquals("the boss guide's charge (struct 30570) is one of them", 24113, Native950BAraxxorVisuals.fx("chargeUp"));
    }

    @Test public void guideProvenPairsAreBound() {
        // Beasts 24975 p4831 -> enum 9786 -> structs 30561..30572 (p4835 NPC sequence, p4836/p4837 = the effect's sequence/model)
        assertEquals(24083, Native950BAraxxorVisuals.fx("cocoon")); assertEquals(4983, Native950BAraxxorVisuals.fx("cocoonGfx"));
        assertEquals(24075, Native950BAraxxorVisuals.fx("webShield")); assertEquals(4987, Native950BAraxxorVisuals.fx("webGfx"));
        assertEquals(24050, Native950BAraxxorVisuals.fx("cleave")); assertEquals(4986, Native950BAraxxorVisuals.fx("cleaveGfx"));
        assertEquals(24085, Native950BAraxxorVisuals.fx("eggBomb")); assertEquals(4994, Native950BAraxxorVisuals.fx("eggGfx"));
        assertEquals(24046, Native950BAraxxorVisuals.fx("acidSpider"));
        assertEquals(24047, Native950BAraxxorVisuals.fx("autoMagic")); assertEquals(4978, Native950BAraxxorVisuals.fx("magicLaunch"));
        assertEquals(32142, Native950BAraxxorVisuals.fx("hudAraxxor")); assertEquals(32143, Native950BAraxxorVisuals.fx("hudAraxxi"));
    }
}

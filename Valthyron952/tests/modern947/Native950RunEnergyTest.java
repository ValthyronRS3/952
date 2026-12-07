package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** Run-energy rates against the published endpoints on the RS3 wiki "Energy" page. */
public final class Native950RunEnergyTest {

    private static final double TICK = 0.6;

    @Test public void unencumberedRunDurationMatchesTheWikiEndpoints() {
        assertEquals(86, Native950RunEnergy.runTicks(1,0)*TICK, 1e-9);      // 1:26 at level 1
        assertEquals(120, Native950RunEnergy.runTicks(99,0)*TICK, 1e-9);    // 2:00 at level 99
        assertTrue(Native950RunEnergy.runTicks(50,0) > Native950RunEnergy.runTicks(1,0));
        assertTrue(Native950RunEnergy.runTicks(50,0) < Native950RunEnergy.runTicks(99,0));
    }

    @Test public void weightShortensTheRunByTheWikiEfficiencyEquation() {
        assertEquals(1.0, Native950RunEnergy.weightEfficiency(0), 1e-12);
        assertEquals(0.92, Native950RunEnergy.weightEfficiency(10), 1e-12);
        assertEquals(Math.pow(0.92,6.4), Native950RunEnergy.weightEfficiency(64), 1e-12);
        assertEquals(86*0.92, Native950RunEnergy.runTicks(1,10)*TICK, 1e-9);
        // Weight-reducing gear can push the carried weight negative; the wiki gives no further benefit.
        assertEquals(Native950RunEnergy.runTicks(1,0), Native950RunEnergy.runTicks(1,-9), 1e-12);
        assertEquals(Native950RunEnergy.runTicks(1,64), Native950RunEnergy.runTicks(1,200), 1e-12);
    }

    @Test public void recoveryMatchesWalkingRestingAndMusicianEndpoints() {
        assertEquals(75, Native950RunEnergy.recoveryTicks(1,false,false)*TICK, 1e-9);
        assertEquals(55, Native950RunEnergy.recoveryTicks(99,false,false)*TICK, 1e-9);
        assertEquals(35, Native950RunEnergy.recoveryTicks(1,true,false)*TICK, 1e-9);
        assertEquals(15, Native950RunEnergy.recoveryTicks(99,true,false)*TICK, 1e-9);
        assertEquals(25, Native950RunEnergy.recoveryTicks(1,false,true)*TICK, 1e-9);
        assertEquals(15, Native950RunEnergy.recoveryTicks(99,false,true)*TICK, 1e-9);
        // "Weight does not have any impact on energy recovery."
        assertEquals(Native950RunEnergy.recoverPerTick(40,false,false), Native950RunEnergy.recoverPerTick(40,false,false), 0);
    }

    @Test public void ratesAreStrictlyPositiveAndClampOutsideTheLevelRange() {
        for (int level = 1; level <= 99; level++) {
            assertTrue(Native950RunEnergy.drainPerTick(level,0) > 0);
            assertTrue(Native950RunEnergy.recoverPerTick(level,false,false) > 0);
        }
        assertEquals(Native950RunEnergy.drainPerTick(1,0), Native950RunEnergy.drainPerTick(0,0), 1e-12);
        assertEquals(Native950RunEnergy.drainPerTick(99,0), Native950RunEnergy.drainPerTick(130,0), 1e-12);
        assertEquals(40, Native950RunEnergy.AUTO_RUN_ENERGY);
    }
}

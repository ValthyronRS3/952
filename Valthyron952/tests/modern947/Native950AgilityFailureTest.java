package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Failure mathematics. The chart is Module:Skilling success chart; the Anachronia island course is
 * the only ordinary Agility course for which the wiki publishes its low/high pair (200/240, minimum
 * level 30). Damage formulas come from Wilderness Agility Course/Obstacles.
 */
public final class Native950AgilityFailureTest {

    private static double chart(int level,int low,int high) {
        return (Math.floor(low*(99.0-level)/98.0)+Math.floor(high*(level-1.0)/98.0))/255.0;
    }

    @Test public void chartMatchesTheWikiFormulaAcrossTheLevelRange() {
        for(int level=1;level<=99;level++)
            assertEquals("level "+level,chart(level,200,240),Native950AgilityFailure.chartSuccess(level,200,240),1e-12);
        assertEquals(200/255.0,Native950AgilityFailure.chartSuccess(1,200,240),1e-12);
        assertEquals(240/255.0,Native950AgilityFailure.chartSuccess(99,200,240),1e-12);
        assertTrue(Native950AgilityFailure.chartSuccess(30,200,240)>Native950AgilityFailure.chartSuccess(1,200,240));
    }

    @Test public void chartClampsLevelsOutsideOneToNinetyNine() {
        assertEquals(Native950AgilityFailure.chartSuccess(1,200,240),Native950AgilityFailure.chartSuccess(-5,200,240),1e-12);
        assertEquals(Native950AgilityFailure.chartSuccess(99,200,240),Native950AgilityFailure.chartSuccess(120,200,240),1e-12);
    }

    @Test public void rampReachesCertaintyAtTheNoFailLevel() {
        assertEquals(Native950AgilityFailure.BASE_SUCCESS,Native950AgilityFailure.rampSuccess(35,35,93),1e-12);
        assertEquals(1.0,Native950AgilityFailure.rampSuccess(93,35,93),1e-12);
        assertEquals(1.0,Native950AgilityFailure.rampSuccess(99,35,93),1e-12);
        double middle=Native950AgilityFailure.rampSuccess(64,35,93);
        assertTrue(middle>Native950AgilityFailure.BASE_SUCCESS&&middle<1);
        assertEquals(1.0,Native950AgilityFailure.rampSuccess(50,52,52),1e-12); // never-failing course
    }

    @Test public void pitAndSteppingStoneDamageFollowTheWikiFormulas() {
        assertEquals(8+(int)Math.floor(1000/7.75),Native950AgilityFailure.damage(Native950AgilityFailure.RETRY_PIT,1000,false));
        assertEquals(10+(int)Math.floor(1000*0.15),Native950AgilityFailure.damage(Native950AgilityFailure.RETRY_PIT,1000,true));
        assertEquals(8+(int)Math.floor(1000/5.8125),Native950AgilityFailure.damage(Native950AgilityFailure.RETRY_STONES,1000,false));
        assertEquals(10+(int)Math.floor(1000*0.2),Native950AgilityFailure.damage(Native950AgilityFailure.RETRY_STONES,1000,true));
        assertEquals(50,Native950AgilityFailure.damage(Native950AgilityFailure.PASS_PERCENT5,1000,false));
        assertEquals(0,Native950AgilityFailure.damage(Native950AgilityFailure.RETRY_SAFE,1000,false));
        assertEquals(0,Native950AgilityFailure.damage(Native950AgilityFailure.NONE,1000,true));
        assertEquals(0,Native950AgilityFailure.damage(Native950AgilityFailure.RETRY_PIT,0,false));
    }

    @Test public void modeNamesRoundTripAndOnlyPassModesTraverse() {
        assertEquals(Native950AgilityFailure.NONE,Native950AgilityFailure.mode("NONE"));
        assertEquals(Native950AgilityFailure.NONE,Native950AgilityFailure.mode(null));
        assertEquals(Native950AgilityFailure.NONE,Native950AgilityFailure.mode("not a mode"));
        assertEquals(Native950AgilityFailure.RETRY_PIT,Native950AgilityFailure.mode("RETRY_PIT"));
        assertEquals(Native950AgilityFailure.RETRY_STONES,Native950AgilityFailure.mode("RETRY_STONES"));
        assertEquals(Native950AgilityFailure.RETRY_SAFE,Native950AgilityFailure.mode("RETRY_SAFE"));
        assertEquals(Native950AgilityFailure.PASS_PERCENT5,Native950AgilityFailure.mode("PASS_PERCENT5"));
        assertEquals(Native950AgilityFailure.PASS_NOLAP,Native950AgilityFailure.mode("PASS_NOLAP"));
        assertFalse(Native950AgilityFailure.passesAnyway(Native950AgilityFailure.RETRY_PIT));
        assertTrue(Native950AgilityFailure.passesAnyway(Native950AgilityFailure.PASS_PERCENT5));
        assertTrue(Native950AgilityFailure.passesAnyway(Native950AgilityFailure.PASS_NOLAP));
    }
}

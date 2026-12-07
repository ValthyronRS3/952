package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950PernixCombatTest {
    @Test public void quarterBoundaryIsStrictAndDoesNotOverflow(){
        assertTrue(Native950PernixCombat.belowQuarter(249,1000));
        assertFalse(Native950PernixCombat.belowQuarter(250,1000));
        assertFalse(Native950PernixCombat.belowQuarter(0,1000));
        assertFalse(Native950PernixCombat.belowQuarter(1,0));
        assertFalse(Native950PernixCombat.belowQuarter(Integer.MAX_VALUE,Integer.MAX_VALUE));
    }
    @Test public void onlyUpperWindowRisesAndPreciseKeepsItsOriginalMinimum(){
        assertEquals(200,lp(20,100,0,0,4),1e-9);
        assertEquals(620,lp(20,100,.5,0,4),1e-9);
        assertEquals(1040,lp(20,100,1,0,4),1e-9);
        assertEquals(260,lp(20,100,0,.06,4),1e-9);
        assertEquals(650,lp(20,100,.5,.06,4),1e-9);
        assertEquals(1144,lp(90,110,1,0,4.4),1e-9);
        assertEquals(1020,lp(100,100,.5,0,4),1e-9);
    }
    @Test public void potentialAndCriticalScaleTheExpandedWindowBeforeTargetCap(){
        Native950EclipsedSoul.takeCriticals();
        assertEquals(858,Native950OffensiveAbilities.uncappedHitLifePoints(1000,.5,1,0,.1,99,90,110,1,1,0,0,4.4),1e-9);
        assertEquals(1,Native950EclipsedSoul.takeCriticals());
        assertEquals(0,Native950OffensiveAbilities.uncappedHitLifePoints(1000,.009,1,0,.1,99,90,110,1,1,0,0,4.4),1e-9);
        assertEquals(0,Native950EclipsedSoul.takeCriticals());
    }
    private static double lp(int min,int max,double roll,double precise,double bonus){return Native950OffensiveAbilities.uncappedHitLifePoints(1000,1,roll,1,0,99,min,max,1,1,0,precise,bonus);}
}

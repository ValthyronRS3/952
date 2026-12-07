package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** NECROFEATURES: cache-free contracts; the cache-backed paths run in Native950NecromancyFeaturesAcceptance. */
public class Native950NecromancyFeaturesTest {
    @Test public void ringProcsAreHalfOpenChances(){
        assertTrue(Native950NecromancyRings.procs(.10,.0999));assertFalse(Native950NecromancyRings.procs(.10,.10));
        assertTrue(Native950NecromancyRings.procs(.05,0));assertFalse(Native950NecromancyRings.procs(.05,.05));
        assertFalse(Native950NecromancyRings.procs(.05,1));assertFalse(Native950NecromancyRings.procs(.05,-0.01));
        assertEquals(.10,Native950NecromancyRings.INFLICTION_CHANCE,0);assertEquals(.05,Native950NecromancyRings.SOUL_SPRING_CHANCE,0);
    }
    @Test public void noRingNoProcAndNoRollDrawn(){
        final int[] draws={0};
        Native950MeleeCombat.Rolls r=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return m;}public double unit(){draws[0]++;return 0;}};
        Native950NecromancyRings.cast(null,Native950CombatStyles.NECROMANCY,r);Native950NecromancyRings.hit(null,Native950CombatStyles.NECROMANCY,100,false,r);
        assertEquals(0,draws[0]);
    }
    @Test public void ensouledLensOnlyPairsWithFullSlayerHelmetVariants(){
        assertTrue(Native950SlayerHelmet.handlesLens(57873,15492));assertTrue(Native950SlayerHelmet.handlesLens(30656,57873));assertTrue(Native950SlayerHelmet.handlesLens(57873,40377));
        assertFalse(Native950SlayerHelmet.handlesLens(57873,13263));assertFalse(Native950SlayerHelmet.handlesLens(57871,15492));
    }
    @Test public void occultistRecipesPairBothWays(){
        assertTrue(Native950OccultistNecklaces.pair(61117,31449));assertTrue(Native950OccultistNecklaces.pair(31449,61117));
        assertTrue(Native950OccultistNecklaces.pair(61424,32692));assertTrue(Native950OccultistNecklaces.pair(32692,61424));
        assertFalse(Native950OccultistNecklaces.pair(61117,32692));assertFalse(Native950OccultistNecklaces.pair(61424,31449));
        assertEquals(80,Native950OccultistNecklaces.BLOOD_LEVEL);assertEquals(200,Native950OccultistNecklaces.BLOOD_XP,0);
    }
    @Test public void warpbaneIsTwelvePercent(){assertEquals(1.12,Native950Warpbane.MULTIPLIER,0);assertEquals(2908,Native950Warpbane.WARPBANE);}
}

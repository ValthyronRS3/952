package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

public class Native950FamiliarCombatTest {
    @Test public void familiarAccuracyAddsHalfTheSkillTermToEquipmentAccuracy(){
        assertEquals(172,Native950FamiliarCombat.accuracy(150,1));
        assertEquals(2949,Native950FamiliarCombat.accuracy(2458,90));
    }
    @Test public void aFailedAccuracyRollDealsZeroRatherThanScalingDamage(){
        assertEquals(0,Native950FamiliarCombat.roll(12960,.4,.4,1));
        assertEquals(129,Native950FamiliarCombat.roll(12960,.4,.39,1));
        assertEquals(64,Native950FamiliarCombat.roll(12960,1,1,.5));
        assertEquals(7,Native950FamiliarCombat.roll(720,1,1,1));
        assertEquals(0,Native950FamiliarCombat.roll(12960,0,0,1));
    }
    @Test public void invalidRandomInputsFailClosed(){
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-.01,1.01}){
            refused(()->Native950FamiliarCombat.roll(100,bad,0,0));
            refused(()->Native950FamiliarCombat.roll(100,1,bad,0));
            refused(()->Native950FamiliarCombat.roll(100,1,0,bad));
        }
        refused(()->Native950FamiliarCombat.roll(-1,1,0,0));
        refused(()->Native950FamiliarCombat.accuracy(0,99));
        refused(()->Native950FamiliarCombat.accuracy(150,0));
        refused(()->Native950FamiliarCombat.accuracy(150,121));
    }
    @Test public void onlyTwoVerifiedOffensiveScrollsAreEnabled(){
        assertTrue(Native950FamiliarCombat.offensive(12825));
        assertTrue(Native950FamiliarCombat.offensive(12828));
        // SKILLS11 summoning: Dreadfowl Strike is an attack on the wiki ("deals magic damage ... up to 51 life points").
        assertTrue(Native950FamiliarCombat.offensive(12445));
        assertFalse(Native950FamiliarCombat.offensive(12425)); // Howl (flee) needs NPC AI; not built
        assertFalse(Native950FamiliarCombat.offensive(-1));
    }
    private static void refused(Runnable call){try{call.run();fail("invalid input accepted");}catch(IllegalArgumentException expected){}}
}

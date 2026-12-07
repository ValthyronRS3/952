package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950NecromancyArmourTest {
    @Test public void setTierChancesAreIndependentAndCannotLeakBetweenFamilies(){
        for(int tier=0;tier<3;tier++){
            assertEquals(.01+tier*.005,Native950NecromancyArmour.perPieceChance(48414+tier,true),1e-12);
            assertEquals(.01+tier*.005,Native950NecromancyArmour.perPieceChance(48417+tier,false),1e-12);
            assertEquals(0,Native950NecromancyArmour.perPieceChance(48414+tier,false),0);
            assertEquals(0,Native950NecromancyArmour.perPieceChance(48417+tier,true),0);
        }
        assertEquals(0,Native950NecromancyArmour.perPieceChance(48413,true),0);
        assertEquals(0,Native950NecromancyArmour.perPieceChance(48420,false),0);
        assertFalse(Native950NecromancyArmour.succeeds(.1,-1));
        assertTrue(Native950NecromancyArmour.succeeds(.1,.099999));
        assertFalse(Native950NecromancyArmour.succeeds(.1,.1));
    }
    @Test public void robeThresholdAndAmuletAdditionDoNotMultiplyEachOther(){
        assertEquals(1,Native950NecromancyArmour.basicMultiplier(1,false),0);
        assertEquals(1.05,Native950NecromancyArmour.basicMultiplier(1,true),1e-12);
        assertEquals(1.19,Native950NecromancyArmour.basicMultiplier(2,true),1e-12);
        assertEquals(1.4,Native950NecromancyArmour.basicMultiplier(5,true),1e-12);
        assertEquals(1.4,Native950NecromancyArmour.basicMultiplier(6,true),1e-12);
    }
}

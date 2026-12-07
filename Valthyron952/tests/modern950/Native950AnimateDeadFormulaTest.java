package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950AnimateDeadFormulaTest {
    @Test public void endOfCalculationFlatReductionAndCapMatchLiveCalculator(){
        assertEquals(736,Native950AnimateDead.reduced(1000,264),0);
        assertEquals(80,Native950AnimateDead.reduced(200,264),0);
        assertEquals(0,Native950AnimateDead.reduced(1,264),0);
        assertEquals(200,Native950AnimateDead.reduced(200,0),0);
    }
    @Test public void absentOwnerAndTypelessAreNeutral(){
        assertEquals(1000,Native950AnimateDead.incoming(null,1000,0),0);
        assertEquals(1000,Native950AnimateDead.incoming(null,1000,-1),0);
        assertEquals(0,Native950AnimateDead.reduced(0,264),0);
    }
}

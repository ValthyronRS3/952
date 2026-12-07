package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950SpiritShieldCostTest {
    @Test public void prayerCostUsesLifePointsWithoutEngineHpScaling(){
        assertEquals(60,Native950SpiritShields.prayerCost(1000));
        assertEquals(600,Native950SpiritShields.prayerCost(10000));
        assertEquals(59,Native950SpiritShields.prayerCost(999));
        assertEquals(0,Native950SpiritShields.prayerCost(1));
    }
    @Test public void nonDamageHasNoCostAndOverflowCannotCreateNegativePayment(){
        assertEquals(0,Native950SpiritShields.prayerCost(0));
        assertEquals(0,Native950SpiritShields.prayerCost(-1));
        assertEquals(Integer.MAX_VALUE,Native950SpiritShields.prayerCost(Double.MAX_VALUE));
        assertEquals(1000,Native950SpiritShields.incoming(null,1000,false),0);
    }
}

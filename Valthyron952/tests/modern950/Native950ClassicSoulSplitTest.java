package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950ClassicSoulSplitTest {
    @Test public void classicHasNoDiminishingReturns(){
        assertEquals(600,Native950CombatPrayer.soulSplitLifePoints(6000,1000000,true));
        assertEquals(2000,Native950CombatPrayer.soulSplitLifePoints(20000,1000000,true));
        assertEquals(325,Native950CombatPrayer.soulSplitLifePoints(6000,1000000,false));
    }
    @Test public void classicRetainsTargetLifeCapAndZeroRules(){
        assertEquals(250,Native950CombatPrayer.soulSplitLifePoints(20000,1000,true));
        assertEquals(0,Native950CombatPrayer.soulSplitLifePoints(-1,1000,true));
        assertEquals(0,Native950CombatPrayer.soulSplitLifePoints(6000,0,true));
    }
}

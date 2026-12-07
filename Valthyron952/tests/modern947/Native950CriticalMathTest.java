package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

public class Native950CriticalMathTest {
    @Test public void explicitPreciseDoesNotLeakIntoTheNextCalculation(){
        assertEquals(999,Native950OffensiveAbilities.hitLifePoints(1000,1,0,.5,.1,99,90,110,1,1,0,.09),1e-9);
        assertEquals(900,Native950OffensiveAbilities.hitLifePoints(1000,1,0,.5,.1,99,90,110,1,1),1e-9);
        assertEquals(999,Native950OffensiveAbilities.hitLifePoints(1000,1,0,.5,.1,99,90,110,1,1,0,.09),1e-9);
    }
    @Test public void trueMissCannotTriggerCriticalEffectsButOnePercentCan(){
        Native950EclipsedSoul.takeCriticals();
        assertEquals(0,Native950OffensiveAbilities.hitLifePoints(1000,.009,0,0,.1,99,100,100,1,1),0);
        assertEquals(0,Native950EclipsedSoul.takeCriticals());
        assertEquals(15,Native950OffensiveAbilities.hitLifePoints(1000,.01,0,0,.1,99,100,100,1,1),1e-9);
        assertEquals(1,Native950EclipsedSoul.takeCriticals());
    }
    @Test public void equilibriumTimerStartsAfterIdleRemovalAndDoesNotRefreshWhileAbsent(){
        Native950InventionCombatPerks.State s=new Native950InventionCombatPerks.State();
        Native950InventionCombatPerks.observeEquilibrium(s,true);s.tick=120;
        Native950InventionCombatPerks.observeEquilibrium(s,false);assertEquals(170,s.equilibriumUntil);
        s.tick=169;Native950InventionCombatPerks.observeEquilibrium(s,false);assertEquals(170,s.equilibriumUntil);
        s.tick=170;assertFalse(s.tick<s.equilibriumUntil);
        Native950InventionCombatPerks.observeEquilibrium(s,true);s.tick=200;Native950InventionCombatPerks.observeEquilibrium(s,false);assertEquals(250,s.equilibriumUntil);
    }
}

package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;
/** A multiplicative chance penalty must not erase accuracy above the displayed cap. */
public class Native950HitChanceCompositionTest {
    @Test public void reaverPenaltyIsAppliedBeforeTheFinalCap(){
        double over=Native950MeleeFormulas.rawHitChance(100,1100,1000);
        assertEquals(1.1,over,1e-12);
        assertEquals(1,Native950MeleeFormulas.damagePotential(over*.95),1e-12);
        assertEquals(.95,Native950MeleeFormulas.damagePotential(Native950MeleeFormulas.rawHitChance(100,1000,1000)*.95),1e-12);
        assertEquals(.855,Native950MeleeFormulas.damagePotential(Native950MeleeFormulas.rawHitChance(100,900,1000)*.95),1e-12);
    }
    @Test public void penaltiesCanCrossThePublishedOnePercentDamageThreshold(){
        assertEquals(0,Native950MeleeFormulas.damagePotential(Native950MeleeFormulas.rawHitChance(100,10,1000)*.95),0);
        assertEquals(.01045,Native950MeleeFormulas.damagePotential(Native950MeleeFormulas.rawHitChance(100,11,1000)*.95),1e-12);
        assertEquals(1,Native950MeleeFormulas.hitChance(100,1100,1000),0);
    }
}

package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950SmithingSpikesCombatTest {
    @Test public void damageIsLifePointsAndExactProcMultipliers(){
        assertEquals(90,Native950SmithingSpikes.lifePoints(47071,90,1,true));assertEquals(9,Native950CombatUnits.engine(Native950SmithingSpikes.lifePoints(47071,90,1,false),1));
        assertEquals(99,Native950SmithingSpikes.lifePoints(47872,99,1,false));assertEquals(990,Native950SmithingSpikes.lifePoints(47872,99,1,true));assertEquals(148,Native950SmithingSpikes.lifePoints(47872,99,1.5,false));assertEquals(1980,Native950SmithingSpikes.lifePoints(47872,99,2,true));
        assertEquals(137,Native950SmithingSpikes.lifePoints(57389,110,1,false));assertEquals(1512,Native950SmithingSpikes.lifePoints(57389,110,1,true));assertEquals(2268,Native950SmithingSpikes.lifePoints(57389,110,1.5,true));assertEquals(3025,Native950SmithingSpikes.lifePoints(57390,110,2,true));
    }
    @Test public void variantsFollowThePairedCacheRequirementsAndBaseDamage(){
        assertEquals(90,Native950SmithingSpikes.requirement(47071));assertEquals(90,Native950SmithingSpikes.requirement(52938));assertEquals(99,Native950SmithingSpikes.requirement(52939));assertEquals(100,Native950SmithingSpikes.requirement(57390));assertEquals(-1,Native950SmithingSpikes.requirement(57388));assertEquals(0,Native950SmithingSpikes.lifePoints(57388,110,2,true));
        for(int level:new int[]{90,99,100,110,120}){assertEquals(Native950SmithingSpikes.lifePoints(47071,level,1,false),Native950SmithingSpikes.lifePoints(52938,level,1,false));assertEquals(Native950SmithingSpikes.lifePoints(47872,level,2,true),Native950SmithingSpikes.lifePoints(52939,level,2,true));}
    }
    @Test public void atMostEightUniqueAttackersInEachTwoTickBurst(){
        Native950SmithingSpikes.Burst b=new Native950SmithingSpikes.Burst();Object[] n=new Object[9];for(int i=0;i<n.length;i++)n[i]=new Object();
        for(int i=0;i<8;i++)assertTrue(b.take(n[i],100));assertFalse(b.take(n[8],100));assertFalse(b.take(n[0],100));assertFalse(b.take(n[0],101));assertFalse(b.take(n[8],101));assertTrue(b.take(n[8],102));assertTrue(b.take(n[0],102));assertFalse(b.take(n[0],103));assertTrue(b.take(n[0],104));
    }
    @Test public void staggeredTargetsStillRespectTheirOwnTwoTickCooldown(){
        Native950SmithingSpikes.Burst b=new Native950SmithingSpikes.Burst();Object a=new Object(),c=new Object();assertTrue(b.take(a,10));assertTrue(b.take(c,11));assertFalse(b.take(c,12));assertTrue(b.take(c,13));assertTrue(b.take(a,0));
    }
}

package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

public class Native950ElementalAffinityTest {
    private static Native950NpcCombatProfile target(int weakness,int[] affinities){
        return new Native950NpcCombatProfile(12353,1,99,50000,1,99,0,3,3,100,-1,-1,-1,0,0,"Elemental test",true,true,true,0,10000,0,1,weakness,affinities);
    }
    @Test public void matchingElementUsesExplicitWeaknessInsteadOfGenericMagicAffinity(){
        for(int element=1;element<=4;element++){
            Native950NpcCombatProfile n=target(element,null);
            double generic=Native950Magic.rawHitChance(1000,n,99);
            assertEquals(generic*9.0/7,Native950Magic.rawHitChance(1000,n,99,element),1e-12);
            assertEquals(generic,Native950Magic.rawHitChance(1000,n,99,element%4+1),1e-12);
        }
    }
    @Test public void explicitCreatureAffinitiesRemainAuthoritative(){
        Native950NpcCombatProfile n=target(2,new int[]{85,65,55,45});
        assertEquals(Native950Magic.rawHitChance(1000,n,99,4)*85/65,
                Native950Magic.rawHitChance(1000,n,99,2),1e-12);
        assertTrue(Native950Magic.rawHitChance(1000,n,50,2)>Native950Magic.rawHitChance(1000,n,99,2));
    }
}

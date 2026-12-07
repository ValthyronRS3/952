package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950FlankingPositionTest {
    @Test public void frontHemisphereFailsWhileBothSidesAndRearQualify(){
        for(double[] facing:new double[][]{{0,-1},{-1,0},{0,1},{1,0},{1,1}}){
            double x=facing[0],y=facing[1];
            assertFalse(Native950InventionCombatPerks.flankingPosition(x,y,x,y));
            assertFalse(Native950InventionCombatPerks.flankingPosition(2*x-y,2*y+x,x,y));
            assertTrue(Native950InventionCombatPerks.flankingPosition(-y,x,x,y));
            assertTrue(Native950InventionCombatPerks.flankingPosition(y,-x,x,y));
            assertTrue(Native950InventionCombatPerks.flankingPosition(-x,-y,x,y));
        }
        assertFalse(Native950InventionCombatPerks.flankingPosition(0,0,0,-1));
    }
    @Test public void cachedNativeAnglesRespectGeometryWithoutAnyTargetActor(){
        EmbeddedChannel channel=new EmbeddedChannel();Player p=Player.createNative950("flank-position",new WorldTile(3200,3199,0),channel);p.setIndex(1);
        NPC n=NPC.createNative950(12353,new WorldTile(3200,3200,0),1);
        try{
            n.setNextFaceEntity(null);n.updateAngle(new WorldTile(3200,3199,0),1,1);
            assertFalse(Native950InventionCombatPerks.flankingPosition(p,n));
            p.setLocation(new WorldTile(3201,3200,0));assertTrue(Native950InventionCombatPerks.flankingPosition(p,n));
            p.setLocation(new WorldTile(3200,3201,0));assertTrue(Native950InventionCombatPerks.flankingPosition(p,n));
            n.setNextFaceEntity(p);assertFalse(Native950InventionCombatPerks.flankingPosition(p,n));
            p.setLocation(new WorldTile(3200,3201,1));assertFalse(Native950InventionCombatPerks.flankingPosition(p,n));
        }finally{channel.finishAndReleaseAll();}
    }
}

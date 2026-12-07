package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.player.*;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import static org.junit.Assert.*;
public class Native950BossMagisterEffectsTest {
 Player p;EmbeddedChannel c;
 @Before public void setup(){c=new EmbeddedChannel();p=Player.createNative950("magister-effects",new WorldTile(3217,3258,0),c);p.setActive(true);p.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS,99);p.setHitpoints(990);}
 @After public void close(){Native950BTheMagisterEffects.clearDrain(p);c.finishAndReleaseAll();}
 @Test public void drainAndRestoreChangeMaximumAndOnlyRestoreRequestedHealth(){Native950BTheMagisterEffects.drain(p,12);assertEquals(870,p.getMaxHitpoints());p.setHitpoints(500);assertEquals(7,Native950BTheMagisterEffects.restore(p,7,false));assertEquals(940,p.getMaxHitpoints());assertEquals(500,p.getHitpoints());Native950BTheMagisterEffects.restore(p,2,true);assertEquals(520,p.getHitpoints());}
 @Test public void clearingOwnDrainPreservesExistingReduction(){p.addHPReduction(4);Native950BTheMagisterEffects.drain(p,12);p.removeHPReduction(7);Native950BTheMagisterEffects.clearDrain(p);assertEquals(4,p.getHPReduction());}
 @Test public void foodCapAppliesOnlyToFixedFoodWhileDrained(){assertEquals(200,Native950BTheMagisterEffects.foodHeal(p,200,false));Native950BTheMagisterEffects.drain(p,39);assertEquals(150,Native950BTheMagisterEffects.foodHeal(p,200,false));assertEquals(180,Native950BTheMagisterEffects.foodHeal(p,180,true));Native950BTheMagisterEffects.clearDrain(p);assertEquals(200,Native950BTheMagisterEffects.foodHeal(p,200,false));}
 @Test public void corruptionCapsAt50AndScalesBothDirections(){Native950BTheMagisterEffects.corrupt(p,4);assertEquals(1.04,Native950BTheMagisterEffects.corruption(p),.0001);Native950BTheMagisterEffects.corrupt(p,100);assertEquals(50,p.getSophanemCorruption());assertEquals(1.5,Native950BTheMagisterEffects.corruption(p),.0001);}
 @Test public void maintainedSlayerUsesCurrentBoost(){p.getSkills().setXpWithoutRefresh(Skills.SLAYER,Skills.getXPForLevel(Skills.SLAYER,109));p.getSkills().setLevelWithoutRefresh(Skills.SLAYER,115);assertNull(Native950BTheMagister.slayerRefusal(p));p.getSkills().setLevelWithoutRefresh(Skills.SLAYER,114);assertNotNull(Native950BTheMagister.slayerRefusal(p));}
}

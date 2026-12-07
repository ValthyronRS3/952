package com.rs.game.player.client;
import java.nio.ByteBuffer;
import org.junit.Test;
import static org.junit.Assert.*;
public class Native950ChargePackTest {
 @Test public void balanceRoundTripPreservesFractionalCharges(){Native950ChargePack.Balance b=new Native950ChargePack.Balance(true,123456789L);Native950ChargePack.Balance d=Native950ChargePack.Balance.decode(b.encode());assertTrue(d.installed&&d.valid);assertEquals(b.units,d.units);}
 @Test public void absentBalanceIsUninstalled(){Native950ChargePack.Balance b=Native950ChargePack.Balance.decode(null);assertTrue(b.valid);assertFalse(b.installed);assertEquals(0,b.units);}
 @Test public void rejectsInvalidVersionFlagLengthBoundsAndUninstalledValue(){
  byte[] good=new Native950ChargePack.Balance(true,0).encode(),bad=good.clone();bad[0]=2;assertFalse(Native950ChargePack.Balance.decode(bad).valid);
  bad=good.clone();bad[1]=2;assertFalse(Native950ChargePack.Balance.decode(bad).valid);
  assertFalse(Native950ChargePack.Balance.decode(new byte[11]).valid);
  assertFalse(Native950ChargePack.Balance.decode(ByteBuffer.allocate(10).put((byte)1).put((byte)1).putLong(-1).array()).valid);
  assertFalse(Native950ChargePack.Balance.decode(ByteBuffer.allocate(10).put((byte)1).put((byte)1).putLong(Native950ChargePack.MAX+1).array()).valid);
  assertFalse(Native950ChargePack.Balance.decode(ByteBuffer.allocate(10).put((byte)1).put((byte)0).putLong(1).array()).valid);
 }
 @Test public void publishedBaseTierAndSlotRates(){
  assertEquals(1.25,rate(70,3,false,false,0,1,0,0,false),1e-10);
  assertEquals(1.875,rate(70,3,false,true,0,1,0,0,false),1e-10);
  assertEquals(.625,rate(70,5,false,false,0,1,0,0,false),1e-10);
  assertEquals(.21875,rate(60,3,true,false,0,1,0,0,false),1e-10);
  assertEquals(3.75,rate(90,4,false,false,0,1,0,0,false),1e-10);
 }
 @Test public void allResearchTiersAndLevelBreakpoints(){
  double[] rates={1,.99,.97,.95,.93,.91,.88,.86,.83,.8};
  for(int i=0;i<rates.length;i++)assertEquals(1.25*rates[i],rate(70,3,false,false,i,1,0,0,false),1e-10);
  assertEquals(1.125,rate(70,3,false,false,0,5,0,0,false),1e-10);
  assertEquals(1.09375,rate(70,3,false,false,0,14,0,0,false),1e-10);
  assertEquals(1.0625,rate(70,3,false,false,0,18,0,0,false),1e-10);
 }
 @Test public void enhancedEfficiencyOverridesEfficientAndCapeMultiplies(){
  assertEquals(1.25*.88,rate(70,3,false,false,0,1,2,0,false),1e-10);
  assertEquals(1.25*.82,rate(70,3,false,false,0,1,3,2,false),1e-10);
  assertEquals(1.25*.8*.85*.64*.98,rate(70,3,false,false,9,20,6,4,true),1e-10);
 }
 @Test(expected=IllegalArgumentException.class)public void refusesImpossibleEfficiency(){rate(70,3,false,false,0,1,255,0,false);}
 private static double rate(int tier,int slot,boolean tool,boolean twoHanded,int research,int level,int eff,int enhanced,boolean cape){return Native950ChargePack.rate(tier,slot,tool,twoHanded,research,level,eff,enhanced,cape);}
}

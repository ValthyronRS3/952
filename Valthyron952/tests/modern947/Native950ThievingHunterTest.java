package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950ThievingHunterTest {
 /** Wiki "Thieving" #Pickpocketing multiple loot: tier n needs Thieving req+10*(n-1) and Agility req+10*(n-2). */
 @Test public void multiLootRequiresBothWikiThievingAndAgilityThresholds(){
  assertEquals(1,Native950ThievingChance.multiLootTier(99,99,1,1));
  assertEquals(1,Native950ThievingChance.multiLootTier(10,99,1,4));
  assertEquals(2,Native950ThievingChance.multiLootTier(11,1,1,4));
  assertEquals(3,Native950ThievingChance.multiLootTier(21,11,1,4));
  assertEquals(4,Native950ThievingChance.multiLootTier(31,21,1,4));
  assertEquals(3,Native950ThievingChance.multiLootTier(31,20,1,4));
 }
 /** Wiki "Thieving" #Success chance: 75% at the unlock level, +1% per level, capped at 100%. */
 @Test public void wikiPickpocketCurveStartsAt75AndCapsAt100(){
  assertEquals(75.0,Native950ThievingChance.percent(1,1,0,0,10,0),1.0e-9);
  assertEquals(75.0,Native950ThievingChance.percent(10,10,0,0,10,0),1.0e-9);
  assertEquals(100.0,Native950ThievingChance.percent(35,10,0,0,10,0),1.0e-9);
  assertEquals(100.0,Native950ThievingChance.percent(99,10,0,0,10,0),1.0e-9);
  assertEquals(0.0,Native950ThievingChance.percent(1,120,0,0,10,0),1.0e-9);
 }
 @Test public void onlyActualStallOptionsAreAdmitted(){
  assertTrue(Native950Thieving.isStealOption("Steal-from"));assertTrue(Native950Thieving.isStealOption("Steal from"));
  assertFalse(Native950Thieving.isStealOption("Search"));assertFalse(Native950Thieving.isStealOption("Trade"));assertFalse(Native950Thieving.isStealOption(null));
 }
 /** Wiki respawn seconds at the engine's 0.6 s tick (the third pass used 2.5 ticks per second). */
 @Test public void stallCooldownConvertsWikiSecondsAtSixHundredMilliseconds(){
  assertEquals(3,Native950ThievingChance.respawnTicks(1.8));
  assertEquals(12,Native950ThievingChance.respawnTicks(7.0));
  assertEquals(47,Native950ThievingChance.respawnTicks(28.0));
  assertEquals(134,Native950ThievingChance.respawnTicks(80.4));
 }
 @Test public void butterflyFormulaRetainsOriginalNetBonusAndNinetyFivePercentCeiling(){
  assertEquals(45,Native950Hunter.catchChance(15,15,false));
  assertEquals(50,Native950Hunter.catchChance(15,15,true));
  assertEquals(65,Native950Hunter.catchChance(25,15,false));
  assertEquals(95,Native950Hunter.catchChance(120,15,false));
 }
}

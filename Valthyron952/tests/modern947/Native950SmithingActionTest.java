package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;import org.junit.*;import java.util.*;import static org.junit.Assert.*;
public class Native950SmithingActionTest {
 private Player p;private EmbeddedChannel channel;
 @Before public void setup(){channel=new EmbeddedChannel();p=Player.createNative950("smith-test",new WorldTile(3217,3258,0),channel);p.setActive(true);
  List<Native950ItemCatalog.Entry> rows=new ArrayList<>();for(int id:new int[]{2347,2349,1205,39})rows.add(new Native950ItemCatalog.Entry(id,"Item "+id,id==39,new String[5]));
  Native950Skilling.attach(p,new Native950Containers(p,new Native950ItemCatalog(rows)));}
 @After public void close(){p.getActionManager().forceStop();Native950Skilling.detach(p);channel.finishAndReleaseAll();}
 private void give(int id,int n){assertTrue(Native950Skilling.giveItem(p,id,n));}private int n(int id){return p.getInventory().items.getNumberOf(id);}
 private void run(int count){for(int i=0;i<count;i++)p.getActionManager().process();}
 private void level(int skill,int n){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,n));p.getSkills().setLevelWithoutRefresh(skill,n);}
 private Native950Production.Recipe recipe(int bars,int output,int count,int level){return new Native950Production.Recipe("Smith: fixture",Skills.SMITHING,level,0,-1,2,new Item[]{new Item(2349,bars)},new Item[]{new Item(output,count)},2347);}

 // --- pure heat/progress table (RS3 wiki Heat "Heat cap"/"Progress" and Smithing "Forging items") ---
 @Test public void heatCapFollowsThreeHundredPlusThreeSmithingPlusThreeFiremaking(){
  assertEquals(306,Native950SmithingMetals.unbonusedHeatCap(1,1));
  assertEquals(894,Native950SmithingMetals.unbonusedHeatCap(99,99));
  assertEquals(960,Native950SmithingMetals.unbonusedHeatCap(110,110));
  assertEquals(1060,Native950SmithingMetals.maximumHeat(44844,110,110));
  assertEquals(1010,Native950SmithingMetals.maximumHeat(2349,110,110));
 }
 @Test public void materialBonusUsesThePerMetalMilestones(){
  assertEquals(0,Native950SmithingMetals.materialBonus(2349,3));
  assertEquals(50,Native950SmithingMetals.materialBonus(2349,4));
  assertEquals(50,Native950SmithingMetals.materialBonus(2349,110));
  assertEquals(0,Native950SmithingMetals.materialBonus(2351,10));
  assertEquals(50,Native950SmithingMetals.materialBonus(2351,11));
  assertEquals(100,Native950SmithingMetals.materialBonus(2351,15));
  assertEquals(100,Native950SmithingMetals.materialBonus(57435,109));
 }
 @Test public void progressMultipliersSplitTheUnbonusedCapIntoThirds(){
  assertEquals(20,Native950SmithingMetals.progressPerStrike(2349,1,900,900));
  assertEquals(20,Native950SmithingMetals.progressPerStrike(2349,1,600,900));
  assertEquals(16,Native950SmithingMetals.progressPerStrike(2349,1,599,900));
  assertEquals(16,Native950SmithingMetals.progressPerStrike(2349,1,300,900));
  assertEquals(13,Native950SmithingMetals.progressPerStrike(2349,1,299,900));
  assertEquals(13,Native950SmithingMetals.progressPerStrike(2349,1,1,900));
  assertEquals(10,Native950SmithingMetals.progressPerStrike(2349,1,0,900));
  // A +100 material bonus keeps the same absolute switch points, so 1000/1000 heat is still high heat.
  assertEquals(20,Native950SmithingMetals.progressPerStrike(2349,1,1000,900));
  // +1 base progress past the metal's milestone (bronze 8, elder rune 99).
  assertEquals(22,Native950SmithingMetals.progressPerStrike(2349,8,900,900));
  assertEquals(17,Native950SmithingMetals.progressPerStrike(2349,8,599,900));
  assertEquals(14,Native950SmithingMetals.progressPerStrike(2349,8,299,900));
  assertEquals(11,Native950SmithingMetals.progressPerStrike(2349,8,0,900));
 }
 @Test public void reheatRefillsTheCapInSixFourOrTwoTicks(){
  assertEquals(160,Native950SmithingMetals.basicHeatPerTick(110,110));
  assertEquals(51,Native950SmithingMetals.basicHeatPerTick(1,1));
  assertEquals(Native950SmithingMetals.unbonusedHeatCap(99,99),Native950SmithingMetals.basicHeatPerTick(99,99)*6);
  assertEquals(6,Native950SmithingMetals.reheatTicks(2349,1));
  assertEquals(4,Native950SmithingMetals.reheatTicks(2349,3));
  assertEquals(2,Native950SmithingMetals.reheatTicks(2349,7));
  for(int level=1;level<=110;level++)for(int fire=1;fire<=110;fire+=7){
   int ticks=Native950SmithingMetals.reheatTicks(44844,level);
   assertTrue(Native950SmithingMetals.heatPerTick(44844,level,fire)*ticks>=Native950SmithingMetals.maximumHeat(44844,level,fire));
  }
 }
 @Test public void smeltingAndDoubleBarMilestonesMatchTheWikiTables(){
  assertEquals(5,Native950SmithingMetals.smeltingTicks(2349,1));
  assertEquals(4,Native950SmithingMetals.smeltingTicks(2349,2));
  assertEquals(3,Native950SmithingMetals.smeltingTicks(2349,5));
  assertEquals(5,Native950SmithingMetals.smeltingTicks(57435,100));
  assertEquals(4,Native950SmithingMetals.smeltingTicks(57435,101));
  assertEquals(3,Native950SmithingMetals.smeltingTicks(57435,106));
  assertEquals(9,Native950SmithingMetals.doubleBarLevel(2349));
  assertEquals(103,Native950SmithingMetals.doubleBarLevel(57435));
  assertEquals(11,Native950SmithingMetals.all().size());
 }
 @Test public void initialHeatIsColdUntilTheCreationAtFullHeatLevel(){
  assertFalse(Native950SmithingMetals.startsAtFullHeat(2349,5));
  assertTrue(Native950SmithingMetals.startsAtFullHeat(2349,6));
  assertFalse(Native950SmithingMetals.startsAtFullHeat(44844,97));
  assertTrue(Native950SmithingMetals.startsAtFullHeat(44844,98));
 }

 // --- SKILLS11: the unfinished smithing item and per-strike experience (the engine loop is proven by the acceptances) ---
 /** Unfinished smithing item: product, heat and progress ride on the item's saved charges and instance UUID. */
 @Test public void unfinishedItemCarriesItsProjectInItsPerInstanceState(){
  Item item=Native950SmithingUnfinished.create(45742,1060);
  assertTrue(Native950SmithingUnfinished.marked(item));assertEquals(45742,Native950SmithingUnfinished.product(item));
  assertEquals(1060,Native950SmithingUnfinished.heat(item));assertEquals(0,Native950SmithingUnfinished.progress(item));assertFalse(Native950SmithingUnfinished.capeBonus(item));
  java.util.UUID identity=(java.util.UUID)item.getAttributes().get(com.rs.game.player.TemporaryAttributes.Key.ITEM_UUID);
  Native950SmithingUnfinished.update(item,530,7999,true);
  assertEquals(530,Native950SmithingUnfinished.heat(item));assertEquals(7999,Native950SmithingUnfinished.progress(item));assertTrue(Native950SmithingUnfinished.capeBonus(item));
  assertEquals(45742,Native950SmithingUnfinished.product(item));
  assertEquals(identity.getMostSignificantBits(),((java.util.UUID)item.getAttributes().get(com.rs.game.player.TemporaryAttributes.Key.ITEM_UUID)).getMostSignificantBits());
  // A second update must overwrite (Item.setCharges ignores values whose sum with the old charges overflows).
  Native950SmithingUnfinished.update(item,0,8000,false);assertEquals(0,Native950SmithingUnfinished.heat(item));assertEquals(8000,Native950SmithingUnfinished.progress(item));
  Native950ItemState saved=Native950ItemState.decode(Native950ItemState.capture(item).encode());
  Item restored=saved.materialize(Native950SmithingUnfinished.ID,1);
  assertTrue(Native950SmithingUnfinished.marked(restored));assertEquals(8000,Native950SmithingUnfinished.progress(restored));assertEquals(45742,Native950SmithingUnfinished.product(restored));
  assertFalse(Native950SmithingUnfinished.marked(new Item(Native950SmithingUnfinished.ID,1)));
  assertNotEquals(Native950ItemState.capture(Native950SmithingUnfinished.create(1205,0)).instanceId(),Native950ItemState.capture(Native950SmithingUnfinished.create(1205,0)).instanceId());
 }
 /** Smithing "Experience and progress values": experience is paid per strike, uniformly, and sums to the exact total. */
 @Test public void perStrikeExperienceSumsExactlyToTheWikiTotal(){
  assertEquals(8.8,Native950SmithingProject.xpBetween(1200,3000,0,22),1e-9);
  double sum=0;int progress=0;int[] strikes={22,17,14,11,22,22,20,16};int i=0;
  while(progress<8000){int next=Math.min(8000,progress+strikes[i++%strikes.length]);sum+=Native950SmithingProject.xpBetween(80000,8000,progress,next);progress=next;}
  assertEquals(80000,sum,1e-6);
  sum=0;for(int p=0;p<10560;p+=37)sum+=Native950SmithingProject.xpBetween(282240,10560,p,Math.min(10560,p+37));assertEquals(282240,sum,1e-6);
  assertEquals(0,Native950SmithingProject.xpBetween(1200,3000,3000,3100),1e-9);
 }
 /** Smithing cape: +5 base progress before the heat multiplier; Superheat Form lifts low/medium heat one band. */
 @Test public void capeBaseProgressIsAddedBeforeTheHeatMultiplier(){
  assertEquals(32,Native950SmithingMetals.progressPerStrike(2349,8,900,900,false,5));
  assertEquals(15,Native950SmithingMetals.progressPerStrike(2349,1,0,900,false,5));
  assertEquals(20,Native950SmithingMetals.progressPerStrike(2349,1,599,900,true,0));
 }
 /** Varrock armour tiers, double bar percentages, ring of forging account charges and the Blast Furnace table. */
 @Test public void smithingBoostTablesMatchTheWiki(){
  assertArrayEquals(new int[]{4,3,2,1},Native950SmithingBoosts.VARROCK_PERCENT);
  assertArrayEquals(new int[]{2349,2351,2353},Native950SmithingBoosts.VARROCK_BARS[0]);
  assertArrayEquals(new int[]{44842,44844},Native950SmithingBoosts.VARROCK_BARS[3]);
  assertEquals(100,Native950SmithingBoosts.DOUBLE_BAR);assertEquals(10,Native950SmithingBoosts.HELMET_DOUBLE_BAR);
  assertEquals(140,Native950SmithingBoosts.RING_CHARGES);assertEquals(5,Native950SmithingBoosts.AUTOHEAT_COAL);assertEquals(30,Native950SmithingBoosts.AUTOHEAT_PERCENT);
  assertEquals(145,Native950SmithingBoosts.TAG);
  assertTrue(Native950SmithingBoosts.validSaved(new byte[]{1,1}));assertTrue(Native950SmithingBoosts.validSaved(new byte[]{1,(byte)139}));
  assertFalse(Native950SmithingBoosts.validSaved(new byte[]{1,0}));assertFalse(Native950SmithingBoosts.validSaved(new byte[]{1,(byte)140}));
  assertFalse(Native950SmithingBoosts.validSaved(new byte[]{2,5}));assertFalse(Native950SmithingBoosts.validSaved(new byte[]{1,5,0}));
  // Blast Furnace "Experience": steel 17.5, mithril 30, adamant 37.5, rune 50; levels 20/30/40/50; 2,500 coin fee.
  int[][] bf=Native950BlastFurnace.BARS;
  assertArrayEquals(new int[]{440,2353,20,175},bf[0]);assertArrayEquals(new int[]{447,2359,30,300},bf[1]);
  assertArrayEquals(new int[]{449,2361,40,375},bf[2]);assertArrayEquals(new int[]{451,2363,50,500},bf[3]);
  assertEquals(2500,Native950BlastFurnace.FEE);assertEquals(28,Native950BlastFurnace.CAPACITY);
  assertEquals(24,Native950SmithingAssets.SKILLS11_ROWS);
 }
}

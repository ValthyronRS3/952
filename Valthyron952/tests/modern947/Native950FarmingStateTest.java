package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.player.Player;import io.netty.channel.embedded.EmbeddedChannel;import org.junit.*;import java.util.*;import static org.junit.Assert.*;
public class Native950FarmingStateTest {
 private EmbeddedChannel channel;private Player p;
 @Before public void setup(){channel=new EmbeddedChannel();p=Player.createNative950("farm-state",new WorldTile(3217,3258,0),channel);}
 @After public void close(){channel.finishAndReleaseAll();}
 private Native950Farming.Plot crop(long at,int remaining){return new Native950Farming.Plot(8550,3050,3307,0,5318,at,true,0,remaining);}
 private Native950Farming.Plot crop(long at,int remaining,int flags,long cycleAt){return new Native950Farming.Plot(8550,3050,3307,0,5318,at,true,0,remaining,flags,cycleAt);}
 @Test public void cropTimeAndStagesSurviveSnapshotRestore(){long now=1700000000000L;Native950Farming.Crop c=Native950Farming.crop(5318);Native950Farming.Plot a=crop(now,7);Native950Farming.restore(p,Arrays.asList(a));assertFalse(a.mature(now+c.growMillis-1));assertTrue(a.mature(now+c.growMillis));
  // Fourth pass: the varbit is chosen from the SAVED growth stage, not from wall-clock interpolation.
  assertEquals(0,a.stage());assertEquals(c.start,a.value());assertFalse(a.grown());
  Native950Farming.Plot ripe=crop(now,7,c.cycles<<13,now);assertEquals(c.cycles,ripe.stage());assertTrue(ripe.grown());assertTrue(ripe.harvestable());
  assertEquals(c.stageTable().ready,ripe.value());assertEquals(a,Native950Farming.snapshot(p).get(0));}
 @Test public void cropTypesAndMalformedSnapshotsFailClosed(){assertFalse(Native950Farming.valid(new Native950Farming.Plot(8150,3050,3307,0,5318,1,true,0,7)));assertFalse(Native950Farming.valid(crop(-1,7)));assertFalse(Native950Farming.valid(crop(1,61)));assertFalse(Native950Farming.valid(crop(1,0)));assertFalse(Native950Farming.valid(new Native950Farming.Plot(8550,-1,3307,0,0,0,true,0,0)));assertFalse(Native950Farming.valid(new Native950Farming.Plot(8550,1,1,0,0,1,true,0,0)));}
 @Test public void invalidRestoreDoesNotEraseExistingProgress(){Native950Farming.Plot a=crop(1000,7);Native950Farming.restore(p,Arrays.asList(a));try{Native950Farming.restore(p,Arrays.asList(a,a));fail();}catch(IllegalArgumentException expected){}assertEquals(1,Native950Farming.snapshot(p).size());assertEquals(a,Native950Farming.snapshot(p).get(0));}
 @Test public void distinctSceneryTilesOfOnePatchCannotCreateDuplicateCrops(){Native950Farming.Plot a=crop(1000,7),b=new Native950Farming.Plot(8550,3051,3307,0,5318,1000,true,0,7);try{Native950Farming.restore(p,Arrays.asList(a,b));fail();}catch(IllegalArgumentException expected){}assertTrue(Native950Farming.snapshot(p).isEmpty());}
 @Test public void snapshotsCannotBeMutatedByCaller(){Native950Farming.restore(p,Arrays.asList(crop(1000,7)));try{Native950Farming.snapshot(p).clear();fail();}catch(UnsupportedOperationException expected){}assertEquals(1,Native950Farming.snapshot(p).size());}
 @Test public void allAdmittedCropsHaveBoundedOriginalRatesAndGrowth(){assertEquals(102,Native950Farming.crops().size()); /* SKILLS15: + bogwart spore, mourning lily seed (Havenhythe Part II, 28 Sep 2026) */for(Native950Farming.Crop c:Native950Farming.crops()){assertTrue(c.level>=1&&c.level<=120);
  // The crystal tree grows instantly (cycle 0); spirit and elder trees take 12 x 320 minutes, the money tree 4 x 640.
  boolean instant=c.seed==32264;assertTrue(instant?c.growMillis==0:c.growMillis>=60000L&&c.growMillis<=4L*86400000L);
  // Trees award everything at Check-health and wendlewick publishes no harvest XP, so only plant XP is always positive.
  assertTrue(c.plantXp>0);assertTrue(c.harvestXp>=0);assertTrue(c.checkXp>=0);assertTrue(c.hasCheckHealth()==(c.checkXp>0)||c.seed==48770); // the money tree pays its check XP on the first pick
  assertTrue(c.stages>=(instant?0:1));assertEquals(c.stages,c.cycles);assertTrue(c.cycleMinutes>0&&c.cycles*c.cycleMinutes*60000L==c.growMillis);
  // Stinkshroom 48765 is the largest published predetermined yield (1 harvest action x 45 mushrooms).
  assertTrue(c.yield(3)>=c.yield(0));assertTrue(c.yield(3)<=45);assertTrue(c.seeds>=1&&c.seeds<=4);
  assertTrue(c.usesHarvestLives()?(c.low>0&&c.high>0):(c.maxPicks>=1&&c.yieldPerPick>=1));
  assertNotNull(Native950FarmingPatches.stages(c.seed));}}
 /** [[Farming#Harvest lives]]: chanceToSave = (statRandom+1)/256 with the crop's published low/high pair. */
 @Test public void statRandomInterpolatesThePublishedLowHighPair(){
  Native950Farming.Crop potato=Native950Farming.crop(5318),guam=Native950Farming.crop(5291);
  assertEquals(101,potato.low);assertEquals(180,potato.high);assertEquals(25,guam.low);assertEquals(80,guam.high);
  assertEquals(101,Native950Farming.statRandom(potato.low,potato.high,1));
  assertEquals(140,Native950Farming.statRandom(potato.low,potato.high,50));
  assertEquals(180,Native950Farming.statRandom(potato.low,potato.high,99));
  assertEquals(180,Native950Farming.statRandom(potato.low,potato.high,120)); // levels above 99 do not help
  assertEquals(80,Native950Farming.statRandom(guam.low,guam.high,99));
  // Magic secateurs raise low and high by 10% before the interpolation (wiki worked example: 154 at 50).
  assertEquals(154,Native950Farming.statRandom(potato.low*110/100,potato.high*110/100,50));
 }
 @Test public void harvestLivesAreBoundedByTheRollAndTheCompostTier(){
  Native950Farming.Crop potato=Native950Farming.crop(5318);
  for(int rank=0;rank<4;rank++)assertEquals(3+rank,Native950Farming.harvestAmount(potato,99,rank,b->255)); // every roll misses
  assertEquals(60,Native950Farming.harvestAmount(potato,1,0,b->0));                                        // every roll saves
  assertEquals(3,Native950Farming.harvestAmount(potato,99,0,b->255));
  assertEquals(6,Native950Farming.harvestAmount(potato,99,3,b->255));
  assertEquals(3,Native950Farming.harvestAmount(potato,50,0,b->141));  // statRandom 140: 141 misses, 140 saves
  assertEquals(60,Native950Farming.harvestAmount(potato,50,0,b->140));
  assertEquals(60,Native950Farming.harvestAmount(potato,50,0,true,b->154)); // magic secateurs move the boundary
  assertEquals(3,Native950Farming.harvestAmount(potato,50,0,true,b->155));
 }
 /** Growth advances only inside the crop's midnight-aligned 5-minute windows; a diseased crop dies on the next one. */
 @Test public void growthAdvancesOnlyOnCycleBoundariesAndDiseasePersists(){
  Native950Farming.Crop potato=Native950Farming.crop(5318);long period=potato.cycleMillis();long start=period*1000L;
  Native950Farming.Plot a=crop(start,7,0,start);
  assertEquals(0,Native950Farming.advance(a,start+period-1,b->1).stage());
  assertEquals(1,Native950Farming.advance(a,start+period,b->1).stage());
  assertEquals(potato.cycles,Native950Farming.advance(a,start+period*10,b->1).stage());
  assertTrue(Native950Farming.advance(a,start+period*10,b->1).grown());
  Native950Farming.Plot sick=Native950Farming.advance(a,start+period,b->0);
  assertTrue(sick.diseased());assertEquals(0,sick.stage());
  // Farming update history, 7 Nov 2022: diseased crops "will remain in this state until cured" instead of dying.
  Native950Farming.Plot still=Native950Farming.advance(sick,start+period*9,b->1);assertTrue(still.diseased());assertFalse(still.dead());assertEquals(0,still.stage());
  // Watering and a paid gardener both suppress the roll for that window.
  assertFalse(Native950Farming.advance(crop(start,7,Native950Farming.WATERED,start),start+period,b->0).diseased());
  assertFalse(Native950Farming.advance(crop(start,7,Native950Farming.PROTECTED,start),start+period,b->0).diseased());
 }
 /** [[Farming#Flower patch]] protection table and the level-only [[Flower harvester]] ranks. */
 @Test public void flowerProtectionAndHarvesterRanksFollowTheWikiTable(){
  for(int allotment:new int[]{5318,5319,5322})assertTrue(Native950FarmingPatches.flowerProtects(5096,allotment));
  assertFalse(Native950FarmingPatches.flowerProtects(5096,5324));assertFalse(Native950FarmingPatches.flowerProtects(5096,5321));
  assertTrue(Native950FarmingPatches.flowerProtects(5097,5324));assertFalse(Native950FarmingPatches.flowerProtects(5097,5318));
  assertTrue(Native950FarmingPatches.flowerProtects(5098,5321));assertFalse(Native950FarmingPatches.flowerProtects(5098,5324));
  for(int allotment:new int[]{5318,5319,5324,5322,5320,5323,5321}){
   assertTrue(Native950FarmingPatches.flowerProtects(14589,allotment));
   assertTrue(Native950FarmingPatches.flowerProtects(58976,allotment));
   for(int inert:new int[]{5099,5100,28265})assertFalse(Native950FarmingPatches.flowerProtects(inert,allotment));
  }
  int[][] ranks={{1,1},{34,1},{35,2},{54,2},{55,3},{64,3},{65,4},{99,4},{120,4}};
  for(int[] row:ranks)for(int seed:new int[]{5096,5097,5098})
   assertEquals("rank for "+seed+" at "+row[0],row[1],Native950FarmingPatches.flowerHarvesterRank(seed,row[0]));
  for(int seed:new int[]{5099,5100,14589,28265})assertEquals(1,Native950FarmingPatches.flowerHarvesterRank(seed,120));
  assertEquals(4,Native950FarmingPatches.flowerHarvesterRank(58976,120)); // Flower harvester: "and textiles (e.g. starbloom flowers)"
 }
 /** [[Farming#Immunity]]: poison ivy bushes never become diseased, and nothing else in the table is immune. */
 @Test public void onlyPoisonIvyEvilTurnipMoneyAndCrystalTreesAreImmune(){
  for(Native950Farming.Crop c:Native950Farming.crops())assertEquals("immunity for "+c.seed,c.seed==5106||c.seed==12148||c.seed==48770||c.seed==32264,Native950FarmingPatches.immune(c.seed));
  Native950Farming.Crop ivy=Native950Farming.crop(5106);long period=ivy.cycleMillis(),start=period*1000L;
  Native950Farming.Plot a=new Native950Farming.Plot(7577,3181,3357,0,5106,start,true,0,1,0,start);
  assertFalse(Native950Farming.advance(a,start+period,b->0).diseased());
  assertEquals(1,Native950Farming.advance(a,start+period,b->0).stage());
 }
 /** Version-4 saves must still decode, and every version-5 bit must survive encode/decode. */
 @Test public void plotStateRoundTripsThroughVersionFiveAndVersionFourStillDecodes()throws Exception{
  Native950Farming.Crop potato=Native950Farming.crop(5318);long now=1700000000000L;
  int flags=Native950Farming.WATERED|Native950Farming.PROTECTED|(potato.cycles<<13);
  Native950Farming.Plot rich=crop(now,7,flags,now);
  Native950SkillProgress progress=new Native950SkillProgress(new int[128],new int[64],Arrays.asList(rich),0,0,false);
  Native950SkillProgress back=Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(progress.encode())));
  Native950Farming.Plot restored=back.plots().get(0);
  assertEquals(flags,restored.flags);assertEquals(now,restored.cycleAt);assertTrue(restored.watered()&&restored.guarded());
  assertEquals(potato.cycles,restored.stage());assertEquals(7,restored.harvestRemaining);
  // The whole v5 suffix is 4 (plot count) + 12 (flags+cycleAt) bytes for one plot; drop it and relabel as v4.
  byte[] five=progress.encode();byte[] four=Arrays.copyOf(five,five.length-16);four[3]=4;
  Native950SkillProgress legacy=Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(four)));
  Native950Farming.Plot old=legacy.plots().get(0);
  assertEquals(0,old.flags);assertEquals(0,old.cycleAt);assertEquals(5318,old.seedId);assertEquals(now,old.plantedAt);assertEquals(7,old.harvestRemaining);
 }

 @Test public void compostAddsHarvestLivesAndLevelAffectsConservation(){
  Native950Farming.Crop potato=Native950Farming.crop(5318),herb=Native950Farming.crop(5291);
  assertEquals(3,Native950Farming.harvestAmount(potato,1,0,b->255));
  assertEquals(6,Native950Farming.harvestAmount(potato,1,3,b->255));
  assertEquals(60,Native950Farming.harvestAmount(potato,99,0,b->30));
  assertEquals(60,Native950Farming.harvestAmount(herb,9,3,b->0));
  final int[] roll={0};assertEquals(12,Native950Farming.harvestAmount(potato,99,3,b->roll[0]++%2==0?0:255));
 }
 /** [[Seeds#Flowers]]: every flower yields 3 and the harvest XP is granted once for that single pick. */
 @Test public void flowerYieldDoesNotScaleWithCompostAndLimpwurtXpIsPerPatch(){
  for(int rank=0;rank<4;rank++){
   assertEquals(3,Native950Farming.harvestAmount(Native950Farming.crop(5096),99,rank,b->0));
   assertEquals(3,Native950Farming.harvestAmount(Native950Farming.crop(5100),99,rank,b->0));
  }
  assertEquals(3,Native950Farming.crop(5100).yieldPerPick);assertEquals(3,Native950Farming.crop(5096).yieldPerPick);
  assertEquals(120,Native950Farming.crop(5100).harvestExperience(),0);
  assertEquals(47,Native950Farming.crop(5096).harvestExperience(),0);
  // [[Ultracompost]] skill1exp = 34, not the third pass's 36.
  assertEquals(18,Native950Farming.compostExperience(6032),0);assertEquals(26,Native950Farming.compostExperience(6034),0);assertEquals(34,Native950Farming.compostExperience(43966),0);assertEquals(0,Native950Farming.compostExperience(1925),0);
 }
 /** [[Seed dibber]] 5343 plants seeds; the [[Gardening trowel]] 5325 only plants tree and fruit-tree saplings. */
 @Test public void plantingToolsFollowTheRetailSplit(){
  assertEquals(5343,Native950Farming.DIBBER);assertEquals(5325,Native950Farming.TROWEL);
  for(Native950Farming.Crop c:Native950Farming.crops()){
   boolean sapling=c.type==1||c.type==4||c.type==11||c.type==12||c.type==13; // trees, fruit trees, calquat, spirit and elder trees
   assertEquals("tool for seed "+c.seed,sapling?5325:5343,c.plantTool());
   assertEquals("planted item for seed "+c.seed,sapling?c.sapling:c.seed,c.planted());
  }
 }
 /** [[Ranarr seed]] 21.5, [[Asgarnian seed]] 10.5, [[Avantoe seed]] 54.5, [[Wergali seed]] harvest 51.5, hops 4 seeds except jute. */
 @Test public void correctedSeedRowsMatchTheWikiInfoboxes(){
  assertEquals(21.5,Native950Farming.crop(5295).plantXp,0);
  assertEquals(10.5,Native950Farming.crop(5308).plantXp,0);
  assertEquals(54.5,Native950Farming.crop(5298).plantXp,0);
  assertEquals(52.8,Native950Farming.crop(14870).plantXp,0);assertEquals(51.5,Native950Farming.crop(14870).harvestXp,0);
  assertEquals(80,Native950Farming.crop(5311).growMillis/60000L);
  for(int hops:new int[]{5305,5307,5308,5309,5310,5311,58882,28263,28264})assertEquals("hops "+hops,4,Native950Farming.crop(hops).seeds);
  assertEquals(3,Native950Farming.crop(5306).seeds); // jute is the only 3-seed hops crop
 }
 @Test public void maximumHarvestSurvivesSnapshotAndRejectsUnboundedCounts(){
  Native950Farming.Plot maximum=crop(1000,60);assertTrue(Native950Farming.valid(maximum));
  Native950Farming.restore(p,Arrays.asList(maximum));assertEquals(60,Native950Farming.snapshot(p).get(0).harvestRemaining);
  assertFalse(Native950Farming.valid(crop(1000,61)));
  assertFalse(Native950Farming.valid(new Native950Farming.Plot(7847,3054,3307,0,5096,1000,true,3,4)));
 }
}

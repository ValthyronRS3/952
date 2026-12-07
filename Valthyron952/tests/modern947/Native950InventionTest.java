package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.player.Player;import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData;import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData.Component;import io.netty.channel.embedded.EmbeddedChannel;import org.junit.*;import java.util.*;import static org.junit.Assert.*;
public class Native950InventionTest {
 private Player player;private EmbeddedChannel channel;
 @Before public void setup(){channel=new EmbeddedChannel();player=Player.createNative950("invention-unit",new WorldTile(3217,3258,0),channel);player.setActive(true);}
 @After public void close(){channel.finishAndReleaseAll();}
 @Test public void cappedRollsAreDiscardedWithoutRerollingOrReducingOldSavedStock(){
  int[] stock=new int[128],add=new int[128];stock[1]=99999;add[1]=3;add[2]=1;stock[82]=1999999999;add[82]=2;
  assertEquals(3,Native950Invention.addCapped(stock,add));assertEquals(100000,stock[1]);assertEquals(1,stock[2]);assertEquals(2000000000,stock[82]);
  stock[1]=150000;assertEquals(5,Native950Invention.addCapped(stock,add));assertEquals(150000,stock[1]);
 }
 @Test public void pouchOnlyAcceptsItsOwnNonItemIcon(){
  assertTrue(Native950InventionUi.target((1473<<16)|9,1,-1));
  assertFalse(Native950InventionUi.target((1473<<16)|5,0,-1));
  assertFalse(Native950InventionUi.target((1473<<16)|9,0,-1));
  assertFalse(Native950InventionUi.target((1473<<16)|9,0,1511));
 }
 @Test public void unlockRequirementsAreBaseLevelsNotTemporaryBoosts(){
  for(int skill:new int[]{com.rs.game.player.Skills.CRAFTING,com.rs.game.player.Skills.SMITHING,com.rs.game.player.Skills.DIVINATION})player.getSkills().setLevelWithoutRefresh(skill,99);
  assertNotNull(Native950Invention.requirement(player));
  for(int skill:new int[]{com.rs.game.player.Skills.CRAFTING,com.rs.game.player.Skills.SMITHING,com.rs.game.player.Skills.DIVINATION})player.getSkills().setXpWithoutRefresh(skill,com.rs.game.player.Skills.getXPForLevel(skill,80));
  assertNull(Native950Invention.requirement(player));
 }
 @Test public void newCharactersHaveNoFreeComponents(){assertArrayEquals(new int[128],Native950Invention.materials(player));}
 @Test public void saveSnapshotsCannotMutatePlayerAndRestoreClonesInput(){int[] a=new int[128];a[3]=12;Native950Invention.restoreMaterials(player,a);a[3]=19;int[] b=Native950Invention.materials(player);assertEquals(12,b[3]);b[3]=99;assertEquals(12,Native950Invention.materials(player)[3]);}
 @Test(expected=IllegalArgumentException.class) public void rejectsNegativeSavedComponents(){int[] a=new int[128];a[1]=-1;Native950Invention.restoreMaterials(player,a);}
 @Test(expected=IllegalArgumentException.class) public void rejectsWrongSavedShape(){Native950Invention.restoreMaterials(player,new int[127]);}
 @Test public void overflowRefusesWholeMaterialReward(){int[] stock=new int[128],add=new int[128];stock[0]=Integer.MAX_VALUE;add[0]=1;add[1]=1;assertFalse(Native950Invention.canAdd(stock,add));assertEquals(0,stock[1]);}
 @Test public void junkUsesNew950SlotNotHistoricalComponents(){ItemDisassembleData d=new ItemDisassembleData(8,1,0.3,100,new Component[]{new Component("Base parts",1,1,.5)});int[] r=Native950Invention.roll(d,new Random(1));assertEquals(8,r[82]);assertEquals(0,r[75]);}
 @Test public void guaranteedAndWeightedComponentsRetain910Quantities(){ItemDisassembleData d=new ItemDisassembleData(8,1,0.3,0,new Component[]{new Component("Base parts",1,3,1),new Component("Blade parts",2,1,.5)});int[] r=Native950Invention.roll(d,new Random(1));assertEquals(3,r[1]);assertEquals(8,r[2]);assertEquals(0,r[82]);}
 @Test public void researchAffectsEveryOrdinaryDisassemblyButNotGuaranteedMaterials(){
  ItemDisassembleData d=new ItemDisassembleData(1,1,1,100,new Component[]{new Component("Special",3,2,1),new Component("Base parts",1,1,.5)});
  Random high=new Random(){public double nextDouble(){return .90;}};
  int[] before=Native950Invention.roll(d,high,0),after=Native950Invention.roll(d,high,9);
  assertEquals(1,before[82]);assertEquals(0,after[82]);assertEquals(1,after[1]);assertEquals(2,before[3]);assertEquals(2,after[3]);
  assertEquals(40.4,Native950InventionResearch.effectiveJunk(50.5,9),.00001);
 }
 @Test public void researchHasNoFreeUnlocksAndRejectsInvalidRestores(){
  assertEquals(0,Native950InventionResearch.tier(player));Native950InventionResearch.restore(player,3);assertEquals(.95,Native950InventionResearch.multiplier(Native950InventionResearch.tier(player)),0);
  try{Native950InventionResearch.restore(player,10);fail("Invalid research accepted");}catch(IllegalArgumentException expected){}
  assertEquals(3,Native950InventionResearch.tier(player));
 }
 /** Wiki Junk#Calculation truncates to three decimals; a stored chance has one and a multiplier two,
  * so the truncation's whole job is to remove binary-floating-point drift. These compare exactly. */
 @Test public void junkReductionTruncatesToThreeDecimals(){
  assertEquals(40.4,Native950InventionResearch.effectiveJunk(50.5,9),0);// 50.5*0.80, not 40.400000000000006
  assertEquals(97.911,Native950InventionResearch.effectiveJunk(98.9,1),0);// 98.9*0.99, not 97.91100000000001
  assertEquals(27.368,Native950InventionResearch.effectiveJunk(31.1,6),0);// 31.1*0.88
  assertEquals(0.0,Native950InventionResearch.effectiveJunk(0,9),0);
  assertEquals(100.0,Native950InventionResearch.effectiveJunk(100,0),0);
 }
 @Test public void analyseWordingMatchesTheWikiThresholds(){
  assertEquals("often",Native950Invention.label(0.85));assertEquals("often",Native950Invention.label(0.201));
  assertEquals("sometimes",Native950Invention.label(0.20));assertEquals("sometimes",Native950Invention.label(0.05));
  assertEquals("rarely",Native950Invention.label(0.049));assertEquals("rarely",Native950Invention.label(0.001));
 }
 @Test public void blueprintTableLoadsAllOneHundredAndFiftyNineRows(){
  java.util.List<Native950InventionBlueprints.Blueprint> rows=Native950InventionBlueprints.table();
  assertEquals(159,rows.size());
  for(int i=0;i<rows.size();i++){Native950InventionBlueprints.Blueprint b=rows.get(i);
   assertEquals(i,b.index);assertTrue(b.name+" level",b.level>=1&&b.level<=118);assertTrue(b.name+" xp",b.perfectXp>0);
   assertTrue(b.name+" kind",b.kind>=0&&b.kind<=3);
   if(b.prerequisiteId>=0)assertNotNull(b.name+" prerequisite",Native950InventionBlueprints.byId(b.prerequisiteId));}
  assertEquals(200.0,Native950InventionBlueprints.byId(3).perfectXp,0);// wiki Blueprints: Charge pack
  assertEquals(1541.0,Native950InventionBlueprints.byId(14).perfectXp,0);// wiki Junk refiner
  assertEquals(800.0,Native950InventionBlueprints.byId(151).perfectXp,0);// wiki override: Augmented mattock
  for(int i=Native950InventionBlueprints.JUNK_FIRST;i<=Native950InventionBlueprints.JUNK_LAST;i++)
   assertEquals("Junk chance reduction "+(i-Native950InventionBlueprints.JUNK_FIRST+1),Native950InventionBlueprints.byIndex(i).name);
 }
 @Test public void manufactureTableRowsAreWellFormed(){
  java.util.List<Native950Invention.Spec> specs=Native950Invention.specs();assertEquals(83,specs.size());
  java.util.Set<Integer> seen=new HashSet<>();
  for(Native950Invention.Spec s:specs){assertTrue("duplicate "+s.product,seen.add(s.product));
   assertTrue(s.name,s.level>=1&&s.level<=120);assertTrue(s.name,s.quantity>=1&&s.quantity<=1000);
   assertTrue(s.name,s.inventionXp>0);assertTrue(s.name,s.ticks>=2&&s.ticks<=5);
   assertNotNull(s.name+" blueprint",Native950InventionBlueprints.byId(s.blueprintId));
   assertTrue(s.name+" secondary",s.secondaryParam==0||Native950Invention.engineSkill(s.secondaryParam)>=0);}
 }
 @Test public void discoveryBitsRoundTripAndRejectOutOfRange(){
  byte[] empty=Native950InventionDiscovery.validateSnapshot(null);assertEquals(20,empty.length);
  byte[] bits=new byte[20];bits[0]=1;bits[19]=0x7f;// bit0 and bits152..158
  assertArrayEquals(bits,Native950InventionDiscovery.validateSnapshot(bits));
  byte[] tooHigh=new byte[20];tooHigh[19]=(byte)0x80;// bit159 does not exist
  try{Native950InventionDiscovery.validateSnapshot(tooHigh);fail("Out-of-range blueprint bit accepted");}catch(IllegalArgumentException expected){}
  try{Native950InventionDiscovery.validateSnapshot(new byte[19]);fail("Wrong block length accepted");}catch(IllegalArgumentException expected){}
  Native950InventionDiscovery.restore(player,bits);
  assertTrue(Native950InventionDiscovery.discovered(player,0));
  assertArrayEquals(bits,Native950InventionDiscovery.snapshot(player));
  Native950InventionDiscovery.discoverAll(player);
  int count=0;for(boolean b:Native950InventionDiscovery.discovered(player))if(b)count++;
  assertEquals(150,count);// the nine junk rows follow the research byte, not this block
 }
 @Test public void skillProgressCarriesTheInventionBlockAcrossVersions()throws Exception{
  Native950InventionDiscovery.discoverAll(player);Native950InventionRefiner.restore(player,5);
  Native950SkillProgress saved=new Native950SkillProgress(new int[128],new int[64],java.util.Collections.<Native950Farming.Plot>emptyList(),
    0,0,false,new int[2],0,new boolean[12],new int[2],new int[0],
    Native950SkillProgress.V5.create().invention(Native950InventionDiscovery.snapshot(player),5));
  byte[] bytes=saved.encode();
  assertEquals(5,bytes[3]);// schema version
  // Forward offset: empty V4 prefix, Fletching/melee/Prayer/Runecrafting, four empty
  // variable blocks, then Agility/Archaeology/Construction/Divination/Farming/Firemaking/Fishing.
  // Appended quest/music/feature fields must not move Invention.
  int inventionAt=806+14+Native950SkillProgress.RUNECRAFTING_BLOCK_BYTES+8+22+5+2+1+4+12+1;
  assertEquals(20,((bytes[inventionAt]&255)<<8)|(bytes[inventionAt+1]&255));
  assertEquals(5,bytes[inventionAt+2+20]&255);
  Native950SkillProgress back=Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes)));
  assertArrayEquals(saved.blueprints(),back.blueprints());assertEquals(5,back.refinerProgress);
  byte[] legacy=java.util.Arrays.copyOfRange(bytes,0,806);legacy[3]=4;
  Native950SkillProgress old=Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(legacy)));
  assertEquals(0,old.refinerProgress);assertArrayEquals(new byte[20],old.blueprints());
 }
 @Test public void junkRefinerCapacityFollowsTheWikiTable(){
  assertEquals(9,Native950InventionRefiner.capacity(1));assertEquals(9,Native950InventionRefiner.capacity(21));
  assertEquals(10,Native950InventionRefiner.capacity(22));assertEquals(10,Native950InventionRefiner.capacity(29));
  assertEquals(11,Native950InventionRefiner.capacity(30));assertEquals(12,Native950InventionRefiner.capacity(40));
  assertEquals(13,Native950InventionRefiner.capacity(50));assertEquals(14,Native950InventionRefiner.capacity(60));
  assertEquals(15,Native950InventionRefiner.capacity(70));assertEquals(16,Native950InventionRefiner.capacity(80));
  assertEquals(17,Native950InventionRefiner.capacity(90));assertEquals(18,Native950InventionRefiner.capacity(100));
  assertEquals(19,Native950InventionRefiner.capacity(110));assertEquals(20,Native950InventionRefiner.capacity(120));
  assertEquals(20,Native950InventionRefiner.capacity(150));
  try{Native950InventionRefiner.validate(21);fail("Impossible refiner progress accepted");}catch(IllegalArgumentException expected){}
 }
 @Test public void perkQuicksortBreaksTiesLikeTheWikiCalculator(){
  // Calculator:Perks worked example: costs Cautious 0, Blunted 0, Eruptive 0, Precise 65, Flanking 0
  // sort into Blunted, Eruptive, Flanking, Cautious, Precise.
  Native950InventionPerkRoll.Entry[] a={new Native950InventionPerkRoll.Entry(21,0,0),new Native950InventionPerkRoll.Entry(1,0,0),
   new Native950InventionPerkRoll.Entry(4,0,0),new Native950InventionPerkRoll.Entry(30,2,65),new Native950InventionPerkRoll.Entry(65,0,0)};
  Native950InventionPerkRoll.quicksort(0,a.length-1,a);
  int[] expected={1,4,65,21,30};for(int i=0;i<5;i++)assertEquals(expected[i],a[i].perk);
 }
 @Test public void augmentedItemLadderMatchesTheEquipmentLevelTable(){
  // Wiki Equipment level: 540,000 at tier 80 from level 10, x(3T-40)/200; material multipliers 2/3/4 at levels 3/6/9.
  assertEquals(0,Native950InventionAugmented.extraXp(1,80),0);assertEquals(9000,Native950InventionAugmented.extraXp(2,80),0);
  assertEquals(540000,Native950InventionAugmented.extraXp(20,80),0);assertEquals(621000,Native950InventionAugmented.extraXp(10,90),0);
  assertEquals(1,Native950InventionAugmented.multiplier(2));assertEquals(2,Native950InventionAugmented.multiplier(5));assertEquals(4,Native950InventionAugmented.multiplier(20));
  assertFalse(Native950InventionAugmented.separatorSaved(16,0));assertTrue(Native950InventionAugmented.separatorSaved(17,0.24));assertFalse(Native950InventionAugmented.separatorSaved(18,0.25));
  assertTrue(Native950InventionAugmented.separatorSaved(19,0.49));assertFalse(Native950InventionAugmented.separatorSaved(20,0.5));
 }
 @Test public void genocidalAndProsperFollowTheWiki(){
  assertEquals(0,Native950InventionCombatPerks.genocidalFraction(100,100),0);assertEquals(0.049,Native950InventionCombatPerks.genocidalFraction(1,100),1e-12);
  assertEquals(0.025,Native950InventionCombatPerks.genocidalFraction(50,100),1e-12);assertEquals(0,Native950InventionCombatPerks.genocidalFraction(0,100),0);
  assertEquals(1280,Native950InventionToolPerks.prosperDenominator(com.rs.game.player.Skills.WOODCUTTING));
  assertEquals(2560,Native950InventionToolPerks.prosperDenominator(com.rs.game.player.Skills.MINING));
  assertEquals(120,Native950InventionToolPerks.prosperDenominator(com.rs.game.player.Skills.RUNECRAFTING));
  assertEquals(0,Native950InventionToolPerks.prosperDenominator(com.rs.game.player.Skills.COOKING));
 }
 @Test public void perkBudgetIsFiveOrSixRollsFlooredAtTheLevel(){
  Random r=new Random(3);
  for(int i=0;i<2000;i++){int b=Native950InventionPerkRoll.budget(120,false,r);assertTrue(b>=120&&b<=5*79);}
  for(int i=0;i<2000;i++){int b=Native950InventionPerkRoll.budget(137,true,r);assertTrue(b>=137&&b<=6*87);}
  assertEquals(0,Native950InventionPerkRoll.random(r,0));
 }
 @Test public void discoveryOptimisationScoresMapOntoTheSixWikiLevels(){
  Random fixed=new Random(7);
  for(int attempt=0;attempt<2000;attempt++){
   Native950InventionDiscovery.Project p=new Native950InventionDiscovery.Project(0,fixed);
   int score=p.score();assertTrue("score "+score,score>=0&&score<=12&&score%2==0);
   int level=p.optimisation();assertTrue(level>=0&&level<=5);
   assertEquals(level==5,score==0);assertEquals(level==0,score>=10);
  }
  assertArrayEquals(new double[]{.20,.40,.60,.70,.80,1.00},Native950InventionBlueprints.OPTIMISATION,0);
 }
 @Test public void malformedTableRowsFailClosed(){assertFalse(Native950Invention.validData(new ItemDisassembleData(1,0,1,0,new Component[]{new Component("X",0,1,.5)})));assertFalse(Native950Invention.validData(new ItemDisassembleData(1,1,Double.NaN,0,new Component[]{new Component("X",0,1,.5)})));assertFalse(Native950Invention.validData(new ItemDisassembleData(1,1,1,0,new Component[]{new Component("X",128,1,.5)})));}
}

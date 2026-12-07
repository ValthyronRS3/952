package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.Skills;import io.netty.channel.embedded.EmbeddedChannel;import org.junit.*;import static org.junit.Assert.*;
public class Native950ArchaeologyTest {
 private Player p;private EmbeddedChannel c;@Before public void setup(){c=new EmbeddedChannel();p=Player.createNative950("archaeology-unit",new WorldTile(3217,3258,0),c);p.setActive(true);}@After public void close(){c.finishAndReleaseAll();}
 /** Cache-free stand-in for a wiki hotspot row; the real rows come from the950 cache + TSV. */
 private static Native950ArchaeologyData.Hotspot hotspot(){
  return new Native950ArchaeologyData.Hotspot(new int[]{116393},"Centurion remains",1,8.0,1.0,80.0,40.0,25,49516,
    new int[]{49444,49445},new int[]{1000,1000},new int[]{49741,49921},new int[]{10,10},"Archaeology Guild excavation site");
 }
 @Test public void storesStartEmptyAndSnapshotsAreIndependent(){int[] a=Native950Archaeology.materials(p);assertEquals(64,a.length);a[0]=999;assertEquals(0,Native950Archaeology.materials(p)[0]);a[0]=12;Native950Archaeology.restoreMaterials(p,a);a[0]=99;assertEquals(12,Native950Archaeology.materials(p)[0]);}
 @Test(expected=IllegalArgumentException.class) public void negativeMaterialsCannotBeRestored(){int[] a=new int[64];a[1]=-1;Native950Archaeology.restoreMaterials(p,a);}
 @Test(expected=IllegalArgumentException.class) public void rejectsWrongSaveShape(){Native950Archaeology.restoreMaterials(p,new int[63]);}
 @Test public void materialSlotsAreAppendOnlyAndOnlyDamagedArtefactRemainsInBackpack(){assertEquals(0,Native950Archaeology.materialSlot(49444));assertEquals(3,Native950Archaeology.materialSlot(49514));assertEquals(-1,Native950Archaeology.materialSlot(49921));Native950Production.Recipe r=new Native950Production.Recipe("Restore",Skills.ARCHAEOLOGY,5,305.1,-1,3,new Item[]{new Item(49921,1),new Item(49460,16),new Item(49514,12)},new Item[]{new Item(49922,1)});Item[] in=Native950Archaeology.backpackInputs(r);assertEquals(1,in.length);assertEquals(49921,in[0].getId());}

 /** Wiki Mattocks table: precision drives excavation progress, focus drives the material rate. */
 @Test public void mattockPrecisionAndFocusMatchTheWikiTable(){
  assertEquals(5,Native950Archaeology.precision(49539));assertEquals(0,Native950Archaeology.focus(49539));
  assertEquals(10,Native950Archaeology.precision(49542));assertEquals(1,Native950Archaeology.focus(49542));
  assertEquals(30,Native950Archaeology.precision(49554));assertEquals(3,Native950Archaeology.focus(49554));
  assertEquals(50,Native950Archaeology.precision(49566));assertEquals(4,Native950Archaeology.focus(49566));
  assertEquals(40,Native950Archaeology.precision(49557));assertEquals(3,Native950Archaeology.focus(49557));
  assertEquals(70,Native950Archaeology.precision(49574));assertEquals(6,Native950Archaeology.focus(49574));
  assertEquals(80,Native950Archaeology.precision(49581));assertEquals(7,Native950Archaeology.focus(49581));
  assertEquals(85,Native950Archaeology.precision(49584));assertEquals(9,Native950Archaeology.focus(49584));
  assertEquals(0,Native950Archaeology.precision(995));assertEquals(0,Native950Archaeology.focus(995));
 }
 /** Module:Archaeology Hotspot Calculator Module: s = 0.21 + focus x 0.0111, in ten-thousandths. */
 @Test public void successChanceIsTwentyOnePercentPlusFocus(){
  assertEquals(2100,Native950Archaeology.successChance(49539));
  assertEquals(2211,Native950Archaeology.successChance(49542));
  assertEquals(2433,Native950Archaeology.successChance(49554));
  assertEquals(2877,Native950Archaeology.successChance(49581));
  assertEquals(3099,Native950Archaeology.successChance(49584));
  assertEquals(2100,Native950Archaeology.successChance(995));
  assertEquals(4,Native950Archaeology.EXCAVATION_TICKS);assertEquals(14,Native950Archaeology.SOIL_PERCENT);
 }
 /** Wiki Screening: 1/3/5/12/20 XP at Archaeology 1/38/71/93/111 and the stat_random formula. */
 @Test public void screeningXpBandsAndYieldFormulaFollowTheWiki(){
  assertEquals(1.0,Native950Archaeology.screeningXp(1),0.0);assertEquals(1.0,Native950Archaeology.screeningXp(37),0.0);
  assertEquals(3.0,Native950Archaeology.screeningXp(38),0.0);assertEquals(3.0,Native950Archaeology.screeningXp(70),0.0);
  assertEquals(5.0,Native950Archaeology.screeningXp(71),0.0);assertEquals(5.0,Native950Archaeology.screeningXp(92),0.0);
  assertEquals(12.0,Native950Archaeology.screeningXp(93),0.0);assertEquals(12.0,Native950Archaeology.screeningXp(110),0.0);
  assertEquals(20.0,Native950Archaeology.screeningXp(111),0.0);assertEquals(20.0,Native950Archaeology.screeningXp(120),0.0);
  assertEquals(75,Native950Archaeology.screeningHigh(37));assertEquals(88,Native950Archaeology.screeningHigh(38));
  assertEquals(88,Native950Archaeology.screeningHigh(70));assertEquals(105,Native950Archaeology.screeningHigh(71));
  assertEquals(105,Native950Archaeology.screeningHigh(92));assertEquals(140,Native950Archaeology.screeningHigh(93));
  assertEquals(140,Native950Archaeology.screeningHigh(110));assertEquals(194,Native950Archaeology.screeningHigh(111));
  assertEquals(10000*31,Native950Archaeology.screeningStat(1));
  assertEquals(10000*(31+119*(194-31)/98),Native950Archaeology.screeningStat(120));
  assertTrue(Native950Archaeology.screeningYields(1,Native950Archaeology.screeningStat(1)));
  assertFalse(Native950Archaeology.screeningYields(1,Native950Archaeology.screeningStat(1)+1));
  assertTrue(Native950Archaeology.screeningStat(120)>Native950Archaeology.screeningStat(1));
 }
 /** Weighted tables select by cumulative weight, and the last row absorbs any rounding. */
 @Test public void weightedTablesSelectByCumulativeWeight(){
  int[] ids={11,22,33},weights={1,2,7};
  assertEquals(11,Native950Archaeology.roll(ids,weights,10,0));
  assertEquals(22,Native950Archaeology.roll(ids,weights,10,1));
  assertEquals(22,Native950Archaeology.roll(ids,weights,10,2));
  assertEquals(33,Native950Archaeology.roll(ids,weights,10,3));
  assertEquals(33,Native950Archaeology.roll(ids,weights,10,9));
  assertEquals(33,Native950Archaeology.roll(ids,weights,10,99));
  assertEquals(-1,Native950Archaeology.roll(new int[0],new int[0],0,0));
 }
 /** Wiki: a repeat inside the last five artefacts is half as likely each time it appears. */
 @Test public void artefactBadLuckMitigationHalvesRepeats(){
  Native950ArchaeologyData.Hotspot h=hotspot();
  Native950Archaeology.restoreArtefactHistory(p,new int[0]);
  assertArrayEquals(new int[]{10,10},Native950Archaeology.artefactWeights(p,h));
  Native950Archaeology.recordArtefact(p,49741);
  assertArrayEquals(new int[]{5,10},Native950Archaeology.artefactWeights(p,h));
  Native950Archaeology.recordArtefact(p,49741);
  assertArrayEquals(new int[]{2,10},Native950Archaeology.artefactWeights(p,h));
  for(int i=0;i<5;i++)Native950Archaeology.recordArtefact(p,49921);
  assertArrayEquals(new int[]{10,1},Native950Archaeology.artefactWeights(p,h));
  assertEquals(5,Native950Archaeology.captureArtefactHistory(p).length);
  assertEquals(49921,Native950Archaeology.captureArtefactHistory(p)[0]);
 }
 /** The version-5 sections are bounded and reject malformed shapes before anything is written. */
 @Test public void versionFiveSectionsAreBoundedAndValidated(){
  assertArrayEquals(new int[0],Native950Archaeology.validateHotspots(null));
  assertArrayEquals(new int[]{116393,11},Native950Archaeology.validateHotspots(new int[]{116393,11}));
  for(int[] bad:new int[][]{{116393},{0,1},{116393,-1},{-5,1}}){
   try{Native950Archaeology.validateHotspots(bad);fail("Invalid hotspot state accepted");}catch(IllegalArgumentException expected){}
  }
  try{Native950Archaeology.validateHotspots(new int[514]);fail("Oversized hotspot state accepted");}catch(IllegalArgumentException expected){}
  try{Native950Archaeology.validateArtefactHistory(new int[6]);fail("Oversized artefact history accepted");}catch(IllegalArgumentException expected){}
  try{Native950Archaeology.validateArtefactHistory(new int[]{0});fail("Invalid artefact id accepted");}catch(IllegalArgumentException expected){}
  try{Native950Archaeology.validateUncovered(new int[257]);fail("Oversized uncover list accepted");}catch(IllegalArgumentException expected){}
  int[] uncovered={116393};Native950Archaeology.restoreUncovered(p,uncovered);uncovered[0]=1;
  assertArrayEquals(new int[]{116393},Native950Archaeology.captureUncovered(p));
  assertTrue(Native950Archaeology.uncovered(p,hotspot()));
  int[] snapshot=Native950Archaeology.captureUncovered(p);snapshot[0]=1;
  assertArrayEquals(new int[]{116393},Native950Archaeology.captureUncovered(p));
 }
 /** The legacy version1-4 counters keep their own bounds and stay independent of the new table. */
 @Test public void legacyExcavationCountersKeepTheirBounds(){
  Native950Archaeology.restoreExcavationProgress(p,new int[]{10,32});
  assertArrayEquals(new int[]{10,32},Native950Archaeology.excavationProgress(p));
  for(int[] bad:new int[][]{{11,32},{1,33},{-1,0},{1}}){
   try{Native950Archaeology.restoreExcavationProgress(p,bad);fail("Invalid excavation accepted");}catch(IllegalArgumentException expected){}
  }
  assertArrayEquals(new int[]{10,32},Native950Archaeology.excavationProgress(p));
 }
 @Test public void excavationGaugeUsesOnlyVerifiedBlueProgressChannel(){
  com.rs.game.hitbar.impl.MiningHitBar stamina=com.rs.game.hitbar.impl.MiningHitBar.stamina(100);p.getNextHitBars().add(stamina);
  Native950ArchaeologyData.Hotspot h=hotspot();
  Native950Archaeology.progressBar(p,h,20,false);   // 5 of 25 progress removed -> 20%
  assertEquals(2,p.getNextHitBars().size());assertTrue(p.getNextHitBars().contains(stamina));
  com.rs.game.hitbar.HitBar bar=p.getNextHitBars().stream().filter(b->b.getType()==49).findFirst().get();assertEquals(51,bar.getPercentage());
  Native950Archaeology.progressBar(p,h,h.hitpoints,true);
  assertEquals(2,p.getNextHitBars().size());assertTrue(p.getNextHitBars().contains(stamina));
  assertTrue(((com.rs.game.hitbar.impl.MiningHitBar)p.getNextHitBars().stream().filter(b->b.getType()==49).findFirst().get()).isRemoval());
 }
}

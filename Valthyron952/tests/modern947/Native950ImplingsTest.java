package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.actions.hunter.FlyingEntityHunter.FlyingEntities;
import java.util.List;
import org.junit.Test;import static org.junit.Assert.*;
/** SKILLS11P2 hunter: the ordinary implings follow the current RS3 wiki (the 910 bucket tests were removed with the buckets). */
public class Native950ImplingsTest {
 /** Wiki "Implings" / "Impling netting": level, XP in Gielinor, XP in Puro-Puro, Gielinor id, Puro-Puro id, jar denominator. */
 static final int[][] WIKI={{11238,17,25,20,1028,6055,100},{11240,22,65,48,1029,6056,100},{11242,28,113,82,1030,6057,100},
  {11244,36,177,126,1031,6058,100},{11246,42,225,160,1032,6059,100},{11248,50,289,205,1033,6060,100},{15513,54,321,227,7866,7904,130},
  {11250,58,353,250,1034,6061,100},{11252,65,409,289,1035,6062,20},{11254,74,481,339,6053,6063,19},{11256,83,553,390,6054,6064,18},
  {15517,91,617,434,7903,7906,1008}};
 @Test public void ordinaryImplingsMatchTheWikiTables() {
  for(int[] w:WIKI){
   Native950HunterRareImplings.Kind k=Native950HunterRareImplings.forJar(w[0]);
   assertNotNull("jar "+w[0],k);assertTrue(k.ordinary);
   assertEquals(k.name,w[1],k.level);assertEquals(k.name,w[2],k.xp,0);assertEquals(k.name,w[3],k.puroXp,0);
   assertSame(k,Native950HunterRareImplings.forNpc(w[4]));assertSame(k,Native950HunterRareImplings.forNpc(w[5]));
   assertTrue(k.puro.contains(w[5]));assertFalse(k.puro.contains(w[4]));
   assertEquals(k.name+" table denominator",w[6],k.total);
  }
 }
 @Test public void jarPagesRowsAndPinnedRolls() {
  Native950HunterRareImplings.Kind baby=Native950HunterRareImplings.forJar(11238);
  assertEquals(19,baby.main.size());assertEquals(1755,baby.main.get(0).item);assertEquals(10,baby.main.get(0).weight); // Chisel 1/10
  assertEquals(1743,baby.main.get(18).item);assertEquals(1,baby.main.get(18).weight); // Hard leather 1/100
  List<Item> out=Native950HunterRareImplings.roll(baby,null,b->0);assertEquals(1,out.size());assertEquals(1755,out.get(0).getId());
  out=Native950HunterRareImplings.roll(baby,null,b->99);assertEquals(1743,out.get(0).getId()); // last 1/100 row
  Native950HunterRareImplings.Kind gourmet=Native950HunterRareImplings.forJar(11242);
  assertEquals(20,gourmet.main.get(0).weight); // Tuna 1/5
  assertEquals(380,gourmet.main.get(8).item);assertEquals(4,gourmet.main.get(8).min); // Lobster 4 (noted)
  Native950HunterRareImplings.Kind kingly=Native950HunterRareImplings.forJar(15517);
  assertEquals(1249,kingly.main.get(0).item);assertEquals(20,kingly.main.get(0).weight); // dragon spear 1/28 x 20/36
  assertEquals(72,kingly.main.get(4).weight);assertEquals(15507,kingly.main.get(4).item); // royal sceptre 2/28
  assertEquals(1,kingly.tertiary.size());assertEquals(100,kingly.tertiary.get(0).weight);assertEquals("TRISKELION",kingly.tertiary.get(0).token);
  Native950HunterRareImplings.Kind spirit=Native950HunterRareImplings.forJar(15513);
  assertEquals(12155,spirit.main.get(0).item);assertEquals(65,spirit.main.get(0).weight);assertEquals(25,spirit.main.get(0).min); // pouch x25 1/2
  Native950HunterRareImplings.Kind dragon=Native950HunterRareImplings.forJar(11256);
  for(Native950HunterRareImplings.Line l:dragon.main)assertEquals(1,l.weight); // 18 rows at 1/18
  assertArrayEquals(new int[]{12158,6},Native950HunterRareImplings.SPIRIT_CHARMS[0]);
  assertArrayEquals(new int[]{12163,1},Native950HunterRareImplings.SPIRIT_CHARMS[3]);
 }
 @Test public void rareImplingsAreStillTheOnlyNewPopulationCandidates() {
  assertFalse(Native950HunterRareImplings.candidate(1028));assertFalse(Native950HunterRareImplings.candidate(6055));
  assertTrue(Native950HunterRareImplings.candidate(7902));
 }
 @Test public void barehandedChanceIsBoundedAndRisesWithAgility() {
  assertTrue(Native950HunterRareImplings.barehandChance(17,17,99)>Native950HunterRareImplings.barehandChance(17,17,1));
  assertEquals(95,Native950HunterRareImplings.barehandChance(99,17,99));
 }
 @Test public void implingPopulationCandidatesDoNotEnableUnrelatedNpcSpawns(){
  Native950SpawnScope scope=Native950SpawnScope.parse("12850");
  for(FlyingEntities data:FlyingEntities.values())if(data.isImpling())assertTrue(Native950SkillNpcPopulation.allows(scope,9271,data.getNpcId()));
  assertFalse(Native950SkillNpcPopulation.allows(scope,9271,50));
 }
}

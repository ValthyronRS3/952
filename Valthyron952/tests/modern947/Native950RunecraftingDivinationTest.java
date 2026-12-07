package com.rs.game.player.client;
import com.rs.game.player.actions.divination.*;
import com.rs.game.player.actions.divination.DivinationConvert.ConvertMode;
import com.rs.game.player.content.RuneCrafting;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950RunecraftingDivinationTest {
 @Test public void runecraftingUsesOriginalAltarRulesAndGuaranteedMultiplierThresholds(){
  // Fourth pass: the thirteen third-pass altars plus Time (level 100) and Ourania.
  assertEquals(15,Native950Runecrafting.Altar.values().length);
  assertEquals(28,Native950Runecrafting.Altar.AIR.output(28,1));
  assertEquals(56,Native950Runecrafting.Altar.AIR.output(28,11));
  assertEquals(280,Native950Runecrafting.Altar.AIR.output(28,99));
  assertEquals(56,Native950Runecrafting.Altar.COSMIC.output(28,59));
  assertEquals(5.0,Native950Runecrafting.Altar.AIR.xp(),0);
  assertEquals(10.5,Native950Runecrafting.Altar.BLOOD.xp(),0);
  assertFalse(Native950Runecrafting.Altar.BODY.pureOnly);assertTrue(Native950Runecrafting.Altar.COSMIC.pureOnly);
 }
 /** Multiplier thresholds above 99: cache guide structs 51242/51311/51243/51240/51241. */
 @Test public void multipleRuneThresholdsCoverTheLevel100To126Band(){
  assertEquals(10,RuneCrafting.getRuneOutput(1,99,1,RuneCrafting.AIR_RUNE_MULTIPLIERS));
  assertEquals(11,RuneCrafting.getRuneOutput(1,110,1,RuneCrafting.AIR_RUNE_MULTIPLIERS));
  assertEquals(11,RuneCrafting.getRuneOutput(1,110,72,RuneCrafting.ARMADYL_RUNE_MULTIPLIERS));
  // 12x at 121 is boost-only but reachable from the 110 cap, exactly like the mind 126 row.
  assertEquals(12,RuneCrafting.getRuneOutput(1,121,1,RuneCrafting.AIR_RUNE_MULTIPLIERS));
  assertEquals(12,RuneCrafting.getRuneOutput(1,121,72,RuneCrafting.ARMADYL_RUNE_MULTIPLIERS));
  assertEquals(10,RuneCrafting.getRuneOutput(1,126,1,RuneCrafting.MIND_RUNE_MULTIPLIERS));
  assertEquals(9,RuneCrafting.getRuneOutput(1,112,1,RuneCrafting.MIND_RUNE_MULTIPLIERS));
  assertEquals(2,RuneCrafting.getRuneOutput(1,110,54,RuneCrafting.LAW_RUNE_MULTIPLIERS));
  assertEquals(5,RuneCrafting.getRuneOutput(1,104,9,RuneCrafting.EARTH_RUNE_MULTIPLIERS));
  assertEquals(4,RuneCrafting.getRuneOutput(1,105,14,RuneCrafting.FIRE_RUNE_MULTIPLIERS));
  // A player exactly at the altar level always gets one rune per essence, never a bonus roll.
  assertEquals(28,RuneCrafting.getRuneOutput(28,1,1,RuneCrafting.AIR_RUNE_MULTIPLIERS));
  // Time runes never multiply below the level cap; Ourania never multiplies at all.
  assertEquals(15.5,Native950Runecrafting.Altar.TIME.xp(),0);
  assertEquals(28,Native950Runecrafting.Altar.TIME.output(28,110));
  assertTrue(Native950Runecrafting.Altar.OURANIA.randomOutput());
  assertEquals(28,Native950Runecrafting.Altar.OURANIA.output(28,110));
  for(Native950Runecrafting.Altar altar:Native950Runecrafting.Altar.values())
   if(!altar.randomOutput())assertEquals(RuneCrafting.getStandardAltarExperience(altar.rune),altar.xp(),0);
 }
 /** Runecrafting pouches hold 3/6/9/12/18/70 at levels 1/25/50/75/90/105. */
 @Test public void pouchCapacitiesMatchTheWikiAndTheCacheGuideStructs(){
  assertArrayEquals(new int[]{3,6,9,12},RuneCrafting.POUCH_SIZE);
  // Degraded capacities are each pouch article's own value: medium 3, large 7 (first step), giant 8.
  int[] capacity={3,6,9,12,18,70},level={1,25,50,75,90,105},degraded={3,3,7,8,18,70},uses={0,45,29,10,0,0};
  Native950RunecraftingPouches.Pouch[] pouches=Native950RunecraftingPouches.Pouch.values();
  assertEquals(6,pouches.length);
  for(int i=0;i<pouches.length;i++){
   assertEquals(capacity[i],pouches[i].capacity);assertEquals(level[i],pouches[i].level);
   assertEquals(degraded[i],pouches[i].degradedCapacity);assertEquals(uses[i],pouches[i].uses);
   assertEquals(pouches[i].capacity,pouches[i].capacityOf(pouches[i].id));
   assertEquals(pouches[i].degradedCapacity,pouches[i].capacityOf(pouches[i].degradedId));
   assertTrue(pouches[i].holds(pouches[i].id)&&pouches[i].holds(pouches[i].degradedId));
   assertSame(pouches[i],Native950RunecraftingPouches.pouch(pouches[i].id));
  }
  assertFalse(Native950RunecraftingPouches.Pouch.SMALL.decays());
  assertTrue(Native950RunecraftingPouches.Pouch.MEDIUM.decays());
  // Pure, rune, impure and exalted essence are all storable, one type at a time. SKILLS15 runecrafting: the three-type pin was
  // inauthentic - wiki "Runecrafting pouches": "can hold varying amounts of rune essence, pure essence, exalted essence, or impure essence".
  assertArrayEquals(new int[]{7936,1436,55667,63938},Native950RunecraftingPouches.ESSENCE);
  int[] state=Native950RunecraftingPouches.defaults();
  assertArrayEquals(state,Native950RunecraftingPouches.validateSnapshot(state));
  state[1]=99;assertRejected(state);
  state=Native950RunecraftingPouches.defaults();state[0]=995;state[1]=1;assertRejected(state);
  state=Native950RunecraftingPouches.defaults();state[2]=99;assertRejected(state);
  assertRejected(new int[]{1,2,3});assertRejected(null);
 }
 private static void assertRejected(int[] state){
  try{Native950RunecraftingPouches.validateSnapshot(state);fail("Invalid pouch state accepted");}catch(IllegalArgumentException expected){}
 }
 /** Soul runes are paid per charge: 4 essence make 1 charge, 5 charges make 12 runes. */
 @Test public void soulRuneArithmeticIsPerChargeNotPerEssence(){
  assertEquals(4,RuneCrafting.SOUL_ESSENCE_PER_CHARGE);
  assertEquals(5,RuneCrafting.SOUL_CHARGES_PER_CRAFT);
  assertEquals(12,RuneCrafting.SOUL_RUNES_PER_CRAFT);
  assertEquals(100,RuneCrafting.SOUL_CHARGER_ESSENCE_CAP);
  assertEquals(100,RuneCrafting.SOUL_ALTAR_CHARGE_CAP);
  assertEquals(10,RuneCrafting.SOUL_CHARGE_XP,0);
  assertEquals(220,RuneCrafting.SOUL_CRAFT_XP_PER_CHARGE,0);
  assertEquals(220,RuneCrafting.getStandardAltarExperience(566),0);
  // A full charger: 100 essence -> 25 charges -> 60 runes, 250 + 5,500 experience.
  int charges=RuneCrafting.SOUL_CHARGER_ESSENCE_CAP/RuneCrafting.SOUL_ESSENCE_PER_CHARGE;
  assertEquals(25,charges);
  assertEquals(60,(charges/RuneCrafting.SOUL_CHARGES_PER_CRAFT)*RuneCrafting.SOUL_RUNES_PER_CRAFT);
  assertEquals(5750.0,charges*(RuneCrafting.SOUL_CHARGE_XP+RuneCrafting.SOUL_CRAFT_XP_PER_CHARGE),0);
  assertArrayEquals(new int[]{100,100},Native950RunecraftingSoul.validateSnapshot(new int[]{100,100}));
  for(int[] invalid:new int[][]{{101,0},{0,101},{-1,0},{0,-1},{0},null})
   try{Native950RunecraftingSoul.validateSnapshot(invalid);fail("Invalid soul state accepted");}catch(IllegalArgumentException expected){}
 }
 /** Combination runes: symmetric table, one rune per essence, per-altar experience. */
 @Test public void combinationRecipesAreSymmetricAndPayPerAltarExperience(){
  assertEquals(6,Native950RunecraftingCombination.Recipe.values().length);
  for(Native950RunecraftingCombination.Recipe recipe:Native950RunecraftingCombination.Recipe.values()){
   assertSame(recipe,Native950RunecraftingCombination.recipe(recipe.lowRune,recipe.highRune));
   assertSame(recipe,Native950RunecraftingCombination.recipe(recipe.highRune,recipe.lowRune));
   assertEquals(recipe.lowXp,recipe.xpAt(recipe.lowRune),0);
   assertEquals(recipe.highXp,recipe.xpAt(recipe.highRune),0);
   assertEquals(recipe.highRune,recipe.ingredientAt(recipe.lowRune));
   assertEquals(recipe.lowRune,recipe.ingredientAt(recipe.highRune));
   assertTrue(recipe.lowXp>0&&recipe.highXp>=recipe.lowXp);
  }
  assertEquals(6,Native950RunecraftingCombination.Recipe.MIST.level);
  assertEquals(23,Native950RunecraftingCombination.Recipe.LAVA.level);
  assertEquals(8.0,Native950RunecraftingCombination.Recipe.MIST.xpAt(556),0);
  assertEquals(8.5,Native950RunecraftingCombination.Recipe.MIST.xpAt(555),0);
  assertNull(Native950RunecraftingCombination.recipe(556,556));
  assertNull(Native950RunecraftingCombination.recipe(564,556));
  assertEquals(1438,Native950RunecraftingCombination.talismanFor(556));
  assertEquals(1444,Native950RunecraftingCombination.talismanFor(555));
  assertEquals(1440,Native950RunecraftingCombination.talismanFor(557));
  assertEquals(1442,Native950RunecraftingCombination.talismanFor(554));
  assertEquals(0,Native950RunecraftingCombination.talismanFor(564));
  assertEquals(15,Native950RunecraftingCombination.NECKLACE_CHARGES);
  assertEquals(0,Native950RunecraftingCombination.validateCharges(0));
  for(int invalid:new int[]{-1,16})
   try{Native950RunecraftingCombination.validateCharges(invalid);fail("Invalid necklace charges accepted");}catch(IllegalArgumentException expected){}
 }
 /** Thirteen gateways; the elemental talisman opens exactly the four elemental temples. */
 @Test public void gatewayTableCoversEveryOrdinaryTempleExactlyOnce(){
  Native950RunecraftingTravel.Gateway[] gateways=Native950RunecraftingTravel.Gateway.values();
  assertEquals(13,gateways.length);
  java.util.Set<Integer> keys=new java.util.HashSet<Integer>();
  int elemental=0;
  for(Native950RunecraftingTravel.Gateway g:gateways){
   assertTrue(keys.add(g.talisman));assertTrue(keys.add(g.tiara));assertTrue(keys.add(g.staff));
   assertTrue(g.portalCount()>=1);
   assertFalse(g.ruins().matches(g.inside()));
   if(g.elemental)elemental++;
  }
  assertEquals(4,elemental);
  for(Native950RunecraftingTravel.Gateway g:new Native950RunecraftingTravel.Gateway[]{
    Native950RunecraftingTravel.Gateway.AIR,Native950RunecraftingTravel.Gateway.WATER,
    Native950RunecraftingTravel.Gateway.EARTH,Native950RunecraftingTravel.Gateway.FIRE})
   assertTrue(g.elemental);
  // Only the blood ruins carry a varbit transform (2464 -> 30530).
  for(Native950RunecraftingTravel.Gateway g:gateways)
   assertEquals(g==Native950RunecraftingTravel.Gateway.BLOOD,g.transformed());
  assertEquals(4,Native950RunecraftingTravel.Gateway.COSMIC.portalCount());
  assertEquals(1,Native950RunecraftingTravel.Gateway.BLOOD.inside().getPlane());
  assertEquals(gateways.length+5,Native950RunecraftingTeleports.count());
  for(Native950RunecraftingTravel.Gateway g:gateways)
   assertTrue(Native950RunecraftingTeleports.tile(g.name().toLowerCase(java.util.Locale.ROOT)).matches(g.outside()));
  assertNotNull(Native950RunecraftingTeleports.tile("abyss"));
  assertNull(Native950RunecraftingTeleports.tile("nowhere"));
 }
 /** Fourteen inner-ring Abyss rifts, each landing exactly where its own gateway does. */
 @Test public void abyssRiftsReuseTheVerifiedGatewayArrivals(){
  Native950RunecraftingAbyss.Rift[] rifts=Native950RunecraftingAbyss.Rift.values();
  assertEquals(14,rifts.length);
  java.util.Set<Integer> ids=new java.util.HashSet<Integer>();
  int keyless=0;
  for(Native950RunecraftingAbyss.Rift rift:rifts){
   assertTrue("Duplicate Abyss rift "+rift,ids.add(rift.object().getId()));
   // Every rift is a type-4 wall decoration on the inner ring (region 12106, plane 0).
   assertEquals(4,rift.object().getType());
   assertEquals(0,rift.object().getPlane());
   assertNotNull(rift.destination());
   if(rift.gateway==null)keyless++;
   else assertTrue("Abyss arrival differs from the gateway arrival "+rift,
     rift.destination().matches(rift.gateway.inside()));
  }
  // Only the walk-in astral altar has no mysterious-ruins gateway to borrow an arrival from.
  assertEquals(1,keyless);
  assertNull(Native950RunecraftingAbyss.Rift.ASTRAL.gateway);
  assertEquals(2156,Native950RunecraftingAbyss.Rift.ASTRAL.destination().getX());
  // Thirteen of the fourteen match a gateway, so every ordinary temple has an Abyss route.
  java.util.Set<Native950RunecraftingTravel.Gateway> reached=new java.util.HashSet<Native950RunecraftingTravel.Gateway>();
  for(Native950RunecraftingAbyss.Rift rift:rifts)if(rift.gateway!=null)reached.add(rift.gateway);
  assertEquals(Native950RunecraftingTravel.Gateway.values().length,reached.size());
 }
 /** The wicked hood keeps air and mind attuned and never accepts a bit outside the gateway set. */
 @Test public void wickedHoodAttunementIsOneBitPerGateway(){
  assertEquals((1<<Native950RunecraftingTravel.Gateway.values().length)-1,Native950RunecraftingHood.ALL_UNLOCKS);
  assertEquals(Native950RunecraftingHood.DEFAULT_UNLOCKS,Native950RunecraftingHood.validate(0));
  assertEquals(Native950RunecraftingHood.ALL_UNLOCKS,Native950RunecraftingHood.validate(Native950RunecraftingHood.ALL_UNLOCKS));
  assertEquals(Native950RunecraftingHood.ALL_UNLOCKS,Native950RunecraftingHood.attunement(Native950RunecraftingTravel.OMNI_TALISMAN));
  assertEquals(Native950RunecraftingHood.ALL_UNLOCKS,Native950RunecraftingHood.attunement(Native950RunecraftingTravel.OMNI_TIARA));
  assertEquals(0,Native950RunecraftingHood.attunement(1436));
  for(Native950RunecraftingTravel.Gateway g:Native950RunecraftingTravel.Gateway.values()){
   assertEquals(1<<g.ordinal(),Native950RunecraftingHood.attunement(g.talisman));
   assertEquals(1<<g.ordinal(),Native950RunecraftingHood.attunement(g.tiara));
  }
  int fourElements=Native950RunecraftingHood.attunement(Native950RunecraftingTravel.ELEMENTAL_TALISMAN);
  assertEquals(4,Integer.bitCount(fourElements));
  assertTrue(Native950RunecraftingHood.isFeed(1438,Native950RunecraftingTravel.WICKED_HOOD));
  assertTrue(Native950RunecraftingHood.isFeed(Native950RunecraftingTravel.WICKED_HOOD,1438));
  assertFalse(Native950RunecraftingHood.isFeed(1436,Native950RunecraftingTravel.WICKED_HOOD));
  try{Native950RunecraftingHood.validate(1<<20);fail("Invalid hood bits accepted");}catch(IllegalArgumentException expected){}
 }
 /** Ourania: one rune per essence, 1.5x the rune's own altar experience. */
 @Test public void ouraniaProducesOneRunePerEssenceAtOneAndAHalfExperience(){
  assertEquals(1.5,Native950RunecraftingOurania.XP_MULTIPLIER,0);
  assertEquals(5.0,Native950RunecraftingOurania.baseExperience(556),0);
  assertEquals(11.0,Native950RunecraftingOurania.baseExperience(566),0);
  assertEquals(0.0,Native950RunecraftingOurania.baseExperience(1436),0);
  assertEquals(15.0,Native950RunecraftingOurania.experience(new com.rs.game.item.Item[]{new com.rs.game.item.Item(556,2)}),0.0001);
  for(int essence:new int[]{0,1,7,50}){
   com.rs.game.item.Item[] rolled=Native950RunecraftingOurania.roll(essence);
   int total=0;
   for(com.rs.game.item.Item item:rolled){
    total+=item.getAmount();
    assertTrue("Ourania rolled an unlisted rune "+item.getId(),Native950RunecraftingOurania.baseExperience(item.getId())>0);
   }
   assertEquals(essence,total);
  }
 }
 /** The version-5 Runecrafting block survives a save round trip and rejects impossible state. */
 @Test public void runecraftingSaveBlockRoundTripsAndStaysBounded()throws Exception{
  int[] pouches=Native950RunecraftingPouches.defaults();
  int large=Native950RunecraftingPouches.Pouch.LARGE.ordinal()*Native950RunecraftingPouches.FIELDS;
  pouches[large]=7936;pouches[large+1]=9;pouches[large+2]=7;pouches[large+3]=1436;
  Native950SkillProgress saved=new Native950SkillProgress(new int[128],new int[64],java.util.Collections.<Native950Farming.Plot>emptyList(),
    0,0,false,new int[2],0,new boolean[12],new int[2],new int[0],
    0,Native950CombatSettings.DEFAULT,new int[0],
    pouches,new int[]{97,63},4,Native950RunecraftingHood.ALL_UNLOCKS,
    new int[0],new int[0],new int[]{0},new int[0]);
  Native950SkillProgress reloaded=Native950SkillProgress.decode(
    new java.io.DataInputStream(new java.io.ByteArrayInputStream(saved.encode())));
  assertEquals(saved,reloaded);
  assertArrayEquals(pouches,reloaded.runecraftingPouches());
  assertArrayEquals(new int[]{97,63},reloaded.runecraftingSoul());
  assertEquals(4,reloaded.bindingNecklaceCharges);
  assertEquals(Native950RunecraftingHood.ALL_UNLOCKS,reloaded.wickedHoodUnlocks);
  // A default save still carries the block, and an empty one restores the documented defaults.
  Native950SkillProgress empty=Native950SkillProgress.decode(
    new java.io.DataInputStream(new java.io.ByteArrayInputStream(Native950SkillProgress.EMPTY.encode())));
  assertArrayEquals(Native950RunecraftingPouches.defaults(),empty.runecraftingPouches());
  assertArrayEquals(new int[2],empty.runecraftingSoul());
  assertEquals(Native950RunecraftingCombination.NECKLACE_CHARGES,empty.bindingNecklaceCharges);
  assertEquals(Native950RunecraftingHood.DEFAULT_UNLOCKS,empty.wickedHoodUnlocks);
  assertEquals(109,Native950SkillProgress.RUNECRAFTING_BLOCK_BYTES);
 }
 @Test public void ordinaryHarvestCurvesRetainTierLevelAndCaps(){
  assertEquals(13,WispInfo.values().length);
  for(WispInfo info:WispInfo.values()){
   // SKILLS15 divination: the APPROX base (62 at the tier's level, capped 92) plus the published 2026 rebalance deltas.
   assertEquals(62+DivinationHarvest.rebalanceSuccessDelta(info),DivinationHarvest.ordinaryMemoryChance(info.getLevel(),info),1e-9);
   assertEquals(92+DivinationHarvest.rebalanceSuccessDelta(info),DivinationHarvest.ordinaryMemoryChance(250,info),1e-9);
   // Base crit at the tier's own level plus whatever milestone that level already earns.
   assertEquals(3+DivinationHarvest.levelCritBonus(info.getLevel()),DivinationHarvest.ordinaryEnrichedChance(info.getLevel(),info));
  }
 }
 /** RS3 wiki, Divination#Critical chance and enriched memories: 39/59/79/99 -> +2/+4/+7/+10, highest only. */
 @Test public void criticalChanceMilestonesAndOverflowFollowTheWiki(){
  assertEquals(0,DivinationHarvest.levelCritBonus(38));
  assertEquals(2,DivinationHarvest.levelCritBonus(39));
  assertEquals(2,DivinationHarvest.levelCritBonus(58));
  assertEquals(4,DivinationHarvest.levelCritBonus(59));
  assertEquals(7,DivinationHarvest.levelCritBonus(79));
  assertEquals(10,DivinationHarvest.levelCritBonus(99));
  assertEquals(10,DivinationHarvest.levelCritBonus(120));
  // "At 150% ... one enriched memory and a 50% chance to get another. At 220% ... two, plus 20%."
  assertEquals(0,DivinationHarvest.enrichedMemories(0,0.0));
  assertEquals(1,DivinationHarvest.enrichedMemories(50,0.49));
  assertEquals(0,DivinationHarvest.enrichedMemories(50,0.50));
  assertEquals(1,DivinationHarvest.enrichedMemories(150,0.99));
  assertEquals(2,DivinationHarvest.enrichedMemories(150,0.49));
  assertEquals(2,DivinationHarvest.enrichedMemories(220,0.99));
  assertEquals(3,DivinationHarvest.enrichedMemories(220,0.19));
  assertEquals(1,DivinationHarvest.enrichedMemories(100,0.99));
 }
 /** RS3 wiki, Divination#Divine energy: 1-3 at 1-44, 2-3 at 45-74, always 3 at 75+. */
 @Test public void energyPerHarvestFollowsTheThreeLevelBands(){
  assertEquals(1,DivinationHarvest.minimumEnergyAmount(44));
  assertEquals(2,DivinationHarvest.minimumEnergyAmount(45));
  assertEquals(2,DivinationHarvest.minimumEnergyAmount(74));
  assertEquals(3,DivinationHarvest.minimumEnergyAmount(75));
  assertEquals(1,DivinationHarvest.ordinaryEnergyAmount(1,0.0));
  assertEquals(3,DivinationHarvest.ordinaryEnergyAmount(1,0.999));
  assertEquals(2,DivinationHarvest.ordinaryEnergyAmount(1,0.5));
  assertEquals(2,DivinationHarvest.ordinaryEnergyAmount(45,0.0));
  assertEquals(3,DivinationHarvest.ordinaryEnergyAmount(45,0.999));
  assertEquals(3,DivinationHarvest.ordinaryEnergyAmount(75,0.0));
  assertEquals(3,DivinationHarvest.ordinaryEnergyAmount(120,0.999));
 }
 /** Post-16-February-2026 harvest experience, from each wisp page. */
 @Test public void harvestExperienceMatchesEachWispPage(){
  double[] expected={1.3,2.3,3.5,4.6,5.5,6,7,8,9,10,11,12,8.5};
  for(WispInfo info:WispInfo.values())assertEquals(expected[info.ordinal()],info.getHarvestXp(),0.0001);
  assertEquals(75,WispInfo.ELDER.getLevel());
  assertEquals(13614,WispInfo.ELDER.getNpcId());
  assertEquals(13616,WispInfo.ELDER.getSpringNpcId());
  assertEquals(31312,WispInfo.ELDER.getEnergyId());
  assertEquals(31326,WispInfo.ELDER.getMemoryId());
  assertEquals(31327,WispInfo.ELDER.getEnrichedMemoryId());
  assertFalse(WispInfo.PALE.hasEnriched());
  assertTrue(WispInfo.ELDER.hasEnriched());
 }
 @Test public void conversionMoreXpRequiresEnergyAndEnrichmentAndBoonMultiplyExactlyOnce(){
  assertEquals(4,DivinationConvert.ordinaryXp(MemoryInfo.PALE,false,ConvertMode.CONVERT_TO_XP,false,false),0);
  assertEquals(4,DivinationConvert.ordinaryXp(MemoryInfo.PALE,false,ConvertMode.CONVERT_TO_MORE_XP,false,false),0);
  assertEquals(5,DivinationConvert.ordinaryXp(MemoryInfo.PALE,false,ConvertMode.CONVERT_TO_MORE_XP,true,false),0);
  assertEquals(45*2*1.25*1.1,DivinationConvert.ordinaryXp(MemoryInfo.INCANDESCENT,true,ConvertMode.CONVERT_TO_MORE_XP,true,true),0.0001);
  assertEquals(1.1,DivinationConvert.ordinaryXp(MemoryInfo.INCANDESCENT,true,ConvertMode.CONVERT_TO_ENERGY,false,true),0.0001);
  // Every memory page's "with energy" figure is the base x1.25 (the wiki truncates the display).
  double[] base={4,4.6,5.6,7.7,13,19,25,32,35,38,42,45,33.5};
  for(MemoryInfo info:MemoryInfo.values()){
   assertEquals(base[info.ordinal()],info.getXp(),0.0001);
   assertEquals(base[info.ordinal()]*1.25,DivinationConvert.ordinaryXp(info,false,ConvertMode.CONVERT_TO_MORE_XP,true,false),0.0001);
  }
 }
 /**
  * Every memory page's published "Converting to energy" / "Conversion" table, level by level, plus
  * the +50% enriched and +10% boon multipliers (RS3 wiki: Pale memory ... Incandescent memory,
  * Divination#Converting). Elder has no published table and is this port's own single row.
  */
 @Test public void conversionEnergyYieldMatchesEachMemoryPageTable(){
  double[][] published={
   {1.5,1.53,1.57,1.6,1.63,1.67,1.7,1.73,1.8},
   {1.5,1.53,1.57,1.6,1.63,1.67,1.7,1.73,1.77,1.8},
   {1.55,1.63,1.72,1.8,1.88,1.97,2.05,2.13,2.22,2.3},
   {1.9,1.96,2.01,2.07,2.12,2.18,2.23,2.29,2.34,2.4},
   {2.0,2.09,2.19,2.28,2.38,2.47,2.57,2.66,2.76,2.85},
   {2.45,2.5,2.55,2.6,2.65,2.7,2.75,2.8,2.8,2.9},
   {2.45,2.57,2.68,2.8,2.92,3.03,3.15,3.27,3.38,3.5},
   {2.8,2.89,2.99,3.08,3.18,3.27,3.37,3.46,3.56,3.65},
   {2.85,3.06,3.28,3.49,3.7},
   {2.9,3.15,3.4,3.65,3.9},
   {3.2,3.45,3.7,3.95,4.2},
   {3.5,3.78,4.05,4.33,5.05},
   {2.6}};
  for(MemoryInfo info:MemoryInfo.values()){
   double[] row=published[info.ordinal()];
   for(int offset=0;offset<row.length;offset++)
    assertEquals(row[offset],DivinationConvert.ordinaryEnergyRate(info,info.getLevel()+offset,false,false),0.0001);
   // Below the tier level and far above the table both clamp to the first and last published rows.
   assertEquals(row[0],DivinationConvert.ordinaryEnergyRate(info,1,false,false),0.0001);
   assertEquals(row[row.length-1],DivinationConvert.ordinaryEnergyRate(info,120,false,false),0.0001);
   assertEquals(row[0]*1.5,DivinationConvert.ordinaryEnergyRate(info,info.getLevel(),true,false),0.0001);
   assertEquals(row[0]*1.1,DivinationConvert.ordinaryEnergyRate(info,info.getLevel(),false,true),0.0001);
   assertEquals(row[0]*1.5*1.1,DivinationConvert.ordinaryEnergyRate(info,info.getLevel(),true,true),0.0001);
  }
  // Pale is the wiki's "1-2 energy" band; incandescent at 99 is its published 5.05.
  assertEquals(1.5,DivinationConvert.ordinaryEnergyRate(MemoryInfo.PALE,1,false,false),0);
  assertEquals(5.05,DivinationConvert.ordinaryEnergyRate(MemoryInfo.INCANDESCENT,99,false,false),0.0001);
 }
 @Test public void boonSlotsAppendElderWithoutMovingTheLegacyOrdinals(){
  assertEquals(13,Native950Divination.BOON_SLOTS);
  assertEquals(12,Native950Divination.ELDER_BOON_SLOT);
  boolean[] legacy=new boolean[12];legacy[1]=true;legacy[11]=true;
  boolean[] widened=Native950Divination.validateBoons(legacy);
  assertEquals(13,widened.length);
  assertTrue(widened[1]);assertTrue(widened[11]);assertFalse(widened[12]);
  boolean[] current=new boolean[13];current[12]=true;
  assertTrue(Native950Divination.validateBoons(current)[12]);
  for(MemoryInfo info:MemoryInfo.values())assertTrue(info.ordinal()<Native950Divination.BOON_SLOTS);
  assertEquals(MemoryInfo.ELDER.ordinal(),Native950Divination.ELDER_BOON_SLOT);
 }
}

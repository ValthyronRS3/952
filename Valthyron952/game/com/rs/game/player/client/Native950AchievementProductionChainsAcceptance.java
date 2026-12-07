package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real regional production, stations, sheep and potion consumption, with partial save restoration. */
public final class Native950AchievementProductionChainsAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f,int t){return Native950AchievementRegionalChainsAcceptance.done(f,t);}
 static int progress(Native950QuestTestFixture f,int t,int s){return Native950AchievementRegionalChainsAcceptance.progress(f,t,s);}
 static Native950QuestTestFixture fixture(String n,int x,int y)throws Exception{Native950QuestTestFixture f=new Native950QuestTestFixture(n,new WorldTile(x,y,0));Native950AchievementRegionalCraftAcceptance.high(f);return f;}
 static void make(Native950QuestTestFixture f,int skill,int out){Native950Production.Recipe r=Native950AchievementRegionalCraftAcceptance.recipe(skill,out);Native950AchievementRegionalCraftAcceptance.supply(f,r);check(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Start recipe "+out+" "+r.refusal(f.player));f.run(10);check(f.amount(out)>0,"Recipe delivers "+out);}
 static WorldObject object(int id,int x,int y){return Native950AchievementRegionalCraftAcceptance.object(id,x,y,0);}
 static void cook(Native950QuestTestFixture f,WorldObject o,int raw,int out){f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9801));f.approach(o);f.clearInventory();f.give(raw,1);f.run(2);check(Native950Cooking.start(f.player,o,raw,out,1),"Cook begins "+raw);f.run(10);check(f.amount(out)==1,"Cook delivers "+out);}
 static void enchant(Native950QuestTestFixture f,int base,int out){
  f.clearInventory();f.give(base,10);for(int id:Native950Magic.RUNE_IDS)f.give(id,100);f.run(2);
  java.util.List<Native950ProductionMenu.Choice> choices=Native950MagicUtility.pair(f.player,564,f.slot(564),base,f.slot(base));
  Native950ProductionMenu.Choice selected=null;for(Native950ProductionMenu.Choice c:choices)if(c.recipe()!=null)for(Item i:c.recipe().produced())if(i.getId()==out)selected=c;
  check(selected!=null,"Native enchanting choice "+out);selected.start(1);f.run(10);check(f.amount(out)>0,"Native cast delivers "+out);
 }
 static void food()throws Exception{
  Native950QuestTestFixture f=fixture("nardah-chain",3217,3258);try{
   make(f,Skills.COOKING,1885);check(progress(f,534,6)==0,"Outside kebab does not count");f.move(3411,2936,0);f.run(2);
   make(f,Skills.COOKING,1885);check(!done(f,534),"Final kebab alone cannot complete seven steps");
   make(f,Skills.COOKING,1863);check(progress(f,534,0)==1,"Local pitta dough");f=f.relog("pitta-half");
   WorldObject oven=object(10377,3410,2937);cook(f,oven,1863,1865);cook(f,oven,1859,1861);
   for(int out:new int[]{1871,1875,1881})make(f,Skills.COOKING,out);
   check(done(f,534),"All seven actual Nardah steps complete");f=f.relog("kebab-done");check(done(f,534),"Kebab checklist persists");
  }finally{f.close();}
  f=fixture("cake-chain",3217,3258);try{ Native950QuestProgress.set(f.player,Native950CooksAssistant.QUEST_KEY,Native950CooksAssistant.COMPLETE,0);
   make(f,Skills.COOKING,1889);check(progress(f,839,0)==0,"Outside cake cannot advance");f.move(3213,3214,0);f.run(2);
   make(f,Skills.COOKING,1889);f=f.relog("cake-half");cook(f,object(114,3212,3215),1889,1891);check(!done(f,839),"Baked cake still needs chocolate");
   make(f,Skills.COOKING,1897);check(done(f,839),"All castle kitchen cake steps");f=f.relog("cake-done");check(done(f,839),"Cake persists");
  }finally{f.close();}
 }
 static void bolts()throws Exception{
  Native950QuestTestFixture f=fixture("diamond",2713,3494);try{
   enchant(f,9340,9243);check(progress(f,931,4)==0,"Enchanting without earlier steps does not count");
   Native950Production.Recipe r=Native950Smithing.recipeFor(9380);check(r!=null,"Actual modern adamant bolt recipe");
   WorldObject anvil=object(113258,2712,3495);f.approach(anvil);Native950AchievementRegionalCraftAcceptance.supply(f,r);f.give(2347,1);f.run(2);
   check(Native950Smithing.startStation(f.player,anvil,r,1),"Actual bolt project begins");for(int t=0;t<900&&f.amount(9380)==0;t++)f.run(1);check(f.amount(9380)>0&&progress(f,931,0)==1,"Smithing whole project counts");
   make(f,Skills.FLETCHING,9192);make(f,Skills.FLETCHING,9143);make(f,Skills.FLETCHING,9340);f=f.relog("bolt-half");check(!done(f,931),"Unenchanted checklist remains incomplete");
   enchant(f,9340,9243);check(done(f,931),"All five bolt steps complete");f=f.relog("bolt-done");check(done(f,931),"Bolt steps persist");
  }finally{f.close();}
 }
 static void potion()throws Exception{
  Native950QuestTestFixture f=fixture("guild-chain",3217,3258);try{
   make(f,Skills.HERBLORE,169);check(progress(f,933,0)==0,"Outside guild mixing excluded");f.move(2671,3426,0);f.run(2);
   make(f,Skills.HERBLORE,15325);f.player.addPotDelay(-com.rs.utils.Utils.currentTimeMillis());f.run(2);f.itemOption(f.slot(15325),1);f.run(2);check(progress(f,933,2)==0,"Drink without super potion stage excluded");
   make(f,Skills.HERBLORE,169);f=f.relog("potion-half");make(f,Skills.HERBLORE,15325);check(!done(f,933),"Mixing both still requires drinking");
   f.player.addPotDelay(-com.rs.utils.Utils.currentTimeMillis());f.run(2);f.itemOption(f.slot(15325),1);f.run(2);check(done(f,933)&&f.amount(15326)==1,"Encrypted accepted extreme ranging drink completes guild chain");
   f=f.relog("potion-done");check(done(f,933),"Guild potion persists");
  }finally{f.close();}
 }
 static void planks()throws Exception{
  for(int[] pair:new int[][]{{938,960},{969,54862}}){Native950QuestTestFixture f=fixture("fort-plank",3280,3550);try{
   Native950ConstructionTables.Row row=null;for(Native950ConstructionTables.Row r:Native950ConstructionTables.rows())if(r.recipe.produced().length>0&&r.recipe.produced()[0].getId()==pair[1])row=r;
   check(row!=null,"Plank recipe exists");WorldObject mill=object(125240,3281,3550);f.approach(mill);Native950AchievementRegionalCraftAcceptance.supply(f,row.recipe);f.run(2);
   Native950AchievementRegionalSkillAcceptance.refuse(f);Native950Sawmill.start(f.player,mill,row.recipe,1);f.run(10);check(!done(f,pair[0])&&f.amount(pair[1])==0,"Refused plank exchange cannot award");f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950Sawmill.start(f.player,mill,row.recipe,1),"Real Fort sawmill admits recipe");f.run(12);check(f.amount(pair[1])==1&&done(f,pair[0]),"Accepted actual Fort plank awards "+pair[0]);
   f=f.relog("plank-done");check(done(f,pair[0]),"Fort plank persists");
  }finally{f.close();}}
 }
 static void amulet()throws Exception{
  Native950QuestTestFixture f=fixture("strength",3225,3256);NPC sheep=null;try{
   Native950Production.Recipe gold=null;for(Native950Production.Recipe r:Native950Smelting.recipes())if(r.produced()[0].getId()==2357)gold=r;
   check(gold!=null,"Gold smelting recipe");WorldObject furnace=object(113261,3226,3256);f.approach(furnace);Native950AchievementRegionalCraftAcceptance.supply(f,gold);f.run(2);check(Native950Smelting.start(f.player,furnace,gold,1),"Native gold smelt starts");f.run(12);check(progress(f,838,0)==1,"Actual gold smelting stage");
   make(f,Skills.CRAFTING,1603);f.clearInventory();sheep=NPC.createNative950(8876,new WorldTile(3188,3291,0),1);World.addNative950Npc(sheep);World.updateEntityRegion(sheep);f.talk(sheep);check(f.amount(1737)==1&&progress(f,838,2)==1,"Encrypted shearing accepted stage");
   f=f.relog("amulet-half");WorldObject wheel=Native950AchievementRegionalCraftAcceptance.object(5707,3209,3212,1);f.approach(wheel);f.run(2);Native950Production.Recipe spin=Native950AchievementRegionalCraftAcceptance.recipe(Skills.CRAFTING,1759);check(Native950Crafting.startStation(f.player,wheel,spin,1),"Actual wool spinning");f.run(10);check(progress(f,838,3)==1,"Actual castle wool stage");
   f.approach(furnace);Native950Production.Recipe amulet=Native950AchievementRegionalCraftAcceptance.recipe(Skills.CRAFTING,1679);Native950AchievementRegionalCraftAcceptance.supply(f,amulet);f.run(2);check(Native950Crafting.startStation(f.player,furnace,amulet,1),"Actual ruby amulet furnace");f.run(10);check(progress(f,838,4)==1,"Actual furnace stage");
   make(f,Skills.CRAFTING,1698);check(!done(f,838),"Unenchanted strength amulet incomplete");enchant(f,1698,1725);check(done(f,838),"Seven real Lumbridge amulet steps: "+Native950AchievementEvents.decode(Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)));f=f.relog("amulet-done");check(done(f,838),"Strength amulet persists");
  }finally{if(sheep!=null)sheep.finish();f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{food();bolts();potion();planks();amulet();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementProductionChainsAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}







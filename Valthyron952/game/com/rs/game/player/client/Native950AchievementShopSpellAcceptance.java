package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted merchant/spellbook inputs, exact map station, refused actions and full in-memory saves. */
public final class Native950AchievementShopSpellAcceptance {
 static int checks;
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
 static boolean done(Native950QuestTestFixture f,int task){return Native950AchievementRegionalChainsAcceptance.done(f,task);}
 static Native950QuestTestFixture fixture(String name)throws Exception{return Native950AchievementProductionChainsAcceptance.fixture(name,3217,3258);}
 static void shop(boolean iron)throws Exception{
  Native950QuestTestFixture f=fixture("hunter-shop");
  f.player.setIronMan(iron);
  NPC aleck=Native950AchievementShopsAcceptance.npc(5110,2568,3082);
  NPC other=Native950AchievementShopsAcceptance.npc(590,2613,3294);
  try{
   Native950AchievementShopsAcceptance.open(f,other);
   check(!done(f,466),"A different actual merchant does not award Bargain Hunter");
   f.player.closeInterfaces();f.approachNpc(aleck);f.run(2);
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processNPCClick5(NPC n){return false;}});
   f.npcClick(aleck,Native950Shops.option(5110));f.run(2);
   check(Native950ShopUi.viewing(f.player)==null&&!done(f,466),"Controller-refused trade opens no shop and earns nothing");
   f.player.getControlerManager().removeControlerWithoutCheck();
   f.move(3217,3258,0);f.run(2);Native950Shops.interact(f.player,aleck,Native950Shops.option(5110));
   check(Native950ShopUi.viewing(f.player)==null&&!done(f,466),"Out-of-reach merchant request cannot award");
   Native950AchievementShopsAcceptance.open(f,aleck);
   check(Native950AchievementShops.store(Native950ShopUi.viewing(f.player),2002)&&done(f,466),"Opening Aleck's actual Hunter stock completes task without a purchase");
   check(f.amount(995)==0&&f.player.getInventory().getFreeSlots()==28,"Viewing costs nothing and requires no purchase");
   byte[] first=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);
   f.player.closeInterfaces();Native950AchievementShopsAcceptance.open(f,aleck);
   check(java.util.Arrays.equals(first,Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)),"Reopening cannot duplicate journal progress");
   f=f.relog("hunter-shop-saved");check(done(f,466),"Shop achievement survives full save/relog");
  }finally{World.removeNative950Npc(aleck);World.removeNative950Npc(other);f.close();}
 }
 static void supply(Native950QuestTestFixture f,boolean jewellery,boolean runes){
  f.player.getActionManager().forceStop();f.clearInventory();
  if(jewellery)f.give(1673,1);
  if(runes){f.give(555,5);f.give(557,10);f.give(9075,2);}f.run(2);
 }
 static void cast(Native950QuestTestFixture f){
  f.button(1461,1,1,Native950MagicSkills11Acceptance.slot(Native950LunarSpells.STRING_JEWELLERY),-1);f.run(6);
 }
 static void string()throws Exception{
  Native950QuestTestFixture f=fixture("fally-string");
  try{
   Native950AchievementTeleportAcceptance.hud(f);Native950MagicBooks.setBook(f.player,Native950MagicBooks.LUNAR);f.run(2);
   supply(f,true,true);cast(f);
   check(f.amount(1692)==1&&!done(f,694),"Successful stringing outside Falador furnace gives no regional award");
   WorldObject furnace=Native950AchievementRegionalCraftAcceptance.object(113261,2976,3368,0);
   f.approach(furnace);check(Native950Smelting.inReach(f.player,furnace),"Reachable actual cache Falador furnace");
   supply(f,false,true);cast(f);check(!done(f,694)&&f.amount(9075)==2,"No jewellery prevents cast and award");
   supply(f,true,false);cast(f);check(!done(f,694)&&f.amount(1673)==1,"Missing runes preserve jewellery and achievement");
   supply(f,true,true);f.level(Skills.MAGIC,79);cast(f);check(!done(f,694)&&f.amount(1673)==1,"Below Magic 80 cannot award");f.level(Skills.MAGIC,99);
   Native950AchievementRegionalSkillAcceptance.refuse(f);cast(f);
   check(!done(f,694)&&f.amount(1673)==1&&f.amount(9075)==2,"Refused conversion consumes neither amulet nor runes and earns nothing");
   f.player.getControlerManager().removeControlerWithoutCheck();
   f.move(2974,3368,1);f.run(2);cast(f);
   check(f.amount(1692)==1&&!done(f,694),"Same coordinates on wrong floor cannot award");
   f.approach(furnace);supply(f,true,true);cast(f);
   check(f.amount(1692)==1&&f.amount(1673)==0&&f.amount(555)==0&&f.amount(557)==0&&f.amount(9075)==0&&done(f,694),"Paid String Jewellery at real Falador furnace awards after actual conversion");
   f=f.relog("falador-string-saved");check(done(f,694),"Spell achievement survives full save/relog");
  }finally{f.close();}
 }
 public static void main(String[]a){try{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);
  Native950World.getInstance().execute(()->{com.rs.utils.data.parsers.misc.ShopsDataParser.init();shop(false);shop(true);string();return null;}).get(240,TimeUnit.SECONDS);
  System.out.println("PASS Native950AchievementShopSpellAcceptance: "+checks+" checks");System.exit(0);
 }catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

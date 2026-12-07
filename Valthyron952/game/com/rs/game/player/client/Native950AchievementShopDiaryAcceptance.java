package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.content.shops.ShopViewer;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Encrypted trade/sale inputs against actual cache merchants; supplies and account mode are fixtures. */
public final class Native950AchievementShopDiaryAcceptance {
 static int checks;
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
 static boolean done(Native950QuestTestFixture f,int task){return Native950AchievementShopsAcceptance.done(f,task);}
 static NPC npc(int id,int x,int y){return Native950AchievementShopsAcceptance.npc(id,x,y);}
 static ShopViewer open(Native950QuestTestFixture f,NPC n){return Native950AchievementShopsAcceptance.open(f,n);}
 static int slot(Native950QuestTestFixture f,ShopViewer s,int item){return Native950AchievementShopsAcceptance.slot(f,s,item);}
 static void sell(Native950QuestTestFixture f,int item){f.button(1266,0,2,f.slot(item),item);f.run(2);}
 static void browse()throws Exception{
  for(int id:new int[]{520,521})for(boolean iron:new boolean[]{false,true}){
   Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("window",3213,3242);NPC n=npc(id,3212,3241);
   try{
    if(iron)f.player.setIronMan(true);
    f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processNPCClick3(NPC ignored){return false;}});
    f.approachNpc(n);f.run(2);f.npcClick(n,3);f.run(3);check(!done(f,787),"Vetoed Trade cannot earn browsing");f.player.getControlerManager().removeControlerWithoutCheck();
    open(f,n);check(done(f,787),"Real Lumbridge merchant earns browsing id="+id+" iron="+iron);
    byte[] old=Native950FeatureState.stored(f.player).get(301);open(f,n);check(Arrays.equals(old,Native950FeatureState.stored(f.player).get(301)),"Duplicate browse is idempotent");
    f=f.relog("window-save");check(done(f,787),"Browsing persists through codec relog");
   }finally{World.removeNative950Npc(n);f.close();}
  }
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("wrongwindow",3217,3258);NPC n=npc(520,3218,3258);
  try{open(f,n);check(!done(f,787),"Same shop identity outside the building cannot earn local task");}finally{World.removeNative950Npc(n);f.close();}
 }
 static void shrimp(boolean iron)throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("fruitsea",3196,3254);NPC hank=npc(8864,3195,3254),gerrant=npc(11699,3013,3225);
  try{
   if(iron)f.player.setIronMan(true);
   check(Native950Shops.shopId(8864)==2199&&Native950Shops.option(8864)==3,"Hank routes pinned Trade to new fishing store");
   f.give(317,5);ShopViewer s=open(f,gerrant);sell(f,317);check(f.amount(317)==4&&!done(f,801),"Shrimp sold to a different fishing store cannot award");
   s=open(f,hank);check(!done(f,801),"Opening Hank alone cannot award sale");
   f.give(327,1);sell(f,327);check(f.amount(327)==0&&!done(f,801),"Sardine sale cannot award shrimp task");
   Native950AchievementRegionalSkillAcceptance.refuse(f);s=open(f,hank);long coins=f.player.getMoneyPouchValue();sell(f,317);
   check(f.amount(317)==4&&f.player.getMoneyPouchValue()==coins&&!done(f,801),"Vetoed sale changes neither items, coins nor progress");f.player.getControlerManager().removeControlerWithoutCheck();
   s=open(f,hank);f.button(1265,217,1,-1,-1);f.run(2);sell(f,317);check(f.amount(317)==4&&!done(f,801),"Stale closed-shop input cannot award");
   s=open(f,hank);int stock=s.nativeStock(f.player,slot(f,s,317)).getAmount();coins=f.player.getMoneyPouchValue();sell(f,317);
   check(f.amount(317)==3&&f.player.getMoneyPouchValue()==coins+1&&s.nativeStock(f.player,slot(f,s,317)).getAmount()==stock+1&&done(f,801),"Committed shrimp sale earns achievement with exact stock and coins iron="+iron);
   byte[] old=Native950FeatureState.stored(f.player).get(301);sell(f,317);check(Arrays.equals(old,Native950FeatureState.stored(f.player).get(301)),"Repeat sales do not duplicate progress");
   Native950FreeSamples.Samples free=Native950FreeSamples.of(s);check(free!=null&&free.container==561&&free.items.length==2,"Pinned free net/cage section uses genuine container");
   f.button(1265,14,2,free.row(303),303);f.run(2);check(f.amount(303)==1,"Encrypted free net claim works");
   f.button(1265,14,2,free.row(13431),13431);f.run(2);check(f.amount(13431)==1,"Encrypted free cage claim works");
   f.give(995,50000);Native950AchievementShopsAcceptance.buy(f,s,314,4);Native950AchievementShopsAcceptance.buy(f,s,43412,2);
   int feathers=slot(f,s,314),packs=slot(f,s,43412);
   check(s.nativeStock(f.player,feathers).getAmount()==3490&&s.nativeStock(f.player,packs).getAmount()==19,"Paid fishing supplies use exact current stock");
   Native950ShopStock.Shelf shelf=Native950ShopStock.shelf(f.player,s);Native950ShopStock.catchUp(shelf,1,false);
   check(s.nativeStock(f.player,feathers).getAmount()==3490&&s.nativeStock(f.player,packs).getAmount()==19,"Neither weekly feathers nor twelve-hour packs refill after one minute");
   Native950ShopStock.catchUp(shelf,0,true);check(s.nativeStock(f.player,feathers).getAmount()==3500,"Daily feather addition stops at the weekly cap");
   f=f.relog("fruit-save");check(done(f,801),"Shrimp sale persists through codec relog");
  }finally{World.removeNative950Npc(hank);World.removeNative950Npc(gerrant);f.close();}
 }
 public static void main(String[] args){try{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);
  Native950World.getInstance().execute(()->{com.rs.utils.data.parsers.misc.ShopsDataParser.init();browse();shrimp(false);shrimp(true);return null;}).get(600,TimeUnit.SECONDS);
  System.out.println("PASS Native950AchievementShopDiaryAcceptance "+checks+" checks");System.exit(0);
 }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}

package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.content.shops.ShopViewer;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual map merchants, encrypted paid/free stock actions, equipment and herb recipes. */
public final class Native950AchievementShopsAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f,int t){return Native950AchievementRegionalChainsAcceptance.done(f,t);}
 static NPC npc(int id,int x,int y){WorldTile tile=new WorldTile(x,y,0);World.getRegion(tile.getRegionId(),true);NPC n=NPC.createNative950(id,tile,1);World.addNative950Npc(n);World.updateEntityRegion(n);return n;}
 static ShopViewer open(Native950QuestTestFixture f,NPC n){f.approachNpc(n);f.run(2);f.npcClick(n,Native950Shops.option(n.getId()));f.run(2);ShopViewer shop=Native950ShopUi.viewing(f.player);check(shop!=null&&Native950ShopTransactions.bound(f.player),"Actual merchant opens bound shop "+n.getId());return shop;}
 static int slot(Native950QuestTestFixture f,ShopViewer shop,int id){for(int s=0;s<shop.getStoreSize();s++)if(shop.nativeStock(f.player,s)!=null&&shop.nativeStock(f.player,s).getId()==id)return s;throw new AssertionError("Missing stock "+id);}
 static void buy(Native950QuestTestFixture f,ShopViewer shop,int id,int option){f.button(1265,20,option,slot(f,shop,id),id);f.run(2);}
 static void wear(Native950QuestTestFixture f,int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);int option=-1;for(int n=0;n<d.inventoryOptions.length;n++)if("Wear".equals(d.inventoryOptions[n]))option=n+1;check(option>0,"Wear option bound");f.run(2);f.itemOption(f.slot(id),option);f.run(2);}
 static void ordinary()throws Exception{
  int[][] rows={{462,590,2613,3294,227},{652,2304,3038,3292,12622},{904,562,2795,3428,36},{654,581,2973,3312,1107}};
  for(int[] r:rows){Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("shop-diary",3217,3258);NPC merchant=npc(r[1],r[2],r[3]);try{
   ShopViewer shop=open(f,merchant);check(!done(f,r[0]),"Opening alone earns nothing "+r[0]);buy(f,shop,r[4],2);check(f.amount(r[4])==0&&!done(f,r[0]),"Unfunded purchase earns nothing");
   f.give(995,100000);Native950AchievementRegionalSkillAcceptance.refuse(f);shop=open(f,merchant);buy(f,shop,r[4],2);check(f.amount(r[4])==0&&!done(f,r[0]),"Controller-refused purchase earns nothing");f.player.getControlerManager().removeControlerWithoutCheck();
   shop=open(f,merchant);buy(f,shop,r[4],2);check(f.amount(r[4])==1,"Actual native purchase delivers product");
   if(r[0]==654){check(!done(f,654),"Purchase alone cannot complete wear step");f=f.relog("chain-half");f.move(3217,3258,0);f.run(2);wear(f,1107);check(!done(f,654),"Wearing outside Wayne's shop excluded");
    check(Native950EquipmentActions.remove(f.player,Native950Skilling.containers(f.player),Equipment.SLOT_CHEST,1107).accepted,"Native removal returns purchased chainbody");f.move(2972,3312,0);f.run(2);wear(f,1107);check(f.player.getEquipment().getItem(Equipment.SLOT_CHEST).getId()==1107&&done(f,654),"Accepted wearing inside shop completes chain task");
   }else check(done(f,r[0]),"Purchase completes ordinary shop task "+r[0]);
   f=f.relog("shop-done");check(done(f,r[0]),"Shop task survives save/relog");
  }finally{World.removeNative950Npc(merchant);f.close();}}
 }
 static void fork()throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("fork-handle",2794,3428);NPC merchant=npc(562,2795,3428);try{
   Native950AchievementRegionalSkillAcceptance.refuse(f);ShopViewer shop=open(f,merchant);buy(f,shop,36,3);check(f.amount(24170)==0&&!done(f,349),"Refused fork transaction cannot award");f.player.getControlerManager().removeControlerWithoutCheck();
   shop=open(f,merchant);int before=shop.nativeStock(f.player,slot(f,shop,36)).getAmount();buy(f,shop,36,3);check(f.amount(24170)==1&&f.amount(995)==0&&done(f,349)&&!done(f,904),"Real Buy 4 grants fork handle without paid candle award");check(shop.nativeStock(f.player,slot(f,shop,36)).getAmount()==before-4,"Exact four candles depleted");
   f=f.relog("fork-done");check(done(f,349),"Fork handle achievement persists");
  }finally{World.removeNative950Npc(merchant);f.close();}
 }
 static void tar()throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("tar-chain",2317,3045);NPC merchant=npc(2352,2334,3182);try{
   Native950AchievementProductionChainsAcceptance.make(f,Skills.HERBLORE,10145);check(!done(f,610)&&Native950AchievementRegionalChainsAcceptance.progress(f,610,1)==0,"Making tar without local source cannot advance");
   f.clearInventory();Native950AchievementRegionalSkillAcceptance.refuse(f);ShopViewer shop=open(f,merchant);Native950FreeSamples.Samples samples=Native950FreeSamples.of(shop);check(samples!=null,"Actual Lletya free stock exists");int row=samples.row(1939);check(row>=0,"Actual tar sample row");f.button(1265,14,7,row,1939);f.run(2);check(f.amount(1939)==0&&!done(f,610),"Refused source pickup earns nothing");f.player.getControlerManager().removeControlerWithoutCheck();
   shop=open(f,merchant);f.button(1265,14,7,row,1939);f.run(2);check(f.amount(1939)==15&&Native950AchievementRegionalChainsAcceptance.progress(f,610,0)==1,"Actual fifteen Lletya tar source credits checklist");f=f.relog("tar-half");
   Native950AchievementProductionChainsAcceptance.make(f,Skills.HERBLORE,10145);check(!done(f,610),"Mixing in Lletya excluded");f.move(2317,3045,0);f.run(2);Native950AchievementProductionChainsAcceptance.make(f,Skills.HERBLORE,10145);check(done(f,610),"Real native recipe on Poison Waste island completes chain");f=f.relog("tar-done");check(done(f,610),"Tar source and mixture persist");
  }finally{World.removeNative950Npc(merchant);f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{com.rs.utils.data.parsers.misc.ShopsDataParser.init();ordinary();fork();tar();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementShopsAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}


package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.player.controllers.Controller;import java.nio.file.Paths;import java.util.Arrays;import java.util.concurrent.TimeUnit;

/** All 21 workshop products through encrypted Make-X confirmation; rejected outputs preserve trade goods. */
public final class Native950AchievementPortsAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static boolean done(Native950QuestTestFixture f,int task){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,task);}
 static int step(Native950QuestTestFixture f,int task,int n){return Native950AchievementEvents.decode(Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)).getOrDefault(task<<16|n,0);}
 static void supply(Native950QuestTestFixture f,Native950PortWorkshop.Recipe r){
  f.clearInventory();Native950PortState s=Native950Port.port(f.player);for(int i=0;i<r.inputs.length;i++){int g=Native950PortWorkshop.goodIndex(r.inputs[i]);if(g>0)s.goods[g]=r.counts[i];else f.give(r.inputs[i],r.counts[i]);}Native950Port.save(f.player);
 }
 static void make(Native950QuestTestFixture f,Native950PortWorkshop.Recipe r){check(Native950PortMakeX.open(f.player,r.station,r.product),"Actual workshop Make-X opens");f.drain();f.response(1370,30);f.run(8);}
 static void run()throws Exception{
  for(int[] row:Native950AchievementPorts.ITEMS){Native950QuestTestFixture f=Native950PortsPass2Acceptance.inPort("port-diary");try{
   Native950AchievementRegionalCraftAcceptance.high(f);Native950PortState s=Native950Port.port(f.player);s.buildings[Native950PortState.B_WORKSHOP]=1;Arrays.fill(s.scrollPieces,4);s.boniScrolls=255;Native950Port.save(f.player);
   for(int n=1;n<row.length;n++){
    Native950PortWorkshop.Recipe r=null;for(Native950PortWorkshop.Recipe candidate:Native950PortWorkshop.recipes())if(candidate.give==row[n])r=candidate;
    check(r!=null,"Every required set item has native recipe "+row[n]);s=Native950Port.port(f.player);supply(f,r);int[] goods=s.goods.clone();double xp=f.xp(r.skill);
    f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int quantity){return false;}});make(f,r);
    check(f.amount(r.give)==0&&Arrays.equals(goods,s.goods)&&f.xp(r.skill)==xp&&step(f,row[0],n-1)==0,"Refused output preserves goods and cannot award "+r.name);f.player.getControlerManager().removeControlerWithoutCheck();
    if(n==1){final Native950PortState captured=s;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int quantity){captured.goods[1]++;return true;}});make(f,r);check(f.amount(r.give)==0&&step(f,row[0],0)==0,"Callback port mutation cancels production");f.player.getControlerManager().removeControlerWithoutCheck();}
    make(f,r);check(f.amount(r.give)==r.amount&&step(f,row[0],n-1)==1,"Accepted workshop product recorded "+r.name);check(done(f,row[0])==(n==7),"All seven distinct items required");
    for(int i=0;i<r.inputs.length;i++){int g=Native950PortWorkshop.goodIndex(r.inputs[i]);if(g>0)check(s.goods[g]==0,"Trade goods debit matches accepted product");}
    if(n==3){f=f.relog("port-half");check(step(f,row[0],2)==1&&!done(f,row[0]),"Partial set survives relog");}
   }
   f=f.relog("port-done");check(done(f,row[0]),"Full set survives relog");
  }finally{f.close();}}
  System.out.println("PASS Native950AchievementPortsAcceptance: "+checks+" checks");
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

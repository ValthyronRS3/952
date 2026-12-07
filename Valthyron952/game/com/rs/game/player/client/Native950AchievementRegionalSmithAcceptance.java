package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementRegionalSmithAcceptance {
 static int checks;
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);checks++;}
 static boolean done(Native950QuestTestFixture f,int task){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,task);}
 static void craft(Native950QuestTestFixture f,WorldObject o,Native950Production.Recipe r,int product){
  f.approach(o);f.clearInventory();for(Item i:r.consumed())f.give(i.getId(),i.getAmount());for(int tool:r.tools())if(f.amount(tool)==0)f.give(tool,1);f.give(2347,1);f.run(2);
  check(Native950Smithing.startStation(f.player,o,r,1),"Native Smithing begins actual project "+product+" "+r.refusal(f.player));
  for(int tick=0;tick<900&&f.amount(product)==0;tick++)f.run(1);
  check(f.amount(product)==1&&f.amount(47068)==0,"Entire project completes from bars "+product);
 }
 static void run()throws Exception{
  int[][] rows={{825,45449,3112,9689},{837,45489,3112,9689},{978,45513,3228,3436}};
  for(int[] row:rows){Native950QuestTestFixture f=new Native950QuestTestFixture("smithdiary",new WorldTile(3229,3253,0));try{
   f.level(Skills.SMITHING,99);f.level(Skills.FIREMAKING,99);Native950Production.Recipe r=Native950Smithing.recipeFor(row[1]);check(r!=null,"Modern cache recipe exists "+row[1]);
   WorldObject wrong=Native950AchievementRegionalCraftAcceptance.object(113258,3229,3254,0),right=Native950AchievementRegionalCraftAcceptance.object(113258,row[2],row[3],0);
   craft(f,wrong,r,row[1]);check(!done(f,row[0]),"Wrong anvil cannot award "+row[0]);
   craft(f,right,r,row[1]);check(done(f,row[0]),"Correct anvil earns "+row[0]);f=f.relog("smith-save");check(done(f,row[0]),"Smithing task persists "+row[0]);
  }finally{f.close();}}
  Native950QuestTestFixture f=new Native950QuestTestFixture("cannoncraft",new WorldTile(3687,3479,0));try{
   f.level(Skills.SMITHING,99);WorldObject furnace=Native950AchievementRegionalCraftAcceptance.object(113261,3688,3479,0);Native950Production.Recipe r=null;
   for(Native950Production.Recipe candidate:Native950Smelting.recipes())if(candidate.produced()[0].getId()==2)r=candidate;check(r!=null,"Cannonball recipe exists");f.approach(furnace);Native950AchievementRegionalCraftAcceptance.supply(f,r);f.run(2);
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});Native950Smelting.start(f.player,furnace,r,1);f.run(10);check(!done(f,870)&&f.amount(2)==0,"Refused cannonball transaction cannot award");f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950Smelting.start(f.player,furnace,r,1),"Native cannonball smelting begins");f.run(12);check(f.amount(2)==r.produced()[0].getAmount()&&done(f,870),"Successful Port Phasmatys cannonball batch earns task");f=f.relog("cannon-save");check(done(f,870),"Cannonball task persists");
  }finally{f.close();}
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementRegionalSmithAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

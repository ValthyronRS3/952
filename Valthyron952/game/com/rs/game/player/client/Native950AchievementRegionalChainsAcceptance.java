package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;

/** Real material recipes and map gathering, including ordered potion failures and partial-save restoration. */
public final class Native950AchievementRegionalChainsAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static boolean done(Native950QuestTestFixture f,int id){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,id);}
 static int progress(Native950QuestTestFixture f,int task,int step){return Native950AchievementEvents.decode(Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)).getOrDefault(task<<16|step,0);}
 static Native950Production.Recipe recipe(int skill,int out){return Native950AchievementRegionalCraftAcceptance.recipe(skill,out);}
 static void make(Native950QuestTestFixture f,int skill,int out){Native950Production.Recipe r=recipe(skill,out);Native950AchievementRegionalCraftAcceptance.supply(f,r);check(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Recipe starts "+out+" "+r.refusal(f.player));f.run(10);check(f.amount(out)>0,"Recipe output "+out);}
 static void potions()throws Exception{
  int[][] rows={{1009,37963},{1019,37957},{1028,37969}};
  for(int[] row:rows){Native950QuestTestFixture f=new Native950QuestTestFixture("wild-chain",new WorldTile(3141,3822,0));try{
   Native950AchievementRegionalCraftAcceptance.high(f);int task=row[0];make(f,Skills.HERBLORE,row[1]);check(!done(f,task),"Final potion without gathered ingredients cannot award");
   make(f,Skills.HERBLORE,37973);check(progress(f,task,1)==0,"Unfinished potion before harvesting cannot advance");
   WorldObject patch=Native950AchievementRegionalCraftAcceptance.object(104327,3142,3822,0);f.clearInventory();f.give(952,1);f.approach(patch);Native950AchievementFarmActionsAcceptance.mature(f,patch,Native950Farming.crop(37952));
   Native950AchievementRegionalSkillAcceptance.refuse(f);Native950Farming.harvest(f.player,patch);f.run(5);check(progress(f,task,0)==0,"Refused harvest cannot start chain");f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950Farming.harvest(f.player,patch),"Native bloodweed harvest starts");f.run(5);f.player.getActionManager().forceStop();check(f.amount(37975)>0&&progress(f,task,0)==1,"Delivered bloodweed starts all potion chains");
   f=f.relog("wild-half");check(progress(f,task,0)==1&&!done(f,task),"Harvest stage persists");
   make(f,Skills.HERBLORE,37953);f.move(3217,3258,0);f.run(2);make(f,Skills.HERBLORE,37973);check(progress(f,task,1)==0,"Outside Wilderness cannot progress unfinished potion");
   f.move(3141,3822,0);f.run(2);make(f,Skills.HERBLORE,37973);check(progress(f,task,1)==2&&!done(f,task),"Second stage requires local actual recipe");
   if(task==1009){make(f,Skills.HERBLORE,row[1]);check(!done(f,task),"Luck still needs crushed dragonstone");make(f,Skills.HERBLORE,37914);check(progress(f,task,2)==3&&!done(f,task),"Third luck stage");}
   f=f.relog("wild-mix");make(f,Skills.HERBLORE,row[1]);check(done(f,task),"Complete ordered potion chain "+task);f=f.relog("wild-done");check(done(f,task),"Completed potion chain persists");
  }finally{f.close();}}
 }
 static void bows()throws Exception{
  for(int task:new int[]{932,611}){Native950QuestTestFixture f=new Native950QuestTestFixture("bow-chain",new WorldTile(3217,3258,0));try{
   Native950AchievementRegionalCraftAcceptance.high(f);int unstrung=task==932?70:66,finished=task==932?859:855;
   make(f,Skills.FLETCHING,finished);check(!done(f,task),"Finished bow alone cannot award");
   WorldObject flax=task==932?Native950AchievementRegionalCraftAcceptance.object(2646,2741,3451,0):Native950AchievementRegionalCraftAcceptance.object(2646,2355,3153,0);
   f.clearInventory();f.approach(flax);f.run(2);java.util.function.IntSupplier before=Native950Pickables.roll;try{Native950Pickables.roll=()->15;int option=0;for(int i=0;i<5;i++)if("Pick".equals(flax.getDefinitions().options[i]))option=i+1;check(option>0,"Flax Pick option exists");f.objectClick(flax,option,flax.getId());f.run(4);}finally{Native950Pickables.roll=before;}
   check(f.amount(1779)==1&&progress(f,task,0)==1,"Real local flax picking earns stage");
   f=f.relog("bow-half");WorldObject wheel=task==932?Native950AchievementRegionalCraftAcceptance.object(25824,2710,3471,1):Native950AchievementRegionalCraftAcceptance.object(66850,2323,3180,0);
   f.approach(wheel);f.run(2);Native950Production.Recipe spin=recipe(Skills.CRAFTING,1777);check(Native950Crafting.startStation(f.player,wheel,spin,1),"Spin gathered flax at actual wheel");f.run(10);check(f.amount(1777)==1&&progress(f,task,1)==1,"Actual local bowstring stage");
   if(task==611){WorldObject yew=Native950AchievementRegionalCraftAcceptance.object(38755,2215,3136,0);f.clearInventory();f.give(1359,1);f.approach(yew);f.run(2);f.objectClick(yew,1,yew.getId());for(int t=0;t<300&&f.amount(1515)==0;t++)f.run(1);f.player.getActionManager().forceStop();check(f.amount(1515)>0&&progress(f,611,2)==1,"Real elven yew chopping stage");}
   make(f,Skills.FLETCHING,unstrung);check(!done(f,task),"Unstrung bow still needs stringing");f=f.relog("bow-string");make(f,Skills.FLETCHING,finished);check(done(f,task),"All bow stages complete "+task);f=f.relog("bow-done");check(done(f,task),"Bow completion persists");
  }finally{f.close();}}
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{potions();bows();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementRegionalChainsAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

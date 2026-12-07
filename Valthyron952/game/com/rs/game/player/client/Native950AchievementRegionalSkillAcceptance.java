package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.player.controllers.Controller;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;

/** Actual regional stations and production actions; fixtures supply materials/unlocks and mature crops. */
public final class Native950AchievementRegionalSkillAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static boolean done(Native950QuestTestFixture f,int id){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,id);}
 static void refuse(Native950QuestTestFixture f){f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}public boolean canAddInventoryItem(int id,int n){return false;}});}
 static WorldObject object(int id,int x,int y,int z){return Native950AchievementRegionalCraftAcceptance.object(id,x,y,z);}
 static void supplies(Native950QuestTestFixture f,Native950Production.Recipe r){Native950AchievementRegionalCraftAcceptance.supply(f,r);}
 static void recipes()throws Exception{
  int[][] rows={{533,Skills.FLETCHING,4160,3358,2993},{533,Skills.FLETCHING,13280,3358,2993},{733,Skills.HERBLORE,11509,2502,3489}};
  for(int[] row:rows){Native950QuestTestFixture f=new Native950QuestTestFixture("skill-diary",new WorldTile(3217,3258,0));try{
   Native950AchievementRegionalCraftAcceptance.high(f);Native950FletchingGates.grantBroadAmmunition(f.player);
   Native950Production.Recipe r=Native950AchievementRegionalCraftAcceptance.recipe(row[1],row[2]);
   supplies(f,r);check(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Outside recipe starts");f.run(8);check(f.amount(row[2])>0&&!done(f,row[0]),"Outside building excluded");
   f.move(row[3],row[4],0);f.run(2);supplies(f,r);refuse(f);f.player.getActionManager().setAction(new Native950ProductionAction(r,1));f.run(8);check(!done(f,row[0]),"Refused recipe excluded");f.player.getControlerManager().removeControlerWithoutCheck();
   check(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Correct building starts "+r.refusal(f.player));f.run(8);check(f.amount(row[2])>0&&done(f,row[0]),"Inside building earns achievement");
   f=f.relog("skill-save");check(done(f,row[0]),"Regional production persists");
  }finally{f.close();}}
 }
 static void summoning()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("pouch-diary",new WorldTile(3295,9310,0));try{
   f.level(Skills.SUMMONING,99);WorldObject o=object(28725,3295,9311,0);f.approach(o);f.run(2);
   Native950Production.Recipe r=null;for(Native950Production.Recipe candidate:Native950Summoning.recipes())if(candidate.produced()[0].getId()==12063)r=candidate;check(r!=null,"Spirit kalphite native recipe exists");supplies(f,r);
   refuse(f);Native950Summoning.start(f.player,o,r,1);f.run(8);check(!done(f,528)&&f.amount(12063)==0,"Refused infusion earns nothing");f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950Summoning.start(f.player,o,r,1),"Actual desert obelisk starts");f.run(8);check(done(f,528)&&f.amount(12063)==1,"Desert infusion earns task");f=f.relog("pouch-save");check(done(f,528),"Infusion task persists");
  }finally{f.close();}
 }
 static void cleanse()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("clean-diary",new WorldTile(2188,3447,1));try{
   WorldObject o=object(94048,2189,3447,1);f.approach(o);f.level(Skills.PRAYER,74);f.give(32615,2);f.run(2);f.objectClick(o,1,o.getId());f.run(6);check(f.amount(32615)==2&&!done(f,641),"Prayer level gate");
   f.level(Skills.PRAYER,75);refuse(f);f.objectClick(o,1,o.getId());f.run(6);check(f.amount(32615)==2&&!done(f,641),"Refused crystal cannot award");f.player.getControlerManager().removeControlerWithoutCheck();
   f.objectClick(o,1,o.getId());f.run(15);check(f.amount(32615)==1&&!done(f,641),"Starting a crystal is not finishing");f.player.getActionManager().forceStop();f.run(200);check(!done(f,641),"Interrupted crystal earns nothing");
   f.objectClick(o,1,o.getId());f.run(205);check(f.amount(32615)==0&&done(f,641),"Entire crystal earns task");f=f.relog("clean-save");check(done(f,641),"Cleansing persists");
  }finally{f.close();}
 }
 static void farm()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("root-diary",new WorldTile(2984,3692,0));try{
   WorldObject o=object(37988,2985,3692,0);f.level(Skills.FARMING,99);f.give(952,1);f.approach(o);Native950AchievementFarmActionsAcceptance.mature(f,o,Native950Farming.crop(5100));
   refuse(f);Native950Farming.harvest(f.player,o);f.run(5);check(!done(f,1022)&&f.amount(225)==0,"Refused Wilderness harvest excluded");f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950Farming.harvest(f.player,o),"Wilderness harvest starts");f.run(5);f.player.getActionManager().forceStop();check(f.amount(225)>0&&done(f,1022),"Actual Western Ruins plot awards");f=f.relog("root-save");check(done(f,1022),"Harvest persists");
  }finally{f.close();}
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{recipes();summoning();cleanse();farm();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementRegionalSkillAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

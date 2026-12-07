package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementForestryAcceptance {
 static int checks;
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);checks++;}
 static boolean done(Native950QuestTestFixture f,int id){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,id);}
 static void fire(int task,int log,int x,int y,int plane)throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("diaryfire",new WorldTile(task==924?3219:3217,3258,0));try{
   f.level(Skills.FIREMAKING,99);f.give(590,1);f.give(log,1);f.run(2);f.itemOption(f.slot(log),Native950FiremakingCatalog.row(log).lightOption);f.run(16);
   check(f.amount(log)==0&&!done(f,task),"Wrong location burns log without regional award "+task);
   f.move(x,y,plane);f.run(2);f.give(log,1);f.level(Skills.FIREMAKING,1);f.itemOption(f.slot(log),Native950FiremakingCatalog.row(log).lightOption);f.run(8);
   check(f.amount(log)==1&&!done(f,task),"Insufficient Firemaking cannot award "+task);f.level(Skills.FIREMAKING,99);f.itemOption(f.slot(log),Native950FiremakingCatalog.row(log).lightOption);f.run(16);
   check(f.amount(log)==0&&done(f,task),"Actual log fire at required location earns "+task+" "+f.messages());
   f=f.relog("fire-save");check(done(f,task),"Fire task persists "+task);
  }finally{f.close();}
 }
 static WorldObject swamp(Native950QuestTestFixture f){for(int rx=50;rx<=50;rx++)for(int ry=49;ry<=49;ry++)for(WorldObject o:World.getRegion((rx<<8)|ry,true).getAllObjects()){
  if(!Native950AchievementCrafting.area(o,3200,3140,3263,3198,0))continue;Native950WoodcuttingTables.Tree row=Native950Woodcutting.row(f.player,o);if(row!=null&&row.family().logId==1511)return o;
 }throw new AssertionError("Missing native swamp tree");}
 static void wood()throws Exception{
  for(int task:new int[]{814,828}){Native950QuestTestFixture f=new Native950QuestTestFixture("diarywood",new WorldTile(task==924?3219:3217,3258,0));try{
   f.level(Skills.WOODCUTTING,99);f.give(1359,1);WorldObject tree=task==814?swamp(f):Native950AchievementRegionalCraftAcceptance.object(38616,3235,3232,0);int log=task==814?1511:1519;
   f.approach(tree);f.run(2);f.objectClick(tree,1,tree.getId());for(int n=0;n<300&&f.amount(log)==0;n++)f.run(1);f.player.getActionManager().forceStop();
   check(f.amount(log)>0&&done(f,task),"Actual authored tree chop earns "+task);f=f.relog("wood-save");check(done(f,task),"Tree task persists "+task);
  }finally{f.close();}}
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{wood();fire(843,1515,3228,3214,2);fire(924,1513,2725,3485,0);return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementForestryAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

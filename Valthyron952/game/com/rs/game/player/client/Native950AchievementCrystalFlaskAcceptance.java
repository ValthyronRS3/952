package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual crystal sandstone, paired-cache glass machine, flask and grand ranging production. */
public final class Native950AchievementCrystalFlaskAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static int step(Native950QuestTestFixture f,int n){return Native950AchievementRegionalChainsAcceptance.progress(f,651,n);}
 static boolean done(Native950QuestTestFixture f){return Native950AchievementRegionalChainsAcceptance.done(f,651);}
 static void make(Native950QuestTestFixture f,int skill,int out){Native950AchievementProductionChainsAcceptance.make(f,skill,out);checks+=2;}
 static void run()throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("crystal-task",3217,3258);try{
   make(f,Skills.CRAFTING,32843);make(f,Skills.HERBLORE,32970);check(step(f,2)==0&&step(f,3)==0,"Outside Prif production excluded");
   WorldObject rock=Native950AchievementRegionalCraftAcceptance.object(113013,2144,3353,1);f.approach(rock);f.clearInventory();f.give(1275,1);f.run(2);f.level(Skills.MINING,80);f.objectClick(rock,1,112696);f.run(80);check(f.amount(32847)==0&&step(f,0)==0,"Underlevel crystal mining excluded");f.level(Skills.MINING,99);
   f.objectClick(rock,1,112696);for(int n=0;n<1800&&f.amount(32847)==0;n++)f.run(1);check(f.amount(32847)>0&&step(f,0)==1,"Encrypted crystal rock delivers sandstone and stage");f.player.getActionManager().forceStop();f=f.relog("crystal-half");check(step(f,0)==1&&!done(f),"Partial mining stage persists");
   WorldObject machine=Native950AchievementRegionalCraftAcceptance.object(94067,2139,3350,1);f.approach(machine);f.run(2);Native950Production.Recipe glass=Native950AchievementRegionalCraftAcceptance.recipe(Skills.CRAFTING,32845);
   Native950AchievementRegionalSkillAcceptance.refuse(f);Native950Crafting.startStation(f.player,machine,glass,1);f.run(16);check(f.amount(32845)==0&&step(f,1)==0,"Refused machine conversion excluded");f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950Crafting.startStation(f.player,machine,glass,1),"Native robust glass machine starts");f.run(8);check(step(f,1)==0,"Machine stage waits for full batch duration");f.run(8);check(f.amount(32845)>0&&step(f,1)==1,"Committed glass machine stage");
   make(f,Skills.CRAFTING,32843);check(step(f,2)==1&&!done(f),"Glassblown crystal flask stage still needs mixing");make(f,Skills.HERBLORE,32970);check(done(f),"All four actual Prif stages complete");f=f.relog("crystal-done");check(done(f),"Full crystal checklist persists");
  }finally{f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementCrystalFlaskAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

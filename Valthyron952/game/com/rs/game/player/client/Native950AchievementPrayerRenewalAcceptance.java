package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.player.*;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;
/** Actual Morytania herb/mushroom harvest and mixing from native recipes. Growth elapsed in fixture. */
public final class Native950AchievementPrayerRenewalAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f){return Native950AchievementRegionalChainsAcceptance.done(f,889);}
 static int step(Native950QuestTestFixture f,int n){return Native950AchievementRegionalChainsAcceptance.progress(f,889,n);}
 static void make(Native950QuestTestFixture f,int out){Native950AchievementProductionChainsAcceptance.make(f,Skills.HERBLORE,out);checks+=2;}
 static void harvest(Native950QuestTestFixture f,WorldObject o,int seed){f.clearInventory();f.give(952,1);f.approach(o);Native950Farming.Crop c=Native950Farming.crop(seed);Native950AchievementFarmActionsAcceptance.mature(f,o,c);check(Native950Farming.harvest(f.player,o),"Actual native crop harvesting starts "+seed);f.run(8);f.player.getActionManager().forceStop();check(f.amount(c.produce)>0,"Actual crop delivered "+seed);}
 static void run()throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("renewal-task",3217,3258);try{
   make(f,21628);make(f,21632);check(step(f,2)==0&&step(f,3)==0,"Outside mixing excluded");
   WorldObject herb=Native950AchievementRegionalCraftAcceptance.object(8153,3605,3529,0),mush=Native950AchievementRegionalCraftAcceptance.object(8337,3451,3472,0);f.clearInventory();f.give(952,1);f.approach(herb);Native950AchievementFarmActionsAcceptance.mature(f,herb,Native950Farming.crop(21621));
   Native950AchievementRegionalSkillAcceptance.refuse(f);Native950Farming.harvest(f.player,herb);f.run(8);check(step(f,0)==0,"Refused fellstalk harvest excluded");f.player.getControlerManager().removeControlerWithoutCheck();
   harvest(f,herb,21621);check(step(f,0)==1&&!done(f),"Port Phasmatys fellstalk stage");f=f.relog("renewal-half");harvest(f,mush,21620);check(step(f,1)==1,"Canifis morchella stage");
   make(f,21624);make(f,21628);check(step(f,2)==1&&!done(f),"Native unfinished fellstalk potion stage");make(f,21632);check(done(f),"All four local farming/mixing stages complete");f=f.relog("renewal-done");check(done(f),"Prayer renewal checklist persists");
  }finally{f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementPrayerRenewalAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.player.*;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;
/** Full regional crossbow chain from real cooking, spinning, fletching and a complete Smithing project. */
public final class Native950AchievementBaneCrossbowAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f){return Native950AchievementRegionalChainsAcceptance.done(f,507);}
 static int step(Native950QuestTestFixture f,int n){return Native950AchievementRegionalChainsAcceptance.progress(f,507,n);}
 static void make(Native950QuestTestFixture f,int skill,int out){Native950AchievementProductionChainsAcceptance.make(f,skill,out);checks+=2;}
 static void run()throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("bane-bow",3217,3258);try{
   make(f,Skills.FLETCHING,63313);check(step(f,6)==0,"Outside final crossbow excluded");
   WorldObject range=Native950AchievementRegionalCraftAcceptance.object(2728,2566,3104,0);Native950AchievementProductionChainsAcceptance.cook(f,range,2132,9436);check(step(f,1)==1&&!done(f),"Actual Yanille sinew stage");f=f.relog("sinew-half");
   WorldObject wheel=Native950AchievementRegionalCraftAcceptance.object(8748,2731,3278,0);f.approach(wheel);f.run(2);Native950Production.Recipe spin=Native950AchievementRegionalCraftAcceptance.recipe(Skills.CRAFTING,9438);check(Native950Crafting.startStation(f.player,wheel,spin,1),"Actual Witchaven wheel spins saved sinew");f.run(10);check(f.amount(9438)==1&&step(f,2)==1,"Crossbow string from native spinning");
   make(f,Skills.FLETCHING,25483);check(step(f,3)==1,"Magic log stock stage");
   WorldObject anvil=Native950AchievementRegionalCraftAcceptance.object(113258,2613,3078,0);Native950Production.Recipe limbs=Native950Smithing.recipeFor(63365);check(limbs!=null,"Current bane limbs project exists");f.approach(anvil);Native950AchievementRegionalCraftAcceptance.supply(f,limbs);f.give(2347,1);f.run(2);
   Native950AchievementRegionalSkillAcceptance.refuse(f);Native950Smithing.startStation(f.player,anvil,limbs,1);f.run(10);check(step(f,4)==0&&f.amount(63365)==0,"Refused unfinished Smithing project earns no stage");f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950Smithing.startStation(f.player,anvil,limbs,1),"Full actual bane limbs project starts");for(int n=0;n<1800&&f.amount(63365)==0;n++)f.run(1);check(f.amount(63365)==1&&step(f,4)==1,"Completed project earns limbs stage");f=f.relog("limbs-half");
   make(f,Skills.FLETCHING,63377);check(step(f,5)==1&&!done(f),"Unstrung assembly still requires crossbow string");make(f,Skills.FLETCHING,63313);check(done(f),"Six native steps across Witchaven and Yanille complete");f=f.relog("bane-done");check(done(f),"Crossbow checklist persists");
  }finally{f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementBaneCrossbowAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

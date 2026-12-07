package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual guild pie, Varrock smithing/fletching and City of Um overload recipes. */
public final class Native950AchievementProductionPlacesAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f,int t){return Native950AchievementRegionalChainsAcceptance.done(f,t);}
 static int progress(Native950QuestTestFixture f,int t,int s){return Native950AchievementRegionalChainsAcceptance.progress(f,t,s);}
 static void make(Native950QuestTestFixture f,int skill,int out){Native950AchievementProductionChainsAcceptance.make(f,skill,out);checks+=2;}
 static void run()throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("summer-pie",3217,3258);try{
   make(f,Skills.COOKING,1953);check(progress(f,993,1)==0,"Outside guild pastry excluded");
   WorldObject range=Native950AchievementRegionalCraftAcceptance.object(24283,3143,3453,1);Native950AchievementProductionChainsAcceptance.cook(f,range,7216,7218);check(!done(f,993),"Successful bake before preparation cannot award");
   make(f,Skills.COOKING,1953);check(progress(f,993,1)==1,"Guild dough step");make(f,Skills.COOKING,2315);check(progress(f,993,2)==1,"Guild pie shell step");f=f.relog("summer-half");
   for(int out:new int[]{7212,7214,7216})make(f,Skills.COOKING,out);check(progress(f,993,3)==1&&!done(f,993),"Fully filled unbaked pie still requires bake");
   Native950AchievementProductionChainsAcceptance.cook(f,range,7216,7218);check(done(f,993),"Guild scratch pie completes");f=f.relog("summer-done");check(done(f,993),"All guild pie stages persist");
  }finally{f.close();}
  f=Native950AchievementProductionChainsAcceptance.fixture("bane-bolts",3217,3258);try{
   make(f,Skills.FLETCHING,63299);check(progress(f,995,1)==0,"Outside Varrock batch excluded");
   Native950Production.Recipe r=Native950Smithing.recipeFor(63351);check(r!=null&&r.produced()[0].getAmount()>=10,"Bane smithing recipe outputs ten");WorldObject anvil=Native950AchievementRegionalCraftAcceptance.object(113258,3228,3436,0);
   f.approach(anvil);Native950AchievementRegionalCraftAcceptance.supply(f,r);f.give(2347,1);f.run(2);check(Native950Smithing.startStation(f.player,anvil,r,1),"Actual full bane bolt project");for(int t=0;t<1800&&f.amount(63351)==0;t++)f.run(1);
   check(f.amount(63351)>=10&&progress(f,995,0)==1&&!done(f,995),"Completed whole project earns only Smithing stage");f=f.relog("bane-half");make(f,Skills.FLETCHING,63299);check(f.amount(63299)==10&&done(f,995),"Real ten-bolt fletching batch completes");f=f.relog("bane-done");check(done(f,995),"Bane bolt task persists");
  }finally{f.close();}
  f=Native950AchievementProductionChainsAcceptance.fixture("um-overload",3217,3258);try{
   make(f,Skills.HERBLORE,15333);check(!done(f,3460),"Outside Um overload excluded");f.move(1140,1780,1);f.run(2);make(f,Skills.HERBLORE,15333);check(!done(f,3460),"Nearby Um street excluded");
   WorldObject bar=Native950AchievementRegionalCraftAcceptance.object(126784,1124,1771,1),dart=Native950AchievementRegionalCraftAcceptance.object(127286,1130,1769,1);check(bar!=null&&dart!=null,"Verified actual Last Call map anchors");
   f.move(1128,1770,1);f.run(2);Native950Production.Recipe r=Native950AchievementRegionalCraftAcceptance.recipe(Skills.HERBLORE,15333);Native950AchievementRegionalCraftAcceptance.supply(f,r);Native950AchievementRegionalSkillAcceptance.refuse(f);f.player.getActionManager().setAction(new Native950ProductionAction(r,1));f.run(10);check(!done(f,3460)&&f.amount(15333)==0,"Refused pub overload earns nothing");f.player.getControlerManager().removeControlerWithoutCheck();
   make(f,Skills.HERBLORE,15333);check(done(f,3460),"Committed Last Call overload earns task");f=f.relog("um-done");check(done(f,3460),"Um overload task persists");
  }finally{f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementProductionPlacesAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

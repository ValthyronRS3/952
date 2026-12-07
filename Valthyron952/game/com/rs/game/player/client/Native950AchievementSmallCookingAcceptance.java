package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real spider assembly/cooking and mapped sulphur pit, including refusals and save/relog. */
public final class Native950AchievementSmallCookingAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f,int t){return Native950AchievementRegionalChainsAcceptance.done(f,t);}
 static void assemble(Native950QuestTestFixture f,boolean refuse){
  f.clearInventory();f.give(6291,1);f.give(6305,1);f.run(2);if(refuse)Native950AchievementRegionalSkillAcceptance.refuse(f);f.useItemOnItem(6291,6305);f.run(2);
  // SKILLS15 cooking: the pair skewers the spider at once. The 950 cache holds no production record or Make-X category for the
  // raw spider on stick 6293 (only the cooked 6297 has one), so the client has no production screen for it; the wiki describes a
  // direct use (Spider on stick (raw): "use the stick with the spider carcass"). The chat quantity menu this check pinned was a substitute.
  Native950ProductionMenu menu=f.player.getInterfaceManager().getNative950ProductionMenu();
  check(menu==null||!menu.isOpen(),"Encrypted item pair skewers the spider without a quantity menu");
  f.run(2);
 }
 static void run()throws Exception{
  Native950CookingAssets.verifyCacheBindings();
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("spider-cook",2710,3476);try{
   assemble(f,true);check(f.amount(6293)==0&&!done(f,750),"Refused assembly earns no output or achievement");f.player.getControlerManager().removeControlerWithoutCheck();
   assemble(f,false);check(f.amount(6293)==1&&f.amount(6291)==0&&f.amount(6305)==0&&!done(f,750),"Committed assembly consumes both inputs and still needs cooking");
   WorldObject range=Native950AchievementRegionalCraftAcceptance.object(24283,3143,3453,1),fire=Native950AchievementRegionalCraftAcceptance.object(2724,2711,3476,0);
   f.approach(range);check(!Native950Cooking.start(f.player,range,6293,6297,1),"Spider cannot cook on range");f.run(10);check(!done(f,750)&&f.amount(6293)==1,"Wrong station retains raw spider");
   f.approach(fire);f.level(Skills.COOKING,15);check(!Native950Cooking.start(f.player,fire,6293,6297,1),"Level 15 cannot cook spider");f.level(Skills.COOKING,99);
   Native950AchievementRegionalSkillAcceptance.refuse(f);Native950Cooking.start(f.player,fire,6293,6297,1);f.run(10);check(!done(f,750)&&f.amount(6297)==0,"Refused cooking cannot award");f.player.getControlerManager().removeControlerWithoutCheck();
   Native950AchievementProductionChainsAcceptance.cook(f,fire,6293,6297);check(done(f,750),"Real unburnt spider earns task");f=f.relog("spider-done");check(done(f,750),"Spider award persists");
  }finally{f.close();}
  f=Native950AchievementProductionChainsAcceptance.fixture("pit-shark",2710,3476);try{
   WorldObject fire=Native950AchievementRegionalCraftAcceptance.object(2724,2711,3476,0),pit=Native950AchievementRegionalCraftAcceptance.object(9374,2406,5065,0);
   Native950AchievementProductionChainsAcceptance.cook(f,fire,383,385);check(!done(f,778),"Ordinary fire shark excluded");
   f.approach(pit);f.clearInventory();f.give(383,1);f.run(2);Native950AchievementRegionalSkillAcceptance.refuse(f);Native950Cooking.start(f.player,pit,383,385,1);f.run(10);check(!done(f,778)&&f.amount(385)==0,"Refused pit shark excluded");f.player.getControlerManager().removeControlerWithoutCheck();
   Native950AchievementProductionChainsAcceptance.cook(f,pit,383,385);check(done(f,778),"Mapped sulphur pit shark earns task");f=f.relog("pit-done");check(done(f,778),"Pit shark award persists");
  }finally{f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementSmallCookingAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.WorldTile;import com.rs.game.player.Skills;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;

/** Durable faction reputation from accepted seal exchanges; 59/60 combat-level boundary. */
public final class Native950AchievementHeartReputationAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static boolean done(Native950QuestTestFixture f,int task){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,task);}
 static void run()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("heart-rep",new WorldTile(3197,6936,1));try{
   int[] tasks={1683,1680,1682,1681};
   for(int faction=0;faction<4;faction++){
    int own=Native950HeartLoot.SEALS[faction],enemy=Native950HeartLoot.SEALS[(faction+1)%4];f.clearInventory();f.give(own,400);Native950BSysHeartOfGielinor.handIn(f.player,faction,own);check(Native950BSysHeartOfGielinor.reputation(f.player,faction)==0&&f.amount(own)==400,"Own-faction seals cannot earn reputation");
    f.clearInventory();f.give(enemy,399);Native950AchievementRegionalSkillAcceptance.refuse(f);Native950BSysHeartOfGielinor.handIn(f.player,faction,enemy);check(f.amount(enemy)==399&&!done(f,tasks[faction]),"Refused seal exchange earns nothing");f.player.getControlerManager().removeControlerWithoutCheck();
    Native950BSysHeartOfGielinor.handIn(f.player,faction,enemy);check(f.amount(enemy)==0&&Native950BSysHeartOfGielinor.reputation(f.player,faction)==1995&&!done(f,tasks[faction]),"1995 is below maximum");
    f=f.relog("rep-half");check(Native950BSysHeartOfGielinor.reputation(f.player,faction)==1995&&!done(f,tasks[faction]),"Partial reputation restores");f.give(enemy,1);Native950BSysHeartOfGielinor.handIn(f.player,faction,enemy);check(done(f,tasks[faction])&&Native950BSysHeartOfGielinor.reputation(f.player,faction)==2000,"Final earned seal unlocks faction task");
    check(done(f,1679)==(faction==3),"All four faction maxima required for composite");
   }
   f=f.relog("rep-done");for(int task:tasks)check(done(f,task),"All faction achievements restored");check(done(f,1679),"Composite restored");
   for(int skill=0;skill<Skills.SKILL_NAME.length;skill++)f.level(skill,1);for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS})f.level(skill,52);
   check(f.player.getSkills().getCombatLevelWithSummoning()==59&&!done(f,1742),"Combat59 cannot complete On the Warpath");for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS})f.level(skill,53);
   check(f.player.getSkills().getCombatLevelWithSummoning()==60&&done(f,1742),"Combat60 completes On the Warpath");f=f.relog("combat-save");check(done(f,1742),"Combat level source restores on relog");
  }finally{f.close();}
  System.out.println("PASS Native950AchievementHeartReputationAcceptance: "+checks+" checks");
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

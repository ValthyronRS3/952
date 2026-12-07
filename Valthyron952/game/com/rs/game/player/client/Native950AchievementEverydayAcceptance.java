package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual encrypted eat/equip/spell actions, accepted life rescues, refusals and in-memory full saves. */
public final class Native950AchievementEverydayAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f,int t){return Native950AchievementRegionalChainsAcceptance.done(f,t);}
 static int progress(Native950QuestTestFixture f,int t,int step){return Native950AchievementRegionalChainsAcceptance.progress(f,t,step);}
 static Native950QuestTestFixture fixture(String name)throws Exception{return Native950AchievementProductionChainsAcceptance.fixture(name,3217,3258);}
 static void eat(Native950QuestTestFixture f,int id){f.clearInventory();f.give(id,1);f.run(2);f.player.addFoodDelay(-com.rs.utils.Utils.currentTimeMillis());f.itemOption(f.slot(id),1);f.run(2);}
 static void food()throws Exception{
  Native950QuestTestFixture f=fixture("spud-sample");try{
   f.give(6701,1);f.run(2);Native950AchievementRegionalSkillAcceptance.refuse(f);f.itemOption(f.slot(6701),1);f.run(2);
   check(f.amount(6701)==1&&progress(f,341,0)==0,"Refused potato preserves input and checklist");f.player.getControlerManager().removeControlerWithoutCheck();
   eat(f,1942);check(progress(f,341,0)==0,"Raw potato is not baked potato");
   for(int i=0;i<7;i++){eat(f,Native950AchievementEveryday.POTATOES[i]);check(f.amount(Native950AchievementEveryday.POTATOES[i])==0&&progress(f,341,i)==1,"Each actual potato eaten credits its own bit "+i);if(i==2){check(!done(f,341),"Three samples cannot complete seven");f=f.relog("potato-half");check(progress(f,341,2)==1&&!done(f,341),"Partial samples survive save");}}
   check(done(f,341),"All seven samples complete");f=f.relog("potato-done");check(done(f,341),"Full sample achievement persists");
  }finally{f.close();}
 }
 static void wear(Native950QuestTestFixture f,int id){Native950AchievementShopsAcceptance.wear(f,id);}
 static void remove(Native950QuestTestFixture f,int slot,int id){check(Native950EquipmentActions.remove(f.player,Native950Skilling.containers(f.player),slot,id).accepted,"Native clothing removal accepted");f.run(2);}
 static void clothing()throws Exception{
  Native950QuestTestFixture f=fixture("desert-gear");try{
   for(int id:new int[]{1833,1835,1837}){f.give(id,1);wear(f,id);}check(!done(f,509),"Full set outside desert excluded");f.move(3300,3100,0);f.run(2);check(!done(f,509),"Entering desert alone is not an equip transaction");
   remove(f,Equipment.SLOT_FEET,1837);Native950AchievementRegionalSkillAcceptance.refuse(f);wear(f,1837);check(!done(f,509)&&f.amount(1837)==1,"Refused final clothing equip excluded");f.player.getControlerManager().removeControlerWithoutCheck();
   f=f.relog("gear-half");check(!done(f,509)&&f.amount(1837)==1,"Partial equipment state persists");wear(f,1837);check(done(f,509)&&f.amount(1837)==0,"Accepted final piece in desert completes full set");f=f.relog("gear-done");check(done(f,509),"Desert clothing persists");
  }finally{f.close();}
 }
 static void supplies(Native950QuestTestFixture f,int vessel,boolean runes){f.clearInventory();f.give(vessel,1);if(runes){f.give(555,3);f.give(554,1);f.give(9075,1);}f.run(2);}
 static void humidify(Native950QuestTestFixture f){f.button(1461,1,1,Native950MagicSkills11Acceptance.slot(Native950LunarSpells.HUMIDIFY),-1);f.run(2);}
 static void water()throws Exception{
  Native950QuestTestFixture f=fixture("skin-water");try{
   Native950AchievementTeleportAcceptance.hud(f);Native950MagicBooks.setBook(f.player,Native950MagicBooks.LUNAR);f.run(2);supplies(f,1831,true);humidify(f);check(f.amount(1823)==1&&!done(f,531),"Actual waterskin filled outside desert is excluded");f.move(3300,3100,0);f.run(2);
   supplies(f,229,true);humidify(f);check(f.amount(227)==1&&!done(f,531),"Successful vial fill in desert does not count");
   supplies(f,1831,false);humidify(f);check(f.amount(1831)==1&&!done(f,531),"Missing runes cannot award");
   supplies(f,1831,true);f.level(Skills.MAGIC,67);humidify(f);check(f.amount(1831)==1&&!done(f,531),"Underlevel cast excluded");f.level(Skills.MAGIC,99);
   Native950AchievementRegionalSkillAcceptance.refuse(f);humidify(f);check(f.amount(1831)==1&&!done(f,531),"Refused spell exchange excluded");f.player.getControlerManager().removeControlerWithoutCheck();humidify(f);
   check(f.amount(1823)==1&&f.amount(1831)==0&&f.amount(9075)==0&&done(f,531),"Paid desert Humidify commits skin, runes and achievement");f=f.relog("water-done");check(done(f,531),"Waterskin achievement persists");
  }finally{f.close();}
 }
 static void life()throws Exception{
  Native950QuestTestFixture f=fixture("life-count");try{
   Native950DeathLedger.binding(f.player,true);f.give(Native950LifeSigns.PORTENT,1);f.player.setHitpoints(0);f.player.setCanPvp(true);
   check(!Native950LifeSigns.revive(f.player,1000)&&progress(f,351,0)==0&&f.amount(Native950LifeSigns.PORTENT)==1,"PvP refuses rescue and progress");f.player.setCanPvp(false);
   Native950AchievementRegionalSkillAcceptance.refuse(f);check(!Native950LifeSigns.revive(f.player,1000)&&progress(f,351,0)==0,"Controller-refused rescue excluded");f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950LifeSigns.revive(f.player,1000)&&progress(f,351,0)==1,"Accepted native rescue increments count");check(!Native950LifeSigns.revive(f.player,1000)&&progress(f,351,0)==1,"Duplicate rescue cannot increment");
   f.give(Native950LifeSigns.PORTENT,1);f.player.setHitpoints(0);check(!Native950LifeSigns.revive(f.player,1001)&&f.amount(Native950LifeSigns.PORTENT)==1&&progress(f,351,0)==1,"Shared cooldown blocks premature rescue");f.player.setHitpoints(100);
   long time=1000;
   for(int n=2;n<=49;n++){time+=Native950LifeSigns.COOLDOWN_MILLIS;if(f.amount(Native950LifeSigns.PORTENT)==0)f.give(Native950LifeSigns.PORTENT,1);f.player.setHitpoints(0);check(Native950LifeSigns.revive(f.player,time)&&progress(f,351,0)==n,"Each accepted rescue counts once "+n);}
   check(!done(f,351),"Forty-nine rescues cannot complete fifty");f=f.relog("life-half");Native950DeathLedger.binding(f.player,true);check(progress(f,351,0)==49&&!done(f,351),"Counter survives partial save");
   f.player.getEquipment().getItems().set(Equipment.SLOT_POCKET,new Item(Native950LifeSigns.SIGN));f.player.setHitpoints(0);time+=Native950LifeSigns.COOLDOWN_MILLIS;check(Native950LifeSigns.revive(f.player,time)&&f.player.getEquipment().getItem(Equipment.SLOT_POCKET)==null&&done(f,351),"Equipped sign supplies fiftieth accepted rescue");f=f.relog("life-done");check(done(f,351)&&progress(f,351,0)==50,"Full life achievement persists");
  }finally{f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{food();clothing();water();life();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementEverydayAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

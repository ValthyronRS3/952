package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Mapped altar clicks, current-cache tiered prayer toggles and committed offerings. */
public final class Native950AchievementAltarsAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f,int t){return Native950AchievementRegionalChainsAcceptance.done(f,t);}
 static WorldObject object(int id,int x,int y){return Native950AchievementRegionalCraftAcceptance.object(id,x,y,0);}
 static void pray(Native950QuestTestFixture f,WorldObject o,int child){f.player.unlock();f.approach(o);f.run(2);f.objectClick(o,1,child);f.run(4);f.player.unlock();}
 static void run()throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("altar-use",2527,3287);try{
   pray(f,object(34616,2614,3307),34616);check(!done(f,450),"East Ardougne church excluded");
   WorldObject west=object(34616,2528,3287);f.move(3217,3258,0);f.run(2);check(!Native950Prayer.recharge(f.player,west)&&!done(f,450),"Distant altar refused");pray(f,west,34616);check(done(f,450),"Encrypted West Ardougne altar use");
   WorldObject port=object(39842,2995,3177);f.player.getPrayer().setPrayerpoints(990);pray(f,port,39842);check(!done(f,664),"Full Port Sarim points do not recharge");f.player.getPrayer().setPrayerpoints(500);pray(f,port,39842);check(done(f,664)&&f.player.getPrayer().getPrayerpoints()==990,"Accepted actual recharge");
   pray(f,Native950AchievementRegionalCraftAcceptance.object(19145,2749,3496,1),19145);check(!done(f,905),"Camelot altar excluded");pray(f,object(409,2694,3462),409);check(done(f,905),"Seers church altar use");f=f.relog("altars-done");for(int t:new int[]{450,664,905})check(done(f,t),"Simple altar award persists "+t);
  }finally{f.close();}
  f=Native950AchievementProductionChainsAcceptance.fixture("mystic-altar",3244,3206);try{
   WorldObject lum=object(118321,3245,3206);pray(f,lum,36972);check(!done(f,841),"Inactive prayer excluded");
   f.level(Skills.PRAYER,44);f.button(1458,40,1,6,-1);f.run(3);check(f.player.getPrayer().usingPrayer(0,6),"Encrypted Mystic Lore tier enabled");pray(f,lum,36972);check(!done(f,841),"Mystic Lore below 45 excluded");
   f.level(Skills.PRAYER,45);pray(f,object(34616,2528,3287),34616);check(!done(f,841),"Active Mystic Might at wrong altar excluded");pray(f,lum,36972);check(done(f,841),"Current-cache Mystic Might tier at Lumbridge altar");f=f.relog("mystic-done");check(done(f,841),"Mystic award persists");
  }finally{f.close();}
  f=Native950AchievementProductionChainsAcceptance.fixture("split-altar",3180,5705);try{
   WorldObject zaros=object(47120,3181,5705);pray(f,zaros,47120);check(!done(f,994),"Inactive Soul Split excluded");
   f.player.getPrayer().setPrayerBook(true);f.player.getPrayer().setPrayerpoints(990);f.button(1458,40,1,35,-1);f.run(3);check(f.player.getPrayer().usingPrayer(1,30),"Encrypted Soul Split enabled");pray(f,zaros,47120);check(done(f,994),"Soul Split pray alternative completes");f=f.relog("split-done");check(done(f,994),"Soul Split award persists");
  }finally{f.close();}
  for(int[] xy:new int[][]{{3239,3608},{2947,3820}}){f=Native950AchievementProductionChainsAcceptance.fixture("chaos-bones",xy[0]-1,xy[1]);try{
   WorldObject chaos=object(122374,xy[0],xy[1]);pray(f,chaos,122374);check(!done(f,998),"Recharge does not earn bone offering");
   f.approach(chaos);f.clearInventory();f.give(20264,1);f.run(2);check(Native950Prayer.startAltar(f.player,chaos,20264,1),"Actual impious ashes offered");f.run(12);check(f.amount(20264)==0&&!done(f,998),"Committed ash offering excluded");
   f.give(526,1);f.run(2);Native950AchievementRegionalSkillAcceptance.refuse(f);Native950Prayer.startAltar(f.player,chaos,526,1);f.run(12);check(!done(f,998)&&f.amount(526)==1,"Refused bone retains input without award");f.player.getControlerManager().removeControlerWithoutCheck();
   double before=f.xp(Skills.PRAYER);check(Native950Prayer.startAltar(f.player,chaos,526,1),"Native bone offering begins");f.run(12);check(done(f,998)&&f.amount(526)==0&&f.xp(Skills.PRAYER)>before,"Committed bone offering earns task");f=f.relog("chaos-done");check(done(f,998),"Bone offering persists");
  }finally{f.close();}}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementAltarsAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

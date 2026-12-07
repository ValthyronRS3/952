package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementRegionalCraftAcceptance {
 static int checks;
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);checks++;}
 static boolean done(Native950QuestTestFixture f,int task){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,task);}
 static WorldObject object(int id,int x,int y,int plane){for(WorldObject o:World.getRegion(new WorldTile(x,y,plane).getRegionId(),true).getAllObjects())if(o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==plane)return o;throw new AssertionError("Missing station "+id);}
 static Native950Production.Recipe recipe(int skill,int product){for(Native950Production.Recipe r:skill==Skills.CRAFTING?Native950Crafting.recipes():Native950Production.recipes())if(r.skill==skill)if(r.produced().length>0&&r.produced()[0].getId()==product)return r;throw new AssertionError("Missing recipe "+product);}
 static void supply(Native950QuestTestFixture f,Native950Production.Recipe r){f.clearInventory();for(Item i:r.consumed())f.give(i.getId(),i.getAmount());for(int id:r.tools())if(f.amount(id)==0)f.give(id,1);}
 static void high(Native950QuestTestFixture f){for(int skill=0;skill<Skills.SKILL_NAME.length;skill++)f.level(skill,99);}
 static void stations()throws Exception{
  int[][] rows={{667,5376,85047,3031,3294,0},{806,20053,3198,3093,3284,0},{835,1714,113261,3226,3256,0},{646,20762,94179,2281,3348,1}};
  for(int[] row:rows){Native950QuestTestFixture f=new Native950QuestTestFixture("craftdiary",new WorldTile(row[3],row[4]-2,row[5]));try{
   high(f);Native950Production.Recipe r=recipe(Skills.CRAFTING,row[1]);WorldObject o=object(row[2],row[3],row[4],row[5]);f.approach(o);supply(f,r);f.run(2);
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
   Native950Crafting.startStation(f.player,o,r,1);f.run(8);check(!done(f,row[0])&&f.amount(row[1])==0,"Refused station recipe cannot award "+row[0]);f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950Crafting.startStation(f.player,o,r,1),"Native station admits recipe "+row[0]+" "+r.refusal(f.player));f.run(8);check(f.amount(row[1])==1&&done(f,row[0]),"Committed station action earns "+row[0]);
   f=f.relog("craft-save");check(done(f,row[0]),"Station task persists "+row[0]);
  }finally{f.close();}}
  Native950QuestTestFixture f=new Native950QuestTestFixture("potdiary",new WorldTile(3086,3410,0));try{
   high(f);WorldObject wheel=object(2642,3087,3410,0),oven=object(11601,3084,3407,0);Native950Production.Recipe raw=recipe(Skills.CRAFTING,1791),fired=recipe(Skills.CRAFTING,1923);
   f.approach(wheel);supply(f,raw);f.run(2);check(Native950Crafting.startStation(f.player,wheel,raw,1),"Make raw bowl");f.run(8);check(f.amount(1791)==1&&!done(f,944),"One bowl step cannot complete task");
   f=f.relog("bowl-half");f.approach(oven);f.run(2);check(Native950Crafting.startStation(f.player,oven,fired,1),"Fire saved raw bowl: "+fired.label+" / "+fired.refusal(f.player)+" / station="+Native950Crafting.inReach(f.player,oven));f.run(8);check(f.amount(1923)==1&&done(f,944),"Both actual pottery stations complete task");
  }finally{f.close();}
 }
 static void portable()throws Exception{
  int[][] rows={{844,Skills.CRAFTING,3327},{866,Skills.HERBLORE,7662}};
  for(int[] row:rows){Native950QuestTestFixture f=new Native950QuestTestFixture("morycraft",new WorldTile(3217,3258,0));try{
   high(f);Native950Production.Recipe r=recipe(row[1],row[2]);supply(f,r);check(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Actual outside recipe starts "+row[0]+" "+r.refusal(f.player));f.run(8);check(f.amount(row[2])>0&&!done(f,row[0]),"Outside region cannot award "+row[0]);
   f.move(3608,3520,0);f.run(2);supply(f,r);check(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Inside native recipe starts "+row[0]);f.run(8);check(f.amount(row[2])>0&&done(f,row[0]),"Actual Morytania production earns "+row[0]);
   f=f.relog("mory-save");check(done(f,row[0]),"Morytania task persists "+row[0]);
  }finally{f.close();}}
 }
 static void rellekka()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("relcraft",new WorldTile(2618,3664,0));try{
   high(f);Native950Production.Recipe r=recipe(Skills.CRAFTING,229);
   for(int n=0;n<3;n++){supply(f,r);check(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Native glassblowing starts");f.run(8);check(done(f,709)==(n==2),"Three successful vials required "+n);if(n==1)f=f.relog("vial-half");}
   WorldObject churn=object(10093,2674,3667,0);f.approach(churn);f.clearInventory();f.give(1927,1);f.run(2);check(Native950Churning.start(f.player,churn,18789,1),"Actual Rellekka cheese churning starts");f.run(12);check(f.amount(18789)==1&&done(f,712),"Successful churn earns Fremmental");
   f=f.relog("rel-save");check(done(f,709)&&done(f,712),"Both Rellekka tasks persist");
  }finally{f.close();}
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{stations();portable();rellekka();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementRegionalCraftAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

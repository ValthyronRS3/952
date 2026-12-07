package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementRuneDiaryAcceptance {
 static int checks;
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);checks++;}
 static WorldObject altar(int id,int x,int y){
  for(int rx=(x-64)>>6;rx<=(x+64)>>6;rx++)for(int ry=(y-64)>>6;ry<=(y+64)>>6;ry++){
   java.util.List<WorldObject> objects=World.getRegion((rx<<8)|ry,true).getAllObjects();if(objects==null)continue;
   for(WorldObject o:objects)if(o.getId()==id)return o;
  }throw new AssertionError("Missing authored altar "+id);
 }
 static boolean done(Native950QuestTestFixture f,int task){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,task);}
 static void craft(Native950QuestTestFixture f,WorldObject o,int essence){f.clearInventory();f.give(7936,essence);f.approach(o);f.run(2);f.objectClick(o,1,o.getId());f.run(6);}
 static void run()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("runediary",new WorldTile(2208,4830,0));
  try{
   f.level(Skills.RUNECRAFTING,99);WorldObject death=altar(2488,2208,4830);
   craft(f,death,20);check(f.amount(560)>0&&!done(f,618),"Twenty essence without death tiara cannot award");
   f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(5547));
   craft(f,death,19);check(f.amount(560)>0&&!done(f,618),"Nineteen pure essence fails even with multiplied output");
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
   craft(f,death,20);check(f.amount(7936)==20&&!done(f,618),"Refused essence transaction earns nothing");
   f.player.getControlerManager().removeControlerWithoutCheck();craft(f,death,20);check(f.amount(7936)==0&&done(f,618),"Twenty consumed pure essence and actual death tiara award");
   f=f.relog("rune-save");check(done(f,618),"Death task survives codec/relog");
   WorldObject mind=altar(2479,2793,4827);f.approach(mind);f.run(2);f.clearInventory();f.give(5525,1);f.give(1448,1);
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
   f.useItemOnObject(1448,mind);f.run(3);check(!done(f,663)&&f.amount(1448)==1,"Refused tiara binding cannot award");
   f.player.getControlerManager().removeControlerWithoutCheck();f.useItemOnObject(1448,mind);f.run(3);check(f.amount(5529)==1&&done(f,663),"Encrypted talisman-on-mind-altar earns task");
   WorldObject ourania=altar(26847,3273,4861);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
   craft(f,ourania,1);check(f.amount(7936)==1&&!done(f,473),"Refused Ourania craft cannot award");
   f.player.getControlerManager().removeControlerWithoutCheck();craft(f,ourania,1);check(f.amount(7936)==0&&done(f,473),"Actual Ourania output earns task");
   f=f.relog("runes-save");check(done(f,473)&&done(f,618)&&done(f,663),"All three diary tasks persist together");
  }finally{f.close();}
  System.out.println("PASS Native950AchievementRuneDiaryAcceptance: "+checks+" checks");
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

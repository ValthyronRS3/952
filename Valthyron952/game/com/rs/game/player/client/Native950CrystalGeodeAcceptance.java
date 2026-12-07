package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

public final class Native950CrystalGeodeAcceptance {
 static int checks;
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  try{Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}
  System.out.println("PASS Native950CrystalGeodeAcceptance: "+checks+" full inventory, cycling, bank and stale custody checks");System.exit(0);
 }
 static void run(){IntUnaryOperator old=Native950CrystalGeodes.random;try{
  Native950CrystalGeodes.random=n->n-1;
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   for(int i=0;i<28;i++)f.player.getInventory().items.set(i,new Item(526));f.player.getInventory().items.set(0,new Item(29558));f.run(2);f.button(29558,1);f.drain();
   check(f.amount(29558)==0&&f.amount(1631)==1&&f.amount(526)==27,"Single Shatter replaces geode even with full backpack");
   f.clear();f.give(29558,3);f.run(2);f.button(29558,2);check(f.amount(29558)>0,"Shatter-all starts cycling instead of opening whole backpack synchronously");f.run(12);
   check(f.amount(29558)==0&&f.amount(1631)==3,"Encrypted Shatter-all finishes original batch");
   f.clear();f.give(29558,3);f.run(2);f.button(29558,2);f.input.walking();f.run(6);check(f.amount(29558)>0,"Walking cancels remaining geode cycle");
   f.drain();check(f.transport.terminalFailure()==null,"Native geode transport remains healthy");
  }
  try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
   f.seed(28,new Item(995,1));f.player.getInventory().items.set(0,new Item(29558));f.nextTick();f.nextTick();f.button(15,0,29558,8);f.nextTick();
   check(f.amount(29558)==0&&f.amount(1631)==1,"Actual bank backpack Shatter operation8 opens one geode");
   check(f.transport.terminalFailure()==null,"Bank Shatter transport healthy");
  }
  for(int mode=0;mode<3;mode++)try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;f.give(29558,1);final int m=mode;
   p.getControlerManager().startControler(new Controller(){boolean used;public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(!used){used=true;if(m==0)return false;if(m==1)p.getInventory().items.set(f.slot(29558),new Item(29558));if(m==2)Native950CrystalGeodes.open(p,f.slot(29558),()->true);}return true;}});
   boolean moved=Native950CrystalGeodes.open(p,f.slot(29558),()->true);
   check(mode==2?moved&&f.amount(29558)==0&&f.amount(1631)==1:!moved&&f.amount(29558)==1&&f.amount(1631)==0,"Controller callback preserves exact geode/reward custody "+mode);
  }
 }finally{Native950CrystalGeodes.random=old;}}
}

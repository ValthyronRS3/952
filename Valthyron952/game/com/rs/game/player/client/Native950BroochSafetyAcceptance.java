package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950BroochSafetyAcceptance {
 static int checks;static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));try{Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}System.out.println("PASS Native950BroochSafetyAcceptance: "+checks+" adversarial custody and encrypted capture checks");System.exit(0);}
 static void run()throws Exception{
  for(int mode=0;mode<6;mode++)try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;f.give(50464,1);f.give(20406,10);final int m=mode;
   p.getControlerManager().startControler(new Controller(){boolean used;public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(!used){used=true;switch(m){case 0:return false;case 1:p.getInventory().items.set(f.slot(50464),new Item(50464));break;case 2:p.getInventory().items.set(f.slot(20406),new Item(20406,10));break;case 3:Native950BroochAcceptance.stored(p,20406,7);break;case 4:p.setLocation(new WorldTile(p.getX()+1,p.getY(),p.getPlane()));break;case 5:Native950BroochOfTheGods.use(p,f.slot(50464),f.slot(20406));break;}}return true;}});
   boolean result=Native950BroochOfTheGods.use(p,f.slot(50464),f.slot(20406));check(mode==5?result&&f.amount(20406)==0&&Native950BroochOfTheGods.stored(p,20406)==10:!result&&f.amount(20406)==10&&Native950BroochOfTheGods.stored(p,20406)==(mode==3?7:0),"Storage callback cannot duplicate or lose empties "+mode);
  }
  for(int mode=0;mode<5;mode++)try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;Native950BroochAcceptance.wear(p);Native950BroochAcceptance.stored(p,20406,2);final int m=mode;
   p.getControlerManager().startControler(new Controller(){boolean used;public void start(){}public boolean canAddInventoryItem(int id,int n){if(!used){used=true;switch(m){case 0:return false;case 1:Native950BroochAcceptance.wear(p);break;case 2:Native950BroochAcceptance.stored(p,20406,3);break;case 3:p.getActionManager().setAction(new Native950GraceAcceptance.Hold());break;case 4:Native950BroochOfTheGods.activate(p,20406,20407);break;}}return true;}});
   boolean result=Native950BroochOfTheGods.activate(p,20406,20407);check(mode==4?result&&f.amount(20407)==1&&Native950BroochOfTheGods.stored(p,20406)==1:!result&&f.amount(20407)==0&&Native950BroochOfTheGods.stored(p,20406)==(mode==2?3:2),"Activation callback keeps shared storage and item atomic "+mode);
  }
  try(Native950QuestTestFixture f=new Native950QuestTestFixture("brooch-capture",new WorldTile(3200,3200,0))){
   Player p=f.player;Native950BroochAcceptance.wear(p);Native950DivineBlessing.random=bound->0;Native950GraceAcceptance.Hold action=new Native950GraceAcceptance.Hold();p.getActionManager().setAction(action);NPC npc=Native950DivineBlessing.spawn(p);f.run(2);f.sync();int material=Native950DivineBlessing.RARE.get(0);f.npcClick(npc,1);f.run(1);check(!Native950DivineBlessing.SPAWNS.containsKey(npc)&&Native950Invention.materials(p)[material]==4,"Encrypted Capture routes through NPC visibility and rewards components");check(p.getActionManager().getAction()==action,"Encrypted Capture does not cancel action");Native950DivineBlessing.random=com.rs.utils.Utils::random;
  }
 }
}

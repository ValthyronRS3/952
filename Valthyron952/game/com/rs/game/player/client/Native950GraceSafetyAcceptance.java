package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Adversarial synchronous controller callbacks must not spend a stale necklace/porter quote. */
public final class Native950GraceSafetyAcceptance {
 static int checks;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  try{Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}
  System.out.println("PASS Native950GraceSafetyAcceptance: "+checks+" stale confirmations and adversarial custody callbacks");System.exit(0);
 }
 static void run(){
  for(int mode=0;mode<7;mode++)try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;Native950GraceAcceptance.wear(p,100);f.give(51490,1);final int m=mode;
   p.getControlerManager().startControler(new Controller(){boolean used;public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(!used){used=true;
    switch(m){case 0:return false;case 1:p.getInventory().items.set(f.slot(51490),new Item(51490));break;case 2:Native950GraceAcceptance.wear(p,100);break;
     case 3:Native950FeatureState.put(p,223,new byte[]{1,0,2});break;case 4:p.getActionManager().setAction(new Native950GraceAcceptance.Hold());break;
     case 5:p.setLocation(new WorldTile(p.getX()+1,p.getY(),p.getPlane()));break;case 6:Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,false,false);break;}}
    return true;}});
   boolean moved=Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,false,false);
   if(mode==6)check(moved&&Native950GraceAcceptance.held(p)==150&&f.amount(51490)==0,"Reentrant charge commits only outer quote");
   else check(!moved&&Native950GraceAcceptance.held(p)==100&&f.amount(51490)==1,"Callback preserves sign and necklace charges "+mode);
  }
  for(int mode=0;mode<5;mode++)try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;Native950GraceAcceptance.wear(p,5);p.getBank().bankTabs=new Item[][]{new Item[0]};p.getActionManager().setAction(new Native950GraceAcceptance.Hold());final int m=mode;
   p.getControlerManager().startControler(new Controller(){boolean used;public void start(){}public boolean canAddInventoryItem(int id,int n){if(!used){used=true;
    switch(m){case 0:return false;case 1:Native950GraceAcceptance.wear(p,5);break;case 2:p.getBank().bankTabs=new Item[][]{new Item[0]};break;case 3:Native950FeatureState.put(p,223,new byte[]{1,2,0});break;case 4:p.getActionManager().setAction(new Native950GraceAcceptance.Hold());break;}}
    return true;}});
   check(Native950DivinationPorter.bank(p,new Item[]{new Item(1511)}).length==1&&Native950GraceAcceptance.held(p)==5&&!p.getBank().containsItem(1511,1),"Bank callback retains reward and charge "+mode);
  }
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;Native950GraceAcceptance.wear(p,490);f.give(29285,1);Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,false,false);p.getInventory().items.set(f.slot(29285),new Item(29285));f.response(1188,8);
   check(Native950GraceAcceptance.held(p)==490&&f.amount(29285)==1,"Overflow confirmation cannot consume a replaced sign");
   f.clear();p.getEquipment().getItems().set(Equipment.SLOT_AMULET,null);f.give(44548,1);f.run(2);f.button(44548,2);p.getInventory().items.set(f.slot(44548),new Item(44548));f.response(1188,8);
   check(f.amount(44548)==1&&p.getEquipment().getItem(Equipment.SLOT_AMULET)==null,"First wear confirmation cannot bind replacement necklace");
   f.clear();p.getInventory().items.set(0,new Item(44550,1,500));Native950Containers c=Native950Skilling.containers(p);Native950InventoryDestroy.Offer offered=Native950InventoryDestroy.offer(p,c,0,44550,"Destroy");
   check(offered.plan!=null&&!offered.plan.offersAll,"Charged necklace destruction offers exact-instance confirmation");p.getInventory().getItem(0).setCharges(499);
   check(Native950InventoryDestroy.destroy(p,c,offered.plan,false).destroyed==0,"Changed charged state invalidates destruction confirmation");
   offered=Native950InventoryDestroy.offer(p,c,0,44550,"Destroy");check(Native950InventoryDestroy.destroy(p,c,offered.plan,false).destroyed==1&&p.getInventory().getItem(0)==null,"Confirmed destruction removes necklace and all stored charges");
  }
 }
}

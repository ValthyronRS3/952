package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.util.Collections;

/** Generated-floor stations and encrypted Make/equip requests for all checklist steps. */
public final class Native950AchievementDgProductionAcceptance {
 static int checks;
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);checks++;}
 public static void main(String[] args){System.setProperty("dg.only","achievement-production");Native950DgPass2Acceptance.main(args);}
 static void smith(Native950BossSeamAcceptance.Client c,WorldObject o,int id,boolean refuse){
  Native950DgSmithingAcceptance.reset(c,o);Native950DgSmithing.Row r=Native950DgSmithing.row(id);c.give(r.material,r.used);
  if(refuse)c.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
  Native950DgSmithingAcceptance.ticks(c.player,1);Native950DgSmithingAcceptance.open(c,o);Native950DgSmithingAcceptance.select(c,id);Native950DgSmithingAcceptance.make(c);Native950DgSmithingAcceptance.ticks(c.player,r.ticks);
  check(c.player.getInventory().getAmountOf(id)==(refuse?0:r.quantity),"Actual Smithing output "+id);
 }
 static void craft(Native950BossSeamAcceptance.Client c,WorldObject wheel,int id,boolean refuse){
  Native950DgCraftingAcceptance.reset(c,wheel);Native950DgCrafting.Product r=Native950DgCrafting.product(id);Native950DgCraftingAcceptance.give(c,r,1);
  if(refuse)c.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
  Native950DgCraftingAcceptance.open(c,wheel,r);Native950DgCraftingAcceptance.make(c);Native950DgCraftingAcceptance.ticks(c.player,r.ticks);
  check(c.player.getInventory().getAmountOf(id)==(refuse?0:1),"Actual Crafting output "+id);
 }
 static void saved(Player p,int task,int expected)throws Exception{
  Native950Save save=Native950Skilling.containers(p).saveSnapshot("dg-p2-a",3217,3258,0).withSkillProgress(Native950SkillProgress.capture(p));
  java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
  Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(save),"dg-p2-a");
  check(Native950DgTasks.value(restored.skillProgress().features().get(Native950DgTasks.TAG),task-551)==expected,"Codec preserves steps "+task);
  check(p.getVarsManager().getBitValue(20482+task-551)==expected,"Achievement UI fields "+task);
 }
 static void run(Native950BossSeamAcceptance.Client c)throws Exception{
  Player p=c.player;Native950DgTasksAcceptance.clearTasks(p);Native950DgFloor floor=Native950DgTasksAcceptance.start(c,1,1,0,Collections.singletonList(p));
  WorldObject anvil=Native950DgSmithingAcceptance.station(floor,false),furnace=Native950DgSmithingAcceptance.station(floor,true),wheel=Native950DgCraftingAcceptance.wheel(floor);
  int[][] suits={{16691,17239,16669,16273,16339},{16735,17217,16845,17151,16911},{17041,17173,17319,17195,17297},{61247,61291,61269,61225,61203}};
  for(int family=0;family<suits.length;family++){
   Native950DgTasksAcceptance.clearTasks(p);
   for(int slot=0;slot<5;slot++){
    if(family==0)smith(c,anvil,suits[family][slot],false);else craft(c,wheel,suits[family][slot],false);
    check(Native950DgTasks.progress(p,551)==(1<<(slot+1))-1,"Tier-one earned slot "+family+":"+slot);
    check(Native950Achievements.complete(p,551)==(slot==4),"UI completion waits for five pieces");
   }
   saved(p,551,31);
  }
  Native950DgTasksAcceptance.clearTasks(p);smith(c,anvil,16691,true);check(Native950DgTasks.progress(p,551)==0,"Refused smith earns no armour step");craft(c,wheel,16735,true);check(Native950DgTasks.progress(p,551)==0,"Refused craft earns no armour step");
  smith(c,anvil,16709,true);check(Native950DgTasks.progress(p,594)==0,"Refused helm earns no step");
  smith(c,anvil,16709,false);check(Native950DgTasks.progress(p,594)==2&&!Native950Achievements.complete(p,594),"Purchased bars alone cannot complete from scratch");
  smith(c,furnace,17668,true);check(Native950DgTasks.progress(p,594)==2,"Refused smelt earns no bar step");
  smith(c,furnace,17668,false);check(Native950Achievements.complete(p,594),"Both native steps complete Top Hat");saved(p,594,3);
  craft(c,wheel,27955,true);check(Native950DgTasks.progress(p,593)==0,"Refused orb craft earns no step");
  craft(c,wheel,27955,false);check(Native950DgTasks.progress(p,593)==2,"Making orb records only orb step");
  c.button(1473,5,2,p.getInventory().items.lookupSlot(27955),27955);Native950DgCraftingAcceptance.ticks(p,2);
  check(p.getEquipment().getShieldId()==27955&&Native950DgTasks.progress(p,593)==6,"Encrypted wield earns third step");
  craft(c,wheel,17486,true);check(Native950DgTasks.progress(p,593)==6,"Refused spin earns no cloth step");
  craft(c,wheel,17486,false);check(Native950Achievements.complete(p,593),"All three native actions complete Orbful");saved(p,593,7);
  Native950DgTasksAcceptance.leave(c);check(Native950Achievements.complete(p,593)&&Native950Achievements.complete(p,594),"Earned achievements survive floor exit");
  Native950DgTasksAcceptance.clearTasks(p);Native950DgTasks.produced(p,17668);Native950DgTasks.produced(p,16691);check(Native950DgTasks.progress(p,594)==0&&Native950DgTasks.progress(p,551)==0,"Outside floor cannot earn steps");
  System.out.println("PASS Native950AchievementDgProductionAcceptance: "+checks+" checks");
 }
}

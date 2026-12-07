package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
public final class Native950HerbloreFactoryAcceptance {
 static int checks;
 static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 static void reset(Native950ProductionUiAcceptance.Fixture f){Native950HerbloreAmuletAcceptance.reset(f);Native950HerbloreFactory.rolls=()->0;}
 static void equip(Native950ProductionUiAcceptance.Fixture f,int mask){for(int i=0;i<5;i++)if((mask&(1<<i))!=0)f.player.getEquipment().getItems().set(Native950HerbloreFactory.SLOTS[i],new Item(Native950HerbloreFactory.ITEMS[i]));}
 static void material(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r){Native950HerbloreAmuletAcceptance.materials(f,r);}
 static boolean near(double a,double b){return Math.abs(a-b)<.005;}
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{java.util.function.IntSupplier roll=Native950HerbloreFactory.rolls,amulet=Native950HerbloreAmulet.rolls;java.util.function.DoubleSupplier boost=Native950HerbloreBoosts.rolls;
   try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){Native950HerbloreFactory.verify();sets(f);priority(f);juju(f);unfinished(f);refusals(f);}finally{Native950HerbloreFactory.rolls=roll;Native950HerbloreAmulet.rolls=amulet;Native950HerbloreBoosts.rolls=boost;}return null;
  }).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" Factory outfit checks: all subsets, exact dose priority, juju pairs, unfinished herb XP, portable copies and refusal conservation");
 }
 static void sets(Native950ProductionUiAcceptance.Fixture f) {
  Native950Production.Recipe r=Native950HerbloreAmuletAcceptance.recipe(121);
  for(int mask=0;mask<32;mask++){reset(f);equip(f,mask);material(f,r);double before=f.xp(Skills.HERBLORE);check(r.complete(f.player),"Mix with subset "+mask);boolean dose=Integer.bitCount(mask)>=3;check(f.amount(dose?2428:121)==1&&f.amount(dose?121:2428)==0,"Three distinct worn pieces required "+mask);check(near(f.xp(Skills.HERBLORE)-before,r.xp),"Dose grants no additional XP "+mask);}
  reset(f);for(int id:Native950HerbloreFactory.ITEMS)f.give(id,1);material(f,r);check(r.complete(f.player)&&f.amount(121)==1,"Backpack outfit has no dose effect");
  reset(f);equip(f,7);Native950HerbloreFactory.rolls=()->1250;material(f,r);check(r.complete(f.player)&&f.amount(121)==1,"12.5 percent upper boundary fails");
  reset(f);equip(f,7);Native950HerbloreFactory.rolls=()->1249;material(f,r);check(r.complete(f.player)&&f.amount(2428)==1,"Roll immediately below12.5percent succeeds");
 }
 static void priority(Native950ProductionUiAcceptance.Fixture f) {
  Native950Production.Recipe r=Native950HerbloreAmuletAcceptance.recipe(121);
  reset(f);equip(f,7);Native950HerbloreAmuletAcceptance.wear(f,5);Native950HerbloreAmulet.rolls=()->{throw new AssertionError("Amulet must not roll when Factory activated");};material(f,r);check(r.complete(f.player)&&f.amount(2428)==1&&Native950HerbloreAmulet.left(Native950HerbloreAmuletAcceptance.worn(f))==5,"Factory wins without consuming an amulet charge");
  reset(f);equip(f,7);Native950HerbloreAmuletAcceptance.wear(f,5);Native950HerbloreFactory.rolls=()->1250;material(f,r);check(r.complete(f.player)&&f.amount(2428)==1&&Native950HerbloreAmulet.left(Native950HerbloreAmuletAcceptance.worn(f))==4,"Amulet rolls only after factory failure");
  reset(f);equip(f,28);f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(34923));Native950HerbloreAmuletAcceptance.wear(f,5);com.rs.game.WorldObject well=f.station(89770);material(f,r);Native950HerbloreBoosts.rolls=()->0;f.object(well,1);f.run(2);check(r.complete(f.player)&&f.amount(2428)==1&&f.player.getBank().getItem(2428).getAmount()==2&&Native950HerbloreAmulet.left(Native950HerbloreAmuletAcceptance.worn(f))==5,"Factory four-dose inherited by both well and mask copies");
  reset(f);equip(f,31);f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(31278));Native950Production.Recipe batch=null;for(Native950Production.Recipe candidate:Native950Production.recipes())if(Native950HerbloreSkills11P2.batch(candidate)&&candidate.produced()[0].getId()==15333){batch=candidate;break;}check(batch!=null,"Real overload batch exists");Native950HerbloreFactory.rolls=()->{throw new AssertionError("Factory cannot roll on batch");};material(f,batch);check(batch.complete(f.player)&&f.amount(15333)==5&&f.amount(15332)==0,"Master cape excludes factory effect");
 }
 static void juju(Native950ProductionUiAcceptance.Fixture f) {
  for(int four:Native950HerbloreFactory.JUJU_FOUR){Native950Production.Recipe r=Native950HerbloreAmuletAcceptance.recipe(four+1);reset(f);equip(f,7);material(f,r);double xp=f.xp(Skills.HERBLORE);check(r.complete(f.player)&&f.amount(four)==1&&f.amount(four+1)==0&&near(f.xp(Skills.HERBLORE)-xp,r.xp),"Factory juju dose "+four);reset(f);Native950HerbloreAmuletAcceptance.wear(f,5);material(f,r);check(r.complete(f.player)&&f.amount(four)==1&&Native950HerbloreAmulet.left(Native950HerbloreAmuletAcceptance.worn(f))==4,"Amulet juju dose "+four);}
 }
 static void unfinished(Native950ProductionUiAcceptance.Fixture f) {
  Map<Integer,Double> clean=new HashMap<>();for(Native950Production.Recipe r:Native950Production.recipes())if(r.skill==Skills.HERBLORE&&r.label.startsWith("Clean ")&&r.produced().length==1)clean.put(r.produced()[0].getId(),r.xp);
  int tested=0;for(Native950Production.Recipe r:Native950Production.recipes())if(Native950HerbloreFactory.unfinished(r)){double expected=0;for(Item input:r.consumed())if(clean.containsKey(input.getId()))expected=clean.get(input.getId())*input.getAmount();if(expected==0)continue;reset(f);equip(f,31);material(f,r);double xp=f.xp(Skills.HERBLORE);check(r.complete(f.player),"Actual unfinished completes "+r.label);check(near(f.xp(Skills.HERBLORE)-xp,r.xp+expected),"Full factory grants actual herb cleaning XP "+r.label);check(f.amount(r.produced()[0].getId())==1,"Unfinished output remains unchanged "+r.label);tested++;}
  check(tested>=20,"Broad unfinished herb coverage: "+tested);
  for(int id:new int[]{5936,5939}){reset(f);equip(f,31);Native950Production.Recipe poison=Native950HerbloreAmuletAcceptance.recipe(id);material(f,poison);double xp=f.xp(Skills.HERBLORE);check(poison.complete(f.player)&&near(f.xp(Skills.HERBLORE)-xp,id==5936?8:8.7),"Cactus/nightshade unfinished factory exception "+id);}
  Native950Production.Recipe guam=Native950HerbloreAmuletAcceptance.recipe(91);reset(f);equip(f,15);material(f,guam);double xp=f.xp(Skills.HERBLORE);check(guam.complete(f.player)&&near(f.xp(Skills.HERBLORE)-xp,guam.xp),"Four pieces cannot grant full-set XP");
  reset(f);equip(f,31);com.rs.game.WorldObject well=f.station(89770);material(f,guam);f.object(well,1);f.run(2);xp=f.xp(Skills.HERBLORE);check(guam.complete(f.player)&&near(f.xp(Skills.HERBLORE)-xp,(guam.xp+2.5)*1.1),"Portable well applies to full earned unfinished XP");
  reset(f);equip(f,31);Native950Production.Recipe finished=Native950HerbloreAmuletAcceptance.recipe(121);material(f,finished);xp=f.xp(Skills.HERBLORE);check(finished.complete(f.player)&&near(f.xp(Skills.HERBLORE)-xp,finished.xp),"Finished potion receives no herb cleaning bonus");
 }
 static void refusals(Native950ProductionUiAcceptance.Fixture f) {
  for(int type=0;type<3;type++){reset(f);equip(f,7);Native950Production.Recipe r=Native950HerbloreAmuletAcceptance.recipe(121);material(f,r);final int mode=type;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return mode!=0;}public boolean canAddInventoryItem(int id,int n){if(mode==2)player.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(22959));return mode!=1;}});double xp=f.xp(Skills.HERBLORE);check(!r.complete(f.player)&&f.amount(91)==1&&f.amount(221)==1&&f.amount(2428)==0&&f.xp(Skills.HERBLORE)==xp,"Factory transaction refuses stale equipment/controller "+type);}
 }
}

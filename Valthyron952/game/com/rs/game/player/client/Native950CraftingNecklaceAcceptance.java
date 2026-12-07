package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950CraftingNecklaceAcceptance {
 static int checks;static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
 static void reset(Native950ProductionUiAcceptance.Fixture f){f.player.getControlerManager().removeControlerWithoutCheck();f.clear();Native950Toolbelt.state(f.player).clear();for(int i=0;i<15;i++)f.player.getEquipment().getItems().set(i,null);f.level(Skills.CRAFTING,91);}
 static Native950Production.Recipe row(){for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.produced()[0].getId()==21526)return r;throw new AssertionError("Missing necklace row");}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" Shark's tooth necklace Crafting checks, including native Craft and item pair, exact ingredients/XP, needle and cape, and failure conservation");}
 static void run(Native950ProductionUiAcceptance.Fixture f){
  Native950Crafting.verifyCacheBindings();Native950Production.Recipe r=row();
  check(r.level==91&&r.xp==170&&r.usesInput(21525)&&r.usesInput(1734),"Wiki level91/170XP and both inputs");
  check(Native950Crafting.inventoryRecipes(21525,"Craft").contains(r)&&Native950Crafting.pair(1733,21525).contains(r)&&Native950Crafting.pair(1734,21525).contains(r),"Actual Craft and two ingredient/tool pairs expose row");
  reset(f);f.give(21525,5);f.give(1734,1);f.give(1733,1);f.level(Skills.CRAFTING,90);
  check(!Native950Crafting.startInventory(f.player,r,1)&&f.amount(21525)==5&&f.amount(1734)==1,"Crafting90 refuses without consumption");
  f.level(Skills.CRAFTING,91);double before=f.xp(Skills.CRAFTING);f.run(2);f.button(21525,1);check(!f.menu().isOpen(),"SKILLS15 crafting: no cache Make-X list names the necklace, so Craft makes it directly (no chat substitute)");f.run(8);
  check(f.amount(21526)==1&&f.amount(21525)==0&&f.amount(1734)==0&&f.amount(1733)==1,"Native crafting consumes five teeth and one thread, keeps needle");
  check(Math.abs(f.xp(Skills.CRAFTING)-before-170)<.001,"Native craft gives exactly170 XP");
  reset(f);f.give(21525,4);f.give(1734,1);f.give(1733,1);check(!Native950Crafting.startInventory(f.player,r,1),"Four teeth insufficient");
  reset(f);f.give(21525,5);f.give(1734,1);check(!Native950Crafting.startInventory(f.player,r,1),"Needle required");Native950Toolbelt.state(f.player).put(1733,1733);
  before=f.xp(Skills.CRAFTING);check(Native950Crafting.startInventory(f.player,r,1),"Toolbelt needle accepted");f.run(8);check(f.amount(21526)==1&&Math.abs(f.xp(Skills.CRAFTING)-before-170)<.001,"Toolbelt creation exact output and XP");
  reset(f);f.level(Skills.CRAFTING,99);f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9780));f.give(21525,5);f.give(1733,1);check(Native950Crafting.startInventory(f.player,r,1),"Crafting cape removes thread requirement");f.run(8);check(f.amount(21526)==1&&f.amount(21525)==0,"Cape creation succeeds without thread");
  reset(f);f.give(21525,5);f.give(1734,1);f.give(1733,1);f.run(2);f.use(1734,21525);check(!f.menu().isOpen(),"SKILLS15 crafting: thread-on-tooth makes the necklace directly (no chat substitute)");f.run(8);check(f.amount(21526)==1,"Actual item pair completes necklace");
  reset(f);f.give(21525,5);f.give(1734,1);f.give(1733,1);before=f.xp(Skills.CRAFTING);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
  Native950Crafting.startInventory(f.player,r,1);f.run(8);check(f.amount(21525)==5&&f.amount(1734)==1&&f.amount(21526)==0&&f.xp(Skills.CRAFTING)==before,"Delivery refusal preserves teeth, thread and XP");f.player.getControlerManager().removeControlerWithoutCheck();
 }
}

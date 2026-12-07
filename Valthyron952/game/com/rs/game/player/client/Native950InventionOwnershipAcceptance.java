package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.Equipment;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
public final class Native950InventionOwnershipAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: native Invention unique ownership "+checks+" checks");
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f){
  for(int skill:new int[]{Skills.CRAFTING,Skills.SMITHING,Skills.DIVINATION,Skills.INVENTION})f.level(skill,skill==Skills.INVENTION?120:99);
  Native950InventionDiscovery.discoverAll(f.player);WorldObject bench=f.station(133383);
  for(int existing:new int[]{50161,50245,31612,34769,34770,34771,34772,34773})for(int place=0;place<3;place++){
   reset(f);Native950Invention.Recipe recipe=recipe(existing==50161||existing==50245?50161:31612);supply(f,recipe,2);
   if(place==0)f.give(existing,1);else if(place==1)check(Native950Skilling.containers(f.player).receiveBankItem(new Item(existing)).moved==1,"Store owned device in actual bank");else f.player.getEquipment().getItems().set(Equipment.SLOT_POCKET,new Item(existing));
   int[] before=Native950Invention.materials(f.player);double xp=f.xp(Skills.INVENTION);
   check(Native950InventionManufactureUi.maximum(f.player,bench,recipe)==0,"Native preview blocks owned variant "+existing+" storage "+place);
   check(!Native950Invention.startManufacture(f.player,bench,recipe,1)&&Arrays.equals(before,Native950Invention.materials(f.player))&&f.xp(Skills.INVENTION)==xp,"Direct action preserves stock and XP for owned variant");
  }
  for(int product:new int[]{50161,31612}){
   reset(f);Native950Invention.Recipe recipe=recipe(product);supply(f,recipe,2);
   check(Native950InventionManufactureUi.maximum(f.player,bench,recipe)==1,"Unique native manufacture bound is one");
   check(Native950Invention.startManufacture(f.player,bench,recipe,2),"Direct two-count action starts first legitimate manufacture");f.run(20);
   check(f.amount(product)==1&&Arrays.equals(recipe.componentCosts,Native950Invention.materials(f.player)),"Second iteration rechecks ownership and preserves unused components");
   reset(f);supply(f,recipe,1);int[] before=Native950Invention.materials(f.player);double xp=f.xp(Skills.INVENTION);final int id=product==50161?50245:34773;
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int item,int amount){Native950Skilling.containers(player).receiveBankItem(new Item(id));return true;}});
   check(Native950Invention.startManufacture(f.player,bench,recipe,1),"Callback ownership-race setup");f.run(10);
   check(f.amount(product)==0&&Arrays.equals(before,Native950Invention.materials(f.player))&&f.xp(Skills.INVENTION)==xp,"Newly banked owned variant during callback vetoes exact transaction");
  }
 }
 private static void reset(Native950ProductionUiAcceptance.Fixture f){f.player.getControlerManager().removeControlerWithoutCheck();for(int i=0;i<f.player.getEquipment().getItems().getItems().length;i++)f.player.getEquipment().getItems().set(i,null);f.player.getBank().bankTabs=new Item[][]{new Item[0]};f.clear();Native950Invention.restoreMaterials(f.player,null);}
 private static Native950Invention.Recipe recipe(int id){for(Native950Invention.Recipe r:Native950Invention.recipes())if(r.product==id)return r;throw new AssertionError("Missing "+id);}
 private static void supply(Native950ProductionUiAcceptance.Fixture f,Native950Invention.Recipe r,int n){int[] stock=r.componentCosts.clone();for(int i=0;i<stock.length;i++)stock[i]*=n;Native950Invention.restoreMaterials(f.player,stock);for(Item input:r.inputs)f.give(input.getId(),input.getAmount()*n);if(r.alternatives.length>0)f.give(r.alternatives[0].getId(),r.alternatives[0].getAmount()*n);}
 private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}

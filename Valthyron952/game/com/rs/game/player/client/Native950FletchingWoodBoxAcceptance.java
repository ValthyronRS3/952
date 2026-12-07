package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
public final class Native950FletchingWoodBoxAcceptance {
 static int checks;static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static void setup(Native950ProductionUiAcceptance.Fixture f){
  f.player.getControlerManager().removeControlerWithoutCheck();f.clear();f.level(Skills.FLETCHING,110);
  f.give(58069,1);f.give(54895,1);f.give(58253,1);
  Native950WoodcuttingItems.restore(f.player,new int[]{-1,1,3,5070,2,54915,5,58250,32});f.run(2);
 }
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Native950FletchingProjects.Row r=Native950FletchingProjects.row(58070);setup(f);
   check(Native950FletchingProjects.storedLogs(f.player)==32,"Two carried boxes count shared stock once");
   f.give(58069,1);check(Native950FletchingProjects.maximum(f.player,r.recipe)==1,"Make-X cannot duplicate shared availability");
   check(Native950FletchingProjects.beginOne(f.player,r),"Mk.5 begins from actual shared wood-box snapshot");
   check(f.amount(58069)==1&&f.amount(58111)==1,"Exactly one predecessor becomes unfinished project");
   check(Arrays.equals(new int[]{-1,1,2,5070,2,54915,5},Native950WoodcuttingItems.snapshot(f.player)),"Stored nests and spirits survive exact32-log debit");
   check(!Native950FletchingProjects.beginOne(f.player,r)&&f.amount(58069)==1,"Exhausted stock cannot begin another project");
   setup(f);for(int id:new int[]{54895,58253})f.player.getInventory().items.set(f.slot(id),null);
   check(Native950FletchingProjects.storedLogs(f.player)==0&&!Native950FletchingProjects.beginOne(f.player,r),"Banked boxes cannot supply shared logs");
   setup(f);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
   int[] before=Native950WoodcuttingItems.snapshot(f.player);check(!Native950FletchingProjects.beginOne(f.player,r)&&f.amount(58069)==1&&Arrays.equals(before,Native950WoodcuttingItems.snapshot(f.player)),"Output veto preserves all storage and predecessor");
   setup(f);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){Native950WoodcuttingItems.restore(player,new int[]{-1,1,1,58250,31});return true;}});
   check(!Native950FletchingProjects.beginOne(f.player,r)&&f.amount(58069)==1&&Native950FletchingProjects.storedLogs(f.player)==31,"Controller storage mutation refuses without overwriting newer stock");
   setup(f);final int slot=f.slot(58253);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){player.getInventory().items.set(slot,new Item(58253));return true;}});
   check(!Native950FletchingProjects.beginOne(f.player,r)&&f.amount(58069)==1&&Native950FletchingProjects.storedLogs(f.player)==32,"Box replacement refuses staged project and log debit");
  }return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: "+checks+" Fletching shared wood-box checks: Mk.5, single shared count, other stock, absent boxes, veto and callback replacement");
 }
}

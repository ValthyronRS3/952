package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950InventionRefineUiAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: native refiner Make-X "+checks+" checks");
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f){
  for(int skill:new int[]{Skills.CRAFTING,Skills.SMITHING,Skills.DIVINATION})f.level(skill,80);f.level(Skills.INVENTION,22);
  reset(f,1000);f.give(39659,2);f.run(2);f.button(39659,1);check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==10741&&f.menu().selectedDisplayId()==36375,"Refine opens exact native10741 component card");check(f.menu().maximumQuantity()==10&&f.amount(39659)==2,"Native quantity is limited by selected device capacity and opening consumes nothing");
  f.response(1188,8);check(f.menu().isNativeOpen()&&f.amount(39659)==2,"Old chat response cannot refine");f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(30);
  check(f.amount(39659)==1&&f.amount(36388)==1&&f.amount(36375)==0,"Selected two-count transaction creates no fake refined-component inventory item");check(refined(f)==2&&junk(f)==800,"Exactly requested two sets are refined");check(f.player.getInventory().getItem(f.slot(36388)).getCharges()==2,"Partial used device retains its own two-set progress");
  f.button(36388,1);check(f.menu().maximumQuantity()==8,"Used device previews remaining capacity");f.nativeButton(1370,32,-1,-1);f.response(1370,30);f.run(10);check(refined(f)==2&&junk(f)==800,"Close and stale Make cannot spend junk");
  reset(f,500);f.give(39659,1);f.run(2);f.button(39659,1);Item original=f.player.getInventory().getItem(f.slot(39659));f.player.getInventory().items.set(f.slot(39659),new Item(39659));f.response(1370,30);f.run(10);check(refined(f)==0&&junk(f)==500&&f.amount(39659)==1,"Replaced selected instance refuses delayed Make");
  reset(f,500);f.give(39659,1);f.run(2);f.button(39659,1);int[] stock=Native950Invention.materials(f.player);stock[Native950Invention.JUNK_SLOT]=200;Native950Invention.restoreMaterials(f.player,stock);f.response(1370,30);check(f.menu().isNativeOpen()&&f.menu().maximumQuantity()==2&&refined(f)==0,"Changed junk stock refreshes quantity before confirmation");f.response(1370,30);f.run(20);check(refined(f)==2&&junk(f)==0,"Refreshed two-set quantity commits");
  reset(f,0);f.give(39659,1);f.run(2);f.button(39659,1);check(f.menu().isNativeOpen()&&f.menu().maximumQuantity()==0,"Empty junk opens original card with no allowed batch");f.response(1370,30);check(f.amount(39659)==1&&refined(f)==0,"Empty-junk native Make refuses");
  reset(f,1000);f.give(39659,2);while(f.player.getInventory().getFreeSlots()>0)f.give(1511,1);f.run(2);f.button(39659,1);check(f.menu().maximumQuantity()==0,"Native preview refuses unpacking stack with no free slot");
  reset(f,1000);Native950InventionRefiner.restore(f.player,8);f.give(36388,1);f.run(2);f.button(36388,1);check(f.menu().maximumQuantity()==2&&Native950InventionRefiner.progress(f.player)==8,"Legacy counter is previewed without migration mutation");f.input.walking();f.response(1370,30);check(!f.menu().isOpen()&&Native950InventionRefiner.progress(f.player)==8,"Walking cancellation preserves legacy saved counter");
 }
 private static void reset(Native950ProductionUiAcceptance.Fixture f,int junk){f.clear();Native950InventionRefiner.restore(f.player,0);int[] stock=new int[128];stock[Native950Invention.JUNK_SLOT]=junk;Native950Invention.restoreMaterials(f.player,stock);}
 private static int refined(Native950ProductionUiAcceptance.Fixture f){return Native950Invention.materials(f.player)[Native950InventionRefiner.refinedMaterial()];}
 private static int junk(Native950ProductionUiAcceptance.Fixture f){return Native950Invention.materials(f.player)[Native950Invention.JUNK_SLOT];}
 private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}

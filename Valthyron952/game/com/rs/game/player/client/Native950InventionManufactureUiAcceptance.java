package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
public final class Native950InventionManufactureUiAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: native Invention manufacture and refiner "+checks+" checks");
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f) {
  for(int skill:new int[]{Skills.CRAFTING,Skills.SMITHING,Skills.DIVINATION,Skills.INVENTION})f.level(skill,skill==Skills.INVENTION?120:99);
  Native950InventionDiscovery.discoverAll(f.player);WorldObject bench=f.station(133383);
  check(Native950Invention.recipes().size()==89,"Original83 plus six internal-charge armour recipes retained");
  for(Native950Invention.Recipe recipe:Native950Invention.recipes()) {
   boolean found=false;for(Native950ProductionUiCatalog.Category category:Native950ProductionUiCatalog.forProduct(recipe.product))found|=category.rootId==10738&&category.namesId==10739&&category.containsDisplay(recipe.product);
   check(found,"Native Manufacture category contains exact product "+recipe.product);
  }
  Native950Invention.Recipe pack=recipe(36389),refiner=recipe(39659),divine=recipe(36390);
  reset(f);supply(f,pack,2);open(f,bench);select(f,pack.product);check(f.menu().maximumQuantity()==2,"Native component bound is two charge packs");
  f.response(1188,8);check(f.amount(pack.product)==0&&f.menu().isNativeOpen(),"Old dialogue cannot submit native Manufacture");
  f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(14);check(f.amount(pack.product)==2,"Requested two packs manufactured");check(empty(Native950Invention.materials(f.player)),"Exact stored component debit");
  reset(f);supply(f,refiner,2);open(f,bench);select(f,39659);check(f.menu().maximumQuantity()==2,"Refiner native amount includes physical rune bars");f.response(1370,30);f.run(15);
  check(f.amount(39659)==2&&f.amount(36388)==0,"Native new refiner card produces stackable unused identity");check(f.player.getInventory().getItem(f.slot(39659)).getAmount()==2,"Unused refiners share one backpack slot");
  reset(f);supply(f,divine,2);open(f,bench);select(f,36390);check(f.menu().maximumQuantity()==2,"Alternative energy counts constrain native quantity");f.response(1370,30);f.run(14);check(f.amount(36390)==2&&f.amount(divine.alternatives[0].getId())==0,"Native divine charges consume exact alternative energy");
  reset(f);supply(f,pack,1);Native950InventionDiscovery.restore(f.player,new byte[20]);open(f,bench);select(f,36389);check(f.menu().maximumQuantity()==0,"Undiscovered native card remains unavailable");f.response(1370,30);check(f.menu().isNativeOpen()&&f.amount(36389)==0,"Forged Make cannot bypass discovery");Native950InventionDiscovery.discoverAll(f.player);
  reset(f);supply(f,refiner,1);f.level(Skills.INVENTION,21);open(f,bench);select(f,39659);check(f.menu().maximumQuantity()==0,"Current Invention level gate reflected natively");f.level(Skills.INVENTION,120);
  reset(f);supply(f,pack,2);open(f,bench);select(f,36389);int[] changed=pack.componentCosts.clone();Native950Invention.restoreMaterials(f.player,changed);f.response(1370,30);check(f.menu().isNativeOpen()&&f.amount(36389)==0&&f.menu().maximumQuantity()==1,"Changed stored components require quantity confirmation");f.response(1370,30);f.run(10);check(f.amount(36389)==1,"Refreshed native bound manufactures once");
  for(int mode=0;mode<4;mode++){
   reset(f);supply(f,refiner,1);open(f,bench);select(f,39659);final int which=mode;int[] before=Native950Invention.materials(f.player);double xp=f.xp(Skills.INVENTION);
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return which!=0;}public boolean canAddInventoryItem(int id,int n){if(which==2){int[] x=Native950Invention.materials(player);x[Native950Invention.JUNK_SLOT]++;Native950Invention.restoreMaterials(player,x);}if(which==3){int slot=player.getInventory().items.lookupSlot(2363);player.getInventory().items.set(slot,new Item(2363));}return which!=1;}});
   f.response(1370,30);f.run(10);check(f.amount(39659)==0&&f.amount(2363)==1&&f.xp(Skills.INVENTION)==xp,"Manufacture controller refusal/stale state conserves output/input/XP "+mode);
   int[] after=Native950Invention.materials(f.player);if(mode==2)before[Native950Invention.JUNK_SLOT]++;check(Arrays.equals(before,after),"Component snapshot preserved rather than overwritten "+mode);
  }
  reset(f);supply(f,pack,1);open(f,bench);select(f,36389);f.input.walking();f.response(1370,30);f.run(6);check(f.amount(36389)==0&&!f.menu().isOpen(),"Walking cancels native manufacture");
  refinement(f);
 }
 private static void refinement(Native950ProductionUiAcceptance.Fixture f) {
  reset(f);f.level(Skills.INVENTION,22);f.give(39659,2);junk(f,100);f.button(39659,1);f.response(1370,30);f.run(10);check(f.amount(39659)==1&&f.amount(36388)==1,"First actual Refine unpacks only one new device");
  Item first=f.player.getInventory().getItem(f.slot(36388));check(Native950InventionRefiner.produced(f.player,first)==1&&first.getCharges()==1,"Used charge is carried by the exact item");check(Native950ItemState.capture(first).materialize(36388,1).getCharges()==1,"Used count persists in item codec");
  junk(f,100);f.button(39659,1);f.response(1370,30);f.run(10);check(f.amount(36388)==2&&f.amount(39659)==0,"Second refiner starts independently");for(Item item:f.player.getInventory().items.getItems())if(item!=null&&item.getId()==36388)check(item.getCharges()==1,"Each used refiner keeps its own count");
  reset(f);Native950InventionRefiner.restore(f.player,8);f.give(36388,1);junk(f,100);f.button(36388,1);f.response(1370,30);f.run(10);first=f.player.getInventory().getItem(f.slot(36388));check(first.getCharges()==9&&Native950InventionRefiner.progress(f.player)==0,"Legacy global count migrates once on committed use");junk(f,100);f.button(36388,1);f.response(1370,30);f.run(10);check(f.amount(36388)==0,"Selected level22 refiner expires after its tenth component");
  reset(f);f.give(39659,2);while(f.player.getInventory().getFreeSlots()>0)f.give(1511,1);junk(f,100);double xp=f.xp(Skills.INVENTION);f.button(39659,1);f.response(1370,30);f.run(10);check(f.amount(39659)==2&&f.amount(36388)==0&&Native950Invention.materials(f.player)[Native950Invention.JUNK_SLOT]==100&&f.xp(Skills.INVENTION)==xp,"Full backpack cannot unpack stacked refiner or debit junk");
  reset(f);f.give(39659,1);junk(f,100);int[] stock=Native950Invention.materials(f.player);stock[Native950InventionRefiner.refinedMaterial()]=100000;Native950Invention.restoreMaterials(f.player,stock);f.button(39659,1);f.response(1370,30);f.run(10);check(f.amount(39659)==1&&Arrays.equals(stock,Native950Invention.materials(f.player)),"Component cap refuses without consuming device or junk");
  for(int mode=0;mode<3;mode++){
   reset(f);f.give(39659,1);junk(f,100);final int which=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return which!=0;}public boolean canAddInventoryItem(int id,int n){if(which==2){int[] x=Native950Invention.materials(player);x[Native950Invention.JUNK_SLOT]++;Native950Invention.restoreMaterials(player,x);}return which!=1;}});
   xp=f.xp(Skills.INVENTION);f.button(39659,1);f.response(1370,30);f.run(10);check(f.amount(39659)==1&&f.amount(36388)==0&&f.xp(Skills.INVENTION)==xp,"Refine veto/stale components preserves device and XP "+mode);check(Native950Invention.materials(f.player)[Native950Invention.JUNK_SLOT]==(mode==2?101:100),"Refine does not overwrite changed component stock "+mode);
  }
  reset(f);f.give(36388,1);Item malformed=f.player.getInventory().getItem(f.slot(36388));malformed.setCharges(21);malformed.generateUUID();junk(f,100);check(!Native950InventionRefiner.start(f.player,f.slot(36388)),"Invalid per-item progress fails closed");
 }
 private static void reset(Native950ProductionUiAcceptance.Fixture f){f.player.getControlerManager().removeControlerWithoutCheck();f.clear();Native950Invention.restoreMaterials(f.player,null);Native950InventionRefiner.restore(f.player,0);}
 private static void supply(Native950ProductionUiAcceptance.Fixture f,Native950Invention.Recipe r,int n){int[] stock=r.componentCosts.clone();for(int i=0;i<stock.length;i++)stock[i]*=n;Native950Invention.restoreMaterials(f.player,stock);for(Item input:r.inputs)f.give(input.getId(),input.getAmount()*n);if(r.alternatives.length>0)f.give(r.alternatives[0].getId(),r.alternatives[0].getAmount()*n);}
 private static void junk(Native950ProductionUiAcceptance.Fixture f,int n){int[] stock=Native950Invention.materials(f.player);stock[Native950Invention.JUNK_SLOT]=n;Native950Invention.restoreMaterials(f.player,stock);}
 private static Native950Invention.Recipe recipe(int id){for(Native950Invention.Recipe r:Native950Invention.recipes())if(r.product==id)return r;throw new AssertionError("Missing "+id);}
 private static boolean empty(int[] values){for(int n:values)if(n!=0)return false;return true;}
 private static void open(Native950ProductionUiAcceptance.Fixture f,WorldObject bench){f.run(2);check(Native950InventionManufactureUi.open(f.player,bench)&&f.menu().isNativeOpen(),"Workbench opens original native1370/1371 Manufacture");}
 private static void select(Native950ProductionUiAcceptance.Fixture f,int product){Native950ProductionUiCatalog.Category target=null;for(Native950ProductionUiCatalog.Category c:Native950ProductionUiCatalog.forProduct(product))if(c.rootId==10738){target=c;break;}if(target==null)throw new AssertionError("Missing category");if(f.menu().currentCategoryId()!=target.id){RS3ClientScriptMap root=RS3ClientScriptMap.getMap(10738);for(int i=0;i<root.getSize();i++)if(root.getIntValue(i)==target.id){f.nativeButton(1371,28,-1,-1);f.nativeButton(1477,897,i,-1);break;}}check(f.menu().currentCategoryId()==target.id,"Actual category dropdown selects "+target.id);for(int i=0;i<target.displayIds.length;i++)if(target.displayIds[i]==product){f.nativeButton(1371,22,1+4*i,product);check(f.menu().selectedDisplayId()==product,"Exact native product card "+product);return;}throw new AssertionError("Missing display");}
 private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}

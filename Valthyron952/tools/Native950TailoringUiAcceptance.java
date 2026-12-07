package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
public final class Native950TailoringUiAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: native Tailoring UI "+checks+" checks");
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f){
  Native950CraftingMasterworkAcceptance.earned(f);
  f.level(Skills.CRAFTING,120);WorldObject pattern=f.station(133391);
  f.object(pattern,1);f.run(2);check(f.menu().isNativeOpen()&&f.menu().maximumQuantity()==0,"Empty backpack still shows real native pattern cards");
  for(Native950Tailoring.Product product:Native950Tailoring.products().values()){
   if(product.adornment)continue;f.clear();for(Item item:product.inputs)f.give(item.getId(),item.getAmount());f.run(2);double xp=f.xp(Skills.CRAFTING);
   f.object(pattern,1);f.run(2);check(f.menu().isNativeOpen(),"Actual Design opens native menu for "+product.id);
   select(f,product.id);check(f.menu().maximumQuantity()==1,"Exact native material count for "+product.id);
   f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(4);Item draft=f.player.getInventory().getItem(f.slot(product.draft));
   check(draft.getCharges()==Native950Tailoring.pack(product.id,0,0)&&Native950Tailoring.product(draft)==product,"Native product creates its typed unfinished draft "+product.id);
   check(f.xp(Skills.CRAFTING)==xp&&f.amount(product.id)==0,"Pattern gives no final armour or premature XP "+product.id);
  }
  f.clear();f.give(59001,2);f.give(59046,1);f.give(59001,64);f.run(2);f.object(pattern,1);f.run(2);
  check(f.menu().selectedDisplayId()==59048&&f.menu().currentCategoryId()==8473,"Highest craftable magic upgrade is initial selection");
  f.clear();f.give(59001,3);f.run(2);f.object(pattern,1);f.run(2);select(f,59014);f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(6);
  check(f.amount(59006)==2&&f.amount(59001)==1,"Requested quantity creates two independent drafts");
  List<Item> drafts=new ArrayList<>();for(Item item:f.player.getInventory().items.getItems())if(item!=null&&item.getId()==59006)drafts.add(item);
  check(drafts.size()==2&&!Native950ItemState.capture(drafts.get(0)).isEmpty()&&!Native950ItemState.same(drafts.get(0),drafts.get(1)),"Each in-progress draft has its own persistent identity");
  f.clear();f.give(59001,2);f.run(2);f.object(pattern,1);f.run(2);select(f,59038);f.player.getInventory().items.set(f.slot(59001),new Item(59001,1));f.response(1370,30);f.run(5);
  check(f.amount(59001)==1&&f.amount(59006)==0,"Lost ingredients after native preview cannot create draft");
  f.clear();f.give(59001,2);f.run(2);f.object(pattern,1);f.run(2);select(f,59038);f.input.walking();f.response(1370,30);f.run(4);
  check(f.amount(59001)==2&&f.amount(59006)==0,"Cancelled pattern selection rejects stale Make");
  for(int mode=0;mode<3;mode++){
   f.clear();f.give(59001,2);f.run(2);final int test=mode;
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){
    if(test==0)return false;
    if(test==1){int slot=player.getInventory().items.lookupSlot(59001);player.getInventory().items.set(slot,new Item(59001,2));}
    if(test==2){World.removeObject(pattern);World.spawnObject(new WorldObject(pattern));}
    return true;
   }});
   f.object(pattern,1);f.run(2);select(f,59038);f.response(1370,30);f.run(4);
   check(f.amount(59001)==2&&f.amount(59006)==0,"Controller veto/custody replacement/station replacement refuses before debit "+mode);
   f.player.getControlerManager().removeControlerWithoutCheck();
  }
  World.removeObject(World.getObjectWithType(pattern,pattern.getType()));World.spawnObject(pattern);
  f.clear();WorldObject display=f.station(133395);
  for(Native950Tailoring.Product product:Native950Tailoring.products().values())if(product.adornment){
   f.clear();for(Item item:product.inputs)f.give(item.getId(),item.getAmount());f.run(2);f.object(display,3);f.run(2);
   check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==8474,"Adorn uses native completed-set cards");select(f,product.id);f.response(1370,30);f.run(4);
   Item draft=f.player.getInventory().getItem(f.slot(product.unfinished));check(Native950Tailoring.product(draft)==product,"Adorn preserves original unfinished-set work path");
  }
 }
 private static void select(Native950ProductionUiAcceptance.Fixture f,int id){
  Native950ProductionUiCatalog.Category target=null;for(Native950ProductionUiCatalog.Category c:Native950ProductionUiCatalog.forProduct(id))if(c.rootId==8466||c.id==8474){target=c;break;}
  check(target!=null,"Product has cache category "+id);
  if(f.menu().currentCategoryId()!=target.id){RS3ClientScriptMap root=RS3ClientScriptMap.getMap(8466);int index=-1;for(int i=0;i<root.getSize();i++)if(root.getIntValue(i)==target.id)index=i;check(index>=0,"Real dropdown ordinal");f.nativeButton(1371,28,-1,-1);f.nativeButton(1477,897,index,-1);}
  int index=-1;for(int i=0;i<target.displayIds.length;i++)if(target.displayIds[i]==id)index=i;
  f.nativeButton(1371,22,1+4*index,id);check(f.menu().selectedDisplayId()==id,"Actual native selected product "+id);
 }
 private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
}

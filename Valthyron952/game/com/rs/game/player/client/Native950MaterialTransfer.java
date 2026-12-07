package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Cache-authored660. Inventory and saved material balances commit together without callbacks between writes. */
public final class Native950MaterialTransfer {
 static final int FACE=660,ROOT=1477,HOST=736,WRAPPER=733;
 private static final Object KEY=new Object(),BUSY=new Object();private static Object verified;
 private static final class View {
  final WorldObject station;final WorldTile origin;final Object controller;final Channel channel;final long opened;
  int[] balances;Pending pending;
  View(Player p,WorldObject o){station=o instanceof Native950ArchaeologyTutorial.StorageView?o:new WorldObject(o);origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();opened=com.rs.utils.Utils.currentTimeMillis();}
 }
 private static final class Claim {
  final Native950Containers c;final Native950Containers.Snapshot inventory;final Item[] identities;final int[] stock;
  final Object controller,action;final Channel channel;final WorldTile origin;
  Claim(Player p){c=Native950Skilling.containers(p);inventory=c.inventorySnapshot();identities=p.getInventory().items.getItems().clone();stock=Native950Archaeology.materials(p);controller=p.getControlerManager().getControler();action=p.getActionManager().getAction();channel=p.getRealChannel();origin=new WorldTile(p);}
  boolean same(Player p,WorldObject o){
   if(!ready(p,o)||p.getRealChannel()!=channel||!origin.matches(p)||controller!=p.getControlerManager().getControler()
     ||p.getActionManager().getAction()!=action||Native950Skilling.containers(p)!=c||!c.ownsInventory(p)||!inventory.same(c.inventorySnapshot())||!Arrays.equals(stock,Native950Archaeology.materials(p)))return false;
   for(int i=0;i<28;i++)if(p.getInventory().getItem(i)!=identities[i])return false;return true;
  }
 }
 private static final class Pending {final Claim claim;final int slot,id;final boolean deposit;int ticks;Pending(Claim c,int s,int i,boolean d){claim=c;slot=s;id=i;deposit=d;}}
 private static View state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof View?(View)s:null;}
 private static boolean ordinary(Item i){try{return i!=null&&Native950ItemState.supported(i)&&Native950ItemState.capture(i).isEmpty();}catch(RuntimeException bad){return false;}}
 private static boolean ready(Player p,WorldObject o){
  return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked
   &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&(Native950Archaeology.isStation(o)||Native950Archaeology.isStorage(o))
   &&Native950Archaeology.reach(p,o)&&!Native950Thieving.underCombat(p)&&Native950Skilling.containers(p)!=null&&Native950Skilling.containers(p).ownsInventory(p);
 }
 static boolean isOpen(Player p){View v=state(p);return v!=null&&ready(p,v.station)&&v.origin.matches(p)&&v.channel==p.getRealChannel()
  &&v.controller==p.getControlerManager().getControler()&&p.getInterfaceManager().getInterfaceParentId(FACE)==(ROOT<<16|HOST);}
 static int clientId(int slot){return slot<0||slot>=45?-1:RS3ClientScriptMap.getMap(14058).getIntValue(slot+2);}
 static int clientSlot(int id){for(int i=0;i<45;i++)if(clientId(i)==id)return i;return -1;}
 public static void open(Player p,WorldObject o){
  if(!ready(p,o))return;verify();Native950ArchaeologyStorageUi.close(p);close(p);View v=new View(p,o);p.getTemporaryAttributtes().put(KEY,v);
  publish(p,v);p.getInventory().refresh();
  // The existing local server already grants all45 material types. This is a temporary view capacity,
  // not a saved qualification or a claim that an upgrade was purchased.
  v.channel.write(Native950Packets.varbitSmall(47022,Native950ArchaeologyState.progress(p).storageTier)); // BIG8: purchased capacity tier
  v.channel.write(Native950Packets.runClientScript(11145,512,352,0,0,ROOT<<16|WRAPPER));
  v.channel.write(Native950Packets.runClientScript(11145,512,334,0,0,ROOT<<16|HOST));
  v.channel.write(Native950Packets.openSub(ROOT,HOST,FACE,false));p.getInterfaceManager().registerNativeOpen(FACE,ROOT,HOST);
  v.channel.write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
  v.channel.write(Native950Packets.interfaceEvents(FACE,19,0,27,1086));v.channel.write(Native950Packets.interfaceEvents(FACE,26,0,44,1086));
  for(int component:new int[]{14,28,30})v.channel.write(Native950Packets.interfaceEvents(FACE,component,-1,-1,2));
  // Research requires the separate research/qualification system; leave this native control hidden.
  v.channel.write(Native950Packets.hideInterface(FACE,15,true));
  if(v.balances[0]>0||v.balances[1]>0)p.sendMessage("Tutorial materials are managed separately through the workbench menu.");v.channel.write(Native950Packets.runClientScript(1364));
 }
 private static void publish(Player p,View v){int[] stock=Native950Archaeology.materials(p),ids=new int[45],counts=new int[45];Arrays.fill(ids,-1);
  for(int i=0;i<45;i++){int id=clientId(i),s=Native950Archaeology.materialSlot(id);if(s<0)throw new IllegalStateException("Unmapped material "+id);if(stock[s]>0){ids[i]=id;counts[i]=stock[s];}}
  v.channel.write(Native950Packets.inventoryFull(885,false,ids,counts));v.balances=stock;
 }
 static void tick(Player p){View v=state(p);if(v==null)return;if(!isOpen(p)){close(p);return;}
  if(v.pending!=null&&++v.pending.ticks>100)cancel(p,v);if(!Arrays.equals(v.balances,Native950Archaeology.materials(p)))publish(p,v);
 }
 static boolean handle(Player p,Native950Actions.InterfaceAction a){
  if(a.interfaceId()!=FACE)return false;if(!isOpen(p)){close(p);return true;}View v=state(p);
  if(a.componentId()==14&&a.option()==1&&a.slot()==-1&&a.itemId()==-1){close(p);return true;}
  if(v.pending!=null||p.getTemporaryAttributtes().containsKey(BUSY))return true;
  boolean deposit=a.componentId()==19;boolean all=a.componentId()==28||a.componentId()==30;
  if(all){if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;deposit=a.componentId()==30;}
  else {
   if(!deposit&&a.componentId()!=26||a.slot()<0||a.slot()>=(deposit?28:45))return true;
   if(deposit){Item item=p.getInventory().getItem(a.slot());if(!ordinary(item)||item.getId()!=a.itemId())return true;if(clientSlot(item.getId())<0){p.sendMessage("This screen stores ordinary Archaeology materials. Manage tutorial materials through the workbench menu.");return true;}}
   else if(clientId(a.slot())!=a.itemId()||v.balances[Native950Archaeology.materialSlot(a.itemId())]<1)return true;
   if(a.option()==10){p.sendMessage(Native950Production.name(a.itemId()));return true;}if(a.option()<1||a.option()>5)return true;
  }
  Claim claim=new Claim(p);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
  try{if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),Native950ActionRouter.packetIdFor(a.option()))||state(p)!=v||!isOpen(p)||!claim.same(p,v.station))return true;}
  finally{p.getTemporaryAttributtes().remove(BUSY);}
  if(!all&&a.option()==5){Native950QuantityInput.verify();v.pending=new Pending(claim,a.slot(),a.itemId(),deposit);
   v.channel.write(Native950Packets.openSub(1477,750,1418,true));v.channel.write(Native950Packets.openSub(1418,2,1469,true));
   v.channel.write(Native950Packets.hideInterface(1477,748,false));v.channel.write(Native950Packets.runClientScript(17396,deposit?"How many materials would you like to deposit?":"How many materials would you like to withdraw?"));return true;
  }
  int count=all||a.option()==4?Integer.MAX_VALUE:a.option()==3?10:a.option()==2?5:1;
  transfer(p,v.station,deposit,all?-1:a.itemId(),all?-1:a.slot(),count);if(isOpen(p))publish(p,v);return true;
 }
 static boolean quantity(Player p,Native950Actions.CountDialogueAction a){View v=state(p);if(v==null||v.pending==null)return false;Pending pending=v.pending;cancel(p,v);
  if(a.count()<1||a.count()>Integer.MAX_VALUE||!isOpen(p)||!pending.claim.same(p,v.station))return true;
  transfer(p,v.station,pending.deposit,pending.id,pending.slot,(int)a.count());if(isOpen(p))publish(p,v);return true;
 }
 static boolean cancelInput(Player p){View v=state(p);if(v==null||v.pending==null)return false;cancel(p,v);return true;}
 private static void cancel(Player p,View v){if(v.pending==null)return;v.pending=null;
  if(p.getRealChannel()==v.channel&&v.channel.isActive())for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())v.channel.write(packet);
 }
 static boolean closeModal(Player p){View v=state(p);if(v==null)return false;if(!isOpen(p)){close(p);return false;}
  if(v.pending!=null){cancel(p,v);return true;}if(com.rs.utils.Utils.currentTimeMillis()-v.opened>=1500)close(p);return true;
 }
 public static void close(Player p){View v=state(p);if(v==null)return;
  boolean mounted=v.channel==p.getRealChannel()&&v.channel.isActive()&&p.getInterfaceManager().getInterfaceParentId(FACE)==(ROOT<<16|HOST);
  p.getTemporaryAttributtes().remove(KEY);
  if(v.channel==p.getRealChannel()&&v.channel.isActive())v.channel.write(Native950Packets.varbitSmall(47022,p.getVarsManager().getBitValue(47022)));
  if(!mounted){v.pending=null;return;}cancel(p,v);
  p.getInterfaceManager().unregisterNativeOpen(FACE);v.channel.write(Native950Packets.closeSub(ROOT,HOST));v.channel.write(Native950Packets.hideInterface(ROOT,WRAPPER,true));
  v.channel.write(Native950Packets.runClientScript(8389));v.channel.write(Native950Packets.runClientScript(1364));
 }
 /** id=-1 moves all supported ordinary material types; otherwise acts on the exact selected identity. */
 static boolean transfer(Player p,WorldObject o,boolean deposit,int id,int clickedSlot,int requested){
  if(requested<1||!ready(p,o)||p.getTemporaryAttributtes().containsKey(BUSY)||id!=-1&&Native950Archaeology.materialSlot(id)<0)return false;
  p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
  try{
   Claim claim=new Claim(p);int[] after=claim.stock.clone();List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();List<Item> output=new ArrayList<>();
   if(deposit){
    if(id!=-1){Item item=p.getInventory().getItem(clickedSlot);if(!ordinary(item)||item.getId()!=id)return false;}
    long left=requested;
    for(int n=0;n<29;n++){int slot=n==0?clickedSlot:n-1;if(slot<0||slot>=28||n>0&&slot==clickedSlot)continue;Item item=p.getInventory().getItem(slot);
     if(!ordinary(item)||id!=-1&&item.getId()!=id)continue;int saved=Native950Archaeology.materialSlot(item.getId());if(saved<0||state(p)!=null&&clientSlot(item.getId())<0)continue;if(Native950ArchaeologyGuild.capacityFull(p,after,saved))continue; // BIG8: 30/35/40/45 material types (wiki Material storage container)
     int take=(int)Math.min(item.getAmount(),id==-1?Integer.MAX_VALUE:left);take=Math.min(take,Integer.MAX_VALUE-after[saved]);if(take<1)continue;
     slots.add(slot);ids.add(item.getId());amounts.add(take);after[saved]+=take;left-=take;
    }
   }else{
    int[] materialIds=id==-1?ordinaryIds():new int[]{id};
    for(int material:materialIds){int saved=Native950Archaeology.materialSlot(material),available=Math.min(requested,after[saved]);if(available<1)continue;
     Native950ItemCatalog.Entry type=claim.c.itemType(material);int low=0,high=type.stackable?available:Math.min(28-output.size(),available);
     while(low<high){int count=low+(int)(((long)high-low+1)/2);List<Item> candidate=withOutput(output,material,count,type.stackable);
      if(claim.c.prepareItemExchange(new int[0],new int[0],new int[0],candidate.toArray(new Item[0])).result.moved>0)low=count;else high=count-1;}
     if(low>0){output=withOutput(output,material,low,type.stackable);after[saved]-=low;}
    }
   }
   if(slots.isEmpty()&&output.isEmpty()&&deposit&&Native950ArchaeologyGuild.capacityFull(p,after,-1)){p.sendMessage("Your material storage is full: it holds "+Native950ArchaeologyGuild.storageCapacity(p)+" types of material.");return false;}
   if(slots.isEmpty()&&output.isEmpty()){p.sendMessage(deposit?"No ordinary excavation materials can be deposited. Notes and modified items are not accepted.":"There are no matching stored materials, or your backpack has no room.");return false;}
   int[] selected=ints(slots),consumeIds=ints(ids),consumeAmounts=ints(amounts);
   Native950Containers.EquipmentChange plan=claim.c.prepareItemExchange(selected,consumeIds,consumeAmounts,output.toArray(new Item[0]));if(plan.result.moved==0)return false;
   View view=state(p);
   for(int i=0;i<consumeIds.length;i++)if(!p.getControlerManager().canDeleteInventoryItem(consumeIds[i],consumeAmounts[i]))return false;
   for(Item item:output)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
   if(!claim.same(p,o)||view!=null&&(state(p)!=view||!isOpen(p))||plan.commit().moved==0)return false;
   Native950Archaeology.restoreMaterials(p,after);p.getInventory().refresh();
   if(deposit&&(after[0]!=claim.stock[0]||after[1]!=claim.stock[1]))p.sendMessage("Tutorial materials are stored separately; withdraw them through the workbench menu.");if(view!=null)publish(p,view);return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 /** Same guarded commit boundary for restoration that consumes saved and carried materials together. */
 static boolean restore(Player p,WorldObject o,Native950Archaeology.RestorationPlan recipe,Item[] products,java.util.function.BooleanSupplier owner){
  if(!ready(p,o)||p.getTemporaryAttributtes().containsKey(BUSY))return false;p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
  try{Claim claim=new Claim(p);if(!Arrays.equals(recipe.before,claim.stock))return false;
   List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
   for(Item required:recipe.inputs){int left=required.getAmount();for(int slot=0;slot<28&&left>0;slot++){
    Item item=p.getInventory().getItem(slot);if(!ordinary(item)||item.getId()!=required.getId()||slots.contains(slot))continue;
    int take=Math.min(left,item.getAmount());slots.add(slot);ids.add(item.getId());amounts.add(take);left-=take;
   }if(left!=0)return false;}
   Native950Containers.EquipmentChange plan=claim.c.prepareItemExchange(ints(slots),ints(ids),ints(amounts),products);if(plan.result.moved==0)return false;
   for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),amounts.get(i)))return false;
   for(Item product:products)if(!p.getControlerManager().canAddInventoryItem(product.getId(),product.getAmount()))return false;
   if(!claim.same(p,o)||!owner.getAsBoolean()||plan.commit().moved==0)return false;Native950Archaeology.restoreMaterials(p,recipe.after);p.getInventory().refresh();return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 private static int[] ordinaryIds(){int[] ids=new int[45];for(int i=0;i<45;i++)ids[i]=clientId(i);return ids;}
 private static int[] ints(List<Integer> list){int[] a=new int[list.size()];for(int i=0;i<a.length;i++)a[i]=list.get(i);return a;}
 private static List<Item> withOutput(List<Item> prior,int id,int count,boolean stacked){List<Item> result=new ArrayList<>(prior);if(stacked)result.add(new Item(id,count));else for(int i=0;i<count;i++)result.add(new Item(id,1));return result;}
 public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Paired950 material cache required");
  try(InputStream in=Native950MaterialTransfer.class.getResourceAsStream("/native950/material-transfer-950.properties")){
   if(in==null)throw new IllegalStateException("Missing material transfer bindings");Properties pins=new Properties();pins.load(in);if(pins.size()!=111)throw new IllegalStateException("Material transfer pin count changed");
   for(String key:pins.stringPropertyNames()){String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));if(raw==null)throw new IllegalStateException("Missing "+key);StringBuilder sha=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))sha.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(sha.toString()))throw new IllegalStateException("Material asset changed "+key);}
  }catch(Exception e){throw new IllegalStateException("Material transfer verification failed",e);}verified=Cache.STORE;
 }
}

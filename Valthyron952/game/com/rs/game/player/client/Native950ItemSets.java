package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** The cache-authored GE Sets page, with transactional current-wiki recipes, not a GE order engine. */
public final class Native950ItemSets {
 static final class Recipe {
  final int ordinal,id;final int[] parts;
  Recipe(String[] s){ordinal=Integer.parseInt(s[0]);id=Integer.parseInt(s[1]);String[] p=s[2].split(",");parts=new int[p.length];for(int i=0;i<p.length;i++)parts[i]=Integer.parseInt(p[i]);}
 }
 private static final List<Recipe> RECIPES=load();
 private static Object verified;
 private final Player player;private final Channel channel;private final Native950Navigation navigation;private final Runnable refresh;
 private NPC clerk;private WorldTile origin;private Pending pending;
 Native950ItemSets(Player p,Channel c,Native950Navigation n,Runnable r){player=p;channel=c;navigation=n;refresh=r;}
 static List<Recipe> recipes(){return RECIPES;}
 static Recipe recipe(int id){for(Recipe r:RECIPES)if(r.id==id)return r;return null;}
 public static boolean handles(NPC n,int option){return n!=null&&n.isNative950()&&(n.getId()==1419||n.getId()==2240||n.getId()==2241||n.getId()==2593)
   &&(option==1&&"Exchange".equals(n.getNative950MenuOption(option))||option==3&&"Talk to".equals(n.getNative950MenuOption(option)))
   ||Native950DialogueClaims.exchangeOpensSets(n,option);} // r6 dialogue: the placed clerks' Exchange opens the same page until #32 exists
 private boolean readyNpc(NPC n){return n!=null&&player.isNative950()&&player.isActive()&&!player.hasFinished()&&!player.isDead()&&!player.isLocked()&&!player.closeInterfaceLocked
   &&channel.isActive()&&player.getRealChannel()==channel&&!player.hasWalkSteps()&&player.getNextWorldTile()==null&&!player.isNative950ForceMovementActive()&&player.getNextForceMovement()==null
   &&World.containsNPC(n)&&!n.isDead()&&!n.hasFinished()&&!n.isCantInteract()&&handles(n,1)&&player.getPlane()==n.getPlane()&&player.withinDistance(n,3)
   &&Native950NpcReach.canInteract(player,n);} // r7 reach: the clerk is served across the Exchange desk
 void context(NPC n){if(readyNpc(n)){clerk=n;origin=new WorldTile(player);}}
 void open(NPC n){if(!readyNpc(n))return;verify();navigation.close();clerk=n;origin=new WorldTile(player);navigation.openItemSets();}
 boolean inputActive(){return pending!=null;}
 boolean available(){return clerk!=null&&origin!=null&&origin.matches(player)&&readyNpc(clerk)&&navigation.isPage(5,3)
   &&player.getInterfaceManager().getInterfaceParentId(1719)==(1448<<16|3)
   &&player.getInterfaceManager().getInterfaceParentId(1721)==(1448<<16|5)
   &&player.getInterfaceManager().getInterfaceParentId(1720)==(1448<<16|7);}
 void opened(int menu,int page){if(menu!=5||page!=3)return;
  channel.write(Native950Packets.interfaceEvents(1719,6,0,182,62));
  channel.write(Native950Packets.interfaceEvents(1721,7,0,27,1038));
  channel.write(Native950Packets.runClientScript(12239));
  channel.write(Native950Packets.interfaceText(1720,4,"Select a set to view its components.<br>Exchange packs the pieces; exchange a backpack set to unpack it."));
 }
 void closed(int menu,int page){if(menu==5&&page==3)cancel();}
 void tick(){if(clerk!=null&&navigation.menu()!=5){cancel();clerk=null;origin=null;}else if(clerk!=null&&navigation.isPage(5,3)&&!available())navigation.close();if(pending!=null&&++pending.ticks>100)cancel();}
 boolean handle(Native950Actions.InterfaceAction a){
  if(a.interfaceId()!=1719&&a.interfaceId()!=1721)return false;
  if(!available())return true;
  boolean pack=a.interfaceId()==1719;
  if(a.componentId()!=(pack?6:7)||a.slot()<0||a.slot()>=(pack?RECIPES.size():28))return true;
  Recipe r=pack?RECIPES.get(a.slot()):recipe(a.itemId());if(r==null||a.itemId()!=r.id)return true;
  if(!pack){Item item=player.getInventory().getItem(a.slot());if(item==null||item.getId()!=r.id)return true;}
  int option=a.option();if(option!=1&&option!=2&&option!=3&&!(pack&&option==4)&&option!=(pack?5:10))return true;
  Native950Containers c=Native950Skilling.containers(player);if(c==null||!c.ownsInventory(player))return true;
  Native950Containers.Snapshot before=c.inventorySnapshot();Item[] identities=player.getInventory().items.getItems().clone();Object controller=player.getControlerManager().getControler();
  if(!player.getControlerManager().processButtonClick(a.interfaceId(),a.componentId(),a.slot(),a.itemId(),Native950ActionRouter.packetIdFor(option)))return true;
  if(!same(c,before,identities,controller))return true;
  if(option==1){describe(r);return true;}
  if(pack&&option==4){Native950GrandExchangeUi ui=Native950GrandExchangeUi.forPlayer(player);if(ui!=null)ui.selectBuy(r.id);return true;}
  if(option==5||option==10){player.sendMessage(name(r.id));return true;}
  if(pending!=null)return true; // A reply carries no request ID; never replace an outstanding prompt.
  if(option==2){exchange(r,pack,a.slot(),1);return true;}
  Native950QuantityInput.verify();pending=new Pending(r,pack,a.slot(),c,before,identities,controller);
  channel.write(Native950Packets.openSub(1477,750,1418,true));channel.write(Native950Packets.openSub(1418,2,1469,true));
  channel.write(Native950Packets.hideInterface(1477,748,false));channel.write(Native950Packets.runClientScript(17396,"How many sets would you like to exchange?"));return true;
 }
 private boolean same(Native950Containers c,Native950Containers.Snapshot before,Item[] identities,Object controller){
  if(!available()||Native950Skilling.containers(player)!=c||!c.ownsInventory(player)||controller!=player.getControlerManager().getControler()||!before.same(c.inventorySnapshot()))return false;
  for(int i=0;i<28;i++)if(player.getInventory().getItem(i)!=identities[i])return false;return true;
 }
 boolean quantity(Native950Actions.CountDialogueAction a){
  if(pending==null)return false;Pending claim=pending;cancel();long amount=a.count();
  if(amount<1||amount>Integer.MAX_VALUE||!same(claim.containers,claim.before,claim.identities,claim.controller))return true;
  exchange(claim.recipe,claim.pack,claim.slot,(int)amount);return true;
 }
 boolean cancel(){if(pending==null)return false;pending=null;
  for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())channel.write(packet);return true;}
 private void describe(Recipe r){StringBuilder b=new StringBuilder();for(int id:r.parts){if(b.length()>0)b.append("<br>");b.append(name(id));if(ItemDefinitions.getItemDefinitions(id).noted)b.append(" (noted)");}
  channel.write(Native950Packets.interfaceText(1720,4,b.toString()));}
 private static String name(int id){return Native950Production.name(id);}
 private static boolean ordinary(Item item){return Native950ItemState.supported(item)&&Native950ItemState.capture(item).isEmpty();}
 private int totalOrdinary(int id){long count=0;for(Item item:player.getInventory().items.getItems())if(item!=null&&item.getId()==id&&ordinary(item))count+=item.getAmount();return (int)Math.min(Integer.MAX_VALUE,count);}
 private boolean exchange(Recipe r,boolean pack,int clickedSlot,int requested){
  if(!available())return false;Native950Containers c=Native950Skilling.containers(player);if(c==null||!c.ownsInventory(player))return false;
  int[] consumes=pack?r.parts:new int[]{r.id},produces=pack?new int[]{r.id}:r.parts;
  int count=requested;for(int id:consumes)count=Math.min(count,totalOrdinary(id));
  boolean allStacked=true;for(int id:produces)if(c.itemType(id).stackable)count=Math.min(count,Integer.MAX_VALUE-totalOrdinary(id));else allStacked=false;
  if(!allStacked)count=Math.min(count,28/produces.length);
  if(!pack){Item clicked=player.getInventory().getItem(clickedSlot);if(clicked==null||clicked.getId()!=r.id||!ordinary(clicked))count=0;}
  for(;count>0;count--){
   LinkedHashMap<Integer,Integer> selected=new LinkedHashMap<>();
   for(int id:consumes){int left=count;
    if(!pack){Item item=player.getInventory().getItem(clickedSlot);int take=Math.min(left,item.getAmount());selected.put(clickedSlot,take);left-=take;}
    for(int slot=0;left>0&&slot<28;slot++){if(selected.containsKey(slot))continue;Item item=player.getInventory().getItem(slot);
     if(item==null||item.getId()!=id||!ordinary(item))continue;int take=Math.min(left,item.getAmount());selected.put(slot,take);left-=take;}
    if(left!=0)return false;
   }
   int[] slots=new int[selected.size()],ids=new int[slots.length],amounts=new int[slots.length];int index=0;
   for(Map.Entry<Integer,Integer> s:selected.entrySet()){slots[index]=s.getKey();ids[index]=player.getInventory().getItem(s.getKey()).getId();amounts[index++]=s.getValue();}
   List<Item> outputs=new ArrayList<>();for(int id:produces){if(c.itemType(id).stackable)outputs.add(new Item(id,count));else for(int i=0;i<count;i++)outputs.add(new Item(id,1));}
   Native950Containers.EquipmentChange plan=c.prepareItemExchange(slots,ids,amounts,outputs.toArray(new Item[outputs.size()]));
   if(plan.result.moved==0){if(allStacked)break;continue;}
   Object controller=player.getControlerManager().getControler();
   for(int i=0;i<ids.length;i++)if(!player.getControlerManager().canDeleteInventoryItem(ids[i],amounts[i]))return false;
   for(Item item:outputs)if(!player.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
   if(!available()||controller!=player.getControlerManager().getControler()||Native950Skilling.containers(player)!=c||!c.ownsInventory(player))return false;
   if(plan.commit().moved==0)return false;player.getInventory().refresh();refresh.run();channel.write(Native950Packets.runClientScript(12239));
   player.sendMessage("You exchange "+count+" "+name(r.id)+".");return true;
  }
  player.sendMessage("You need the unchanged component items and enough backpack space. Armour pieces must be unnoted and fully repaired.");return false;
 }
 private static final class Pending {
  final Recipe recipe;final boolean pack;final int slot;final Native950Containers containers;final Native950Containers.Snapshot before;final Item[] identities;final Object controller;int ticks;
  Pending(Recipe r,boolean p,int s,Native950Containers c,Native950Containers.Snapshot b,Item[] i,Object policy){recipe=r;pack=p;slot=s;containers=c;before=b;identities=i;controller=policy;}
 }
 private static List<Recipe> load(){List<Recipe> rows=new ArrayList<>();Set<Integer> ids=new HashSet<>();
  try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950ItemSets.class.getResourceAsStream("/native950/item-sets-950.tsv"),StandardCharsets.UTF_8))){String s;
   while((s=in.readLine())!=null){if(s.startsWith("#")||s.isEmpty())continue;Recipe r=new Recipe(s.split("\t"));if(r.ordinal!=rows.size()||!ids.add(r.id)||r.parts.length<2||r.parts.length>7)throw new IOException("Invalid set recipe");rows.add(r);}
   if(rows.size()!=183)throw new IOException("Incomplete950 sets");
  }catch(IOException e){throw new IllegalStateException(e);}return Collections.unmodifiableList(rows);}
 public static synchronized void verify(){if(verified==Cache.STORE)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Paired950 cache required");
  try(InputStream in=Native950ItemSets.class.getResourceAsStream("/native950/item-sets-950.properties")){Properties p=new Properties();p.load(in);
   for(String key:p.stringPropertyNames()){String[] ids=key.substring(4).split("/");byte[] data=Cache.STORE.getIndexes()[Integer.parseInt(ids[0])].getFile(Integer.parseInt(ids[1]),Integer.parseInt(ids[2]));
    if(data==null)throw new IOException("Missing set asset "+key);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))hash.append(String.format("%02x",b&255));if(!p.getProperty(key).equals(hash.toString()))throw new IOException("Set cache drift "+key);}
   for(Recipe r:RECIPES){ItemDefinitions set=Native950CacheItems.definition(r.id);if(set==null||set.noted||set.lendTemplateId!=-1)throw new IOException("Invalid set identity");
    for(int id:r.parts){ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.lendTemplateId!=-1||d.noted!=(r.id==55193))throw new IOException("Invalid set component "+id);}}
  }catch(Exception e){throw new IllegalStateException("Item sets verification failed",e);}verified=Cache.STORE;
 }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950GrandExchangeWire;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** The native950 Exchange105 and Sale History1638, backed only by the durable local order book.
 * All button identities, native search, history varps and money display derive from paired950 CS2.
 * No legacy910 GE writer/manager is used. Client editing is optimistic; every economic operation
 * revalidates the server draft, actual inventory and expected durable offer identity.
 */
public final class Native950GrandExchangeUi {
 private static final int[] CONTAINERS={523,524,525,526,527,528,783,784};
 private static final String LIVE="native950.grandexchange.ui";
 private static final int[][] HISTORY=historyBindings();
 private static Object verified;
 private final Player player;private final Channel channel;private final Native950Navigation navigation;private final Runnable refresh;
 private final Thread owner=Thread.currentThread();
 private final long[] published=new long[8];
 private List<Native950GrandExchange.History> historyRows=Collections.emptyList();
 private NPC clerk;private WorldTile origin;private java.util.function.BooleanSupplier collectionGuard;private long openedAt;
 private int slot=-1,item=-1,inventorySlot=-1,inventoryId=-1,quantity=1,pending,settle,percentUp,percentDown,activePage;
 private long price=1,offerId;private boolean buy=true;private int pendingTicks;
 public Native950GrandExchangeUi(Player p,Channel c,Native950Navigation n,Runnable r){player=p;channel=c;navigation=n;refresh=r;p.getTemporaryAttributtes().put(LIVE,this);}
 public static Native950GrandExchangeUi forPlayer(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(LIVE);return value instanceof Native950GrandExchangeUi?(Native950GrandExchangeUi)value:null;}
 public static void changed(Player p){Native950GrandExchangeUi ui=forPlayer(p);if(ui!=null&&ui.validContext()){ui.publishOffers();ui.publishMoney();if(ui.available())ui.publishQuotes();if(ui.collectionGuard!=null)ui.script(4114);}}
 public static boolean handles(NPC n,int option){if(n==null||!n.isNative950()||option<1||option>5)return false;boolean known=false;
  for(int id:new int[]{24853,24854,19911,19912,19913,19914,19915,24539,24540,24541,24542,1419,2240,2241,2593})if(n.getId()==id){known=true;break;}
  if(!known)return false;String op=n.getNative950MenuOption(option);return "Exchange".equals(op)||"History".equals(op)||"Favourites".equals(op);}
 public static int pageFor(NPC n,int option){if(!handles(n,option))return -1;String op=n.getNative950MenuOption(option);return "History".equals(op)?2:"Favourites".equals(op)?4:1;}
 public NPC contextNpc(){return validContext()?clerk:null;}
 public int selectedItemId(){return available()?item:-1;}
 public boolean inputActive(){return pending!=0;}
 public boolean validContext(){return collectionGuard!=null?collectionAvailable():Thread.currentThread()==owner&&clerk!=null&&origin!=null&&origin.matches(player)&&ready(clerk)&&navigation.menu()==5;}
 private boolean ready(NPC n){return n!=null&&player.isNative950()&&player.isActive()&&!player.hasFinished()&&!player.isDead()&&!player.isLocked()&&!player.closeInterfaceLocked
  &&channel.isActive()&&player.getRealChannel()==channel&&!player.hasWalkSteps()&&player.getNextWorldTile()==null&&!player.isNative950ForceMovementActive()&&player.getNextForceMovement()==null
  &&World.containsNPC(n)&&!n.isDead()&&!n.hasFinished()&&!n.isCantInteract()&&player.getPlane()==n.getPlane()&&player.withinDistance(n,3)&&Native950NpcReach.canInteract(player,n);}
 private boolean available(){return validContext()&&navigation.isPage(5,1)&&player.getInterfaceManager().getInterfaceParentId(105)==((1448<<16)|3)
  &&player.getInterfaceManager().getInterfaceParentId(107)==((1448<<16)|5);}
 /** Root's checked NPC router owns which Exchange clerk may establish this interaction. */
 public void open(NPC n,int page){if(!ready(n))return;verify();navigation.close();close();clerk=n;origin=new WorldTile(player);openedAt=System.nanoTime();navigation.openGrandExchange(page);}
 public void opened(int menu,int page){if(menu!=5)return;if(!validContext())return;boolean fresh=activePage!=page;activePage=page;if(fresh)cancel();verify();publishOffers();publishMoney();
  if(page==1){if(fresh){slot=-1;item=-1;offerId=0;inventorySlot=-1;inventoryId=-1;quantity=1;price=1;settle=3;}
   for(int k=0;k<8;k++){event(105,12+14*k,-1,-1,502);event(105,16+14*k,-1,-1,2);event(105,19+14*k,-1,-1,2);event(105,25+14*k,-1,-1,2);}
   for(int child:new int[]{131,153,170,172,173,174,175,176,177,178,185,187,188,190,192,194,202,203,212,213,225})event(105,child,-1,-1,2);
   for(int child:new int[]{189,193,205,207})event(105,child,-1,-1,6);
   event(107,7,0,27,6);event(651,0,-1,-1,2);event(651,1,-1,-1,2);
   bit(16219,percentUp);bit(16220,percentDown);if(fresh)resetDraft();else publishDraft();
  }else if(page==2){event(1638,11,0,39,6);publishHistory();}
 }
 public void closed(int menu,int page){if(menu==5){cancel();settle=0;activePage=0;if(page==2)historyRows=Collections.emptyList();}}
 public void tick(){if(collectionGuard!=null){if(!collectionAvailable())close();return;}if(clerk==null)return;if(!validContext()){if(navigation.menu()==5)navigation.close();close();return;}
  if(pending!=0&&++pendingTicks>100)cancel();
  if(settle>0&&--settle==0&&available()){script(9261);script(20881);publishMoney();}
 }
 public void close(){cancel();if(collectionGuard!=null){collectionGuard=null;if(player.getInterfaceManager().getInterfaceParentId(109)==((1477<<16)|736)){channel.write(Native950Packets.closeSub(1477,736));player.getInterfaceManager().unregisterNativeOpen(109);channel.write(Native950Packets.hideInterface(1477,733,true));script(8389);script(1364);}}clerk=null;origin=null;slot=-1;item=-1;offerId=0;settle=0;activePage=0;Arrays.fill(published,0);}
 public boolean closeModal(){if(!validContext())return false;if(System.nanoTime()-openedAt<800000000L)return true;if(collectionGuard!=null)close();else{navigation.close();close();}return true;}
 private boolean collectionAvailable(){return collectionGuard!=null&&Thread.currentThread()==owner&&channel.isActive()&&channel==player.getRealChannel()&&player.isActive()&&!player.hasFinished()&&!player.isDead()
  &&!player.isLocked()&&!player.closeInterfaceLocked&&!player.hasWalkSteps()&&player.getNextWorldTile()==null&&!player.isNative950ForceMovementActive()&&player.getNextForceMovement()==null
  &&origin!=null&&origin.matches(player)&&player.getInterfaceManager().getInterfaceParentId(109)==((1477<<16)|736)&&collectionGuard.getAsBoolean();}
 public void openCollection(NPC banker){if(banker!=null&&Native950Bankers.isBanker(banker)&&ready(banker))openCollection(()->ready(banker));}
 public void openCollection(java.util.function.BooleanSupplier guard){if(guard==null||!guard.getAsBoolean()||!player.isNative950()||!channel.isActive())return;verify();navigation.close();close();origin=new WorldTile(player);collectionGuard=guard;openedAt=System.nanoTime();
  channel.write(Native950Packets.openSub(1477,736,109,true));player.getInterfaceManager().registerNativeOpen(109,1477,736);
  channel.write(Native950Packets.hideInterface(1477,733,false));script(11145,470,302,0,0,(1477<<16)|733);script(11145,470,302,0,0,(1477<<16)|736);
  for(int child:new int[]{14,12,10,7,4,1,62,67}){event(109,child,0,0,6);event(109,child,2,2,6);}event(109,47,-1,-1,2);event(109,55,-1,-1,2);event(109,42,-1,-1,2);
  publishOffers();script(4114);script(1364);
 }
 public boolean cancel(){if(pending==0)return false;int old=pending;pending=0;pendingTicks=0;
  if(old>=3)for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())channel.write(packet);return true;}
 private void touched(){settle=0;}
 public boolean selectBuy(int id){if(!validContext())return false;Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(id);if(e==null)return false;
  int free=firstFree();if(free<0){message("You have no free Grand Exchange offer slots.");return false;}navigation.openGrandExchange(1);begin(free,true);selectItem(e.baseId);return true;}
 public void selectItem(int id){if(!available()||slot<0||!buy||offerId!=0)return;touched();Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(id);
  if(e==null){message("That item cannot be traded on this Grand Exchange.");publishDraft();return;}cancel();item=e.baseId;inventorySlot=-1;inventoryId=-1;quantity=1;price=Native950GrandExchangeCatalog.quote(e);if(price<1)message("No guide price is available for this item. Enter your own price.");publishDraft();}
 public boolean quantity(Native950Actions.CountDialogueAction action){if(pending==0)return false;int mode=pending;cancel();if(!available())return true;touched();long n=action.count();
  if(mode==3||mode==4){if(n<1||n>99){message("Choose a percentage from 1 to 99.");return true;}if(mode==3){percentDown=(int)n;bit(16220,(int)n);}else{percentUp=(int)n;bit(16219,(int)n);}script(20881);return true;}
  if(item<0||slot<0)return true;
  if(mode==1){if(n<1||n>Integer.MAX_VALUE){message("The quantity must be between 1 and 2,147,483,647.");publishDraft();return true;}quantity=(int)n;}
  else if(mode==2){if(n<1||n>Native950GrandExchangeWire.MAX_COINS){message("That price is outside the Grand Exchange range.");publishDraft();return true;}price=n;}
  publishDraft();return true;
 }
 public boolean handle(Native950Actions.InterfaceAction a){int face=a.interfaceId(),child=a.componentId(),option=a.option();
  if(face!=105&&face!=107&&face!=651&&face!=1638&&face!=109)return false;
  if(!validContext())return true;
  if(!player.getControlerManager().processButtonClick(face,child,a.slot(),a.itemId(),Native950ActionRouter.packetIdFor(option))||!validContext())return true;
  if(face==109){handleCollection(a);return true;}
  if(!validContext())return true;touched();
  if(face==1638){if(navigation.isPage(5,2)&&player.getInterfaceManager().getInterfaceParentId(1638)==((1448<<16)|3)&&child==11&&a.itemId()==-1&&a.slot()>=0&&a.slot()<40&&(option==1||option==2))repeatHistory(a.slot(),option==2);return true;}
  if(!available())return true;
  if(face==107){if(child==7&&a.slot()>=0&&a.slot()<28){if(option==1)sellSelection(a.slot(),a.itemId());else if(option==2)message(Native950Production.name(a.itemId()));}return true;}
  if(face==651){if(a.slot()==-1&&a.itemId()==-1&&option==1&&(child==0||child==1))collectAll(child==1);return true;}
  if(a.slot()!=-1)return true;
  int box=child>=12&&child<=110&&(child-12)%14==0?(child-12)/14:-1;
  if(box>=0){if(a.itemId()!=-1)return true;if(option==1)view(box);else if(option==2)abort(box);else if(option>=4&&option<=8)adjustExisting(box,option);return true;}
  if(a.itemId()!=-1&&child!=205&&child!=207)return true;
  for(int k=0;k<8;k++){if(child==16+14*k&&option==1){begin(k,true);return true;}if(child==19+14*k&&option==1){begin(k,false);return true;}if(child==25+14*k&&option==1){abort(k);return true;}}
  if(child==131&&option==1){cancel();resetDraft();return true;}
  if(child==153&&option==1){if(buy&&offerId==0)script(15031);return true;}
  if(child==225)return true; // Native text widget/search is entirely client-side; selected item arrives on32.
  if(child==202&&option==1){if(slot>=0)abort(slot);return true;}
  if(child==203&&option==1){repeatCurrent();return true;}
  if(child==205||child==207){if(option==1||option==2)collectOne(child,option,a.itemId());return true;}
  if((child==189||child==193)&&(option==2||option==1&&(child==189?percentDown:percentUp)==0)){requestPercent(child==189);return true;}
  if(option!=1||item<0||slot<0)return true;
  if(child==170||child==185){if(pending<3){cancel();pending=child==170?1:2;pendingTicks=0;if(child==185)channel.write(Native950Packets.varc(2236,11));}return true;}
  cancel();
  if(child==212){submit(false);return true;}if(child==213){submit(true);return true;}
  if(child==172)quantity=boundedQuantity((long)quantity+1);
  else if(child==173)quantity=Math.max(1,quantity-1);
  else if(child>=174&&child<=177){int add=child==174?1:child==175?10:child==176?100:1000;
   quantity=buy?boundedQuantity((long)quantity+add-(quantity==1&&add>1?1:0)):Math.min(heldItem(),child==177?Integer.MAX_VALUE:add);}
  else if(child==178){Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(item);if(e!=null&&e.buyLimit>0)quantity=boundedQuantity((long)quantity+e.buyLimit);}
  else if(child==187)price=Math.min(Native950GrandExchangeWire.MAX_COINS,price+1);
  else if(child==188)price=Math.max(1,price-1);
  else if(child==189)price=scalePrice(price,100-percentDown,false);
  else if(child==190)price=scalePrice(price,95,false);
  else if(child==192)price=scalePrice(price,105,true);
  else if(child==193)price=scalePrice(price,100+percentUp,true);
  else if(child==194){Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(item);long guide=e==null?-1:Native950GrandExchangeCatalog.quote(e);if(guide>0)price=guide;else message("No guide price is available for this item. Your price has been kept.");}
  else return true;
  if(quantity<1)quantity=1;publishDraft();return true;
 }
 private void requestPercent(boolean down){if(pending!=0)return;Native950QuantityInput.verify();pending=down?3:4;pendingTicks=0;
  channel.write(Native950Packets.openSub(1477,750,1418,true));channel.write(Native950Packets.openSub(1418,2,1469,true));
  channel.write(Native950Packets.hideInterface(1477,748,false));script(17396,"Enter the "+(down?"decrease":"increase")+" percentage (1-99):");}
 private void begin(int target,boolean isBuy){if(!available()||target<0||target>7)return;List<Native950GrandExchange.Offer> offers=Native950GrandExchange.snapshot(player);
  if(offers.get(target)!=null){view(target);return;}cancel();slot=target;offerId=0;item=-1;inventoryId=-1;inventorySlot=-1;quantity=1;price=1;buy=isBuy;publishDraft();
  script(isBuy?15028:15035,target);}
 private void view(int target){List<Native950GrandExchange.Offer> offers=Native950GrandExchange.snapshot(player);Native950GrandExchange.Offer o=offers.get(target);
  if(o==null){begin(target,true);return;}if(published[target]!=o.id){publishOffers();message("That offer has changed; please select it again.");return;}
  cancel();slot=target;offerId=o.id;item=o.itemId;quantity=o.quantity;price=o.unitPrice;buy=o.buy;inventorySlot=-1;inventoryId=-1;var(9457,o.quantity);longVar(9458,o.unitPrice);publishDraft();}
 private void sellSelection(int invSlot,int expected){Item source=player.getInventory().getItem(invSlot);if(source==null||source.getId()!=expected){message("The item in that slot has changed.");return;}
  Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(expected);if(e==null||!Native950ItemState.supported(source)||!Native950ItemState.capture(source).isEmpty()){message("That item cannot be sold on the Grand Exchange.");return;}
  if(slot<0||offerId!=0||buy){int free=firstFree();if(free<0){message("You have no free Grand Exchange offer slots.");return;}begin(free,false);}
  cancel();buy=false;item=e.baseId;inventorySlot=invSlot;inventoryId=expected;quantity=heldItem();price=Native950GrandExchangeCatalog.quote(e);if(price<1)message("No guide price is available for this item. Enter your own price.");publishDraft();}
 // Amendments specify the total offer quantity, including filled units even after proceeds were collected.
 private int heldItem(){long total=0;for(Item held:player.getInventory().items.getItems())if(held!=null&&Native950GrandExchangeCatalog.canonical(held)==item)total+=held.getAmount();Native950GrandExchange.Offer o=offerId==0?null:current(slot);if(o!=null&&o.id==offerId&&o.active&&!o.buy&&o.itemId==item)total+=o.quantity;return boundedQuantity(total);}
 private int firstFree(){List<Native950GrandExchange.Offer> all=Native950GrandExchange.snapshot(player);for(int i=0;i<8;i++)if(all.get(i)==null)return i;return -1;}
 private Native950GrandExchange.Offer current(int target){if(target<0||target>7)return null;Native950GrandExchange.Offer o=Native950GrandExchange.snapshot(player).get(target);
  return o!=null&&published[target]==o.id?o:null;}
 private void submit(boolean update){if(!available()||item<0||slot<0)return;if(price<1){message("Enter a price of at least one coin before confirming the offer.");publishDraft();return;}Native950GrandExchange.Result r;
  if(update){Native950GrandExchange.Offer o=current(slot);if(o==null||o.id!=offerId||!o.active){message("That offer can no longer be updated.");publishOffers();return;}r=Native950GrandExchange.update(player,slot,o.id,quantity,price);}
  else{if(offerId!=0)return;r=buy?Native950GrandExchange.submitBuy(player,slot,item,quantity,price):Native950GrandExchange.submitSell(player,slot,inventorySlot,inventoryId,quantity,price);}
  result(r);if(r.success){Native950GrandExchange.Offer o=Native950GrandExchange.snapshot(player).get(slot);if(o!=null){offerId=o.id;quantity=o.quantity;price=o.unitPrice;}publishDraft();}}
 private void abort(int target){Native950GrandExchange.Offer o=current(target);if(o==null||!o.active)return;result(Native950GrandExchange.cancel(player,target,o.id));if(slot==target)publishDraft();}
 private void adjustExisting(int target,int option){Native950GrandExchange.Offer o=current(target);if(o==null||!o.active)return;long changedPrice;
  if(option==6){changedPrice=Native950GrandExchangeCatalog.guidePrice(o.itemId);if(changedPrice<1){message("No guide price is available for this item. Your offer has been kept.");publishOffers();return;}}
  else if(option==4||option==8){int pct=option==4?percentDown:percentUp;if(pct==0){view(target);requestPercent(option==4);return;}changedPrice=scalePrice(o.unitPrice,option==4?100-pct:100+pct,option==8);}
  else changedPrice=scalePrice(o.unitPrice,option==5?95:105,option==7);
  result(Native950GrandExchange.update(player,target,o.id,o.quantity,changedPrice));if(slot==target){Native950GrandExchange.Offer now=current(target);if(now!=null){offerId=now.id;quantity=now.quantity;price=now.unitPrice;}publishDraft();}}
 private void collectOne(int child,int option,int claimed){Native950GrandExchange.Offer o=current(slot);if(o==null||o.id!=offerId)return;
  if(child==207&&(o.collectItems==0||o.collectCoins==0))return;boolean items=child==205&&o.collectItems>0;boolean coins=!items;
  if(items&&o.collectItems==0||coins&&o.collectCoins==0)return;
  if(claimed!=-1&&(coins?claimed!=995&&claimed!=54830:claimed!=o.itemId))return;
  Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(o.itemId);
  boolean noted=items&&e!=null&&!e.stackable&&e.noteId>=0&&(o.collectItems>1?option==1:option==2);
  result(Native950GrandExchange.collect(player,slot,o.id,items,coins,noted,false));
  if(Native950GrandExchange.snapshot(player).get(slot)==null)resetDraft();else publishDraft();}
 private void handleCollection(Native950Actions.InterfaceAction a){if(!collectionAvailable())return;int child=a.componentId(),op=a.option();
  if(child==42&&op==1&&a.slot()==-1&&a.itemId()==-1){close();return;}
  if((child==47||child==55)&&op==1&&a.slot()==-1&&a.itemId()==-1){collectAll(child==47);return;}
  int target=-1;int[] children={14,12,10,7,4,1,62,67};for(int k=0;k<8;k++)if(child==children[k])target=k;
  if(target<0||(a.slot()!=0&&a.slot()!=2)||(op!=1&&op!=2))return;Native950GrandExchange.Offer o=current(target);if(o==null)return;
  if(a.slot()==2&&(o.collectItems==0||o.collectCoins==0))return;boolean items=a.slot()==0&&o.collectItems>0,coins=!items;
  if(items&&o.collectItems==0||coins&&o.collectCoins==0)return;int expected=items?o.itemId:995;if(a.itemId()!=-1&&(coins?a.itemId()!=995&&a.itemId()!=54830:a.itemId()!=expected))return;
  Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(o.itemId);boolean noted=items&&e!=null&&!e.stackable&&e.noteId>=0&&(o.collectItems>1?op==1:op==2);
  result(Native950GrandExchange.collect(player,target,o.id,items,coins,noted,false));script(4114);
 }
 private void collectAll(boolean bank){for(int k=0;k<8;k++){Native950GrandExchange.Offer o=current(k);if(o!=null&&(o.collectItems>0||o.collectCoins>0))result(Native950GrandExchange.collect(player,k,o.id,true,true,!bank,bank));}if(slot>=0&&Native950GrandExchange.snapshot(player).get(slot)==null)resetDraft();}
 private void repeatCurrent(){Native950GrandExchange.Offer o=current(slot);if(o==null||o.active)return;int id=o.itemId,q=o.quantity;long value=o.unitPrice;boolean buying=o.buy;int oldSlot=slot;
  result(Native950GrandExchange.collect(player,slot,o.id,true,true,true,false));if(Native950GrandExchange.snapshot(player).get(oldSlot)!=null)return;begin(oldSlot,buying);prepareRepeat(id,q,value,buying);}
 private void repeatHistory(int row,boolean immediate){List<Native950GrandExchange.History> entries=historyRows;if(row>=entries.size())return;Native950GrandExchange.History h=entries.get(row);
  int free=firstFree();if(free<0){message("You have no free Grand Exchange offer slots.");return;}navigation.openGrandExchange(1);begin(free,h.buy);prepareRepeat(h.itemId,h.quantity,Math.max(1,h.gross/Math.max(1,h.quantity)),h.buy);if(immediate&&item>=0)submit(false);}
 private void prepareRepeat(int id,int q,long value,boolean buying){Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(id);if(e==null)return;item=e.baseId;buy=buying;price=value;quantity=q;
  if(!buy){inventorySlot=-1;for(int n=0;n<28;n++){Item held=player.getInventory().getItem(n);if(held!=null&&Native950GrandExchangeCatalog.canonical(held)==item){inventorySlot=n;inventoryId=held.getId();break;}}
   if(inventorySlot<0){message("You do not have that item to sell.");item=-1;return;}quantity=Math.min(q,heldItem());}publishDraft();}
 private void result(Native950GrandExchange.Result r){if(r.reason!=null&&!r.reason.isEmpty())message(r.reason);if(r.success){refresh.run();publishOffers();publishMoney();}}
 private void resetDraft(){slot=-1;item=-1;offerId=0;quantity=1;price=1;inventorySlot=-1;inventoryId=-1;publishDraft();script(9261);}
 private void publishDraft(){if(!available())return;
  Native950GrandExchangeCatalog.Entry e=item<0?null:Native950GrandExchangeCatalog.entry(item);
  var(138,slot);var(139,slot<0?-1:buy?0:1);var(136,quantity);longVar(137,price);var(135,item);publishQuotes();
  // 588 releases the native optimistic qty/price debounce. The authoritative137 remains long.
  script(588);if(e!=null)channel.write(Native950Packets.interfaceText(105,140,""));
 }
 private void publishQuotes(){if(!available())return;Native950GrandExchangeCatalog.Entry e=item<0?null:Native950GrandExchangeCatalog.entry(item);
  longVar(140,e==null?-1:Native950GrandExchangeCatalog.quote(e));longVar(13483,e==null?-1:Native950GrandExchange.recentPrice(player,item));
  int limit=e==null?0:Math.max(0,e.buyLimit),remaining=e==null?0:Native950GrandExchange.remainingBuyLimit(player,item);
  var(9464,limit);var(9465,item);var(13484,limit-Math.max(0,Math.min(limit,remaining)));
  long reset=e==null?0:Native950GrandExchange.buyLimitReset(player,item),left=Math.max(0,reset-System.currentTimeMillis());
  // Native20876 accepts client cycles (50/second), draws the limit and owns its countdown.
  script(20876,(int)Math.min(Integer.MAX_VALUE,(left+19)/20));
 }
 private void publishOffers(){if(!validContext())return;
  // Paired CS217081: each slot owns one nibble of10749. Version0 means pre-tax;
  // version1 enables native593/594 net proceeds and the authored sales-tariff tooltip.
  // Offer84 continues carrying the full gross; collection containers carry actual net.
  var(10749,0x11111111);List<Native950GrandExchange.Offer> all=Native950GrandExchange.snapshot(player);
  for(int k=0;k<8;k++){Native950GrandExchange.Offer o=all.get(k);published[k]=o==null?0:o.id;
   channel.write(o==null?Native950GrandExchangeWire.offer(k,0,-1,0,0,0,0):Native950GrandExchangeWire.offer(k,o.status,o.itemId,o.unitPrice,o.quantity,o.filled,o.gross));
   channel.write(Native950GrandExchangeWire.collection(CONTAINERS[k],o==null?-1:o.itemId,o==null?0:boundedQuantity(o.collectItems),o==null?0:o.collectCoins));}
 }
 private void publishMoney(){if(!validContext())return;channel.write(Native950MoneyPouchUi.counterPacket(player.getMoneyPouchValue()));if(navigation.isPage(5,1))script(11047);} // COINS64: the pouch as its two stacks (995 + 54830)
 // Freeze the forty displayed identities while this page is open. A new fill cannot shift an
 // Immediate-repeat actor to a different item; explicitly refreshing the tab loads new rows.
 private void publishHistory(){List<Native950GrandExchange.History> entries=Native950GrandExchange.history(player);historyRows=new ArrayList<>(entries);
  for(int k=39;k>=0;k--){Native950GrandExchange.History h=k<entries.size()?entries.get(k):null;int[] row=HISTORY[k];
   bit(row[1],h==null?0:h.buy?0:1);var(row[2],h==null?0:h.quantity);longVar(row[3],h==null?0:h.gross);var(row[0],h==null?-1:h.itemId);}
  script(11602,(1638<<16)|10,(1638<<16)|11);
 }
 private void event(int face,int child,int from,int to,int mask){channel.write(Native950Packets.interfaceEvents(face,child,from,to,mask));}
 private void var(int id,int value){player.getVarsManager().setVar(id,value);channel.write(Native950Packets.varp(id,value));}
 private void longVar(int id,long value){channel.write(Native950Packets.varpLong(id,value));}
 private void bit(int id,int value){player.getVarsManager().setVarBit(id,value);channel.write(Native950Packets.varbitSmall(id,value));}
 private void script(int id,Object...args){channel.write(Native950Packets.runClientScript(id,args));}
 private void message(String text){player.sendMessage(text);}
 static int boundedQuantity(long amount){return (int)Math.min(Integer.MAX_VALUE,Math.max(0,amount));}
 static long scalePrice(long current,int percent,boolean roundUp){if(current<1||percent<1||percent>199)throw new IllegalArgumentException("GE price adjustment");
  java.math.BigInteger n=java.math.BigInteger.valueOf(current).multiply(java.math.BigInteger.valueOf(percent));n=n.divide(java.math.BigInteger.valueOf(100));
  // Native16795/20458: truncate the percentage, but change by at least one coin.
  n=roundUp?n.max(java.math.BigInteger.valueOf(current+1)):n.min(java.math.BigInteger.valueOf(current-1));
  return n.max(java.math.BigInteger.ONE).min(java.math.BigInteger.valueOf(Native950GrandExchangeWire.MAX_COINS)).longValue();}
 private static int[][] historyBindings(){List<int[]> rows=new ArrayList<>();try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950GrandExchangeUi.class.getResourceAsStream("/native950/grand-exchange-history-950.tsv"),StandardCharsets.US_ASCII))){String s;while((s=in.readLine())!=null){if(s.isEmpty()||s.startsWith("#"))continue;String[] f=s.split("\t");if(Integer.parseInt(f[0])!=rows.size())throw new IOException("History row order");rows.add(new int[]{Integer.parseInt(f[1]),Integer.parseInt(f[2]),Integer.parseInt(f[3]),Integer.parseInt(f[4])});}}catch(Exception e){throw new IllegalStateException("GE history bindings",e);}if(rows.size()!=40)throw new IllegalStateException("GE history row count");return rows.toArray(new int[40][]);}
 public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("GE requires paired950 cache");
  try(InputStream in=Native950GrandExchangeUi.class.getResourceAsStream("/native950/grand-exchange-ui-950.properties")){Properties pins=new Properties();if(in==null)throw new IOException("Missing GE UI pins");pins.load(in);
   for(String key:pins.stringPropertyNames()){String[] part=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(part[0])].getFile(Integer.parseInt(part[1]),Integer.parseInt(part[2]));if(raw==null)throw new IOException("Missing "+key);
    StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(hash.toString()))throw new IOException("Changed "+key);}
  }catch(Exception e){throw new IllegalStateException("GE UI cache verification failed",e);}verified=Cache.STORE;
 }
}

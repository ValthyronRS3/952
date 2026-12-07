package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.*;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Encrypted native UI -> real journalled GE, using a newly created disposable save directory. */
public final class Native950GrandExchangeEconomicUiAcceptance {
 private static int checks,inputs;private static Path directory;
 public static void main(String[] args)throws Exception {
  directory=Files.createTempDirectory("native950-ge-ui-economy-");
  Path settings=directory.resolve("settings.properties");Files.write(settings,Arrays.asList("grandExchange.autoFill=true"),StandardCharsets.UTF_8);
  System.setProperty(Native950ServerSettings.PATH_PROPERTY,settings.toString());
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950GrandExchangeUi.verify();
  Native950World.getInstance().execute(()->{check();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("GE ECONOMIC UI PASS: "+checks+" assertions / "+inputs+" encrypted inputs; journalled buy/sell/autofill/refunds, amend/cancel, eight slots, partial long-money collection, frozen history identities, Favourites. Disposable saves only: "+directory);
 }
 private static void check()throws Exception {
  try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture();Endpoint endpoint=new Endpoint(f,directory.resolve("players"))) {
   Native950GrandExchange.setListener(Native950GrandExchangeUi::changed);
   Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
   NPC clerk=NPC.createNative950Diagnostic(1419,f.player.transform(1,0,0));World.addNative950Npc(clerk);World.updateEntityRegion(clerk);f.run(2);view.synchronize(f.player,f.channel,15,true);f.drain();
   try {
    f.clear();endpoint.seed(1000000);open(f,clerk);Native950GrandExchangeUi ui=Native950GrandExchangeUi.forPlayer(f.player);
    require(Native950GrandExchange.available(f.player)&&Native950ServerSettings.grandExchangeAutoFill(),"Disposable store/config not active");
    require(Native950GrandExchange.snapshot(f.player).size()==8&&Native950ItemSetsAcceptance.events(f,105,114,65535,65535,2),"Local members policy must publish and arm all eight offer slots");
    require(Integer.valueOf(0x11111111).equals(f.varps.get(10749)),"Native tax-version nibbles were not published for all eight slots");
    button(f,105,16,-1,-1,1);selection(f,63871);require(number(ui,"price")==0,"Missing guide price defaulted to a one-coin offer");button(f,105,212,-1,-1,1);
    require(offer(f,0)==null&&f.player.getMoneyPouchValue()==1000000,"Unpriced offer entered escrow");
    price(f,50000);button(f,105,194,-1,-1,1);require(number(ui,"price")==50000,"Missing guide reset an explicitly chosen price");button(f,105,212,-1,-1,1);
    require(offer(f,0)!=null&&offer(f,0).active&&offer(f,0).filled==0&&offer(f,0).unitPrice==50000,"Explicitly priced cache item failed or used invented autofill");
    button(f,105,12,-1,-1,6);require(offer(f,0).unitPrice==50000,"Overview guide action changed an unpriced item offer");
    button(f,105,202,-1,-1,1);button(f,651,0,-1,-1,1);require(offer(f,0)==null&&f.player.getMoneyPouchValue()==1000000,"Unpriced item cancellation lost escrow");
    long guide=Native950GrandExchangeCatalog.guidePrice(1511);require(guide>3&&guide<100000,"Expected paired log guide price");
    buy(f,0,1511,3,guide+20);button(f,105,212,-1,-1,1);
    Native950GrandExchange.Offer bought=offer(f,0);require(bought!=null&&!bought.active&&bought.filled==3&&bought.gross==3*guide&&bought.collectCoins==60,"Encrypted buy/autofill failed");
    require(f.player.getMoneyPouchValue()==1000000-3*(guide+20),"Buy escrow did not debit actual pouch");
    long firstId=bought.id;button(f,105,212,-1,-1,1);require(offer(f,0).id==firstId,"Duplicate confirm recreated offer");
    button(f,105,205,-1,1511,2);require(f.amount(1511)==3&&offer(f,0).collectItems==0,"Unnoted native collection option failed");
    button(f,105,207,-1,995,1); // Remaining money moves to the primary slot when items are gone.
    require(offer(f,0)!=null&&offer(f,0).collectCoins==60,"Stale second collection target accepted");
    button(f,105,205,-1,995,1);require(offer(f,0)==null&&f.player.getMoneyPouchValue()==1000000-3*guide,"Overbid refund lost or doubled");
    require(endpoint.store.load(f.player.getUsername()).skillProgress().moneyPouch()==f.player.getMoneyPouchValue(),"Pouch not committed to disposable character");
    button(f,107,7,f.slot(1511),1511,1);quantity(f,2);price(f,guide);button(f,105,212,-1,-1,1);
    Native950GrandExchange.Offer sold=offer(f,0);long net=2*guide-Native950GrandExchangeCatalog.tax(1511,guide,2);
    require(sold!=null&&!sold.buy&&sold.filled==2&&sold.collectCoins==net&&f.amount(1511)==1,"Encrypted sell did not debit exact inventory/tax");
    button(f,105,205,-1,995,1);require(offer(f,0)==null&&f.player.getMoneyPouchValue()==1000000-3*guide+net,"Sale proceeds collection wrong");

    buy(f,7,1511,2,1);button(f,105,212,-1,-1,1);Native950GrandExchange.Offer old=offer(f,7);
    require(old!=null&&old.active&&old.filled==0,"Eighth slot or underpriced autofill rule failed");
    price(f,2);button(f,105,213,-1,-1,1);Native950GrandExchange.Offer amended=offer(f,7);
    require(amended.id!=old.id&&amended.quantity==2&&amended.unitPrice==2&&number(ui,"offerId")==amended.id,"Amend lost new durable offer identity");
    button(f,105,110,-1,-1,7);Native950GrandExchange.Offer raised=offer(f,7);
    require(raised.id!=amended.id&&raised.unitPrice==3&&number(ui,"offerId")==raised.id,"Offer-box price change left stale selected identity");
    button(f,105,202,-1,-1,1);require(offer(f,7).cancelled&&offer(f,7).collectCoins==6,"Cancel did not release exact remaining reserve");
    button(f,105,205,-1,995,1);require(offer(f,7)==null,"Cancelled eighth slot not collectible");

    // Each native overview X is a distinct authored operation1, not the card's operation2.
    for(int n=0;n<8;n++){
     long before=f.player.getMoneyPouchValue();buy(f,n,1511,1,1);button(f,105,212,-1,-1,1);button(f,105,131,-1,-1,1);
     require(Native950ItemSetsAcceptance.events(f,105,25+14*n,65535,65535,2),"Overview Abort actor not armed for slot"+n);
     button(f,105,25+14*n,0,-1,1);button(f,105,25+14*n,-1,1511,1);button(f,105,25+14*n,-1,-1,2);
     require(offer(f,n).active,"Forged overview Abort action changed slot"+n);
     button(f,105,25+14*n,-1,-1,1);require(offer(f,n).cancelled&&offer(f,n).collectCoins==1,"Overview X failed slot"+n);
     button(f,651,0,-1,-1,1);require(offer(f,n)==null&&f.player.getMoneyPouchValue()==before,"Overview X refund conservation slot"+n);
     button(f,105,25+14*n,-1,-1,1);require(f.player.getMoneyPouchValue()==before,"Stale overview X changed already collected slot"+n);
    }

    buy(f,0,1511,1,guide);button(f,105,144,0,-1,1);require(Native950GrandExchange.favourites(f.player).equals(Arrays.asList(1511)),"Offer-editor star did not persist favourite");
    tab(f,4);button(f,707,12,3,-1,1);selection(f,1521);require(Native950GrandExchange.favourites(f.player).equals(Arrays.asList(1511,1521)),"Native favourite Add search failed");
    button(f,707,12,2,-1,1);selection(f,1513);require(Native950GrandExchange.favourites(f.player).equals(Arrays.asList(1513,1521)),"Native favourite Edit search failed");
    button(f,707,12,4,-1,1);require(Native950GrandExchange.favourites(f.player).equals(Arrays.asList(1513)),"Native favourite Remove failed");
    button(f,707,12,0,-1,1);require(ui.selectedItemId()==1513&&bool(ui,"buy"),"Native favourite Buy did not open editor");
    Native950GrandExchangeBook disk=Native950GrandExchangeBook.decode(endpoint.store.loadExchange());require(disk.account(f.player.getUsername()).favourites.equals(Arrays.asList(1513)),"Favourites not persisted in ledger");

    tab(f,2);List<Native950GrandExchange.History> visible=new ArrayList<>(Native950GrandExchange.history(f.player));
    require(!visible.isEmpty()&&!visible.get(0).buy&&visible.get(0).itemId==1511,"Expected real latest sale history");
    Native950GrandExchange.Result asynchronous=Native950GrandExchange.submitBuy(f.player,1,1521,1,Native950GrandExchangeCatalog.guidePrice(1521));
    require(asynchronous.success&&Native950GrandExchange.history(f.player).get(0).itemId==1521,"Asynchronous fill did not shift backend history");
    button(f,1638,11,0,-1,1);require(ui.selectedItemId()==1511&&!bool(ui,"buy"),"History actor shifted to a different item after an asynchronous fill");
    tab(f,2);button(f,1638,11,0,1521,2);require(ui.selectedItemId()==-1,"Forged history item accepted");
    button(f,1638,11,0,-1,1);require(ui.selectedItemId()==1521&&bool(ui,"buy"),"Explicit history refresh did not load new identities");
    button(f,651,0,-1,-1,1);require(offer(f,1)==null&&f.amount(Native950GrandExchangeCatalog.collectionId(1521,true))==1,"Collect All did not collect real completed offer");

    // Sell All amends a TOTAL quantity, including units already sold, even after their coins are collected.
    tab(f,1);endpoint.seed(1000000,new Item(1512,10));button(f,107,7,0,1512,1);price(f,guide+100);button(f,105,212,-1,-1,1);
    require(offer(f,0).active&&offer(f,0).quantity==10,"Partial-sale test offer was not posted");
    require(Native950GrandExchange.submitBuy(f.player,1,1511,4,guide+100).success,"Partial-sale counterpart failed");
    require(offer(f,0).filled==4&&offer(f,0).remaining==6,"Expected four filled and six pending sale units");
    button(f,105,12,-1,-1,1);button(f,105,205,-1,995,1);button(f,105,177,-1,-1,1);
    require(number(ui,"quantity")==10,"Sell All subtracted already filled units from the amendment total");
    price(f,guide+101);button(f,105,213,-1,-1,1);
    require(offer(f,0).quantity==10&&offer(f,0).filled==4&&offer(f,0).remaining==6&&offer(f,0).collectItems==0,"Amendment accidentally returned unfilled escrow");
    button(f,105,202,-1,-1,1);button(f,651,0,-1,-1,1);
    require(offer(f,0)==null&&offer(f,1)==null&&f.amount(1512)==10,"Partial-sale amendment/collection did not conserve all ten items");

    endpoint.seed(Integer.MAX_VALUE,new Item(995,Integer.MAX_VALUE));buy(f,0,1511,1500000000,2);button(f,105,212,-1,-1,1);
    require(offer(f,0)!=null&&offer(f,0).active&&offer(f,0).filled==0,"Long escrow setup failed");
    button(f,105,202,-1,-1,1);f.run(1);require(offer(f,0).collectCoins==3000000000L,"Long cancelled escrow truncated");
    require(collectionMoney(f,523)==3000000000L,"Native995/54830 collection presentation truncated");
    for(int n=0;n<28;n++)f.player.getInventory().items.set(n,new Item(2347));f.player.setMoneyPouchValue(Native950Coins.MAX);endpoint.checkpoint();/* COINS64: full pouch = the wiki maximum */
    ui.openCollection(()->true);button(f,109,14,0,54830,1);require(offer(f,0).collectCoins==3000000000L,"Full inventory should retain long claim");
    f.player.getInventory().items.set(0,null);endpoint.checkpoint();button(f,109,14,0,54830,1);
    require(f.amount(995)==Integer.MAX_VALUE&&offer(f,0).collectCoins==852516353L,"High-denomination collection lost durable overflow");
    f.player.getInventory().items.set(0,null);endpoint.checkpoint();button(f,109,14,0,995,1);
    require(f.amount(995)==852516353&&offer(f,0)==null,"Second collection failed to consume exact remaining long claim");
    button(f,109,14,0,995,1);require(f.amount(995)==852516353,"Duplicate collection generated coins");
    disk=Native950GrandExchangeBook.decode(endpoint.store.loadExchange());require(disk.offer(f.player.getUsername(),0)==null,"Final collection not journalled");
   } finally {if(!clerk.hasFinished())World.removeNative950Npc(clerk);view.close();}
  }
 }
 private static void buy(Native950ProductionThirdPassAcceptance.Fixture f,int slot,int id,int qty,long unit){button(f,105,16+14*slot,-1,-1,1);selection(f,id);quantity(f,qty);price(f,unit);}
 private static void quantity(Native950ProductionThirdPassAcceptance.Fixture f,int qty){button(f,105,170,-1,-1,1);count(f,114,qty);}
 private static void price(Native950ProductionThirdPassAcceptance.Fixture f,long value){button(f,105,185,-1,-1,1);count(f,120,value);}
 private static void tab(Native950ProductionThirdPassAcceptance.Fixture f,int page){button(f,1477,715,page*4-1,-1,1);f.run(1);}
 private static Native950GrandExchange.Offer offer(Native950ProductionThirdPassAcceptance.Fixture f,int slot){return Native950GrandExchange.snapshot(f.player).get(slot);}
 private static void open(Native950ProductionThirdPassAcceptance.Fixture f,NPC clerk){ByteBuf b=Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(clerk.getIndex()>>>8);b.writeByte(clerk.getIndex()+128);f.send(b);inputs++;f.run(4);}
 private static void selection(Native950ProductionThirdPassAcceptance.Fixture f,int item){ByteBuf b=Unpooled.buffer(3);b.writeByte((32+f.clientCipher.getAsInt())&255);b.writeShort(item);f.send(b);inputs++;}
 private static void count(Native950ProductionThirdPassAcceptance.Fixture f,int opcode,long value){ByteBuf b=Unpooled.buffer(9);b.writeByte((opcode+f.clientCipher.getAsInt())&255);if(opcode==114)b.writeInt((int)value);else b.writeLong(value);f.send(b);inputs++;}
 private static void button(Native950ProductionThirdPassAcceptance.Fixture f,int face,int child,int slot,int item,int op){int h=(face<<16)|child;int[] codes={18,122,89,100,81,126,49,66,31,59};ByteBuf b=Unpooled.buffer(10);b.writeByte((codes[op-1]+f.clientCipher.getAsInt())&255);b.writeMedium(item);b.writeByte(h>>>16);b.writeByte(h>>>24);b.writeByte(h);b.writeByte(h>>>8);b.writeShort(slot);f.send(b);inputs++;}
 private static long number(Object o,String name)throws Exception{java.lang.reflect.Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return ((Number)f.get(o)).longValue();}
 private static boolean bool(Object o,String name)throws Exception{java.lang.reflect.Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.getBoolean(o);}
 private static long collectionMoney(Native950ProductionThirdPassAcceptance.Fixture f,int container){
  for(int at=f.captured.size()-1;at>=0;at--){Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket p=f.captured.get(at);if(p.kind!=ServerPacket.UPDATE_INV_FULL)continue;ByteBuffer in=ByteBuffer.wrap(p.body);if((in.getShort()&65535)!=container)continue;in.get();int size=in.getShort()&65535;long total=0;
   for(int n=0;n<size;n++){int id=((in.get()&255)<<16|(in.get()&255)<<8|(in.get()&255))-1;int qty=in.get()&255;if(qty==255)qty=in.getInt();if(id==995)total+=qty;if(id==54830)total+=1000000000L*qty;}return total;}
  throw new AssertionError("Collection container missing");
 }
 private static void require(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 private static final class Endpoint implements Native950TradePersistence.Endpoint,AutoCloseable {
  final Native950ProductionThirdPassAcceptance.Fixture fixture;final Native950SaveStore store;final Native950Containers containers;boolean frozen,closed;
  Endpoint(Native950ProductionThirdPassAcceptance.Fixture f,Path path)throws Exception{fixture=f;store=new Native950SaveStore(path);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("containers");field.setAccessible(true);containers=(Native950Containers)field.get(f.input);Native950TradePersistence.bind(f.player,this);checkpoint();}
  void seed(int money,Item... items)throws IOException{fixture.player.getInventory().items.clear();for(int n=0;n<items.length;n++)fixture.player.getInventory().items.set(n,items[n]);fixture.player.setMoneyPouchValue(money);checkpoint();}
  void checkpoint()throws IOException{if(frozen)throw new AssertionError("Frozen checkpoint");store.save(capture());}
  public Player player(){return fixture.player;}public Native950SaveStore store(){return store;}
  public boolean ready(){return !frozen&&!closed&&fixture.player.isActive()&&fixture.channel.isActive();}
  public Native950Save capture(){Player p=fixture.player;return Native950PlayerBinder.capture(p,containers.saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane()),System.currentTimeMillis());}
  public void freeze(){frozen=true;}public void committed(Native950Save save){frozen=false;}
  public void failed(Throwable failure){throw new AssertionError("Disposable economic endpoint failed",failure);}
  public void close(){if(closed)return;Native950GrandExchange.onLogout(fixture.player);closed=true;Native950TradePersistence.unbind(fixture.player,this);}
 }
}

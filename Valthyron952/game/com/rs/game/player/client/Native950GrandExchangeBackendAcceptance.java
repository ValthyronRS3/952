package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Bank;
import com.rs.network.modern.Native950GameTransport;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Only disposable profiles. Uses actual paired definitions and the same session endpoint protocol. */
public final class Native950GrandExchangeBackendAcceptance {
 static int checks;static Path root;static Native950ItemCatalog catalog;
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));catalog=new Native950ItemCatalog(Collections.emptyList(),Native950CacheItems::entry);
  root=Files.createTempDirectory("native950-ge-acceptance-");boolean auto=args.length>1&&Boolean.parseBoolean(args[1]);
  Path settings=root.resolve("server-settings.properties");Files.write(settings,Arrays.asList("grandExchange.autoFill="+auto),StandardCharsets.UTF_8);System.setProperty(Native950ServerSettings.PATH_PROPERTY,settings.toString());
  Native950GrandExchangeCatalog.verify();require(Native950ServerSettings.grandExchangeAutoFill()==auto,"autofill configured");
  if(auto)autofill();else{matchingCollections();bankAndMoneyCapacity();amendmentsAndGuards();inactivityAndLogin();failureRecovery();}
  System.out.println("GE backend PASS: "+checks+" actual-cache checks, autofill="+auto+", disposable profiles="+root);
 }
 static Path directory(String name)throws IOException{return Files.createDirectory(root.resolve(name));}
 static void matchingCollections()throws Exception {
  Path dir=directory("matching");try(Fixture buyer=new Fixture("ge-buyer",new Native950SaveStore(dir));Fixture seller=new Fixture("ge-seller",new Native950SaveStore(dir))){
   buyer.seed(10000);seller.seed(0,new Item(1512,20));ok(Native950GrandExchange.submitSell(seller.p,0,0,1512,3,90));ok(Native950GrandExchange.submitBuy(buyer.p,0,1511,10,100));
   Native950GrandExchange.Offer o=offer(buyer,0);require(o.filled==3&&o.gross==270&&o.collectCoins==30&&o.collectItems==3,"partial real matching");require(buyer.p.getMoneyPouchValue()==9000&&seller.p.getInventory().getItem(0).getAmount()==17,"escrow removed");require(buyer.store.load(buyer.name).skillProgress().moneyPouch()==9000,"pouch saved");
   require(Native950GrandExchange.recentPrice(buyer.p,1511)==90,"recent execution price");require(Native950GrandExchange.remainingBuyLimit(buyer.p,1511)==Native950GrandExchangeCatalog.buyLimit(1511)-3,"real purchase bucket");require(Native950GrandExchange.buyLimitReset(buyer.p,1511)>System.currentTimeMillis(),"limit clock");
   ok(Native950GrandExchange.cancel(buyer.p,0,o.id));for(int n=0;n<27;n++)buyer.p.getInventory().items.set(n,new Item(2347));buyer.checkpoint();
   Native950GrandExchange.Result partial=Native950GrandExchange.collect(buyer.p,0,o.id,true,true,false);ok(partial);require(partial.movedItems==1&&partial.movedCoins==730&&partial.reason!=null,"capacity-limited combined collection");require(buyer.p.getMoneyPouchValue()==9730&&offer(buyer,0).collectItems==2,"residual claim survives");
   buyer.p.getInventory().items.set(0,null);buyer.checkpoint();ok(Native950GrandExchange.collect(buyer.p,0,o.id,true,false,true));require(buyer.p.getInventory().getItem(0).getId()==1512&&buyer.p.getInventory().getItem(0).getAmount()==2,"noted collection");require(offer(buyer,0)==null,"collected closed slot clears");refused(Native950GrandExchange.collect(buyer.p,0,o.id,true,true,false));require(Native950GrandExchange.history(buyer.p).get(0).quantity==3,"partial cancellation history");
   Native950GrandExchange.Offer sold=offer(seller,0);ok(Native950GrandExchange.collect(seller.p,0,sold.id,false,true,false));require(seller.p.getMoneyPouchValue()==267,"per-item tax reaches seller");ok(Native950GrandExchange.setFavourites(buyer.p,Arrays.asList(1511,1038)));refused(Native950GrandExchange.setFavourites(buyer.p,Arrays.asList(1511,1511)));
   ok(Native950GrandExchange.submitSell(seller.p,0,0,1512,5,80));seller.close();buyer.p.getInventory().items.clear();buyer.checkpoint();ok(Native950GrandExchange.submitBuy(buyer.p,1,1511,2,100));
  }
  try(Fixture seller=new Fixture("ge-seller",new Native950SaveStore(dir));Fixture buyer=new Fixture("ge-buyer",new Native950SaveStore(dir))){Native950GrandExchange.Offer sale=offer(seller,0);require(sale.filled==2&&sale.collectCoins==158,"offline counterpart matched");ok(Native950GrandExchange.cancel(seller.p,0,sale.id));ok(Native950GrandExchange.collect(seller.p,0,sale.id,true,true,true));require(seller.p.getInventory().getItem(0).getAmount()==15,"seller refund merges notes");require(seller.p.getMoneyPouchValue()==425,"offline proceeds recovered");require(Native950GrandExchange.favourites(buyer.p).equals(Arrays.asList(1511,1038)),"favourites persist");Native950GrandExchangeBook disk=Native950GrandExchangeBook.decode(buyer.store.loadExchange());require(disk.offer("ge-buyer",1).filled==2,"ledger reload preserves fill");}
 }
 static void bankAndMoneyCapacity()throws Exception {
  Path dir=directory("capacity");try(Fixture buyer=new Fixture("ge-buyer",new Native950SaveStore(dir));Fixture seller=new Fixture("ge-seller",new Native950SaveStore(dir))){
   buyer.seed(1000);seller.seed(0,new Item(1512,10));ok(Native950GrandExchange.submitSell(seller.p,0,0,1512,10,90));ok(Native950GrandExchange.submitBuy(buyer.p,0,1511,10,100));Native950GrandExchange.Offer o=offer(buyer,0);
   List<Item> bank=new ArrayList<>();for(Native950GuidePrices.Row row:Native950GuidePrices.rows().values())if(row.id!=1511){bank.add(new Item(row.id,1));if(bank.size()==Bank.MAX_BANK_SIZE)break;}buyer.p.getBank().bankTabs=new Item[][]{bank.toArray(new Item[0])};buyer.checkpoint();
   refused(Native950GrandExchange.collect(buyer.p,0,o.id,true,false,false,true));require(offer(buyer,0).collectItems==10,"full bank keeps collection");buyer.p.getBank().bankTabs[0][0]=new Item(1511,Integer.MAX_VALUE-2);buyer.p.setMoneyPouchValue(Native950Coins.MAX-10);buyer.checkpoint();/* COINS64: the pouch is full at the wiki maximum, not at 2^31-1 */
   Native950GrandExchange.Result some=Native950GrandExchange.collect(buyer.p,0,o.id,true,true,true,true);ok(some);require(some.movedItems==2&&some.movedCoins==100,"bank+money partial plan committed together");require(buyer.p.getBank().bankTabs[0][0].getAmount()==Integer.MAX_VALUE,"bank signed-int capacity");require(buyer.p.getMoneyPouchValue()==Native950Coins.MAX&&count(buyer,995)==90,"pouch remainder ordinary coins");require(offer(buyer,0).collectItems==8,"bank overflow residual durable");
   buyer.p.getBank().bankTabs[0][0]=new Item(1511,0);buyer.checkpoint();ok(Native950GrandExchange.collect(buyer.p,0,o.id,true,false,false,true));require(buyer.p.getBank().bankTabs[0][0].getAmount()==8&&offer(buyer,0)==null,"placeholder refill remaining collection");
  }
  Path money=directory("long-money");try(Fixture buyer=new Fixture("ge-buyer",new Native950SaveStore(money));Fixture seller=new Fixture("ge-seller",new Native950SaveStore(money))){
   buyer.seed(Integer.MAX_VALUE,new Item(995,Integer.MAX_VALUE));seller.seed(Native950Coins.MAX,new Item(1512,2));ok(Native950GrandExchange.submitSell(seller.p,0,0,1512,2,1500000000L));/* COINS64: a FULL pouch forces int backpack batches */ok(Native950GrandExchange.submitBuy(buyer.p,0,1511,2,1500000000L));Native950GrandExchange.Offer o=offer(seller,0);require(o.gross==3000000000L&&o.collectCoins==2940000000L,"long gross and net");
   for(int n=0;n<28;n++)seller.p.getInventory().items.set(n,new Item(2347));seller.checkpoint();refused(Native950GrandExchange.collect(seller.p,0,o.id,false,true,false));seller.p.getInventory().items.set(0,null);seller.checkpoint();Native950GrandExchange.Result part=Native950GrandExchange.collect(seller.p,0,o.id,false,true,false);ok(part);require(part.movedCoins==Integer.MAX_VALUE&&offer(seller,0).collectCoins==792516353L,"long proceeds remain claimable without truncation");
   seller.p.getInventory().items.set(0,null);seller.checkpoint();ok(Native950GrandExchange.collect(seller.p,0,o.id,false,true,false));require(count(seller,995)==792516353L&&offer(seller,0)==null,"second batch exact");
  }
 }
 static void amendmentsAndGuards()throws Exception {
  Path dir=directory("amend");try(Fixture buyer=new Fixture("ge-buyer",new Native950SaveStore(dir));Fixture seller=new Fixture("ge-seller",new Native950SaveStore(dir))){
   buyer.seed(5000);seller.seed(0,new Item(1512,20));ok(Native950GrandExchange.submitSell(seller.p,0,0,1512,2,100));ok(Native950GrandExchange.submitBuy(buyer.p,0,1511,10,200));Native950GrandExchange.Offer before=offer(buyer,0);ok(Native950GrandExchange.update(buyer.p,0,before.id,5,50));Native950GrandExchange.Offer updated=offer(buyer,0);require(updated.id!=before.id&&updated.collectCoins==1650&&updated.filled==2,"amend retains fills and excess escrow");refused(Native950GrandExchange.cancel(buyer.p,0,before.id));ok(Native950GrandExchange.update(buyer.p,0,updated.id,6,100));require(buyer.p.getMoneyPouchValue()==2750,"extra amendment reserve debited");updated=offer(buyer,0);ok(Native950GrandExchange.cancel(buyer.p,0,updated.id));ok(Native950GrandExchange.collect(buyer.p,0,updated.id,true,true,true));require(buyer.p.getMoneyPouchValue()==4800,"amended total spent equals actual trades");
   seller.p.getInventory().items.set(1,new Item(1511,1,7));seller.checkpoint();byte[] prior=seller.store.loadExchange();refused(Native950GrandExchange.submitSell(seller.p,1,1,1511,1,10));require(Arrays.equals(prior,seller.store.loadExchange()),"modified refusal leaves ledger unchanged");require(seller.p.getInventory().getItem(1).getCharges()==7,"modified item retained");refused(Native950GrandExchange.submitSell(seller.p,1,0,1511,1,10));refused(Native950GrandExchange.submitBuy(buyer.p,1,995,1,1));refused(Native950GrandExchange.submitBuy(buyer.p,1,1511,Integer.MAX_VALUE,Long.MAX_VALUE));
   Native950GrandExchangeTransfer stale=new Native950GrandExchangeTransfer(buyer.p,buyer.c);stale.debitCoins(1);buyer.p.setMoneyPouchValue(buyer.p.getMoneyPouchValue()+1);require(stale.preview(buyer.capture())==null&&!stale.commit(),"stale pouch plan rejected");buyer.p.setMoneyPouchValue(buyer.p.getMoneyPouchValue()-1);
   Native950GrandExchangeTransfer changed=new Native950GrandExchangeTransfer(buyer.p,buyer.c);changed.debitItems(1,0,i->i.getId()==1512);buyer.p.getInventory().items.set(0,new Item(1512,2));require(changed.preview(buyer.capture())==null&&!changed.commit(),"same-value replaced inventory identity rejected");
  }
 }
 static void inactivityAndLogin()throws Exception {
  Path dir=directory("inactivity");long now=System.currentTimeMillis(),past=now-Native950GrandExchangeBook.INACTIVE-1000;Native950SaveStore store=new Native950SaveStore(dir);
  Native950GrandExchangeBook.Rules rules=new Native950GrandExchangeBook.Rules(){public int limit(int i){return Native950GrandExchangeCatalog.buyLimit(i);}public long guide(int i){return Native950GrandExchangeCatalog.guidePrice(i);}public long tax(int i,long price,int q){return Native950GrandExchangeCatalog.tax(i,price,q);}};
  Native950GrandExchangeBook seeded=new Native950GrandExchangeBook();seeded.submit("ge-asleep",0,1511,false,5,100,past,rules,false);seeded.submit("ge-newer",0,1511,false,5,100,now,rules,false);store.saveExchange(null,null,seeded.encode());
  try(Fixture buyer=new Fixture("ge-buyer",new Native950SaveStore(dir))){buyer.seed(1000);ok(Native950GrandExchange.submitBuy(buyer.p,0,1511,2,100));Native950GrandExchangeBook before=Native950GrandExchangeBook.decode(store.loadExchange());require(before.offer("ge-asleep",0).filled==0&&before.offer("ge-newer",0).filled==2,"seven-day offline offers skipped during live submit");long original=before.offer("ge-asleep",0).id;
   try(Fixture awake=new Fixture("ge-asleep",new Native950SaveStore(dir))){Native950GrandExchange.onLogin(awake.p);Native950GrandExchange.Offer resumed=offer(awake,0);require(resumed.id!=original&&resumed.remaining==5&&resumed.collectCoins==0,"login resumes escrow with new priority identity");ok(Native950GrandExchange.submitBuy(buyer.p,1,1511,4,100));require(offer(awake,0).filled==1,"resumed price tie sits behind still-active same-price offer");
    try(Fixture duplicate=new Fixture("ge-asleep",new Native950SaveStore(dir))){require(!Native950GrandExchange.available(duplicate.p),"duplicate live endpoint cannot operate same profile escrow");refused(Native950GrandExchange.cancel(duplicate.p,0,resumed.id));}
   }
   Native950GrandExchangeBook after=Native950GrandExchangeBook.decode(store.loadExchange());require(after.account("ge-asleep").lastSeen>=now,"disconnect last seen persisted independently of socket state");
  }
 }
 static void failureRecovery()throws Exception {
  for(String stage:new String[]{"ge-before-intent","ge-after-intent","ge-before-profile","ge-after-profile","ge-before-ledger","ge-after-ledger","ge-before-retire"}){
   Path dir=directory(stage);try(Fixture f=new Fixture("ge-fault",new Native950SaveStore(dir,at->{if(at.equals(stage))throw new IOException("injected "+stage);}))) {f.seed(1000);refused(Native950GrandExchange.submitBuy(f.p,0,1511,5,100));require(f.frozen&&!f.p.isActive()&&!f.channel.isActive(),"failure fences endpoint "+stage);require(f.p.getMoneyPouchValue()==1000,"failure does not publish partial RAM "+stage);}
   Native950SaveStore recovered=new Native950SaveStore(dir);Native950Save saved=recovered.load("ge-fault");Native950GrandExchangeBook book=Native950GrandExchangeBook.decode(recovered.loadExchange());Native950GrandExchangeBook.Order o=book.offer("ge-fault",0);require(saved.skillProgress().moneyPouch()+(o==null?0:o.reserve())==1000,"recovery conservation "+stage);require((o==null)==stage.equals("ge-before-intent"),"recovery chooses original or complete future "+stage);byte[] done=recovered.loadExchange();require(Arrays.equals(done,new Native950SaveStore(dir).loadExchange()),"idempotent recovery "+stage);try(Fixture loggedIn=new Fixture("ge-fault",new Native950SaveStore(dir))){require(Native950GrandExchange.available(loggedIn.p),"same-process reconnect restores GE availability "+stage);Native950GrandExchange.Offer pending=offer(loggedIn,0);if(pending!=null){ok(Native950GrandExchange.cancel(loggedIn.p,0,pending.id));ok(Native950GrandExchange.collect(loggedIn.p,0,pending.id,false,true,false));}else{ok(Native950GrandExchange.submitBuy(loggedIn.p,0,1511,1,100));pending=offer(loggedIn,0);ok(Native950GrandExchange.cancel(loggedIn.p,0,pending.id));ok(Native950GrandExchange.collect(loggedIn.p,0,pending.id,false,true,false));}require(loggedIn.p.getMoneyPouchValue()==1000,"recovered claims collectible exactly once "+stage);}
  }
 }
 static void autofill()throws Exception {
  Path dir=directory("autofill");try(Fixture f=new Fixture("ge-auto",new Native950SaveStore(dir))){Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(1511);f.seed(1000000,new Item(1512,5));ok(Native950GrandExchange.submitBuy(f.p,0,1511,3,e.guidePrice+20));Native950GrandExchange.Offer o=offer(f,0);require(o.filled==3&&o.gross==3*e.guidePrice&&o.collectCoins==60,"known guide autofill overbid refund");ok(Native950GrandExchange.collect(f.p,0,o.id,true,true,true));ok(Native950GrandExchange.submitSell(f.p,0,0,1512,2,e.guidePrice));o=offer(f,0);require(o.filled==2&&o.collectCoins==2*e.guidePrice-Native950GrandExchangeCatalog.tax(1511,e.guidePrice,2),"autofill seller tax");ok(Native950GrandExchange.submitBuy(f.p,1,1511,1,1));require(offer(f,1).active&&offer(f,1).filled==0,"autofill respects limit price");refused(Native950GrandExchange.submitBuy(f.p,2,995,1,1));}
  Path bonds=directory("bonds");try(Fixture f=new Fixture("ge-bond",new Native950SaveStore(bonds))){Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(29492);require(e.purchaseId==29494&&e.guidePrice<Integer.MAX_VALUE,"bond test funding");f.seed((int)e.guidePrice);ok(Native950GrandExchange.submitBuy(f.p,0,29492,1,e.guidePrice));Native950GrandExchange.Offer o=offer(f,0);ok(Native950GrandExchange.collect(f.p,0,o.id,true,true,false));require(count(f,29494)==1&&count(f,29492)==0,"purchase bond becomes untradeable");}
 }
 static Native950GrandExchange.Offer offer(Fixture f,int slot){return Native950GrandExchange.snapshot(f.p).get(slot);}
 static long count(Fixture f,int id){long n=0;for(Item i:f.p.getInventory().getItems().getItems())if(i!=null&&i.getId()==id)n+=i.getAmount();return n;}
 static void ok(Native950GrandExchange.Result r){require(r.success,"Expected success: "+r.reason);}
 static void refused(Native950GrandExchange.Result r){require(!r.success,"Unsafe request accepted");}
 static void require(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 static final class Fixture implements AutoCloseable,Native950TradePersistence.Endpoint {
  final String name;final Player p;final Native950SaveStore store;final Native950Containers c;final EmbeddedChannel channel=new EmbeddedChannel(new Native950GameTransport(()->0,()->0,Thread.currentThread(),64,64));boolean frozen,closed;Native950Save last;
  Fixture(String name,Native950SaveStore store)throws Exception{this.name=name;this.store=store;p=Player.createNative950(name,new WorldTile(3164,3485,0),channel);c=new Native950Containers(p,catalog);last=store.load(name);if(last!=null){c.restore(last);Native950PlayerBinder.restore(p,last);}p.setActive(true);Native950Skilling.attach(p,c);Native950TradePersistence.bind(p,this);if(last==null)checkpoint();}
  void seed(long money,Item... items)throws Exception{p.getInventory().items.clear();for(int n=0;n<items.length;n++)p.getInventory().items.set(n,items[n]);p.setMoneyPouchValue(money);checkpoint();}
  void checkpoint()throws IOException{if(frozen)throw new AssertionError("Frozen endpoint checkpoint attempted");last=capture();store.save(last);}
  public Player player(){return p;}public Native950SaveStore store(){return store;}public boolean ready(){return !frozen&&!closed&&p.isActive()&&channel.isActive();}
  public Native950Save capture(){return Native950PlayerBinder.capture(p,c.saveSnapshot(name,p.getX(),p.getY(),p.getPlane()),System.currentTimeMillis());}
  public void freeze(){frozen=true;}public void committed(Native950Save save){last=save;frozen=false;}public void failed(Throwable failure){p.setActive(false);channel.close();}
  public void close(){if(closed)return;closed=true;Native950GrandExchange.onLogout(p);Native950TradePersistence.unbind(p,this);Native950Skilling.detach(p);p.setActive(false);channel.finishAndReleaseAll();}
 }
}

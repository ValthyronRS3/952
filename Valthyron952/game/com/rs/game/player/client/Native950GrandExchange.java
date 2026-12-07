package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;
/** REVIEW COPY: compile only in isolated acceptance until economic activation approval. */
public final class Native950GrandExchange {
 private Native950GrandExchange(){}
 public static final int SLOTS=8;
 public static final class Offer {
  public final long id,timestamp,unitPrice,gross,tax,collectItems,collectCoins;public final int slot,itemId,quantity,filled,remaining,status;public final boolean buy,active,cancelled;
  public Offer(long id,int slot,int itemId,boolean buy,int quantity,int filled,long price,long gross,long tax,long items,long coins,boolean active,boolean cancelled,long time){this.id=id;this.slot=slot;this.itemId=itemId;this.buy=buy;this.quantity=quantity;this.filled=filled;remaining=quantity-filled;unitPrice=price;this.gross=gross;this.tax=tax;collectItems=items;collectCoins=coins;this.active=active;this.cancelled=cancelled;timestamp=time;status=buy?(active?2:5):(active?10:13);}
  Offer(Native950GrandExchangeBook.Order o){this(o.id,o.slot,o.item,o.buy,o.quantity,o.filled,o.price,o.gross,o.tax,o.items,o.coins,o.active,o.cancelled,o.time);}
 }
 public static final class History {
  public final long id,timestamp,gross,tax;public final int itemId,quantity;public final boolean buy,cancelled;
  public History(long id,long timestamp,int itemId,int quantity,long gross,long tax,boolean buy,boolean cancelled){this.id=id;this.timestamp=timestamp;this.itemId=itemId;this.quantity=quantity;this.gross=gross;this.tax=tax;this.buy=buy;this.cancelled=cancelled;}
  History(Native950GrandExchangeBook.History h){this(h.id,h.time,h.item,h.quantity,h.gross,h.tax,h.buy,h.cancelled);}
 }
 public static final class Result {
  public final boolean success;public final String reason;public final long movedItems,movedCoins;
  private Result(boolean ok,String reason,long items,long coins){success=ok;this.reason=reason;movedItems=items;movedCoins=coins;}
  public static Result refused(String reason){return new Result(false,reason,0,0);}static Result done(long items,long coins){return new Result(true,null,items,coins);}
 }
 private static final List<Hub> HUBS=new ArrayList<>();private static Consumer<Player> listener=p->{};
 private static final Native950GrandExchangeBook.Rules RULES=new Native950GrandExchangeBook.Rules(){
  public int limit(int id){Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(id);return e==null?0:e.buyLimit;}
  public int limitKey(int id){Native950GrandExchangeCatalog.Entry e=Native950GrandExchangeCatalog.entry(id);return e==null?id:e.limitKey;}
  public long guide(int id){long price=Native950GrandExchangeCatalog.guidePrice(id);return price<1?0:price;}
  public long tax(int id,long price,int quantity){return Native950GrandExchangeCatalog.tax(id,price,quantity);}
 };
 private static final class Hub {
  final Native950SaveStore store;final Thread owner=Thread.currentThread();final Set<Player> players=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
  Native950GrandExchangeBook book;byte[] bytes;boolean failed,busy;long tick;
  Hub(Native950SaveStore store)throws IOException{this.store=store;bytes=store.loadExchange();book=Native950GrandExchangeBook.decode(bytes);}
 }
 public static void setListener(Consumer<Player> sink){listener=Objects.requireNonNull(sink);}
 /** Re-login resumes paused offers at the back of their price queue without changing their escrow. */
 public static void onLogin(Player p){if(!available(p))return;Hub h=hub(p);try{Native950GrandExchangeBook next=h.book.copy();boolean changed=next.seen(name(p),System.currentTimeMillis());changed|=next.process(System.currentTimeMillis(),RULES,Native950ServerSettings.grandExchangeAutoFill());if(changed)commit(h,p,next,null);}catch(RuntimeException failure){System.err.println("[Native950GE] Login refresh refused: "+failure);}}
 public static void onLogout(Player p){for(Hub h:new ArrayList<>(HUBS))if(h.owner==Thread.currentThread()&&h.players.remove(p)&&!h.failed&&!h.busy){try{Native950GrandExchangeBook next=h.book.copy();if(!next.seen(name(p),System.currentTimeMillis()))continue;byte[] bytes=next.encode();h.store.saveExchange(null,h.bytes,bytes);h.book=next;h.bytes=bytes;}catch(IOException|RuntimeException failure){h.failed=true;System.err.println("[Native950GE] Logout activity checkpoint requires recovery: "+failure);}}}
 private static Native950TradePersistence.Endpoint endpoint(Player p){return Native950TradePersistence.endpoint(p);}
 private static String name(Player p){return Native950Save.canonicalUsername(p.getUsername());}
 private static boolean online(Player p){return Native950TradePersistence.available(p)&&p.isActive()&&!p.hasFinished();}
 private static boolean ready(Player p){return online(p)&&!p.isDead()&&!p.isLocked()&&!p.hasFinished()&&!p.closeInterfaceLocked&&!p.hasWalkSteps()&&p.getNextWorldTile()==null&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null&&p.getAttackedByDelay()<com.rs.utils.Utils.currentTimeMillis();}
 private static Hub hub(Player p){Native950TradePersistence.Endpoint e=endpoint(p);if(e==null||e.store()==null)return null;for(int index=0;index<HUBS.size();index++){Hub h=HUBS.get(index);if(!h.store.sameDirectory(e.store()))continue;if(h.owner!=Thread.currentThread())return null;for(Player other:h.players)if(other!=p&&online(other)&&name(other).equals(name(p)))return null;
   if(h.failed&&ready(p)){try{Hub recovered=new Hub(e.store());recovered.players.addAll(h.players);HUBS.set(index,recovered);h=recovered;}catch(IOException|IllegalArgumentException failure){return h;}}
   h.players.add(p);return h;}
  try{Hub h=new Hub(e.store());h.players.add(p);HUBS.add(h);return h;}catch(IOException|IllegalArgumentException bad){System.err.println("[Native950GE] Exchange unavailable: "+bad);return null;}}
 public static boolean available(Player p){if(!ready(p))return false;Hub h=hub(p);return h!=null&&!h.failed&&!h.busy;}
 public static long recentPrice(Player p,int itemId){Native950GrandExchangeCatalog.Entry row=Native950GrandExchangeCatalog.entry(itemId);Hub h=hub(p);return row==null||h==null||h.failed?-1:h.book.recentPrice(row.baseId);}
 public static int remainingBuyLimit(Player p,int itemId){Native950GrandExchangeCatalog.Entry row=Native950GrandExchangeCatalog.entry(itemId);Hub h=hub(p);return row==null?-1:h==null||h.failed?row.buyLimit:h.book.allowance(name(p),row.baseId,System.currentTimeMillis(),RULES);}
 public static long buyLimitReset(Player p,int itemId){Native950GrandExchangeCatalog.Entry row=Native950GrandExchangeCatalog.entry(itemId);Hub h=hub(p);if(row==null||h==null||h.failed)return 0;Native950GrandExchangeBook.Account a=h.book.accounts.get(name(p));Native950GrandExchangeBook.Limit l=a==null?null:a.limits.get(row.limitKey);return l==null||System.currentTimeMillis()-l.since>=Native950GrandExchangeBook.WINDOW?0:Math.addExact(l.since,Native950GrandExchangeBook.WINDOW);}
 public static List<Offer> snapshot(Player p){List<Offer> out=new ArrayList<>();Hub h=hub(p);for(int slot=0;slot<SLOTS;slot++){Native950GrandExchangeBook.Order o=h==null||h.failed?null:h.book.offer(name(p),slot);out.add(o==null?null:new Offer(o));}return Collections.unmodifiableList(out);}
 public static List<History> history(Player p){Hub h=hub(p);List<History> out=new ArrayList<>();Native950GrandExchangeBook.Account a=h==null||h.failed?null:h.book.accounts.get(name(p));if(a!=null)for(Native950GrandExchangeBook.History row:a.history)out.add(new History(row));return Collections.unmodifiableList(out);}
 public static List<Integer> favourites(Player p){Hub h=hub(p);Native950GrandExchangeBook.Account a=h==null||h.failed?null:h.book.accounts.get(name(p));return a==null?Collections.emptyList():Collections.unmodifiableList(new ArrayList<>(a.favourites));}
 public static Result setFavourites(Player p,List<Integer> ids){if(!available(p))return unavailable();if(ids==null||ids.size()>18)return Result.refused("You may save at most 18 favourites.");Set<Integer> checked=new LinkedHashSet<>();for(Integer id:ids){Native950GrandExchangeCatalog.Entry row=id==null?null:Native950GrandExchangeCatalog.entry(id);if(row==null||row.baseId!=id||!checked.add(id))return Result.refused("That favourite is not a supported exchange item.");}Hub h=hub(p);Native950GrandExchangeBook next=h.book.copy();Native950GrandExchangeBook.Account a=next.account(name(p));a.favourites.clear();a.favourites.addAll(checked);try{next.changed();return commit(h,p,next,null);}catch(IllegalArgumentException|IllegalStateException limit){return Result.refused(message(limit));}}
 public static Result submitBuy(Player p,int slot,int itemId,int quantity,long unitPrice){
  if(!available(p))return unavailable();try{Native950GrandExchangeCatalog.Entry row=entry(itemId);if(!accountAllowed(p,row,true))return restricted();long reserve=Native950GrandExchangeBook.money(unitPrice,quantity);Native950GrandExchangeTransfer change=new Native950GrandExchangeTransfer(p,containers(p));change.debitCoins(reserve);
   Hub h=hub(p);Native950GrandExchangeBook next=h.book.copy();next.submit(name(p),slot,row.baseId,true,quantity,unitPrice,System.currentTimeMillis(),RULES,Native950ServerSettings.grandExchangeAutoFill());return commit(h,p,next,change);
  }catch(IllegalArgumentException|IllegalStateException failure){return Result.refused(message(failure));}
 }
 public static Result submitSell(Player p,int slot,int inventorySlot,int expectedId,int quantity,long unitPrice){
  if(!available(p))return unavailable();try{if(inventorySlot<0||inventorySlot>=28)throw new IllegalArgumentException("That backpack slot is unavailable.");Item anchor=p.getInventory().getItem(inventorySlot);if(anchor==null||anchor.getId()!=expectedId)throw new IllegalArgumentException("The item in that backpack slot has changed.");int base=Native950GrandExchangeCatalog.canonical(anchor);Native950GrandExchangeCatalog.Entry row=entry(base);if(!accountAllowed(p,row,false))return restricted();Native950GrandExchangeBook.money(unitPrice,quantity);Native950GrandExchangeTransfer change=new Native950GrandExchangeTransfer(p,containers(p));change.debitItems(quantity,inventorySlot,item->Native950GrandExchangeCatalog.canonical(item)==row.baseId);
   Hub h=hub(p);Native950GrandExchangeBook next=h.book.copy();next.submit(name(p),slot,row.baseId,false,quantity,unitPrice,System.currentTimeMillis(),RULES,Native950ServerSettings.grandExchangeAutoFill());return commit(h,p,next,change);
  }catch(IllegalArgumentException|IllegalStateException failure){return Result.refused(message(failure));}
 }
 public static Result cancel(Player p,int slot,long expectedOfferId){if(!available(p))return unavailable();try{Hub h=hub(p);Native950GrandExchangeBook next=h.book.copy();next.cancel(name(p),slot,expectedOfferId,System.currentTimeMillis());return commit(h,p,next,null);}catch(IllegalArgumentException|IllegalStateException bad){return Result.refused(message(bad));}}
 public static Result collect(Player p,int slot,long expectedOfferId,boolean items,boolean coins,boolean noted){return collect(p,slot,expectedOfferId,items,coins,noted,false);}
 public static Result collect(Player p,int slot,long expectedOfferId,boolean items,boolean coins,boolean noted,boolean toBank){
  if(!available(p))return unavailable();try{Hub h=hub(p);Native950GrandExchangeBook.Order o=h.book.offer(name(p),slot);if(o==null||o.id!=expectedOfferId)throw new IllegalArgumentException("That exchange offer has changed.");int itemId=o.buy?Native950GrandExchangeCatalog.purchaseCollectionId(o.item,noted&&!toBank):Native950GrandExchangeCatalog.collectionId(o.item,noted&&!toBank);if(itemId<0&&items&&o.items>0)throw new IllegalArgumentException("That collection item is unavailable.");Native950GrandExchangeTransfer change=new Native950GrandExchangeTransfer(p,containers(p));change.credit(itemId,items?o.items:0,coins?o.coins:0,toBank);Native950GrandExchangeBook next=h.book.copy();next.collected(name(p),slot,expectedOfferId,change.items,change.coins);Result result=commit(h,p,next,change);if(result.success&&(items&&change.items<o.items||coins&&change.coins<o.coins))return new Result(true,"You collected what will fit. The remaining items and coins are safely held in this offer; free some space and collect again.",result.movedItems,result.movedCoins);return result;
  }catch(IllegalArgumentException|IllegalStateException bad){return Result.refused(message(bad));}
 }
 public static Result update(Player p,int slot,long expectedOfferId,int totalQuantity,long unitPrice){
  if(!available(p))return unavailable();try{Hub h=hub(p);Native950GrandExchangeBook.Order old=h.book.offer(name(p),slot);if(old==null||old.id!=expectedOfferId||!old.active)throw new IllegalArgumentException("That active exchange offer has changed.");if(totalQuantity<old.filled||totalQuantity<1||unitPrice<1)throw new IllegalArgumentException("The quantity cannot be lower than what has already traded.");Native950GrandExchangeBook.money(unitPrice,totalQuantity);Native950GrandExchangeCatalog.Entry row=entry(old.item);if(!accountAllowed(p,row,old.buy))return restricted();Native950GrandExchangeTransfer change=null;
   if(old.buy){long delta=Native950GrandExchangeBook.money(unitPrice,totalQuantity-old.filled)-old.reserve();if(delta>0){change=new Native950GrandExchangeTransfer(p,containers(p));change.debitCoins(delta);}}
   else{int extra=totalQuantity-old.quantity;if(extra>0){change=new Native950GrandExchangeTransfer(p,containers(p));change.debitItems(extra,-1,item->Native950GrandExchangeCatalog.canonical(item)==old.item);}}
   Native950GrandExchangeBook next=h.book.copy();next.update(name(p),slot,expectedOfferId,totalQuantity,unitPrice,System.currentTimeMillis(),RULES,Native950ServerSettings.grandExchangeAutoFill());return commit(h,p,next,change);
  }catch(IllegalArgumentException|IllegalStateException bad){return Result.refused(message(bad));}
 }
 private static Native950GrandExchangeCatalog.Entry entry(int id){Native950GrandExchangeCatalog.Entry row=Native950GrandExchangeCatalog.entry(id);if(row==null)throw new IllegalArgumentException("That item is not available on this exchange.");return row;}
 private static Native950Containers containers(Player p){Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))throw new IllegalArgumentException("Your backpack is unavailable.");return c;}
 private static boolean accountAllowed(Player p,Native950GrandExchangeCatalog.Entry row,boolean buy){return !p.isKingOfTheSkillGameMode()&&(Native950ShopTransactions.accountMode(p)==0||buy&&row.taxExempt);}
 private static Result restricted(){return Result.refused("Ironman accounts may only buy bonds on the Grand Exchange.");}
 private static Result unavailable(){return Result.refused("The Grand Exchange is unavailable right now.");}
 private static String message(RuntimeException bad){return bad.getMessage()==null?"That exchange action could not be completed.":bad.getMessage();}
 private static Result commit(Hub h,Player p,Native950GrandExchangeBook next,Native950GrandExchangeTransfer change){
  Native950TradePersistence.Endpoint e=endpoint(p);if(e==null||!ready(p)||h.failed||h.busy)return unavailable();Native950Save future=null;Native950GrandExchangeBook previous=h.book;h.busy=true;
  try{if(change!=null){if(!change.policies()||!ready(p)||endpoint(p)!=e)return unavailable();future=change.preview(e.capture());if(future==null)return Result.refused("Your items changed before the exchange action completed.");}byte[] bytes=next.encode();
   if(change!=null)e.freeze();h.store.saveExchange(future,h.bytes,bytes);
   if(change!=null){if(endpoint(p)!=e||!change.commit())throw new IOException("Exchange committed; reconnect to load the saved future inventory");e.committed(future);}
   h.book=next;h.bytes=bytes;
  }catch(IOException|RuntimeException failure){h.failed=true;e.freeze();e.failed(failure);return Result.refused("The exchange could not finish its durable save. Reconnect before continuing.");}
  finally{h.busy=false;}
  notify(h,previous);return Result.done(change==null?0:change.items,change==null?0:change.coins);
 }
 private static void notify(Hub h,Native950GrandExchangeBook previous){for(Player p:new ArrayList<>(h.players))if(online(p))try{
  Native950GrandExchangeBook.Account old=previous.accounts.get(name(p)),now=h.book.accounts.get(name(p));if(now!=null)for(int slot=0;slot<SLOTS;slot++){Native950GrandExchangeBook.Order after=now.offers[slot],before=old==null?null:old.offers[slot];if(after==null||after.filled<1||before!=null&&after.filled<=before.filled)continue;Native950GrandExchangeCatalog.Entry row=Native950GrandExchangeCatalog.entry(after.item);String item=row==null?"item "+after.item:row.name;p.sendMessage("Grand Exchange: "+(after.buy?"bought ":"sold ")+after.filled+" / "+after.quantity+" "+item+"."+(after.active?"":" Your offer is complete."));}
  listener.accept(p);}catch(RuntimeException display){System.err.println("[Native950GE] View refresh failed: "+display);}}
 /** World tick: only ledger escrow changes when its owners are offline. */
 public static void tick(){long now=System.currentTimeMillis();for(Hub h:new ArrayList<>(HUBS)){if(h.owner!=Thread.currentThread()||h.failed||h.busy||now-h.tick<60000)continue;h.tick=now;try{Native950GrandExchangeBook next=h.book.copy();boolean changed=false;for(Player p:new ArrayList<>(h.players))if(online(p))changed|=next.seen(name(p),now);changed|=next.process(now,RULES,Native950ServerSettings.grandExchangeAutoFill());if(!changed)continue;byte[] bytes=next.encode();h.store.saveExchange(null,h.bytes,bytes);Native950GrandExchangeBook previous=h.book;h.book=next;h.bytes=bytes;notify(h,previous);}catch(IOException|RuntimeException bad){h.failed=true;System.err.println("[Native950GE] Matching stopped pending recovery: "+bad);}}}
}

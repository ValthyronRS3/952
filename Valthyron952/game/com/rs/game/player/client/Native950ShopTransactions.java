package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.QuestManager.Quests;
import com.rs.game.player.content.ItemConstants;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.data.parsers.misc.pojos.ShopItem;
import java.util.*;

/**
 * Native shops commit inventory, stock and pouch only after every policy callback succeeds.
 *
 * <p>Currency: coins (backpack plus money pouch, unchanged from batch 1), Tokkul (item 6529),
 * trading sticks (item 6306) and, since round 3, magic beans (31337) and zemomarks (34338) through
 * {@link Native950ShopCurrencies}; every other currency is refused before anything is planned.
 * Prices are the ones the client prints for that currency code. Only coins use the money pouch;
 * every item currency is taken from and paid into the backpack alone.
 *
 * <p>Stock: a native player trades against a personalised shelf ({@link Native950ShopStock}); the
 * stock snapshot and every write go through {@code ShopViewer.nativeStock(Player, slot)}.
 *
 * <p>Sell-back rules (wiki "Shop", "General stores", each store page): a specialty shop buys only
 * what it lists, a general store buys any tradeable item into a free slot, a row marked
 * {@code buy=not} on the wiki is never bought, a shop flagged selling-blocked buys nothing, and a
 * currency item is never stock.
 */
public final class Native950ShopTransactions {
 private static final Object CONTEXT=new Object(),BUSY=new Object(),CONFIRMED=new Object();
 /**
  * r7 uifix. Wiki "Shop": "Excluding general stores, if a store per default has an item for sale with 0 in
  * stock, it means that the store will buy that item from the player; otherwise, it will not." - a specialist
  * store buys only its own list (0-stock placeholder rows included), a general store any tradeable item. The
  * wiki quotes no chat line for that refusal; this is the engine's own pre-rework shop line (ShopViewer.sell).
  * An untradeable item gets the line wiki "Pile of salt" quotes for a shop refusing it: "You can't sell this item."
  */
 static final String NOT_BOUGHT_HERE="You can't sell this item to this shop.",CANT_SELL="You can't sell this item.";
 private Native950ShopTransactions(){}
 private static final class Context {
  final Player p;final ShopViewer shop;final Object channel,controller,dialogue;final WorldTile origin;final int mode;com.rs.game.npc.NPC merchant;int merchantId;
  Context(Player p,ShopViewer s){this.p=p;shop=s;channel=p.getRealChannel();controller=p.getControlerManager().getControler();dialogue=p.getDialogueManager().getDialogue();origin=new WorldTile(p);mode=accountMode(p);}
  boolean current(){return ready(p)&&Native950ShopUi.viewing(p)==shop&&shop.nativeViewing(p)&&p.getRealChannel()==channel
   &&p.getControlerManager().getControler()==controller&&p.getDialogueManager().getDialogue()==dialogue&&origin.matches(p)
   &&mode==accountMode(p)&&p.getInterfaceManager().containsInterface(1265)
   &&(merchant==null||com.rs.game.World.containsNPC(merchant)&&merchant.getId()==merchantId&&!merchant.hasFinished()&&!merchant.isDead()&&!merchant.isCantInteract()&&p.getPlane()==merchant.getPlane()&&p.withinDistance(merchant,2));}
 }
 static int accountMode(Player p){return (p.isIronMan()?1:0)|(p.isHCIronMan()?2:0)|(p.isNoviceIronMan()?4:0)|(p.isExpertIronMan()?8:0)|(p.isIntermediateIronMan()?16:0)|(p.isGroupIronman()?32:0);}
 static void bindMerchant(Player p,com.rs.game.npc.NPC npc){Object value=p.getTemporaryAttributtes().get(CONTEXT);if(value instanceof Context){Context c=(Context)value;if(c.current()){c.merchant=npc;c.merchantId=npc.getId();}}}
 public static void opened(Player p,ShopViewer shop){p.getTemporaryAttributtes().put(CONTEXT,new Context(p,shop));}
 /**
  * The counterpart {@link #bindMerchant} never had: the shop screen has been torn down, so the
  * trade context and the merchant bound into it go with it. Called from the store's own close
  * event, so a trade still in flight fails its {@code context.current()} re-entry check instead of
  * committing against a screen that no longer exists, and neither the {@code ShopViewer} nor the
  * merchant NPC is retained on the player afterwards.
  */
 public static void closed(Player p,ShopViewer shop){
  if(p==null||p.getTemporaryAttributtes()==null)return;Object value=p.getTemporaryAttributtes().get(CONTEXT);
  if(value instanceof Context&&(shop==null||((Context)value).shop==shop))p.getTemporaryAttributtes().remove(CONTEXT);
 }
 /** True while a merchant NPC is bound to this player's open shop (tests). */
 static boolean bound(Player p){Object value=p==null||p.getTemporaryAttributtes()==null?null:p.getTemporaryAttributtes().get(CONTEXT);return value instanceof Context&&((Context)value).merchant!=null;}
 public static boolean available(Player p,ShopViewer shop){Object c=p.getTemporaryAttributtes().get(CONTEXT);return c instanceof Context&&((Context)c).shop==shop&&((Context)c).current();}
 private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
 private static boolean ordinary(Item i){return i!=null&&i.getAmount()>0&&Native950ItemState.supported(i)&&Native950ItemState.capture(i).isEmpty();}
 private static int count(Player p,int id){long n=0;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==id){if(!ordinary(i))return -1;n+=i.getAmount();}return n>Integer.MAX_VALUE?-1:(int)n;}
 private static Item[] products(int id,int quantity){if(quantity==0)return new Item[0];if(Native950CacheItems.definition(id).isStackable())return new Item[]{new Item(id,quantity)};
  if(quantity>28)return null;Item[] out=new Item[quantity];for(int i=0;i<quantity;i++)out[i]=new Item(id);return out;}
 /** Ignatius / Martin Thwait sell a skillcape with its hood for the one cape price. */
 private static Item[] purchaseProducts(ShopViewer shop,int id,int quantity){
  int hood=bundledHood(shop,id);if(hood<0)return products(id,quantity);
  if(quantity<1||quantity>14)return null;Item[] out=new Item[quantity*2];
  for(int i=0;i<quantity;i++){out[i*2]=new Item(id,1);out[i*2+1]=new Item(hood,1);}return out;
 }
 private static int bundledHood(ShopViewer shop,int id){
  int hood=Native950FiremakingShop.bundledHood(shop,id);if(hood>=0)return hood;
  return Native950RoguesDen.bundledHood(shop,id);
 }
 private static boolean keepsStock(ShopViewer shop,int id){
  return Native950FiremakingShop.keepsStock(shop,id)||Native950RoguesDen.keepsStock(shop,id);
 }
 private static Native950Containers.EquipmentChange plan(Native950Containers c,Player p,int id,int quantity,Item[] output,int preferred){
  if(output==null)return null;List<Integer> slots=new ArrayList<>(),amounts=new ArrayList<>();int left=quantity;
  for(int pass=0;pass<2;pass++)for(int slot=0;slot<28&&left>0;slot++){
   if((pass==0)!=(slot==preferred))continue;Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id)continue;if(!ordinary(item))return null;
   int take=Math.min(left,item.getAmount());slots.add(slot);amounts.add(take);left-=take;
  }
  if(left!=0)return null;int[] ss=new int[slots.size()],ii=new int[slots.size()],aa=new int[slots.size()];for(int i=0;i<ss.length;i++){ss[i]=slots.get(i);ii[i]=id;aa[i]=amounts.get(i);}return c.prepareItemExchange(ss,ii,aa,output);
 }
 /** The player's shelf as seen when the trade was planned; any change by a callback cancels the trade. */
 private static final class Stock {
  final ShopViewer shop;final Player p;final ShopItem[] refs;final int[] amounts,prices;
  Stock(Player p,ShopViewer shop){this.p=p;this.shop=shop;refs=new ShopItem[shop.getStoreSize()];amounts=new int[refs.length];prices=new int[refs.length];for(int i=0;i<refs.length;i++){refs[i]=shop.nativeStock(p,i);if(refs[i]!=null){amounts[i]=refs[i].getAmount();prices[i]=refs[i].getPrice();}}}
  boolean current(){if(shop.getStoreSize()!=refs.length)return false;for(int i=0;i<refs.length;i++)if(shop.nativeStock(p,i)!=refs[i]||refs[i]!=null&&(refs[i].getAmount()!=amounts[i]||refs[i].getPrice()!=prices[i]))return false;return true;}
 }
 /** The currency family this trade moves, or null when the trade cannot start. */
 private static Native950ShopCurrencies.Family begin(Player p,ShopViewer shop){
  if(!available(p,shop)||p.getTemporaryAttributtes().containsKey(BUSY))return null;
  Native950ShopCurrencies.Family family=Native950ShopCurrencies.of(shop.nativeCurrency());
  if(family==null){p.sendMessage("This shop's currency is not supported by native transactions yet.");return null;}
  return family;
 }
 /** One response authorises one unchanged quote. The ordinary transaction then rechecks every policy. */
 private static boolean warning(Player p,ShopViewer shop,int slot,int quantity,int id,long total,boolean buying){
  if(total<=Native950GameSettings.get(p,buying?41749:41750))return false;
  final String quote=(buying?"buy:":"sell:")+slot+":"+quantity+":"+id+":"+total;
  if(quote.equals(p.getTemporaryAttributtes().remove(CONFIRMED)))return false;
  final Context context=(Context)p.getTemporaryAttributtes().get(CONTEXT);final Stock stock=new Stock(p,shop);
  final Item[] inventory=p.getInventory().items.getItems().clone();final int[] amounts=new int[inventory.length];
  for(int i=0;i<inventory.length;i++)if(inventory[i]!=null)amounts[i]=inventory[i].getAmount();
  final long pouch=p.getMoneyPouchValue(),created=System.nanoTime();
  p.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.Dialogue(){
   @Override public void start(){sendOptionsDialogue((buying?"Buy for ":"Sell for ")+total+" coins?","Yes","No");}
   @Override public void run(int face,int component){
    if(face!=1188||(component!=OPTION_1&&component!=OPTION_2)||player.getDialogueManager().getDialogue()!=this)return;
    boolean yes=component==OPTION_1;end();
    if(!yes||System.nanoTime()-created>60000000000L||context==null||!context.current()||player.getTemporaryAttributtes().get(CONTEXT)!=context||!stock.current()||player.getMoneyPouchValue()!=pouch)return;
    for(int i=0;i<inventory.length;i++){Item now=player.getInventory().getItem(i);if(now!=inventory[i]||now!=null&&now.getAmount()!=amounts[i])return;}
    player.getTemporaryAttributtes().put(CONFIRMED,quote);
    try{if(buying)buy(player,shop,slot,quantity);else sell(player,shop,slot,quantity);}
    finally{player.getTemporaryAttributtes().remove(CONFIRMED);}
   }
   @Override public void finish(){}
  });return true;
 }
 public static boolean buy(Player p,ShopViewer shop,int slot,int requested){try{return buyChecked(p,shop,slot,requested);}catch(IllegalArgumentException|IllegalStateException unsupported){return false;}}
 private static boolean buyChecked(Player p,ShopViewer shop,int slot,int requested){
  // Prestige shop: point currency (no backpack item / varp-306 family), JSON prices, item previews on iface 1265.
  if(shop!=null&&shop.nativeCurrency()==com.rs.utils.data.parsers.misc.pojos.ShopCurrency.PRESTIGE_POINTS)
   return buyPrestige(p,shop,slot,requested);
  Native950ShopCurrencies.Family family=begin(p,shop);if(family==null||requested<1||slot<0||slot>=shop.getStoreSize())return false;
  Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
  ShopItem item=shop.nativeStock(p,slot);if(item==null||item.getAmount()<=0)return refuse(p,"There is no stock of that item at the moment.");
  com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(item.getId());
  // Preserve legacy shop-specific requirements. Other equipment can be bought before it can be worn.
  if(!purchaseRequirements(p,d))return false;
  if(com.rs.game.activites.halloween.ClueScrollDistributor.isClueScroll(item.getId()))return refuse(p,"Clue scroll purchases are not supported by this shop.");
  // Round 6, wiki "Fork handle": Buy 4 on the white candle gives a fork handle, free, and takes 4 candles.
  if(Native950ShopEconomy.forkHandle(p,shop,slot,requested))return true;
  boolean coins=family.coins();int cash=count(p,family.itemId),held=count(p,item.getId());long pouch=coins?p.getMoneyPouchValue():Native950CurrencyPouch.shopBalance(p,family.itemId); // COINS64: long pouch; CURRENCYPOUCH: Tokkul in the currency pouch
  if(cash<0||pouch<0||held<0)return refuse(p,"Modified "+family.name+" or items cannot be used in this shop.");
  int price=family.buyPrice(item.getId());int q=(int)Math.min(Math.min((long)requested,item.getAmount()),((long)cash+pouch)/price);
  q=Math.min(q,Integer.MAX_VALUE-held);if(!d.isStackable())q=Math.min(q,28);
  if(bundledHood(shop,item.getId())>=0)q=Math.min(q,14);
  if(q<=0)return refuse(p,"You don't have enough "+family.name+" or room for that purchase.");
  Context context=(Context)p.getTemporaryAttributtes().get(CONTEXT);Stock stock=new Stock(p,shop);
  Native950Containers.EquipmentChange change=null;long total=0;int debit=0;
  while(q>0){total=(long)price*q;debit=(int)Math.min(cash,total);change=plan(c,p,family.itemId,debit,purchaseProducts(shop,item.getId(),q),-1);if(change!=null&&change.result.moved>0)break;
   if(d.isStackable()){q=0;break;}q--;}
  if(q<=0)return refuse(p,bundledHood(shop,item.getId())>=0?Native950FiremakingShop.HOOD_SPACE:"You do not have enough inventory space to buy this.");
  if(coins&&warning(p,shop,slot,q,item.getId(),total,true))return true;
  long pouchDebit=total-debit;
  Native950FeatureState currencyBefore=Native950FeatureState.stored(p),currencyAfter=!coins&&pouchDebit>0?Native950CurrencyPouch.shopPlan(p,family.itemId,pouch-pouchDebit):currencyBefore;
  if(currencyAfter==null)return false;
  p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
  try{
   if(slot>=shop.getMainStock().length&&!p.canTrade(null))return false;
   if(debit>0&&!p.getControlerManager().canDeleteInventoryItem(family.itemId,debit))return false;
   if(pouchDebit>0&&!p.getControlerManager().processMoneyPouch())return false;
   if(!p.getControlerManager().canAddInventoryItem(item.getId(),q))return false;
   if(!purchaseRequirements(p,d)||!context.current()||p.getTemporaryAttributtes().get(CONTEXT)!=context||Native950Skilling.containers(p)!=c||!c.ownsInventory(p)||coins&&p.getMoneyPouchValue()!=pouch||!coins&&Native950CurrencyPouch.shopBalance(p,family.itemId)!=pouch||!stock.current()||currencyAfter!=currencyBefore&&Native950FeatureState.stored(p)!=currencyBefore)return false;
   if(change.commit().moved==0)return false;
   if(coins)p.setMoneyPouchValue(pouch-pouchDebit);else if(pouchDebit>0){currencyAfter.commit(p);Native950CurrencyPouch.publish(p,false);}int remaining=item.getAmount()-q; // CURRENCYPOUCH: backpack first, then the pouch
   if(keepsStock(shop,item.getId()))remaining=item.getAmount();
   shop.nativeSetStock(p,slot,remaining==0&&slot>=shop.getMainStock().length?null:new ShopItem(item.getId(),remaining,item.getPrice(),item.isNoBuyback()));
   Native950AchievementShops.bought(p,shop,item.getId(),q);shop.refreshShop();shop.sendInventory(p);Native950ShopCurrencies.publishBalance(p,family);return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 public static boolean sell(Player p,ShopViewer shop,int slot,int requested){try{return sellChecked(p,shop,slot,requested);}catch(IllegalArgumentException|IllegalStateException unsupported){return false;}}
 private static boolean sellChecked(Player p,ShopViewer shop,int slot,int requested){
  Native950ShopCurrencies.Family family=begin(p,shop);if(family==null||requested<1||slot<0||slot>=28)return false;
  if(shop.nativeSellingBlocked())return refuse(p,"This shop doesn't buy anything.");
  Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
  Item item=p.getInventory().getItem(slot);if(!ordinary(item))return refuse(p,"Modified items cannot be sold to shops.");
  if(!ItemConstants.isTradeable(item)||Native950ShopCurrencies.isCurrencyItem(item.getId())||item.getId()==54830)return refuse(p,CANT_SELL);
  int original=item.getId();com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(original);int stockId=d.isNoted()?d.getCertId():original;
  // Round 6, wiki "Sample item": a sample sold back while the sample stock is short returns to it, for no money.
  if(original==stockId&&Native950FreeSamples.returnsToSample(p,shop,stockId))return Native950FreeSamples.giveBack(p,shop,slot,original,requested);
  if(stockId<0||Native950ShopCurrencies.isCurrencyItem(stockId))return false;int stockSlot=shop.nativeSaleSlot(p,stockId);if(stockSlot<0)return refuse(p,NOT_BOUGHT_HERE);
  if(shop.nativeNoBuyback(stockId))return refuse(p,NOT_BOUGHT_HERE);
  boolean coins=family.coins();int held=count(p,original),cash=count(p,family.itemId);long pouch=coins?p.getMoneyPouchValue():Native950CurrencyPouch.shopBalance(p,family.itemId);if(held<0||cash<0||pouch<0)return false; // COINS64: long pouch; CURRENCYPOUCH
  Stock stock=new Stock(p,shop);ShopItem previous=shop.nativeStock(p,stockSlot);int stocked=previous==null?0:previous.getAmount();if(stocked<0)return false;
  int price=family.sellPrice(original);long pouchRoom=coins?Native950Coins.room(pouch):Native950CurrencyPouch.shopRoom(p,family.itemId);long room=pouchRoom+((long)Integer.MAX_VALUE-cash); // CURRENCYPOUCH: Tokkul proceeds go to the pouch
  int q=(int)Math.min(Math.min((long)requested,held),Math.min((long)Integer.MAX_VALUE-stocked,room/price));if(q<=0)return refuse(p,"The shop or your "+family.name+" storage is full.");
  long total=(long)price*q;long toPouch=Math.min(pouchRoom,total);int toInventory=(int)(total-toPouch);
  Native950Containers.EquipmentChange change=plan(c,p,original,q,products(family.itemId,toInventory),slot);if(change==null||change.result.moved==0)return refuse(p,"You do not have room for the sale proceeds.");
  if(coins&&warning(p,shop,slot,q,original,total,false))return true;
  Context context=(Context)p.getTemporaryAttributtes().get(CONTEXT);
  Native950FeatureState currencyBefore=Native950FeatureState.stored(p),currencyAfter=!coins&&toPouch>0?Native950CurrencyPouch.shopPlan(p,family.itemId,pouch+toPouch):currencyBefore;
  if(currencyAfter==null)return false;
  p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
  try{
   if(!p.getControlerManager().canDeleteInventoryItem(original,q))return false;
   if(toPouch>0&&!p.getControlerManager().processMoneyPouch())return false;
   if(toInventory>0&&!p.getControlerManager().canAddInventoryItem(family.itemId,toInventory))return false;
   if(!context.current()||p.getTemporaryAttributtes().get(CONTEXT)!=context||Native950Skilling.containers(p)!=c||!c.ownsInventory(p)||coins&&p.getMoneyPouchValue()!=pouch||!coins&&Native950CurrencyPouch.shopBalance(p,family.itemId)!=pouch||!stock.current()||currencyAfter!=currencyBefore&&Native950FeatureState.stored(p)!=currencyBefore)return false;
   if(change.commit().moved==0)return false;
   if(coins)p.setMoneyPouchValue(pouch+toPouch);else if(toPouch>0){currencyAfter.commit(p);Native950CurrencyPouch.publish(p,false);}shop.nativeSetStock(p,stockSlot,new ShopItem(stockId,stocked+q,family.buyPrice(stockId),previous!=null&&previous.isNoBuyback()));
   Native950AchievementShops.sold(p,shop,context.merchant,stockId,q);shop.refreshShop();shop.sendInventory(p);Native950ShopCurrencies.publishBalance(p,family);return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 private static boolean purchaseRequirements(Player p,com.rs.cache.loaders.ItemDefinitions d){
  // Every skill cape the client prices as one (params 258/259), not only the trimmed and master forms: a level-1 player cannot buy a 99 cape.
  if(d.getName().contains("cape (t)")||d.getName().contains(" master cape")||d.getName().equalsIgnoreCase("Dungeoneering cape")||Native950ShopPrices.isSkillCape(d.getId())){
   Map<Integer,Integer> requirements=Native950EquipmentTypes.requirements(d);
   if(requirements==null||Native950EquipmentActions.missingRequirementsFromXp(requirements,p.getSkills()::getXp)!=null)return refuse(p,"You do not meet this cape's skill requirements.");
  }
  return !((d.getName().equalsIgnoreCase("blue cape")||d.getName().equalsIgnoreCase("red cape"))&&!p.getQuestManager().completedQuest(Quests.NOMADS_REQUIEM))||refuse(p,"You need to complete Nomad's Requiem to buy this cape.");
 }
 private static boolean refuse(Player p,String message){p.sendMessage(message);return false;}

 /** Prestige-point purchases on the ordinary 1265 shop grid (icons + examine prices). Stock is not depleted. */
 private static boolean buyPrestige(Player p,ShopViewer shop,int slot,int requested){
  if(!available(p,shop)||requested<1||slot<0||slot>=shop.getStoreSize()||p.getTemporaryAttributtes().containsKey(BUSY))return false;
  Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
  ShopItem item=shop.nativeStock(p,slot);if(item==null||item.getAmount()<=0)return refuse(p,"There is no stock of that item at the moment.");
  com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(item.getId());
  if(!purchaseRequirements(p,d))return false;
  int price=Math.max(1,item.getPrice());int held=count(p,item.getId());if(held<0)return refuse(p,"Modified items cannot be used in this shop.");
  int balance=Native950Prestige.points(p);int q=(int)Math.min(Math.min((long)requested,item.getAmount()),(long)balance/price);
  q=Math.min(q,Integer.MAX_VALUE-held);if(!d.isStackable())q=Math.min(q,28);if(q<=0)return refuse(p,"You don't have enough prestige points or room for that purchase.");
  long total=(long)price*q;if(total>balance||total>Integer.MAX_VALUE)return refuse(p,"You don't have enough prestige points for that purchase.");
  Item[] out=products(item.getId(),q);if(out==null)return refuse(p,"You do not have enough inventory space to buy this.");
  Native950Containers.EquipmentChange change=c.prepareItemExchange(new int[0],new int[0],new int[0],out);
  if(change==null||change.result.moved==0)return refuse(p,"You do not have enough inventory space to buy this.");
  Context context=(Context)p.getTemporaryAttributtes().get(CONTEXT);Stock stock=new Stock(p,shop);
  Native950FeatureState before=Native950FeatureState.stored(p),after;
  try{after=Native950Prestige.planSpend(p,(int)total);}catch(IllegalArgumentException|IllegalStateException failed){return refuse(p,"You don't have enough prestige points for that purchase.");}
  if(after==null)return refuse(p,"You don't have enough prestige points for that purchase.");
  p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
  try{
   if(!p.getControlerManager().canAddInventoryItem(item.getId(),q))return false;
   if(!purchaseRequirements(p,d)||!context.current()||p.getTemporaryAttributtes().get(CONTEXT)!=context||Native950Skilling.containers(p)!=c||!c.ownsInventory(p)||!stock.current()||Native950FeatureState.stored(p)!=before||Native950Prestige.points(p)<total)return false;
   if(change.commit().moved==0)return false;
   after.commit(p);
   p.sendMessage("You buy "+q+" x "+d.getName()+" for "+total+" prestige points. Balance: "+Native950Prestige.points(p)+".");
   shop.refreshShop();shop.sendInventory(p);return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
}

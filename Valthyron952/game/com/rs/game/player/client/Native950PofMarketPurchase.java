package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;
import java.util.function.BooleanSupplier;

/** A market quantity is one exact container exchange and one preflighted farm-state plan. */
final class Native950PofMarketPurchase {
 private Native950PofMarketPurchase(){}
 static String buy(Player p,Native950PofState farm,Native950PofMarket.Entry e,int count,BooleanSupplier live){
  if(p==null||farm==null||e==null||count<1||count>25||e.price<1||!Native950Production.Recipe.ready(p)||!live.getAsBoolean())return "You cannot purchase that right now.";
  if(Native950FarmingPlanterPurchase.plan(e.output))return Native950FarmingPlanterPurchase.buy(p,farm,e,count,live);
  if(Native950FarmingBlueprint.NAME.equals(e.label))return count==1?Native950FarmingBlueprint.buy(p,farm,live):"You can only buy this blueprint once.";
  if(Native950Herbicide.UPGRADE_NAME.equals(e.label))return count==1?Native950Herbicide.buyUpgrade(p,farm,live):"You can only buy this upgrade once.";
  Native950FeatureState before=Native950FeatureState.stored(p);byte[] saved=before.get(70),bytes=farm.encode();Native950PofState next;
  try{if(saved!=null)Native950PofState.decode(saved);next=Native950PofState.decode(bytes);}catch(Exception bad){return "Your farm progress is unavailable.";}
  for(int i=0;i<count;i++){String reason=e.locked(p,next);if(reason!=null)return reason;if(!e.give.test(p,next))return "You cannot purchase that right now.";}
  long total=(long)e.price*count;if(total>Integer.MAX_VALUE)return "That purchase is too large.";int price=(int)total,pouch=Math.min(price,farm.beans),left=price-pouch;
  List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
  for(int slot=0;slot<28&&left>0;slot++){Item item=p.getInventory().getItem(slot);if(item==null||item.getAmount()<1||item.getId()!=Native950PofData.BEANS||!Native950ItemState.capture(item).isEmpty())continue;int n=Math.min(left,item.getAmount());slots.add(slot);ids.add(item.getId());amounts.add(n);left-=n;}
  if(left>0)return "You need "+price+" beans to buy that.";
  next.beans-=pouch;try{before.with(70,next.encode());}catch(IllegalArgumentException full){return "Your character cannot save this purchase right now.";}
  Item[] rewards=new Item[e.output<0?0:count];for(int i=0;i<rewards.length;i++)rewards[i]=new Item(e.output,1);Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return "Your backpack is unavailable.";
  Native950Containers.EquipmentChange change=slots.isEmpty()&&rewards.length==0?c.prepareStateCheck():c.prepareItemExchange(ints(slots),ints(ids),ints(amounts),rewards);
  if(change==null)return "You need more room in your backpack for that.";
  Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
  for(int amount:amounts)if(!p.getControlerManager().canDeleteInventoryItem(Native950PofData.BEANS,amount))return "You cannot spend these beans here.";
  if(rewards.length>0&&!p.getControlerManager().canAddInventoryItem(e.output,count))return "You cannot receive this reward here.";
  if(!Native950Production.Recipe.ready(p)||!live.getAsBoolean()||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!origin.matches(p)||Native950FeatureState.stored(p)!=before||!Arrays.equals(bytes,farm.encode())||e.locked(p,farm)!=null)return "Your purchase has changed; try again.";
  if(change.commit().moved==0)return "Your backpack changed before the purchase completed.";
  // These are the only fields modified by the market's pure state plans; animal clocks remain untouched.
  farm.beans=next.beans;farm.unlocks=next.unlocks;farm.totemsOwned=next.totemsOwned;farm.farmhands=next.farmhands;farm.rootDeeds=next.rootDeeds;
  System.arraycopy(next.deeds,0,farm.deeds,0,farm.deeds.length);System.arraycopy(next.kitsBought,0,farm.kitsBought,0,farm.kitsBought.length);
  Native950PofState.save(p,farm);return "You buy "+(count==1?"":count+" x ")+e.label+" for "+price+" beans.";
 }
 static int[] ints(List<Integer> list){int[] a=new int[list.size()];for(int i=0;i<a.length;i++)a[i]=list.get(i);return a;}
}

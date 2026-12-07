package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Bank;
import com.rs.game.WorldTile;
import java.util.*;
import java.util.function.Predicate;
/** Detached inventory/pouch/bank plan; shared container guards perform the final one-shot publish. */
final class Native950GrandExchangeTransfer {
 final Player player;final Native950Containers containers;final long oldPouch;long newPouch; // COINS64: the pouch is long (<= Native950Coins.MAX)
 final Object channel,controller;final WorldTile tile;final int accountMode;
 final Native950Containers.EquipmentChange inventory;Native950Containers.EquipmentBankChange bank;
 final Map<Integer,Integer> removed=new LinkedHashMap<>(),added=new LinkedHashMap<>();
 long items,coins;private boolean committed;
 Native950GrandExchangeTransfer(Player p,Native950Containers c){player=p;containers=c;oldPouch=p.getMoneyPouchValue();if(oldPouch<0)throw new IllegalArgumentException("Invalid money pouch.");newPouch=oldPouch;inventory=c.prepareStateCheck();channel=p.getRealChannel();controller=p.getControlerManager().getControler();tile=new WorldTile(p);accountMode=Native950ShopTransactions.accountMode(p);}
 void debitCoins(long value){if(value<0||value>oldPouch+Integer.MAX_VALUE)throw new IllegalArgumentException("You do not have enough coins.");long pouch=Math.min(value,oldPouch);newPouch-=pouch;int remaining=(int)(value-pouch);remove(remaining,-1,i->i.getId()==995);coins=value;}
 void debitItems(int quantity,int preferred,Predicate<Item> eligible){remove(quantity,preferred,eligible);items=quantity;}
 private void remove(int quantity,int preferred,Predicate<Item> eligible){int left=quantity;for(int pass=0;pass<2;pass++)for(int slot=0;slot<28&&left>0;slot++){if((pass==0)!=(slot==preferred))continue;Item i=inventory.nextInventory[slot];if(i==null||!eligible.test(i))continue;if(!ordinary(i))throw new IllegalArgumentException("Modified items cannot enter exchange escrow.");int q=Math.min(left,i.getAmount());left-=q;removed.put(i.getId(),Math.addExact(removed.getOrDefault(i.getId(),0),q));inventory.nextInventory[slot]=q==i.getAmount()?null:new Item(i.getId(),i.getAmount()-q);}if(left!=0)throw new IllegalArgumentException("You do not have enough items or coins.");}
 void credit(int itemId,long requestedItems,long requestedCoins,boolean toBank){
  if(requestedItems<0||requestedCoins<0)throw new IllegalArgumentException("Invalid exchange collection.");
  if(toBank){bank=containers.prepareEquipmentDeposit();if(requestedItems>0)items=bankAdd(itemId,requestedItems);bank.movedSlots=items>0?1:0;}
  else if(requestedItems>0)items=inventoryAdd(itemId,requestedItems);
  // Native GE money uses the pouch; overflow that fits ordinary coins goes to the backpack.
  long pouch=Math.min(requestedCoins,Native950Coins.room(newPouch));newPouch+=pouch;coins=pouch+inventoryAdd(995,requestedCoins-pouch);
  if(items==0&&coins==0)throw new IllegalArgumentException("There is no room to collect anything. Free some space first.");
 }
 private int inventoryAdd(int id,long requested){if(requested==0)return 0;Native950ItemCatalog.Entry type=containers.itemType(id);if(type==null)throw new IllegalArgumentException("That collection item is unavailable in this cache.");Item[] next=inventory.nextInventory;int moved=0;
  if(type.stackable){int target=-1;for(int n=0;n<next.length;n++)if(next[n]!=null&&next[n].getId()==id&&ordinary(next[n])){target=n;break;}if(target<0)for(int n=0;n<next.length;n++)if(next[n]==null){target=n;break;}if(target>=0){int old=next[target]==null?0:next[target].getAmount();moved=(int)Math.min(requested,(long)Integer.MAX_VALUE-old);if(moved>0)next[target]=new Item(id,old+moved);}}
  else{for(int n=0;n<next.length&&moved<requested;n++)if(next[n]==null){next[n]=new Item(id);moved++;}}
  if(moved>0)added.put(id,Math.addExact(added.getOrDefault(id,0),moved));return moved;
 }
 private int bankAdd(int id,long requested){if(containers.itemType(id)==null)throw new IllegalArgumentException("That collection item is unavailable in this cache.");Item[] next=bank.nextBank;int target=-1;for(int n=0;n<next.length;n++)if(next[n]!=null&&next[n].getId()==id&&ordinary(next[n])){target=n;break;}
  if(target<0){if(next.length>=Bank.MAX_BANK_SIZE)return 0;target=next.length;next=Arrays.copyOf(next,next.length+1);bank.nextBank=next;}
  int old=next[target]==null?0:next[target].getAmount(),moved=(int)Math.min(requested,(long)Integer.MAX_VALUE-old);if(moved>0){next[target]=new Item(id,old+moved);added.put(id,Math.addExact(added.getOrDefault(id,0),moved));}return moved;
 }
 boolean policies(){if(!context())return false;if(oldPouch!=newPouch&&!player.getControlerManager().processMoneyPouch())return false;for(Map.Entry<Integer,Integer> r:removed.entrySet())if(!player.getControlerManager().canDeleteInventoryItem(r.getKey(),r.getValue()))return false;for(Map.Entry<Integer,Integer> a:added.entrySet())if(!player.getControlerManager().canAddInventoryItem(a.getKey(),a.getValue()))return false;return context();}
 private boolean context(){return !committed&&player.getMoneyPouchValue()==oldPouch&&containers.ownsInventory(player)&&player.getRealChannel()==channel&&player.getControlerManager().getControler()==controller&&tile.matches(player)&&accountMode==Native950ShopTransactions.accountMode(player)&&player.isActive()&&!player.isDead()&&!player.isLocked()&&!player.hasFinished();}
 Native950Save preview(Native950Save base){if(!context())return null;Native950Save next=inventory.previewSave(base);if(next==null)return null;
  if(bank!=null){if(!same(player.getBank().bankTabs[0],bank.originalBank,bank.beforeBank))return null;Item[] rows=bank.nextBank;int[] ids=new int[rows.length],quantities=new int[rows.length];Arrays.fill(ids,-1);for(int n=0;n<rows.length;n++)if(rows[n]!=null){ids[n]=rows[n].getId();quantities[n]=rows[n].getAmount();}
   next=new Native950Save(next.username(),next.x(),next.y(),next.plane(),next.inventoryIds(),next.inventoryAmounts(),ids,quantities,next.equipmentIds(),next.equipmentAmounts(),next.equipmentKitClaimed(),next.skills(),next.vitals(),next.settings(),next.appearance(),next.identity(),next.skillProgress(),Native950ItemStates.capture(inventory.nextInventory,rows,inventory.nextEquipment));}
  return next.withSkillProgress(next.skillProgress().withMoneyPouch(newPouch));
 }
 boolean commit(){if(!context())return false;if(bank!=null&&bank.movedSlots>0&&bank.commit().moved==0)return false;if(inventory.commit().moved==0)return false;player.setMoneyPouchValue(newPouch);committed=true;return true;}
 static boolean ordinary(Item i){return i!=null&&i.getAmount()>=0&&Native950ItemState.supported(i)&&Native950ItemState.capture(i).isEmpty();}
 private static boolean same(Item[] now,Item[] refs,Item[] values){if(now.length!=refs.length)return false;for(int n=0;n<now.length;n++)if(now[n]!=refs[n]||!Native950ItemState.same(now[n],values[n]))return false;return true;}
}

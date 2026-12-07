package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Player;import java.util.*;
/** One completed Mining batch: selected spirit custody, backpack or one-charge porter delivery. */
public final class Native950MiningSpirits {
 private Native950MiningSpirits(){}
 public static final class Result {public final int total,spirits,bonus,banked;Result(int total,int spirits,int bonus,int banked){this.total=total;this.spirits=spirits;this.bonus=bonus;this.banked=banked;}}
 private static int spiritSlot(Player p,int id){if(id<0)return -1;for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&i.getId()==id&&i.getAmount()>0&&Native950OreBoxStorage.plain(i))return s;}return -1;}
 private static int boxSlot(Player p){for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&i.getAmount()==1&&Native950OreBoxStorage.box(i.getId())&&Native950OreBoxStorage.plain(i))return s;}return -1;}
 private static Item[] output(int id,int n){if(n==0)return new Item[0];if(Native950CacheItems.definition(id).isStackable())return new Item[]{new Item(id,n)};Item[] a=new Item[n];for(int i=0;i<n;i++)a[i]=new Item(id);return a;}
 private static final class Plan {
  final Native950GracePorter.Quote grace;
  final Player p;final int id,spirit,slot,used,base,bonus,total,boxSlot,tier;final boolean boxed,banked,metal;final Item held;final Native950ItemState heldState;final Native950OreBoxStorage.Guard guard;
  final Native950Containers.EquipmentChange change;final byte[] porter,metalBefore,metalAfter;final Item[][] tabs;final Item[] bankArray;final Item oldBank;final int oldAmount;
  Plan(Player p,int id,int spirit,int base,int bonus,int slot,int used){
   this.p=p;this.id=id;this.spirit=spirit;this.base=base;this.bonus=bonus;this.slot=slot;this.used=used;total=base+bonus+used;boxed=used>0&&slot<0;boxSlot=boxed?boxSlot(p):-1;held=boxSlot<0?null:p.getInventory().getItem(boxSlot);heldState=held==null?null:Native950ItemState.capture(held);guard=new Native950OreBoxStorage.Guard(p);
   porter=Native950FeatureState.stored(p).get(Native950DivinationPorter.TAG);int[] state=Native950DivinationPorter.state(p);tier=state[0];metal=Native950MetalBank.material(id);metalBefore=Native950FeatureState.stored(p).get(Native950MetalBank.TAG);
   grace=Native950GracePorter.quote(p);
   boolean bank=(state[1]>0||grace!=null)&&Native950DivinationPorter.category(id)!=null;byte[] nextMetal=null;
   if(bank&&metal){Map<Integer,Integer> next=Native950MetalBank.balances(p);long n=(long)next.getOrDefault(id,0)+total;if(n>Integer.MAX_VALUE)bank=false;else{next.put(id,(int)n);nextMetal=Native950MetalBank.encode(next);}}
   else if(bank){Item old=p.getBank().getItem(id);if(old==null?!p.getBank().hasBankSpace():(long)old.getAmount()+total>Integer.MAX_VALUE)bank=false;}
   banked=bank;metalAfter=nextMetal;tabs=banked&&!metal?p.getBank().bankTabs:null;bankArray=tabs==null?null:tabs[0];oldBank=banked&&!metal?p.getBank().getItem(id):null;oldAmount=oldBank==null?0:oldBank.getAmount();Item[] outputs=output(id,banked?0:total);
   change=slot>=0&&used>0?Native950Skilling.containers(p).prepareItemExchange(new int[]{slot},new int[]{spirit},new int[]{used},outputs):outputs.length==0?Native950Skilling.containers(p).prepareStateCheck():Native950Skilling.containers(p).prepareItemExchange(new int[0],new int[0],new int[0],outputs);
  }
  boolean possible(){return total>0&&total<=28&&change.result.moved>0&&(!boxed||held!=null&&guard.before.getOrDefault(spirit,0)>=used);}
  boolean current(){return (grace==null||grace.current())&&guard.current()&&Arrays.equals(porter,Native950FeatureState.stored(p).get(Native950DivinationPorter.TAG))&&(!boxed||Native950OreBox.held(p)!=null&&p.getInventory().getItem(boxSlot)==held&&heldState.equals(Native950ItemState.capture(held)))&&(!banked||(metal?Arrays.equals(metalBefore,Native950FeatureState.stored(p).get(Native950MetalBank.TAG)):p.getBank().bankTabs==tabs&&tabs[0]==bankArray&&p.getBank().getItem(id)==oldBank&&(oldBank==null||oldBank.getAmount()==oldAmount)));}
  Result commit(){
   Native950DivinationCacheBoost.Offer boost=Native950DivinationCacheBoost.prepare(p,banked?1:0,true);
   if(banked&&grace!=null)grace.debit(change,boost.cost(1));
   if(!possible()||!current()||!p.getControlerManager().canAddInventoryItem(id,total)||used>0&&slot>=0&&!p.getControlerManager().canDeleteInventoryItem(spirit,used)||!current()||!boost.current(p,banked?1:0))return null;
   try{if(banked&&metal)Native950FeatureState.stored(p).with(Native950MetalBank.TAG,metalAfter);}catch(IllegalArgumentException invalid){return null;} // Validate extension capacity before custody changes.
   if(change.commit().moved==0)return null;
   if(boxed){int n=guard.before.get(spirit)-used;if(n==0)guard.map.remove(spirit);else guard.map.put(spirit,n);}
   if(banked){if(metal){Native950FeatureState.put(p,Native950MetalBank.TAG,metalAfter);Native950MetalBank.publish(p);}else p.getBank().addItem(new Item(id,total),false);
    boost.complete(p,1);if(grace!=null)grace.publish();else{int left=Native950DivinationPorter.charges(p)-boost.cost(1);Native950DivinationPorter.save(p,tier,left);if(left==0)Native950DivinationPorter.expire(p,tier);}}
   p.getInventory().refresh();return new Result(total,used,bonus,banked?total:0);
  }
 }
 private static Plan plan(Player p,int id,int spirit,int base,int bonus){
  if(!Native950OreBoxStorage.live(p)||id<1||base<1||bonus<0||base+bonus>28)return null;int slot=spiritSlot(p,spirit),available=slot>=0?p.getInventory().getItem(slot).getAmount():Native950OreBox.availableSpirits(p,spirit);int used=Math.min(base,available);
  // Optional spirit ore is trimmed before other bonus ore, then the base batch, exactly as the native action did.
  for(int n=used;n>=0;n--){Plan plan=new Plan(p,id,spirit,base,bonus,slot,n);if(plan.possible())return plan;}
  for(int n=bonus-1;n>=0;n--){Plan plan=new Plan(p,id,spirit,base,n,slot,0);if(plan.possible())return plan;}
  for(int n=base-1;n>=1;n--){Plan plan=new Plan(p,id,spirit,n,0,slot,0);if(plan.possible())return plan;}return null;
 }
 public static boolean canReceive(Player p,int id){Native950MiningData.OreBoxItem row=Native950MiningData.boxItem(id);return plan(p,id,row==null?-1:row.spiritItem,1,0)!=null;}
 public static Result receive(Player p,int id,int spirit,int base,int bonus){Plan plan=plan(p,id,spirit,base,bonus);return plan==null?null:plan.commit();}
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.nio.ByteBuffer;
import java.util.*;

/** Durable universal charge pack. Balances use millionths of one charge; no item-variable packets.
 * Wiki Charge pack: starts100000, capacity200000..500000, divine charge3000,
 * six seconds paid per item per10 ticks; tier/slot/research/level/efficiency multipliers.
 * Internally charged manufactured armour is deliberately not a universal-pack consumer. */
public final class Native950ChargePack {
 public static final int TAG=8,PACK=36389,DIVINE=36390;
 static final long UNIT=1000000L,START=100000L*UNIT,MAX=500000L*UNIT,REFILL=3000L*UNIT;
 private static final Object KEY=new Object();
 private static Object verified;
 private static final int[] CAPACITY={200000,250000,300000,350000,400000,500000};
 private static final int[] REDUCTION={100,99,97,95,93,91,88,86,83,80};
 private Native950ChargePack(){}
 static final class Balance {
  final boolean installed,valid;final long units;
  Balance(boolean installed,long units){this(installed,units,true);}
  private Balance(boolean installed,long units,boolean valid){this.installed=installed;this.units=units;this.valid=valid;}
  byte[] encode(){if(!valid||units<0||units>MAX||!installed&&units!=0)throw new IllegalArgumentException("Invalid pack");return ByteBuffer.allocate(10).put((byte)1).put((byte)(installed?1:0)).putLong(units).array();}
  static Balance decode(byte[] bytes){
   if(bytes==null)return new Balance(false,0);
   if(bytes.length!=10||bytes[0]!=1||(bytes[1]!=0&&bytes[1]!=1))return invalid();
   long units=ByteBuffer.wrap(bytes,2,8).getLong();
   return units<0||units>MAX||bytes[1]==0&&units!=0?invalid():new Balance(bytes[1]==1,units);
  }
  static Balance invalid(){return new Balance(false,0,false);}
 }
 private static final class Runtime {
  final Channel owner;long tick;final Map<UUID,Long> paidUntil=new HashMap<>();Pending pending;
  Runtime(Player p){owner=p.getRealChannel();}
 }
 private static final class Pending {
  final Native950FeatureState features;final Native950Containers containers;final Native950Containers.Snapshot before;
  final Item selected;final int slot;final Object controller;final WorldTile tile;final long expires;
  Pending(Player p,Runtime runtime,int slot){
   this.slot=slot;features=Native950FeatureState.stored(p);containers=Native950Skilling.containers(p);
   before=containers.inventorySnapshot().detachedCopy();selected=p.getInventory().getItem(slot);
   controller=p.getControlerManager().getControler();tile=new WorldTile(p);expires=runtime.tick+100;
  }
 }
 private static Balance balance(Player p){return Balance.decode(Native950FeatureState.stored(p).get(TAG));}
 private static Runtime runtime(Player p){
  if(p==null||!p.isNative950()||p.getRealChannel()==null)return null;
  Object value=p.getTemporaryAttributtes().get(KEY);
  if(value instanceof Runtime&&((Runtime)value).owner==p.getRealChannel())return (Runtime)value;
  Runtime made=new Runtime(p);p.getTemporaryAttributtes().put(KEY,made);return made;
 }
 private static boolean live(Player p,Runtime r){return r!=null&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&r.owner==p.getRealChannel()&&r.owner.isActive();}
 public static void tick(Player p){
  Runtime r=runtime(p);if(r==null)return;r.tick++;Native950InternalArmour.tick(p);Native950InventionCombatPerks.tick(p);Native950InventionToolPerks.tick(p);Native950InventionSkillDevices.tick(p);
  r.paidUntil.entrySet().removeIf(e->e.getValue()<=r.tick);
  if(r.pending!=null&&(!live(p,r)||r.tick>=r.pending.expires||!r.pending.tile.matches(p)))cancel(p);
 }
 public static void close(Player p){if(p!=null){Native950InternalArmour.close(p);cancel(p);p.getTemporaryAttributtes().remove(KEY);}}
 public static boolean installed(Player p){return p!=null&&balance(p).valid&&balance(p).installed;}
 public static double charges(Player p){return p==null?0:balance(p).units/(double)UNIT;}
 public static int capacity(Player p){int tier=0;for(int id=51;id<=55;id++)if(Native950InventionDiscovery.discoveredId(p,id))tier=id-50;return CAPACITY[tier];}
 public static boolean handles(int id,String option){
  return id==PACK&&"Add to tool belt".equalsIgnoreCase(option)||id==DIVINE&&("Add 1".equalsIgnoreCase(option)||"Add X".equalsIgnoreCase(option)||"Add all".equalsIgnoreCase(option));
 }
 public static void item(Player p,int slot,int id,String option){
  if(!handles(id,option)||!Native950InventionItems.ready(p)||slot<0||slot>=28)return;verify();
  Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id||!ordinary(item))return;
  String why=Native950Invention.requirement(p);if(why!=null){p.sendMessage(why);return;}
  if(!balance(p).valid){p.sendMessage("Your stored charge-pack data needs recovery before it can be used.");return;}
  if(id==PACK){install(p,slot);return;}
  if("Add X".equalsIgnoreCase(option)){
   Runtime r=runtime(p);Native950Containers c=Native950Skilling.containers(p);if(r.pending!=null||c==null||!c.ownsInventory(p))return;
   if(!installed(p)){p.sendMessage("Add a charge pack to your tool belt first.");return;}
   Native950QuantityInput.verify();r.pending=new Pending(p,r,slot);
   r.owner.write(Native950Packets.openSub(1477,750,1418,true));r.owner.write(Native950Packets.openSub(1418,2,1469,true));
   r.owner.write(Native950Packets.hideInterface(1477,748,false));r.owner.write(Native950Packets.runClientScript(17396,"How many divine charges would you like to add?"));return;
  }
  refill(p,slot,"Add all".equalsIgnoreCase(option)?Integer.MAX_VALUE:1);
 }
 public static boolean quantity(Player p,Native950Actions.CountDialogueAction action){
  Runtime r=runtime(p);if(r==null||r.pending==null)return false;Pending pending=r.pending;cancel(p);
  if(action.count()<1||action.count()>Integer.MAX_VALUE||!live(p,r)||r.tick>=pending.expires||!pending.tile.matches(p)
   ||p.getControlerManager().getControler()!=pending.controller||Native950Skilling.containers(p)!=pending.containers
   ||Native950FeatureState.stored(p)!=pending.features||!pending.before.same(pending.containers.inventorySnapshot())
   ||p.getInventory().getItem(pending.slot)!=pending.selected)return true;
  refill(p,pending.slot,(int)action.count());return true;
 }
 public static boolean inputActive(Player p){Object value=p.getTemporaryAttributtes().get(KEY);return value instanceof Runtime&&((Runtime)value).pending!=null;}
 public static boolean cancel(Player p){
  if(p==null)return false;Object value=p.getTemporaryAttributtes().get(KEY);if(!(value instanceof Runtime))return false;
  Runtime r=(Runtime)value;if(r.pending==null)return false;r.pending=null;
  if(r.owner.isActive())for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())r.owner.write(packet);return true;
 }
 static boolean install(Player p,int slot){
  if(!Native950InventionItems.ready(p)||slot<0||slot>=28)return false;
  Balance before=balance(p);if(!before.valid)return false;
  if(before.installed){p.sendMessage("Your charge pack is already on your tool belt.");return false;}
  if(!Native950InventionDiscovery.discoveredId(p,3)){p.sendMessage("Discover the charge pack blueprint first.");return false;}
  if(Native950InventionTutorial.step(p,Native950InventionTutorial.phase(p)==4)!=null)return false;
  boolean done=consume(p,slot,PACK,1,new Balance(true,START),"You add the charge pack to your tool belt with 100,000 charges.");if(done)Native950InventionTutorial.installed(p);return done;
 }
 static int refill(Player p,int slot,int requested){
  if(!Native950InventionItems.ready(p)||slot<0||slot>=28||requested<1)return 0;
  Balance before=balance(p);if(!before.valid)return 0;
  if(!before.installed){p.sendMessage("Add a charge pack to your tool belt first.");return 0;}
  Item selected=p.getInventory().getItem(slot);if(selected==null||selected.getId()!=DIVINE||!ordinary(selected))return 0;
  long room=Math.max(0,capacity(p)*UNIT-before.units);int amount=(int)Math.min(Math.min((long)requested,selected.getAmount()),room/REFILL);
  if(amount==0){p.sendMessage("Your charge pack has no room for a full divine charge.");return 0;}
  Balance next=new Balance(true,before.units+amount*REFILL);
  return consume(p,slot,DIVINE,amount,next,"You add "+amount+" divine charge"+(amount==1?"":"s")+"; your pack holds "+next.units/UNIT+" charges.")?amount:0;
 }
 private static boolean consume(Player p,int slot,int id,int amount,Balance next,String message){
  verify();
  String why=Native950Invention.requirement(p);if(why!=null){p.sendMessage(why);return false;}
  Item source=p.getInventory().getItem(slot);if(source==null||source.getId()!=id||!ordinary(source))return false;
  Native950FeatureState features=Native950FeatureState.stored(p);byte[] encoded=next.encode();
  try{features.with(TAG,encoded);}catch(IllegalArgumentException full){p.sendMessage("Your charge pack could not be saved.");return false;}
  if(!Native950InventionItems.exchange(p,new int[]{slot},new int[]{id},new int[]{amount},new Item[0],
   ()->Native950FeatureState.stored(p)==features&&Native950Invention.requirement(p)==null))return false;
  Native950FeatureState.put(p,TAG,encoded);p.getInventory().refresh();p.sendMessage(message);return true;
 }
 private static boolean ordinary(Item item){return item!=null&&Native950ItemState.supported(item)&&Native950ItemState.capture(item).isEmpty();}
 public static boolean isAugmented(Item item){return item!=null&&item.getInventionData()!=null&&item.getInventionData().getOriginalItemId()>0;}
 static boolean universal(Item item){
  if(!isAugmented(item)||!Native950ItemState.supported(item)||Native950InventionItems.kind(item.getId())==0||!Native950InventionItems.validGizmos(item))return false;
  ItemDefinitions d=Native950CacheItems.definition(item.getId());
  // BIG8P2 invention: a manufactured skilling device records its "(new)" item as the original.
  return d.getCSOpcode(5772,0)==0&&item.getInventionData().getOriginalItemId()==Native950InventionItems.expectedOriginal(item.getId());
 }
 /** Interim native policy: permit equipping/inspection; require power before combat instead of silently using full stats. */
 public static String combatRefusal(Player p){
  if(p==null||!p.isNative950())return null;
  Native950InternalArmour.refresh(p);
  for(Item item:p.getEquipment().getItems().getItems())if(isAugmented(item)||item!=null&&Native950InternalArmour.supported(item.getId())){
   if(Native950InternalArmour.valid(item))continue;
   if(!universal(item))return "That augmented item's internal charge policy is not available yet.";
   if(!installed(p)||balance(p).units<=0)return "Your augmented equipment needs divine charges. Recharge your charge pack before combat.";
  }
  return null;
 }
 public static boolean powered(Player p,Item item){return Native950InternalArmour.active(item)||universal(item)&&installed(p)&&balance(p).units>0;}
 /** Called only when a real native attack lands or is attempted, never merely for selecting a target. */
 public static boolean combatUse(Player p){return combatUse(p,true);}
 public static boolean combatUse(Player p,boolean internalHit){
  if(p==null||!p.isNative950())return true;if(combatRefusal(p)!=null)return false;List<Item> items=new ArrayList<>();
  for(Item item:p.getEquipment().getItems().getItems())if(universal(item))items.add(item);
  boolean paid=spend(p,items);if(paid&&internalHit)Native950InternalArmour.hit(p);return paid;
 }
 static boolean spend(Player p,List<Item> items){
  if(items.isEmpty())return true;Runtime r=runtime(p);if(!live(p,r))return false;Balance before=balance(p);
  if(!before.valid||!before.installed||before.units<=0)return false;
  long cost=0;List<UUID> paid=new ArrayList<>();
  for(Item item:items){
   if(!universal(item))return false;UUID identity=Native950ItemState.capture(item).instanceId();
   if(identity==null)return false;
   if(r.paidUntil.getOrDefault(identity,0L)>r.tick)continue;
   long debit=Math.max(1,Math.round(6*rate(p,item)*UNIT));cost=Math.addExact(cost,debit);paid.add(identity);
  }
  if(cost==0)return true;
  // A short remaining balance is exhausted, never becomes negative and never grants a free interval.
  Balance after=new Balance(true,Math.max(0,before.units-cost));Native950FeatureState.put(p,TAG,after.encode());
  if(before.units<cost){p.sendMessage("Your charge pack has run out of power. Recharge it before using augmented equipment.");return false;}
  for(UUID id:paid)r.paidUntil.put(id,r.tick+10);return after.units>0;
 }
 /** BIG8P2 invention: a device priced in plain charges (urn enhancer 20 per urn): all or nothing, never negative. */
 static boolean spendCharges(Player p,double charges){
  if(p==null||!(charges>0))return false;
  if(Native950LeagueRelics.noAugmentChargeDrain(p))return true;
  Balance before=balance(p);long debit=Math.round(charges*UNIT);
  if(!before.valid||!before.installed||before.units<debit)return false;
  Native950FeatureState.put(p,TAG,new Balance(true,before.units-debit).encode());return true;
 }
 /** BIG8P2 invention: an action priced in seconds of use (binding rod crafts 10.5 s, crystal rod 21 s) instead of the interval. */
 static boolean spendSeconds(Player p,Item item,double seconds){
  if(item==null||!(seconds>0))return true;Runtime r=runtime(p);if(!live(p,r)||!universal(item))return false;Balance before=balance(p);
  if(!before.valid||!before.installed||before.units<=0)return false;
  long debit=Math.max(1,Math.round(seconds*rate(p,item)*UNIT));Native950FeatureState.put(p,TAG,new Balance(true,Math.max(0,before.units-debit)).encode());
  if(before.units<debit){p.sendMessage("Your charge pack has run out of power. Recharge it before using augmented equipment.");return false;}return true;
 }
 static int rank(Item item,int perkId){int rank=0;for(Gizmo g:item.getInventionData().getGizmos())if(g!=null)for(Perk perk:g.getPerks())if(perk!=null&&perk.getId()==perkId)rank=Math.max(rank,perk.getRank());return rank;}
 static int itemLevel(Player p,Item item){
  int cap=Native950InventionDiscovery.discoveredId(p,68)?20:Native950InventionDiscovery.discoveredId(p,67)?15:Native950InventionDiscovery.discoveredId(p,66)?10:Native950InventionDiscovery.discoveredId(p,65)?5:1;
  int[] thresholds={0,1160,2607,5176,8285,11760,15835,21152,28761,40120,57095,81960,117397,166496,232755,320080,432785,575592,753631,972440};
  int level=1;for(int i=1;i<thresholds.length&&item.getInventionData().getXp()>=thresholds[i];i++)level=i+1;return Math.min(cap,level);
 }
 static double rate(Player p,Item item){
  verify();ItemDefinitions d=Native950CacheItems.definition(item.getId());Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(item.getId());
  int research=0;for(int id=42;id<=50;id++)if(Native950InventionDiscovery.discoveredId(p,id))research=id-41;
  int tier=d.getCSOpcode(5679,d.getCSOpcode(750,1));
  int efficient=rank(item,28),enhanced=rank(item,64);if(efficient>6||enhanced>4)throw new IllegalArgumentException("Invalid efficiency rank");
  Item cape=p.getEquipment().getItem(Equipment.SLOT_CAPE);ItemDefinitions capeDef=cape==null?null:Native950CacheItems.definition(cape.getId());
  boolean inventionCape=capeDef!=null&&capeDef.getCSOpcode(277,-1)==Skills.INVENTION;
  return rate(tier,type.slot,Native950InventionItems.kind(item.getId())==3,type.twoHanded,research,itemLevel(p,item),efficient,enhanced,inventionCape);
 }
 static double rate(int tier,int slot,boolean tool,boolean twoHanded,int research,int level,int efficient,int enhanced,boolean cape){
  if(tier<1||tier>120||research<0||research>9||level<1||level>20||efficient<0||efficient>6||enhanced<0||enhanced>4)throw new IllegalArgumentException("Charge rate bounds");
  double size=tool?.25:twoHanded?1.5:slot==5?.5:1;
  double item=level>=18?.85:level>=14?.875:level>=5?.9:1;
  double efficiency=enhanced>0?1-.09*enhanced:1-.06*efficient;
  return ((tier<70?67:tier)-60)/8.0*size*(REDUCTION[research]/100.0)*item*efficiency*(cape?.98:1);
 }
 public static synchronized void verify(){
  if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Charge pack requires the paired cache");
  if(verified==Cache.STORE)return;
  ItemDefinitions pack=Native950CacheItems.definition(PACK),charge=Native950CacheItems.definition(DIVINE);
  if(pack==null||!"Charge pack".equals(pack.name)||pack.stackable!=0||!"Add to tool belt".equals(pack.inventoryOptions[0])
   ||charge==null||!"Divine charge".equals(charge.name)||charge.itemCategory!=3757||charge.stackable!=1
   ||!"Add 1".equals(charge.inventoryOptions[0])||!"Add X".equals(charge.inventoryOptions[2])||!"Add all".equals(charge.inventoryOptions[3])
   ||!"Efficient".equals(InventionDefinitions.getPerkNameById(28))||!"Enhanced Efficient".equals(InventionDefinitions.getPerkNameById(64)))throw new IllegalStateException("Charge pack cache contract changed");
  Native950InventionBlueprints.verifyCacheBindings();verified=Cache.STORE;
 }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.util.*;
import java.util.function.IntUnaryOperator;

/** Wiki Seren spirit37068115, Rare drop table37126411. The HSR subtable rate is a wiki estimate. */
public final class Native950SerenSpirit {
 static final int NPC_ID=26022,LIFETIME=50;
 static IntUnaryOperator random=com.rs.utils.Utils::random;
 static final Map<NPC,Spawn> SPAWNS=new LinkedHashMap<>();
 static final class Spawn {final String owner;final long until;Item reward;boolean collecting;Spawn(Player p){owner=p.getUsername();until=Native950Dnd.now()+30000;}}
 private Native950SerenSpirit(){}
 public static void xp(Player p,int skill,double xp) {
  if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly()||xp<=0||Native950GraceOfTheElves.worn(p)==null)return;
  if(skill!=Skills.ARCHAEOLOGY&&skill!=Skills.DIVINATION&&skill!=Skills.FARMING&&skill!=Skills.FISHING&&skill!=Skills.HUNTER&&skill!=Skills.MINING&&skill!=Skills.WOODCUTTING)return;
  Object action=p.getActionManager().getAction();
  if(skill==Skills.DIVINATION&&(action instanceof Native950ProductionAction||action instanceof Native950Divination.WeaveBoon))return;
  long minute=Native950Dnd.now()/60000+1;
  if(Native950Dnd.get(p,"seren.minute")==minute)return;
  Native950Dnd.put(p,"seren.minute",minute);
  if(random.applyAsInt(10)==0)spawn(p);
 }
 static NPC spawn(Player p) {
  Native950GraceOfTheElves.verify();WorldTile tile=new WorldTile(p);
  for(int[] d:new int[][]{{1,0},{0,1},{-1,0},{0,-1}})if(World.isFloorFree(p.getPlane(),p.getX()+d[0],p.getY()+d[1],1)){tile=new WorldTile(p.getX()+d[0],p.getY()+d[1],p.getPlane());break;}
  NPC npc=NPC.createNative950Diagnostic(NPC_ID,tile);SPAWNS.put(npc,new Spawn(p));
  try{World.addNative950Npc(npc);World.updateEntityRegion(npc);Native950World.getInstance().nativeNpcs().add(npc);}catch(RuntimeException e){despawn(npc);throw e;}
  if(Native950PotionBuffs.spiritAttractionActive(p)) {
   p.sendMessage("<col=00ffff>A Seren spirit appears. Your spirit attraction potion allows you to catch it as it spawns.");collect(p,npc,1);
  }else p.sendMessage("<col=00ffff>A Seren spirit appears, interested in your actions.");
  WorldTasksManager.schedule(new WorldTask(){public void run(){expire(npc);}},LIFETIME);
  return npc;
 }
 static void expire(NPC npc){Spawn s=SPAWNS.get(npc);if(s!=null){for(Player p:World.getPlayers())if(p!=null&&s.owner.equals(p.getUsername())&&p.isActive()&&!p.hasFinished())p.sendMessage("<col=e12e2e>The Seren spirit disappears before you could receive a gift from it.");despawn(npc);}}
 static void despawn(NPC npc){SPAWNS.remove(npc);Native950World.getInstance().nativeNpcs().remove(npc);if(!npc.hasFinished())World.removeNative950Npc(npc);}
 public static boolean visible(Player p,NPC npc){Spawn s=SPAWNS.get(npc);return s==null||p!=null&&s.owner.equals(p.getUsername());}
 static boolean handles(NPC npc,int option){return npc!=null&&npc.getId()==NPC_ID&&SPAWNS.containsKey(npc)&&option==1&&"Capture".equalsIgnoreCase(npc.getNative950MenuOption(option));}
 static boolean collect(Player p,NPC npc,int option) {
  if(!handles(npc,option))return false;Spawn s=SPAWNS.get(npc);
  if(!Native950RunePouches.live(p)||!visible(p,npc)||p.getPlane()!=npc.getPlane()||!p.withinDistance(npc,16))return true;
  if(Native950Dnd.now()>=s.until){expire(npc);return true;}
  if(s.collecting)return true;s.collecting=true;String destination;Item item;
  try{if(s.reward==null)s.reward=reward(luckTier(p),random);item=s.reward;destination=deliver(p,item,()->SPAWNS.get(npc)==s&&!npc.hasFinished()&&visible(p,npc)&&Native950Dnd.now()<s.until);}finally{s.collecting=false;}
  if(destination==null)return true;
  despawn(npc);p.sendMessage("<col=00ffff>The Seren spirit gifts you: "+item.getAmount()+" x "+Native950Production.name(item.getId())+". "+destination);return true;
 }
 static int luckTier(Player p) {
  int tier=Math.max(Native950ArchaeologyRelicEffects.luckTier(p),Native950CollectorsInsignia.luckTier(p));
  for(Item item:p.getEquipment().getItems().getItems())if(item!=null) {
   int id=item.getId();
   if(id==39812||id==39814||id==44559||id==44560)tier=Math.max(tier,4);
   else if(id==39808||id==44558)tier=Math.max(tier,3);
   else if(id==2572||id==20653||id==20655||id==20657||id==20659||id==41069||id==34037||id==51678)tier=Math.max(tier,2);
   else if(id==39818||id==51277||id==10132)tier=Math.max(tier,1);
  }
  return Math.max(tier,Native950LuckPotions.tier(p));
 }
 static Item reward(int tier,IntUnaryOperator roll) {
  Native950BossRareDrops.verify();List<Native950BossRareDrops.Row> rare=new ArrayList<>();int total=0;
  for(Native950BossRareDrops.Row row:Native950BossRareDrops.TABLES.get("rare")){
   if(row.id==1776&&tier>=2||row.id==44808&&tier>=3||row.id==378&&tier>=4)continue;
   rare.add(row);total+=row.weight;
  }
  Native950BossRareDrops.Row row=pick(rare,roll.applyAsInt(total));
  if(row.id==0){row=pick(Native950BossRareDrops.TABLES.get("super"),roll.applyAsInt(1280));
   if(tier>=4&&row.id==2259)return new Item(roll.applyAsInt(10)==0?39814:2064);
   if(tier>=4&&row.id==995)return new Item(20667);
  }
  return new Item(row.id,row.low+(row.high==row.low?0:roll.applyAsInt(row.high-row.low+1)));
 }
 private static Native950BossRareDrops.Row pick(List<Native950BossRareDrops.Row> rows,int n){if(n<0)throw new IllegalArgumentException("Negative roll");for(Native950BossRareDrops.Row r:rows){if(n<r.weight)return r;n-=r.weight;}throw new IllegalArgumentException("Invalid rare roll");}
 /** Never sends the spirit's gift back through gathering/porter hooks. */
 static String deliver(Player p,Item reward) {
  return deliver(p,reward,()->true);
 }
 static String deliver(Player p,Item reward,java.util.function.BooleanSupplier available) {
  if(!available.getAsBoolean())return null;
  Native950Containers c=Native950Skilling.containers(p);if(c==null)return null;
  Native950FeatureState state=Native950FeatureState.stored(p);
  ItemDefinitions d=Native950CacheItems.definition(reward.getId());int bankId=d!=null&&d.isNoted()?d.certId:reward.getId();
  Item prior=p.getBank().getItem(bankId);int held=prior==null?0:prior.getAmount();
  if(p.getBank().bankTabs.length==1&&(prior==null?p.getBank().hasBankSpace():Native950Nexus.ordinary(prior))&&(long)held+reward.getAmount()<=Integer.MAX_VALUE) {
   Item[][] tabs=p.getBank().bankTabs;Item[] original=tabs[0],identities=original.clone(),snapshot=new Item[original.length];List<Item> next=new ArrayList<>();int at=-1;
   for(int i=0;i<original.length;i++){snapshot[i]=Native950ItemState.copy(original[i]);next.add(Native950ItemState.copy(original[i]));if(original[i]==prior&&prior!=null)at=i;}
   if(prior!=null&&at<0)return null;
   Item received=new Item(bankId,held+reward.getAmount());if(at<0)next.add(received);else next.set(at,received);Item[][] result={next.toArray(new Item[0])};
   boolean committed=Native950GraceOfTheElves.commit(p,c.prepareStateCheck(),state,state,new Item[0],new Item[]{reward},()->{
     if(!available.getAsBoolean()||p.getBank().bankTabs!=tabs||tabs[0]!=original)return false;
     for(int i=0;i<original.length;i++)if(original[i]!=identities[i]||!Native950ItemState.same(original[i],snapshot[i]))return false;return true;
    },()->p.getBank().bankTabs=result);
   return committed?"The gift is sent to your bank.":null;
  }
  if(c.canReceiveItem(reward))return Native950GraceOfTheElves.commit(p,c.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{reward}),state,state,new Item[0],new Item[]{reward},available,()->{})?"The gift is sent to your backpack.":null;
  return Native950GraceOfTheElves.commit(p,c.prepareStateCheck(),state,state,new Item[0],new Item[]{reward},available,
    ()->World.addGroundItem(Native950ItemState.copy(reward),new WorldTile(p),p,true,60,0,false))?"The gift drops to the floor.":null;
 }
}

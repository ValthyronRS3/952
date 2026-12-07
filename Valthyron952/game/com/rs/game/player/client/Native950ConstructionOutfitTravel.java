package com.rs.game.player.client;
import com.rs.game.World;import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.*;import java.nio.ByteBuffer;import java.util.*;

/** Master constructor travel custody and remembered quick choice. Selector binding remains unaudited. */
public final class Native950ConstructionOutfitTravel {
 static final int TAG=214,HOUSE=200;private static final Object KEY=new Object(),BUSY=new Object();
 static final int[] SLOTS={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET};
 private Native950ConstructionOutfitTravel(){}
 static boolean valid(int dest){return dest==HOUSE||dest==0||dest>=1&&dest<=Native950ConstructionMasterOutfit.PORTALS.length||dest>=100&&dest<100+Native950ConstructionMasterOutfit.AGENTS.length;}
 static int configured(Player p){byte[] b=Native950FeatureState.stored(p).get(TAG);if(b==null)return -1;if(b.length!=3||b[0]!=1)return -2;int d=ByteBuffer.wrap(b,1,2).getShort();return valid(d)?d:-2;}
 static boolean outfit(Player p){if(p==null||p.getEquipment()==null)return false;for(int i=0;i<5;i++){Item item=p.getEquipment().getItem(SLOTS[i]);if(item==null||item.getId()!=51017+i||item.getAmount()!=1||!Native950ItemState.supported(item)||!Native950ItemState.capture(item).isEmpty())return false;}return true;}
 static boolean ready(Player p){return Native950InventionScreens.live(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isStunned()&&!Native950Thieving.underCombat(p)&&p.getNextWorldTile()==null&&!p.hasWalkSteps()&&outfit(p);}
 static final class Claim {
  final Object channel,controller;final WorldTile origin;final Item[] items=new Item[5];final byte[] config;final long expires;final Native950InventionScreens.Central central;
  Claim(Player p){channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);config=Native950FeatureState.stored(p).get(TAG);expires=Native950Abilities.clock(p)+300;central=Native950InventionScreens.central(p);for(int i=0;i<5;i++)items[i]=p.getEquipment().getItem(SLOTS[i]);}
  boolean current(Player p){if(p.getTemporaryAttributtes().get(KEY)!=this||!ready(p)||!origin.matches(p)||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||Native950Abilities.clock(p)>=expires||!Arrays.equals(config,Native950FeatureState.stored(p).get(TAG)))return false;for(int i=0;i<5;i++)if(items[i]!=p.getEquipment().getItem(SLOTS[i]))return false;return true;}
  boolean source(Player p){return current(p)&&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue()&&(Native950InventionScreens.central(p)==null||Native950InventionScreens.central(p)==central);}
 }
 static Claim claim(Player p){if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY))return null;Claim c=new Claim(p);p.getTemporaryAttributtes().put(KEY,c);return c;}
 static boolean configure(Player p,Claim c,int dest){if(c==null||!valid(dest)||!c.source(p)||configured(p)==-2)return false;Native950FeatureState before=Native950FeatureState.stored(p),after;
  try{after=before.with(TAG,ByteBuffer.allocate(3).put((byte)1).putShort((short)dest).array());if(!Native950FarmingPlanterPurchase.saveFits(p,after,TAG))return false;}catch(RuntimeException full){return false;}
  if(!c.source(p)||Native950FeatureState.stored(p)!=before)return false;after.commit(p);p.getTemporaryAttributtes().remove(KEY);p.sendMessage("Your hat's quick teleport now takes you to "+Native950ConstructionMasterOutfit.name(dest)+".");return true;}
 static boolean sameTarget(Player p,int dest,WorldTile wanted){WorldTile now=Native950ConstructionMasterOutfit.tile(p,dest);return now!=null&&wanted.matches(now);}
 static boolean travel(Player p,int dest){Claim c=claim(p);return c!=null&&travel(p,c,dest);}
 static boolean travel(Player p,Claim c,int dest){if(c==null||!valid(dest)||!c.source(p)||p.getTemporaryAttributtes().containsKey(BUSY))return false;p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
  try{if(dest==HOUSE){boolean ok=Native950Housing.enterWithPayment(p,true,()->c.source(p),()->c.source(p),()->true);if(ok)p.getTemporaryAttributtes().remove(KEY);return ok;}
   WorldTile target=Native950ConstructionMasterOutfit.tile(p,dest);if(target==null){p.sendMessage(dest==0?"You do not have a Construction contract.":"That destination is not available.");return false;}
   WorldTile to=Native950ArchaeologyTravel.landing(target);if(!World.isFloorFree(to.getPlane(),to.getX(),to.getY(),1))return false;
   if(!p.getControlerManager().processItemTeleport(new WorldTile(to))||!c.source(p)||!sameTarget(p,dest,target))return false;
   p.stopAll();if(!c.source(p)||p.getActionManager().getAction()!=null||!sameTarget(p,dest,target)||!World.isFloorFree(to.getPlane(),to.getX(),to.getY(),1))return false;
   p.getTemporaryAttributtes().remove(KEY);p.resetWalkSteps();p.setRouteEvent(null);p.setNextWorldTile(new WorldTile(to));p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);p.sendMessage("You teleport to "+Native950ConstructionMasterOutfit.name(dest)+".");return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 static boolean quick(Player p){int d=configured(p);if(d==-2){p.sendMessage("Your saved quick-teleport choice is unavailable and has been preserved.");return false;}if(d==-1)return chooser(p,true);return travel(p,d);}
 static boolean chooser(Player p,boolean configure){Claim c=claim(p);if(c==null)return false;if(configure&&configured(p)==-2){p.sendMessage("Your saved quick-teleport choice is unavailable and has been preserved.");return false;}
  List<String> labels=new ArrayList<>();List<Runnable> actions=new ArrayList<>();List<Integer> dests=new ArrayList<>();dests.add(HOUSE);dests.add(0);for(int i=0;i<Native950ConstructionMasterOutfit.PORTALS.length;i++)dests.add(1+i);for(int i=0;i<Native950ConstructionMasterOutfit.AGENTS.length;i++)dests.add(100+i);
  for(int d:dests){labels.add(d==0?"Construction contract":Native950ConstructionMasterOutfit.name(d));actions.add(()->{if(configure)configure(p,c,d);else travel(p,c,d);});}
  // Preserve the existing selector until its exact retail interface binding is evidenced.
  Native950PofDialogue.open(p,Native950PofDialogue.options(configure?"Quick teleport destination":"Master constructor's teleport",labels,actions));return true;
 }
}

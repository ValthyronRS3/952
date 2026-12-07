package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/** Native standalone848 confirmation for augmenting, dissolving, separating and siphoning equipment. */
public final class Native950InventionConfirmUi {
 static final int FACE=848;private static final Object KEY=new Object(),BUSY=new Object();
 private Native950InventionConfirmUi(){}
 static final class View {
  final int[] slots,ids,amounts;final Item[] items;final Native950ItemState[] states;
  final Native950Containers containers;final Object controller,channel;final WorldTile at;
  final String title,body,positive;final BooleanSupplier guard;final Function<BooleanSupplier,Boolean> effect;
  Native950InventionScreens.Central central;int settle=2;
  View(Player p,int first,int second,String title,String body,String positive,BooleanSupplier guard,Function<BooleanSupplier,Boolean> effect){
   slots=new int[]{first,second};items=new Item[]{p.getInventory().getItem(first),p.getInventory().getItem(second)};
   ids=new int[]{items[0].getId(),items[1].getId()};amounts=new int[]{items[0].getAmount(),items[1].getAmount()};
   states=new Native950ItemState[]{Native950ItemState.capture(items[0]),Native950ItemState.capture(items[1])};
   containers=Native950Skilling.containers(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();at=new WorldTile(p);
   this.title=title;this.body=body;this.positive=positive;this.guard=guard;this.effect=effect;
  }
 }
 static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
 static boolean ready(Player p){return Native950InventionItems.ready(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()
  &&p.getNextWorldTile()==null&&!p.getDialogueManager().hasDialogue()&&p.getActionManager().getAction()==null&&Native950Invention.requirement(p)==null;}
 static boolean source(Player p,View v){
  if(v==null||!ready(p)||v.channel!=p.getRealChannel()||!v.at.matches(p)||v.controller!=p.getControlerManager().getControler()
    ||v.containers==null||v.containers!=Native950Skilling.containers(p)||!v.containers.ownsInventory(p))return false;
  for(int i=0;i<2;i++)if(p.getInventory().getItem(v.slots[i])!=v.items[i]||v.items[i].getId()!=v.ids[i]||v.items[i].getAmount()!=v.amounts[i]
    ||!Native950ItemState.supported(v.items[i])||!v.states[i].equals(Native950ItemState.capture(v.items[i])))return false;
  return v.guard.getAsBoolean();
 }
 static boolean owns(Player p,View v){return v!=null&&v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,FACE);}
 static boolean current(Player p,View v){return view(p)==v&&owns(p,v)&&source(p,v);}
 static boolean open(Player p,int first,int second,String title,String body,String positive,BooleanSupplier guard,Function<BooleanSupplier,Boolean> effect){
  if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY)||!Native950InventionScreens.centralFree(p)||first<0||first>=28||second<0||second>=28||first==second||!guard.getAsBoolean())return false;
  for(int slot:new int[]{first,second}){Item item=p.getInventory().getItem(slot);if(item==null||item.getAmount()<1||!Native950ItemState.supported(item))return false;}
  verify();View v=new View(p,first,second,title,body,positive,guard,effect);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
  try{p.stopAll();if(!source(p,v)||!Native950InventionScreens.centralFree(p))return false;p.resetWalkSteps();p.setRouteEvent(null);
   Native950InventionScreens.openCentral(p,FACE,480,280);v.central=Native950InventionScreens.central(p);p.getTemporaryAttributtes().put(KEY,v);
   for(int child:new int[]{12,21})send(p,Native950Packets.interfaceEvents(FACE,child,-1,-1,1));
   for(int child:new int[]{13,22})send(p,Native950Packets.interfaceEvents(FACE,child,-1,-1,0));
   send(p,Native950Packets.interfaceEvents(FACE,32,-1,-1,2));render(p,v);return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 static void render(Player p,View v){send(p,Native950Packets.runClientScript(3960,v.title,v.body,v.positive,"Cancel","",-1,-1,0,0,1));}
 public static boolean dialogue(Player p,Native950Actions.DialogueClickAction a){
  View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;if(!owns(p,v)){close(p);return false;}if(!current(p,v)){close(p);return true;}
  if(a.slot()!=-1||a.componentId()!=12&&a.componentId()!=21)return true;
  if(a.componentId()==12){close(p);return true;}if(p.getTemporaryAttributtes().containsKey(BUSY))return true;
  p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{v.effect.apply(()->current(p,v));}finally{close(p);p.getTemporaryAttributtes().remove(BUSY);}return true;
 }
 static boolean handle(Player p,Native950Actions.InterfaceAction a){View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;if(!owns(p,v)){close(p);return false;}
  if(!current(p,v)){close(p);return true;}if(a.componentId()==32&&a.option()==1&&a.slot()==-1&&a.itemId()==-1)close(p);return true;}
 static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v);}
 public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(owns(p,v))Native950InventionScreens.closeCentral(p,FACE);}
 static void verify(){Native950QuestPinFile.verify("/native950/invention-confirm-ui-950.properties");}
 static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
}

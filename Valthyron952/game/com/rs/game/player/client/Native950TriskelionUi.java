package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/** Cache168 Reward Chest: native controls9/18/27/39/70, dynamic item grid35, note varbit47707. */
final class Native950TriskelionUi {
 static final int FACE=168,CONTAINER=99;private static final Object VIEW=new Object();
 static final class View{final WorldObject rock;final Object channel,controller;byte[] shown;int[] ids;View(Player p,WorldObject o){rock=o;channel=p.getRealChannel();controller=p.getControlerManager().getControler();}}
 static View view(Player p){Object v=p.getTemporaryAttributtes().get(VIEW);return v instanceof View?(View)v:null;}
 static boolean current(Player p,View v){return v!=null&&Native950InventionScreens.isOpen(p,FACE)&&p.getRealChannel()==v.channel&&p.getControlerManager().getControler()==v.controller&&Native950Triskelion.beside(p,v.rock)&&Arrays.equals(v.shown,Native950FeatureState.stored(p).get(Native950Triskelion.TAG));}
 static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
 static void open(Player p,WorldObject rock){if(!Native950Triskelion.beside(p,rock)||Native950Triskelion.rewards(p).items.isEmpty())return;Native950Triskelion.verify();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);Native950InventionScreens.openCentral(p,FACE,512,320);View v=new View(p,rock);p.getTemporaryAttributtes().put(VIEW,v);
  for(int c:new int[]{31,32,37,48})send(p,Native950Packets.hideInterface(FACE,c,true));send(p,Native950Packets.runClientScript(1334));
  send(p,Native950Packets.runClientScript(150,FACE<<16|35,CONTAINER,8,2,0,-1,"Take","Bank","","","","","","","",0));send(p,Native950Packets.interfaceEvents(FACE,35,0,15,0x406));for(int c:new int[]{9,18,27,39,70})send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2));refresh(p,v);
 }
 static void refresh(Player p,View v){Native950Triskelion.Rewards r=Native950Triskelion.rewards(p);v.ids=new int[r.items.size()];int[] ids=new int[16],amounts=new int[16];Arrays.fill(ids,-1);int at=0;for(Map.Entry<Integer,Integer> e:r.items.entrySet()){v.ids[at]=e.getKey();ids[at]=Native950Triskelion.deliveryId(e.getKey(),r.notes);amounts[at++]=e.getValue();}send(p,Native950Packets.inventoryFull(CONTAINER,false,ids,amounts));send(p,Native950Packets.varbitLarge(47707,r.notes?1:0));send(p,Native950Packets.interfaceText(FACE,33,"Triskelion treasure"));v.shown=Native950FeatureState.stored(p).get(Native950Triskelion.TAG);p.getRealChannel().flush();}
 static void close(Player p){p.getTemporaryAttributtes().remove(VIEW);Native950InventionScreens.closeCentral(p,FACE);}
 static void tick(Player p){View v=view(p);if(v!=null&&!current(p,v))close(p);}
 static void after(Player p,View v){if(Native950Triskelion.rewards(p).items.isEmpty())close(p);else refresh(p,v);}
 static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE)return false;View v=view(p);if(!current(p,v))return true;int component=a.componentId();if(component==35){if(a.slot()<0||a.slot()>=v.ids.length||a.itemId()!=Native950Triskelion.deliveryId(v.ids[a.slot()],Native950Triskelion.rewards(p).notes))return true;if(a.option()==1||a.option()==2){Native950Triskelion.claim(p,v.rock,a.option()==2,v.ids[a.slot()]);after(p,v);}return true;}
  if(a.option()!=1||a.itemId()!=-1||a.slot()!=-1)return true;if(component==39){close(p);return true;}if(component==18||component==27){Native950Triskelion.claim(p,v.rock,component==27,-1);after(p,v);}else if(component==70){Native950Triskelion.Rewards r=Native950Triskelion.rewards(p);r.notes=!r.notes;Native950FeatureState.put(p,Native950Triskelion.TAG,Native950Triskelion.encode(r));refresh(p,v);}else if(component==9){final byte[] shown=v.shown.clone();p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Abandon all remaining triskelion rewards?","Abandon rewards","Keep rewards");}public void run(int face,int button){boolean yes=button==OPTION_1;end();if(yes&&current(player,v)&&Arrays.equals(shown,v.shown)){Native950Triskelion.Rewards r=Native950Triskelion.rewards(player);r.items.clear();Native950FeatureState.put(player,Native950Triskelion.TAG,Native950Triskelion.encode(r));close(player);}}public void finish(){}});}return true;
 }
 private Native950TriskelionUi(){}
}

package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.packet.PacketRepository;
import io.netty.channel.Channel;

/** Native996: the authored timer rotates the arrow from varc1323;47024=2 selects the mattock/Excavate presentation. */
public final class Native950ArchaeologyCompassUi {
    static final int FACE=996,ROOT=1477,HOST=291,WRAPPER=289,TARGET=1323,KIND=47024;
    private static final String KEY="native950.archaeology.compass";
    private Native950ArchaeologyCompassUi(){}
    static final class View {
        final Item item;final Native950ItemState state;final Channel channel;final Object controller;final int closePolicy;
        View(Player p,Item item,int policy){this.item=item;state=Native950ItemState.capture(item);channel=p.getRealChannel();controller=p.getControlerManager().getControler();closePolicy=policy;}
    }
    static View view(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof View?(View)value:null;}
    static boolean mounted(Player p){return p.getInterfaceManager().getInterfaceParentId(FACE)==((ROOT<<16)|HOST);}
    static boolean carried(Player p,View v){
        if(v==null||!Native950ArchaeologyUi.live(p)||p.getRealChannel()!=v.channel||p.getControlerManager().getControler()!=v.controller)return false;
        for(Item item:p.getInventory().items.getItems())if(item==v.item)return item.getId()==Native950ArchaeologyTetracompass.POWERED&&Native950ItemState.supported(item)&&Native950ItemState.capture(item).equals(v.state);
        return false;
    }
    static boolean isOpen(Player p){return view(p)!=null&&mounted(p)&&carried(p,view(p));}
    static boolean open(Player p,int slot){
        if(!Native950ArchaeologyUi.live(p)||slot<0||slot>=28)return false;
        verify();
        if(!mounted(p)&&p.getInterfaceManager().containsInterfaceAtParent(ROOT,HOST)){p.sendMessage("Finish the current minigame view before observing the tetracompass.");return false;}
        Item item=Native950ArchaeologyTetracompass.assigned(p,slot);if(item==null)return false;
        int[] target=Native950ArchaeologyTetracompass.target(p,item,false);if(target==null)return false;
        View previous=view(p),v=new View(p,item,previous!=null&&mounted(p)?previous.closePolicy:p.getVarsManager().getValue(3871));
        p.getTemporaryAttributtes().put(KEY,v);
        if(!mounted(p)){send(p,Native950Packets.openSub(ROOT,HOST,FACE,true));p.getInterfaceManager().registerNativeOpen(FACE,ROOT,HOST);}
        bit(p,KIND,2);var(p,3871,1);
        send(p,Native950Packets.varc(TARGET,(target[2]<<28)|(target[0]<<14)|target[1]));
        send(p,Native950Packets.interfaceEvents(FACE,0,-1,-1,2));
        send(p,Native950Packets.interfaceEvents(ROOT,295,1,1,2));
        send(p,Native950Packets.hideInterface(ROOT,WRAPPER,false));
        send(p,Native950Packets.runClientScript(8862,17,1));send(p,Native950Packets.runClientScript(8310,17));
        send(p,Native950Packets.runClientScript(3338,(FACE<<16)|5,(FACE<<16)|7));
        send(p,Native950Packets.runClientScript(1364));p.getRealChannel().flush();return true;
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction action){
        View v=view(p);boolean close=action.interfaceId()==ROOT&&action.componentId()==295&&action.slot()==1;
        if(action.interfaceId()!=FACE&&!(v!=null&&close))return false;
        if(v==null)return true;if(!isOpen(p)){close(p);return true;}
        if(action.option()!=1||action.itemId()!=-1||!close&&(action.componentId()!=0||action.slot()!=-1))return true;
        if(!p.getControlerManager().processButtonClick(action.interfaceId(),action.componentId(),action.slot(),action.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||view(p)!=v||!isOpen(p))return true;
        if(close){close(p);return true;}
        Native950ArchaeologyTetracompass.startDig(p);return true;
    }
    public static void tick(Player p){View v=view(p);if(v!=null&&(!carried(p,v)||!mounted(p)))close(p);}
    public static void close(Player p){
        View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);
        if(p.getRealChannel()!=v.channel||v.channel==null||!v.channel.isActive()||!mounted(p))return;
        send(p,Native950Packets.closeSub(ROOT,HOST));p.getInterfaceManager().unregisterNativeOpen(FACE);
        send(p,Native950Packets.varc(TARGET,0));bit(p,KIND,0);var(p,3871,v.closePolicy);
        send(p,Native950Packets.hideInterface(ROOT,WRAPPER,true));send(p,Native950Packets.runClientScript(8841,58,0));
        send(p,Native950Packets.runClientScript(8862,17,0));send(p,Native950Packets.runClientScript(1364));
    }
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    static void bit(Player p,int id,int value){Native950ArchaeologyUi.varbit(p,id,value);}
    static void var(Player p,int id,int value){p.getVarsManager().setVar(id,value);send(p,Native950Packets.varp(id,value));}
    static void verify(){Native950QuestPinFile.verify("/native950/archaeology-compass-ui-950.properties");}
}

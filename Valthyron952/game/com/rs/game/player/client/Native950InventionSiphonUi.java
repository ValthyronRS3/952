package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/** Native1899: CS13655..13659, level enums13171/13172 and saved storage varbits37573..37579. */
public final class Native950InventionSiphonUi {
    static final int FACE=1899;
    private static final Object KEY=new Object();
    private static final int[] BUTTONS={37,51,54,56,58,60,62,66,70,74,79,84,90,95,99,102};
    private Native950InventionSiphonUi() { }
    private static final class View {
        final WorldTile origin;final Object controller;final Channel owner;
        boolean dropdown;Pending pending;long tick;
        View(Player p){origin=new WorldTile(p);controller=p.getControlerManager().getControler();owner=p.getRealChannel();}
    }
    private static final class Pending {
        final boolean crystal;final Native950Containers containers;final Native950Containers.Snapshot inventory;
        final byte[] state;final long expires;
        Pending(Player p,View v,boolean crystal){this.crystal=crystal;containers=Native950Skilling.containers(p);
            inventory=containers.inventorySnapshot().detachedCopy();state=Native950InventionDeviceState.of(p).encode();expires=v.tick+100;}
    }
    private static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean opened(Player p){View v=view(p);return v!=null&&Native950InventionScreens.isOpen(p,FACE)
        &&Native950InventionScreens.live(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()
        &&p.getNextWorldTile()==null&&v.owner==p.getRealChannel()&&v.origin.matches(p)
        &&v.controller==p.getControlerManager().getControler()&&Native950InventionMechanisedSiphon.carried(p);}
    static void open(Player p){
        if(!Native950InventionItems.ready(p)||!Native950InventionMechanisedSiphon.carried(p))return;
        Native950QuestPinFile.verify("/native950/invention-siphon-ui-950.properties");
        p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        sync(p);Native950InventionScreens.openCentral(p,FACE,512,336);
        p.getTemporaryAttributtes().put(KEY,new View(p));
        for(int component:BUTTONS)Native950InventionScreens.send(p,Native950Packets.interfaceEvents(FACE,component,-1,-1,2));
    }
    /** These same variables feed the item's native hover tooltip, including while the window is closed. */
    static void sync(Player p){
        if(p==null||!p.isNative950()||!Cache.isFlatReadOnly()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        Native950InventionDeviceState s=Native950InventionDeviceState.of(p);
        int[] masks={1,4,2,8};for(int i=0;i<4;i++)Native950ArchaeologyUi.varbit(p,37573+i,(s.siphonMask&masks[i])!=0?1:0);
        Native950ArchaeologyUi.varbit(p,37577,s.siphonLevel);
        Native950ArchaeologyUi.varbit(p,37578,s.siphons);
        Native950ArchaeologyUi.varbit(p,37579,s.crystalSiphons);
    }
    static void refresh(Player p){sync(p);if(opened(p)){Native950InventionScreens.send(p,Native950Packets.runClientScript(13657));
        Native950InventionScreens.send(p,Native950Packets.runClientScript(13659));}}
    static boolean controller(Player p,int component){return p.getControlerManager().processButtonClick(FACE,component,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET);}
    static boolean handle(Player p,Native950Actions.InterfaceAction a){
        View v=view(p);boolean row=a.interfaceId()==1477&&a.componentId()==897;
        if(row&&v!=null&&v.dropdown){
            v.dropdown=false;Native950InventionScreens.send(p,Native950Packets.interfaceEvents(1477,897,0,16,0));
            if(opened(p)&&a.option()==1&&a.itemId()==-1&&a.slot()>=0&&a.slot()<17&&controller(p,51)){
                Native950InventionDeviceState s=Native950InventionDeviceState.of(p);s.siphonLevel=a.slot()+4;Native950InventionDeviceState.save(p);refresh(p);
            }return true;
        }
        if(a.interfaceId()!=FACE)return false;
        if(!opened(p)){close(p);return true;}
        if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1||!controller(p,a.componentId()))return true;
        if(v.pending!=null){if(a.componentId()==37)close(p);return true;}
        v.dropdown=false;
        Native950InventionDeviceState s=Native950InventionDeviceState.of(p);int c=a.componentId();
        if(c==37){close(p);return true;}
        if(c==51){v.dropdown=true;Native950InventionScreens.send(p,Native950Packets.interfaceEvents(1477,897,0,16,2));return true;}
        int mask=c==54?1:c==56?4:c==58?2:c==60?8:0;
        if(mask!=0){s.siphonMask^=mask;Native950InventionDeviceState.save(p);refresh(p);return true;}
        if(c==99||c==102){prompt(p,v,c==102);return true;}
        switch(c){
            case 62:Native950InventionMechanisedSiphon.add(p,36730,50);break;
            case 66:Native950InventionMechanisedSiphon.remove(p,false,50);break;
            case 70:Native950InventionMechanisedSiphon.remove(p,false,1);break;
            case 74:Native950InventionMechanisedSiphon.add(p,36730,1);break;
            case 79:Native950InventionMechanisedSiphon.remove(p,true,50);break;
            case 84:Native950InventionMechanisedSiphon.remove(p,true,1);break;
            case 90:Native950InventionMechanisedSiphon.add(p,38872,1);break;
            case 95:Native950InventionMechanisedSiphon.add(p,38872,50);break;
            default:return true;
        }
        refresh(p);return true;
    }
    private static void prompt(Player p,View v,boolean crystal){
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return;
        Native950QuantityInput.verify();v.pending=new Pending(p,v,crystal);
        v.owner.write(Native950Packets.openSub(1477,750,1418,true));v.owner.write(Native950Packets.openSub(1418,2,1469,true));
        v.owner.write(Native950Packets.hideInterface(1477,748,false));
        v.owner.write(Native950Packets.runClientScript(17396,"How many "+(crystal?"crystal tool":"equipment")+" siphons would you like to store? (0-50)"));
    }
    public static boolean count(Player p,long count){
        View v=view(p);if(v==null||v.pending==null)return false;Pending pending=v.pending;cancel(p);
        if(count<0||count>50||!opened(p)||v.tick>=pending.expires||Native950Skilling.containers(p)!=pending.containers
            ||!pending.inventory.same(pending.containers.inventorySnapshot())||!Arrays.equals(pending.state,Native950InventionDeviceState.of(p).encode())
            ||!controller(p,pending.crystal?102:99))return true;
        Native950InventionDeviceState s=Native950InventionDeviceState.of(p);int held=pending.crystal?s.crystalSiphons:s.siphons;
        if(count>held)Native950InventionMechanisedSiphon.add(p,pending.crystal?38872:36730,(int)count-held);
        else if(count<held)Native950InventionMechanisedSiphon.remove(p,pending.crystal,held-(int)count);
        refresh(p);return true;
    }
    public static boolean cancel(Player p){View v=view(p);if(v==null||v.pending==null)return false;v.pending=null;
        if(v.owner.isActive())for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())v.owner.write(packet);return true;}
    static boolean inputActive(Player p){View v=view(p);return v!=null&&v.pending!=null;}
    static void tick(Player p){View v=view(p);if(v==null)return;v.tick++;if(!opened(p)){close(p);return;}if(v.pending!=null&&v.tick>=v.pending.expires)cancel(p);}
    static void close(Player p){View v=view(p);if(v==null)return;cancel(p);p.getTemporaryAttributtes().remove(KEY);
        if(v.dropdown&&v.owner.isActive()){v.owner.write(Native950Packets.runClientScript(10444));v.owner.write(Native950Packets.interfaceEvents(1477,897,0,16,0));}
        Native950InventionScreens.closeCentral(p,FACE);}
}

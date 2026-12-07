package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/** Native Herb bag185: CS7151 creates item children2*i+1 beneath component18 from container866. */
public final class Native950HerbloreBagUi {
    static final int FACE=185, ROOT=1477, HOST=736, WRAPPER=733, CONTAINER=866;
    private static final Object KEY=new Object();
    private Native950HerbloreBagUi() { }
    private static final class View {
        final Native950HerbloreBag.Anchor anchor;final long opened=System.nanoTime();
        View(Native950HerbloreBag.Anchor a){anchor=a;}
    }
    private static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean opened(Player p){View v=view(p);return v!=null&&v.anchor.current()&&p.getInterfaceManager().getInterfaceParentId(FACE)==((ROOT<<16)|HOST);}
    static void send(Player p,Native950Packets.Packet packet){if(p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(packet);}
    static void open(Native950HerbloreBag.Anchor anchor){
        if(anchor==null||!anchor.current())return;Player p=anchor.p;Native950HerbloreBag.verify();
        if(!Native950HerbloreBag.state(p).valid)return;
        if(p.getInterfaceManager().containsInterfaceAtParent(ROOT,HOST)&&!opened(p)){p.sendMessage("Close the current window before inspecting your herb bag.");return;}
        p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        p.getTemporaryAttributtes().put(KEY,new View(anchor));sync(p);
        send(p,Native950Packets.runClientScript(11145,436,352,0,0,(ROOT<<16)|WRAPPER));
        send(p,Native950Packets.runClientScript(11145,436,336,0,0,(ROOT<<16)|HOST));
        send(p,Native950Packets.openSub(ROOT,HOST,FACE,false));p.getInterfaceManager().registerNativeOpen(FACE,ROOT,HOST);
        send(p,Native950Packets.hideInterface(ROOT,WRAPPER,false));send(p,Native950Packets.runClientScript(1364));
        for(int c:new int[]{4,5,8})send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2));
        for(int i=0;i<Native950HerbloreBag.HERBS.length;i++)send(p,Native950Packets.interfaceEvents(FACE,18,2*i+1,2*i+1,2|4|1024));
    }
    static void sync(Player p){
        if(!Native950HerbloreBag.live(p))return;Native950HerbloreBag.State s=Native950HerbloreBag.state(p);if(!s.valid)return;
        int[] ids=Native950HerbloreBag.HERBS.clone(),amounts=new int[ids.length];
        for(int i=0;i<ids.length;i++){amounts[i]=s.count(i);if(amounts[i]==0)ids[i]=-1;Native950ArchaeologyUi.varbit(p,Native950HerbloreBag.VARBITS[i],amounts[i]);}
        send(p,Native950Packets.inventoryFull(CONTAINER,false,ids,amounts));
        if(opened(p))send(p,Native950Packets.runClientScript(7151));
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a==null||a.interfaceId()!=FACE)return false;
        if(!opened(p)){close(p);return true;}
        View v=view(p);int component=a.componentId();
        if(component==8){if(a.option()==1&&a.slot()==-1&&a.itemId()==-1)close(p);return true;}
        int selected=-1;
        if(component==18){
            if(a.slot()<1||(a.slot()&1)==0)return true;selected=(a.slot()-1)/2;
            if(selected>=Native950HerbloreBag.HERBS.length||a.itemId()!=Native950HerbloreBag.HERBS[selected]
                    ||(a.option()!=1&&a.option()!=2&&a.option()!=10))return true;
        }else if((component!=4&&component!=5)||a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;
        int packet=a.option()==2?PacketRepository.ACTION_BUTTON2_PACKET:a.option()==10?PacketRepository.ACTION_BUTTON10_PACKET:PacketRepository.ACTION_BUTTON1_PACKET;
        if(!p.getControlerManager().processButtonClick(FACE,component,a.slot(),a.itemId(),packet)||!opened(p))return true;
        if(selected>=0){
            if(a.option()==10)p.sendMessage(Native950Production.name(a.itemId())+": "+Native950HerbloreBag.state(p).count(selected)+" stored.");
            else Native950HerbloreBag.withdraw(v.anchor,selected,a.option()==2);
        }else if(component==4)Native950HerbloreBag.withdraw(v.anchor,-1,true);
        else Native950HerbloreBag.fill(v.anchor);
        return true;
    }
    public static void close(Player p){
        if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);
        if(p.getInterfaceManager().getInterfaceParentId(FACE)!=((ROOT<<16)|HOST))return;
        p.getInterfaceManager().unregisterNativeOpen(FACE);send(p,Native950Packets.closeSub(ROOT,HOST));
        send(p,Native950Packets.hideInterface(ROOT,WRAPPER,true));
        send(p,Native950Packets.runClientScript(11145,512,352,0,0,(ROOT<<16)|WRAPPER));send(p,Native950Packets.runClientScript(8389));send(p,Native950Packets.runClientScript(1364));
    }
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(opened(p)&&System.nanoTime()-v.opened<800000000L)return true;close(p);return true;}
    public static void tick(Player p){if(view(p)!=null&&!opened(p))close(p);}
}

package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/** The cache-authored Herbicide Settings1006:17 checkbox bits, toggle-all and collector permission. */
public final class Native950HerbicideUi {
    static final int FACE=1006, ROOT=1477, HOST=736, WRAPPER=733;
    static final int[] PRICES={16,26,33,41,49,68,82,89,96,103,108,115,122,131,138,145,152};
    static final int[] XP={17,179,180,181,182,183,184,185,186,187,188,189,190,191,192,193,194};
    private static final Object KEY=new Object();
    private Native950HerbicideUi() { }
    private static final class View {
        final Player p;final Object controller;final io.netty.channel.Channel channel;final WorldTile origin;final long opened=System.nanoTime();
        final int slot,kind;final Item selected;
        View(Player p){this.p=p;controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);
            int found=-1;Item source=null;for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=null&&item.getId()==19675){found=i;source=item;break;}}
            Item pocket=p.getEquipment().getItem(Equipment.SLOT_POCKET);if(source!=null){kind=0;slot=found;selected=source;}
            else if(pocket!=null&&pocket.getId()==19675){kind=1;slot=Equipment.SLOT_POCKET;selected=pocket;}else{kind=2;slot=-1;selected=null;}
        }
        boolean current(){return Native950HerbloreBag.live(p)&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&origin.matches(p)
                &&(kind==0?p.getInventory().getItem(slot)==selected:kind==1?p.getEquipment().getItem(slot)==selected:
                    Native950DropCleaners.learned(p,Native950DropCleaners.Kind.HERB)&&Native950Toolbelt.has(p,19675));}
    }
    private static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean opened(Player p){View v=view(p);return v!=null&&v.current()&&p.getInterfaceManager().getInterfaceParentId(FACE)==((ROOT<<16)|HOST);}
    private static void send(Player p,Native950Packets.Packet packet){if(p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(packet);}
    static void open(Player p){
        if(!Native950HerbloreBag.live(p)||!Native950DropCleaners.carried(p,Native950DropCleaners.Kind.HERB))return;Native950Herbicide.verify();
        if(!Native950Herbicide.state(p).valid){p.sendMessage("Your saved Herbicide settings are unavailable.");return;}
        if(p.getInterfaceManager().containsInterfaceAtParent(ROOT,HOST)&&!opened(p)){p.sendMessage("Close the current window before inspecting your herbicide.");return;}
        p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);p.getTemporaryAttributtes().put(KEY,new View(p));sync(p);
        send(p,Native950Packets.runClientScript(11145,512,464,0,0,(ROOT<<16)|WRAPPER));send(p,Native950Packets.runClientScript(11145,512,448,0,0,(ROOT<<16)|HOST));
        send(p,Native950Packets.openSub(ROOT,HOST,FACE,false));p.getInterfaceManager().registerNativeOpen(FACE,ROOT,HOST);
        send(p,Native950Packets.hideInterface(ROOT,WRAPPER,false));send(p,Native950Packets.runClientScript(1364));
        for(int component:Native950Herbicide.COMPONENTS)events(p,component);for(int component:new int[]{75,177,178})events(p,component);
        for(int i=0;i<Native950Herbicide.HERBS.length;i++){
            int herb=Native950Herbicide.HERBS[i];long price=Native950GrandExchangeCatalog.guidePrice(herb);Native950DropCleaners.Row r=Native950DropCleaners.row(herb);
            send(p,Native950Packets.interfaceText(FACE,PRICES[i],price<0?"-":String.format(java.util.Locale.ROOT,"%,d gp",price)));
            send(p,Native950Packets.interfaceText(FACE,XP[i],String.format(java.util.Locale.ROOT,"%.1f xp",r.xp)));
        }
    }
    private static void events(Player p,int component){send(p,Native950Packets.interfaceEvents(FACE,component,-1,-1,2));}
    static void sync(Player p){
        if(!Native950HerbloreBag.live(p))return;Native950Herbicide.State s=Native950Herbicide.state(p);if(!s.valid)return;
        Native950ArchaeologyUi.varp(p,1086,s.herbs);Native950ArchaeologyUi.varbit(p,41612,(s.flags&Native950Herbicide.UPGRADED)!=0?1:0);
        Native950ArchaeologyUi.varbit(p,41614,(s.flags&Native950Herbicide.COLLECT)!=0?1:0);
        if(opened(p)){send(p,Native950Packets.runClientScript(14116));send(p,Native950Packets.runClientScript(358));}
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a==null||a.interfaceId()!=FACE)return false;if(!opened(p)){close(p);return true;}
        if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;int c=a.componentId();
        if(c==75){close(p);return true;}int i=-1;for(int n=0;n<Native950Herbicide.COMPONENTS.length;n++)if(c==Native950Herbicide.COMPONENTS[n])i=n;
        if(i<0&&c!=177&&c!=178)return true;
        if(!p.getControlerManager().processButtonClick(FACE,c,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!opened(p))return true;
        if(c==178){if(!Native950Herbicide.toggleCollector(p))p.sendMessage("Buy the herbicide collector upgrade from the Farmers' Market first.");}
        else Native950Herbicide.select(p,c==177?-1:i);return true;
    }
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);if(p.getInterfaceManager().getInterfaceParentId(FACE)!=((ROOT<<16)|HOST))return;
        p.getInterfaceManager().unregisterNativeOpen(FACE);send(p,Native950Packets.closeSub(ROOT,HOST));send(p,Native950Packets.hideInterface(ROOT,WRAPPER,true));
        send(p,Native950Packets.runClientScript(11145,512,352,0,0,(ROOT<<16)|WRAPPER));send(p,Native950Packets.runClientScript(8389));send(p,Native950Packets.runClientScript(1364));}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(opened(p)&&System.nanoTime()-v.opened<800000000L)return true;close(p);return true;}
    public static void tick(Player p){if(view(p)!=null&&!opened(p))close(p);}
}

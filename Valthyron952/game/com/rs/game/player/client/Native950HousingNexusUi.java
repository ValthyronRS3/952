package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;
/** Actual1143 Portal Nexus:16283/16288 render saved slots61312..61354, original spell art and hotkeys. */
public final class Native950HousingNexusUi {
    static final int FACE=1143,GRID=5,CLOSE=8;
    private static final Object KEY=new Object(),BUSY=new Object();
    private Native950HousingNexusUi(){}
    private static final class View {
        final Player owner;final WorldObject object;final int placement,item,tier;final int[] destinations;
        final Object controller,channel;final WorldTile origin;final byte[] saved;Native950InventionScreens.Central central;int settle=2;
        View(Player p,Player owner,WorldObject object,Native950HousingState.Furniture placed,Native950HousingCatalog.Furniture def){
            this.owner=owner;this.object=object;placement=placed.id;item=def.itemId;int capacity=Native950HousingCatalog.nexusCapacity(item);tier=capacity==5?1:capacity==10?2:capacity==15?3:4;
            List<Integer> active=Native950HousingTravel.active(Native950HousingState.get(owner));destinations=new int[Math.min(capacity,active.size())];for(int i=0;i<destinations.length;i++)destinations[i]=active.get(i);
            controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);saved=Native950FeatureState.stored(owner).get(Native950HousingState.TAG);
        }
    }
    /** CS950 0xDB/handler1401F5B10: grouped dynamic child roots; children inside a row are not actors. */
    static int actor(int row){return row==0?0:4096+(row-1)*256;}
    static int row(int actor){if(actor==0)return 0;if(actor<4096||actor>actor(43)||(actor-4096)%256!=0)return -1;return 1+(actor-4096)/256;}
    static boolean isOpen(Player p){View v=view(p);return v!=null&&owns(p,v);}
    private static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    private static boolean owns(Player p,View v){return v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,FACE);}
    private static boolean source(Player p,View v){return Native950InventionScreens.live(p)&&v.origin.matches(p)&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()
        &&Arrays.equals(v.saved,Native950FeatureState.stored(v.owner).get(Native950HousingState.TAG))&&Native950HousingFurniture.ready(p,v.owner,v.object,v.placement);}
    private static boolean current(Player p,View v){return view(p)==v&&owns(p,v)&&source(p,v);}
    public static boolean open(Player p,Player owner,WorldObject object,int placement,Native950HousingCatalog.Furniture def){
        if(p==null||owner==null||def==null||Native950HousingCatalog.nexusCapacity(def.itemId)<1||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        Native950HousingState.Furniture placed=Native950HousingFurniture.ready(p,owner,object);if(placed==null||placed.id!=placement||placed.itemId!=def.itemId)return false;
        verify();View v=new View(p,owner,object,placed,def);if(v.destinations.length==0)return false;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{Native950InventionScreens.Central before=Native950InventionScreens.central(p);p.stopAll();
            if(!source(p,v)||p.getDialogueManager().hasDialogue()||p.getActionManager().getAction()!=null||!Native950InventionScreens.centralFree(p)
                ||Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=before)return false;
            // The original root is fully relative: it uses the ordinary central-window footprint.
            Native950InventionScreens.openCentral(p,FACE,512,352);v.central=Native950InventionScreens.central(p);p.getTemporaryAttributtes().put(KEY,v);publish(p,v);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    private static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    private static void publish(Player p,View v){
        Native950ArchaeologyUi.varbit(p,61266,v.tier);Native950ArchaeologyUi.varbit(p,61311,(int)Native950HousingState.get(v.owner).counter("nexus_default"));
        for(int slot=0;slot<43;slot++)Native950ArchaeologyUi.varbit(p,61312+slot,slot<v.destinations.length?v.destinations[slot]:0);
        // Native onLoad snapshots the selected furniture key; original list renderer reads DB94 and original spell structs.
        p.getVarsManager().setVar(13524,Native950HousingCatalog.furniture(v.item).key);send(p,Native950Packets.varp(13524,Native950HousingCatalog.furniture(v.item).key));
        for(int row=0;row<v.destinations.length;row++){int actor=actor(row);send(p,Native950Packets.interfaceEvents(FACE,GRID,actor,actor,2));}send(p,Native950Packets.interfaceEvents(FACE,CLOSE,-1,-1,2));send(p,Native950Packets.runClientScript(16283));
    }
    static boolean handle(Player p,Native950Actions.InterfaceAction a){View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;if(!owns(p,v)){close(p);return false;}
        if(!current(p,v)){close(p);return true;}if(a.componentId()==CLOSE&&a.slot()==-1&&a.itemId()==-1&&a.option()==1){close(p);return true;}
        int row=row(a.slot());if(a.componentId()!=GRID||a.option()!=1||a.itemId()!=-1||row<0||row>=v.destinations.length||p.getTemporaryAttributtes().containsKey(BUSY))return true;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
            boolean accepted=p.getControlerManager().processButtonClick(FACE,GRID,a.slot(),-1,PacketRepository.ACTION_BUTTON1_PACKET); if(!current(p,v)){close(p);return true;}if(!accepted)return true;
            int destination=v.destinations[row];close(p);if(source(p,v))Native950HousingTravel.nexusTrip(p,v.owner,v.object,v.placement,destination);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(owns(p,v))Native950InventionScreens.closeCentral(p,FACE);}
    static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)publish(p,v);}
    static void verify(){Native950QuestPinFile.verify("/native950/housing-nexus-ui-950.properties");}
}

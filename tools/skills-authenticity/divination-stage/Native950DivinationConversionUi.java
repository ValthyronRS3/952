package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.actions.divination.DivinationConvert.ConvertMode;
import com.rs.game.player.actions.divination.MemoryInfo;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** The paired131 Memory Conversion selector. Configure changes a saved default, never converts items. */
public final class Native950DivinationConversionUi {
    static final int FACE=131, TAG=208, MODE_BIT=40524;
    private static final Object KEY=new Object();
    private Native950DivinationConversionUi() {}
    static final class View {
        final WorldObject rift; final WorldTile origin; final Object controller;
        final io.netty.channel.Channel channel; final long opened=System.nanoTime();
        byte[] saved; int settle=2; boolean busy;
        View(Player p,WorldObject o){rift=o;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();saved=Native950FeatureState.stored(p).get(TAG);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static int selected(Player p){
        byte[] data=Native950FeatureState.stored(p).get(TAG);
        if(data!=null)return data.length==2&&data[0]==1&&(data[1]&255)<=2?data[1]&255:-1;
        ConvertMode old=p.getConvertMode();return old==ConvertMode.CONVERT_TO_ENERGY?2:old==ConvertMode.CONVERT_TO_MORE_XP?1:0;
    }
    static ConvertMode mode(Player p){int n=selected(p);return n<0?null:n==2?ConvertMode.CONVERT_TO_ENERGY:n==1?ConvertMode.CONVERT_TO_MORE_XP:ConvertMode.CONVERT_TO_XP;}
    static boolean station(Player p,WorldObject o){return Native950InventionScreens.live(p)&&Native950Runecrafting.stationary(p)&&!Native950Thieving.underCombat(p)&&Native950Divination.isRift(o)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&station(p,v.rift)&&v.origin.matches(p)&&v.controller==p.getControlerManager().getControler()&&v.channel==p.getRealChannel()&&Native950InventionScreens.isOpen(p,FACE)&&Arrays.equals(v.saved,Native950FeatureState.stored(p).get(TAG));}
    public static void open(Player p,WorldObject o){
        if(!station(p,o)||selected(p)<0)return;verify();close(p);p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950InventionScreens.openCentral(p,FACE,512,332);View v=new View(p,o);p.getTemporaryAttributtes().put(KEY,v);
        for(int component:new int[]{8,10,13,16})send(p,Native950Packets.interfaceEvents(FACE,component,-1,-1,2));render(p);
    }
    static void render(Player p){
        int selected=selected(p);if(selected<0)return;
        p.getVarsManager().forceSendVarBit(MODE_BIT,selected);
        boolean memories=false,energy=false;
        for(MemoryInfo info:MemoryInfo.values()){
            boolean normal=p.getInventory().containsItem(info.getMemoryId(),1),enriched=info.hasEnriched()&&p.getInventory().containsItem(info.getEnrichedMemoryId(),1);
            memories|=normal||enriched;energy|=normal&&p.getInventory().containsItem(info.getEnergyId(),5)||enriched&&p.getInventory().containsItem(info.getEnergyId(),10);
        }
        send(p,Native950Packets.varc(3710,memories?1:0));send(p,Native950Packets.varc(3712,energy?1:0));
        send(p,Native950Packets.runClientScript(356));
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;
        if(!current(p,v)){close(p);return true;}if(v.busy||a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;
        int component=a.componentId();if(component==8){close(p);return true;}
        int mode=component==10?2:component==13?0:component==16?1:-1;if(mode<0)return true;
        Native950FeatureState before=Native950FeatureState.stored(p),after;
        try{after=before.with(TAG,new byte[]{1,(byte)mode});}catch(IllegalArgumentException full){render(p);return true;}
        v.busy=true;
        try{
            if(!p.getControlerManager().processButtonClick(FACE,component,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v)||Native950FeatureState.stored(p)!=before){if(current(p,v))render(p);return true;}
            after.commit(p);v.saved=after.get(TAG);render(p);
            String message=mode==2?"You will now convert memories into energy.":mode==0?"You will now convert memories into XP, and keep energy.":"You will now convert memories and energy into XP.";
            p.getPackets().sendGameMessage("<col=00ff00>"+message,true);
            // Cache7774/426 renders the transient component-anchored popup, not a blocking dialogue.
            String popup=mode==2?"You will now convert<br>memories into energy.":mode==0?"You will now convert<br>memories into XP, and keep<br>energy.":"You will now convert<br>memories and energy into<br>XP.";
            send(p,Native950Packets.runClientScript(7774,"<col=00ff00>"+popup,(FACE<<16)|component,-1,0));
        }finally{v.busy=false;}
        return true;
    }
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p);}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    public static void verify(){Native950QuestPinFile.verify("/native950/divination-conversion-ui-950.properties");}
}

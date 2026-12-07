package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;
import java.util.function.BooleanSupplier;

/** Transcript:Fixate36798854: original720 selector followed by standalone848 FIXATION. */
public final class Native950ArchaeologyFixateUi {
    static final int SELECT=720,CONFIRM=848;
    static final int[] BUTTONS={1,20,23,26,29,32,35,38,41,44};
    private static final Object KEY=new Object(),BUSY=new Object();
    private Native950ArchaeologyFixateUi(){}
    static final class View {
        final WorldObject hotspot;final int[] artefacts;final boolean clearing;final WorldTile origin;
        final Object channel,controller;final Native950Containers containers;final byte[] progress;
        Native950InventionScreens.Central central;int selected=-1,face,settle=2;
        View(Player p,WorldObject hotspot,boolean clearing){this.hotspot=hotspot;this.clearing=clearing;
            artefacts=clearing?new int[0]:Native950Archaeology.hotspot(hotspot).artefacts.clone();
            origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();containers=Native950Skilling.containers(p);
            progress=Native950FeatureState.stored(p).get(80);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean live(Player p){return Native950InventionScreens.live(p)&&Native950QuestExchange.ready(p);}
    static boolean ready(Player p){return live(p)&&!p.getDialogueManager().hasDialogue()&&p.getActionManager().getAction()==null;}
    static boolean free(Player p){return !p.getInterfaceManager().containsInterfaceAtParent(1477,736);}
    static boolean source(Player p,View v){
        if(v==null||!ready(p)||v.channel!=p.getRealChannel()||v.controller!=p.getControlerManager().getControler()||!v.origin.matches(p)
                ||v.containers==null||v.containers!=Native950Skilling.containers(p)||!v.containers.ownsInventory(p)
                ||!Arrays.equals(v.progress,Native950FeatureState.stored(p).get(80)))return false;
        if(v.clearing)return Native950ArchaeologyState.progress(p).fixateArtefact>0;
        return World.getObjectWithType(v.hotspot,v.hotspot.getType())==v.hotspot&&Native950ArchaeologyFixate.targetAllowed(p,v.hotspot,Native950Archaeology.hotspot(v.hotspot))
                &&Arrays.equals(v.artefacts,Native950Archaeology.hotspot(v.hotspot).artefacts);
    }
    static boolean owns(Player p,View v){return v!=null&&v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,v.face);}
    static boolean current(Player p,View v){return view(p)==v&&owns(p,v)&&source(p,v);}
    static boolean open(Player p,WorldObject hotspot,BooleanSupplier permission){return open(p,hotspot,false,permission);}
    static boolean openClear(Player p,BooleanSupplier permission){return open(p,null,true,permission);}
    private static boolean open(Player p,WorldObject hotspot,boolean clearing,BooleanSupplier permission){
        if(!live(p)||p.getTemporaryAttributtes().containsKey(BUSY)||!validProgress(Native950FeatureState.stored(p).get(80)))return false;
        Native950ArchaeologyFixate.sync(p);
        boolean empty=clearing&&Native950ArchaeologyState.progress(p).fixateArtefact<=0;
        if(!clearing&&!Native950ArchaeologyFixate.targetAllowed(p,hotspot,Native950Archaeology.hotspot(hotspot)))return false;
        View v=new View(p,hotspot,clearing);if(v.artefacts.length>10)return false;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            if(!permission.getAsBoolean()||v.channel!=p.getRealChannel()||v.controller!=p.getControlerManager().getControler()||!v.origin.matches(p)
                    ||!Arrays.equals(v.progress,Native950FeatureState.stored(p).get(80)))return false;
            if(empty){if(live(p))message(p,"You are not fixating on an artefact.",false);return true;}
            if(view(p)!=null)close(p);if(!free(p))return false;
            p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);p.getDialogueManager().finishDialogue();
            if(!source(p,v)||!free(p))return false;
            verify();mount(p,v,clearing?CONFIRM:SELECT);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    static void mount(Player p,View v,int face){
        close(p);v.face=face;v.settle=2;
        Native950InventionScreens.openCentral(p,face,face==SELECT?512:480,face==SELECT?333:280);
        v.central=Native950InventionScreens.central(p);p.getTemporaryAttributtes().put(KEY,v);
        if(face==SELECT){for(int child:BUTTONS)send(p,Native950Packets.interfaceEvents(face,child,-1,-1,1));send(p,Native950Packets.interfaceEvents(face,18,-1,-1,2));}
        else{for(int child:new int[]{12,21})send(p,Native950Packets.interfaceEvents(face,child,-1,-1,1));for(int child:new int[]{13,22})send(p,Native950Packets.interfaceEvents(face,child,-1,-1,0));send(p,Native950Packets.interfaceEvents(face,32,-1,-1,2));}
        render(p,v);
    }
    static void render(Player p,View v){
        if(v.face==SELECT){Object[] args=new Object[23];args[0]=v.artefacts.length;args[1]=0;args[2]="Choose an artefact.";
            for(int i=0;i<10;i++){args[3+2*i]=i<v.artefacts.length?Native950Production.name(v.artefacts[i]):"";args[4+2*i]="";}
            send(p,Native950Packets.runClientScript(10890,args));send(p,Native950Packets.runClientScript(10893,1));return;}
        int old=Native950ArchaeologyState.progress(p).fixateArtefact;
        String body=v.clearing?"You are about to stop fixating on the artefact: "+Native950Production.name(old)
                :"You are about to fixate on the artefact: "+Native950Production.name(v.selected)
                +(old>0?"<br>You are currently fixating on the artefact: "+Native950Production.name(old):"")+"<br>"+energy(p);
        send(p,Native950Packets.runClientScript(3960,"FIXATION",body+"<br>Do you wish to continue?","OK","CANCEL","",-1,-1,0,0,1));
    }
    static String energy(Player p){int n=Native950ArchaeologyFixate.charges(p);return "You have enough energy to fixate on "+n+" more artefact"+(n==1?"":"s")+".";}
    public static boolean dialogue(Player p,Native950Actions.DialogueClickAction a){
        View v=view(p);if(v==null||a.interfaceId()!=v.face)return false;
        if(!owns(p,v)){close(p);return false;}if(!current(p,v)){close(p);return true;}
        if(a.slot()!=-1||p.getTemporaryAttributtes().containsKey(BUSY))return true;
        int row=-1;if(v.face==SELECT){for(int i=0;i<v.artefacts.length;i++)if(BUTTONS[i]==a.componentId())row=i;if(row<0)return true;}
        else if(a.componentId()!=12&&a.componentId()!=21)return true;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            if(!p.getControlerManager().processButtonClick(v.face,a.componentId(),-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v)){if(!current(p,v))close(p);return true;}
            if(v.face==SELECT){int selected=v.artefacts[row];if(selected==Native950ArchaeologyState.progress(p).fixateArtefact){close(p);message(p,"You are already fixating on that artefact.",false);return true;}
                v.selected=selected;mount(p,v,CONFIRM);return true;}
            if(a.componentId()==12){close(p);return true;}
            boolean applied=commit(p,v);if(applied){close(p);if(v.clearing)p.sendMessage("You stop fixating on the artefact.");
                else{message(p,"You fixate on the artefact: "+Native950Production.name(v.selected),true);p.sendMessage(Native950ArchaeologyFixate.charges(p)>0?energy(p):"You use the last of your energy.");}}
            else if(!current(p,v))close(p);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    static boolean validProgress(byte[] raw){return raw==null||raw.length>=26&&raw[0]==1&&(raw.length==26||raw.length==27||raw.length>=77&&raw[27]==1&&(raw[76]&255)<=5&&raw.length>=77+(raw[76]&255));}
    static byte[] patched(Player p,int artefact,boolean clearing){
        byte[] raw=Native950FeatureState.stored(p).get(80);if(!validProgress(raw))return null;
        Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(p);byte[] next;
        if(raw==null||raw.length<=27){next=Native950ArchaeologyState.encodeProgress(s);if(raw!=null&&!Arrays.equals(raw,Arrays.copyOf(next,raw.length)))return null;}
        else next=raw.clone();
        if(!clearing){if(s.fixateArtefact==artefact)return null;
            if(((s.flags&31)==31)&&s.fixateUses<3)next[21]=(byte)(s.fixateUses+1);
            else if(s.fixateCharges>0)putInt(next,64,s.fixateCharges-1);else return null;}
        putInt(next,68,clearing?-1:artefact);return next;
    }
    static void putInt(byte[] b,int i,int n){b[i]=(byte)(n>>>24);b[i+1]=(byte)(n>>>16);b[i+2]=(byte)(n>>>8);b[i+3]=(byte)n;}
    static boolean commit(Player p,View v){
        if(!current(p,v))return false;Native950FeatureState before=Native950FeatureState.stored(p);byte[] bytes=patched(p,v.selected,v.clearing);if(bytes==null)return false;
        Native950FeatureState after;try{after=before.with(80,bytes);if(!Native950FarmingPlanterPurchase.saveFits(p,after,80))return false;}catch(RuntimeException invalid){return false;}
        if(!current(p,v)||Native950FeatureState.stored(p)!=before)return false;after.commit(p);Native950ArchaeologyFixate.sync(p);return true;
    }
    static boolean handle(Player p,Native950Actions.InterfaceAction a){View v=view(p);if(v==null||a.interfaceId()!=v.face)return false;if(!owns(p,v)){close(p);return false;}
        if(!current(p,v)){close(p);return true;}if(a.option()==1&&a.slot()==-1&&a.itemId()==-1&&a.componentId()==(v.face==SELECT?18:32))close(p);return true;}
    static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v);}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(owns(p,v)){if(v.face==SELECT)send(p,Native950Packets.runClientScript(10893,0));Native950InventionScreens.closeCentral(p,v.face);}}
    static void message(Player p,String text,boolean green){p.sendMessage(green?"<col=00ff00>"+text+"</col>":text);Native950GatheringPopups.centre(p,green?"<col=00ff00>"+text+"</col>":text);}
    static void noEnergy(Player p){String text=Native950ArchaeologyBoosts.fullMaster(p)
            ?"You must be wearing the master archaeologist's outfit and have the energy to fixate on an excavation."
            :"Fixate. Unlocked by wearing the full master archaeologist's outfit or consume a Fixate charge token.";
        p.sendMessage("<col=eb2f2f>"+text+"</col>");Native950GatheringPopups.centre(p,text,true);}
    static void verify(){Native950ArchaeologyFixate.verify();Native950QuestPinFile.verify("/native950/archaeology-fixate-ui-950.properties");}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
}

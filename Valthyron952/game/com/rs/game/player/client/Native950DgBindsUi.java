package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/**
 * Native Bound Setup (116), RS3 Wiki Smuggler#Binds. The cache's own container573 scripts render
 * sixteen pool items, four six-item loadouts and two ammunition binds. Static item components
 * carry slot=-1 in native click/drag frames; all item identities are rechecked against saved custody.
 * Script689 reads container573;1092 reads default-loadout varbit2472;5872 reads task/potion vars.
 */
public final class Native950DgBindsUi {
    static final int FACE = 116, CONTAINER = 573;
    static final int[] COMPONENTS = {47,48,49,50,51,52,53,54,55,56,57,58,59,111,112,113,
            66,67,68,69,70,71,78,79,80,81,82,83,95,96,97,98,99,100,124,125,126,127,128,129,144,145};
    private static final Object KEY = new Object();
    private Native950DgBindsUi() { }
    private static final class View {
        final Channel channel; final WorldTile at; final Object run, controller;
        View(Player p) { channel=p.getRealChannel(); at=new WorldTile(p); run=Native950Dungeoneering.run(p); controller=p.getControlerManager().getControler(); }
    }
    static boolean live(Player p) { return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead()
            && !p.isLocked() && !p.closeInterfaceLocked && p.getNextWorldTile() == null && p.getRealChannel() != null && p.getRealChannel().isActive(); }
    static boolean opened(Player p) {
        Object o=p.getTemporaryAttributtes().get(KEY); if (!(o instanceof View) || !live(p)) return false;
        View v=(View)o; Native950DgPartyUi.View modal=Native950DgPartyUi.existing(p);
        return v.channel==p.getRealChannel() && v.run==Native950Dungeoneering.run(p) && v.controller==p.getControlerManager().getControler()
                && p.withinDistance(v.at,3) && modal!=null && modal.modal==FACE && Native950DgPartyUi.mounted(p,FACE,Native950DgPartyUi.CENTRAL);
    }
    static void open(Player p) {
        if (!live(p)) return;
        Native950QuestPinFile.verify("/native950/dg-bind-ui-950.properties");
        try { Native950DgRewardState.read(p); } catch (IllegalStateException bad) { p.sendMessage(bad.getMessage()); return; }
        p.getActionManager().forceStop(); p.resetWalkSteps(); p.setRouteEvent(null);
        Native950DgPartyUi.openCentral(p,FACE); p.getTemporaryAttributtes().put(KEY,new View(p));
        for (int component : new int[]{8,9,12,13,16,17,20,21,27,109,146}) events(p,component,2);
        events(p,25,Native950ActionBarEvents.DROP_TARGET);
        for (int slot=0;slot<42;slot++) {
            // Preserve authored, bounded pool drags (depth3), and destination gates; rootless drags are unnecessary here.
            int mask=slot<16||slot>=40?787456:Native950ActionBarEvents.DROP_TARGET|2;
            events(p,COMPONENTS[slot],mask);
        }
        refresh(p);
    }
    static void events(Player p,int component,int mask) { p.getRealChannel().write(Native950Packets.interfaceEvents(FACE,component,-1,-1,mask)); }
    static int slot(int component) { for(int i=0;i<COMPONENTS.length;i++)if(COMPONENTS[i]==component)return i;return -1; }
    static boolean oneHanded(int id) { Native950EquipmentTypes.Type t=Native950EquipmentTypes.resolve(id);return t!=null&&t.slot==Equipment.SLOT_WEAPON&&!t.twoHanded; }
    static boolean offHand(int id) { Native950EquipmentTypes.Type t=Native950EquipmentTypes.resolve(id);return t!=null&&t.slot==Equipment.SLOT_SHIELD; }
    /** Project legacy compact sets into the native sixth off-hand slot without changing their contents. */
    static int[] layout(Native950DgRewardState s,int set) {
        int[] out=s.sets[set].clone();boolean main=false;int off=-1;
        for(int n:out)if(n>=0)main|=oneHanded(s.pool[n]);
        if(main){
            for(int i=0;i<out.length;i++)if(out[i]>=0&&offHand(s.pool[out[i]])){off=i;break;}
            if(off>=0&&off!=5){int n=out[5];out[5]=out[off];out[off]=n;}
        }else if(out[5]>=0&&offHand(s.pool[out[5]])){
            for(int i=0;i<5;i++)if(out[i]<0){out[i]=out[5];out[5]=-1;break;}
        }
        return out;
    }
    static int[] items(Native950DgRewardState s) {
        int[] ids=new int[42];Arrays.fill(ids,-1);
        for(int i=0;i<16;i++)if(s.pool[i]>0)ids[i]=s.pool[i];
        for(int set=0;set<4;set++){int[] row=layout(s,set);for(int i=0;i<6;i++)if(row[i]>=0)ids[16+set*6+i]=s.pool[row[i]];}
        for(int i=0;i<2;i++)if(s.ammo[i]>0)ids[40+i]=s.ammo[i];return ids;
    }
    static void refresh(Player p) {
        if(!opened(p))return;
        Native950DgRewardState s=Native950DgRewardState.read(p);int[] ids=items(s),amounts=new int[42];
        for(int i=0;i<16;i++)if(ids[i]>0)amounts[i]=s.quantity[i];
        for(int set=0;set<4;set++){int[] row=layout(s,set);for(int i=0;i<6;i++)if(row[i]>=0)amounts[16+set*6+i]=s.quantity[row[i]];}
        for(int i=0;i<2;i++)if(ids[40+i]>0)amounts[40+i]=s.amount[i];
        Native950ArchaeologyUi.varbit(p,2472,s.selected);
        Native950ArchaeologyUi.varbit(p,20532,Native950DgTasks.mediumComplete(p)?1:0);
        Native950ArchaeologyUi.varbit(p,20534,Native950DgTasks.hardComplete(p)?1:0);
        Native950ArchaeologyUi.varp(p,3857,-1); // Potion binding remains an achievement-gated separate feature.
        p.getRealChannel().write(Native950Packets.inventoryFull(CONTAINER,false,ids,amounts));
        for(int i=16;i<40;i++)p.getRealChannel().write(Native950Packets.runClientScript(5768,i));
    }
    static boolean controller(Player p,int component,int option) {
        return p.getControlerManager().processButtonClick(FACE,component,-1,-1,
                option==10?PacketRepository.ACTION_BUTTON10_PACKET:PacketRepository.ACTION_BUTTON1_PACKET);
    }
    static boolean handle(Player p,Native950Actions.InterfaceAction a) {
        if(a.interfaceId()!=FACE)return false;
        if(!opened(p)||a.slot()!=-1||(a.option()!=1&&a.option()!=10)||!controller(p,a.componentId(),a.option()))return true;
        int component=a.componentId(),slot=slot(component);
        if(slot>=0){
            Native950DgRewardState s=Native950DgRewardState.read(p);int expected=items(s)[slot];
            if(expected<0||a.itemId()!=expected)return true;
            if(a.option()==10){String text=Native950ItemExamines.byId(expected);p.sendMessage(text==null?Native950Production.name(expected)+".":text);return true;}
            if(slot>=16&&slot<40){int set=(slot-16)/6,pos=(slot-16)%6;int[] row=layout(s,set);row[pos]=-1;s.sets[set]=row;
                if(Native950DgBinds.saveEditedSet(p,s,set))refresh(p);}
            return true;
        }
        if(a.itemId()!=-1||a.option()!=1)return true;
        if(component==27||component==109){Native950DgPartyUi.closeCentral(p);p.getTemporaryAttributtes().remove(KEY);return true;}
        if(component==146){p.sendMessage("Drag bound equipment from the pool into a loadout. Start with chooses your default; Use equips a loadout inside a dungeon. Drag an item to the bin to permanently unbind it.");return true;}
        if(component>=8&&component<=21){int set=(component-8)/4;
            if(component==8+4*set){Native950DgRewardState s=Native950DgRewardState.read(p);
                if(Native950DgBinds.validSet(p,s,set)){s.selected=set;s.prepare(p).commit(p);refresh(p);}else p.sendMessage("This loadout exceeds your Dungeoneering level.");}
            else if(component==9+4*set&&Native950DgBinds.switchSet(p,set))refresh(p);
        }
        return true;
    }
    /** All116-origin/destination drops are consumed, including forged or stale item claims. */
    public static boolean drag(Player p,Native950Actions.DragAction a) {
        int sourceFace=a.sourceComponentHash()>>>16,targetFace=a.targetComponentHash()>>>16;
        if(sourceFace!=FACE&&targetFace!=FACE)return false;
        if(sourceFace!=FACE||targetFace!=FACE||a.sourceSlot()!=-1||a.targetSlot()!=-1||!opened(p))return true;
        int from=slot(a.sourceComponentHash()&65535),targetComponent=a.targetComponentHash()&65535;
        if(from<0||from>=16&&from<40||!controller(p,targetComponent,1))return true;
        Native950DgRewardState s=Native950DgRewardState.read(p);int[] current=items(s);int id=current[from];
        if(id<0||a.sourceItemId()!=id)return true;
        if(targetComponent==25){if(a.targetItemId()==-1)Native950DgBinds.confirmDestroy(p,id);return true;}
        int dest=slot(targetComponent);if(dest<16||dest>=40||from>=16||from>=Native950DgBinds.capacity(p)||a.targetItemId()!=current[dest])return true;
        int set=(dest-16)/6,pos=(dest-16)%6;int[] row=layout(s,set);
        if(pos==5&&!offHand(id))return true;
        if(pos<5&&pos>=Native950DgBinds.limit(p))return true;
        for(int i=0;i<row.length;i++)if(row[i]==from)row[i]=-1;
        row[pos]=from;s.sets[set]=row;
        if(!Native950DgBinds.validSet(p,s,set)){p.sendMessage("This loadout exceeds your Dungeoneering level or lacks a one-handed weapon for the extra off-hand slot.");return true;}
        if(pos==5){boolean main=false;for(int n:row)if(n>=0)main|=oneHanded(s.pool[n]);if(!main)return true;}
        if(Native950DgBinds.saveEditedSet(p,s,set))refresh(p);
        return true;
    }
}

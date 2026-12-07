package com.rs.game.player.client;

import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;
import java.util.List;

/** Permanent Familiar tab shared by the classic tab strip and the movable modern HUD. */
public final class Native950ClassicHud {
    static final int FACE=662,HOST=126,SLOT=12;
    private static final Object KEY=new Object();
    private static final int[] BUTTONS={15,16,17,19,21,22,23,38,53,54,56,68,74,78,105,106,117};
    private Native950ClassicHud() { }

    /** Mount content without forcing its window visible or changing the saved HUD geometry. */
    public static void bootstrap(Player p){
        if(p==null||!p.isNative950()||p.getRealChannel()==null)return;
        if(com.rs.cache.Cache.STORE==null&&!NativeCacheVerification.isEnforced())return;
        GeneralRequirementMap slot=GeneralRequirementMap.getMap(ClientScriptMap.getMap(7716).getIntValue(SLOT));
        if(slot.getIntValue(3505)!=hash(1477,HOST)||slot.getIntValue(3503)!=hash(1477,124))
            throw new IllegalStateException("Changed native Familiar window binding");
        int parent=p.getInterfaceManager().getInterfaceParentId(FACE);
        if(parent!=-1&&parent!=hash(1477,HOST))return;
        if(parent==-1){send(p,Native950Packets.openSub(1477,HOST,FACE,true));p.getInterfaceManager().registerNativeOpen(FACE,1477,HOST);}
        p.getTemporaryAttributtes().remove(KEY);
        publish(p,true);
        send(p,Native950Packets.runClientScript(8411,SLOT,0));
    }
    private static boolean mounted(Player p){return p!=null&&p.isNative950()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()
        &&p.getInterfaceManager().getInterfaceParentId(FACE)==hash(1477,HOST);}
    /** Repaint only actual state changes; idle ticks emit no packets and never rebuild a frame. */
    public static void tick(Player p){if(mounted(p))publish(p,false);}

    private static void publish(Player p,boolean force){
        Native950Familiars.Profile f=Native950Familiars.active(p);
        NPC npc=Native950Familiars.activeNpc(p);
        int[] life=Native950Familiars.snapshot(p),cargo=Native950FamiliarStorage.snapshot(p);
        // The authored timer (752 -> 5555) uses minutes plus a half-minute bit, rounded up.
        int halfMinutes=(life[1]+49)/50;
        int[] values=new int[11+cargo.length];
        values[0]=f==null?-1:f.pouchId;values[1]=f==null?-1:f.npcId;
        // Native combat stores ten life points per hitpoint; client4902 performs its
        // own /10 only in Classic combat, so always publish actual modern life points.
        values[2]=npc==null?0:npc.getHitpoints()*10;values[3]=npc==null?0:npc.getMaxHitpoints()*10;
        values[4]=halfMinutes;values[5]=Native950Familiars.specialPoints(p);
        values[6]=Native950FamiliarScrollStore.scroll(p);values[7]=Native950FamiliarScrollStore.stored(p);
        values[8]=Native950FamiliarScrollStore.autofireSeconds(p);values[9]=f==null?0:f.storage;
        values[10]=npc==null?0:1;System.arraycopy(cargo,0,values,11,cargo.length);
        Object before=p.getTemporaryAttributtes().get(KEY);
        if(!force&&before instanceof int[]&&Arrays.equals((int[])before,values))return;
        int[] previous=before instanceof int[]?(int[])before:null;
        boolean identity=force||previous==null||previous[0]!=values[0]||previous[10]!=values[10];
        p.getTemporaryAttributtes().put(KEY,values);
        int scroll=f==null?-1:ClientScriptMap.getMap(1283).getIntValue(f.pouchId);
        boolean initial=force||previous==null;
        var(p,1831,values[0],initial);var(p,1784,values[1],initial);var(p,1787,values[5],initial);var(p,4824,scroll,initial);
        bit(p,6055,halfMinutes/2,initial);bit(p,6054,halfMinutes%2,initial);
        bit(p,19034,Math.max(0,Math.min(65535,values[2])),initial);bit(p,27403,Math.max(0,Math.min(65535,values[3])),initial);
        bit(p,25412,values[7],initial);
        int cost=scroll>0?Native950FamiliarSpecials.cost(scroll):-1;bit(p,6051,Math.max(0,cost),initial);
        int capacity=values[9];
        int[] ids=new int[Native950FamiliarStorage.MAX_SLOTS],amounts=new int[ids.length];Arrays.fill(ids,-1);
        List<Item> items=Native950FamiliarStorage.contents(p);
        for(int i=0;i<items.size()&&i<ids.length;i++){ids[i]=items.get(i).getId();amounts[i]=items.get(i).getAmount();}
        if(force||previous==null||!Arrays.equals(Arrays.copyOfRange(previous,12,previous.length),Arrays.copyOfRange(values,12,values.length)))
            send(p,Native950Packets.inventoryFull(530,false,ids,amounts));
        if(identity){
            bit(p,28629,0,true); // Reset the client-predicted BoB view when the companion changes/disappears.
            // Only the familiar branch is in use: pet hunger/growth and ancient pet ability controls stay hidden.
            hide(p,87,true);hide(p,45,f==null||capacity==0);hide(p,52,f==null);hide(p,53,f==null);hide(p,54,f==null);
            hide(p,55,f==null);hide(p,56,f==null);hide(p,64,f==null);
            hide(p,1,true);hide(p,43,false);
            for(int component:BUTTONS){int mask=f==null?0:(component==22||component==56||component==78?6:2);
                send(p,Native950Packets.interfaceEvents(FACE,component,-1,-1,mask));}
            send(p,Native950Packets.interfaceEvents(FACE,5,0,Native950FamiliarStorage.MAX_SLOTS-1,0));
            if(capacity>0)send(p,Native950Packets.interfaceEvents(FACE,5,0,capacity-1,2));
            if(f!=null){
                send(p,Native950Packets.runClientScript(751));
                send(p,Native950Packets.runClientScript(752));
                send(p,Native950Packets.runClientScript(769));
            }
            text(p,58,f==null?"No familiar summoned":f.name+(npc==null?" (suspended)":""));
            // The default cache contains example counters. Publish empty text even with no companion.
            if(f==null){text(p,10,"---");text(p,115,"---");text(p,82,"0");text(p,84,"0");text(p,122,"0");}
        }
        // Later updates use662's authored varp/inventory hooks, without rebuilding cargo for every hit.
    }

    public static boolean handle(Player p,InterfaceAction a){
        if(a.interfaceId()!=FACE||!mounted(p))return false;
        if(!Native950Familiars.ready(p))return true;
        Native950Familiars.Profile f=Native950Familiars.active(p);NPC npc=Native950Familiars.activeNpc(p);
        if(f==null||!Native950Familiars.controls(p,npc))return true;
        if(a.componentId()==5){
            // Withdraw is bound to the exact current cargo slot/item, not an arbitrary inventory id.
            if(a.option()!=1||a.slot()<0||a.slot()>=f.storage)return true;
            List<Item> bag=Native950FamiliarStorage.live(p);
            if(a.slot()>=bag.size()||bag.get(a.slot()).getId()!=a.itemId())return true;
            Item held=bag.get(a.slot());
            if(Native950Skilling.giveItems(p,new Item[]{new Item(held.getId(),held.getAmount())}))bag.remove(a.slot());
            else p.sendMessage("There is not enough space in your backpack.");
            publish(p,false);return true;
        }
        if(a.itemId()!=-1||a.slot()!=-1||a.option()<1||a.option()>2)return true;
        int component=a.componentId();
        if(a.option()!=1&&component!=22&&component!=56&&component!=78)return true;
        switch(component){
        case 17:case 53:p.sendMessage(Native950Familiars.renew(p,npc));break;
        case 21:case 54:p.sendMessage(Native950Familiars.recall(p,npc));break;
        case 22:case 56:Native950Familiars.dismiss(p,npc);break;
        case 38:case 117:p.sendMessage(Native950FamiliarScrollStore.cast(p,npc));break;
        case 19:case 74:Native950FamiliarScrollStore.askAutofire(p);break;
        case 78:
            if(a.option()==2)p.sendMessage(Native950FamiliarScrollStore.takeAll(p));
            else {int scroll=ClientScriptMap.getMap(1283).getIntValue(f.pouchId);p.sendMessage(Native950FamiliarScrollStore.store(p,npc,scroll));}
            break;
        case 15:case 105:{int n=Native950FamiliarStorage.storeBackpack(p);p.sendMessage(n>0?"You give your familiar "+n+" item stacks.":"Your familiar cannot take any more of those items.");break;}
        case 16:case 106:{int n=Native950FamiliarStorage.withdrawAll(p);p.sendMessage(n>0?"You take "+n+" item stacks from your familiar.":"There are no items you can take into your backpack.");break;}
        case 23:case 68:p.sendMessage("Summoning settings are under Settings > Gameplay > Skills > Summoning.");break;
        default:return true;
        }
        publish(p,false);return true;
    }
    private static int hash(int face,int component){return face<<16|component;}
    private static void send(Player p,Native950Packets.Packet packet){p.getRealChannel().write(packet);}
    // These are paired950 IDs. Legacy sendConfig's binding facade may reject or translate them.
    private static void var(Player p,int id,int value,boolean force){
        if(force||p.getVarsManager().getValue(id)!=value){p.getVarsManager().setVar(id,value);send(p,Native950Packets.varp(id,value));}
    }
    private static void bit(Player p,int id,int value,boolean force){
        if(force||p.getVarsManager().getBitValue(id)!=value){p.getVarsManager().setVarBit(id,value);send(p,Native950Packets.varbitLarge(id,value));}
    }
    private static void hide(Player p,int component,boolean hidden){send(p,Native950Packets.hideInterface(FACE,component,hidden));}
    private static void text(Player p,int component,String text){send(p,Native950Packets.interfaceText(FACE,component,text));}
}

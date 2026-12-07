package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** Retail1711 Check invention, populated by CS12199(container,slot,drain-per-tick,display-mode).
 * The client owns Switch and Item level effects, including all native perk descriptions and icons. */
public final class Native950InventionCheckUi {
    public static final int IFACE=1711;
    private static final Object KEY=new Object(),BUSY=new Object();
    private Native950InventionCheckUi() { }
    private static final class View {
        final int container,slot,id;final Item item;final WorldTile tile;final Object controller;
        final Native950InventionScreens.Central central;
        int charges,drain,combined;int[] metadata;
        View(Player p,int container,int slot,Item item){this.container=container;this.slot=slot;this.item=item;id=item.getId();
            tile=new WorldTile(p);controller=p.getControlerManager().getControler();central=Native950InventionScreens.central(p);}
    }
    private static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    private static Item item(Player p,int container,int slot){
        if(container==93&&slot>=0&&slot<28)return p.getInventory().getItem(slot);
        if(container==94&&slot>=0&&slot<p.getEquipment().getItems().getSize())return p.getEquipment().getItem(slot);
        return null;
    }
    private static boolean ready(Player p){return Native950InventionScreens.live(p)&&!p.isLocked()&&!p.closeInterfaceLocked
            &&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null;}
    private static boolean valid(Player p,View v){return v!=null&&ready(p)&&v.central==Native950InventionScreens.central(p)
            &&Native950InventionScreens.isOpen(p,IFACE)&&v.tile.matches(p)&&v.controller==p.getControlerManager().getControler()
            &&item(p,v.container,v.slot)==v.item&&v.item.getId()==v.id&&v.item.getAmount()==1
            &&inspectable(v.item)
            &&Native950ChargePack.Balance.decode(Native950FeatureState.stored(p).get(Native950ChargePack.TAG)).valid;}
    public static boolean isOpen(Player p){return valid(p,view(p));}
    public static boolean worn(Player p,int slot,int id,String option){
        if(!"Check".equalsIgnoreCase(option)||!Native950InventionItemVariables.supports(id))return false;
        open(p,94,slot,id);return true;
    }
    public static boolean open(Player p,int container,int slot,int id){
        if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY)||!Native950InventionScreens.centralFree(p))return false;
        Item selected=item(p,container,slot);
        if(selected==null||selected.getId()!=id||!inspectable(selected))return false;
        if(!Native950ChargePack.universal(selected)&&!Native950InternalArmour.valid(selected)){p.sendMessage("That augmented item's internal charge policy is not available yet.");return false;}
        if(!Native950ChargePack.Balance.decode(Native950FeatureState.stored(p).get(Native950ChargePack.TAG)).valid)return false;
        Native950InventionItemVariables.verify();WorldTile tile=new WorldTile(p);Object controller=p.getControlerManager().getControler();
        Object channel=p.getRealChannel();Native950ItemState before=Native950ItemState.capture(selected);
        Native950InventionScreens.Central prior=Native950InventionScreens.central(p);
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{p.stopAll();p.setRouteEvent(null);p.resetWalkSteps();
        if(!ready(p)||p.getRealChannel()!=channel||!tile.matches(p)||controller!=p.getControlerManager().getControler()
                ||item(p,container,slot)!=selected||selected.getId()!=id||!before.equals(Native950ItemState.capture(selected))
                ||!Native950InventionScreens.centralFree(p)||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()
                ||Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=prior)return false;
        Native950InventionScreens.openCentral(p,IFACE,462,334);
        View v=new View(p,container,slot,selected);p.getTemporaryAttributtes().put(KEY,v);
        publish(p,v);Native950InventionTutorial.checked(p,id);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    private static boolean inspectable(Item item){int size=Native950InventionItemVariables.of(item).length;return Native950ChargePack.universal(item)&&size==8||Native950InternalArmour.valid(item)&&size==10;}
    static int selectedDrain(Player p,Item item){if(Native950InternalArmour.valid(item))return 0;return (int)Math.round(Native950ChargePack.rate(p,item)*1800.0);}
    static int combinedDrain(Player p){double rate=0;
        for(Item worn:p.getEquipment().getItems().getItems())if(Native950ChargePack.universal(worn)&&Native950InventionItems.kind(worn.getId())!=3)rate+=Native950ChargePack.rate(p,worn);
        return (int)Math.min(Integer.MAX_VALUE,Math.round(rate*1800.0));
    }
    private static int charges(Player p){return (int)Math.round(Native950ChargePack.charges(p)*3000.0);}
    private static void publish(Player p,View v){
        Native950InventionClientVars.sync(p);
        Native950Containers containers=Native950Skilling.containers(p);
        Native950Containers.Snapshot snapshot=v.container==93?containers.inventorySnapshot():containers.equipmentSnapshot();
        Native950InventionScreens.send(p,Native950Packets.inventoryFull(v.container,false,snapshot.ids,snapshot.amounts,snapshot.itemVariables()));
        v.charges=charges(p);v.drain=selectedDrain(p,v.item);v.combined=combinedDrain(p);v.metadata=Native950InventionItemVariables.of(v.item);
        Native950InventionScreens.send(p,Native950Packets.varp(5984,v.charges));
        Native950InventionScreens.send(p,Native950Packets.varp(5991,v.combined));
        Native950InventionScreens.send(p,Native950Packets.runClientScript(12199,v.container,v.slot,v.drain,-1));
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=IFACE)return false;View v=view(p);if(v==null)return false;
        if(!valid(p,v)){close(p);return true;}
        if(a.componentId()==76&&a.option()==1&&a.slot()==-1&&a.itemId()==-1)close(p);
        return true; // Switch59 and level-information13/73 execute authored local listeners.
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;
        if(!valid(p,v)){close(p);return;}
        // A changing inspected item/loadout retires this read-only snapshot. Rechecking republishes the exact state;
        // rerunning12199 each tick would reset the user's locally selected Switch/level-information view.
        if(v.charges!=charges(p)||v.drain!=selectedDrain(p,v.item)||v.combined!=combinedDrain(p)
                ||!Arrays.equals(v.metadata,Native950InventionItemVariables.of(v.item)))close(p);
    }
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);
        if(v.central==Native950InventionScreens.central(p))Native950InventionScreens.closeCentral(p,IFACE);
    }
}

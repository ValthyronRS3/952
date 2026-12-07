package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/** Original478 Imp Release Negotiation Form. CS701 builds all28 container93 actors and listens for inventory changes. */
public final class Native950HunterImpBoxUi {
    static final int FACE=478;private static final Object KEY=new Object(),BUSY=new Object();
    private Native950HunterImpBoxUi() { }
    private static final class View {
        final int slot;final WorldTile origin;final Object controller;final Native950InventionScreens.Central central;
        Item box;int id;
        View(Player p,int slot,Item box){this.slot=slot;this.box=box;id=box.getId();origin=new WorldTile(p);controller=p.getControlerManager().getControler();central=Native950InventionScreens.central(p);}
    }
    private static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    private static boolean owns(Player p,View v){return v!=null&&v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,FACE);}
    private static boolean valid(Player p,View v){return owns(p,v)&&Native950HunterImpBox.ready(p)&&v.origin.matches(p)&&v.controller==p.getControlerManager().getControler()
            &&p.getInventory().getItem(v.slot)==v.box&&v.box.getId()==v.id&&v.box.getAmount()==1&&Native950QuestExchange.ordinary(v.box)&&Native950HunterImpBox.isBox(v.id);}
    public static boolean isOpen(Player p){return valid(p,view(p));}
    public static boolean open(Player p,int slot,int id){
        if(!Native950HunterImpBox.ready(p)||p.closeInterfaceLocked||p.getTemporaryAttributtes().containsKey(BUSY)||!Native950InventionScreens.centralFree(p)||slot<0||slot>=28)return false;
        Item box=p.getInventory().getItem(slot);if(box==null||box.getId()!=id||!Native950HunterImpBox.isBox(id)||!Native950QuestExchange.ordinary(box))return false;
        verify();WorldTile tile=new WorldTile(p);Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();Native950InventionScreens.Central prior=Native950InventionScreens.central(p);
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{p.stopAll();p.setRouteEvent(null);p.resetWalkSteps();
            if(!Native950HunterImpBox.ready(p)||!tile.matches(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()
                    ||p.getInventory().getItem(slot)!=box||box.getId()!=id||box.getAmount()!=1||!Native950QuestExchange.ordinary(box)
                    ||!Native950InventionScreens.centralFree(p)||Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=prior
                    ||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue())return false;
            Native950InventionScreens.openCentral(p,FACE,350,250);View v=new View(p,slot,box);p.getTemporaryAttributtes().put(KEY,v);
            send(p,Native950Packets.interfaceEvents(FACE,1,0,27,6));send(p,Native950Packets.interfaceEvents(FACE,6,-1,-1,2));publish(p,v);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    private static void publish(Player p,View v){
        Native950Containers.Snapshot inv=Native950Skilling.containers(p).inventorySnapshot();send(p,Native950Packets.inventoryFull(93,false,inv.ids,inv.amounts,inv.itemVariables()));
        send(p,Native950Packets.interfaceText(FACE,0,"Select an item or stack of items to deposit. <br>You can deposit up to "+(v.id==Native950HunterImpBox.FULL?"2 items or stacks.":"1 item or stack.")));
        send(p,Native950Packets.runClientScript(701));
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=FACE)return false;View v=view(p);if(v==null)return false;
        if(!owns(p,v)){close(p);return false;}if(!valid(p,v)){close(p);return true;}
        if(a.componentId()==6&&a.option()==1&&a.itemId()==-1&&a.slot()==-1){close(p);return true;}
        if(a.componentId()!=1||a.slot()<0||a.slot()>=28)return true;
        Item target=p.getInventory().getItem(a.slot());if(target==null||target.getId()!=a.itemId())return true;
        if(a.option()==2){p.sendMessage(Native950CacheItems.definition(target.getId()).getExamine());return true;}
        if(a.option()!=1||a.slot()==v.slot)return true;
        if(Native950HunterImpBox.transfer(p,v.slot,a.slot(),a.itemId(),()->valid(p,v))){
            Item next=p.getInventory().getItem(v.slot);
            if(owns(p,v)&&next!=null&&Native950HunterImpBox.isBox(next.getId())){v.box=next;v.id=next.getId();publish(p,v);}else close(p);
        }
        return true;
    }
    public static void tick(Player p){View v=view(p);if(v!=null&&!valid(p,v))close(p);}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(owns(p,v))Native950InventionScreens.closeCentral(p,FACE);}
    static void verify(){Native950QuestPinFile.verify("/native950/hunter-imp-box-ui-950.properties");}
    private static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
}

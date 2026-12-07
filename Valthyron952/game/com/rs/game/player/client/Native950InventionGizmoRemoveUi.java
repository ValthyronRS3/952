package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/** Wiki Transcript:Gizmo dissolver: original1714 selection followed by standalone848 confirmation. */
public final class Native950InventionGizmoRemoveUi {
    static final int SELECT=1714, CONFIRM=848;
    private static final Object KEY=new Object(), BUSY=new Object();
    private Native950InventionGizmoRemoveUi(){}
    static final class View {
        final int deviceSlot,targetSlot,deviceAmount,targetId; final Item device,target; final Native950ItemState deviceState,targetState;
        final WorldTile at; final Object controller; final Native950Containers containers; final Object channel;
        Native950InventionScreens.Central central; int index=-1,settle=2;
        View(Player p,int ds,int ts){deviceSlot=ds;targetSlot=ts;device=p.getInventory().getItem(ds);target=p.getInventory().getItem(ts);
            deviceAmount=device.getAmount();targetId=target.getId();deviceState=Native950ItemState.capture(device);targetState=Native950ItemState.capture(target);
            at=new WorldTile(p);controller=p.getControlerManager().getControler();containers=Native950Skilling.containers(p);channel=p.getRealChannel();}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean ready(Player p){return Native950InventionItems.ready(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()
        &&p.getNextWorldTile()==null&&!p.getDialogueManager().hasDialogue()&&p.getActionManager().getAction()==null&&Native950Invention.requirement(p)==null;}
    static boolean source(Player p,View v){return v!=null&&ready(p)&&v.channel==p.getRealChannel()&&v.at.matches(p)&&v.controller==p.getControlerManager().getControler()
        &&Native950Skilling.containers(p)==v.containers&&v.containers!=null&&v.containers.ownsInventory(p)
        &&p.getInventory().getItem(v.deviceSlot)==v.device&&p.getInventory().getItem(v.targetSlot)==v.target
        &&v.device.getId()==Native950InventionAugmented.GIZMO_DISSOLVER&&v.device.getAmount()==v.deviceAmount&&Native950ItemState.supported(v.device)&&v.target.getId()==v.targetId&&Native950InventionAugmented.augmented(v.target)
        &&v.deviceState.equals(Native950ItemState.capture(v.device))&&v.targetState.equals(Native950ItemState.capture(v.target));}
    static boolean owns(Player p,View v){return v!=null&&v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,v.index<0?SELECT:CONFIRM);}
    static boolean current(Player p,View v){return view(p)==v&&owns(p,v)&&source(p,v);}
    static boolean open(Player p,int deviceSlot,int targetSlot){
        if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY)||deviceSlot<0||deviceSlot>=28||targetSlot<0||targetSlot>=28||deviceSlot==targetSlot
            ||!Native950InventionScreens.centralFree(p))return false;
        Item d=p.getInventory().getItem(deviceSlot),t=p.getInventory().getItem(targetSlot);
        if(d==null||d.getId()!=Native950InventionAugmented.GIZMO_DISSOLVER||d.getAmount()<1||!Native950ItemState.supported(d)||!Native950InventionAugmented.augmented(t))return false;
        Gizmo[] gs=t.getInventionData().getGizmos();if(gs==null||gs.length!=2)return false;
        int count=0,only=-1;for(int i=0;i<gs.length;i++)if(gs[i]!=null){count++;only=i;}
        if(count==0){p.sendMessage("That item has no gizmos to dissolve.");return false;}
        verify();View v=new View(p,deviceSlot,targetSlot);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{p.stopAll();if(!source(p,v)||!Native950InventionScreens.centralFree(p))return false;
            p.resetWalkSteps();p.setRouteEvent(null);mount(p,v,count==1?only:-1);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    static void mount(Player p,View v,int index){
        close(p);v.index=index;v.settle=2;Native950InventionScreens.openCentral(p,index<0?SELECT:CONFIRM,index<0?361:480,index<0?228:260);
        v.central=Native950InventionScreens.central(p);p.getTemporaryAttributtes().put(KEY,v);
        if(index<0){for(int c:new int[]{21,22})send(p,Native950Packets.interfaceEvents(SELECT,c,-1,-1,1));send(p,Native950Packets.interfaceEvents(SELECT,18,-1,-1,2));}
        else{for(int c:new int[]{12,21})send(p,Native950Packets.interfaceEvents(CONFIRM,c,-1,-1,1));for(int c:new int[]{13,22})send(p,Native950Packets.interfaceEvents(CONFIRM,c,-1,-1,0));send(p,Native950Packets.interfaceEvents(CONFIRM,32,-1,-1,2));}
        render(p,v);
    }
    static String body(Gizmo g){return "You are about to dissolve a gizmo from this item with the following perks: "+Native950InventionAugmented.describe(g)+".<br><br>This cannot be undone, and you will destroy the gizmo entirely.<br><br>Do yo wish to continue?";}
    static void render(Player p,View v){
        if(v.index>=0){send(p,Native950Packets.runClientScript(3960,"Dissolve gizmo",body(v.target.getInventionData().getGizmos()[v.index]),"OK","Cancel","",-1,-1,0,0,1));return;}
        send(p,Native950Packets.interfaceText(SELECT,14,Native950Production.name(v.target.getId())));
        send(p,Native950Packets.runClientScript(10836,SELECT<<16|15,v.target.getId()));
        Gizmo[] gs=v.target.getInventionData().getGizmos();for(int i=0;i<2;i++){
            int offset=i*23;Perk[] ps=gs[i].getPerks();
            Perk first=ps.length>0?ps[0]:null;Native950InventionPerkData.PerkDef fd=first==null?null:Native950InventionPerkData.perk(first.getId());
            for(int j=0;j<2;j++){
                Perk perk=j<ps.length?ps[j]:null;Native950InventionPerkData.PerkDef def=perk==null?null:Native950InventionPerkData.perk(perk.getId());
                boolean secondHalf=j==1&&fd!=null&&fd.twoSlot;if(secondHalf){perk=first;def=fd;}
                int icon=def==null?-1:Native950InventionPerkData.decode(def.dbRow).integer(secondHalf?3:2,-1);
                String name=def==null?"":def.name+(def.ranks.size()>1?" "+perk.getRank():"");
                send(p,Native950Packets.runClientScript(1093,SELECT<<16|offset+3+j,icon));
                send(p,Native950Packets.hideInterface(SELECT,offset+5+j,true));
                send(p,Native950Packets.interfaceText(SELECT,offset+7+j,name));
            }
        }
    }
    public static boolean dialogue(Player p,Native950Actions.DialogueClickAction a){
        View v=view(p);if(v==null||a.interfaceId()!=SELECT&&a.interfaceId()!=CONFIRM)return false;
        if(!owns(p,v)){close(p);return false;}if(!current(p,v)){close(p);return true;}
        if(a.slot()!=-1||a.interfaceId()!=(v.index<0?SELECT:CONFIRM))return true;
        if(v.index<0){if(a.componentId()!=21&&a.componentId()!=22)return true;mount(p,v,a.componentId()-21);return true;}
        if(a.componentId()!=12&&a.componentId()!=21)return true;
        if(a.componentId()==12){close(p);return true;}
        if(p.getTemporaryAttributtes().containsKey(BUSY))return true;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{Native950InventionAugmented.dissolveGizmo(p,v.deviceSlot,v.targetSlot,v.target.getId(),v.index,()->current(p,v));}
        finally{close(p);p.getTemporaryAttributtes().remove(BUSY);}return true;
    }
    static boolean handle(Player p,Native950Actions.InterfaceAction a){View v=view(p);if(v==null||a.interfaceId()!=SELECT&&a.interfaceId()!=CONFIRM)return false;
        if(!owns(p,v)){close(p);return false;}if(!current(p,v)){close(p);return true;}
        if(a.interfaceId()==(v.index<0?SELECT:CONFIRM)&&a.componentId()==(v.index<0?18:32)&&a.slot()==-1&&a.itemId()==-1&&a.option()==1)close(p);return true;}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(owns(p,v))Native950InventionScreens.closeCentral(p,v.index<0?SELECT:CONFIRM);}
    static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v);}
    static void verify(){Native950QuestPinFile.verify("/native950/invention-gizmo-remove-ui-950.properties");}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
}

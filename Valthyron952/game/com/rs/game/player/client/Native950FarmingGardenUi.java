package com.rs.game.player.client;

import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/** Sydekix's actual reward-shop shell, tabs, item cards, details and confirmation (950 enum175). */
public final class Native950FarmingGardenUi {
    public static final int FACE=1594,SHOP=46616;
    static final int[][] ROWS={{46617,46618,46619,46620,46621,53067,46622,46623,51609,46625,46627,46626,53226,53227,53228,53229},{46634,46628,46629,46630,46631,46632,46633}};
    static final int[][] LOGICAL={{0,1,2,3,4,5,6,7,8,9,17,18,19,20,21,22},{16,10,11,12,13,14,15}};
    private static final Object KEY=new Object();
    private Native950FarmingGardenUi(){}
    static final class View {
        final NPC npc;final Channel owner;final Object controller;final WorldTile origin;final long opened=System.nanoTime();
        int settle=3,tab,selected=-1,pending=-1,quantity,shownOwned,shownLevel;boolean busy;byte[] shownState;
        View(Player p,NPC npc){this.npc=npc;owner=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&Native950FarmingGarden.ready(p,v.npc)&&v.npc.getId()==Native950FarmingGarden.SYDEKIX
        &&p.getRealChannel()==v.owner&&v.controller==p.getControlerManager().getControler()&&v.origin.matches(p)&&!p.isLocked()&&!p.closeInterfaceLocked
        &&Native950InventionScreens.isOpen(p,FACE)&&p.getVarsManager().getValue(5148)==SHOP;}
    static int owned(Player p){Native950FarmingGarden.State s=Native950FarmingGarden.state(p);int bits=s==null?0:Native950FarmingGardenOutfit.owned(p,s.outfit);for(int i=0;i<4;i++)if(Native950FarmingGarden.planOwned(p,63180+i))bits|=1<<(i+6);return bits;}
    static boolean unchanged(Player p,View v){return current(p,v)&&v.shownOwned==owned(p)&&v.shownLevel==p.getSkills().getLevelForXp(Skills.FARMING)&&Arrays.equals(v.shownState,Native950FeatureState.stored(p).get(Native950FarmingGarden.TAG));}
    public static void open(Player p,NPC npc){
        Native950FarmingGarden.State s=Native950FarmingGarden.state(p);
        if(s==null||!s.joined||!Native950FarmingGarden.ready(p,npc)||npc.getId()!=Native950FarmingGarden.SYDEKIX)return;
        verify();Native950SafecrackingShop.close(p);Native950HunterMarkShop.close(p);p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950ArchaeologyUi.varp(p,5148,SHOP);Native950ArchaeologyUi.varp(p,5149,s.favour);
        bit(p,27175,1);bit(p,27176,0);Native950InventionScreens.openCentral(p,FACE,640,550);
        View v=new View(p,npc);p.getTemporaryAttributtes().put(KEY,v);
        for(int component:new int[]{0,1,49,58,64,99,118})events(p,component,-1,-1,component==118?30:2);
        for(int tab=0;tab<2;tab++){events(p,buyComponent(tab),0,ROWS[tab].length-1,30);events(p,infoComponent(tab),0,ROWS[tab].length-1,2);}
        cards(p,v);refresh(p,v);
    }
    static int background(int tab){return tab==0?21:18;}
    static int buyComponent(int tab){return tab==0?22:19;}
    static int infoComponent(int tab){return tab==0?23:20;}
    static void cards(Player p,View v){
        for(int tab=0;tab<2;tab++){
            for(int component:new int[]{background(tab),buyComponent(tab),infoComponent(tab)})send(p,Native950Packets.runClientScript(11,FACE<<16|component));
            for(int i=0;i<ROWS[tab].length;i++)send(p,Native950Packets.runClientScript(3412,SHOP,ROWS[tab][i],FACE<<16|background(tab),FACE<<16|buyComponent(tab),FACE<<16|infoComponent(tab),4,i));
        }
        send(p,Native950Packets.runClientScript(11093,v.tab+1));
    }
    static int status(Player p,int row){
        Native950FarmingGarden.State s=Native950FarmingGarden.state(p);if(s==null||!s.joined)return 2;
        if(row<4&&s.power>row||row>=4&&row<10&&(s.upgrades&(1<<(row-4)))!=0||row==17&&Native950FarmingGardenOutfit.owned(p,s.outfit)==63||row==18&&s.honorary||row>=19&&Native950FarmingGarden.planOwned(p,63180+row-19))return 1;
        if(row<4&&(s.power<row||p.getSkills().getLevelForXp(Skills.FARMING)<Native950FarmingGarden.POWER_LEVEL[row]))return 2;
        return s.favour<Native950FarmingGarden.cost(row)?3:0;
    }
    static void refresh(Player p,View v){
        Native950FarmingGarden.State s=Native950FarmingGarden.state(p);if(s==null)return;
        v.shownState=Native950FeatureState.stored(p).get(Native950FarmingGarden.TAG);v.shownOwned=owned(p);v.shownLevel=p.getSkills().getLevelForXp(Skills.FARMING);
        Native950ArchaeologyUi.varp(p,5149,s.favour);send(p,Native950Packets.interfaceText(FACE,30,"Crux Eqal Favour: "+s.favour));send(p,Native950Packets.interfaceText(FACE,31,""));
        for(int tab=0;tab<2;tab++)for(int i=0;i<ROWS[tab].length;i++){int row=LOGICAL[tab][i];send(p,Native950Packets.runClientScript(19889,SHOP,i,ROWS[tab][i],FACE<<16|background(tab),FACE<<16|buyComponent(tab),status(p,row),-1,Native950FarmingGarden.cost(row),0,0));}
        if(v.selected>=0){int row=LOGICAL[v.tab][v.selected];send(p,Native950Packets.runClientScript(19889,SHOP,-1,ROWS[v.tab][v.selected],-1,-1,status(p,row),-1,0,0,1));}
    }
    static void clearPending(Player p,View v){v.pending=-1;v.quantity=0;send(p,Native950Packets.hideInterface(FACE,34,true));bit(p,27176,0);}
    static void request(Player p,View v,int index,int option){
        if(index<0||index>=ROWS[v.tab].length||option<1||option>4||v.busy||!unchanged(p,v))return;
        int row=LOGICAL[v.tab][index],struct=ROWS[v.tab][index];if(status(p,row)!=0){String why=Native950FarmingGarden.refused(p,Native950FarmingGarden.state(p),row);if(why!=null)p.sendMessage(why);return;}
        int count=RS3GeneralRequirementMap.getMap(struct).getIntValue(4853+option);
        if(count<1||count>25||(long)count*Native950FarmingGarden.cost(row)>Native950FarmingGarden.favour(p))return;
        v.pending=index;v.quantity=count;send(p,Native950Packets.runClientScript(11092,SHOP,struct,count,count*Native950FarmingGarden.cost(row),0));send(p,Native950Packets.hideInterface(FACE,34,false));
    }
    static boolean purchase(Player p,View v){
        if(v==null||v.busy||v.pending<0||!unchanged(p,v))return false;
        int index=v.pending,row=LOGICAL[v.tab][index],count=v.quantity;if(status(p,row)!=0)return false;v.busy=true;
        try{if(!Native950FarmingGarden.buy(p,v.npc,row,count,()->unchanged(p,v)))return false;clearPending(p,v);refresh(p,v);return true;}finally{v.busy=false;}
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=FACE||view(p)==null)return false;if(p.getVarsManager().getValue(5148)!=SHOP){close(p);return false;}View v=view(p);if(!current(p,v)){close(p);return true;}
        if(v.busy||a.itemId()!=-1)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
        int component=a.componentId(),option=a.option(),slot=a.slot();if(component==64&&option==1&&slot==-1){close(p);return true;}
        if(!unchanged(p,v)){clearPending(p,v);refresh(p,v);return true;}
        if((component==0||component==1)&&option==1&&slot==-1){clearPending(p,v);v.tab=component;v.selected=-1;send(p,Native950Packets.hideInterface(FACE,33,true));bit(p,27175,v.tab+1);send(p,Native950Packets.runClientScript(11093,v.tab+1));return true;}
        if(component==49&&option==1&&slot==-1){clearPending(p,v);return true;}
        if(component==58&&option==1&&slot==-1){purchase(p,v);return true;}
        if(component==99&&option==1&&slot==-1){send(p,Native950Packets.hideInterface(FACE,33,true));v.selected=-1;return true;}
        if(component==infoComponent(v.tab)&&slot>=0&&slot<ROWS[v.tab].length&&option==1){v.selected=slot;send(p,Native950Packets.runClientScript(1365,ROWS[v.tab][slot]));refresh(p,v);return true;}
        if(component==buyComponent(v.tab)&&slot>=0&&slot<ROWS[v.tab].length){request(p,v,slot,option);return true;}
        if(component==118&&slot==-1&&v.selected>=0){request(p,v,v.selected,option);return true;}return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}
        if(v.settle>0&&--v.settle==0){cards(p,v);refresh(p,v);}else if(!v.busy&&!unchanged(p,v)){clearPending(p,v);refresh(p,v);}
    }
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(p.getVarsManager().getValue(5148)==SHOP){Native950InventionScreens.closeCentral(p,FACE);}}
    static void bit(Player p,int id,int value){p.getVarsManager().setVarBit(id,value);send(p,Native950Packets.varbitSmall(id,value));}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    static void events(Player p,int component,int low,int high,int mask){send(p,Native950Packets.interfaceEvents(FACE,component,low,high,mask));}
    public static void verify(){Native950QuestPinFile.verify("/native950/farming-garden-ui-950.properties");}
}

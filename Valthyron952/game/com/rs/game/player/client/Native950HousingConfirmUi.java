package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.Arrays;

/** Transcript:Build mode CONFIRM windows, using original standalone848/CS3960.
 * The original checkbox switches pause actors21/12 to22/13; no custom widget or checkbox packet is needed. */
public final class Native950HousingConfirmUi {
    static final int FACE=848;
    static final String BUILD="You will not be refunded any coins you spend to build this room. Do you wish to continue?";
    static final String REMOVE="To remove this room, any furniture inside it will be moved to your furniture storage. You will not be refunded any coins you spent to build the room. Do you wish to continue?";
    static final String DISPLACE="To make space for this room, some of your furniture needs to be moved to your furniture storage. Do you wish to continue?";
    static final String CHECKBOX="Don't ask me again for ten minutes.";
    private static final Object KEY=new Object(),SUPPRESSED=new Object();
    static LongSupplier clock=System::currentTimeMillis;
    private Native950HousingConfirmUi(){}
    static final class View {
        final Player player; final boolean checkbox; final String body; final BooleanSupplier guard; final Runnable yes;
        final byte[] state; final WorldTile at; final Object controller;
        final Native950InventionScreens.Central central; final long opened=System.nanoTime();
        int settle=2;
        View(Player p,boolean check,String body,BooleanSupplier guard,Runnable yes){player=p;checkbox=check;this.body=body;this.guard=guard;this.yes=yes;state=Native950FeatureState.stored(p).get(Native950HousingState.TAG);at=new WorldTile(p);controller=p.getControlerManager().getControler();central=Native950InventionScreens.central(p);}
    }
    static View view(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof View?(View)value:null;}
    static boolean owns(Player p,View v){return v!=null&&Native950InventionScreens.central(p)==v.central&&Native950InventionScreens.isOpen(p,FACE);}
    static boolean current(Player p,View v){return view(p)==v&&owns(p,v)&&Native950InventionScreens.live(p)&&!p.isLocked()&&Native950Housing.building(p)&&Arrays.equals(Native950FeatureState.stored(p).get(Native950HousingState.TAG),v.state)&&v.at.matches(p)&&v.controller==p.getControlerManager().getControler()&&v.guard.getAsBoolean();}
    static boolean suppressed(Player p){Object end=p.getTemporaryAttributtes().get(SUPPRESSED);if(!(end instanceof Long))return false;long now=clock.getAsLong(),until=(Long)end;if(until>now&&until-now<=600000L)return true;p.getTemporaryAttributtes().remove(SUPPRESSED);return false;}
    static boolean pending(Player p){View v=view(p);if(v==null)return false;if(!current(p,v)){close(p);return false;}return true;}
    static boolean open(Player p,boolean checkbox,String body,BooleanSupplier guard,Runnable yes){
        if(!Native950InventionScreens.live(p)||p.isLocked()||!Native950Housing.building(p)||!guard.getAsBoolean())return false;
        verify();close(p);Native950FarmingBinUi.close(p);p.getDialogueManager().finishDialogue();
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu!=null)menu.close();
        p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        if(!Native950InventionScreens.live(p)||p.isLocked()||!Native950Housing.building(p)||!guard.getAsBoolean())return false;
        Native950InventionScreens.openCentral(p,FACE,480,240);View v=new View(p,checkbox,body,guard,yes);p.getTemporaryAttributtes().put(KEY,v);
        for(int child:new int[]{12,21})send(p,Native950Packets.interfaceEvents(FACE,child,-1,-1,1));
        for(int child:new int[]{13,22})send(p,Native950Packets.interfaceEvents(FACE,child,-1,-1,checkbox?1:0));
        send(p,Native950Packets.interfaceEvents(FACE,32,-1,-1,2));render(p,v);return true;
    }
    static void render(Player p,View v){send(p,Native950Packets.runClientScript(3960,"CONFIRM",v.body,"YES","NO",v.checkbox?CHECKBOX:"",-1,-1,0,0,1));}
    public static boolean dialogue(Player p,Native950Actions.DialogueClickAction a){
        View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;
        if(!owns(p,v)){close(p);return false;}if(!current(p,v)){close(p);return true;}
        int child=a.componentId();if(a.slot()!=-1||child!=12&&child!=13&&child!=21&&child!=22||!v.checkbox&&(child==13||child==22))return true;
        boolean yes=child==21||child==22,checked=child==13||child==22;close(p);
        // Either response confirms the checkbox preference; neither X nor malformed input does.
        if(checked)p.getTemporaryAttributtes().put(SUPPRESSED,clock.getAsLong()+600000L);
        if(yes)v.yes.run();return true;
    }
    static boolean button(Player p,int face,int child,int slot,int item,int option){View v=view(p);if(face!=FACE||v==null)return false;if(!owns(p,v)){close(p);return false;}if(!current(p,v)){close(p);return true;}if(child==32&&slot==-1&&item==-1&&option==1)close(p);return true;}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(!owns(p,v)){close(p);return false;}if(System.nanoTime()-v.opened>Native950InventionScreens.CLOSE_GRACE_NANOS)close(p);return true;}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(owns(p,v))Native950InventionScreens.closeCentral(p,FACE);}
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v);}
    static void verify(){Native950QuestPinFile.verify("/native950/housing-confirm-ui-950.properties");}
    private static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
}

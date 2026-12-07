package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** Actual635 selection controls and ordered spirits, persisted in the existing atomic
 * ability-progress feature. Absent legacy data retains previous automatic choices;
 * an explicitly empty selection is a distinct, durable value. */
public final class Native950UndeadArmy {
    static final int FACE=635,GRID=13;
    private static final int[] REMOVE={20,23,26,29};
    private static final String[] TALENTS={"skeleton","zombie","ghost","phantom"};
    private static final String COUNTER="necro_army_selection";
    private static final long CONFIGURED=1L<<16;
    private static final Object KEY=new Object();
    private Native950UndeadArmy(){}
    private static final class View {
        final Object channel;Object controller;int[] published;Native950InventionScreens.Central central;
        View(Player p){channel=p.getRealChannel();}
    }
    private static View view(Player p){Object raw=p.getTemporaryAttributtes().get(KEY);View v=raw instanceof View?(View)raw:null;
        if(v==null||v.channel!=p.getRealChannel()){v=new View(p);p.getTemporaryAttributtes().put(KEY,v);}return v;}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
            &&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean ready(Player p){return live(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&p.getNextWorldTile()==null&&!Native950ActionBar.classic(p);}
    public static boolean isArmy(Ability a){return a!=null&&a.book==29&&a.row==15&&a.struct==33965;}
    public static int events(Ability a,int base){return isArmy(a)?base|4:base;}
    static boolean learned(Player p,int id){return id>=1&&id<=4&&p.getSkills().getLevelForXp(Skills.NECROMANCY)>=Native950Conjures.SPIRITS.get(id-1).level&&Native950NecromancyAbilityExpansion.unlocked(p,TALENTS[id-1]);}
    static boolean configured(Player p){return Native950AbilityUnlocks.counter(p,COUNTER)!=0;}
    static int[] decode(long value){
        if((value&CONFIGURED)==0||(value&~0x1ffffL)!=0)return new int[4];
        int[] selected=new int[4];int seen=0;
        for(int slot=0;slot<4;slot++){int id=(int)(value>>>(slot*4))&15;if(id>4||id>0&&(seen&(1<<id))!=0)return new int[4];selected[slot]=id;if(id>0)seen|=1<<id;}
        return selected;
    }
    static long encode(int[] selected){
        if(selected==null||selected.length!=4)throw new IllegalArgumentException("Four Army slots required");long value=CONFIGURED;int seen=0;
        for(int slot=0;slot<4;slot++){int id=selected[slot];if(id<0||id>4||id>0&&(seen&(1<<id))!=0)throw new IllegalArgumentException("Invalid Army spirit");value|=(long)id<<(slot*4);if(id>0)seen|=1<<id;}return value;
    }
    static int[] selection(Player p){
        long value=Native950AbilityUnlocks.counter(p,COUNTER);if(value!=0)return decode(value);
        // Compatibility migration only. Current Wiki specifies explicit choices but no
        // initial default; preserve old characters until their first actual edit.
        int[] selected=new int[4];int count=0;for(int id=1;id<=4&&count<Native950Conjures.capacity(p);id++)if(learned(p,id))selected[count++]=id;return selected;
    }
    private static void commit(Player p,int[] selected){Native950AbilityUnlocks.setCounter(p,COUNTER,encode(selected));publish(p);}
    static boolean select(Player p,int id){
        if(!learned(p,id))return false;int[] selected=selection(p);for(int value:selected)if(value==id)return false;
        for(int slot=0;slot<Native950Conjures.capacity(p);slot++)if(selected[slot]==0){selected[slot]=id;commit(p,selected);return true;}return false;
    }
    static boolean remove(Player p,int slot){if(slot<0||slot>=4)return false;int[] selected=selection(p);if(selected[slot]==0)return false;selected[slot]=0;commit(p,selected);return true;}
    /** Native grouped-child resolver: group>0 -> ((group+15)<<8)+child. */
    static int selectSlot(int id){return id>=1&&id<=4?((id+15)<<8)|1:-1;}
    static int selectId(int slot){if((slot&255)!=1)return -1;int id=(slot>>>8)-15;return id>=1&&id<=4?id:-1;}
    public static void publish(Player p){
        if(!live(p)||Cache.STORE==null||!Cache.isFlatReadOnly())return;verify();View v=view(p);int[] selected=selection(p);
        if(!Arrays.equals(v.published,selected)){for(int slot=0;slot<4;slot++){p.getVarsManager().setVar(11499+slot,selected[slot]);p.getRealChannel().write(Native950Packets.varp(11499+slot,selected[slot]));}v.published=selected.clone();}
        if(v.central!=null&&!ready(p))close(p);
    }
    private static boolean owns(Player p,View v){return v!=null&&v.channel==p.getRealChannel()&&v.central!=null
            &&v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,FACE);}
    public static boolean open(Player p){
        if(!ready(p))return false;
        if(!Native950NecromancyAbilityExpansion.unlocked(p,"army")){p.sendMessage("Unlock Conjure Undead Army in the Well of Souls to customise it.");return false;}
        if(!Native950InventionScreens.centralFree(p)){p.sendMessage("Finish the current interface before customising your army.");return false;}
        verify();Native950InventionScreens.openCentral(p,FACE,301,228);View v=view(p);v.central=Native950InventionScreens.central(p);v.controller=p.getControlerManager().getControler();v.published=null;
        publish(p);
        for(int id=1;id<=4;id++)p.getRealChannel().write(Native950Packets.interfaceEvents(FACE,GRID,selectSlot(id),selectSlot(id),2));
        for(int component:REMOVE)p.getRealChannel().write(Native950Packets.interfaceEvents(FACE,component,-1,-1,2));
        p.getRealChannel().write(Native950Packets.interfaceEvents(FACE,6,-1,-1,2));
        // The authored onLoad calls both renderers; replay after publishing the server's
        // selected varps, just as the interface's own varp-transmit hook does.
        p.getRealChannel().write(Native950Packets.runClientScript(18297));return true;
    }
    public static boolean handle(Player p,InterfaceAction action){
        if(action==null||action.interfaceId()!=FACE)return false;
        if(p==null)return true;View v=view(p);if(!owns(p,v))return true;
        if(action.option()!=1||action.itemId()!=-1)return true;
        if(action.componentId()==6&&action.slot()==-1){close(p);return true;}
        if(!ready(p)||v.controller!=p.getControlerManager().getControler()){close(p);return true;}
        int id=action.componentId()==GRID?selectId(action.slot()):-1,slot=-1;
        if(action.slot()==-1)for(int i=0;i<REMOVE.length;i++)if(action.componentId()==REMOVE[i])slot=i;
        if(id<1&&slot<0)return true;
        if(!p.getControlerManager().processButtonClick(FACE,action.componentId(),action.slot(),-1,PacketRepository.ACTION_BUTTON1_PACKET)||!owns(p,v)||!ready(p)||v.controller!=p.getControlerManager().getControler())return true;
        if(id>=1)select(p,id);else remove(p,slot);return true;
    }
    public static void close(Player p){if(p==null)return;Object raw=p.getTemporaryAttributtes().remove(KEY);if(raw instanceof View&&owns(p,(View)raw))Native950InventionScreens.closeCentral(p,FACE);}
    public static void verify(){Native950QuestPinFile.verify("/native950/undead-army-950.properties");}
}

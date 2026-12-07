package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/** Native950 channel countdown. The independent cache proof is channel_bar_evidence.py.
 * CS18766(mode,ticks,colour,label) owns the clock, tick notches and drawing; CS18768
 * owns completion/cancellation fade. This interface is driven only by native PvM channels. */
public final class Native950ChannelBar {
    public static final int ROOT=1477,WRAPPER=686,ATTACH=568,INTERFACE=764;
    public static final int START=18766,END=18768,PULSE=18775;
    public static final int COMPLETE=1,CANCELLED=2,INTERRUPTED=3;
    public static final int DRAIN=1,AUTHORED_COLOUR=0xffffff;
    private static final Object KEY=new Object();
    private Native950ChannelBar() { }
    private static final class State {
        final Channel owner;boolean mounted;String label;long until;
        State(Player p){owner=p.getRealChannel();}
    }
    private static State state(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof State?(State)value:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()
            &&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static void attach(Player p){if(p!=null&&p.isNative950())p.getTemporaryAttributtes().put(KEY,new State(p));}
    static void close(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    public static void verify(){Native950QuestPinFile.verify("/native950/channel-bar-950.properties");}
    public static boolean mounted(Player p){State s=state(p);return live(p,s)&&s.mounted
            &&p.getInterfaceManager().getInterfaceParentId(INTERFACE)==((ROOT<<16)|ATTACH);}
    public static int remaining(Player p){State s=state(p);return live(p,s)?(int)Math.max(0,s.until-Native950Abilities.clock(p)):0;}
    /** Mount in enum7716's named Channel Bar slot; remount restores only remaining time. */
    public static void bootstrap(Player p){
        State s=state(p);if(!live(p,s))return;
        try{
            verify();s.owner.write(Native950Packets.openSub(ROOT,ATTACH,INTERFACE,true));
            p.getInterfaceManager().registerNativeOpen(INTERFACE,ROOT,ATTACH);
            s.owner.write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
            s.owner.write(Native950Packets.hideInterface(ROOT,ATTACH,false));s.mounted=true;
            int ticks=remaining(p);
            s.owner.write(Native950Packets.hideInterface(INTERFACE,0,ticks<=0));
            if(ticks>0)publish(s,ticks);
        }catch(RuntimeException refused){s.mounted=false;System.out.println("[Valthyron952] Channel bar not mounted: "+refused);}
    }
    /** Call once after the actual PvM channel is accepted; never from queued/refused input. */
    public static void start(Player p,Native950AbilityBook.Ability ability,int visualStruct,int ticks){
        if(!live(p,state(p)))return;
        Object name=Cache.STORE==null?null:RS3GeneralRequirementMap.getMap(visualStruct).getValue(2794);
        start(p,name instanceof String?(String)name:ability.name,ticks);
    }
    public static void start(Player p,String label,int ticks){
        State s=state(p);if(!live(p,s)||ticks<=0)return;
        s.label=label==null?"":label;s.until=Native950Abilities.clock(p)+Math.min(300,ticks);
        if(!mounted(p))bootstrap(p);
        else {s.owner.write(Native950Packets.hideInterface(INTERFACE,0,false));publish(s,Math.min(300,ticks));}
    }
    private static void publish(State s,int ticks){s.owner.write(Native950Packets.runClientScript(START,DRAIN,ticks,AUTHORED_COLOUR,s.label));}
    /** Each landed channel attack may flash the native marker without resetting the countdown. */
    public static void pulse(Player p){State s=state(p);if(live(p,s)&&mounted(p)&&s.until>0)s.owner.write(Native950Packets.runClientScript(PULSE));}
    public static void end(Player p,int reason){
        State s=state(p);if(!live(p,s)||s.until<=0)return;
        if(reason<COMPLETE||reason>INTERRUPTED)throw new IllegalArgumentException("Channel end reason");
        if(mounted(p))s.owner.write(Native950Packets.runClientScript(END,reason));s.until=0;s.label=null;
    }
    /** A replaced channel must not dismiss the new channel's already-published countdown. */
    static void endIfLabel(Player p,String label,int reason){State s=state(p);if(live(p,s)&&label.equals(s.label))end(p,reason);}
    public static void tick(Player p){State s=state(p);if(live(p,s)&&s.until>0&&Native950Abilities.clock(p)>s.until)end(p,COMPLETE);}
    /** Death, logout/reset and a replacement session cannot retain an old visible channel. */
    public static void reset(Player p){State s=state(p);if(!live(p,s))return;
        if(s.until>0&&mounted(p))s.owner.write(Native950Packets.runClientScript(END,CANCELLED));
        s.until=0;s.label=null;if(mounted(p))s.owner.write(Native950Packets.hideInterface(INTERFACE,0,true));
    }
}

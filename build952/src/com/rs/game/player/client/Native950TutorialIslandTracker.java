package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/** Transient projection of earned island221 progress into the original1855 path tracker.
 * Saved normal tracker preferences (tag30) are never changed. Root lessons merge several
 * tutor conversations, so some of the53 authored retail instruction rows are skipped. */
public final class Native950TutorialIslandTracker {
    private static final Object KEY=new Object();
    private static final int TAG=221;
    private static final int[] PATH={0,3898,3899,3900,3902,3904,3906,3908,3909,3909,3910,3911,
        3912,3916,3917,3918,3919,3921,3922,3923,3925,3926,3927,3929,3930,3931,3932,3933,
        3935,3936,3937,3938,3940,3941,3942,3943,3944,3945,3947,3948,3949,3950};
    private static final int[] PROGRESS={0,2,4,8,12,16,20,24,26,26,28,30,32,34,34,34,36,
        40,42,44,48,50,50,52,54,56,58,60,64,66,66,68,72,74,76,78,80,82,92,94,96,98};
    private Native950TutorialIslandTracker(){}
    private static final class Projection {final Channel channel;final byte[] state;Projection(Channel c,byte[] s){channel=c;state=s.clone();}}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean valid(byte[] s){return s!=null&&s.length==5&&s[0]==1&&s[1]>=0&&s[1]<=42&&s[2]>=0&&s[2]<=2&&s[3]>=0&&s[3]<=2&&s[4]>=0&&s[4]<=2;}
    public static void publish(Player p){
        if(!live(p)||p.getInterfaceManager().getWindowsPane()!=1477)return;
        byte[] state=Native950FeatureState.stored(p).get(TAG);
        if(!valid(state)||state[1]==0||state[1]==42){clear(p);return;}
        int phase=state[1];Channel channel=p.getRealChannel();Object previous=p.getTemporaryAttributtes().get(KEY);
        Projection old=previous instanceof Projection?(Projection)previous:null;
        boolean mounted=p.getInterfaceManager().getInterfaceParentId(1855)==((1477<<16)|388);
        if(mounted&&old!=null&&old.channel==channel&&Arrays.equals(old.state,state)&&p.getVarsManager().getBitValue(44834)==3&&p.getVarsManager().getBitValue(44835)==PATH[phase]){orbs952(p,channel,false);return;}
        Native950ActivityTracker.verify();Native950QuestPinFile.verify("/native950/tutorial-tracker-950.properties");
        if(!mounted){Native950ActivityTracker tracker=Native950ActivityTracker.of(p);if(tracker==null)tracker=new Native950ActivityTracker(p,channel,null);tracker.bootstrap();}
        // Client13281 reads39917, not the old removed tutorial's guessed varp12314.
        bit(p,39917,PROGRESS[phase]);bit(p,44768,state[2]);bit(p,44769,state[3]);bit(p,44770,state[4]);bit(p,60098,0);
        for(int i=0;i<5;i++){bit(p,44834+i*2,i==0?3:0);bit(p,44835+i*2,i==0?PATH[phase]:0);var(p,9622+i,-1);}
        var(p,8729,1);var(p,7123,1);var(p,7124,PATH[phase]);
        // The mandatory lesson is not a removable normal preference. Its text/layout comes from the client.
        channel.write(Native950Packets.hideInterface(1477,386,false));
        channel.write(Native950Packets.interfaceEvents(1855,5,0,4,0));
        channel.write(Native950Packets.runClientScript(9057,1));orbs952(p,channel,true);channel.flush();
        p.getTemporaryAttributtes().put(KEY,new Projection(channel,state));
    }
    /**
     * 952: cache 2779's minimap script 9903 ends in a new script 21807 that hides the run, lodestone, world map and
     * clock orbs (1465:13, 21, 22, 23) while tutorial progress varbit 39917 is below 98. The tracker needs that
     * varbit for its text, so the orbs are shown again here: when the tracker is projected and then every few
     * seconds, because the client hides them again whenever it re-lays the minimap out.
     */
    private static void orbs952(Player p,Channel channel,boolean now){
        if(!com.rs.network.protocol.modern950.Root952.active())return;
        Object n=p.getTemporaryAttributtes().get("valthyron952.tutorialOrbs");int calls=n instanceof Integer?(Integer)n:0;
        p.getTemporaryAttributtes().put("valthyron952.tutorialOrbs",now?0:calls+1);
        if(!now&&calls%8!=0)return;
        for(int c:new int[]{13,21,22,23})channel.write(Native950Packets.hideInterface(1465,c,false));
        if(!now)channel.flush();
    }
    public static void clear(Player p){
        if(p==null)return;Object prior=p.getTemporaryAttributtes().remove(KEY);if(prior==null||!live(p)||p.getInterfaceManager().getWindowsPane()!=1477)return;
        byte[] state=Native950FeatureState.stored(p).get(TAG);if(valid(state)&&state[1]==42){bit(p,39917,100);bit(p,60098,1);}
        Native950ActivityTracker tracker=Native950ActivityTracker.of(p);if(tracker==null)tracker=new Native950ActivityTracker(p,p.getRealChannel(),null);tracker.bootstrap();p.getRealChannel().flush();
    }
    private static void bit(Player p,int id,int value){p.getVarsManager().setVarBit(id,value);p.getRealChannel().write(Native950Packets.varbitLarge(id,value));}
    private static void var(Player p,int id,int value){p.getVarsManager().setVar(id,value);p.getRealChannel().write(Native950Packets.varp(id,value));}
}

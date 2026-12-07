package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.player.Player;
import io.netty.channel.Channel;

/** Questioning Your Sanity: 6,000 consecutive 600ms world ticks in the existing bank-healing range. */
final class Native950AchievementBankStanding {
    static final int TICKS=6000;
    private static final Object KEY=new Object();
    private static final class Standing {
        final Channel channel;long last=Long.MIN_VALUE;int ticks;boolean complete;Native950FeatureState attempted;
        Standing(Player p){channel=p.getRealChannel();complete=earned(p);}
    }
    private static boolean earned(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(353<<16,0)>0;}
    private static Standing state(Player p){Object old=p.getTemporaryAttributtes().get(KEY);Standing s=old instanceof Standing?(Standing)old:null;
        if(s==null||s.channel!=p.getRealChannel()){s=new Standing(p);p.getTemporaryAttributtes().put(KEY,s);}return s;}
    static boolean pending(Player p){return !state(p).complete;}
    static void reset(Player p){
        if(p==null)return;Object old=p.getTemporaryAttributtes().get(KEY);
        if(old instanceof Standing){Standing s=(Standing)old;s.ticks=0;s.last=Long.MIN_VALUE;s.attempted=null;}
    }
    static int ticks(Player p){Object old=p.getTemporaryAttributtes().get(KEY);return old instanceof Standing?((Standing)old).ticks:0;}
    static void tick(Player p,boolean inRange){
        Standing s=state(p);if(s.complete)return;
        if(!inRange||s.channel==null||!s.channel.isActive()||!p.isActive()||p.hasFinished()||p.isDead()){reset(p);return;}
        long now=World.currentTime;if(s.last==now)return;
        if(s.last!=now-1)s.ticks=0;s.last=now;
        if(s.ticks<TICKS)s.ticks++;
        if(s.ticks==TICKS&&s.attempted!=Native950FeatureState.stored(p)){
            s.attempted=Native950FeatureState.stored(p);Native950AchievementEvents.mark(p,353,0);s.complete=earned(p);
        }
    }
    private Native950AchievementBankStanding(){}
}

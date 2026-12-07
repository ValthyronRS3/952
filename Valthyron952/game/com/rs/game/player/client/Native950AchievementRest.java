package com.rs.game.player.client;

import com.rs.game.player.Player;
import io.netty.channel.Channel;

/** Questioning Your Energy: Wiki revision36634703; one minute startup, then150 cumulative full minutes.
 * Only processed600ms world ticks count. Partial minutes and startup belong to the current rest action,
 * so standing up, another action, logout or a replaced channel discards them; completed minutes are saved.
 */
final class Native950AchievementRest {
    static final int TASK=3263, MINUTE=100, TARGET=150, BIT=52751;
    static final class Cadence {
        final Player player; final Channel channel; final Thread owner;
        long lastTick; int startup=MINUTE, partial;
        Cadence(Player p){player=p;channel=p.getRealChannel();owner=Thread.currentThread();lastTick=Native950BossClock.now();}
    }
    static int minutes(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(TASK<<16,0);}
    static void process(Player p,Native950AgilityRest.RestAction action,Cadence cadence){
        if(cadence==null||cadence.player!=p||cadence.owner!=Thread.currentThread()||p==null||!p.isNative950()
                ||!p.isActive()||p.hasFinished()||p.isDead()||!p.isResting()||p.hasWalkSteps()||p.getNextWorldTile()!=null
                ||p.getActionManager().getAction()!=action||p.getRealChannel()!=cadence.channel
                ||cadence.channel==null||!cadence.channel.isActive())return;
        long tick=Native950BossClock.now();if(tick<=cadence.lastTick)return;
        cadence.lastTick=tick; // A gap advances by one processed tick; never catch up elapsed time.
        if(cadence.startup>0){cadence.startup--;return;}
        if(++cadence.partial<MINUTE)return;cadence.partial=0;
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(TASK);
        Native950AchievementDefinitions.Condition c=d.completion.get(0);
        if(d.completion.size()!=1||c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.ids.length!=1||c.ids[0]!=BIT||c.target!=TARGET)
            throw new IllegalStateException("Changed resting achievement binding");
        int before=minutes(p);if(before>=TARGET)return;
        Native950AchievementEvents.add(p,TASK,0,1);
        int after=minutes(p);
        if(after>before&&after%30==0)p.sendMessage("You can do it! "+(TARGET-after)+" minutes to go!");
    }
    private Native950AchievementRest(){}
}
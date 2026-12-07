package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.TreeMap;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Completed hard attempts only. Selected enrage is deliberately not a completion source. */
final class Native950AchievementArchGlacor {
    static final int[] FLAGS={3046,3047,3682,3683,3684,3686,3687};
    static void publish(Player p){
        Native950AchievementSources.bit(p,50136,Native950BArchGlacor.unlocked(p)?1:0);
        Native950AchievementSources.bit(p,50178,Native950BArchGlacorHardRewards.best(p));
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));
        for(int id:FLAGS)if(journal.getOrDefault(id<<16,0)>0)Native950AchievementSources.publishAtLeast(p,get(id).completion.get(0),1);
    }
    static Native950FeatureState won(Native950BArchGlacorEncounter e,Native950FeatureState base,int streak){
        if(e==null||!e.hard||!e.complete||e.battle.practice()||e.player==null||!e.present(e.player)||e.invalid.contains(e.player)||e.entrants.get(e.player)!=e.player.getRealChannel()||e.battle.closed()||Native950AchievementImpact.failed(e.fight))return base;
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(base.get(301));long ticks=e.battle.recordTicks();
        if(e.enrage>=2000)journal.put(3046<<16,1);if(e.enrage>=4000)journal.put(3047<<16,1);
        if(e.enrage>=500&&ticks>=0&&ticks<500)journal.put(3682<<16,1);
        if(e.enrage>=1000&&ticks>=0&&ticks<250)journal.put(3683<<16,1);
        if(e.enrage>=3000&&ticks>=0&&ticks<550)journal.put(3684<<16,1);
        if(streak>=100)journal.put(3686<<16,1);if(streak>=200)journal.put(3687<<16,1);
        return base.with(301,Native950AchievementEvents.encode(journal));
    }
    static void verify(){
        int[] tasks={3040,3041,3042,3043,3044,3045,3046,3047,3682,3683,3684,3686,3687};
        int[] bits={50178,50178,50178,50178,50178,50178,50134,50135,57262,57263,57264,57475,57476};
        int[] values={50,100,250,500,750,1000,1,1,1,1,1,1,1};
        for(int i=0;i<tasks.length;i++){Condition c=get(tasks[i]).completion.get(0);if(c.kind!=Kind.VARBIT||c.ids.length!=1||c.ids[0]!=bits[i]||c.target!=values[i])throw new IllegalStateException("Arch-Glacor achievement cache drift: "+tasks[i]);}
    }
    private Native950AchievementArchGlacor(){}
}

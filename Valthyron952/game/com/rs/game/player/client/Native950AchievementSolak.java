package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.*;

/** Attempt-local evidence survives victory cleanup, but never a fresh attempt. */
final class Native950AchievementSolak {
    static final class Trace {
        boolean seedCaught,seedMissed,rootTransformed,coreKilled,stormSiphoned,stormUsed;
        boolean bombHit,siphonHit,mindEntered,cleansed,blessingUsed,singleSigil;
        int seeds,coreExposures,eruptions,liveLashers;
        long firstEruption=-1,lastEruption=-1;
        boolean finished,healthyMind;
        void seed(boolean caught){seeds++;if(caught)seedCaught=true;else seedMissed=true;}
        void eruption(long tick){if(firstEruption<0)firstEruption=tick;lastEruption=tick;eruptions++;}
        Set<Integer> earned(){
            Set<Integer> result=new HashSet<Integer>();if(!finished)return result;
            if(!seedMissed)result.add(3808);
            if(!rootTransformed)result.add(3809);
            if(coreKilled&&coreExposures==1)result.add(3810);
            if(stormSiphoned)result.add(3811);
            if(!bombHit)result.add(3812);
            if(!siphonHit)result.add(3813);
            if(!mindEntered)result.add(3814);
            if(!cleansed)result.add(3816);
            if(!blessingUsed)result.add(3817);
            if(!stormUsed)result.add(3818);
            if(seeds>0&&!seedCaught)result.add(3819);
            if(liveLashers>=8)result.add(3820);
            if(eruptions==4&&firstEruption>=0&&lastEruption>=firstEruption&&lastEruption-firstEruption<=10)result.add(3821);
            if(singleSigil)result.add(3822);
            if(healthyMind)result.add(3823);
            if(result.containsAll(Arrays.asList(3808,3809,3810,3811,3812,3813,3814)))result.add(3815);
            if(result.containsAll(Arrays.asList(3819,3820,3821,3818,3816,3817,3822,3823)))result.add(3824);
            return result;
        }
    }
    static void landed(Native950BossBattle b,String attack,boolean missed){
        if(b==null||b.closed()||missed)return;
        Object state=b.state(Object.class);if(!(state instanceof Native950SolakRun)||missed)return;
        Native950SolakRun run=(Native950SolakRun)state;
        // The random phase-two impact bombs are distinct from the targeted personal bombs.
        if("Anima bomb".equals(attack))run.achievement.bombHit=true;
        if("Blight siphon".equals(attack))run.achievement.siphonHit=true;
    }
    static void won(Native950SolakRun run){
        Trace t=run.achievement;t.finished=true;t.liveLashers=0;
        for(Native950SolakActors.Add add:run.adds)if(add instanceof Native950SolakActors.Lasher&&!add.dead&&add.npc!=null&&!add.npc.isDead()
                &&Native950BossBattle.of(add.npc)==run.battle)t.liveLashers++;
        t.healthyMind=run.conscience!=null&&!run.conscience.isDead()&&2L*run.conscience.getHitpoints()>=run.conscience.getMaxHitpoints();
    }
    static void completed(Player p,Native950BossBattle b){
        if(p==null||b==null||b.closed()||b.practice()||b.startTick()<0)return;
        Object state=b.state(Object.class);if(!(state instanceof Native950SolakRun))return;
        Native950SolakRun run=(Native950SolakRun)state;
        if(!run.success||!run.entrants.contains(p))return;
        for(int task:run.achievement.earned()){
            if(task==3815)Native950AchievementCombat.awardOwnVariable(p,task,57517);
            else if(task==3824)Native950AchievementCombat.awardOwnVariable(p,task,57526);
            else Native950AchievementEvents.mark(p,task,0);
        }
    }
    private Native950AchievementSolak(){}
}

package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Attempt evidence is committed atomically with the accepted Telos trove.
 * Wiki revisions: temp/achievements-20261002/root/wiki-telos-{mastery,extra}.json. */
final class Native950AchievementTelos {
    final Native950BTelosEncounter e;
    private Channel channel;
    long startedAt=-1;
    private int phases,fontMask,virusEpoch,virusHits,fullAnima;
    private long virusStarted=-1,virusNext;
    private boolean invalid,p4Auto,golemHit,fullVirus,receipt,consumed;
    private long elapsed=-1;
    Native950AchievementTelos(Native950BTelosEncounter encounter){e=encounter;}
    private boolean present(){
        Player p=e.player;
        return p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()&&p.getRealChannel()!=null
            &&p.getRealChannel().isActive()&&p.getRealChannel()==channel&&e.battle.roster().contains(p)
            &&Native950Instances.of(p)==e.battle.instance()&&e.battle.arena().contains(p);
    }
    void started(){if(startedAt>=0)return;channel=e.player.getRealChannel();startedAt=e.now();phases=1;observe();}
    void observe(){if(startedAt>=0&&!present())invalid=true;}
    void phase(){if(startedAt>=0&&e.phase>=2&&e.phase<=5&&phases==(1<<(e.phase-1))-1)phases|=1<<(e.phase-1);else invalid=true;}
    void left(Native950BossFight.Leave why){
        WorldTile pending=e.player.getNextWorldTile();
        if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT
            ||pending!=null&&!e.battle.arena().contains(pending))invalid=true;
        observe();
    }
    /** Called only at a resource transition to full, never by a generic HUD assignment. */
    void animaFilled(){
        observe();
        if(startedAt<0||invalid||e.phase<1||e.phase>5||e.complete||e.transition||!e.awake||!e.live()
            ||e.fight==null||e.fight.encounter()!=e||e.fight.npc()!=e.npc||e.npc.isDead()
            ||Native950BossBattle.of(e.npc)!=e.battle||e.battle.fight(e.npc)!=e.fight
            ||(e.phase==3?e.mechanics.marker:e.mechanics.anima)!=100||Native950AchievementImpact.failed(e.fight))return;
        final int phase=e.phase,epoch=e.epoch;final Native950BossFight fight=e.fight;
        Runnable receipt=()->{
            observe();
            if(!invalid&&!e.complete&&!e.transition&&e.awake&&e.live()&&e.phase==phase&&e.epoch==epoch
                &&e.fight==fight&&fight.encounter()==e&&fight.npc()==e.npc&&!e.npc.isDead()
                &&Native950BossBattle.of(e.npc)==e.battle&&e.battle.fight(e.npc)==fight
                &&!Native950AchievementImpact.failed(fight))fullAnima|=1<<(phase-1);
        };
        if(!Native950AchievementImpact.afterReceipts(e.battle,receipt))receipt.run();
    }
    void auto(){if(e.phase==4)p4Auto=true;}
    void golem(Native950BossFight.Result r){if(r!=null&&r.applied()&&!r.missed())golemHit=true;observe();}
    void font(int colour){if(e.phase==5&&colour>=0&&colour<3){observe();fontMask|=1<<colour;}}
    void virusStarted(){virusStarted=e.phase==5?e.now():-1;virusNext=e.now()+Native950BTelosMechanics.VIRUS_FIRST;virusEpoch=e.epoch;virusHits=0;} // BOSSAUTH telos: cadence constants shared with the mechanics
    void virusCleared(){virusStarted=-1;virusHits=0;}
    void virusHit(Native950BossFight.Result r,boolean last){
        observe();
        if(virusStarted<0||invalid||e.phase!=5||e.epoch!=virusEpoch||e.now()!=virusNext
            ||r==null||!r.applied()||r.missed()){virusCleared();return;}
        virusHits++;virusNext+=Native950BTelosMechanics.VIRUS_EVERY; // BOSSAUTH telos: the virus hits every tick (wiki Black virus "every 0.6 seconds"; was every 2), so the full virus is VIRUS_FULL_HITS = 49 hits (was 25)
        if(last&&virusHits==Native950BTelosMechanics.VIRUS_FULL_HITS&&e.now()-virusStarted==Native950BTelosMechanics.VIRUS_TICKS)fullVirus=true;
    }
    /** Only the owner's authentic terminal callback can mint a reward receipt. */
    void defeated(Native950BossFight f){
        observe();
        receipt=startedAt>=0&&!invalid&&!consumed&&!e.battle.practice()&&!e.battle.closed()
            &&e.battle.state(Object.class)==e&&f==e.fight&&f!=null&&f.encounter()==e&&f.npc()==e.npc
            &&Native950BossBattle.of(e.npc)==e.battle&&e.npc.isDead()&&!e.complete&&!e.transition&&e.awake
            &&e.phase==(e.enrage>=100?5:4)&&phases==(e.enrage>=100?31:15)&&present()
            &&Native950BossLoot.ranking(e.battle,e.npc).containsKey(e.player)&&!Native950AchievementImpact.failed(f);
        elapsed=e.battle.recordTicks()<0?-1:e.now()-startedAt;
    }
    Native950FeatureState plan(Native950FeatureState next,int streak){
        if(!receipt||consumed||!e.complete||!present())return next;
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(next.get(Native950AchievementEvents.TAG));
        if(elapsed>=0){
            if(e.enrage>=300&&elapsed<400)mark(journal,3825);
            if(e.enrage>=1000&&elapsed<325)mark(journal,3826);
            if(e.enrage>=4000&&elapsed<250)mark(journal,3827);
        }
        if(e.enrage>=1000&&!p4Auto)mark(journal,3828);
        if(e.enrage>=100&&!golemHit)mark(journal,3829);
        if(e.enrage>=100&&fontMask==7)mark(journal,3830);
        if(e.enrage>=1000&&fontMask==7)mark(journal,3831);
        if(streak>=100)mark(journal,3832);
        if(streak>=200)mark(journal,3833);
        if(e.enrage>=4000&&fontMask!=0)mark(journal,3834);
        if(e.enrage>=100&&fullVirus)mark(journal,1408);
        if(e.enrage>=100&&fullAnima==31){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(1409);
            if(d==null||d.completion.size()!=1||d.completion.get(0).kind!=Native950AchievementDefinitions.Kind.VARBIT
                ||d.completion.get(0).target!=1||!Arrays.equals(d.completion.get(0).ids,new int[]{37126}))throw new IllegalStateException("Changed Stuffed with Anima binding");
            mark(journal,1409);
        }
        return next.with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
    }
    void consumed(){consumed=true;receipt=false;}
    private static void mark(Map<Integer,Integer> state,int task){state.put(task<<16,1);}
}

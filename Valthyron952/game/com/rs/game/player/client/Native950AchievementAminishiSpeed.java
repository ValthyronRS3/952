package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.Map;
import java.util.Set;

/** Current normal solo attempt, with accepted death/crystal receipts and continuous participant identity. */
final class Native950AchievementAminishiSpeed {
    // Wiki revisions37184769/70/50/51/71/72/74/73; cache index57 bindings57333..57340.
    static final int[][][] RULES={
        {{3875,135,57333},{3876,90,57334}},
        {{3878,300,57335},{3879,210,57336}},
        {{3880,300,57337},{3881,180,57338},{3882,90,57339},{3883,60,57340}}
    };
    static void completed(Native950AminishiRun run,Native950BossFight fight,int boss,long start,Set<Player> eligible){
        if(run==null||fight==null||boss<0||boss>=RULES.length||eligible==null||eligible.size()!=1
            ||run.progress.story||run.progress.group||(run.progress.bosses&(1<<boss))!=0
            ||run.session.members().size()!=1||run.battle.closed()||run.battle.practice()
            ||fight.battle()!=run.battle||Native950BossBattle.of(fight.npc())!=run.battle
            ||Native950AchievementImpact.failed(fight))return;
        if(boss==0&&(run.guardian==null||run.guardian.f!=fight||!run.guardian.started||run.guardian.done||!fight.npc().isDead()))return;
        if(boss==1&&(run.masuta==null||run.masuta.f!=fight||!run.masuta.started||run.masuta.done||!fight.npc().isDead()))return;
        if(boss==2&&(run.seiryu==null||run.seiryu.f!=fight||!run.seiryu.started||run.seiryu.done
            ||!run.seiryu.down||run.seiryu.crystalsDead!=3||run.seiryu.crystalReceipts!=7))return;
        Player p=eligible.iterator().next();
        if(!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead()||p.getRealChannel()==null||!p.getRealChannel().isActive()
            ||Native950BossInstances.of(p)!=run.session||Native950QuestRegistry.status(p,224)!=2||!soloDamage(fight.npc(),p))return;
        // Earlier crystals may already have been removed by their normal death animation.
        // crystalReceipts records custody at the accepted death, before that removal.
        if(boss==2)for(NPC crystal:run.seiryu.crystals)
            if(crystal==null||!crystal.isDead()||!soloDamage(crystal,p))return;
        long elapsed=fight.now()-start;if(start<0||elapsed<0)return;
        for(int[] row:RULES[boss])if(elapsed<(row[1]*1000L+599)/600){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(row[0]);
            if(d==null||d.completion.size()!=1)throw new IllegalStateException("Changed Aminishi speed task "+row[0]);
            Native950AchievementDefinitions.Condition c=d.completion.get(0);
            if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||c.ids.length!=1||c.ids[0]!=row[2])
                throw new IllegalStateException("Changed Aminishi speed binding "+row[0]);
            Native950AchievementEvents.mark(p,row[0],0);
        }
    }
    private static boolean soloDamage(NPC npc,Player p){
        for(Map.Entry<Entity,Integer> hit:npc.getReceivedDamage().entrySet())
            if(hit.getKey() instanceof Player&&hit.getKey()!=p&&hit.getValue()!=null&&hit.getValue()>0)return false;
        return true;
    }
    private Native950AchievementAminishiSpeed(){}
}

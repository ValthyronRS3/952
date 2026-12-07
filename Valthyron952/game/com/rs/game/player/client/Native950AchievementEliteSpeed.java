package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.player.Player;
import java.util.Map;
import java.util.Set;

/** Solo normal-mode ED2/3 times from this boss attempt, never a historical best without party provenance. */
final class Native950AchievementEliteSpeed {
    // Wiki revisions37184811/12/66/67/27..30,37184629/30/81/82/85..88; cache57341..52/55..58.
    static final int[][][] RULES={
        {{3886,90,57341},{3887,60,57342}},
        {{3890,240,57343},{3891,180,57344}},
        {{3895,330,57345},{3896,240,57346},{3897,135,57347},{3898,105,57348}},
        {{3901,150,57349},{3902,90,57350}},
        {{3906,240,57351},{3907,180,57352}},
        {{3909,360,57355},{3910,240,57356},{3911,150,57357},{3912,105,57358}}
    };
    static void laboratory(Native950LaboratoryBoss boss,Set<Player> eligible){
        if(boss==null||!boss.started||boss.done||boss.run.progress.story||(boss.run.progress.bosses&(1<<boss.index))!=0)return;
        completed(boss.f,boss.run.session,boss.run.progress.group,boss.index,boss.start,eligible);
    }
    static void reef(Native950ShadowReefBoss boss,Set<Player> eligible){
        if(boss==null||!boss.started||boss.done||boss.run.progress.story||(boss.run.progress.bosses&(1<<boss.index))!=0)return;
        completed(boss.f,boss.run.session,boss.run.progress.group,3+boss.index,boss.start,eligible);
    }
    private static void completed(Native950BossFight fight,Native950BossInstances.Session session,
                                  boolean group,int boss,long start,Set<Player> eligible){
        if(fight==null||session==null||group||eligible.size()!=1||session.members().size()!=1
                ||!fight.npc().isDead()||fight.battle()==null||fight.battle().closed()||fight.battle().practice()
                ||fight.battle().session()!=session||Native950BossBattle.of(fight.npc())!=fight.battle())return;
        Player p=eligible.iterator().next();
        if(!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead()||p.getRealChannel()==null||!p.getRealChannel().isActive()
                ||Native950BossInstances.of(p)!=session)return;
        // The battle spans the whole dungeon. Its frozen Player identity can precede a legitimate
        // solo owner's relog between bosses; credit from this boss is the relevant extra evidence.
        for(Map.Entry<Entity,Integer> hit:fight.npc().getReceivedDamage().entrySet())
            if(hit.getKey() instanceof Player&&hit.getKey()!=p&&hit.getValue()!=null&&hit.getValue()>0)return;
        long elapsed=fight.now()-start;if(start<0||elapsed<0)return;
        for(int[] row:RULES[boss])if(elapsed<((long)row[1]*1000+599)/600){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(row[0]);
            if(d==null||d.completion.size()!=1)throw new IllegalStateException("Changed Elite Dungeon speed task "+row[0]);
            Native950AchievementDefinitions.Condition c=d.completion.get(0);
            if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||c.ids.length!=1||c.ids[0]!=row[2])
                throw new IllegalStateException("Changed Elite Dungeon speed binding "+row[0]);
            Native950AchievementEvents.mark(p,row[0],0);
        }
    }
    private Native950AchievementEliteSpeed(){}
}

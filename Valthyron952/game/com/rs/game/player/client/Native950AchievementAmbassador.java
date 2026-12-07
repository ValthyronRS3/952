package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/** Actual fragment deaths, flame damage and personal explosion receipts for one encounter attempt. */
final class Native950AchievementAmbassador {
    private final Native950ShadowReefAmbassador boss;
    private final Map<Player,Integer> explosions=new IdentityHashMap<>();
    private boolean active,fragmentDestroyed,flameDamage;

    Native950AchievementAmbassador(Native950ShadowReefAmbassador boss){this.boss=boss;}
    void begin(){clear();active=!boss.run.progress.story&&!boss.run.battle.practice();}
    void clear(){active=false;fragmentDestroyed=false;flameDamage=false;explosions.clear();}
    private boolean live(){return active&&boss.started&&!boss.done&&!boss.run.battle.closed()&&!boss.run.battle.practice();}
    private boolean present(Player p){return p!=null&&!p.isDead()&&!p.hasFinished()&&p.isActive()
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive()
        &&Native950BossInstances.of(p)==boss.run.session&&boss.arena(boss.f).contains(p);}

    void fragment(NPC n){
        if(live()&&n!=null&&n.getId()==26064&&n.isDead()&&boss.fragments.contains(n)
            &&Native950BossBattle.of(n)==boss.run.battle)fragmentDestroyed=true;
    }
    void flame(Native950BossFight.Result result){
        if(live()&&result!=null&&result.applied()&&result.lifePoints()>0)flameDamage=true;
    }
    void explosion(Player p,Native950BossFight.Result result){
        // Wiki revision37184658: the explosion must hit this player; Barricade zeroes count.
        if(live()&&present(p)&&result!=null&&result.applied()&&!result.missed()&&!result.killed())
            explosions.put(p,Math.min(4,explosions.getOrDefault(p,0)+1));
    }
    void observe(){if(active)explosions.keySet().removeIf(p->!present(p));}
    void left(Player p,Native950BossFight.Leave why){
        if(p!=null&&(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT
            ||!present(p)||p.getNextWorldTile()!=null&&!boss.arena(boss.f).contains(p.getNextWorldTile())))explosions.remove(p);
    }
    void defeated(Set<Player> eligible){
        if(!live())return;
        for(Player p:eligible){
            if(!fragmentDestroyed)Native950AchievementEvents.mark(p,1613,0);
            if(!flameDamage)Native950AchievementEvents.mark(p,1614,0);
            if(present(p)&&explosions.getOrDefault(p,0)>=4)Native950AchievementEvents.mark(p,1615,0);
        }
        active=false;
    }
}

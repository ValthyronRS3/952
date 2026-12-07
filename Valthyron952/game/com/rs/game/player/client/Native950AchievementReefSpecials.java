package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Wiki37184690/37184631: actual skeleton deaths and one committed Seiryu breath. */
final class Native950AchievementReefSpecials {
    private static final class Member {
        final Channel channel;final Deque<Long> kills=new ArrayDeque<>();
        Member(Player p){channel=p.getRealChannel();}
    }
    private final Native950ShadowReefBoss boss;
    private final Map<Player,Member> members=new IdentityHashMap<>();
    private final Map<Player,Channel> intervention=new IdentityHashMap<>();
    Native950AchievementReefSpecials(Native950ShadowReefBoss boss){this.boss=boss;}
    static void verify(){
        int[] ids={1599,1616},bits={43504,43508};String[] names={"Unworthy Dead","Crawfish Boil"};
        for(int i=0;i<ids.length;i++){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(ids[i]);
            if(d==null||d.removed||!names[i].equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Changed Reef achievement "+ids[i]);
            Native950AchievementDefinitions.Condition c=d.completion.get(0);
            if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||c.ids.length!=1||c.ids[0]!=bits[i])throw new IllegalStateException("Changed Reef completion "+ids[i]);
        }
        Native950ReefIntervention.verify();
    }
    private boolean live(){return boss.started&&!boss.done&&!boss.f.npc().isDead()&&!boss.run.battle.closed()&&!boss.run.battle.practice()
        &&boss.f.encounter()==boss&&Native950BossBattle.of(boss.f.npc())==boss.run.battle;}
    private boolean present(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()
        &&Native950BossInstances.of(p)==boss.run.session&&boss.run.session.members().contains(p)&&boss.arena(boss.f).contains(p);}
    void clear(){members.clear();intervention.clear();}
    void observe(){
        if(!live()){clear();return;}
        members.entrySet().removeIf(e->!present(e.getKey())||e.getKey().getRealChannel()!=e.getValue().channel);
        intervention.entrySet().removeIf(e->!present(e.getKey())||e.getKey().getRealChannel()!=e.getValue());
    }
    void left(Player p,Native950BossFight.Leave why){
        if(p==null)return;WorldTile next=p.getNextWorldTile();
        if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT||!present(p)||next!=null&&!boss.arena(boss.f).contains(next)){members.remove(p);intervention.remove(p);}
    }
    void skeletonDied(Native950BossFight af,Player p){
        observe();
        if(!live()||!present(p)||Native950AchievementImpact.failed(af)||!Native950BossLoot.ranking(boss.run.battle,af.npc()).containsKey(p))return;
        Member m=members.computeIfAbsent(p,k->new Member(p));long now=af.now();
        while(!m.kills.isEmpty()&&now-m.kills.peekFirst()>10)m.kills.removeFirst();
        m.kills.addLast(now);
        if(m.kills.size()>=15){Native950AchievementEvents.mark(p,1599,0);m.kills.clear();}
    }
    void arriving(){
        intervention.clear();if(!live())return;
        for(Player p:Native950BossLoot.ranking(boss.run.battle,boss.f.npc()).keySet())if(present(p))intervention.put(p,p.getRealChannel());
    }
    void disintegrated(int count){
        observe();if(count>=12&&live()&&!Native950AchievementImpact.failed(boss.f))for(Player p:new ArrayList<>(intervention.keySet()))Native950AchievementEvents.mark(p,1616,0);
        intervention.clear();
    }
    static String tetchRefusal(Player p){
        if(!Native950Achievements.complete(p,1616))return "Complete Crawfish Boil before buying Tetch.";
        return Native950BossPets.owned(p,4543)?"You have already unlocked Tetch.":null;
    }
}

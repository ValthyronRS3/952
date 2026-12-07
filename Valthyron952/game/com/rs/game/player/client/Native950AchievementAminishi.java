package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Per-attempt Guardian and Masuta evidence, consumed before encounter cleanup. */
final class Native950AchievementAminishi {
    private static final class Member {
        final Player player;final Channel channel;boolean invalid;int spouts;
        Member(Player p){player=p;channel=p.getRealChannel();}
    }
    private final Native950AminishiGuardian guardian;
    private final Native950AminishiMasuta masuta;
    private final Native950AminishiSeiryu seiryu;
    private final Map<String,Member> members=new HashMap<>();
    private boolean active,spoutHit,flameDamage;
    Native950AchievementAminishi(Native950AminishiGuardian owner){guardian=owner;masuta=null;seiryu=null;}
    Native950AchievementAminishi(Native950AminishiMasuta owner){masuta=owner;guardian=null;seiryu=null;}
    Native950AchievementAminishi(Native950AminishiSeiryu owner){seiryu=owner;guardian=null;masuta=null;}
    private Native950AminishiRun run(){return guardian!=null?guardian.run:masuta!=null?masuta.run:seiryu.run;}
    private Native950BossFight fight(){return guardian!=null?guardian.f:masuta!=null?masuta.f:seiryu.f;}
    private int index(){return guardian!=null?0:masuta!=null?1:2;}
    private Native950BossAreas.Area arena(){return guardian!=null?guardian.arena(guardian.f):masuta!=null?masuta.arena(masuta.f):seiryu.arena(seiryu.f);}
    private List<Player> players(){return guardian!=null?guardian.players():masuta!=null?masuta.players():seiryu.players();}
    private static String key(Player p){return p.getUsername().toLowerCase(Locale.ROOT);}
    private boolean live(){return active&&(guardian!=null?guardian.started&&!guardian.done:masuta!=null?masuta.started&&!masuta.done:seiryu.started&&!seiryu.done)
        &&(seiryu!=null||!run().progress.story)&&!run().battle.closed()&&!run().battle.practice()&&(run().progress.bosses&(1<<index()))==0
        &&Native950BossBattle.of(fight().npc())==run().battle;}
    private boolean present(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950BossInstances.of(p)==run().session&&arena().contains(p);}
    private Member member(Player p){Member m=members.get(key(p));if(m==null){m=new Member(p);members.put(key(p),m);}
        if(m.player!=p||m.channel!=p.getRealChannel()||!present(p))m.invalid=true;return m;}
    void begin(){clear();active=(seiryu!=null||!run().progress.story)&&!run().battle.practice();observe();}
    void clear(){active=false;members.clear();spoutHit=flameDamage=false;}
    void observe(){if(!active)return;for(Member m:members.values())if(!present(m.player))m.invalid=true;for(Player p:players())member(p);}
    void left(Player p,Native950BossFight.Leave why){if(!active||p==null)return;WorldTile next=p.getNextWorldTile();
        if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT||!present(p)||next!=null&&!arena().contains(next))member(p).invalid=true;}
    Native950BossFight.Result impact(Player p,boolean spout,Native950BossAttack attack){
        return Native950AchievementImpact.resolve(fight(),()->{Native950BossFight.Result result=fight().hit(p,attack);
            if(live()&&result!=null&&result.applied()&&!result.missed()){
                if(spout){spoutHit=true;Member m=member(p);m.spouts=Math.min(10,m.spouts+1);}else if(result.lifePoints()>0)flameDamage=true;
            }return result;});
    }
    Set<Player> participants(){
        Set<Player> result=new LinkedHashSet<>();if(!live()||Native950AchievementImpact.failed(fight()))return result;observe();
        for(Member m:members.values())if(!m.invalid&&m.channel==m.player.getRealChannel()&&present(m.player)
            &&Native950QuestRegistry.status(m.player,224)==2)result.add(m.player);
        return result;
    }
    Set<Player> eligible(){
        Set<Player> result=participants();result.retainAll(Native950BossLoot.ranking(run().battle,fight().npc()).keySet());return result;
    }
    private int livingAdds(){
        Set<NPC> living=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
        for(NPC n:guardian!=null?guardian.adds:masuta.adds){
            if(n==null||n.isDead()||n.hasFinished()||Native950BossBattle.of(n)!=run().battle||n.getId()!=(guardian!=null?25588:25592))continue;
            Native950BossFight f=run().battle.fight(n);if(f==null)continue;
            if(guardian!=null){if(!(f.encounter() instanceof Native950AminishiMob)||((Native950AminishiMob)f.encounter()).run!=run())continue;}
            else if(!(f.encounter() instanceof Native950AminishiMasuta.Water)||((Native950AminishiMasuta.Water)f.encounter()).owner!=masuta||((Native950AminishiMasuta.Water)f.encounter()).attempt!=masuta.generation)continue;
            living.add(n);
        }return living.size();
    }
    void defeated(){
        if(seiryu!=null||!live()||!fight().npc().isDead()||Native950AchievementImpact.failed(fight()))return;
        Set<Player> recipients=eligible();int remaining=livingAdds();
        Native950AchievementAminishiSpeed.completed(run(),fight(),index(),guardian!=null?guardian.start:masuta.start,recipients);
        for(Player p:recipients){
            if(guardian!=null){if(members.get(key(p)).spouts>=10)Native950AchievementEvents.mark(p,1461,0);
                if(!flameDamage)Native950AchievementEvents.mark(p,1462,0);if(remaining==10)Native950AchievementEvents.mark(p,1463,0);
                if(!spoutHit)Native950AchievementEvents.mark(p,3877,0);
            }else{int calm=masuta.calm.getOrDefault(p,0);if(calm==0)Native950AchievementEvents.mark(p,1478,0);
                if(calm>=13)Native950AchievementEvents.mark(p,1479,0);if(remaining>=7)Native950AchievementEvents.mark(p,1480,0);}
        }
    }
    /** Wiki explicitly permits a successfully consumed fishy treat for the ten-hit task only. */
    void treated(Player p){if(!live()||guardian==null||fight().npc().isDead())return;observe();Member m=members.get(key(p));
        if(m!=null&&!m.invalid&&m.player==p&&m.channel==p.getRealChannel()&&present(p)&&m.spouts>=10&&Native950QuestRegistry.status(p,224)==2)
            Native950AchievementEvents.mark(p,1461,0);
    }
}

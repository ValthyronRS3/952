package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Wiki36999454: each player must actually be carried into all four walls in one winning attempt. */
final class Native950AchievementKalphiteWalls {
    private static final class Member {
        final Player player;final Channel channel;boolean invalid;int walls;
        Native950ForceMovement.Plan pending;int side;long generation;
        Member(Player p){player=p;channel=p.getRealChannel();}
    }
    private final Native950BKalphiteKingEncounter owner;
    private final Map<String,Member> members=new HashMap<>();
    Native950AchievementKalphiteWalls(Native950BKalphiteKingEncounter owner){this.owner=owner;}
    private boolean present(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950BossInstances.of(p)==owner.fight.battle().session()
        &&owner.fight.battle().arena().contains(p);}
    private boolean live(){return owner.fight!=null&&owner.fight.encounter()==owner&&!owner.fight.battle().closed()
        &&!owner.fight.battle().practice()&&!owner.fight.npc().isDead()&&Native950BossBattle.of(owner.fight.npc())==owner.fight.battle();}
    private Member member(Player p){String key=p.getUsername().toLowerCase(Locale.ROOT);Member m=members.get(key);
        if(m==null){m=new Member(p);members.put(key,m);}if(m.player!=p||m.channel!=p.getRealChannel()||!present(p))m.invalid=true;return m;}
    void observe(){for(Member m:members.values())if(!present(m.player)||m.channel!=m.player.getRealChannel())m.invalid=true;}
    void left(Player p,Native950BossFight.Leave why){if(p==null)return;Member m=members.get(p.getUsername().toLowerCase(Locale.ROOT));if(m==null)return;
        WorldTile next=p.getNextWorldTile();if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT||!present(p)
            ||next!=null&&!owner.fight.battle().arena().contains(next)){m.invalid=true;m.pending=null;}}
    void charged(Player p,Native950BossFight.Result hit,Native950ForceMovement.Plan plan,int dx,int dy){
        if(!live()||p==null||hit==null||!hit.applied()||hit.missed()||plan==null||plan!=p.getNextNative950ForceMovement()
            ||Math.abs(dx)+Math.abs(dy)!=1||!present(p))return;
        WorldTile destination=plan.finalTile(),beyond=destination.transform(dx,dy,0);
        // Cache950's arena is solid at the external boundary. A short charge that stops in open floor does not count.
        if(!owner.fight.battle().arena().contains(destination)||!Native950BossAreas.floorFree(destination,1)
            ||Native950BossAreas.floorFree(beyond,1))return;
        Member m=member(p);if(m.invalid)return;m.pending=plan;m.generation=p.getNative950ForceMaskGeneration();m.side=dy>0?1:dx>0?2:dy<0?4:8;
    }
    static void arrived(Player p,Native950ForceMovement.Plan plan){
        if(plan==null)return;
        Native950BossInstances.Session s=p==null?null:Native950BossInstances.of(p);
        if(s==null||!Native950BKalphiteKing.KEY.equals(s.key())||s.battle()==null)return;
        for(NPC n:s.battle().npcs()){
            Native950BossFight f=s.battle().fight(n);if(f==null||!(f.encounter() instanceof Native950BKalphiteKingEncounter))continue;
            Native950BKalphiteKingEncounter owner=(Native950BKalphiteKingEncounter)f.encounter();Native950AchievementKalphiteWalls trace=owner.walls;
            Member m=trace.members.get(p.getUsername().toLowerCase(Locale.ROOT));
            if(m==null||m.player!=p||m.pending!=plan||m.generation==0||m.generation!=p.getNative950ForceArrivalGeneration())continue;m.pending=null;trace.observe();
            if(trace.live()&&!m.invalid&&m.channel==p.getRealChannel()&&trace.present(p)
                &&(plan.finalTile().matches(p)||plan.finalTile().matches(p.getNextWorldTile())))m.walls|=m.side;
        }
    }
    static void completed(Player p,Native950BossBattle b,NPC killed){
        if(p==null||b==null||b.closed()||b.practice()||b.startTick()<0||killed==null||!killed.isDead()
            ||b.key()==null||!Native950BKalphiteKing.KEY.equals(b.key().key)||Native950BossBattle.of(killed)!=b)return;
        Native950BossFight f=b.fight(killed);if(f==null||!(f.encounter() instanceof Native950BKalphiteKingEncounter)||Native950AchievementImpact.failed(f))return;
        Native950BKalphiteKingEncounter owner=(Native950BKalphiteKingEncounter)f.encounter();if(owner.fight!=f)return;
        Native950AchievementKalphiteWalls trace=owner.walls;trace.observe();Member m=trace.members.get(p.getUsername().toLowerCase(Locale.ROOT));
        if(m==null||m.player!=p||m.invalid||m.channel!=p.getRealChannel()||m.walls!=15||!trace.present(p)
            ||!Native950BossLoot.ranking(b,killed).containsKey(p))return;
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(1323);
        if(d==null||d.completion.size()!=1||d.completion.get(0).kind!=Native950AchievementDefinitions.Kind.VARBIT
            ||d.completion.get(0).target!=1||!Arrays.equals(d.completion.get(0).ids,new int[]{37138}))throw new IllegalStateException("Changed Kalphite wall achievement binding");
        Native950AchievementEvents.mark(p,1323,0);
    }
}

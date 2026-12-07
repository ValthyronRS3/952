package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Team mechanic failures remain latched throughout one Reef boss attempt, including departures. */
final class Native950AchievementReefMastery {
    private static final class Member {
        final Player player;final Channel channel;boolean invalid;
        Member(Player p){player=p;channel=p.getRealChannel();}
    }
    private final Native950ShadowReefBoss boss;
    private final Map<String,Member> members=new HashMap<>();
    private boolean active,breathHit,sweepHit,poisoned,riftDestroyed,holeExploded,fragmentAbsorbed,flameMismatch,handHealed,handIntercepted;
    private WorldTile firstFlame;
    Native950AchievementReefMastery(Native950ShadowReefBoss boss){this.boss=boss;}
    private static String key(Player p){return p.getUsername().toLowerCase(Locale.ROOT);}
    private boolean live(){return active&&boss.started&&!boss.done&&!boss.run.battle.closed()&&!boss.run.battle.practice();}
    private boolean present(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()
        &&Native950BossInstances.of(p)==boss.run.session&&boss.arena(boss.f).contains(p);}
    private Member member(Player p){Member m=members.get(key(p));if(m==null){m=new Member(p);members.put(key(p),m);}if(m.player!=p||m.channel!=p.getRealChannel()||!present(p))m.invalid=true;return m;}
    void begin(){clear();active=!boss.run.progress.story&&!boss.run.battle.practice();observe();}
    void clear(){active=false;members.clear();breathHit=sweepHit=poisoned=riftDestroyed=holeExploded=fragmentAbsorbed=flameMismatch=handHealed=handIntercepted=false;firstFlame=null;}
    void observe(){if(!active)return;for(Member m:members.values())if(!present(m.player))m.invalid=true;for(Player p:boss.players())member(p);}
    void left(Player p,Native950BossFight.Leave why){if(!active||p==null)return;WorldTile next=p.getNextWorldTile();if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT||!present(p)||next!=null&&!boss.arena(boss.f).contains(next))member(p).invalid=true;}
    void hit(int task,Native950BossFight.Result result){if(live()&&result!=null&&result.applied()&&!result.missed()){if(task==3903)breathHit=true;else if(task==3904)sweepHit=true;}}
    static void weaponPoison(NPC npc){
        Native950BossFight f=npc==null?null:Native950BossCombat.fight(npc);
        if(f==null||!(f.encounter() instanceof Native950ShadowReefLeviathan))return;
        Native950ShadowReefLeviathan e=(Native950ShadowReefLeviathan)f.encounter();
        if(e.mastery.live()&&f==e.f&&Native950BossBattle.of(npc)==e.run.battle)e.mastery.poisoned=true;
    }
    void riftDied(Native950BossFight f){if(live()&&boss instanceof Native950ShadowReefTaraket&&f!=null&&f.npc().isDead()
        &&Native950BossBattle.of(f.npc())==boss.run.battle&&((Native950ShadowReefTaraket)boss).rifts.containsKey(f.npc()))riftDestroyed=true;}
    void holeExploded(NPC n){if(live()&&boss instanceof Native950ShadowReefAmbassador&&n!=null&&!n.isDead()&&!n.hasFinished()
        &&Native950BossBattle.of(n)==boss.run.battle&&((Native950ShadowReefAmbassador)boss).holes.containsKey(n))holeExploded=true;}
    void absorbed(int count){if(live()&&count>0)fragmentAbsorbed=true;}
    void flamePlaced(WorldTile at){if(!live()||at==null)return;if(firstFlame==null)firstFlame=new WorldTile(at);else if(!firstFlame.matches(at))flameMismatch=true;}
    void healed(int before,int after){if(live()&&after>before)handHealed=true;}
    void intercepted(){if(live())handIntercepted=true;}
    void defeated(Set<Player> candidates){
        if(!live())return;observe();
        for(Player p:candidates){Member m=members.get(key(p));if(m==null||m.invalid||m.player!=p||m.channel!=p.getRealChannel()||!present(p))continue;
            if(boss instanceof Native950ShadowReefLeviathan){if(!breathHit)Native950AchievementEvents.mark(p,3903,0);if(!sweepHit)Native950AchievementEvents.mark(p,3904,0);if(!poisoned)Native950AchievementEvents.mark(p,3905,0);}
            else if(boss instanceof Native950ShadowReefTaraket){if(!riftDestroyed)Native950AchievementEvents.mark(p,3908,0);}
            else if(boss instanceof Native950ShadowReefAmbassador){if(!holeExploded)Native950AchievementEvents.mark(p,3913,0);if(!fragmentAbsorbed)Native950AchievementEvents.mark(p,3914,0);
                if(firstFlame!=null&&!flameMismatch)Native950AchievementEvents.mark(p,3915,0);if(!handHealed)Native950AchievementEvents.mark(p,3916,0);if(!handIntercepted)Native950AchievementEvents.mark(p,3917,0);}
        }
        active=false;
    }
}

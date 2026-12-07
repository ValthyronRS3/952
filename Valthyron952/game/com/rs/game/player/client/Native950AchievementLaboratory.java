package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Actual encounter receipts; all partial evidence belongs to one attempt and is never saved. */
final class Native950AchievementLaboratory {
    private static final class Member {
        final Player player;final Channel channel;boolean invalid,shadowfire,dive,vortex,unprayed;int spires;
        Member(Player p){player=p;channel=p.getRealChannel();}
    }
    private final Native950LaboratoryBoss boss;
    private final Map<String,Member> members=new HashMap<>();
    private final Set<Native950LaboratoryVerak.Energy> energy=Collections.newSetFromMap(new IdentityHashMap<Native950LaboratoryVerak.Energy,Boolean>());
    private final Set<Native950LaboratoryVerak.Energy> absorbed=Collections.newSetFromMap(new IdentityHashMap<Native950LaboratoryVerak.Energy,Boolean>());
    private final Set<Native950LaboratoryVerak.Energy> dispersed=Collections.newSetFromMap(new IdentityHashMap<Native950LaboratoryVerak.Energy,Boolean>());
    private final Set<NPC> wave=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>()),deadHands=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
    private final Set<Player> handContributors=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    private boolean active,handAwarded,stabilised,pulsarKilled,grasped,sharded;private long rainDamage,firstHand=-1;
    Native950AchievementLaboratory(Native950LaboratoryBoss boss){this.boss=boss;}
    private static String key(Player p){return p.getUsername().toLowerCase(Locale.ROOT);}
    private boolean present(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()
        &&Native950BossInstances.of(p)==boss.run.session&&boss.arena(boss.f).contains(p);}
    private Member member(Player p){Member m=members.get(key(p));if(m==null){m=new Member(p);members.put(key(p),m);}if(m.player!=p||m.channel!=p.getRealChannel()||!present(p))m.invalid=true;return m;}
    void begin(){clear();active=!boss.run.battle.practice();observe();}
    void clear(){active=false;members.clear();energy.clear();absorbed.clear();dispersed.clear();wave.clear();deadHands.clear();handContributors.clear();rainDamage=0;firstHand=-1;handAwarded=false;stabilised=pulsarKilled=grasped=sharded=false;}
    void observe(){if(!active)return;for(Member m:members.values())if(!present(m.player))m.invalid=true;for(Player p:boss.players())member(p);}
    void left(Player p,Native950BossFight.Leave why){if(!active||p==null)return;WorldTile next=p.getNextWorldTile();if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT||!present(p)||next!=null&&!boss.arena(boss.f).contains(next))member(p).invalid=true;}
    private Set<Player> eligible(Collection<Player> candidates){observe();Set<Player> result=new LinkedHashSet<>();for(Player p:candidates){Member m=members.get(key(p));if(m!=null&&!m.invalid&&m.player==p&&m.channel==p.getRealChannel()&&present(p))result.add(p);}return result;}
    Native950BossFight.Result impact(Player p,int task,Native950BossAttack attack){
        return Native950AchievementImpact.resolve(boss.f,()->{
            Native950BossFight.Result result=boss.f.hit(p,attack);
            if(task==1521)rain(result);else if(task==1552)shadowfire(p,result);else hit(p,task,result);
            return result;
        });
    }
    void rain(Native950BossFight.Result result){if(active&&result!=null&&result.applied()&&!result.missed())rainDamage=Math.min(10001,rainDamage+Math.max(0,result.lifePoints()));}
    void shadowfire(Player p,Native950BossFight.Result result){if(active&&p!=null&&result!=null&&result.applied()&&!result.missed()&&result.lifePoints()>0)member(p).shadowfire=true;}
    void stabilised(NPC star){
        if(!active||!(boss instanceof Native950LaboratoryAstellarn)||star==null)return;
        Native950LaboratoryAstellarn a=(Native950LaboratoryAstellarn)boss;
        if(a.started&&!a.done&&a.stars.containsKey(star)&&!star.isDead()&&!star.hasFinished()&&Native950BossBattle.of(star)==a.run.battle
            &&a.holeTile!=null&&star.withinDistance(a.holeTile,1))stabilised=true;
    }
    void pulsarDied(Native950BossFight fight){
        if(active&&boss instanceof Native950LaboratoryAstellarn&&boss.started&&!boss.done&&fight!=null&&fight.npc().isDead()
            &&Native950BossBattle.of(fight.npc())==boss.run.battle&&((Native950LaboratoryAstellarn)boss).pulsars.containsKey(fight.npc()))pulsarKilled=true;
    }
    void hit(Player p,int task,Native950BossFight.Result result){
        if(!active||p==null||result==null||!result.applied()||result.missed())return;
        // These four mastery descriptions say "hit", including an accepted hit reduced to zero.
        if(task==3892)member(p).dive=true;else if(task==3893)member(p).vortex=true;
        else if(task==3899)grasped=true;else if(task==3900)sharded=true;
    }
    static void spireLanded(Native950BossFight fight,Player p,String attack,Native950BossFight.Result result,boolean protectedAtImpact){
        if(fight==null||!(fight.encounter() instanceof Native950LaboratoryVerak)||!"Magma spire".equals(attack)||result==null||!result.applied()||result.missed())return;
        Native950LaboratoryVerak v=(Native950LaboratoryVerak)fight.encounter();Native950AchievementLaboratory t=v.achievement;
        if(t.active&&v.started&&!v.done&&fight==v.f&&Native950BossBattle.of(fight.npc())==v.run.battle){
            Member m=t.member(p);m.spires++;if(!protectedAtImpact)m.unprayed=true;
        }
    }
    void created(Native950LaboratoryVerak.Energy e){if(active)energy.add(e);}
    void absorbed(Native950LaboratoryVerak.Energy e){if(active&&energy.contains(e))absorbed.add(e);}
    void dispersed(Native950LaboratoryVerak.Energy e){if(active&&absorbed.contains(e))dispersed.add(e);}
    void hands(Collection<NPC> hands){if(!active)return;wave.clear();wave.addAll(hands);deadHands.clear();handContributors.clear();firstHand=-1;handAwarded=false;}
    static void backhand(Native950BossFight hand,Player p,String ability,int actual){
        if(actual<=0||p==null||!"Backhand".equals(ability)||hand==null||!(hand.encounter() instanceof Native950LaboratoryDragon.Hand))return;
        Native950AbilityBook.Ability row=Native950AbilityBook.byRow(Native950AbilityBook.MELEE,3);
        if(row==null||row.struct!=14682||!row.name.equals(ability))return;
        Native950LaboratoryDragon d=((Native950LaboratoryDragon.Hand)hand.encounter()).owner();Native950AchievementLaboratory t=d.achievement;
        if(!t.active||!d.started||d.done||d.phase!=2||d.run.battle.closed()||d.run.battle.practice()||hand.battle()!=d.run.battle||Native950BossBattle.of(hand.npc())!=d.run.battle
            ||!t.wave.contains(hand.npc())||t.deadHands.contains(hand.npc())||!d.hands.contains(hand.npc())||hand.npc().hasFinished()||hand.state()==Native950BossFight.State.DYING||hand.state()==Native950BossFight.State.HIDDEN)return;
        // This is after actual HP loss, before npcDied: a successful lethal Backhand also qualifies.
        // Admission remains the cache-pinned level31 Backhand gate (current Wiki lists level15).
        Member m=t.member(p);if(!m.invalid&&t.present(p))Native950AchievementEvents.mark(p,1551,0);
    }
    void handDied(Native950BossFight hand){
        if(!active||handAwarded||!(boss instanceof Native950LaboratoryDragon)||!boss.started||boss.done||boss.run.battle.closed()||boss.run.battle.practice()
            ||((Native950LaboratoryDragon)boss).phase!=2||wave.size()!=4||!wave.contains(hand.npc())||!hand.npc().isDead()||Native950BossBattle.of(hand.npc())!=boss.run.battle||!deadHands.add(hand.npc()))return;
        if(firstHand<0)firstHand=hand.now();handContributors.addAll(Native950BossLoot.ranking(boss.run.battle,hand.npc()).keySet());
        if(deadHands.size()==4&&hand.now()>=firstHand&&(hand.now()-firstHand)*600L<=10000L){
            handContributors.addAll(Native950BossLoot.ranking(boss.run.battle,boss.f.npc()).keySet());
            for(Player p:eligible(handContributors))Native950AchievementEvents.mark(p,1550,0);handAwarded=true;
        }
    }
    void defeated(Set<Player> candidates){
        if(!active||boss.run.progress.story)return;Set<Player> ps=eligible(candidates);
        if(boss instanceof Native950LaboratoryAstellarn){
            Native950LaboratoryAstellarn a=(Native950LaboratoryAstellarn)boss;int live=0;
            for(Map.Entry<NPC,Long> row:a.pulsars.entrySet())if(!row.getKey().isDead()&&!row.getKey().hasFinished()&&Native950BossBattle.of(row.getKey())==boss.run.battle&&row.getValue()>boss.f.now())live++;
            for(Player p:ps){if(live>=2)Native950AchievementEvents.mark(p,1520,0);if(rainDamage<=10000)Native950AchievementEvents.mark(p,1521,0);if(!stabilised)Native950AchievementEvents.mark(p,3888,0);if(!pulsarKilled)Native950AchievementEvents.mark(p,3889,0);}
        }else if(boss instanceof Native950LaboratoryVerak){
            for(Player p:ps){if(!absorbed.isEmpty()&&dispersed.isEmpty())Native950AchievementEvents.mark(p,1535,0);if(!energy.isEmpty()&&dispersed.size()==energy.size())Native950AchievementEvents.mark(p,1536,0);Member m=members.get(key(p));if(!m.dive)Native950AchievementEvents.mark(p,3892,0);if(!m.vortex)Native950AchievementEvents.mark(p,3893,0);if(m.spires>0&&!m.unprayed)Native950AchievementEvents.mark(p,3894,0);}
        }else if(boss instanceof Native950LaboratoryDragon){for(Player p:ps){if(!members.get(key(p)).shadowfire)Native950AchievementEvents.mark(p,1552,0);if(!grasped)Native950AchievementEvents.mark(p,3899,0);if(!sharded)Native950AchievementEvents.mark(p,3900,0);}}
    }
}

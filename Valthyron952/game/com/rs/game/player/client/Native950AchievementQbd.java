package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** QBD attempt evidence; only completed waves and accepted kill credit can award. */
final class Native950AchievementQbd {
    static final class Trace {
        int worms,safeWaves,royalPhases;
        boolean started,royalOnly=true,wavesAwarded;
        boolean fullTimeStop,cancelledTimeStop,cloudSoul,firewallHit;
        final Set<NPC> deadWorms=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
        final List<Volley> volleys=new ArrayList<Volley>();
    }
    static final class Volley {
        final int total;int ended;
        final List<Native950BQueenBlackDragonEncounter.Wall> walls=new ArrayList<Native950BQueenBlackDragonEncounter.Wall>();
        Volley(int total){this.total=total;}
    }
    static boolean royal(int id){return id==24338||id==36633;}
    static void equipment(Native950BQueenBlackDragonEncounter e,Player p){
        if(e.achievement.started&&!royal(p.getEquipment().getWeaponId()))e.achievement.royalOnly=false;
    }
    static void incoming(Native950BQueenBlackDragonEncounter e,Native950BossFight.Incoming hit){
        if(hit.source()==null||hit.npcSource()!=null||hit.lifePoints()<=0)return;
        if(hit.kind()!=Native950BossFight.Kind.BASIC&&hit.kind()!=Native950BossFight.Kind.ABILITY&&hit.kind()!=Native950BossFight.Kind.DOT)return;
        Trace t=e.achievement;t.started=true;
        if(hit.style()!=1||!royal(hit.weaponId()))t.royalOnly=false;
        else t.royalPhases|=1<<(e.phase-1);
    }
    static void worm(Native950BQueenBlackDragonEncounter e,Native950BossFight f,Player credited){
        if(credited==null||e.complete||e.battle.closed()||e.battle.practice()||!f.npc().isDead()
                ||f.battle()!=e.battle||!e.battle.roster().members().contains(credited))return;
        if(e.achievement.deadWorms.add(f.npc()))e.achievement.worms=Math.min(30,e.achievement.worms+1);
    }
    static void waves(Native950BQueenBlackDragonEncounter e,Player p){
        if(e.complete||e.battle.closed()||p.isDead()||e.player()!=p)return;
        Trace t=e.achievement;
        for(Volley v:new ArrayList<Volley>(t.volleys)){
            if(v.ended!=v.total)continue;
            boolean pending=false;for(Native950BQueenBlackDragonEncounter.Wall w:v.walls)if(w.pending>0)pending=true;
            if(pending)continue;
            for(Native950BQueenBlackDragonEncounter.Wall w:v.walls)if(!w.damaged)t.safeWaves=Math.min(20,t.safeWaves+1);
            t.volleys.remove(v);
        }
        if(t.safeWaves>=20&&!t.wavesAwarded&&!e.battle.practice()){
            Native950AchievementEvents.mark(p,1383,0);t.wavesAwarded=true;
        }
    }
    static void completed(Player p,Native950BossBattle b,NPC queen){
        if(b==null||b.closed()||b.practice()||queen==null||!Native950BQueenBlackDragon.KEY.equals(b.key().key))return;
        Native950BossFight f=b.fight(queen);if(f==null||!(f.encounter() instanceof Native950BQueenBlackDragonEncounter))return;
        Native950BQueenBlackDragonEncounter e=(Native950BQueenBlackDragonEncounter)f.encounter();
        if(!e.complete||e.phase!=4||b.startTick()<0)return;
        Trace t=e.achievement;
        if(t.worms>=30)Native950AchievementEvents.mark(p,1382,0);
        if(t.fullTimeStop)Native950AchievementEvents.mark(p,3774,0);
        if(t.cloudSoul)Native950AchievementEvents.mark(p,3775,0);
        if(t.cancelledTimeStop)Native950AchievementEvents.mark(p,3776,0);
        if(!t.firewallHit)Native950AchievementEvents.mark(p,3777,0);
        if(t.started&&t.royalOnly&&t.royalPhases==15&&royal(p.getEquipment().getWeaponId()))Native950AchievementEvents.mark(p,1384,0);
    }
    /** Wiki36675347: expiry alone is insufficient; all stored hits must have resolved and been survived. */
    static void survivedTimeStop(Native950BQueenBlackDragonEncounter e,Player p,Trace attempt){
        if(e.achievement==attempt&&!e.complete&&!e.battle.closed()&&e.player()==p&&!p.isDead()&&e.heldHits.isEmpty())attempt.fullTimeStop=true;
    }
    /** Actual soul deaths only. Cleanup/retirement never invokes the lethal receipt. */
    static void soulDied(Native950BQueenBlackDragonEncounter.Soul soul,Native950BossFight f){
        Native950BQueenBlackDragonEncounter e=soul.owner;
        if(!soul.lethalHit||e.complete||e.battle.closed()||!f.npc().isDead()||f.battle()!=e.battle
                ||Native950BossBattle.of(f.npc())!=e.battle||e.player()==null)return;
        if(e.caster==f.npc()&&e.stopCharge>=0&&e.stopUntil<0)e.achievement.cancelledTimeStop=true;
        // Wiki36675856 explicitly permits the Queen's life siphon as well as chaos clouds.
        if(!soul.queenLethal||soul.otherNpcDamage)return;
        if(f.npc().getReceivedDamage()!=null)for(Integer damage:f.npc().getReceivedDamage().values())if(damage!=null&&damage>0)return;
        e.achievement.cloudSoul=true;
    }
    private Native950AchievementQbd(){}
}

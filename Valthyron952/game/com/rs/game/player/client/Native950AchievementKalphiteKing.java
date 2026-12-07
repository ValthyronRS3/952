package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/** Wiki36901160-63: team-wide failed mechanics, awarded only by accepted native kill credit. */
final class Native950AchievementKalphiteKing {
    static final class Trace {boolean beetleDeath,bomb,charge,burrow;}
    static void landed(Native950BossFight f,Player p,Native950BossAttack attack,Native950BossFight.Result result){
        if(f==null||p==null||attack==null||result==null||!result.applied()||result.missed()
                ||!(f.encounter() instanceof Native950BKalphiteKingEncounter))return;
        Native950BKalphiteKingEncounter e=(Native950BKalphiteKingEncounter)f.encounter();
        if(e.fight!=f||f.battle()==null||f.battle().closed()||Native950BossBattle.of(f.npc())!=f.battle())return;
        Trace t=e.achievement;String name=attack.name();
        if("Beetlejuice".equals(name)){if(result.killed())t.beetleDeath=true;}
        else if("Wrack".equals(name)||"Combust".equals(name)||"Wild Magic".equals(name))t.bomb=true;
        else if("Charge".equals(name)||"Wall impale".equals(name))t.charge=true;
        else if("Dig".equals(name))t.burrow=true;
    }
    static void completed(Player p,Native950BossBattle b,NPC killed){
        Native950AchievementKalphiteWalls.completed(p,b,killed);
        if(p==null||b==null||b.closed()||b.practice()||b.startTick()<0||killed==null||!killed.isDead()
                ||b.key()==null||!Native950BKalphiteKing.KEY.equals(b.key().key)||Native950BossBattle.of(killed)!=b
                ||!b.partyAtMost(p,4))return;
        Native950BossFight f=b.fight(killed);
        if(f==null||!(f.encounter() instanceof Native950BKalphiteKingEncounter))return;
        Trace t=((Native950BKalphiteKingEncounter)f.encounter()).achievement;
        if(!t.beetleDeath)Native950AchievementEvents.mark(p,3721,0);
        if(!t.bomb)Native950AchievementEvents.mark(p,3722,0);
        if(!t.charge)Native950AchievementEvents.mark(p,3723,0);
        if(!t.burrow)Native950AchievementEvents.mark(p,3724,0);
    }
    private Native950AchievementKalphiteKing(){}
}

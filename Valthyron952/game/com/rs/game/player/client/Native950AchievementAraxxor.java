package com.rs.game.player.client;

import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.*;

/** Attempt evidence survives phase changes and is awarded only by accepted Araxxi kill credit. */
final class Native950AchievementAraxxor {
    static final class Trace {
        boolean started,cleaveHit,lightEntered,darknessFinished;
        int acidRemaining=-1,acidTotal;
        final Map<Player,Boolean> bronze=new IdentityHashMap<Player,Boolean>();
        final Set<Player> wrongPrayer=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        final Set<Player> phaseFourAutos=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        void acid(int remaining,boolean duo){acidRemaining=remaining;acidTotal=duo?200:100;}
        boolean dry(){return acidRemaining>=0&&acidTotal>0&&acidRemaining*100L>=acidTotal*40L;}
        boolean washed(){return acidRemaining>=0&&acidTotal>0&&acidRemaining*100L<=acidTotal*10L;}
    }
    static Native950BAraxxorEncounter encounter(Native950BossBattle b){
        if(b==null||b.closed())return null;Object state=b.state(Object.class);
        return state instanceof Native950BAraxxorEncounter?(Native950BAraxxorEncounter)state:null;
    }
    static void started(Native950BossBattle b){
        Native950BAraxxorEncounter e=encounter(b);if(e==null)return;
        e.achievement.started=true;
        for(Player p:b.roster().members())e.achievement.bronze.put(p,bronze(p));
        for(Player p:b.participants().keySet())e.achievement.bronze.put(p,bronze(p));
    }
    static boolean bronzeWeapon(int id){
        switch(id){
            case 800:case 806:case 812:case 825:case 831:case 864:case 870:
            case 1205:case 1221:case 1237:case 1251:case 1265:case 1277:case 1291:
            case 1307:case 1321:case 1337:case 1351:case 1375:case 1422:case 3095:
            case 3170:case 3190:case 5628:case 5635:case 5642:case 5648:case 5654:
            case 5661:case 5670:case 5688:case 5704:case 5718:case 9174:
            case 11367:case 11379:case 11381:case 11382:case 11384:case 25919:return true;
            default:return false;
        }
    }
    static boolean bronze(Player p){
        int head=p.getEquipment().getHatId(),body=p.getEquipment().getChestId(),legs=p.getEquipment().getLegsId();
        return (head==1155||head==1139)&&(body==1117||body==1103)&&(legs==1075||legs==1087)&&bronzeWeapon(p.getEquipment().getWeaponId());
    }
    static void equipment(Player p){
        if(p==null||!p.isNative950())return;
        Native950BAraxxorEncounter e=encounter(Native950BossBattle.ofMember(p));
        if(e!=null&&e.achievement.started&&Boolean.TRUE.equals(e.achievement.bronze.get(p))&&!bronze(p))e.achievement.bronze.put(p,false);
    }
    static void landed(Native950BossBattle b,Player p,Native950BossAttack attack,boolean missed){
        Native950BAraxxorEncounter e=encounter(b);if(e==null||!e.achievement.started||e.complete)return;
        if(!missed&&"Cleave".equals(attack.name()))e.achievement.cleaveHit=true;
        if(e.phase==4&&"Araxyte auto".equals(attack.name())){
            e.achievement.phaseFourAutos.add(p);
            if(!Native950CombatPrayer.protecting(p,attack.type().ordinal()))e.achievement.wrongPrayer.add(p);
        }
    }
    static void phaseThree(Native950BAraxxorEncounter e){
        if(e.path==2)e.achievement.acid(e.acidLeft,e.duo());
        if(e.path==3)e.achievement.darknessFinished=true;
    }
    static void light(Native950BAraxxorEncounter e){
        if(e.phase==2&&e.path==3&&e.lightTile!=null)
            for(Player p:e.players())if(Native950BAraxxorEncounter.distance(p,e.lightTile)<=1)e.achievement.lightEntered=true;
    }
    static void completed(Player p,Native950BossBattle b){
        Native950BAraxxorEncounter e=encounter(b);
        if(p==null||e==null||!e.complete||e.phase!=4||!e.achievement.started||b.practice())return;
        Trace t=e.achievement;
        if(e.privateFight&&b.soloAttempt(p)&&Native950AchievementBossSpeed.privateSolo(b)&&Boolean.TRUE.equals(t.bronze.get(p))&&bronze(p))Native950AchievementEvents.mark(p,1248,0);
        if(!t.cleaveHit)Native950AchievementEvents.mark(p,3634,0);
        if(t.dry())Native950AchievementEvents.mark(p,3635,0);
        if(t.phaseFourAutos.contains(p)&&!t.wrongPrayer.contains(p))Native950AchievementEvents.mark(p,3636,0);
        if(t.washed())Native950AchievementEvents.mark(p,3638,0);
        if(t.darknessFinished&&!t.lightEntered)Native950AchievementEvents.mark(p,3639,0);
    }
    private Native950AchievementAraxxor(){}
}

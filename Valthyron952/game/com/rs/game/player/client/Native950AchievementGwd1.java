package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.item.Item;
import com.rs.game.WorldTile;
import com.rs.game.World;

/** Attempt-local observations; only the accepted boss reward path persists the resulting awards. */
final class Native950AchievementGwd1 {
    private static final Object TORNADO_PENDING=new Object(),TORNADO_OWNER=new Object();
    static final int SMASH=1,MAD=2,REFLECTION=4,VORTEX=8,CHARGE=16,SPIKE=32,LIGHTNING=64;
    static final class Trace {
        boolean started,weaponWorn,proselyteMissing,willowMissing,debilitatedSmash,sunshineLightning,tornadoMoved,allAboard;
        int failed,prayerSmashes,pushWalls;
        final int[] guards=new int[3];
        WorldTile lastPush;
    }
    private static Native950Gwd1Encounter.Family family(Native950BossBattle b){
        Object state=b==null?null:b.state(Object.class);
        return state instanceof Native950Gwd1Encounter.Family?(Native950Gwd1Encounter.Family)state:null;
    }
    static void started(Native950BossBattle b){
        Native950Gwd1Encounter.Family f=family(b);if(f==null)return;
        f.achievement.started=true;
        for(Player p:b.roster().members())equipment(f.achievement,p);
        for(Player p:b.participants().keySet())equipment(f.achievement,p);
    }
    static void reset(Native950BossBattle b){Native950Gwd1Encounter.Family f=family(b);if(f!=null)f.achievement=new Trace();}
    static void equipment(Player p){
        if(p==null||!p.isNative950())return;
        for(Native950BossBattle b:Native950BossBattle.live()){
            Native950Gwd1Encounter.Family f=family(b);
            if(f!=null&&f.achievement.started&&(b.roster().contains(p)||b.participants().containsKey(p)))equipment(f.achievement,p);
        }
    }
    static void equipment(Trace trace,Player p){
        if(p==null)return;
        if(id(p,Equipment.SLOT_WEAPON)>=0||id(p,Equipment.SLOT_SHIELD)>=0)trace.weaponWorn=true;
        int legs=id(p,Equipment.SLOT_LEGS);
        if(id(p,Equipment.SLOT_HAT)!=9672||id(p,Equipment.SLOT_CHEST)!=9674||(legs!=9676&&legs!=9678))trace.proselyteMissing=true;
        if(!willow(id(p,Equipment.SLOT_WEAPON)))trace.willowMissing=true;
    }
    static boolean willow(int id){return id==847||id==849||id==4600||id==6412||id==6414||id==10280||id==13541;}
    static void guardDied(Native950Gwd1Encounter.Family f,int role){if(role>=1&&role<=3)f.achievement.guards[role-1]=Math.min(2,f.achievement.guards[role-1]+1);}
    private static final class Push {
        final Native950Gwd1Encounter.Family family;final Trace trace;final Native950ForceMovement.Plan plan;final WorldTile origin;
        Push(Native950Gwd1Encounter.Family f,Native950ForceMovement.Plan plan,WorldTile origin){family=f;trace=f.achievement;this.plan=plan;this.origin=new WorldTile(origin);}
    }
    static void tornadoQueued(Native950Gwd1Encounter.Family f,Player p,WorldTile origin,Native950ForceMovement.Plan plan){
        if(plan!=null&&!plan.finalTile().matches(origin))p.getTemporaryAttributtes().put(TORNADO_PENDING,new Push(f,plan,origin));
    }
    static void forceArrived(Player p,Native950ForceMovement.Plan plan){
        Object pending=p.getTemporaryAttributtes().remove(TORNADO_PENDING);if(!(pending instanceof Push))return;
        Push push=(Push)pending;Trace t=push.trace;Native950BossBattle b=push.family.battle;
        if(push.plan!=plan||push.family.achievement!=t||b.closed()||p.isDead()||plan==null
                ||!plan.finalTile().matches(p)&&(p.getNextWorldTile()==null||!plan.finalTile().matches(p.getNextWorldTile())))return;
        if(t.lastPush==null||!t.lastPush.matches(push.origin)){t.pushWalls=walls(b,push.origin);t.allAboard=false;}
        t.tornadoMoved=true;t.lastPush=new WorldTile(plan.finalTile());
        if(t.pushWalls!=0&&(walls(b,t.lastPush)&~t.pushWalls)!=0)t.allAboard=true;
        p.getTemporaryAttributtes().put(TORNADO_OWNER,push);
    }
    static void moved(Player p){
        Object owner=p.getTemporaryAttributtes().get(TORNADO_OWNER);if(!(owner instanceof Push))return;
        Push push=(Push)owner;
        if(push.family.battle.closed()||push.family.achievement!=push.trace){p.getTemporaryAttributtes().remove(TORNADO_OWNER);return;}
        if(push.trace.lastPush!=null&&!push.trace.lastPush.matches(p)){push.trace.lastPush=null;push.trace.pushWalls=0;push.trace.allAboard=false;}
    }
    private static int walls(Native950BossBattle b,WorldTile tile){
        if(b.arena()==null||!b.arena().contains(tile))return 0;
        int mask=0;int[] dx={-1,1,0,0},dy={0,0,-1,1};
        for(int i=0;i<4;i++)if(!b.arena().contains(tile.transform(dx[i],dy[i],0))||!World.checkWalkStep(tile.getPlane(),tile.getX(),tile.getY(),dx[i],dy[i],1))mask|=1<<i;
        return mask;
    }
    private static int id(Player p,int slot){Item i=p.getEquipment().getItem(slot);return i==null?-1:i.getId();}
    static void landed(Native950BossBattle b,Native950BossFight fight,Player p,String name,boolean missed,int damage){
        Native950Gwd1Encounter.Family f=family(b);if(f==null||missed||name==null)return;
        Trace t=f.achievement;
        if(damage>0){
            if("Graardor smash!".equals(name)||"Falling rock".equals(name))t.failed|=SMASH;
            if("Graardor mad!".equals(name))t.failed|=MAD;
            if("Graardor protect! reflection".equals(name))t.failed|=REFLECTION;
            if("Prayer destruction".equals(name)&&fight!=null&&Native950DefensiveAbilities.debilitatedBy(p,fight.npc()))t.debilitatedSmash=true;
        }
        if("Whirlwind".equals(name))t.failed|=VORTEX;
        if("Charge".equals(name))t.failed|=CHARGE;
        if("Earth spike".equals(name))t.failed|=SPIKE;
        if("Lightning storm".equals(name))t.failed|=LIGHTNING;
    }
    static void completed(Player p,Native950BossBattle b){
        Native950Gwd1Encounter.Family f=family(b);
        if(f==null||!f.achievement.started||b.practice()||b.closed()||!b.soloAttempt(p)||!Native950AchievementBossSpeed.privateSolo(b))return;
        Trace t=f.achievement;equipment(t,p);
        switch(f.room.faction){
            case 0:
                if(!t.weaponWorn)award(p,1632);
                boolean guards=true;for(int i=1;i<4;i++)if(f.npcs[i]==null||!f.npcs[i].isDead())guards=false;
                if(guards)award(p,3935);
                if(b.hardMode()){clean(p,t,SMASH,3936);clean(p,t,MAD,3937);clean(p,t,REFLECTION,3938);}break;
            case 1:
                if(!t.proselyteMissing)award(p,1678);
                if(b.hardMode()){clean(p,t,LIGHTNING,3956);if(t.sunshineLightning)award(p,1677);}break;
            case 2:
                if(!t.tornadoMoved)award(p,3943);
                if(t.allAboard)award(p,1647);
                if(t.guards[0]>=2&&t.guards[1]>=2&&t.guards[2]>=2)award(p,1648);
                if(b.hardMode())clean(p,t,VORTEX,3944);break;
            case 3:
                if(!t.willowMissing)award(p,1662);
                if(t.prayerSmashes>=3)award(p,1663);
                if(t.debilitatedSmash)award(p,3949);
                if(b.hardMode()){clean(p,t,CHARGE,3950);clean(p,t,SPIKE,3951);}break;
            default:break;
        }
    }
    private static void clean(Player p,Trace t,int flag,int task){if((t.failed&flag)==0)award(p,task);}
    private static void award(Player p,int task){Native950AchievementEvents.mark(p,task,0);}
    private Native950AchievementGwd1(){}
}

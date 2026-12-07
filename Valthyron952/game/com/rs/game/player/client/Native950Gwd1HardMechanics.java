package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Hard-mode state machines. Source gaps and legacy timing approximations are enumerated in bosses-gwd1-950.md. */
final class Native950Gwd1HardMechanics {
    private final Native950Gwd1Encounter.Family family;
    private int phase=1,special,lastSpecial=-1,autos,stormAutos,dx,dy;
    private long began,until,stormAt=-1;
    private WorldTile anchor;
    private final List<NPC> winds=new ArrayList<>();
    private final List<WorldTile> storms=new ArrayList<>();
    private final List<Rock> rocks=new ArrayList<>();
    private final Map<Player,Long> windDamage=new IdentityHashMap<>();
    private final Set<Player> charged=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    private Native950BossObjects.Handle spike;
    Native950Gwd1HardMechanics(Native950Gwd1Encounter.Family family){this.family=family;}
    int phase(){return phase;}int special(){return special;}
    boolean held(){return phase==0||phase==3||special!=0&&!(family.room.faction==3&&special==3);}
    void reset(Native950BossFight f){
        phase=1;special=0;lastSpecial=-1;autos=stormAutos=0;stormAt=-1;storms.clear();rocks.clear();charged.clear();windDamage.clear();
        if(spike!=null){spike.remove();spike=null;}for(NPC n:new ArrayList<>(winds))if(Native950BossBattle.of(n)==family.battle)family.battle.remove(n);winds.clear();
        f.setInvulnerable(false);f.setUntargetable(false);f.setRun(false);
        if(f.npc().getId()!=family.room.hard)f.transform(family.room.hard,false);f.heal(f.maxLifePoints());
        f.setDefences(Native950BossProfiles.defences(family.room.key,family.room.hard));
    }
    void died(Native950BossFight f){
        special=0;storms.clear();rocks.clear();if(spike!=null){spike.remove();spike=null;}
        for(NPC n:new ArrayList<>(winds))if(Native950BossBattle.of(n)==family.battle)family.battle.remove(n);winds.clear();
    }
    boolean tick(Native950BossFight f){
        if(f.npc().isDead())return true;long t=f.now();int god=family.room.faction;
        if(god==1){
            if(phase==0){if(t>=until){phase=2;autos=stormAutos=0;f.transform(17084,false);f.setInvulnerable(false);f.setNextAttack(3);}return true;}
            if(phase==3){if(f.npc().getId()!=17085){f.transform(17085,true);f.animate(10419);}
                if(t>=until){phase=2;f.transform(17084,true);f.heal(Math.max(0,25000-f.lifePoints()));f.say("This isn't over!");f.setNextAttack(3);}return true;}
            tickStorms(f);return false;
        }
        if(god==2){ensureWinds(f);tickWinds(f);}
        for(Iterator<Rock> it=rocks.iterator();it.hasNext();){Rock r=it.next();if(t<r.due)continue;for(Player p:f.eligible())if(p.withinDistance(r.tile,1))f.hit(p,typeless("Falling rock",600,1000));it.remove();}
        if(god==3&&spike!=null){WorldTile tile=spike.object();if(!spike.live()){spike=null;}else{
            if((t-began)%2==0)for(Player p:f.eligible())if(p.matches(tile))f.hit(p,typeless("Earth spike",900,1200));
            if(inside(f.npc(),tile))f.damageNpc(f.npc(),100+(int)(f.random().unit()*401),Hit.HitLook.REGULAR_DAMAGE);
        }}
        if(special==0)return false;
        long age=t-began;
        if(god==0){
            if(special==1&&age>0&&age<=10&&age%2==0){f.animate(17389);for(Player p:f.eligible())if(front(f,p,2))f.hit(p,typeless("Graardor mad!",2000,4000));}
            if(special==3){if(age==2)for(Player p:f.eligible())if(front(f,p,3))f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Graardor smash!").range(0,4000).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());
                if(age>=5&&age<=17&&age%2==1){int count=Math.min(32,4*Math.max(1,f.eligible().size()));for(int i=0;i<count;i++){WorldTile r=anchor.transform((int)(f.random().unit()*9)-4,(int)(f.random().unit()*11)-5,0);if(family.battle.arena().contains(r)&&Native950BossAreas.floorFree(r,1)){Native950BossPresentation.tileGraphic(r,3862);rocks.add(new Rock(r,t+2));}}}}
        }else if(god==2&&special==1){
            WorldTile center=family.battle.tile(new WorldTile(2829,5302,0));
            if(age<=6){step(f,center);if(age==1)f.say("Storms, align to me!");}
            else if(age==7)f.say("Feel the power of Armadyl!");
        }else if(god==3){
            if(special==1){if(age>=3){WorldTile next=f.npc().transform(dx,dy,0);if(!free(f,next)){f.animate(19852);finish(f);return true;}f.teleport(next);for(Player p:f.eligible())if(f.distance(p)<=1&&charged.add(p))f.hit(p,typeless("Charge",1000,4000));}}
            if(special==3){f.setRun(true);if(f.target()!=null){f.face(f.target());anchor=new WorldTile(f.target());}f.animate(19853);for(Player p:f.eligible())if(front(f,p,3))f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Enrage cleave").range(0,2500).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());}
        }
        if(t>=until)finish(f);return true;
    }
    boolean attack(Native950BossFight f){
        autos++;int god=family.room.faction;
        if(god==1){if(phase==2&&++stormAutos>= (stormAt<0?2:9)){stormAutos=0;storms(f);}return false;}
        if(god==2){if(autos%8==0){begin(f,1);return true;}return false;}
        if(f.random().unit()<(god==0?1.0/6:0.2)){int choice=(int)(f.random().unit()*3)+1;if(god==3){if(lastSpecial<0&&choice==3)choice=2;else if(choice==lastSpecial)choice=choice%3+1;}begin(f,choice);return true;}
        return false;
    }
    void begin(Native950BossFight f,int type){
        if(family.brain!=null){family.brain.beginSpecial(f,type);return;} // BOSSAUTH gwd1: Graardor/Zilyana/K'ril specials live in Native950BGwdGeneralEncounter
        special=type;lastSpecial=type;began=f.now();anchor=f.target()==null?new WorldTile(f.npc()):new WorldTile(f.target());f.npc().resetWalkSteps();int god=family.room.faction;
        if(god==0){until=began+(type==1?10:type==2?4:18);f.say(type==1?"Graardor mad!":type==2?"Graardor protect!":"Graardor smash!");f.animate(type==1?17389:type==2?19844:19843);if(type!=1)f.clearPlayerDots();}
        else if(god==2){until=began+14;f.setInvulnerable(true);f.animate(15531);}
        else {until=began+(type==1?20:type==2?10:8);if(type==1){charged.clear();dx=Integer.signum(anchor.getX()-f.npc().getX());dy=Integer.signum(anchor.getY()-f.npc().getY());if(dx==0&&dy==0)dy=1;f.setInvulnerable(true);f.animate(19851);f.say("Run, coward!");}
            else if(type==2){f.say("You cannot stand against Zamorakian might!");f.animate(19853);if(spike!=null)spike.remove();WorldTile source=family.battle.instance()==null?anchor:Native950BossAreas.sourceOf(family.battle.instance(),anchor);spike=family.battle.placeObject(83098,10,0,source,10);}
            else{f.say("Die in the name of Zamorak!");f.setRun(true);}}
        f.setNextAttack((int)(until-f.now())+f.profile().attackSpeed);
    }
    private void finish(Native950BossFight f){special=0;f.setInvulnerable(false);f.setRun(false);f.setNextAttack(f.profile().attackSpeed);}
    void incoming(Native950BossFight f,Native950BossFight.Incoming hit){
        if(family.room.faction==0){if(special==2&&f.now()-began>=2&&f.now()<until){double original=hit.lifePoints();hit.setLifePoints(original*.125);if(hit.source()!=null&&original>0)f.hit(hit.source(),Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Graardor protect! reflection").lifePoints((l,r)->original*.5).hardness(Native950BossAttack.Hardness.HARD).oversized().build());}
            else if(special==1)hit.setLifePoints(hit.lifePoints()*1.10);else if(special==3&&f.now()-began<=7)hit.setLifePoints(hit.lifePoints()*1.25);}
        if(family.room.faction==1&&phase==3&&!finisher(hit))hit.setLifePoints(0);
    }
    int lethal(Native950BossFight f,Native950BossFight.Incoming hit){
        if(family.room.faction!=1)return 0;if(phase==3)return finisher(hit)?0:10;
        if(phase==1){phase=0;until=f.now()+17;f.setInvulnerable(true);f.clearPlayerDots();f.animate(19876);}
        else if(phase==2){phase=3;until=f.now()+17;f.clearPlayerDots();}
        f.setNextAttack(17);return 10;
    }
    static boolean finisher(Native950BossFight.Incoming hit){if((hit.kind()!=Native950BossFight.Kind.ABILITY&&hit.kind()!=Native950BossFight.Kind.DOT)||hit.lifePoints()<=0||hit.ability()==null)return false;for(Native950AbilityBook.Ability a:Native950AbilityBook.all())if(a.kind==Native950AbilityBook.ULTIMATE&&a.name.equals(hit.ability()))return true;return false;}
    private void storms(Native950BossFight f){stormAt=f.now();storms.clear();for(int i=0;i<10;i++){WorldTile tile=f.npc().transform((int)(f.random().unit()*11)-5,(int)(f.random().unit()*11)-5,0);if(family.battle.arena().contains(tile)&&Native950BossAreas.floorFree(tile,1)&&!contains(storms,tile)){storms.add(tile);Native950BossPresentation.tileGraphic(tile,5019);}}}
    boolean lightningAt(Player p,long tick){return family.room.faction==1&&stormAt>=0&&tick-stormAt>=2&&tick-stormAt<=6&&contains(storms,p);}
    private void tickStorms(Native950BossFight f){if(stormAt<0||storms.isEmpty())return;long age=f.now()-stormAt;if(age>6){storms.clear();return;}if(age<2||age%2!=0)return;for(Player p:f.eligible())for(WorldTile tile:storms)if(p.matches(tile)){f.hit(p,typeless("Lightning storm",200,1700));break;}}
    private void ensureWinds(Native950BossFight f){if(!winds.isEmpty()||f.eligible().isEmpty())return;WorldTile center=new WorldTile(2829,5302,0);for(int i=0;i<2;i++)winds.add(family.battle.place(17096+i,center.transform(i==0?-3:3,0,0)));}
    private void tickWinds(Native950BossFight f){
        if(f.now()%2==0)for(int i=0;i<winds.size();i++){NPC n=winds.get(i);WorldTile to;
            if(special==1&&f.now()-began<=6)to=family.battle.tile(new WorldTile(2830,5303,0));
            else if(special==1){int direction=(i+(int)(began%4))%4;to=n.transform(direction==0?1:direction==1?-1:0,direction==2?1:direction==3?-1:0,0);}
            else to=n.transform((int)(f.random().unit()*3)-1,(int)(f.random().unit()*3)-1,0);
            WorldTile step=n.transform(Integer.signum(to.getX()-n.getX()),Integer.signum(to.getY()-n.getY()),0);if(family.battle.arena().contains(step)&&Native950BossAreas.floorFree(step,1))n.setNextWorldTile(step);
        }
        for(Player p:f.eligible()){Long next=windDamage.get(p);if(next!=null&&next>f.now())continue;for(NPC n:winds)if(p.withinDistance(n,1)){f.hit(p,typeless("Whirlwind",2100,3400));windDamage.put(p,f.now()+3);break;}}
    }
    private boolean free(Native950BossFight f,WorldTile tile){return family.battle.arena().contains(tile)&&Native950BossAreas.floorFree(tile,f.profile().size);}
    private void step(Native950BossFight f,WorldTile to){WorldTile next=f.npc().transform(Integer.signum(to.getX()-f.npc().getX()),Integer.signum(to.getY()-f.npc().getY()),0);if(free(f,next))f.teleport(next);}
    private boolean front(Native950BossFight f,Player p,int range){if(f.distance(p)>range)return false;int cx=f.npc().getCoordFaceX(f.npc().getSize()),cy=f.npc().getCoordFaceY(f.npc().getSize());return Native950MeleeAbilityExpansion.coneTile(anchor.getX()-cx,anchor.getY()-cy,p.getX()-cx,p.getY()-cy);}
    private static boolean inside(NPC n,WorldTile t){return n.getPlane()==t.getPlane()&&t.getX()>=n.getX()&&t.getY()>=n.getY()&&t.getX()<n.getX()+n.getSize()&&t.getY()<n.getY()+n.getSize();}
    private static boolean contains(List<WorldTile> a,WorldTile t){for(WorldTile x:a)if(x.matches(t))return true;return false;}
    private static Native950BossAttack typeless(String name,int min,int max){return Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name(name).range(min,max).hardness(Native950BossAttack.Hardness.HARD).build();}
    private static final class Rock {final WorldTile tile;final long due;Rock(WorldTile tile,long due){this.tile=tile;this.due=due;}}
}

package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Wiki Legiones/Strategies: expanding lightning, three health thresholds and six individual mechanics. */
final class Native950BLegionesEncounter implements Native950BossEncounter {
    static final String[][] CHAT={
        {"My power increases!","Nothing will stop my power!","You will not survive this!"},
        {"Cower in fear!","The onslaught continues!","A storm is coming!"},
        {"Rorarii, attack!","Attack, Gladius!","Capsarius! Heal me!"},
        {"You cannot hide forever!","There is no escape!","Embrace the Ascended!"},
        {"Behold! The Line of Ascension!","Come - be part of something greater!","You resist the Ascended?"},
        {"Your next step could be your last!","Yield. It is inevitable.","It is folly to stand against us!"}
    };
    final int lab;final Native950BossAttacks attacks=Native950BossAttacks.load("legiones");
    int phase,cycle,generation;long invulnerableUntil;
    final List<Bolt> bolts=new ArrayList<>();
    final Map<Long,Native950BossObjects.Handle> lineObjects=new HashMap<>();
    final Map<Player,Long> previousLine=new IdentityHashMap<>();
    final Map<NPC,Long> healedUntil=new IdentityHashMap<>();
    Native950BLegionesEncounter(int lab){this.lab=lab;}
    public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences("legiones",17149+lab));f.setRespawn(Native950BossFight.Respawn.NEVER);Native950BossHud.track(f.battle(),f.npc(),4937+lab);}
    static double distanceMultiplier(int distance){return Math.max(.1,1-.1*Math.max(0,distance-1));}
    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){
        if(hit.style()==0||hit.style()==2||hit.kind()==Native950BossFight.Kind.REFLECTED||hit.kind()==Native950BossFight.Kind.FAMILIAR&&hit.style()!=1||f.now()<invulnerableUntil){hit.setLifePoints(0);return;}
        WorldTile source=hit.npcSource()!=null?hit.npcSource():hit.source();
        if(source!=null)hit.setLifePoints(hit.lifePoints()*distanceMultiplier(Native950BKalphiteQueenEncounter.distance(f.npc(),source)));
        // The wiki does not publish the Capsarius defence multiplier; this implementation preserves its heal.
    }
    public boolean move(Native950BossFight f){if(f.target()!=null&&f.lineOfSight(f.target(),attacks.constant("range"))){f.face(f.target());return true;}return false;}
    public boolean tick(Native950BossFight f){
        Player p=f.target();if(p==null)return false;trackClick(p);
        boolean pulled=false;
        if(phase<3&&f.lifePoints()<(3-phase)*7500){ /* BOSSAUTH solak: strictly below 75/50/25% (Legiones/Strategies) */phase++;f.say(CHAT[lab][phase-1]);special(f,p);pulled=lab==3;}
        tickLines(f);tickBolts(f);
        // Quartus's arrival lightning owns this tick's animation/graphic. An ordinary attack here
        // would replace its warning and target the player's old, still-pending teleport tile.
        if(pulled){if(f.nextAttackTick()<=f.now())f.setNextAttack(1);return false;} /* BOSSAUTH solak: "an additional lightning attack ... on top of his regular attacks" */
        if(f.now()<f.nextAttackTick()||!f.lineOfSight(p,attacks.constant("range")))return false;
        f.setNextAttack(10);
        int lightningCount=lab==1?(phase==3?Integer.MAX_VALUE:2+phase):2;
        if(lab==5||cycle<lightningCount){cycle++;lightning(f,strikeTile(p,cycle%2==0));}
        else{cycle=0;f.animate(20260);f.graphic(3977);f.projectileHit(p,attack("Magic"),3978,Native950BossPresentation.Geometry.DEFAULT);}
        return false;
    }
    private Native950BossAttack attack(String name){Native950BossAttack original=attacks.attack(name);if(lab!=0||phase==0)return original;
        double multiplier=1+.1*phase;
        return Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name(name).range((int)Math.round(original.minLifePoints()*multiplier),(int)Math.round(original.maxLifePoints()*multiplier)).accuracy(original.accuracy()).prayer(.25).build();
    }
    void lightning(Native950BossFight f,WorldTile tile){
        f.animate(20260);f.graphic(3975);f.tileGraphic(tile,3974);
        bolts.add(new Bolt(tile,f.now()+attacks.constant("warningTicks"),lab==5?Integer.MAX_VALUE/3:1)); /* BOSSAUTH solak: Sextus bolts persist until a fourth replaces the eldest (Legio Sextus) */
        if(lab==5&&bolts.size()>attacks.constant("sextusBolts"))bolts.remove(0);
    }
    /**
     * BOSSAUTH solak (Legiones/Strategies 37191966): "The lightning attack will first strike the player's current spot and then
     * on the first spot that the player clicked on when moving from their initial spot." The first strike of a pair aims at the
     * player; the second at the destination of the first walk the player starts after it (the queued path's end), else the
     * player's tile.
     */
    WorldTile strikeFrom,clicked;
    /** {@code second}: the second lightning of a pair (the cycle's even casts: "perform this attack twice before using a magic auto-attack"). */
    WorldTile strikeTile(Player p,boolean second){WorldTile at=second&&clicked!=null?clicked:new WorldTile(p);strikeFrom=second?null:new WorldTile(p);clicked=null;return at;}
    void trackClick(Player p){if(strikeFrom==null||clicked!=null)return;Object[] last=null;java.util.Queue<Object[]> steps=p.getWalkSteps();if(steps!=null)for(Object[] s:steps)last=s;if(last!=null)clicked=new WorldTile((Integer)last[1],(Integer)last[2],p.getPlane());else if(!p.matches(strikeFrom))clicked=new WorldTile(p);}
    private void tickBolts(Native950BossFight f){
        Iterator<Bolt> it=bolts.iterator();while(it.hasNext()){
            Bolt bolt=it.next();long age=f.now()-bolt.start;if(age<0)continue;if(age>=bolt.cycles*3){it.remove();continue;}
            int radius=(int)(age%3);
            for(Player target:f.eligible()){
                int distance=Native950BKalphiteQueenEncounter.distance(target,bolt.tile);
                if(distance<=radius)f.hit(target,attack(distance==0?"Lightning centre":distance==1?"Lightning middle":"Lightning edge"));
            }
        }
    }
    private void special(Native950BossFight f,Player p){
        if(lab==2){int id=phase==1?17144:phase==2?17145:17146;for(int i=0;i<(phase==1?3:1);i++)f.battle().spawn(id,source(f,f.npc()),new Add(this,id));}
        else if(lab==3){
            WorldTile destination=null;for(int dx=-1;dx<=1&&destination==null;dx++)for(int dy=-1;dy<=1;dy++){
                if(dx==0&&dy==0)continue;WorldTile t=new WorldTile(f.npc().getX()+dx,f.npc().getY()+dy,f.npc().getPlane());
                if(f.battle().arena().contains(t)&&Native950BossAreas.floorFree(t,1)){destination=t;break;}}
            // Stop an earlier approach path so the queued player pull still lands beside Quartus.
            if(destination!=null){f.npc().resetWalkSteps();Native950OffensiveAbilities.cancelForWalking(p);f.relocate(p,destination,Native950BossFight.Relocate.TELEPORT);invulnerableUntil=f.now()+attacks.constant("quartusInvulnerability");lightning(f,destination);}
        }else if(lab==4)line(f,p,phase!=2);
    }
    private void line(Native950BossFight f,Player p,boolean horizontal){
        WorldTile at=source(f,p);int[] a=Native950BLegiones.LABS[lab];
        for(int coordinate=horizontal?a[10]:a[11];coordinate<=(horizontal?a[12]:a[13]);coordinate++){
            WorldTile src=Native950BLegiones.tile(horizontal?coordinate:at.getX(),horizontal?at.getY():coordinate),mapped=f.battle().tile(src);
            if(mapped==null||!Native950BossAreas.floorFree(mapped,1))continue;long key=tileKey(mapped);Native950BossObjects.Handle old=lineObjects.get(key);
            if(old==null)lineObjects.put(key,f.battle().placeObject(84675,4,horizontal?1:0,src,0));else old.replace(84676);
        }
    }
    private void tickLines(Native950BossFight f){
        for(Player p:f.eligible()){long tile=tileKey(p);Long before=previousLine.put(p,tile);if(lineObjects.containsKey(tile)&&(before==null||before.longValue()!=tile))f.hit(p,attacks.attack("Line"));}
    }
    WorldTile source(Native950BossFight f,WorldTile mapped){int[] a=Native950BLegiones.LABS[lab];WorldTile src=Native950BLegiones.tile(a[4],a[5]),origin=f.battle().tile(src);return Native950BLegiones.tile(mapped.getX()-origin.getX()+src.getX(),mapped.getY()-origin.getY()+src.getY());}
    static long tileKey(WorldTile t){return ((long)t.getPlane()<<32)|((long)t.getX()<<16)|t.getY();}
    void cleanup(Native950BossFight f){generation++;bolts.clear();for(Native950BossObjects.Handle h:lineObjects.values())h.remove();lineObjects.clear();previousLine.clear();healedUntil.clear();
        for(NPC n:f.battle().npcs())if(n!=f.npc()&&!n.isDead()){Native950BossFight add=f.battle().fight(n);if(add!=null)add.setRespawn(Native950BossFight.Respawn.NEVER);f.battle().kill(n,true);}}
    public void died(Native950BossFight f,Player credited){cleanup(f);Native950BossHud.untrack(f.battle(),f.npc());}
    public void reset(Native950BossFight f){cleanup(f);phase=0;cycle=0;invulnerableUntil=0;strikeFrom=null;clicked=null;f.setProfile(Native950BossProfiles.profile("legiones",17149+lab),false);f.battle().resetParticipants();}
    static final class Bolt {final WorldTile tile;final long start;final int cycles;Bolt(WorldTile t,long start,int cycles){tile=new WorldTile(t);this.start=start;this.cycles=cycles;}}
    static final class Add implements Native950BossEncounter {
        final Native950BLegionesEncounter owner;final int id;final Native950BossProfiles.Row row;
        Add(Native950BLegionesEncounter owner,int id){this.owner=owner;this.id=id;row=Native950BossProfiles.row("legiones",id);}
        public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences("legiones",id));f.setRespawn(Native950BossFight.Respawn.NEVER);}
        public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(hit.style()==0||hit.style()==2||hit.kind()==Native950BossFight.Kind.FAMILIAR&&hit.style()!=1)hit.setLifePoints(0);}
        public boolean tick(Native950BossFight f){
            if(f.now()<f.nextAttackTick())return false;
            if(id==17146){for(NPC target:f.battle().npcs())if(target.getId()!=17146&&!target.isDead()&&target.getMaxHitpoints()-target.getHitpoints()>=20&&Native950BKalphiteQueenEncounter.distance(f.npc(),target)<=7){f.setNextAttack(owner.attacks.constant("healingCadence"));f.animate(row.attackAnim);f.heal(target,100);return false;}}
            Player p=f.target();if(p==null||!f.lineOfSight(p,7))return false;f.setNextAttack(row.speedTicks);f.animate(row.attackAnim);
            f.projectileHit(p,Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name(row.form).range(0,row.maxLifePoints[2]).accuracy(Native950BossAttack.Accuracy.ROLL).prayer(.5).build(),3995,Native950BossPresentation.Geometry.DEFAULT);return false;
        }
    }
}

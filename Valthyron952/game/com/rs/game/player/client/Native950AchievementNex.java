package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/** Current Wiki3743-3750: owned phase receipts and the actual lethal tick, before delayed manual credit. */
final class Native950AchievementNex {
    private static final String DRAG="native950-achievement-nex-drag",SHADOW="native950-achievement-nex-shadow";
    static final class Trace {
        boolean shadowSmash,dragMoved,cold,shadowMoved,bloodFull,timed;
        long lethalTicks=-1;
        final java.util.Map<Player,Shadow> shadowOwners=new java.util.IdentityHashMap<Player,Shadow>();
    }
    private static final class Drag {
        final Native950NexEncounter owner;final Native950ForceMovement.Plan plan;final WorldTile origin;
        Drag(Native950NexEncounter e,Native950ForceMovement.Plan plan,WorldTile origin){owner=e;this.plan=plan;this.origin=new WorldTile(origin);}
    }
    static void dragQueued(Native950NexEncounter e,Player p,WorldTile from,Native950ForceMovement.Plan plan){
        if(plan!=null&&!plan.finalTile().matches(from))p.getTemporaryAttributtes().put(DRAG,new Drag(e,plan,from));
    }
    static void forceArrived(Player p,Native950ForceMovement.Plan plan){
        Object value=p.getTemporaryAttributtes().remove(DRAG);if(!(value instanceof Drag))return;
        Drag drag=(Drag)value;Native950NexEncounter e=drag.owner;
        if(drag.plan!=plan||plan==null||e.run.nex!=e||e.run.battle.closed()||p.isDead()
                ||Native950BossInstances.of(p)!=e.run.session||plan.finalTile().matches(drag.origin)
                ||!plan.finalTile().matches(p)&&(p.getNextWorldTile()==null||!plan.finalTile().matches(p.getNextWorldTile())))return;
        e.achievement.dragMoved=true;
    }
    private static final class Shadow {
        final Native950NexEncounter owner;final io.netty.channel.Channel channel;
        Shadow(Native950NexEncounter e,Player p){owner=e;channel=p.getRealChannel();}
    }
    static void shadowStarted(Native950NexEncounter e){
        for(Player p:e.run.players()){Shadow receipt=new Shadow(e,p);e.achievement.shadowOwners.put(p,receipt);p.getTemporaryAttributtes().put(SHADOW,receipt);}
    }
    static void shadowEnded(Native950NexEncounter e){
        for(java.util.Map.Entry<Player,Shadow> row:e.achievement.shadowOwners.entrySet())if(row.getKey().getTemporaryAttributtes().get(SHADOW)==row.getValue())row.getKey().getTemporaryAttributtes().remove(SHADOW);
        e.achievement.shadowOwners.clear();
    }
    static void moved(Player p,int x,int y,int plane){
        Object value=p.getTemporaryAttributtes().get(SHADOW);if(!(value instanceof Shadow))return;
        Shadow receipt=(Shadow)value;Native950NexEncounter e=receipt.owner;
        if(e.dying||e.run.nex!=e||e.run.battle.closed()||e.phase!=1||e.fight().lifePoints()<=120000
                ||p.hasFinished()||receipt.channel==null||receipt.channel!=p.getRealChannel()||!receipt.channel.isActive()){
            p.getTemporaryAttributtes().remove(SHADOW);return;
        }
        if(p.getX()==x&&p.getY()==y&&p.getPlane()==plane)return;
        if(e.run.inArena(new WorldTile(x,y,plane))||e.run.inArena(p))e.achievement.shadowMoved=true;
    }
    static void landed(Native950NexEncounter e,String name,Native950BossFight.Result result){
        if(e==null||e.dying||e.run.nex!=e||e.run.battle.closed()||result==null||!result.applied()||result.missed())return;
        if(e.phase==1&&"Shadow Smash".equals(name))e.achievement.shadowSmash=true;
        if(e.phase==3&&("Contain this".equals(name)||"Ice Prison".equals(name)))e.achievement.cold=true;
    }
    static void healed(Native950NexEncounter e,int before){
        if(e.phase==2&&!e.dying&&e.run.nex==e&&!e.run.battle.closed()&&e.fight().lifePoints()>before
                &&e.fight().lifePoints()==e.fight().maxLifePoints())e.achievement.bloodFull=true;
    }
    static void completed(Player p,Native950BossBattle b,NPC killed){
        if(p==null||b==null||b.closed()||b.practice()||b.key()==null||!"nex".equals(b.key().key)
                ||b.startTick()<0||!b.soloAttempt(p)
                ||killed==null||Native950BossBattle.of(killed)!=b||killed.getId()!=13450)return;
        Native950BossFight f=b.fight(killed);if(f==null||!(f.encounter() instanceof Native950NexEncounter))return;
        Native950NexEncounter e=(Native950NexEncounter)f.encounter();
        if(e.run.nex!=e||!e.dying||e.phase!=4||e.achievement.lethalTicks<0)return;
        Trace t=e.achievement;
        if(t.timed&&t.lethalTicks<300)Native950AchievementEvents.mark(p,3743,0);
        if(t.timed&&t.lethalTicks<225)Native950AchievementEvents.mark(p,3744,0);
        if(t.timed&&t.lethalTicks<135)Native950AchievementEvents.mark(p,3745,0);
        if(!t.shadowSmash)Native950AchievementEvents.mark(p,3746,0);
        if(!t.dragMoved)Native950AchievementEvents.mark(p,3747,0);
        if(!t.cold)Native950AchievementEvents.mark(p,3748,0);
        if(!t.shadowMoved)Native950AchievementEvents.mark(p,3749,0);
        if(t.bloodFull)Native950AchievementEvents.mark(p,3750,0);
    }
    private Native950AchievementNex(){}
}

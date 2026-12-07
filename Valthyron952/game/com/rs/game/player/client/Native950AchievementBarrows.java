package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/** Wiki36856136/36663005: a personal prayer attempt and a continuous, connected Barrows visit. */
final class Native950AchievementBarrows {
    private static final Object VISIT=new Object();
    static final class Visit {
        int kills;WorldTile from,to;long travelled=-1;
    }
    static void verify(){
        int[] ids={3640,3641},bits={57582,57583};String[] names={"Oh Ye of Little Faith","Around the Mound in Eighty Days"};
        for(int i=0;i<ids.length;i++){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(ids[i]);
            if(d==null||d.removed||!names[i].equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Changed Barrows achievement "+ids[i]);
            Native950AchievementDefinitions.Condition c=d.completion.get(0);
            if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||c.ids.length!=1||c.ids[0]!=bits[i])throw new IllegalStateException("Changed Barrows completion "+ids[i]);
        }
    }
    static Visit begin(Player p){Visit v=new Visit();p.getTemporaryAttributtes().put(VISIT,v);return v;}
    private static Visit visit(Player p){Object v=p.getTemporaryAttributtes().get(VISIT);return v instanceof Visit?(Visit)v:null;}
    /** Current cache entrance posts66099/66102 stand at x3564/3566,y3311; north of this line leaves Barrows. */
    static boolean area(WorldTile t){return t!=null&&(Native950BBarrowsBrothers.AREA.contains(t)||t.getPlane()==0&&t.getX()>=3544&&t.getX()<=3583&&t.getY()>=3268&&t.getY()<=3311);}
    static void travel(Native950BBarrowsRun run,WorldTile to){
        Visit v=run.achievementVisit;v.from=new WorldTile(run.player);v.to=new WorldTile(to);v.travelled=Native950BossClock.now();run.player.setNextWorldTile(to);
    }
    /** Runs immediately after committed Entity movement, including a teleport to the same tile. */
    static void movement(Player p){
        Visit v=visit(p);if(v==null)return;
        boolean owned=p.hasTeleported()&&v.from!=null&&v.to!=null&&v.from.matches(p.getLastWorldTile())&&v.to.matches(p)
            &&Native950BossClock.now()-v.travelled>=0&&Native950BossClock.now()-v.travelled<=1;
        if(!area(p)||p.hasTeleported()&&!owned)reset(p,v);
        if(p.hasTeleported()||Native950BossClock.now()-v.travelled>1){v.from=v.to=null;v.travelled=-1;}
    }
    private static void reset(Player p,Visit v){if(v.kills!=0&&v.kills!=63)p.sendMessage("You have left the Barrows area. Your progress towards 'Around the Mound in Eighty Days' has been reset.");v.kills=0;}
    static void end(Player p){Visit v=visit(p);if(v!=null){reset(p,v);p.getTemporaryAttributtes().remove(VISIT);}}
    static void death(Player p){Visit v=visit(p);if(v!=null){reset(p,v);v.from=v.to=null;v.travelled=-1;}}
    static void killed(Native950BBarrowsEncounter e,Native950BossFight f,Player credited){
        Native950BBarrowsRun r=e.run;
        if(r==null||f==null||f.encounter()!=e||Native950BBarrowsBrothers.ordinal(f.npc().getId())!=e.ordinal||e.ordinal<0||e.achievementDied||credited!=r.player||credited.isDead()||!credited.isActive()||credited.hasFinished()
            ||f.battle()!=r.battle||f.battle().closed()||f.battle().practice()||!f.npc().isDead()||r.module.privateNpcs.get(f.npc())!=r
            ||!area(credited)||Native950AchievementImpact.failed(f))return;
        e.achievementDied=true;
        if(e.achievementAttacks>0&&!e.achievementUnprotected)Native950AchievementEvents.mark(credited,3640,0);
        if(e.ordinal<6){Visit v=r.achievementVisit;if(visit(credited)!=v)return;v.kills|=1<<e.ordinal;if(v.kills==63)Native950AchievementEvents.mark(credited,3641,0);}
    }
    static void landed(Native950BBarrowsEncounter e,Player p,Native950BossFight.Result result,boolean protectedAtImpact){
        if(e.run!=null&&e.ordinal>=0&&p==e.run.player&&result!=null&&result.applied()){
            e.achievementAttacks++;if(!protectedAtImpact)e.achievementUnprotected=true;
        }
    }
    private Native950AchievementBarrows(){}
}

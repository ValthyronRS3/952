package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;

/** Current room profiles, slime split, celestial healing and gemstone specials. */
final class Native950LaboratoryMob implements Native950BossEncounter {
    static boolean fireRegistered;
    final Native950LaboratoryRooms rooms;final Native950LaboratoryRun run;final int index;final boolean mini;
    Native950BossFight f;boolean died;int swings,slimes,healPulses;long healingAt;
    Native950LaboratoryMob(Native950LaboratoryRooms rooms,int index,boolean mini){this.rooms=rooms;run=rooms.run;this.index=index;this.mini=mini;}
    public void attached(Native950BossFight f){this.f=f;registerFire();f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(run.KEY,f.npc().getId()));}
    public Native950BossAreas.Area arena(Native950BossFight f){WorldTile h=f.home();return Native950BossAreas.rect(h.getX()-24,h.getY()-24,h.getX()+24,h.getY()+24,h.getPlane());}
    public boolean move(Native950BossFight f){int id=f.npc().getId();return id==25670||id==25698||healPulses>0;}
    public boolean tick(Native950BossFight f){
        Player p=f.target();if(p==null)return false;
        if(f.npc().isStunned()){healPulses=0;return false;}
        if(healPulses>0){if(f.now()>=healingAt){f.heal(run.progress.story?1200:2400);healPulses--;healingAt=f.now()+1;if(f.percent()>=100)healPulses=0;}return false;}
        if(f.now()<f.nextAttackTick())return false;
        int id=f.npc().getId();Native950BossProfiles.Row row=Native950BossProfiles.row(run.KEY,id);
        int style=row.primaryStyle;boolean dragon=(id>=25671&&id<=25684)||id==25693||id==25695||id==25697||id==25699||id==25700;
        if(dragon&&f.distance(p)<=1)style=0;
        if(!f.lineOfSight(p,style==0?1:7))return false;
        f.setNextAttack(Math.max(1,row.speedTicks));f.face(p);swings++;
        if(id==25681&&f.lifePoints()<(run.progress.story?18000:36000)&&(swings==1||swings%6==0)){healPulses=9;healingAt=f.now()+1;return false;}
        if(id>=25682&&id<=25684&&f.distance(p)>1&&swings%6==0){gemstone(id,p);return false;}
        if((id>=25671&&id<=25680||id>=25682&&id<=25684)&&swings%4==0){f.hitLater(p,run.attack("Laboratory dragonfire",Native950BossAttack.Type.MAGIC,0,3000).dragonfire(id<=25680?"ED2_CHROMATIC":"ED2_GEMSTONE").build(),1);return false;}
        if(id==25666&&f.distance(p)<=1){style=0;if(swings%2==0&&slimes<4){WorldTile at=freeNear(f.npc(),1);if(at!=null){NPC child=rooms.spawn(-1,25667,run.source(at),false);run.battle.setAddRewards(25667,Native950BossBattle.AddRewards.NONE);run.battle.fight(child).aggress(p);run.battle.fight(child).say("Bloop");slimes++;}}}
        f.hitLater(p,run.attack(mini?"Laboratory miniboss":"Laboratory room attack",Native950BossAttack.Type.values()[style],0,row.maxLifePoints[style]).build(),style==0?0:1);
        return false;
    }
    void gemstone(int id,Player p){
        WorldTile target=new WorldTile(p);p.sendMessage("Gemstone spikes are converging on your position!");
        // Wiki specifies the radius and effect; exact delay and damage remain unpublished.
        run.battle.after(3,"Laboratory gemstone spikes",b->{
            if(f.npc().isDead()||f.npc().hasFinished()||!run.session.members().contains(p)||!p.withinDistance(target,1))return;
            Native950BossFight.Result hit=f.hit(p,run.attack("Gemstone spikes",Native950BossAttack.Type.MAGIC,0,3000).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());
            if(!hit.applied()||hit.missed())return;
            if(id==25682){long now=Utils.currentTimeMillis();p.addFireImmune(Math.max(0,p.getFireImmune()-now)/2);p.addSuperAntiFire(Math.max(0,p.getSuperAntiFire()-now)/2);}
            else if(id==25683)f.heal(5000);
            else{Native950Abilities.setAdrenaline(p,0);rooms.adrenalineDebuff.put(p,f.now()+25);}
        });
    }
    WorldTile freeNear(WorldTile origin,int size){for(int r=1;r<=3;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){WorldTile at=new WorldTile(origin.getX()+dx,origin.getY()+dy,origin.getPlane());if(arena(f).contains(at)&&Native950BossAreas.floorFree(at,size))return at;}return null;}
    public void died(Native950BossFight f,Player p){if(died||f!=this.f||!Native950AchievementLaboratoryMinis.owned(f)||!f.npc().isDead())return;if(Native950AchievementImpact.deferDeath(f,()->died(f,p)))return;died=true;if(!Native950AchievementImpact.failed(f))rooms.defeated(index,f.npc(),mini);}
    public void statusApplied(Native950BossFight f,Player p,Native950BossFight.StatusKind kind,int ticks){if(kind==Native950BossFight.StatusKind.STUN)healPulses=0;}
    static void registerFire(){
        if(fireRegistered)return;
        // Full protection combinations are sourced; partial caps conflict on the general Wiki page and are provisional.
        for(String tier:new String[]{"ED2_CHROMATIC","ED2_GEMSTONE"}){
            java.util.List<String[]> cells=new java.util.ArrayList<>();
            for(int potion=0;potion<3;potion++)for(boolean shield:new boolean[]{false,true})for(boolean prayer:new boolean[]{false,true}){
                int cap=potion==2||potion==1&&shield?0:shield?99:potion==1?900:prayer&&tier.equals("ED2_CHROMATIC")?299:3000;
                cells.add(new String[]{""+potion,""+shield,""+prayer,"fraction",""+(cap/3000D),cap==0?"Your dragonfire protection absorbs the flames.":cap<3000?"Your dragonfire protection reduces the flames.":"The dragonfire burns you.","https://runescape.wiki/w/Dragonfire"});
            }
            Native950Dragonfire.registerTier(tier,new Native950Dragonfire.Table(cells));
        }
        fireRegistered=true;
    }
}

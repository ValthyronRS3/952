package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
/** Wiki room profiles, target selection, healer support and published opening ability patterns. */
final class Native950AminishiMob implements Native950BossEncounter {
 final Native950AminishiRun run;final int index;final boolean mini;boolean eliteDartFinish;int npcId,swings;Native950BossFight f;long healAt,summonAt;
 Native950AminishiMob(Native950AminishiRun r,int i,boolean mini){run=r;index=i;this.mini=mini;}
 public boolean allowsBlockedHome(){return npcId==25606||npcId==25625||npcId==25630||npcId==25585||npcId==25586||npcId==25596||npcId==25597;}
 public void attached(Native950BossFight f){this.f=f;f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(run.KEY,f.npc().getId()));}
 public Native950BossAreas.Area arena(Native950BossFight f){WorldTile h=f.home();return Native950BossAreas.rect(h.getX()-24,h.getY()-24,h.getX()+24,h.getY()+24,h.getPlane());}
 public Player selectTarget(Native950BossFight f,List<Player> ps,Player current,Native950BossFight.Threat threat){return f.nearest(ps);}public boolean provokable(Native950BossFight f,Player p){return false;}
 public boolean move(Native950BossFight f){int id=f.npc().getId();return id==25585||id==25586||id==25596||id==25597||id==25630;}
 public boolean tick(Native950BossFight f){Player p=f.target();int id=f.npc().getId();if(p==null||f.npc().isStunned()||f.now()<f.nextAttackTick())return false;Native950BossProfiles.Row row=Native950BossProfiles.row(run.KEY,id);int style=row.primaryStyle;int range=(id==25596||id==25597)?24:style==0?1:7;if(!f.lineOfSight(p,range))return false;f.setNextAttack(row.speedTicks);f.face(p);if(f.profile().attackAnim>=0)f.animate(f.profile().attackAnim);
  if((id==25577||id==25582)&&f.now()>=healAt){for(NPC n:run.battle.npcs()){Native950BossFight friend=run.battle.fight(n);if(friend==null||n.isDead()||n.getPlane()!=f.npc().getPlane()||Math.max(Math.abs(n.getX()-f.npc().getX()),Math.abs(n.getY()-f.npc().getY()))>7||friend.percent()>=50)continue;friend.heal(friend.maxLifePoints()/2);friend.aggress(p);healAt=f.now()+6;return false;}}
  if((id==25612||id==25613)&&f.now()>=summonAt){WorldTile source=run.source(f.npc());WorldTile at=new WorldTile(source.getX()+1,source.getY(),source.getPlane());if(Native950BossAreas.floorFree(run.tile(at),1))run.spawn(-1,25604,at,new Native950AminishiMob(run,-1,false));summonAt=f.now()+20;}
  int maximum=row.maxLifePoints[style];Native950BossAttack.Builder hit=run.attack(mini?"Aminishi miniboss":"Aminishi room attack",Native950BossAttack.Type.values()[style],0,maximum);
  // Published Sakadagami opener: Combust, one auto, Impact. Subsequent ordering repeats provisionally.
  if(id==25583||id==25584||id==25631){int step=swings++%6;if(step==0)hit.onLand(l->f.dot(l.target(),Native950BossDot.builder("aminishi-combust").interval(2).maxHits(5).type(Native950BossAttack.Type.TYPELESS,Native950BossAttack.Hardness.SOFT).lifePoints((x,r)->(run.progress.story?1:10)*Math.max(1,maximum/50)*Native950BSysEliteDungeons.damageFactor(x.target())).freedomClears(true).build()));if(step==2)hit.stuns(3);}
  f.hitLater(p,hit.build(),style==0?0:1);return false;
 }
 public void died(Native950BossFight f,Player credited){if(!Native950AchievementAminishiMinis.owned(this,f)||!f.npc().isDead()||Native950AchievementImpact.deferDeath(f,()->died(f,credited)))return;run.defeated(index,f.npc(),mini);}
}

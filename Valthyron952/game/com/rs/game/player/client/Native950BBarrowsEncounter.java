package com.rs.game.player.client;
import com.rs.game.npc.NPC;import com.rs.game.player.*;import java.util.*;
/** Wiki Barrows set effects. Unpublished proc rates use explicit player-set approximations. */
final class Native950BBarrowsEncounter implements Native950BossEncounter {
 final Native950BBarrowsRun run;final int ordinal;int prayer=-1,taken,achievementAttacks;boolean achievementUnprotected,achievementDied;
 Native950BBarrowsEncounter(Native950BBarrowsRun run,int ordinal){this.run=run;this.ordinal=ordinal;}
 public void attached(Native950BossFight f){f.setRespawn(run==null?Native950BossFight.Respawn.MODULE:Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(Native950BBarrowsBrothers.KEY,f.npc().getId()));if(run!=null)f.aggress(run.player);}
 public void died(Native950BossFight f,Player credited){if(Native950AchievementImpact.deferDeath(f,()->died(f,credited)))return;Native950AchievementBarrows.killed(this,f,credited);if(run==null)f.battle().after(50,"Tunnel creature respawn",b->f.respawn());}
 public boolean aggressive(Native950BossFight f){return run==null;}
 public Player selectTarget(Native950BossFight f,List<Player> eligible,Player current,Native950BossFight.Threat threat){return run==null?(current!=null?current:f.nearest(eligible)):eligible.contains(run.player)?run.player:null;}
 public String attackRequested(Native950BossFight f,Player p){return run!=null&&p!=run.player?"That Barrows brother was summoned by another player.":null;}
 public String attackRefusal(Native950BossFight f,Player p){return attackRequested(f,p);}
 public boolean provokable(Native950BossFight f,Player p){return run==null||run.player==p;}
 public boolean tick(Native950BossFight f){if(ordinal<0)return true;Player p=f.target();if(p==null||f.now()<f.nextAttackTick())return false;int style=ordinal==0||ordinal==6?2:ordinal==3?1:0;if(style==0?!f.inMelee(p):!f.lineOfSight(p,7))return false;Native950BossProfiles.Row row=Native950BossProfiles.row(Native950BBarrowsBrothers.KEY,f.npc().getId());int max=row.maxLifePoints[style];
  // NPC's published max special3150 is greater than the player set's multiplier; interpolate to it.
  if(ordinal==1&&f.percent()<50&&f.random().chance(.25))max=(int)Math.round(1260+1890*(1D-Math.min(1D,f.lifePoints()/(f.maxLifePoints()*.5))));
  Native950BossAttack.Builder attack=Native950BossAttack.of(style==0?Native950BossAttack.Type.MELEE:style==1?Native950BossAttack.Type.RANGED:Native950BossAttack.Type.MAGIC).name(row.form+" attack").range(0,max);
  if(ordinal==5&&f.random().chance(.20))attack.accuracy(Native950BossAttack.Accuracy.ALWAYS);
  Native950BossAttack hit=attack.build();f.animate(row.attackAnim);f.setNextAttack(row.speedTicks);
  if(ordinal==0){f.graphic(2741);f.projectile(p,2735,Native950BossPresentation.Geometry.DEFAULT);}else if(ordinal==3)f.projectile(p,27,Native950BossPresentation.Geometry.DEFAULT);
  if(style==0)land(f,p,hit);else f.battle().after(2,"Barrows spell impact",b->{if(!f.npc().isDead()&&!p.isDead()&&p.getPlane()==f.npc().getPlane()){if(ordinal==0)f.graphic(p,2740);land(f,p,hit);}});return false;
 }
 private void land(Native950BossFight f,Player p,Native950BossAttack attack){Native950BossFight.Result result=Native950AchievementImpact.resolve(f,()->{
   boolean protectedAtImpact=Native950CombatPrayer.protecting(p,attack.type().ordinal());
   Native950BossFight.Result landed=f.hit(p,attack);Native950AchievementBarrows.landed(this,p,landed,protectedAtImpact);return landed;
  });if(!result.applied()||result.missed()||p.isDead()||!f.random().chance(.25))return;
  if(ordinal==0){f.drainSkill(p,Skills.STRENGTH,5);f.graphic(p,400);}else if(ordinal==2&&result.lifePoints()>0){f.heal(result.lifePoints());f.graphic(p,398);}else if(ordinal==3){f.drainSkill(p,Skills.MAGIC,1);f.graphic(p,401);}else if(ordinal==4){f.drainAdrenaline(p,100);f.graphic(p,399);}else if(ordinal==6){f.drainPrayer(p,f.random().between(0,199));if(p.getPrayer().getPrayerHeadIcon()<0)f.say("Ahh, more prayers.");}
 }
 public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(run!=null&&hit.source()!=null&&hit.source()!=run.player){hit.setLifePoints(0);return;}
  if(ordinal==6){String ability=hit.ability();if(ability!=null&&(ability.equalsIgnoreCase("Sacrifice")||ability.equalsIgnoreCase("Havoc")||ability.equalsIgnoreCase("Snipe")||ability.equalsIgnoreCase("Dragon Breath"))){prayer=-1;taken=0;f.transform(14297,true);f.setDefences(Native950BossProfiles.defences(Native950BBarrowsBrothers.KEY,14297));}
   if(hit.style()==prayer){hit.setLifePoints(0);return;}if(hit.style()>=0&&hit.style()<3&&hit.lifePoints()>0){taken+=Math.min(f.lifePoints(),(int)hit.lifePoints());if(taken>=1500){taken=0;prayer=hit.style();f.transform(14298+prayer,true);f.setDefences(Native950BossProfiles.defences(Native950BBarrowsBrothers.KEY,14298+prayer));}}}
  if(ordinal==7&&hit.source()!=null&&hit.lifePoints()>0&&f.random().chance(.125))f.hit(hit.source(),Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Linza's Disgrace").hardness(Native950BossAttack.Hardness.HARD).range(500,800).build());
 }
}

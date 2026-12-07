package com.rs.game.player.client;
import com.rs.game.player.*;import com.rs.game.Hit;
/** Anchor melee, unreachable-target earthquake, prayer disruption and Defence drain. */
final class Native950BBarrelchestEncounter implements Native950BossEncounter {
 final java.util.function.Consumer<Player> replayComplete;
 Native950BBarrelchestEncounter(){replayComplete=null;}
 Native950BBarrelchestEncounter(java.util.function.Consumer<Player> replayComplete){this.replayComplete=java.util.Objects.requireNonNull(replayComplete);}
 long next;String last="none";
 public void attached(Native950BossFight f){f.setRespawn(Native950BossFight.Respawn.NEVER);next=f.now()+3;}
 public boolean move(Native950BossFight f){return false;}
 public boolean tick(Native950BossFight f){Player p=f.target();if(p==null||p.isDead()||f.npc().isDead()||f.now()<next)return false;next=f.now()+5;boolean melee=f.distance(p)<=1;last=melee?"Anchor":"Earthquake";
  Native950BossAttack attack=Native950BossAttack.of(melee?Native950BossAttack.Type.MELEE:Native950BossAttack.Type.RANGED).name(last).range(0,melee?Native950BossProfiles.row(f.battle().key().key,f.npc().getId()).maxLifePoints[0]:80).build();
  Native950BossFight.Result r=f.hit(p,attack);if(r.applied()){f.drainPrayer(p,f.random().between(1,65));if(f.random().chance(.2))p.getPrayer().closeAllPrayers();if(!r.missed()&&r.lifePoints()>0)f.drainSkill(p,Skills.DEFENCE,1);}return false;
 }
 public void died(Native950BossFight f,Player p){if(replayComplete!=null){replayComplete.accept(p);return;}if(p==null)return;if(!Native950BossState.setInt(p,Native950BBarrelchest.KEY,0,0,1))return;Native950BossLoot.dropExtra(f.battle(),p,f.npc(),Native950BBarrelchest.ANCHOR,1);p.sendMessage("Barrelchest collapses, leaving its broken anchor. Return to Brother Tranquillity.");}
 public void reset(Native950BossFight f){f.npc().setHitpoints(f.npc().getMaxHitpoints());next=f.now()+3;}
}

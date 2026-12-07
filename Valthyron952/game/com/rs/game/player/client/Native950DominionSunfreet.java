package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.*;
/** Current Sunfreet cycle. Unpublished timings/ring radii deliberately documented as provisional. */
final class Native950DominionSunfreet implements Native950BossEncounter {
 final Native950BDominionTower module;final Native950BossInstances.Session session;final Native950BossBattle battle;final Player player;final boolean hard;
 NPC npc;Native950BossFight fight;boolean complete,airborne,berserk;int wave,attacks,flyAfter,special;long next,waveStart,specialAt;WorldTile warningTile;String last="none";
 Native950DominionSunfreet(Native950BDominionTower m,Native950BossInstances.Session s,Native950BossBattle b,Player p,boolean h){module=m;session=s;battle=b;player=p;hard=h;}
 void spawn(){npc=battle.spawn(hard?15222:15225,Native950BDominionTower.HOME,this);}
 public void attached(Native950BossFight f){fight=f;npc=f.npc();f.setRespawn(Native950BossFight.Respawn.NEVER);f.setTarget(player);fly();}
 public boolean move(Native950BossFight f){return true;}public boolean wantsIdleTicks(Native950BossFight f){return true;}
 public String attackRequested(Native950BossFight f,Player p){return airborne?"Sunfreet is flying above the arena.":null;}
 public void incoming(Native950BossFight f,Native950BossFight.Incoming h){if(h.kind()==Native950BossFight.Kind.REFLECTED)h.absorb();}
 void fly(){fight.transform(hard?15223:15226,true);airborne=true;wave=0;waveStart=fight.now();attacks=0;special=0;fight.setUntargetable(true);fight.setBlocksTiles(false);last="Flight";warnWave();}
 void warnWave(){player.sendMessage(wave==0?"Sunfreet rises into the air. Stay in the middle ring!":wave==1?"Fire rain! Move to the outer ring!":wave==2?"Fire rain! Stay toward the outside, ready to move inward!":"Fire rain! Move to the centre!");}
 int ring(Player p){WorldTile c=session.instance().tileOf(Native950BDominionTower.CENTRE);return Math.max(Math.abs(p.getX()-c.getX()),Math.abs(p.getY()-c.getY()));}
 boolean safeRing(Player p){int r=ring(p);return wave==0?r>=6&&r<=10:wave==1?r>=12:wave==2?r>=9:r<=4;}
 void land(){fight.transform(hard?15222:15225,true);if(berserk)berserkProfile();airborne=false;fight.setUntargetable(false);fight.setBlocksTiles(true);last="Landing";if(player.getPlane()==npc.getPlane()&&player.getX()>=npc.getX()&&player.getX()<npc.getX()+5&&player.getY()>=npc.getY()&&player.getY()<npc.getY()+5)fight.hit(player,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Sunfreet landing").hardness(Native950BossAttack.Hardness.HARD).lifePoints((l,r)->player.getMaxHitpoints()*8D).interactions(Native950PlayerDefensives.Interaction.RESONANCE_NONE).build());next=fight.now()+3;flyAfter=fight.random().between(10,15);}
 void berserk(){if(berserk)return;berserk=true;fight.say("Grraaaagh!");last="Berserk";special=0;berserkProfile();}
 void berserkProfile(){Native950BossProfiles.Scale scale=new Native950BossProfiles.Scale().accuracy(0,(hard?1924:536)*3/2).accuracy(2,(hard?1924:536)*3/2);fight.setProfile(Native950BossProfiles.derive(Native950BDominionTower.KEY,npc.getId(),scale),true);}
 boolean facing(){double angle=(player.getDirection()&16383)/2607.5945876176133;double dx=npc.getX()+2.0-player.getX(),dy=npc.getY()+2.0-player.getY();return -Math.sin(angle)*dx-Math.cos(angle)*dy>0;}
 void telegraph(boolean tail){special=tail?2:1;specialAt=fight.now()+3;warningTile=new WorldTile(player);player.sendMessage(tail?"Sunfreet crouches and sways its tail. Move at least two squares!":"Sunfreet crouches with its tail still. Face away from its roar!");last=tail?"Tail warning":"Roar warning";}
 void resolveSpecial(){if(special==1){last="Roar";if(fight.distance(player)<=6&&facing())fight.stun(player,10);}else if(special==2){last="Tail swipe";if(fight.distance(player)<=2&&Math.max(Math.abs(warningTile.getX()-player.getX()),Math.abs(warningTile.getY()-player.getY()))<2)fight.hit(player,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Sunfreet tail swipe").hardness(Native950BossAttack.Hardness.SOFT).lifePoints((l,r)->player.getHitpoints()*9D).interactions(Native950PlayerDefensives.Interaction.RESONANCE_BLOCK).build());}special=0;next=fight.now()+(hard?5:6);}
 public boolean tick(Native950BossFight f){if(complete||player.isDead()||npc.isDead()||!session.members().contains(player))return false;
  if(!berserk&&npc.getHitpoints()*6<=npc.getMaxHitpoints())berserk();
  if(airborne){long age=f.now()-waveStart;if(age>=4&&age<8&&!safeRing(player)){last="Fire rain";f.hit(player,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Sunfreet fire rain").hardness(Native950BossAttack.Hardness.HARD).range(hard?200:1,hard?600:2).interactions(Native950PlayerDefensives.Interaction.RESONANCE_NONE).build());}if(age>=10){if(++wave==4)land();else{waveStart=f.now();warnWave();}}return false;}
  if(special>0){if(f.now()>=specialAt)resolveSpecial();return false;}if(f.now()<next||f.distance(player)>20)return false;
  if(!berserk&&attacks>=flyAfter){fly();return false;}if(!berserk&&attacks>0&&attacks%4==0&&last.indexOf("warning")<0&&f.random().chance(.25)){telegraph(f.random().chance(.5));return false;}
  boolean melee=f.distance(player)<=2;last=melee?"Melee":"Magic";f.face(player);f.hit(player,Native950BossAttack.of(melee?Native950BossAttack.Type.MELEE:Native950BossAttack.Type.MAGIC).name("Sunfreet "+last).range(0,hard?1200:273).build());attacks++;next=f.now()+(berserk?Math.max(1,(hard?5:6)-2):(hard?5:6));return false;
 }
 public void died(Native950BossFight f,Player p){module.won(this);}
 public void playerDied(Native950BossFight f,Player p){complete=true;}
 public void left(Native950BossFight f,Player p,Native950BossFight.Leave why){if(p==player&&(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT))complete=true;}
}




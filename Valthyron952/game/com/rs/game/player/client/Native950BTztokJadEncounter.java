package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Fight Cave attacks use LP and resolve protection at landing. Presentation timings retain the documented 910 timings. */
final class Native950BTztokJadEncounter implements Native950BossEncounter {
 private final Native950BossWaves.Run run;private final int id;private boolean first=true,armed=true;private int swings;private long nextHeal;private NPC jad;
 private final List<NPC> healers=new ArrayList<NPC>();
 Native950BTztokJadEncounter(Native950BossWaves.Run run,int id){this.run=run;this.id=id;}
 public void attached(Native950BossFight f){f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(run.session().key(),id));if(id!=2746)f.aggress(run.player());if(id==2745||id==15208)Native950BossHud.track(f.battle(),f.npc(),4913);}
 public boolean wantsIdleTicks(Native950BossFight f){return id==2746;}
 public boolean aggressive(Native950BossFight f){return id!=2746;}
 public boolean move(Native950BossFight f){if(id==2745||id==15208){if(f.target()!=null)f.face(f.target());return true;}if(id==2746&&f.target()==null&&jad!=null&&!jad.isDead()&&!jad.hasFinished()){f.npc().calcFollow(jad,1,true,true);return true;}return false;}
 public boolean tick(Native950BossFight f){
  if(id==2746){healJad(f);return true;}
  if(id==2745){if(f.percent()==100)armed=true;if(armed&&f.percent()<=50&&!livingHealers()){armed=false;summon(f);}}
  Player p=f.target();if(p==null||p.isDead()||f.now()<f.nextAttackTick())return false;
  if(id==2745||id==15208){if(!f.lineOfSight(p,64))return false;jadAttack(f,p);return false;}
  if(id==2739||id==2743){if(!f.lineOfSight(p,7))return false;boolean melee=f.inMelee(p)&&f.random().chance(.5);int type=melee?0:id==2739?1:2;int max=id==2739?(melee?504:288):(melee?1080:1123);f.animate(id==2739?(melee?16131:16132):(melee?16134:16136));if(melee)f.hit(p,attack(type,max));else{f.projectile(p,id==2739?2993:2984,Native950BossPresentation.Geometry.DEFAULT);f.hitLater(p,attack(type,max),2);if(id==2743)f.battle().after(2,"Ket-Zek impact",b->{if(!p.isDead())f.graphic(p,2983);});}f.setNextAttack(4);return false;}
  if(!f.inMelee(p))return false;
  int max=id==2734?244:id==2741?1152:248;f.animate(f.profile().attackAnim);f.hit(p,attack(0,max));f.setNextAttack(4);
  if(id==2734)f.drainPrayer(p,10); // Wiki minimum on every attack, including a miss; unverified damage-proportional part is omitted.
  if(id==2741&&++swings%2==0&&f.percent()<50){f.heal(f.random().between(1500,3000));f.graphic(2980);for(NPC other:f.battle().npcs())if(other!=f.npc()&&!other.isDead()&&!other.hasFinished()&&other.withinDistance(f.npc(),1)&&other.getHitpoints()*2<other.getMaxHitpoints())f.heal(other,f.random().between(1500,3000));}
  return false;
 }
 static Native950BossAttack attack(int type,int max){return Native950BossAttack.of(type==0?Native950BossAttack.Type.MELEE:type==1?Native950BossAttack.Type.RANGED:Native950BossAttack.Type.MAGIC).name("Fight Cave basic").range(0,max).build();}
 static Native950BossAttack jad(int type){return jad(type,false);}
 static Native950BossAttack jad(int type,boolean blocked){return Native950BossAttack.of(type==0?Native950BossAttack.Type.MELEE:type==1?Native950BossAttack.Type.RANGED:Native950BossAttack.Type.MAGIC)
  .name(type==0?"Claw swipe":type==1?"Boulder":"Fireball").lifePoints((landing,random)->blocked?0:Math.min(8000,landing.target().getMaxHitpoints()*10*(.50+.45*random.unit())))
  .prayer(1D).resolveAt(Native950BossAttack.Resolve.LANDING).build();}
 private void jadAttack(Native950BossFight f,Player p){int style=first?1:f.inMelee(p)?f.random().between(0,2):f.random().between(1,2);first=false;f.setNextAttack(8);
  if(style==0){f.animate(16204);f.hitLater(p,jad(0,run.blocksTyped()),1);}
  else if(style==1){f.animate(16202);f.graphic(2994);f.battle().after(3,"Jad falling boulder",b->{if(!p.isDead()&&!p.hasFinished())f.graphic(p,3000);});f.hitLater(p,jad(1,run.blocksTyped()),4);}
  else{f.animate(16195);f.graphic(2995);f.battle().after(2,"Jad fireball",b->{if(!p.isDead()&&!p.hasFinished())f.projectile(p,2996,Native950BossPresentation.Geometry.DEFAULT);});f.hitLater(p,jad(2,run.blocksTyped()),3);}
 }
 private boolean livingHealers(){for(NPC n:healers)if(!n.hasFinished()&&!n.isDead())return true;return false;}
 private void summon(Native950BossFight f){healers.clear();WorldTile source=Native950BossAreas.sourceOf(run.session().instance(),f.npc());int[][] offsets={{-1,0},{5,0},{0,-1},{0,5}};for(int[] offset:offsets){WorldTile tile=free(run,source.getX()+offset[0],source.getY()+offset[1],source.getPlane(),1);NPC healer=run.spawn(2746,tile);healers.add(healer);Native950BossFight attached=Native950BossCombat.fight(healer);if(attached!=null)((Native950BTztokJadEncounter)attached.encounter()).jad=f.npc();else f.battle().after(1,"Bind Jad healer",b->{Native950BossFight hf=Native950BossCombat.fight(healer);if(hf!=null)((Native950BTztokJadEncounter)hf.encounter()).jad=f.npc();});}}
 private void healJad(Native950BossFight f){if(jad==null||jad.isDead()||jad.hasFinished()||f.now()<nextHeal)return;if(adjacent(f.npc(),jad)){nextHeal=f.now()+8;f.heal(jad,f.random().between(1500,3000));f.heal(f.random().between(1500,3000));}}
 private static boolean adjacent(NPC a,NPC b){int ax=a.getX(),ay=a.getY(),bx=b.getX(),by=b.getY(),s=b.getSize();return a.getPlane()==b.getPlane()&&ax>=bx-1&&ax<=bx+s&&ay>=by-1&&ay<=by+s;}
 public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){run.incoming(f,hit);if(id==2746&&hit.source()!=null)f.aggress(hit.source());if(id==2736&&hit.source()!=null&&hit.style()==0&&hit.lifePoints()>0)f.hit(hit.source(),Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Tz-Kek recoil").hardness(Native950BossAttack.Hardness.SOFT).range(10,10).build());}
 public void died(Native950BossFight f,Player credited){if(id==2745||id==15208)Native950BossHud.untrack(f.battle(),f.npc());if(id!=2736)return;WorldTile source=Native950BossAreas.sourceOf(run.session().instance(),f.npc());f.battle().after(f.profile().deathTicks,"Tz-Kek split",b->{if(source==null||run.player().isDead())return;for(int i=0;i<2;i++){WorldTile tile=free(run,source.getX()+i,source.getY(),source.getPlane(),1);run.spawn(2738,tile);}});}
 static WorldTile free(Native950BossWaves.Run run,int x,int y,int plane,int size){for(int r=0;r<=12;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;WorldTile source=new WorldTile(x+dx,y+dy,plane),mapped=run.session().instance().tileOf(source);if(mapped==null||!Native950BossAreas.floorFree(source,size))continue;boolean occupied=false;for(NPC n:run.battle().npcs())if(!n.hasFinished()&&!n.isDead()&&mapped.getX()<n.getX()+n.getSize()&&mapped.getX()+size>n.getX()&&mapped.getY()<n.getY()+n.getSize()&&mapped.getY()+size>n.getY()){occupied=true;break;}if(!occupied)return source;}throw new IllegalStateException("No free wave footprint near "+x+","+y);}
}
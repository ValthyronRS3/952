package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
/** Ordered Requiem mechanics. Unpublished timing choices are listed in nomad/LIMITATIONS.md. */
final class Native950BNomadEncounter implements Native950BossEncounter {
 Native950BossFight fight;long next,stageUntil,hiddenSince,mineUntil;int special,autos;boolean healed,berserk;String phase="auto",last="none";Player victim;WorldTile previous;
 final WorldTile home,centre;final WorldTile[] mirrorTiles;final int cloneId,mineId;final java.util.function.Consumer<Player> replayComplete;
 Native950BNomadEncounter(){home=Native950BNomad.HOME;centre=Native950BNomad.CENTRE;mirrorTiles=new WorldTile[]{new WorldTile(3356,5851,0),new WorldTile(3363,5851,0),new WorldTile(3356,5856,0),new WorldTile(3363,5856,0)};cloneId=8529;mineId=9441;replayComplete=null;}
 /** Caller supplies its own arena source coordinates and exact Dominion actors/profiles. */
 Native950BNomadEncounter(WorldTile home,WorldTile centre,WorldTile[] mirrors,int cloneId,int mineId,java.util.function.Consumer<Player> completed){if(home==null||centre==null||mirrors==null||mirrors.length!=4||completed==null)throw new IllegalArgumentException();this.home=new WorldTile(home);this.centre=new WorldTile(centre);mirrorTiles=new WorldTile[4];for(int i=0;i<4;i++)mirrorTiles[i]=new WorldTile(mirrors[i]);this.cloneId=cloneId;this.mineId=mineId;replayComplete=completed;}
 final List<NPC> mines=new ArrayList<NPC>(),clones=new ArrayList<NPC>();
 public void attached(Native950BossFight f){fight=f;f.setRespawn(Native950BossFight.Respawn.NEVER);next=f.now()+5;}
 public boolean move(Native950BossFight f){return !berserk||!"auto".equals(phase);}
 public boolean wantsIdleTicks(Native950BossFight f){return true;}
 WorldTile tile(WorldTile source){return fight.battle().tile(source);}WorldTile source(WorldTile at){WorldTile h=tile(home);return at.transform(home.getX()-h.getX(),home.getY()-h.getY(),home.getPlane()-h.getPlane());}
 static Native950BossAttack hard(String name,int lp){return Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name(name).hardness(Native950BossAttack.Hardness.HARD).range(lp,lp).build();}
 Native950BossAttack bolt(Native950BossFight source){return Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Soul Bolt").hardness(Native950BossAttack.Hardness.SOFT).range(0,Native950BossProfiles.row(source.battle().key().key,source.npc().getId()).maxLifePoints[2]).accuracy(Native950BossAttack.Accuracy.ROLL).accuracyValue(Native950BossProfiles.accuracy(source.profile(),2)).defenceType(2).build();}
 public boolean tick(Native950BossFight f){if(f.npc().isDead())return false;Player p=f.target();if(p==null||p.isDead()||p.hasFinished())return false;victim=p;long now=f.now();mines(p,now);
  if("blast".equals(phase)){if(now>=stageUntil){last="Soul Blast";if(f.lineOfSight(p,40)){f.projectile(p,1658,Native950BossPresentation.Geometry.DEFAULT);f.hit(p,hard(last,7500));}clearMines();phase="auto";next=now+5;}return false;}
  if("disintegrate".equals(phase)){f.defensiveReset(p,30);f.lockAbilities(p,Native950BossPlayer.AbilityClass.ALL,30);if(now>=stageUntil){last="Disintegrate";f.projectile(p,2280,Native950BossPresentation.Geometry.DEFAULT);f.hit(p,hard(last,p.getMaxHitpoints()*10-10));Native950BossStatus.clear(p,"nomad-disintegrate");phase="auto";next=now+5;}return false;}
  if("mirror".equals(phase)&&now>=stageUntil){clearClones();phase="auto";next=now+5;}
  if(f.percent()<=25&&!berserk){clearSpecials();if(!healed){healed=true;f.npc().setHitpoints(f.npc().getMaxHitpoints()/2);f.animate(12700);f.say("You are tougher than I thought. Time to even things up.");last="Heal";}else{berserk=true;f.say("Enough! This... ends... NOW!");last="Berserk";}phase="auto";next=now+2;}
  boolean reachable=berserk?f.distance(p)<=1:f.lineOfSight(p,40);if(!reachable&&!"mirror".equals(phase)){if(hiddenSince==0){hiddenSince=now;f.say("Face me!");}else if(now-hiddenSince>=10){f.say("Coward!");reset(f);f.disengage();return false;}}else hiddenSince=0;
  if(now<next)return false;next=now+(berserk?2:5);if(!reachable)return false;
  if(berserk){last="Berserk";f.animate(12696);f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name(last).range(0,Native950BossProfiles.row(f.battle().key().key,f.npc().getId()).maxLifePoints[0]).build());return false;}
  if("auto".equals(phase)&&++autos>6){autos=0;special(p,special++%4);return false;}f.animate(12697);f.projectile(p,1657,Native950BossPresentation.Geometry.DEFAULT);f.hit(p,bolt(f));last="Soul Bolt";return false;
 }
 void special(Player p,int which){victim=p;fight.setTarget(p);long now=fight.now();last=new String[]{"Flame vortices","Soul Blast charge","Mirror Image","Disintegrate charge"}[which];hiddenSince=0;
  if(which==0){clearMines();fight.animate(12701);fight.say("Let's make things interesting.");WorldTile c=source(p);int[][] offsets={{2,2},{2,0},{2,-2},{-2,-2},{-2,0},{-2,2},{3,1},{3,-1},{1,-3},{-1,-3},{-3,-1},{-3,1}};for(int[] d:offsets){WorldTile at=c.transform(d[0],d[1],0);WorldTile placed=tile(at);if(placed!=null&&fight.battle().arena().contains(placed)&&Native950BossAreas.floorFree(placed,1)){NPC mine=fight.battle().place(mineId,at);mines.add(mine);Native950BossPresentation.animate(mine,12720,fight.battle());}}mineUntil=now+100;previous=new WorldTile(p);next=now+8;}
  else if(which==1){fight.teleport(tile(home));fight.animate(12698);fight.graphic(2281);fight.say("You cannot hide from my wrath!");phase="blast";stageUntil=now+17;}
  else if(which==2){clearClones();fight.say("Let's see how well your senses serve you.");WorldTile[] at=mirrorTiles;int real=fight.random().between(0,3);for(int i=0;i<4;i++)if(i==real)fight.teleport(tile(at[i]));else{NPC copy=fight.battle().spawn(cloneId,at[i],new Copy(this));copy.setHitpoints(fight.npc().getHitpoints());clones.add(copy);}phase="mirror";stageUntil=now+100;next=now+7;}
  else{clearClones();fight.teleport(tile(centre));fight.relocate(p,tile(centre.transform(0,-3,0)),Native950BossFight.Relocate.TELEPORT);fight.animate(12699);fight.graphic(2280);fight.graphic(p,369);fight.say("Let's see how much punishment you can take.");phase="disintegrate";stageUntil=now+23;fight.defensiveReset(p,30);fight.lockAbilities(p,Native950BossPlayer.AbilityClass.ALL,30);fight.effect(p,"nomad-disintegrate",1,24,new Native950BossStatus.Spec().lockWalk(true).freedomClears(false).refusal("Nomad's magic holds you in place."));}
 }
 void mines(Player p,long now){if(!mines.isEmpty())fight.lockAbilities(p,Native950BossPlayer.AbilityClass.MOBILITY,1);for(NPC n:new ArrayList<NPC>(mines)){boolean stepped=n.matches(p);if(previous!=null&&previous.getPlane()==p.getPlane()&&previous.withinDistance(p,2)){int dx=Integer.signum(p.getX()-previous.getX()),dy=Integer.signum(p.getY()-previous.getY());stepped|=n.matches(previous.transform(dx,dy,0));}if(stepped){fight.hit(p,hard("Flame vortex",4000));removeMine(n);}else if(now>=mineUntil)removeMine(n);}previous=new WorldTile(p);}
 void removeMine(NPC n){mines.remove(n);if(Native950BossBattle.of(n)==fight.battle())fight.battle().remove(n);}
 void clearMines(){for(NPC n:new ArrayList<NPC>(mines))removeMine(n);previous=null;}
 void clearClones(){for(NPC n:new ArrayList<NPC>(clones))if(Native950BossBattle.of(n)==fight.battle())fight.battle().remove(n);clones.clear();if("mirror".equals(phase)){phase="auto";next=fight.now()+5;}}
 void clearSpecials(){clearMines();clearClones();if(victim!=null)Native950BossStatus.clear(victim,"nomad-disintegrate");}
 public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(hit.source()!=null&&"mirror".equals(phase))clearClones();}
 public int lethal(Native950BossFight f,Native950BossFight.Incoming hit){if(!healed){healed=true;clearSpecials();phase="auto";next=f.now()+5;f.say("You are tougher than I thought. Time to even things up.");return f.maxLifePoints()/2;}return 0;}
 public void died(Native950BossFight f,Player credited){clearSpecials();if(replayComplete!=null){replayComplete.accept(credited);return;}if(credited!=null){Native950BossState.setInt(credited,Native950BNomad.KEY,0,0,1);credited.sendMessage("Nomad falls. Return to Zimberfizz outside the temple.");}}
 public void reset(Native950BossFight f){clearSpecials();healed=berserk=false;phase="auto";special=autos=0;hiddenSince=0;f.npc().setHitpoints(f.npc().getMaxHitpoints());f.teleport(tile(home));next=f.now()+5;}
 public void left(Native950BossFight f,Player p,Native950BossFight.Leave why){Native950BossStatus.clear(p,"nomad-disintegrate");}
 static final class Copy implements Native950BossEncounter {
  final Native950BNomadEncounter owner;long next;Copy(Native950BNomadEncounter e){owner=e;}
  public void attached(Native950BossFight f){f.setRespawn(Native950BossFight.Respawn.NEVER);f.setTarget(owner.victim);next=f.now()+6;}
  public boolean move(Native950BossFight f){return true;}public boolean tick(Native950BossFight f){Player p=owner.victim;if(p!=null&&!p.isDead()&&f.now()>=next){next=f.now()+5;if(f.lineOfSight(p,40)){f.animate(12697);f.projectile(p,1657,Native950BossPresentation.Geometry.DEFAULT);f.hit(p,owner.bolt(f));}}return false;}
  public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){hit.absorb();owner.clones.remove(f.npc());if(Native950BossBattle.of(f.npc())==f.battle())f.battle().remove(f.npc());if(owner.clones.isEmpty()){owner.phase="auto";owner.next=f.now()+5;}}
 }
}

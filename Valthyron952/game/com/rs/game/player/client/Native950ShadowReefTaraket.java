package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
final class Native950ShadowReefTaraket extends Native950ShadowReefBoss {
 final Native950AchievementReefMastery mastery=new Native950AchievementReefMastery(this);
 final Native950AchievementReefSpecials specials=new Native950AchievementReefSpecials(this);
 int crystals,rotation;boolean flying,ranged,finalPhase;long nextRift,nextConsume;NPC east,west,bloated,carrier;long carrierSpawn;final Map<NPC,Long> rifts=new IdentityHashMap<>();final List<NPC> skeletons=new ArrayList<>();final List<Wall> walls=new ArrayList<>();
 Native950ShadowReefTaraket(Native950ShadowReefRun r){super(r,1,Native950BossAreas.rect(5266,9114,5303,9139,1));}
 public boolean move(Native950BossFight f){return flying||ranged;}
 public void died(Native950BossFight af,Player p){boolean was=done;super.died(af,p);if(!was&&done)Native950BossEliteDungeonsLines.speak(run.KEY,"taraket","defeat",f,this::players,null,null);}
 void began(){specials.clear();mastery.begin();crystals=0;rotation=0;flying=false;ranged=false;finalPhase=false;nextRift=f.now()+8;nextConsume=f.now()+50;east=run.battle.place(26055,new WorldTile(5298,9132,1));west=run.battle.place(26055,new WorldTile(5267,9132,1));adds.add(east);adds.add(west);say("taraket","start",null);} // BOSSAUTH elite: Transcript:Taraket the Necromancer lines
 final Map<String,Long> reacted=new HashMap<>();public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){super.incoming(f,hit);if(started&&!done)Native950BossEliteDungeonsLines.react(run.KEY,"taraket",f,this::players,reacted,hit,constant("abilityLineCooldown"),"Bladed Dive|Barge|Greater Barge","abilityDive","Needle Strike","abilityNeedle","Tsunami","abilityTsunami");if(flying){hit.setLifePoints(Math.min(1,hit.lifePoints()));return;}int threshold=f.maxLifePoints()/2;if(crystals<2)hit.setLifePoints(Math.min(hit.lifePoints(),Math.max(0,f.lifePoints()-threshold)));}
 void step(){
  if(flying)return;
  f.setNextAttack(4);f.face(f.target());int maximum=ranged?4200:constant("taraketAutoMax"); // BOSSAUTH elite: "dealing up to 3,000 damage" (attacks.tsv; infobox 1,368 = the generic cache placeholder)
  if(bloated!=null&&!bloated.isDead()&&!bloated.hasFinished())maximum=maximum*3/2;
  for(Player p:players())f.hitLater(p,run.attack(ranged?"Taraket Death's Swiftness":"Taraket necromancy",ranged?Native950BossAttack.Type.RANGED:Native950BossAttack.Type.MAGIC,0,maximum).build(),1);
  rotation++;boolean swiftness=false;
  if(rotation%6==0){ranged=!ranged;if(ranged){swiftness=true;say("taraket","swiftness",null);}}
  boolean spiritWall=finalPhase&&(rotation%5==0||rotation==1);
  if(spiritWall)wall();
  if(swiftness){
   if(spiritWall){
    // One NPC animation mask per tick: finish the wall before starting the ranged stance.
    later(Native950EliteBossVisuals.durationTicks(Native950EliteBossVisuals.Role.SPIRIT_WALL),"Taraket Swiftness after spirit wall",()->{
     if(ranged&&!flying)Native950EliteBossVisuals.play(f,Native950EliteBossVisuals.Role.SWIFTNESS);
    });
   }else Native950EliteBossVisuals.play(f,Native950EliteBossVisuals.Role.SWIFTNESS);
  }
 }

 void world(){super.world();if(!started||done)return;mastery.observe();specials.observe();int threshold=f.maxLifePoints()/2;if(!flying&&f.lifePoints()<=threshold){if(crystals<2)crystal();else if(!finalPhase){finalPhase=true;ranged=true;rotation=0;say("taraket","third",null);wall();}}if(f.now()>=nextRift){rift();nextRift=f.now()+55;}if(f.now()>=nextConsume){consume();nextConsume=f.now()+55;}
 for(NPC n:new ArrayList<>(rifts.keySet())){if(n.isDead()||n.hasFinished()||Native950BossBattle.of(n)!=run.battle){rifts.remove(n);continue;}if(f.now()>=rifts.get(n)){for(Player p:players())f.hit(p,run.attack("Rift of undeath explosion",Native950BossAttack.Type.TYPELESS,7500,7500).build());run.battle.remove(n);rifts.remove(n);}else if(f.now()%8==0)summon(n);}
 if(carrier!=null&&!carrier.isDead()&&!carrier.hasFinished()&&f.now()>=carrierSpawn){summon(carrier);carrierSpawn=f.now()+8;}
 for(Wall w:new ArrayList<>(walls)){if(f.now()>=w.until){walls.remove(w);continue;}int y=w.startY+(int)(f.now()-w.started)*w.direction;for(Player p:players())if(Math.abs(p.getY()-y)<=1&&Math.abs(p.getX()-w.x)<=4)f.hit(p,run.attack("Spirit wall",Native950BossAttack.Type.TYPELESS,2000,2000).build());}}
 void crystal(){flying=true;boolean useEast=east!=null&&(west==null||f.npc().getX()>=run.tile(new WorldTile(5284,9135,1)).getX());NPC chosen=useEast?east:west;f.setNextAttack(8);later(8,"Taraket crystal transformation",()->{if(chosen!=null)run.battle.remove(chosen);say("taraket","crystal",null);if(useEast)east=null;else west=null;crystals++;f.heal(run.progress.story?50000:100000);int id=useEast?26057:26056;WorldTile at=clearNear(run.tile(new WorldTile(useEast?5295:5269,9128,1)),3);NPC giant=run.spawnScaled(id,run.source(at),45000*(run.bossTeams[1]+1),new Minion());adds.add(giant);if(useEast)bloated=giant;else{carrier=giant;carrierSpawn=f.now()+8;}f.teleport(clearNear(run.tile(new WorldTile(5284,9131,1)),1));flying=false;});}
 NPC rift(){say("taraket","rift",null);WorldTile at=clearNear(run.tile(new WorldTile(5284,9133,1)),1);NPC n=run.spawnScaled(26058,run.source(at),15000*(run.bossTeams[1]+1),new Rift());adds.add(n);rifts.put(n,f.now()+40);return n;}
 void summon(NPC from){for(int i=0;i<3;i++){int id=i==0?26060:26061;int size=com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id).size;WorldTile at=clearNear(new WorldTile(from.getX()+i-1,from.getY()-3,1),size);NPC n=run.spawn(id,run.source(at),new Minion());adds.add(n);skeletons.add(n);}}
 void consume(){say("taraket","absorb",null);int count=0;for(NPC n:new ArrayList<>(skeletons))if(!n.isDead()&&!n.hasFinished()&&Native950BossBattle.of(n)==run.battle){count++;run.battle.remove(n);}skeletons.clear();f.heal(count*(run.progress.story?2000:4000));}
 void wall(){Player target=f.target();if(target==null)return;Native950EliteBossVisuals.play(f,Native950EliteBossVisuals.Role.SPIRIT_WALL);say("taraket","wall",null);int direction=target.getY()<f.npc().getY()?-1:1;WorldTile anchor=new WorldTile(f.npc());later(3,"Taraket spirit wall",()->{for(Player p:players())if(Math.abs(p.getX()-anchor.getX())<=2&&(p.getY()-anchor.getY())*direction>=0&&Math.abs(p.getY()-anchor.getY())<=3)f.hit(p,run.attack("Taraket ground slam",Native950BossAttack.Type.MELEE,4000,5000).build());walls.add(new Wall(anchor.getX(),anchor.getY(),direction,f.now()));});}
 public void playerDied(Native950BossFight af,Player p){specials.left(p,Native950BossFight.Leave.DEATH);mastery.left(p,Native950BossFight.Leave.DEATH);}
 public void left(Native950BossFight af,Player p,Native950BossFight.Leave why){specials.left(p,why);mastery.left(p,why);}
 void achievementDefeat(Set<Player> eligible){
  mastery.defeated(eligible);
  // Wiki Dextrous Crystal / Sinister Crystal / Tank and Spank: normal-mode survivors at the killing blow.
  // The shared death owner calls this before removing adds or clearing these references.
  boolean hasBloated=achievementAlive(bloated,26057),hasCarrier=achievementAlive(carrier,26056);
  for(Player p:eligible){
   if(hasBloated)Native950AchievementEvents.mark(p,1596,0);
   if(hasCarrier)Native950AchievementEvents.mark(p,1597,0);
   if(hasBloated&&hasCarrier)Native950AchievementEvents.mark(p,1598,0);
  }
 }
 private boolean achievementAlive(NPC n,int id){return n!=null&&n.getId()==id&&adds.contains(n)&&Native950BossBattle.of(n)==run.battle&&!n.isDead()&&!n.hasFinished()&&n.getHitpoints()>0;}
 void cleared(){specials.clear();mastery.clear();rifts.clear();skeletons.clear();walls.clear();east=west=bloated=carrier=null;crystals=rotation=0;flying=ranged=finalPhase=false;}
 final class Rift extends Passive {public void died(Native950BossFight af,Player p){mastery.riftDied(af);}}
 final class Minion implements Native950BossEncounter{final int attempt=generation;Native950BossFight owned;boolean counted;public void attached(Native950BossFight af){owned=af;af.setRespawn(Native950BossFight.Respawn.NEVER);af.setDefences(Native950BossProfiles.defences(run.KEY,af.npc().getId()));if(f.target()!=null)af.aggress(f.target());}public Native950BossAreas.Area arena(Native950BossFight af){return Native950ShadowReefTaraket.this.arena(f);}public boolean tick(Native950BossFight af){if(af.target()!=null&&af.now()>=af.nextAttackTick()){Native950BossProfiles.Row row=Native950BossProfiles.row(run.KEY,af.npc().getId());if(!af.lineOfSight(af.target(),row.primaryStyle==0?1:7))return false;af.setNextAttack(Math.max(1,row.speedTicks));af.hitLater(af.target(),run.attack("Taraket summoned dead",Native950BossAttack.Type.values()[row.primaryStyle],0,row.maxLifePoints[row.primaryStyle]).build(),1);}return false;}public void died(Native950BossFight af,Player p){if(counted||af!=owned||af.encounter()!=this||attempt!=generation||!started||done||!af.npc().isDead()||Native950BossBattle.of(af.npc())!=run.battle||!adds.contains(af.npc())||!skeletons.contains(af.npc())||(af.npc().getId()!=26060&&af.npc().getId()!=26061))return;if(Native950AchievementImpact.deferDeath(af,()->died(af,p)))return;counted=true;specials.skeletonDied(af,p);}}
 static final class Wall{final int x,startY,direction;final long started,until;Wall(int x,int y,int direction,long now){this.x=x;startY=y;this.direction=direction;started=now;until=now+20;}}
}

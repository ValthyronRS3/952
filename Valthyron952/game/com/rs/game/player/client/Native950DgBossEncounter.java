package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
/** Shared room lifecycle; every boss mechanic belongs to its own themed script. */
final class Native950DgBossEncounter implements Native950BossEncounter {
 final Native950BDungeoneeringFloorBosses module;final Native950BossBattle battle;final Player player;final Native950Dungeoneering.Run run;final Native950DgBossData.Room room;
 Native950BossFight f;NPC npc;boolean complete;Native950BossObjects.Handle exit;final List<NPC> adds=new ArrayList<>();final List<Native950BossObjects.Handle> objects=new ArrayList<>();Native950DgFrozen frozen;Native950DgAbandoned abandoned;Native950DgFurnished furnished;Native950DgOccult occult;Native950DgWarped warped;Native950DgMechanics mechanics;
 Native950DgBossEncounter(Native950BDungeoneeringFloorBosses m,Native950BossBattle b,Player p,Native950Dungeoneering.Run run,Native950DgBossData.Room room){module=m;battle=b;player=p;this.run=run;this.room=room;}
 void start(){if(Arrays.asList("horde","geomancer","bulwark","cursebearer","shadowforger","ballak").contains(room.key))mechanics=abandoned=new Native950DgAbandoned(this);else if(Arrays.asList("rammer","stomp","harlakk","lexicus","sagittare","nightgazer").contains(room.key))mechanics=furnished=new Native950DgFurnished(this);else if(Arrays.asList("runebound","trio","grave","necrolord","fleshspoiler","yklagor").contains(room.key))mechanics=occult=new Native950DgOccult(this);else if(Arrays.asList("dreadnaut","blink","gulega","hope","worldgorger","kalger").contains(room.key))mechanics=warped=new Native950DgWarped(this);else mechanics=frozen=new Native950DgFrozen(this);npc=battle.spawn(room.npc(player),room.home(),this);}
 long now(){return Native950BossClock.now();}WorldTile tile(int x,int y){return battle.tile(room.source(x,y));}WorldTile source(WorldTile t){return Native950BossAreas.sourceOf(battle.instance(),t);}
 boolean live(){return !complete&&!battle.closed()&&!player.hasFinished()&&Native950BDungeoneeringFloorBosses.owns(player)&&battle.arena().contains(player);}
 void later(int ticks,String label,Runnable work){battle.after(ticks,label,b->{if(live())work.run();});}
 public void attached(Native950BossFight fight){f=fight;npc=f.npc();f.setRespawn(Native950BossFight.Respawn.NEVER);f.setTarget(player);f.setNextAttack(5);mechanics.start();}
 public boolean allowsBlockedHome(){return room.key.equals("stomp")||room.key.equals("shadowforger")||room.key.equals("kalger");}
 public Player selectTarget(Native950BossFight f,List<Player> eligible,Player current,Native950BossFight.Threat threat){for(Player q:eligible)if(q==player)return player;return run.generated!=null&&!eligible.isEmpty()?eligible.get(0):null;}
 public boolean wantsIdleTicks(Native950BossFight f){return true;}
 public boolean move(Native950BossFight f){return mechanics.hold();}
 public boolean tick(Native950BossFight f){if(!live()||player.isDead())return false;mechanics.tick();if(now()>=f.nextAttackTick()&&!npc.isStunned()&&!mechanics.busy()){mechanics.attack();f.setNextAttack(Math.max(1,mechanics.attackDelay()>0?mechanics.attackDelay():f.profile().attackSpeed));}return false;}
 public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(!live()){hit.setLifePoints(0);return;}mechanics.incoming(hit);}
 public int lethal(Native950BossFight f,Native950BossFight.Incoming hit){return mechanics.lethal(hit);}
 public void died(Native950BossFight f,Player p){if(mechanics.died())finish();}
 void finish(){if(complete)return;complete=true;cleanup();run.bossDefeated=true;Native950DgTasks.bossDefeated(player,run);if(run.generated!=null)for(Player m:new ArrayList<>(run.generated.members)){Native950Dungeoneering.Run r=Native950Dungeoneering.run(m);if(r!=null&&r.generated==run.generated){r.bossDefeated=true;if(m!=player)m.sendMessage("The floor boss is defeated. Climb the ladder to complete your floor.");}}Native950DgBossLoot.won(this);exit=openExitLadder();player.sendMessage("The floor boss is defeated. Climb the ladder to complete your floor.");}
 /** Wiki Strange wall (Dungeoneering): wall lowers to the themed End-dungeon ladder (wall id + 1). */
 static final int[] STRANGE_WALL={49695,49697,49699,53747,55483},EXIT_LADDER={49696,49698,49700,53748,55484};
 static boolean isExitLadder(int id){for(int x:EXIT_LADDER)if(x==id)return true;return false;}
 static int ladderForWall(int wall){for(int i=0;i<STRANGE_WALL.length;i++)if(STRANGE_WALL[i]==wall)return EXIT_LADDER[i];return -1;}
 /** Replace the room's Strange wall with its ladder; fall back to the Matrix south-wall ladder tile only if missing. */
 Native950BossObjects.Handle openExitLadder(){
  WorldObject wall=findStrangeWall();
  if(wall!=null){int ladder=ladderForWall(wall.getId());if(ladder>0)return battle.placeObject(ladder,wall.getType(),wall.getRotation(),source(wall),0);}
  // Legacy openStairs fallback (frozen south wall at local 7,15) when a room template lacks the wall.
  return battle.placeObject(EXIT_LADDER[0],10,3,room.source(7,15),0);
 }
 WorldObject findStrangeWall(){
  for(int x=0;x<16;x++)for(int y=0;y<16;y++){
   WorldTile t=tile(x,y);if(t==null)continue;World.getRegion(t.getRegionId(),true);
   for(int type=0;type<=22;type++){WorldObject o=World.getObjectWithType(t,type);if(o==null)continue;
    for(int wall:STRANGE_WALL)if(o.getId()==wall)return o;}
  }return null;
 }
 public void playerDied(Native950BossFight f,Player p){mechanics.playerDied();Native950BossStatus.clear(p,"dg-deep-freeze");}
 void moved(int x,int y,int z){if(mechanics!=null)mechanics.moved(x,y,z);}
 void cleanup(){if(mechanics!=null)mechanics.cleanup();for(NPC n:adds)if(battle.npcs().contains(n))battle.remove(n);adds.clear();for(Native950BossObjects.Handle o:objects)o.remove();objects.clear();Native950BossStatus.clear(player,"dg-deep-freeze");}
 int max(int style){Native950BossProfiles.Row r=Native950BossProfiles.row(Native950DgBossData.KEY,npc.getId());int n=r.maxLifePoints[style];return Math.max(10,n);}
 Native950BossAttack.Builder attack(int style,String label){return Native950BossAttack.of(Native950BossAttack.Type.values()[style]).name(label).range(0,max(style)).accuracyValue(Math.max(1,Native950BossProfiles.accuracy(f.profile(),style)));}
 void typed(int style,int sequence,int projectile){if(sequence>=0)f.animate(sequence);Native950BossAttack a=attack(style,room.name).build();if(projectile>=0){f.projectile(player,projectile,Native950BossPresentation.Geometry.DEFAULT);f.hitLater(player,a,2);}else f.hit(player,a);}
 void soft(String name,int damage){f.hit(player,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name(name).hardness(Native950BossAttack.Hardness.SOFT).range(damage,damage).oversized().build());}
 WorldTile free(int x,int y,int size){for(int r=0;r<=8;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){int xx=x+dx,yy=y+dy;if(xx<1||yy<1||xx+size>15||yy+size>15)continue;WorldTile t=tile(xx,yy);if(Native950BossAreas.floorFree(t,size))return room.source(xx,yy);}throw new IllegalStateException("No DGfloor at"+x+","+y);}
 void add(int id,int x,int y){battle.setAddRewards(id,Native950BossBattle.AddRewards.NONE);NPC n=battle.spawn(id,free(x,y,Native950BossProfiles.row(Native950DgBossData.KEY,id).size),new Native950BossEncounter(){public void attached(Native950BossFight add){add.setRespawn(Native950BossFight.Respawn.NEVER);add.setTarget(player);}public Player selectTarget(Native950BossFight f,List<Player> ps,Player current,Native950BossFight.Threat t){return ps.contains(player)?player:null;}});adds.add(n);}
}

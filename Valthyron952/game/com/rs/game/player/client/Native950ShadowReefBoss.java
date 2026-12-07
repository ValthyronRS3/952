package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
abstract class Native950ShadowReefBoss implements Native950BossEncounter {
 final Native950ShadowReefRun run;final int index;final Native950BossAreas.Area sourceArena;Native950BossFight f;boolean started,done;long start;int generation;final List<NPC> adds=new ArrayList<>();Native950AchievementTrilogy.Receipt trilogy;
 Native950ShadowReefBoss(Native950ShadowReefRun r,int index,Native950BossAreas.Area area){run=r;this.index=index;sourceArena=area;}
 public void attached(Native950BossFight f){this.f=f;f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(run.KEY,f.npc().getId()));}
 public Native950BossAreas.Area arena(Native950BossFight f){return run.area(sourceArena);}public boolean aggressive(Native950BossFight f){return false;}public boolean wantsIdleTicks(Native950BossFight f){return true;}public boolean move(Native950BossFight f){return true;}
 List<Player> players(){List<Player> ps=new ArrayList<>();for(Player p:run.session.members())if(!p.isDead()&&!p.hasFinished()&&arena(f).contains(p))ps.add(p);return ps;}
 public String attackRequested(Native950BossFight f,Player p){if(!arena(f).contains(p))return "Enter the arena before attacking.";if(index>0&&(run.progress.bosses&(1<<(index-1)))==0)return "Defeat the previous guardian of the Shadow Reef first.";begin(p);return null;}
 public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(hit.source()!=null&&!arena(f).contains(hit.source())){hit.setLifePoints(0);return;}if(index>0&&(run.progress.bosses&(1<<(index-1)))==0){hit.setLifePoints(0);return;}if(!started&&hit.source()!=null)begin(hit.source());}
 void begin(Player p){if(started||done)return;started=true;Native950BossHud.track(run.battle,f.npc(),4411+index);Native950BossHud.mode(run.battle,run.progress.story?-1:1);start=f.now();generation++;run.beginBoss(index,players().size());f.aggress(p);f.setTarget(p);f.setNextAttack(4);began();}
 void began(){}void step(){}void cleared(){}
 // BOSSAUTH elite: transcript lines (lines.tsv), overhead + chatbox; a delayed line is dropped when the attempt ends.
 int say(String speaker,String event,Player addressed){final int g=generation;return Native950BossEliteDungeonsLines.speak(run.KEY,speaker,event,f,this::players,()->started&&!done&&g==generation,addressed);}
 static int constant(String name){return Native950BossAttacks.load(Native950BTheShadowReef.KEY).constant(name);}
 // Read encounter conditions while its adds and attempt state still exist.
 void achievementDefeat(Set<Player> eligible){}
 private void achievementDefeat(Native950BossFight fight){
  if(Native950AchievementImpact.failed(fight)||!started||fight!=f||run.progress.story||run.battle.closed()||run.battle.practice()||(run.progress.bosses&(1<<index))!=0||!fight.npc().isDead()||Native950BossBattle.of(fight.npc())!=run.battle)return;
  Set<Player> eligible=new LinkedHashSet<>(Native950BossLoot.ranking(run.battle,fight.npc()).keySet());
  eligible.removeIf(p->p.isDead()||p.hasFinished()||Native950BossInstances.of(p)!=run.session||!arena(fight).contains(p));
  Native950AchievementEliteSpeed.reef(this,eligible);
  achievementDefeat(Collections.unmodifiableSet(eligible));
 }
 public boolean tick(Native950BossFight f){if(started&&!done&&f.target()!=null&&!f.npc().isStunned()&&f.now()>=f.nextAttackTick())step();return false;}
 void world(){if(!started||done)return;if(players().isEmpty())resetFight();}
 void resetFight(){trilogy=null;Native950BossHud.untrack(run.battle,f.npc());started=false;generation++;f.disengage();f.npc().setHitpoints(f.profile().hp);f.npc().resetReceivedDamage();f.setInvulnerable(false);f.setUntargetable(false);clearAdds();cleared();}
 void clearAdds(){for(NPC n:new ArrayList<>(adds))if(Native950BossBattle.of(n)==run.battle)run.battle.remove(n);adds.clear();}
 public void died(Native950BossFight f,Player p){if(f==null||f!=this.f||f.encounter()!=this||done||!started||run.battle.closed()||f.battle()!=run.battle||Native950BossBattle.of(f.npc())!=run.battle||!f.npc().isDead()||(index==0?run.leviathan:index==1?run.taraket:run.ambassador)!=this||(run.progress.bosses&(1<<index))!=0)return;if(Native950AchievementImpact.deferDeath(f,()->died(f,p)))return;trilogy=Native950AchievementTrilogy.reef(this);achievementDefeat(f);Native950BossHud.untrack(run.battle,f.npc());done=true;started=false;generation++;clearAdds();cleared();run.bossDone(index,f,f.now()-start);}
 WorldTile clearNear(WorldTile actual,int size){for(int ring=0;ring<=8;ring++)for(int x=actual.getX()-ring;x<=actual.getX()+ring;x++)for(int y=actual.getY()-ring;y<=actual.getY()+ring;y++){WorldTile at=new WorldTile(x,y,actual.getPlane());if(arena(f).contains(at)&&Native950BossAreas.floorFree(at,size))return at;}throw new IllegalStateException("No arena floor near "+actual);}
 void later(int ticks,String name,Runnable r){int token=generation;run.battle.after(ticks,name,b->{if(started&&!done&&generation==token)r.run();});}
 class Passive implements Native950BossEncounter {public void attached(Native950BossFight f){f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(run.KEY,f.npc().getId()));}public boolean aggressive(Native950BossFight f){return false;}public boolean move(Native950BossFight f){return true;}public boolean tick(Native950BossFight f){return false;}public Native950BossAreas.Area arena(Native950BossFight f){return Native950ShadowReefBoss.this.arena(Native950ShadowReefBoss.this.f);}}
}

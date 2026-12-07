package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

final class Native950BHelwyr extends Native950BHeartGeneral {
 Native950BHelwyr(){super(1);}
 void spawn(Native950BossBattle b){b.setLootPolicy(Native950HeartLoot.policy(1));b.setAddRewards(22439,Native950BossBattle.AddRewards.TASKS_ONLY);b.setAddRewards(28183,Native950BossBattle.AddRewards.TASKS_ONLY);b.spawn(room.id,room.home,new Encounter(b));}
 static final int[][] MUSHROOMS={{3282,6894},{3287,6894},{3292,6893},{3296,6894},{3301,6893},{3282,6889},{3287,6889},{3292,6889},{3297,6889},{3302,6888},{3282,6884},{3287,6884},{3292,6884},{3297,6884},{3301,6883},{3282,6879},{3287,6879},{3292,6879},{3297,6879},{3302,6879},{3282,6874},{3286,6874},{3291,6874},{3296,6874},{3301,6874}};
 static final class Gas {final WorldTile tile;Native950BossObjects.Handle object;final long until,live;Gas(WorldTile t,Native950BossObjects.Handle o,long until){this(t,o,until,0);}Gas(WorldTile t,Native950BossObjects.Handle o,long until,long live){tile=t;object=o;this.until=until;this.live=live;}} // BOSSAV av-gwd2: the mushroom grows (object + gas) when the nature orb lands
 /** BOSSAUTH heart: every number below is a cited row of R/bosses/helwyr/attacks.tsv (Native950BHeartGeneralData). */
 static final String KEY="helwyr";
 static final class Encounter implements Native950BossEncounter {
  final Native950BossBattle b;final boolean hard;final List<NPC> alphas=new ArrayList<>();final List<Gas> gases=new ArrayList<>();final Map<Player,Integer> gasTicks=new IdentityHashMap<>();final Map<Player,Boolean> running=new IdentityHashMap<>();final Map<Player,Native950BossStatus.Effect> bleeds=new IdentityHashMap<>();int step,howls,generation;long held;
  /**
   * BOSSAUTH heart: the hard-mode mushroom barrage follows the alphas step on a timer, not a rotation slot (Helwyr/Strategies
   * Hard mode: "Helwyr may perform an aid of nature attack before the mushroom barrage starts if too many auto-attacks are
   * skipped"); while it runs he makes no auto-attacks "although he will still try to chase the player", and "the aid of nature
   * attack [is] used immediately after this one".
   */
  long barrageAt,barrageUntil;boolean natureSinceSummon;
  Encounter(Native950BossBattle b){this.b=b;hard=b.hardMode();}
  int c(String name){return Native950BHeartGeneralData.constant(KEY,name);}
  String r(String base){return Native950BHeartGeneralData.row(base,hard);}
  public void attached(Native950BossFight f){f.setDefences(Native950BossDefences.builder().stunImmune(true).bindImmune(true).build());f.setRun(true);f.setRespawn(Native950BossFight.Respawn.MODULE);Native950BHeartVisuals.seq(f,"h.spawn");Native950BHeartVisuals.spot(f,"h.spawnGfx");Native950BHeartVisuals.spot(f,"h.spawnGfx2");Native950BHeartVisuals.hud(f,hard?"hud.hard":"hud.normal",hard,0);f.setNextAttack(Native950BHeartGeneralData.cooldown(KEY,r("Claw")));}
  public boolean wantsIdleTicks(Native950BossFight f){return true;}
  public boolean move(Native950BossFight f){return f.now()<held||f.target()==null||f.distance(f.target())<=c("autoReach");}
  public boolean tick(Native950BossFight f){if(f.npc().isDead())return false;gasTick(f);
   if(hard&&barrageAt>0&&f.now()>=barrageAt&&f.now()>=held){barrageAt=0;barrage(f);return false;}
   if(f.now()<held||f.now()<barrageUntil||f.now()<f.nextAttackTick()||f.target()==null)return false;
   f.face(f.target());f.setNextAttack(Native950BHeartGeneralData.cooldown(KEY,r("Claw")));int slot=step++;if(step>=c("rotationSlots"))step=0;
   if(slot==c("natureSlot"))nature(f);else if(slot==c("rendSlot"))rend(f);else if(slot==c("thrashSlot"))thrash(f);
   else if(slot==c("howlSlot")){if(hard&&howls>=c("howlsBeforeRend"))rend(f);else howl(f);if(hard){barrageAt=f.now()+c("barrageDelayTicks");natureSinceSummon=false;}}
   else if(f.distance(f.target())<=c("autoReach")){Native950BHeartVisuals.seq(f,"h.claw");f.hit(f.target(),Native950BHeartGeneralData.attack(KEY,r("Claw"),"Helwyr claw"));}
   else f.setNextAttack(c("autoSkipTicks"));return false;}
  static final int NATURE_FLIGHT=2;
  void nature(Native950BossFight f){natureSinceSummon=true;f.say("Nature, lend me your aid!");Native950BHeartVisuals.seq(f,"h.nature");Native950BHeartVisuals.spot(f,"h.natureLaunch");List<int[]> candidates=new ArrayList<>(Arrays.asList(MUSHROOMS));int count=hard?c("natureOrbsHard"):aliveAlphas()>0?c("natureOrbsBoosted"):c("natureOrbs");int flight=c("natureFlightTicks"),life=c("gasLifeTicks");
   if(hard&&f.target()!=null)candidates.sort(Comparator.comparingInt(x->{WorldTile t=b.tile(Native950HeartRoom.tile(x[0],x[1]));return Math.max(Math.abs(t.getX()-f.target().getX()),Math.abs(t.getY()-f.target().getY()));}));
   for(int i=0;i<count&&!candidates.isEmpty();i++){int[] point=candidates.remove(hard?0:f.random().between(0,candidates.size()-1));WorldTile source=Native950HeartRoom.tile(point[0],point[1]),tile=b.tile(source);boolean active=false;for(Gas g:gases)if(g.tile.matches(tile))active=true;if(active)continue;WorldObject original=World.getObjectWithSlot(tile,2);int type=original==null?10:original.getType(),rotation=original==null?0:original.getRotation();Gas gas=new Gas(tile,null,f.now()+flight+life,f.now()+flight);gases.add(gas);Native950BHeartVisuals.proj(f,Native950BHeartVisuals.mouth(f.npc()),tile,"h.natureOrb",flight,Native950BHeartVisuals.START_HEIGHT,Native950BHeartVisuals.GROUND);int token=generation;b.after(flight,"Helwyr mushroom grows",battle->{if(token!=generation||!gases.contains(gas))return;gas.object=Native950BossObjects.place(b,101900,type,rotation,source,life);Native950BHeartVisuals.tile(f,tile,"h.natureImpact");Native950BHeartVisuals.tile(f,tile,"h.gas");});}
  }
  /** BOSSAUTH heart: "in a gas cloud for more than 4.2 seconds ... bound for 2.4 seconds" - one bind per 7 ticks in the gas, not a bind every tick after the seventh. */
  void gasTick(Native950BossFight f){for(Iterator<Gas> it=gases.iterator();it.hasNext();){Gas g=it.next();if(f.now()>=g.until){if(g.object!=null)g.object.remove();Native950BHeartVisuals.tile(f,g.tile,"h.gasEnd");it.remove();}}
   int radius=c("gasRadius"),bindAfter=c("gasBindAfterTicks");Set<Player> in=new HashSet<>();for(Player p:f.eligible()){for(Gas g:gases)if(f.now()>=g.live&&p.withinDistance(g.tile,radius)){in.add(p);break;}if(!in.contains(p))continue;
    running.putIfAbsent(p,p.getRun());p.setRun(false);int ticks=gasTicks.getOrDefault(p,0)+1;if(ticks>bindAfter){f.bind(p,c("gasBindTicks"));ticks=0;}gasTicks.put(p,ticks);f.hit(p,Native950BHeartGeneralData.attack(KEY,r("Mushroom gas"),"Mushroom gas"));}
   for(Player p:new ArrayList<>(running.keySet()))if(!in.contains(p)){p.setRun(running.remove(p));gasTicks.remove(p);}
  }
  /** BOSSAUTH heart: "YOU. WILL. BLEED!" (Helwyr/Strategies); hard mode disables protection prayers/curses before impact for 4.8 s and hits 6,000-7,000. */
  void rend(Native950BossFight f){Player target=f.target();if(target==null)return;Native950BossAttack row=Native950BHeartGeneralData.attack(KEY,r("Rake and rend"));f.say("YOU. WILL. BLEED!");Native950BHeartVisuals.seq(f,"h.rake");Native950BHeartVisuals.spot(f,"h.rakeGfx");held=f.now()+Native950BHeartGeneralData.cooldown(KEY,r("Rake and rend"));f.setNextAttack(Native950BHeartGeneralData.cooldown(KEY,r("Rake and rend")));int sx=Integer.signum(target.getX()-(f.npc().getX()+2)),sy=Integer.signum(target.getY()-(f.npc().getY()+2)),token=generation,reach=c("rendReach");
   b.after(row.telegraphTicks(),"Helwyr rake and rend",battle->{if(token!=generation)return;for(Player p:f.eligible()){int x=p.getX()-(f.npc().getX()+2),y=p.getY()-(f.npc().getY()+2);if(f.distance(p)==0||f.distance(p)>reach||x*sx+y*sy<=0)continue;if(hard){int off=c("prayerDisableTicks");Native950BHeartGeneralData.disableProtection(p,off);Native950BHeartVisuals.buff(f,p,"buff.prayersOff",off);}f.hit(p,Native950BHeartGeneralData.builder(KEY,r("Rake and rend"),"Rake and rend").onLand(l->bleed(f,l.target())).build());}});
  }
  void thrash(Native950BossFight f){Player target=f.randomOf(f.eligible());if(target==null)return;f.say("You cannot escape me. Aaaargh!");f.face(target);Native950BHeartVisuals.seq(f,"h.pounce");WorldTile tile=new WorldTile(target.getX()-2,target.getY()+1,1);boolean leaps=b.arena().contains(tile)&&Native950BossAreas.floorFree(tile,5);if(leaps)f.teleport(tile);held=f.now()+c("thrashRecoverTicks");f.setNextAttack(c("thrashRecoverTicks"));int token=generation,every=Native950BHeartGeneralData.cooldown(KEY,r("Thrash")),reach=c("thrashReach");b.after(Native950BHeartVisuals.REAPPEAR,"Helwyr thrashes",battle->{if(token==generation&&!f.npc().isDead())Native950BHeartVisuals.seq(f,"h.thrash");});for(int i=1;i<=c("thrashHits");i++)b.after(i*every,"Helwyr thrash",battle->{if(token!=generation)return;for(Player p:f.eligible())if(f.distance(p)<=reach)f.hit(p,Native950BHeartGeneralData.builder(KEY,r("Thrash"),"Thrash").onLand(l->bleed(f,l.target())).build());});}
  /**
   * BOSSAUTH heart: Bleeding (status page, revid 37004884): 50 (hard 100) soft typeless every 1.2 s per stack, "Additional
   * applications reset the duration and increase the damage", capping at 5 stacks, 27 s. The first stack says "Helwyr's attacks
   * cause you to lose blood."; every further one says "Helwyr's continued attacks cause you to lose even more blood!" as a
   * filterable message (Helwyr update history, 24 February 2020).
   */
  void bleed(Native950BossFight f,Player p){int ticks=c("bleedTicks");Native950BossAttack tick=Native950BHeartGeneralData.attack(KEY,r("Bleed"));Native950BossStatus.Effect effect=bleeds.get(p);boolean first=effect==null;if(first){effect=f.effect(p,"helwyr-bleed",1,ticks,new Native950BossStatus.Spec().maxStacks(c("bleedMaxStacks")).freedomClears(true).icon(Native950BHeartVisuals.id("helwyr","buff.bleeding")).onChange((q,count)->{if(count==0){bleeds.remove(q);f.clearDot(q,"helwyr-bleed");}}));bleeds.put(p,effect);}else{effect.add(1);effect.refresh(ticks);}
   if(first)p.sendMessage("Helwyr's attacks cause you to lose blood.");else p.sendFilteredMessage("Helwyr's continued attacks cause you to lose even more blood!");
   final int perStack=tick.maxLifePoints();f.dot(p,Native950BossDot.builder("helwyr-bleed").interval(Native950BHeartGeneralData.cooldown(KEY,r("Bleed"))).untilTick(f.now()+ticks).lifePoints((landing,random)->{Native950BossStatus.Effect current=bleeds.get(landing.target());return current==null?0:perStack*current.stacks();}).type(Native950BossAttack.Type.TYPELESS,Native950BossAttack.Hardness.SOFT).freedomClears(true).build());}
  int aliveAlphas(){int count=0;for(NPC n:alphas)if(!n.isDead()&&!n.hasFinished())count++;return count;}
  /** BOSSAUTH heart: no overhead line (the wiki quotes none for the howl; "Aroo!" was invented). */
  void howl(Native950BossFight f){Native950BHeartVisuals.seq(f,"h.howl");Native950BHeartVisuals.spot(f,"h.howlGfx");howls++;int count=Math.min(c("alphasPerHowl"),c("alphaCap")-aliveAlphas());for(int i=0;i<count;i++){WorldTile at=null;for(int dx=-2;dx<=6&&at==null;dx++)for(int dy=-2;dy<=6;dy++){WorldTile tile=f.npc().transform(dx,dy,0);if(!b.arena().contains(tile)||!Native950BossAreas.floorFree(tile,1))continue;boolean used=false;for(NPC n:alphas)if(!n.isDead()&&n.matches(tile))used=true;if(!used){at=tile;break;}}if(at!=null)alphas.add(b.spawn(22439,Native950BossAreas.sourceOf(b.instance(),at),new Alpha()));}}
  void barrage(Native950BossFight f){int length=c("barrageTicks");barrageUntil=f.now()+length;f.setNextAttack(length);if(!natureSinceSummon)step=c("natureSlot");int token=generation,waves=c("barrageWaves"),gap=c("barrageWaveTicks"),radius=c("barrageRadius");Native950BossAttack blast=Native950BHeartGeneralData.attack(KEY,"Mushroom barrage (hard)","Mushroom barrage");int fuse=blast.telegraphTicks();for(int wave=0;wave<waves;wave++){final int safe=wave;b.after(1+wave*gap,"Mushroom barrage warning",battle->{if(token!=generation)return;for(int i=0;i<MUSHROOMS.length;i++){if(i/5==safe)continue;WorldTile tile=b.tile(Native950HeartRoom.tile(MUSHROOMS[i][0],MUSHROOMS[i][1]));boolean active=false;for(Gas g:gases)if(g.tile.matches(tile))active=true;if(active)continue;WorldObject dormant=World.getObjectWithSlot(tile,2);if(dormant!=null&&dormant.getId()==101899)Native950BHeartVisuals.loc(f,dormant,"mushroom.swell");f.areaHit(tile,radius,blast,fuse);b.after(fuse,"Mushroom barrage burst",burst->{if(token==generation)Native950BHeartVisuals.tile(f,tile,"h.barrageBurst");});}});}}
  /** The room's own effects (gas, mushrooms, run state, bleeds, timers); the alphas are handled by the caller. */
  void clearRoom(Native950BossFight f){generation++;barrageAt=barrageUntil=0;for(Gas gas:gases)if(gas.object!=null)gas.object.remove();gases.clear();for(Player p:new ArrayList<>(running.keySet()))p.setRun(running.get(p));running.clear();gasTicks.clear();for(Native950BossStatus.Effect e:new ArrayList<>(bleeds.values()))e.clear();bleeds.clear();}
  void clear(Native950BossFight f){clearRoom(f);for(NPC n:alphas)if(!n.hasFinished())b.remove(n);alphas.clear();}
  /** BOSSAUTH heart: "The alphas don't die off immediately as soon as he's killed, rather persisting for around 3 seconds before doing so." */
  public void died(Native950BossFight f,Player killer){if(b.achievementHeart!=null)b.achievementHeart.alphas=aliveAlphas();Native950HeartLoot.completed(f,1);clearRoom(f);List<NPC> pack=new ArrayList<>(alphas);alphas.clear();if(!pack.isEmpty())b.after(c("alphaLingerTicks"),"Cywir alphas die",x->{for(NPC n:pack)if(!n.isDead()&&!n.hasFinished()&&Native950BossBattle.of(n)==b)b.kill(n,true);});Native950BHeartVisuals.hudOff(f);Native950BHeartGeneralData.respawnAfter(b,KEY,"Helwyr respawns",f::respawn,()->f.npc().isDead());}
  public void reset(Native950BossFight f){clear(f);step=howls=0;held=0;natureSinceSummon=false;f.heal(f.maxLifePoints());f.setNextAttack(Native950BHeartGeneralData.cooldown(KEY,r("Claw")));}
  public void respawned(Native950BossFight f){b.resetParticipants();reset(f);int token=generation;b.after(Native950BHeartVisuals.REAPPEAR,"Helwyr returns",x->{if(token==generation&&!f.npc().isDead()){Native950BHeartVisuals.seq(f,"h.spawn");Native950BHeartVisuals.spot(f,"h.spawnGfx");Native950BHeartVisuals.spot(f,"h.spawnGfx2");Native950BHeartVisuals.hud(f,hard?"hud.hard":"hud.normal",hard,0);}});} // BOSSAV av-gwd2: the respawn teleports him home; spawn on the re-add tick
  public void left(Native950BossFight f,Player p,Native950BossFight.Leave why){Boolean run=running.remove(p);if(run!=null)p.setRun(run);gasTicks.remove(p);Native950BossStatus.Effect e=bleeds.remove(p);if(e!=null)e.clear();}
 }
 static final class Alpha implements Native950BossEncounter {public void attached(Native950BossFight f){f.setRespawn(Native950BossFight.Respawn.NEVER);f.setRun(true);Native950BHeartVisuals.seq(f,"a.spawn");}public boolean move(Native950BossFight f){return f.target()!=null&&f.distance(f.target())<=Native950BHeartGeneralData.constant(KEY,"autoReach");}public boolean tick(Native950BossFight f){String row=Native950BHeartGeneralData.row("Cywir alpha bite",f.battle().hardMode());if(f.npc().isDead()||f.npc().isStunned()||f.now()<f.nextAttackTick()||f.target()==null||f.distance(f.target())>Native950BHeartGeneralData.constant(KEY,"autoReach"))return false;f.setNextAttack(Native950BHeartGeneralData.cooldown(KEY,row));Native950BHeartVisuals.seq(f,"a.bite");f.hit(f.target(),Native950BHeartGeneralData.attack(KEY,row,"Cywir alpha bite"));return false;}}
 static Native950BossAttack typeless(int min,int max,String name,boolean hard){return Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name(name).range(min,max).hardness(hard?Native950BossAttack.Hardness.HARD:Native950BossAttack.Hardness.SOFT).build();}
}

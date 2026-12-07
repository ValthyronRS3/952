package com.rs.game.player.client;

import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.*;import java.util.*;

/** Current wiki rotations; timings without published values are enumerated in the resource limits ledger. */
final class Native950BKalphiteKingEncounter implements Native950BossEncounter,Native950BossBattle.Script {
 static final String KEY=Native950BKalphiteKing.KEY;
 static final String[][] ROTATIONS={{"Dismember","Quake","Shove","Slaughter","Dismember","Charge","Quake","Slaughter","Beetlejuice"},{"Wrack","Impact","Stun Aura","Impact","Combust","Dig","Wild Magic","Wrack","Charge"},{"Binding Shot","Fragmentation Shot","Stun Aura","Autoattack","Autoattack","Beetlejuice","Incendiary Shot","Binding Shot","Fragmentation Shot","Dig"}};
 final Native950BossAttacks attacks=Native950BossAttacks.load(KEY);final List<Orb> orbs=new ArrayList<Orb>();
 Native950BossFight fight;int step,thresholds,aura;boolean skip,revived,immortalityUsed;long next,heldUntil,auraUntil,barricadeUntil,immortalityUntil,lastContact,generation;
 // BOSSAUTH fronts: Strategies 37165415 Overview - "unable to attack his target for more than 10 seconds, he will immediately change
 // his combat form and rapidly heal for 26,000 health until he attacks or is attacked": ONE form change per such episode (the
 // episode ends when he attacks or is attacked), then the heals; the old code re-rolled the form on every unreachable tick.
 boolean safespot;
 String lastAttack="Spawn";
 Native950AchievementKalphiteWalls walls=new Native950AchievementKalphiteWalls(this);
 Native950AchievementKalphiteKing.Trace achievement=new Native950AchievementKalphiteKing.Trace();
 public void attached(Native950BossFight f){fight=f;f.setDefences(Native950BossDefences.NOTHING);f.battle().setScript(this);start();}
 void start(){walls=new Native950AchievementKalphiteWalls(this);achievement=new Native950AchievementKalphiteKing.Trace();step=thresholds=aura=0;skip=revived=immortalityUsed=safespot=false;generation++;orbs.clear();heldUntil=fight.now()+3;next=heldUntil;lastContact=fight.now();auraUntil=barricadeUntil=immortalityUntil=0;fight.setUntargetable(true);fight.animate(19451);Native950BossHud.track(fight.battle(),fight.npc(),32757);}
 public boolean tick(Native950BossFight f){return false;}
 public boolean move(Native950BossFight f){return f.now()<heldUntil||f.npc().getId()!=16697&&f.target()!=null&&f.lineOfSight(f.target(),15);}
 public void statusApplied(Native950BossFight f,Player p,Native950BossFight.StatusKind kind,int ticks){if(kind==Native950BossFight.StatusKind.STUN)skip=true;}
 public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){lastContact=f.now();safespot=false;react(hit);if(f.now()<barricadeUntil){hit.setLifePoints(0);return;}
  if(hit.kind()==Native950BossFight.Kind.REFLECTED)hit.setLifePoints(Math.min(500,hit.lifePoints()));
  if(hit.lifePoints()>5000)hit.setLifePoints(5000+(hit.lifePoints()-5000)*.25);
  if(aura==1&&f.now()<auraUntil){f.heal((int)Math.floor(hit.lifePoints()*.75));hit.absorb();}
 }
 void react(Native950BossFight.Incoming hit){String ability=hit.ability();if(ability==null)return;
  boolean tsunami="Tsunami".equalsIgnoreCase(ability),pulverise="Pulverise".equalsIgnoreCase(ability),bombardment="Bombardment".equalsIgnoreCase(ability);
  if(!tsunami&&!pulverise&&!bombardment)return;
  boolean matching=tsunami&&form()==0||pulverise&&form()==2||bombardment&&form()==1;
  if(matching&&!immortalityUsed&&fight.lifePoints()<30000&&fight.random().chance(.2)){immortalityUsed=true;immortalityUntil=fight.now()+50;if(hit.source()!=null)hit.source().sendMessage("The Kalphite King has activated Immortality!");return;}
  // These reaction probabilities and heal size are unpublished; explicit legacy-free approximations.
  if(fight.random().chance(1D/7D)){if(fight.random().chance(.5))barricadeUntil=fight.now()+17;else fight.heal(26000);}
 }
 public int lethal(Native950BossFight f,Native950BossFight.Incoming hit){if(!revived&&f.now()<immortalityUntil){revived=true;immortalityUntil=0;return 35000;}return 0;}
 public void died(Native950BossFight f,Player credited){generation++;orbs.clear();Native950BossHud.untrack(f.battle(),f.npc());}
 public void playerDied(Native950BossFight f,Player p){walls.left(p,Native950BossFight.Leave.DEATH);}
 public void playerRevived(Native950BossFight f,Player p){walls.left(p,Native950BossFight.Leave.DEATH);}
 public void left(Native950BossFight f,Player p,Native950BossFight.Leave why){walls.left(p,why);}
 public void respawned(Native950BossFight f){f.transform(16697+f.random().between(0,2),false);start();}
 public void reset(Native950BossFight f){start();f.npc().setHitpoints(f.npc().getMaxHitpoints());f.setInvulnerable(false);for(NPC n:new ArrayList<NPC>(f.battle().npcs()))if(n.getId()==17156){Native950BossFight add=f.battle().fight(n);if(add!=null)add.retire();}f.battle().resetParticipants();}
 public void closed(Native950BossBattle b){generation++;orbs.clear();}
 int form(){return fight.npc().getId()-16697;}
 void changeForm(int form){fight.transform(16697+form,true);fight.graphic(form==0?3750:form==1?3749:3751);step=0;skip=false;}
 public void tick(Native950BossBattle b){walls.observe();if(fight==null||fight.npc().isDead()||fight.npc().hasFinished())return;long now=fight.now();
  if(fight.untargetable()&&now>=heldUntil)fight.setUntargetable(false);tickOrbs();Player target=fight.target();if(target==null||target.isDead()||!fight.eligible().contains(target))return;
  if(now<next||now<heldUntil)return;
  if(fight.lifePoints()<=195000&&(thresholds&1)==0){thresholds|=1;summon(target,1);return;}
  if(fight.lifePoints()<=65000&&(thresholds&2)==0){thresholds|=2;summon(target,2);return;}
  boolean reachable=form()!=0?fight.lineOfSight(target,15):fight.distance(target)<=1;
  if(!reachable){if(now-lastContact>17){if(!safespot){safespot=true;changeForm((form()+1+fight.random().between(0,1))%3);}fight.heal(26000);next=now+1;}return;}
  lastContact=now;safespot=false;String[] rotation=ROTATIONS[form()];if(step>=rotation.length)step=0;
  if(skip){if(step<rotation.length-1&&!(form()==1&&step==2))step++;skip=false;}
  String attack=rotation[step++];lastAttack=attack;next=now+(form()==0?6:5);fight.setNextAttack((int)(next-now));
  execute(attack,target);
  if(now>=auraUntil&&fight.random().chance(1D/7D))setAura(fight.random().chance(.5)?1:2);
  if(step>=rotation.length&&fight.random().chance(.2))changeForm((form()+1+fight.random().between(0,1))%3);
 }
 void setAura(int value){aura=value;auraUntil=fight.now()+8;immortalityUntil=0;fight.graphic(value==1?3737:3736);}
 void later(int ticks,Runnable action){final long expected=generation;fight.battle().after(ticks,"Kalphite King action",b->{if(expected==generation&&!fight.npc().isDead()&&!fight.npc().hasFinished())action.run();});}
 void execute(String attack,Player target){
  switch(attack){
   case "Stun Aura":stunAura();break;
   case "Charge":charge(target);break;
   case "Dig":dig(target);break;
   case "Beetlejuice":beetlejuice(target);break;
   case "Quake":fight.animate(19435);fight.graphic(3734);for(Player p:players())if(fight.distance(p)<=3){Native950BossFight.Result r=hit(p,attacks.attack("Quake"));if(r.applied()&&!r.missed())fight.drainSkill(p,Skills.DEFENCE,Math.max(1,p.getSkills().getLevel(Skills.DEFENCE)/20));}break;
   case "Dismember":case "Slaughter":case "Shove":fight.animate(19449);for(Player p:players())if(front(p,target)){Native950BossFight.Result r=hit(p,attacks.attack(attack));if(r.applied()&&!r.missed()){if("Shove".equals(attack)){push(p,2);fight.lockAbilities(p,Native950BossPlayer.AbilityClass.ALL,2);}else bleed(p,attack,"Dismember".equals(attack)?8:6,"Dismember".equals(attack)?2:3,320,"Slaughter".equals(attack)?3:1);}}break;
   case "Impact":fight.animate(19448);fight.graphic(3757);for(Player p:players())if(fight.distance(p)<=15){fight.projectile(p,3758,Native950BossPresentation.Geometry.DEFAULT);Native950BossFight.Result r=hit(p,attacks.attack("Impact"));if(r.applied()&&!r.missed()){fight.graphic(p,3759);fight.stun(p,3);fight.bind(p,3);}}break;
   case "Wrack":case "Combust":case "Wild Magic":fight.animate(19448);fight.graphic(3742);for(Player p:players())if(fight.distance(p)<=15){WorldTile tile=new WorldTile(p);int flight=fight.projectile(p,3743,Native950BossPresentation.Geometry.DEFAULT);orbs.add(new Orb(tile,fight.now()+Math.max(1,flight)+7,attack));}break;
   default:ranged(attack);break;
  }
 }
 List<Player> players(){return new ArrayList<Player>(fight.eligible());}
 Native950BossFight.Result hit(Player p,Native950BossAttack attack){Native950BossFight.Result r=fight.hit(p,attack);if(aura==2&&fight.now()<auraUntil&&r.applied())fight.heal(r.lifePoints());return r;}
 void ranged(String attack){fight.animate(19450);List<Player> targets=players();Player main=fight.target();targets.sort((a,b)->a==main?-1:b==main?1:Integer.compare(fight.distance(a),fight.distance(b)));int count=0;
  for(Player p:targets){if(fight.distance(p)>15||count++>=3)continue;fight.projectile(p,3747,Native950BossPresentation.Geometry.DEFAULT);boolean connected=false;
   for(int i=0;i<3;i++){Native950BossFight.Result r=hit(p,attacks.attack("Ranged"));if(!r.applied()||r.missed())continue;connected=true;if("Incendiary Shot".equals(attack))later(5,()->hit(p,attacks.attack("Incendiary")));}
   if(connected&&"Binding Shot".equals(attack)){fight.stun(p,2);fight.bind(p,12);}else if(connected&&"Fragmentation Shot".equals(attack))bleed(p,attack,5,2,256,2);
  }
 }
 void bleed(Player p,String key,int hits,int interval,int lp,int movingMultiplier){final WorldTile initial=new WorldTile(p);
  fight.dot(p,Native950BossDot.builder("kk-"+key).interval(interval).maxHits(hits).type(Native950BossAttack.Type.TYPELESS,Native950BossAttack.Hardness.SOFT).lifePoints((l,r)->lp*(movingMultiplier>1&&!initial.matches(p)?movingMultiplier:1)).freedomClears(true).onTick(l->{if(aura==2&&fight.now()<auraUntil&&l.result()!=null)fight.heal(l.result().lifePoints());}).build());
 }
 boolean front(Player p,Player tank){if(fight.distance(p)>1)return false;NPC n=fight.npc();int[] d=direction(tank);return d[0]!=0?p.getY()>=n.getY()&&p.getY()<n.getY()+5&&(d[0]>0?p.getX()>=n.getX()+4:p.getX()<=n.getX()):p.getX()>=n.getX()&&p.getX()<n.getX()+5&&(d[1]>0?p.getY()>=n.getY()+4:p.getY()<=n.getY());}
 int[] direction(Player p){NPC n=fight.npc();int dx=p.getX()-(n.getX()+2),dy=p.getY()-(n.getY()+2);return dx>=0&&dy>=0?new int[]{1,0}:dx>=0?new int[]{0,-1}:dy<0?new int[]{-1,0}:new int[]{0,1};}
 void push(Player p,int distance){int dx=Integer.signum(p.getX()-(fight.npc().getX()+2)),dy=Integer.signum(p.getY()-(fight.npc().getY()+2));if(dx==0&&dy==0)dx=1;WorldTile to=p.transform(dx*distance,dy*distance,0);if(fight.battle().arena().contains(to)&&Native950BossAreas.floorFree(to,1))fight.knockback(p,to,2);}
 // BOSSAUTH fronts: wiki "Defensive ability reset" (Kalphite King, Beetlejuice): "The king's attack has removed your [ability] effect!"
 // per active defensive effect and "The king's attack has removed your Disruption shield!" - the reset clears them, so name them first.
 void removed(Player p){for(int row:new int[]{2,4,5,7,8,9,10,11,12,13,14,17,18}){Native950AbilityBook.Ability ab=Native950AbilityBook.byRow(3,row);if(ab!=null&&Native950DefensiveAbilities.effectRemaining(p,row)>0)p.sendMessage("The king's attack has removed your "+ab.name+" effect!");}
  if(Native950BuffBar.shown(p,Native950Abilities.ANTICIPATION_ABILITY.buff)>0)p.sendMessage("The king's attack has removed your Anticipation effect!");
  if(Native950LunarCombat.shieldActive(p)){p.getTemporaryAttributtes().remove(Native950LunarCombat.SHIELD);Native950LunarCombat.refresh(p);p.sendMessage("The king's attack has removed your Disruption shield!");}}
 void stunAura(){for(Player p:players())if(fight.distance(p)<=3){fight.stun(p,3);fight.bind(p,3);}}
 void summon(Player target,int sets){lastAttack="Marauders";stunAura();step=Math.min(step+1,ROTATIONS[form()].length);next=fight.now()+6;final WorldTile targeted=new WorldTile(target);
  later(3,()->{for(int set=0;set<sets;set++){WorldTile at=free(targeted,4);if(at!=null)spawnAdd(at);for(int i=0;i<4;i++){WorldTile west=fight.battle().tile(new WorldTile(2961+(i%2)*4,1750+(i/2)*12,0));at=free(west,4);if(at!=null)spawnAdd(at);}}});
 }
 void spawnAdd(WorldTile mapped){WorldTile source=source(mapped);fight.battle().spawn(17156,source,new Marauder());}
 WorldTile source(WorldTile mapped){WorldTile home=fight.battle().tile(Native950BKalphiteKing.HOME);return new WorldTile(mapped.getX()-home.getX()+2973,mapped.getY()-home.getY()+1758,0);}
 WorldTile free(WorldTile at,int size){for(int r=0;r<=5;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){WorldTile tile=at.transform(dx,dy,0);if(fight.battle().arena().contains(tile)&&Native950BossAreas.floorFree(tile,size))return tile;}return null;}
 void beetlejuice(Player p){fight.animate(19464);fight.graphic(3738);fight.projectile(p,3739,Native950BossPresentation.Geometry.DEFAULT);fight.graphic(p,3740);fight.stun(p,13);fight.bind(p,13);
  p.sendMessage("The Kalphite King has immobilised you while preparing a powerful attack. You're unable to move.");removed(p);fight.defensiveReset(p,10);heldUntil=fight.now()+12;next=heldUntil+1;
  later(12,()->{Player victim=fight.target();if(victim!=null&&!victim.isDead()&&fight.distance(victim)<=7)hit(victim,attacks.attack("Beetlejuice"));});
 }
 void charge(Player target){final int[] d=direction(target);final WorldTile from=new WorldTile(fight.npc());int distance=0;for(int i=1;i<=8;i++){WorldTile t=from.transform(d[0]*i,d[1]*i,0);if(!fight.battle().arena().contains(t)||!Native950BossAreas.floorFree(t,5))break;distance=i;}
  if(distance<3){fight.animate(19447);fight.graphic(3735);hit(target,attacks.attack("Wall impale"));return;}
  final int length=distance;final WorldTile end=from.transform(d[0]*length,d[1]*length,0);fight.animate(19457+Math.max(0,length-4));heldUntil=fight.now()+5;next=heldUntil+2;
  later(5,()->{for(Player p:players()){boolean caught=d[0]!=0?p.getY()>=from.getY()&&p.getY()<from.getY()+5&&p.getX()>=Math.min(from.getX(),end.getX())&&p.getX()<=Math.max(from.getX(),end.getX())+4:p.getX()>=from.getX()&&p.getX()<from.getX()+5&&p.getY()>=Math.min(from.getY(),end.getY())&&p.getY()<=Math.max(from.getY(),end.getY())+4;
    if(caught){Native950BossFight.Result impact=hit(p,attacks.attack("Charge"));WorldTile carried=new WorldTile(p);for(int step=1;step<=length;step++){WorldTile tile=p.transform(d[0]*step,d[1]*step,0);if(!fight.battle().arena().contains(tile)||!Native950BossAreas.floorFree(tile,1))break;carried=tile;}Native950ForceMovement.Plan before=p.getNextNative950ForceMovement();fight.knockback(p,carried,2);Native950ForceMovement.Plan after=p.getNextNative950ForceMovement();if(after!=before)walls.charged(p,impact,after,d[0],d[1]);}}fight.teleport(end);});
 }
 void dig(Player target){fight.animate(19453);fight.graphic(3746);fight.setUntargetable(true);heldUntil=fight.now()+12;next=heldUntil+2;
  // BOSSAUTH fronts: the warning is the King's spike surfacing near the target (Strategies "Dig"); its effect id is not proven
  // (LIMIT), and the stand-in chat line here was not authentic text, so it is gone.
  later(8,()->{if(target.isDead())return;final WorldTile centre=new WorldTile(target);later(3,()->{WorldTile destination=free(centre.transform(-2,-2,0),5);if(destination!=null)fight.teleport(destination);fight.animate(19451);fight.setUntargetable(false);for(Player p:players())if(p.withinDistance(centre,2)){hit(p,attacks.attack("Dig"));int dx=fight.random().between(-1,1),dy=fight.random().between(-1,1);WorldTile to=p.transform(dx*2,dy*2,0);if(Native950BossAreas.floorFree(to,1)&&fight.battle().arena().contains(to))fight.knockback(p,to,2);}});});
 }
 void tickOrbs(){for(Orb orb:new ArrayList<Orb>(orbs)){boolean wild="Wild Magic".equals(orb.attack);WorldTile left=wild?orb.tile.transform(-1,0,0):orb.tile,right=orb.tile.transform(1,0,0);if(fight.now()<orb.land){fight.tileGraphic(left,3743);if(wild)fight.tileGraphic(right,3743);continue;}orbs.remove(orb);fight.tileGraphic(left,3752);if(wild)fight.tileGraphic(right,3752);
   for(Player p:players())if(p.withinDistance(left,2)||wild&&p.withinDistance(right,2)){if(wild){Native950BossAttack a=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Wild Magic").lifePoints((l,r)->l.target().getMaxHitpoints()*10*.25).accuracy(Native950BossAttack.Accuracy.ALWAYS).prayer(.25).build();hit(p,a);hit(p,a);}else{Native950BossFight.Result r=hit(p,attacks.attack(orb.attack));if("Combust".equals(orb.attack)&&r.applied()&&!r.missed())bleed(p,"Combust",10,3,256,1);}}
  }}
 static final class Orb {final WorldTile tile;final long land;final String attack;Orb(WorldTile t,long tick,String a){tile=t;land=tick;attack=a;}}
 static final class Marauder implements Native950BossEncounter {
  public void attached(Native950BossFight f){f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(KEY,17156));f.animate(19492);f.graphic(3748);}
  public boolean move(Native950BossFight f){return f.target()!=null&&f.lineOfSight(f.target(),10);}
  public boolean tick(Native950BossFight f){if(f.target()==null||f.now()<f.nextAttackTick()||!f.lineOfSight(f.target(),10))return false;Player p=f.target();f.setNextAttack(6);f.animate(19472);boolean melee=f.distance(p)<=1;
   Native950BossAttack a=Native950BossAttack.of(melee?Native950BossAttack.Type.MELEE:Native950BossAttack.Type.MAGIC).name("Exiled kalphite marauder").range(0,melee?1676:720).onLand(l->{if(l.result()!=null&&l.result().lifePoints()>0){if(p.getPoisonImmune()>com.rs.utils.Utils.currentTimeMillis()){p.setPoisonImmune(Math.max(com.rs.utils.Utils.currentTimeMillis(),p.getPoisonImmune()-600));p.sendMessage("Your immunity to poison has been worn away slightly by your opponent");}else f.poison(p,27,17,Native950BossDot.Decay.LINEAR);}}).build();
   if(melee)f.hit(p,a);else f.projectileHit(p,a,2731,Native950BossPresentation.Geometry.DEFAULT);return false;}
  public void died(Native950BossFight f,Player credited){Native950BKalphiteKingRewards.marauder(f,credited);}
 }
}

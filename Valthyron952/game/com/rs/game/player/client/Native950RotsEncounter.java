package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.*;import java.util.*;
/**
 * One Barrows brother of Rise of the Six. BOSSAUTH sanctum: the attack orders follow The Barrows: Rise of the Six/Strategies
 * rev 37017021 ("Attack rotations", the brother tabs) and the 950 boss-guide structs 30581-30608; every number is an
 * attacks.tsv constant (page, section, revid, quote; unpublished numbers carry an APX-rots-* flag).
 * Ordinals: 0 Ahrim, 1 Dharok, 2 Guthan, 3 Karil, 4 Torag, 5 Verac.
 * Modes: 0 idle, 1 spin (Hurricane, Turret of Fire / Lightning Conductor, Deathcopter), 2 Greatest Axe, 3 Whack, 4 Impale,
 * 5 Soulspot, 6 Deathcopter signal, 7 Wall Slam, 8 Telejump (Shadow Pits / Bombard), 9 Portal Dash.
 * Sequences: every special plays the sequence and spot its 950 boss-guide struct pairs with that brother's own NPC id
 * (param 4834 npc, 4835 sequence, 4836/4837 spot sequence/model -> spot id): 30584 Telejump 21917 + 2873, 30586/30597
 * Turret of Fire / Lightning Conductor 21911 + 4409/4408, 30588 Greatest Axe 21940 + 4406, 30589/30602/30605 Wall Slam
 * 21948, 30590/30593/30600 Hurricane 21941 + 4415, 30592 Impale 21944, 30594/30601/30606 Throw 21929, 30596 Portal Dash
 * 21917 + 4414, 30598 Bombard 18224 + 4410, 30603 Whack 21935, 30607 Deathcopter 21942. The looping ones (the stands of
 * the legacy special renders 2989/2990/2984/2988) are replayed at their own length: the 950 NPC encoder has no render
 * (BAS) override block. Auto-attacks: see AUTO_SEQ.
 */
final class Native950RotsEncounter implements Native950BossEncounter {
 static final Native950BossAttacks A=Native950BossAttacks.load(Native950BRiseOfTheSix.KEY);
 static int c(String name){return A.constant(name);}
 static final int AHRIM=0,DHAROK=1,GUTHAN=2,KARIL=3,TORAG=4,VERAC=5;
 static final int TELEJUMP_SEQ=21917,SPIN_SEQ=21911,AXE_SEQ=21940,WALL_SLAM_SEQ=21948,HURRICANE_SEQ=21941,IMPALE_SEQ=21944,THROW_SEQ=21929,WHACK_SEQ=21935,DEATHCOPTER_SEQ=21942,BOMBARD_SEQ=18224;
 static final int TELEJUMP_SPOT=2873,BOMBARD_SPOT=4410,DASH_SPOT=4414,SURGE_SPOT=3537;
 /** Loop lengths in ticks of the replayed sequences (cache cycles / 30): 21911 120, 21941 30, 21942 48, 21935 60, 18224 55. */
 static final int SPIN_LOOP=4,HURRICANE_LOOP=1,DEATHCOPTER_LOOP=2,WHACK_LOOP=2;
 /**
  * Auto-attacks (INFERRED, no packet capture): the brothers' NPCs carry the player combat stances - render (param 2955) and
  * stance (param 2918) equal a weapon class struct's 2955/2918 - and the 910 Rise of the Six's own autos (KarilsCombat etc.)
  * have animaya conversions with identical frame sounds that are exactly those classes' attacks (param 2914): Dharok 18236 ->
  * 37373 (halberd 14932, 2689/18026), Guthan 18223 -> 37379 (spear 14931, 2690/18025, the only class with that pair), Torag and
  * Verac 18222 -> 37369 (maul 14933, 2689/18026; Torag "uses his massive hammer", guide 30599). Karil's 18232 and Ahrim's
  * 18288 (the Blood Blitz cast; Ahrim uses Blood spells) are played as they are: Karil's has no conversion, Ahrim's has four
  * (the 2914/2919 casts of Blood Blitz and Exsanguinate), and frame-based sequences do play on these models (guide 30598
  * pairs the frame-based 18224 with Karil's 18543). Guthan without his spear (18542) punches with 18224 (legacy).
  */
 static final int[] AUTO_SEQ={18288,37373,37379,18232,37369,37369};
 static final int SPEARLESS_SEQ=18224,THROWN_SEQ=21930,FLIGHT_UP_SEQ=21926,FLIGHT_DOWN_SEQ=21927,FLIGHT_SEQ=21925;
 final Native950RotsRun run;final int ordinal;int side,homeSide,mode,attacks,special,spinLength,dashes;long until,started;int absorbed,freed;boolean flight,turret,spinNorth,spinNext,copter,flown;long landAt=-1;int firstPits=-1;NPC npc;Player victim;WorldTile mark;Native950BossStatus.Effect hold;
 Native950RotsEncounter(Native950RotsRun run,int ordinal,int side){this.run=run;this.ordinal=ordinal;this.side=side;homeSide=side;special=run.random.between(0,2);} // "The first special attack they perform is completely random"
 Native950BossFight fight(){return npc==null?null:Native950BossCombat.fight(npc);}
 public void attached(Native950BossFight f){npc=f.npc();f.setRespawn(Native950BossFight.Respawn.NEVER);f.setRun(true);f.setDefences(Native950BossDefences.builder().immuneToFamiliars(true).stunImmune(true).poisonImmune(true).deflectImmune(true).drainImmune(true).build());}
 public boolean allowsBlockedHome(){return true;}public boolean aggressive(Native950BossFight f){return true;}
 /** "the brothers will immediately attack the closest player to them, after which they focus on the player who deals the most damage" - players on their own side only. */
 public Player selectTarget(Native950BossFight f,List<Player> eligible,Player current,Native950BossFight.Threat threat){List<Player> options=new ArrayList<Player>();for(Player p:eligible)if(run.side(p)==side)options.add(p);Player best=null;int most=0;for(Player p:options){int damage=npc.getReceivedDamage().containsKey(p)?npc.getReceivedDamage().get(p):0;if(damage>most){most=damage;best=p;}}return best==null?f.nearest(options):best;}
 public String attackRefusal(Native950BossFight f,Player p){return run.side(p)!=side?"The central divide separates you from that brother.":null;}
 public boolean provokable(Native950BossFight f,Player p){return run.side(p)==side;}
 public boolean move(Native950BossFight f){return (run.defeated&(1<<ordinal))!=0||mode==2&&f.now()<until||mode==3||mode==6||mode==7||mode==8||mode==9||mode==1&&turret;}
 public boolean tick(Native950BossFight f){
  if(run.won||(run.defeated&(1<<ordinal))!=0)return false;
  long now=f.now();
  // Flight: "When Ahrim drops below 90% life points, he'll take the air" (guide 30583)
  if(ordinal==AHRIM&&!flight&&!flown&&f.percent()<c("flightPercent")){flight=true;flown=true;landAt=now+c("flightTicks");f.transform(18539,true);f.animate(FLIGHT_UP_SEQ);if(f.nextAttackTick()<=now)f.setNextAttack(1);return false;}
  // "until he comes down" / "until Flight concludes" (Strategies): he lands after flightTicks (APX-rots-flight-duration)
  if(ordinal==AHRIM&&flight&&landAt>=0&&now>=landAt){land(f);return false;}
  if(mode!=0&&effect(f))return false;
  Player target=f.target();
  if(target==null||now<f.nextAttackTick()||run.side(target)!=side)return false;
  int style=ordinal==AHRIM?2:ordinal==KARIL?1:0;
  if(style==0?!f.inMelee(target):!f.lineOfSight(target,8))return false; // "if they cannot attack their target, then they cannot perform their special attacks"
  // "If the timer does reach 30 seconds and melee brothers are resurrected, the next attack that the melee brothers make will be a spin attack."
  if(spinNext&&mode==0){spinNext=false;attacks=0;spin(f,c("hurricaneTicks"),false);f.setNextAttack(c("specialRecoveryTicks"));return false;}
  if(mode==0&&++attacks>=c("autosPerSpecial")){attacks=0;special(f,target);f.setNextAttack(c("specialRecoveryTicks"));return false;}
  auto(f,target,style);
  return false;
 }
 private void auto(Native950BossFight f,Player target,int style){
  int max=style==0?c("meleeAutoMax"):style==1?c("rangedAutoMax"):c("magicAutoMax");
  if(ordinal==DHAROK)max=(int)Math.round(max+(c("dharokMax")-max)*(1D-f.percent()/100D)); // "deal more damage when his life points go down" (APX-rots-dharok-scaling)
  Native950BossAttack.Builder hit=Native950BossAttack.of(style==0?Native950BossAttack.Type.MELEE:style==1?Native950BossAttack.Type.RANGED:Native950BossAttack.Type.MAGIC).name(Native950RotsRun.NAMES[ordinal]+" auto").range(0,max*(run.shadow?c("shadowMultiplier"):1));
  // Shadow Realm: "their auto-attacks possess 100% accuracy"; Verac: "1/8 chance to ignore the target's armour rating"
  if(run.shadow||ordinal==VERAC&&f.random().chance(1D/c("sideEffectOneIn")))hit.accuracy(Native950BossAttack.Accuracy.ALWAYS);
  Native950BossFight.Result result=f.hit(target,hit.build());
  f.setNextAttack(style==0?c("meleeAutoTicks"):c("rangedMagicAutoTicks"));
  if(ordinal==AHRIM&&flight){f.animate(FLIGHT_SEQ);f.projectile(target,374,Native950BossPresentation.Geometry.DEFAULT);}
  else{f.animate(ordinal==GUTHAN&&mode==4?SPEARLESS_SEQ:AUTO_SEQ[ordinal]);if(ordinal==KARIL)f.projectile(target,27,Native950BossPresentation.Geometry.DEFAULT);}
  if(result.missed()||result.lifePoints()<=0)return;
  if(ordinal==AHRIM)f.heal(result.lifePoints()*c("ahrimHealPercent")/100); // Blood spells (APX-rots-ahrim-heal)
  if(f.random().chance(1D/c("sideEffectOneIn"))){
   if(ordinal==AHRIM){f.drainSkill(target,Skills.STRENGTH,c("drainLevels"));f.graphic(target,400);}
   if(ordinal==GUTHAN){f.heal(result.lifePoints());f.graphic(target,398);}
   if(ordinal==KARIL){f.drainSkill(target,Skills.ATTACK,c("drainLevels"));f.drainSkill(target,Skills.MAGIC,c("drainLevels"));f.graphic(target,401);}
   if(ordinal==TORAG){f.drainAdrenaline(target,c("toragAdrenalineTenths"));f.graphic(target,399);}
  }
  if(ordinal==TORAG&&f.random().chance(1D/c("toragResetOneIn")))f.defensiveReset(target,c("defensiveResetTicks"));
 }
 /** Ahrim: Turret of Fire > Shadow Pits (Teleport/normal) > Shadow Pits (the one not used); Karil: Lightning Conductor > Teleport (Bombard) > Shadow Dash; melee: Hurricane > own ability > Wall Slam. */
 private void special(Native950BossFight f,Player p){
  // Throw: "used at random, although it does count as a special attack in their attack rotation, which stalls the next special attack in line" - the order does not advance
  if((ordinal==AHRIM||ordinal==KARIL)&&f.random().chance(1D/c("throwOneIn"))&&thrownByPartner(f))return;
  int next=special;special=(special+1)%3;
  if(ordinal==AHRIM){ahrim(f,next);return;}
  if(ordinal==KARIL){karil(f,next);return;}
  // "Verac has his own version of this attack; Deathcopter"
  if(next==0){if(ordinal==VERAC)deathcopterSignal(f,p);else spin(f,c("hurricaneTicks"),false);return;}
  // Wall Slam is Dharok, Torag and Verac's; Guthan's third special is Throw (guide 30591 "Impale, Hurricane, and Throw", 30594)
  if(next==2){if(ordinal==GUTHAN)throwBrother(f,AHRIM,KARIL,VERAC);else wallSlam(f,p);return;}
  if(ordinal==DHAROK){mode=2;absorbed=0;until=f.now()+c("greatestAxeTicks");f.say("Give me everything!");f.animate(AXE_SEQ);f.graphic(4406);}
  else if(ordinal==GUTHAN)impale(f,p);
  else if(ordinal==TORAG)whack(f,p);
  else soulspot(f,p);
 }
 private void ahrim(Native950BossFight f,int next){
  // "If Flight is activated, Turret of Fire is disabled until Flight concludes"; "While Ahrim is in the air, he will only use his Shadow Pits ability on his side"
  if(flight){run.pits(side,false);return;}
  if(next==0){spin(f,c("turretTicks"),true);return;}
  boolean teleport;
  if(next==1||firstPits<0){teleport=f.random().chance(.5);firstPits=next==1?(teleport?1:0):-1;}
  else{teleport=firstPits==0;firstPits=-1;}
  if(teleport){telejump(f);run.pits(side,true);mode=8;until=f.now()+c("ahrimTelejumpTicks");}else run.pits(side,false);
 }
 private void karil(Native950BossFight f,int next){
  if(next==0){spin(f,c("turretTicks"),true);return;}
  if(next==1){telejump(f);mode=8;until=f.now()+c("bombardTicks");mark=new WorldTile((side==0?2318:2335)+(f.random().chance(.5)?5:0),f.random().chance(.5)?5900:5916,0);return;}
  mode=9;dashes=0;until=f.now();
 }
 void spin(Native950BossFight f,int ticks,boolean turret){spin(f,ticks,turret,false);}
 void spin(Native950BossFight f,int ticks,boolean turret,boolean copter){clear();mode=1;this.turret=turret;this.copter=copter;spinLength=ticks;started=f.now();until=started+ticks;f.setRun(false);f.animate(spinSeq());
  if(turret){
   // "The brothers spin on the northern spot by default ... the second brother will spin on the southern spot if the first brother is already spinning north."
   boolean north=true;for(Native950RotsEncounter a:run.actors)if(a!=null&&a!=this&&a.side==side&&a.mode==1&&a.turret&&a.spinNorth)north=false;
   spinNorth=north;f.teleport(run.tile(new WorldTile(side==0?2321:2338,north?5912:5904,0)));f.setInvulnerable(true);f.graphic(ordinal==AHRIM?4409:4408);
  }else if(!copter)f.graphic(4415);
 }
 int spinSeq(){return turret?SPIN_SEQ:copter?DEATHCOPTER_SEQ:HURRICANE_SEQ;}
 int spinLoop(){return turret?SPIN_LOOP:copter?DEATHCOPTER_LOOP:HURRICANE_LOOP;}
 private void deathcopterSignal(Native950BossFight f,Player p){mode=6;until=f.now()+c("deathcopterWindowTicks");victim=p;}
 /** "his target will be warned with the message Verac is tracking you from the skies!"; the tracking spin "acts similarly to the Hurricane attack". */
 void takeOff(Native950BossFight f){Player v=victim;if(v!=null&&!v.isDead())v.sendMessage("Verac is tracking you from the skies!");spin(f,c("hurricaneTicks"),false,true);}
 private void wallSlam(Native950BossFight f,Player p){mode=7;mark=new WorldTile(p);until=f.now()+c("wallSlamTicks");f.animate(WALL_SLAM_SEQ);}
 private void impale(Native950BossFight f,Player p){mode=4;List<Player> choices=run.players(side);choices.remove(p);victim=choices.isEmpty()?p:f.randomOf(choices);p.sendMessage("Guthan prepares to throw his spear!");victim.sendMessage("Guthan throws his spear at you!");Native950AchievementCombat.failed(run.battle,3802);f.animate(IMPALE_SEQ);f.projectile(victim,4411,Native950BossPresentation.Geometry.DEFAULT);f.bind(victim,c("impaleFreezeTicks"));run.battle.after(1,"Guthan's spear leaves his hands",b->{Native950BossFight g=fight();if(g!=null&&mode==4)g.transform(18542,true);});}
 private void whack(Native950BossFight f,Player p){mode=3;victim=p;freed=0;Native950AchievementCombat.failed(run.battle,3800);hold=f.effect(p,"rots-whack",1,100000,new Native950BossStatus.Spec().lockWalk(true).lockAttack(true).refusal("Torag has pinned you to the ground."));mark=new WorldTile(p);f.teleport(mark);until=f.now()+c("whackEveryTicks");started=f.now();f.animate(WHACK_SEQ);}
 private void soulspot(Native950BossFight f,Player p){mode=5;victim=p;mark=run.tile(new WorldTile(side==0?2321:2338,5907,0));until=f.now()+c("soulspotTicks");p.sendMessage("Verac ties your soul to a specific spot!");Native950BossPresentation.tileGraphic(mark,2789);}
 private boolean effect(Native950BossFight f){long now=f.now();Player target=f.target();
  if(mode==1){if(now>=until){clear();return false;}
   if(now>started&&(now-started)%spinLoop()==0)f.animate(spinSeq());
   for(Player p:run.players(side))if(f.distance(p)<=(turret?c("turretRange"):c("hurricaneRange"))){
    int start=c("hurricaneStart"),top=c("hurricaneMax"),max=turret?c("turretMax"):(int)(start+(top-start)*(now-started)/Math.max(1,spinLength-1));
    run.hazard(p,turret?(ordinal==AHRIM?"Turret of Fire":"Lightning Conductor"):(ordinal==VERAC?"Deathcopter":"Hurricane"),max,max,true);}
   return true;}
  if(mode==2){if(now<until)return true;if(target==null||!f.inMelee(target))return true;
   // "dealing damage equal to the amount he absorbed, bypassing protection prayers/curses"
   f.hit(target,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Greatest Axe release").prayer(0).prayerModifiers(false).range(absorbed,absorbed).build());clear();return true;}
  if(mode==3){if(victim==null||victim.isDead()||!run.session.members().contains(victim)){clear();return false;}
   if(now>started&&(now-started)%WHACK_LOOP==0)f.animate(WHACK_SEQ);
   if(now>=until){run.hazard(victim,"Whack",c("whackHit"),c("whackHit"),true);f.defensiveReset(victim,c("defensiveResetTicks"));f.lockAbilities(victim,Native950BossPlayer.AbilityClass.MOBILITY,c("mobilityLockTicks"));until=now+c("whackEveryTicks");}return true;}
  if(mode==4){if(victim==null||victim.isDead()||!run.session.members().contains(victim)||Native950BossStatus.stacks(victim,"rots-whack")>0){clear();f.transform(18541,true);return false;}
   if(f.distance(victim)<=1){f.bind(victim,c("impaleFreezeTicks"));run.hazard(victim,"Warspear removal",c("impaleRip"),c("impaleRip"),true);clear();f.transform(18541,true);return false;}
   run.hazard(victim,"Impale bleed",c("impaleMin"),c("impaleMax"),true);f.defensiveReset(victim,c("defensiveResetTicks"));return false;}
  if(mode==5){if(victim==null||victim.isDead()||now>=until){clear();return false;}
   if(victim.matches(mark))victim.getPrayer().setPrayerpoints(Math.min(victim.getSkills().getLevelForXp(Skills.PRAYER)*10,victim.getPrayer().getPrayerpoints()+c("soulspotRestore")));
   else f.drainPrayer(victim,f.random().between(c("soulspotDrainMin"),c("soulspotDrainMax")));return false;}
  if(mode==6){
   // Deathcopter: "If another brother tries to Throw Verac in this time he will instead take to the air and track his opponent" (guide 30607; Guthan 30594 and Torag 30601 throw Verac)
   Native950RotsEncounter helper=thrower(GUTHAN,TORAG);
   if(helper!=null){takeOff(f);return true;} // APX-rots-deathcopter-help: an idle Guthan/Torag on his side helps
   if(now>=until)clear();return true;}
  if(mode==7){if(now<until)return true;WorldTile area=run.normal(mark);if(area!=null)try{f.teleport(run.tile(area));}catch(IllegalArgumentException blocked){run.battle.recordRefusal("rots:wall-slam-landing",1);} // he lands on the slammed area (APX-rots-wall-slam-landing)
   int r=c("wallSlamRadius");for(Player p:run.session.members())if(p.getPlane()==mark.getPlane()&&p.withinDistance(mark,r))run.hazard(p,"Wall Slam",0,c("wallSlamMax"),true);clear();return true;}
  if(mode==8){if(now>=until){side=homeSide;f.teleport(run.tile(new WorldTile(side==0?2321:2338,5907,0)));clear();return false;}
   int every=c("bombardEveryTicks");
   if(ordinal==KARIL&&now%every==0&&mark!=null){int step=(int)(c("bombardTicks")-(until-now))/every;int y=mark.getY()==5900?5900+step*3:5916-step*3;WorldTile lane=run.tile(new WorldTile(mark.getX(),y,0));f.animate(BOMBARD_SEQ);Native950BossPresentation.tileGraphic(lane,BOMBARD_SPOT);for(Player p:run.players(side))if(p.withinDistance(lane,1))run.hazard(p,"Bombard",0,c("bombardMax"),true);}
   return true;}
  if(mode==9){if(now>=until){if(dashes>=c("dashCount")){clear();return false;}run.cloud((homeSide+dashes)%2);f.animate(TELEJUMP_SEQ);f.graphic(DASH_SPOT);dashes++;until=now+c("dashFuseTicks");}return true;}
  return false;
 }
 /** Teleport/Telejump: "teleport to the pillars near the portal and focus on the side they are not on" (or their own side if the other is empty); they return to their side after. */
 private void telejump(Native950BossFight f){homeSide=side;side=1-side;if(run.players(side).isEmpty())side=homeSide;f.teleportScripted(run.tile(new WorldTile(side==0?2329:2330,run.random.chance(.5)?5899:5917,0)));if(ordinal==AHRIM){f.animate(TELEJUMP_SEQ);f.graphic(TELEJUMP_SPOT);}else{f.animate(BOMBARD_SEQ);f.graphic(BOMBARD_SPOT);}}
 /** A standing, idle brother of the given ordinals on this side (Throw partners). */
 private Native950RotsEncounter thrower(int... ordinals){for(Native950RotsEncounter a:run.actors){if(a==null||a==this||a.side!=side||a.mode!=0||(run.defeated&(1<<a.ordinal))!=0||a.fight()==null)continue;for(int o:ordinals)if(a.ordinal==o)return a;}return null;}
 /** Ahrim/Karil are thrown: "one of the melee brothers will surge and toss them in the air towards a random direction" (Guthan, Torag and Verac throw them, guides 30594/30601/30606). */
 private boolean thrownByPartner(Native950BossFight f){Native950RotsEncounter partner=thrower(GUTHAN,TORAG,VERAC);if(partner==null)return false;WorldTile at=new WorldTile(f.npc());toss(f);partner.fight().teleport(at);partner.fight().graphic(SURGE_SPOT);partner.fight().animate(THROW_SEQ);return true;} // the partner Surges over (guide)
 /** Guthan's Throw: "Guthan will try to locate Ahrim, Karil, or Verac to throw them" (guide 30594). A signalling Verac takes to the air instead. */
 private void throwBrother(Native950BossFight f,int... ordinals){
  List<Native950RotsEncounter> options=new ArrayList<Native950RotsEncounter>();
  for(Native950RotsEncounter a:run.actors){if(a==null||a==this||a.side!=side||(run.defeated&(1<<a.ordinal))!=0||a.fight()==null)continue;for(int o:ordinals)if(a.ordinal==o&&(a.mode==0||a.ordinal==VERAC&&a.mode==6))options.add(a);}
  if(options.isEmpty())return;
  Native950RotsEncounter thrown=options.get(f.random().between(0,options.size()-1));
  if(thrown.ordinal==VERAC&&thrown.mode==6){thrown.takeOff(thrown.fight());return;}
  WorldTile at=new WorldTile(thrown.npc);thrown.toss(thrown.fight());f.teleport(at);f.graphic(SURGE_SPOT);f.animate(THROW_SEQ); // Guthan Surges over and throws
 }
 /** "dealing up to 2,500 hard typeless damage to players caught under them. The damage is instantly dealt when the brother is tossed into the air." */
 private void toss(Native950BossFight f){int r=c("throwRange");for(Player p:run.players(side))if(f.distance(p)<=r)run.hazard(p,"Thrown brother",0,c("throwMax"),true);f.teleport(run.tile(new WorldTile(side==0?2321:2338,5901+run.random.between(0,7)*2,0)));f.animate(THROWN_SEQ);}
 public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){
  if(run.won||(run.defeated&(1<<ordinal))!=0||hit.kind()==Native950BossFight.Kind.REFLECTED){hit.setLifePoints(0);return;}
  if(hit.source()!=null&&run.side(hit.source())!=side){hit.setLifePoints(0);return;}
  // Flight: "immunity from melee attacks and 50% reduced damage from magic attacks and necromancy attacks"
  if(ordinal==AHRIM&&flight){if(hit.style()==0){hit.setLifePoints(0);return;}if(hit.style()==2||hit.style()==3)hit.setLifePoints(hit.lifePoints()*(100-c("flightMagicPercent"))/100D);}
  if(mode==2){absorbed=(int)Math.min(Integer.MAX_VALUE,(long)absorbed+(long)hit.lifePoints());hit.absorb();}
  if(mode==3){freed+=(int)hit.lifePoints();hit.absorb();if(freed>=c("whackFree"))clear();}
 }
 public int lethal(Native950BossFight f,Native950BossFight.Incoming hit){run.defeat(this,f);return 1;}
 /** Flight concludes: Flight down (21927, the air form's own sequence) and back to the ground form. */
 void land(Native950BossFight f){flight=false;landAt=-1;f.animate(FLIGHT_DOWN_SEQ);f.transform(Native950RotsRun.IDS[AHRIM],true);}
 void clear(){if(hold!=null){hold.clear();hold=null;}victim=null;mode=0;mark=null;copter=false;Native950BossFight f=fight();if(f!=null){f.setInvulnerable(false);f.setRun(true);}}
}

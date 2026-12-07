package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import com.rs.game.player.client.ui.Native950Bindings;import com.rs.utils.Utils;import java.nio.file.*;import java.util.concurrent.TimeUnit;
public final class Native950LaboratoryAcceptance {
 static int checks;
 public static void main(String[] args)throws Exception{try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-laboratory-"));w.execute(()->{run(w,store);return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Laboratory prototype: "+checks+" native checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
 static void run(Native950World w,Native950SaveStore store)throws Exception {
  Native950BDragonkinLaboratory m=(Native950BDragonkinLaboratory)Native950BossRegistry.module("dragonkin-laboratory");check(m!=null,"isolated Laboratory draft registered");m.verifyCacheBindings();check(true,"current profiles and pins verify");Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"laboratorya",1,new int[]{17,3,8,5},m.EXIT,content,store,banker);Native950BossAminishiAcceptance.prepare(a.player);Native950BossRandom.overrideForTests(()->Native950BossRandom.seeded(9502));w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);tick(3);
  WorldObject entry=Native950BossSeamAcceptance.objectAt(111737,m.ENTRANCE);check(entry!=null,"real overworld laboratory entrance");a.object(entry,1,111737);tick(5);Native950BossAminishiAcceptance.reply(a,13);safe(a.player,5);Native950LaboratoryRun r=m.of(a.player);check(r!=null&&r.session.instance().regions().size()==25,"encrypted entrance creates all25 copied regions");check(r.session.expiresTick()==Long.MAX_VALUE,"persistent dungeon has no arbitrary timeout");rooms(w,a,r);Native950LaboratoryAstellarn boss=r.astellarn;check(boss!=null&&boss.f.maxLifePoints()==250000,"Astellarn has current250000LP");a.move(r.tile(new WorldTile(4959,9137,0)));safe(a.player,2);a.npc(boss.f.npc(),2);safe(a.player,3);check(boss.started,"encrypted Attack begins Astellarn");check(Native950BossHud.shownStruct(a.player)==30478&&Native950BossHud.sentVarbit(a.player,53294)==boss.f.maxLifePoints(),"retail HUD 30478 opens with live encounter maximum");boss.nextHole=boss.nextPulsar=boss.nextRain=100000;boss.f.setNextAttack(100000);boss.pulsar();check(!boss.pulsars.isEmpty()&&r.battle.fight(boss.pulsars.keySet().iterator().next()).maxLifePoints()==20000,"Pulsar has20000LP");
  boss.placeHole(new WorldTile(a.player));check(boss.hole.object().getId()==111766&&!boss.stable,"unstable wyrmhole occupies native object slot");int hp=a.player.getHitpoints();tick(1);check(a.player.getHitpoints()<hp,"standing in unstable wyrmhole damages player");NPC star=boss.star(a.player);check(r.battle.fight(star).maxLifePoints()==500000,"Neutron star has500000LP");star.setNextWorldTile(new WorldTile(boss.holeTile));safe(a.player,3);check(boss.stable&&boss.hole.object().getId()==111767&&!boss.stars.containsKey(star),"star reaching hole stabilises and is consumed");
  w.nativeCombat().stop(a.player);boss.f.npc().setHitpoints(20001);safe(a.player,1);check(!boss.phase,"200010LP doesnotcross exact80percentphasefloor");boss.f.npc().setHitpoints(19000);safe(a.player,1);check(boss.phase,"below80percent begins phase shifting");boss.f.setNextAttack(100000);a.move(r.tile(new WorldTile(4959,9133,0)));safe(a.player,2);int before=boss.f.lifePoints();w.nativeCombat().abilityHit(a.player,boss.f.npc(),100,false);check(boss.f.lifePoints()==before-100,"provisional phase reduction applies outside stable hole");a.move(new WorldTile(boss.holeTile));safe(a.player,2);before=boss.f.lifePoints();w.nativeCombat().abilityHit(a.player,boss.f.npc(),100,false);check(boss.f.lifePoints()==before-1000,"stable hole restores full player damage");Native950BossAminishiAcceptance.damage(w,a,boss.f.npc());safe(a.player,5);check(boss.done&&(r.progress.bosses&1)!=0,"Astellarn death persists first boss bit");check(Native950EliteDungeonRecords.count(a.player,r.KEY,0,true)==1&&Native950BSysEliteDungeons.tokens(a.player)==5000,"independent Astellarn record and5000tokens");check(boss.hole==null&&boss.stars.isEmpty()&&boss.pulsars.isEmpty(),"boss death removes owned hazards");laterBosses(w,a,r);lifecycle(w,store,content,banker,a,m);check(Native950BossHooks.failures().isEmpty(),"callback ledger clean "+Native950BossHooks.failures());a.healthy("after Laboratory");w.releaseForTest(a.session);a.released=true;
 }
 static void laterBosses(Native950World w,Native950BossSeamAcceptance.Client a,Native950LaboratoryRun r) {
  Native950LaboratoryVerak v=r.verak;
  check(v.f.maxLifePoints()==600000,"Verak Lith current 600000 LP");
  a.move(r.tile(new WorldTile(5120,9026,0)));safe(a.player,2);a.npc(v.f.npc(),2);safe(a.player,3);
  check(v.started&&v.eggs.size()==3,"encrypted Attack starts Verak and native elemental eggs");check(Native950BossHud.shownStruct(a.player)==40151&&Native950BossHud.sentVarbit(a.player,53294)==v.f.maxLifePoints(),"retail HUD 40151 opens with live encounter maximum");
  v.f.setNextAttack(100000);v.spires();safe(a.player,1);
  check(v.spires.size()==1&&r.battle.fight(v.spires.get(0)).maxLifePoints()==15000&&v.f.invulnerable(),"one 15000 LP spire protects Verak for solo arena");
  int hp=v.f.lifePoints();w.nativeCombat().abilityHit(a.player,v.f.npc(),100,false);check(v.f.lifePoints()==hp,"live spire absorbs damage to Verak");
  Native950BossAminishiAcceptance.damage(w,a,v.spires.get(0));safe(a.player,3);v.f.setNextAttack(100000);
  check(v.spires.isEmpty()&&!v.f.invulnerable(),"last spire death removes immunity");
  v.elements();check(v.energies.size()==1,"one elemental energy per present player");
  Native950LaboratoryVerak.Energy energy=v.energies.get(0);a.move(energy.tile);safe(a.player,1);
  check(v.carried.containsKey(a.player)&&v.energies.isEmpty(),"moving into energy pickup area carries it");
  WorldObject wrong=v.eggs.get(energy.type).object();v.deposit(a.player,wrong);
  check(v.carried.containsKey(a.player),"matching element egg refuses deposit");
  WorldObject right=v.eggs.get((energy.type+1)%3).object();a.move(new WorldTile(right.getX()+1,right.getY(),0));safe(a.player,1);a.object(right,2,right.getId());safe(a.player,2);
  check(!v.carried.containsKey(a.player),"encrypted Investigate deposits into different egg");
  v.vortex(a.player);check(v.vortex!=null&&v.vortex.getId()==25661,"cache-pinned flame vortex actor is present");
  a.move(r.tile(new WorldTile(5120,9026,0)));safe(a.player,2);v.f.setNextAttack(100000);Native950BossAminishiAcceptance.damage(w,a,v.f.npc());safe(a.player,5);
  check(v.done&&(r.progress.bosses&2)!=0&&v.vortex==null&&v.eggs.isEmpty(),"Verak death records completion and cleans owned effects");
  check(Native950BSysEliteDungeons.tokens(a.player)==10000&&Native950EliteDungeonRecords.count(a.player,r.KEY,1,true)==1,"Verak independent record and tokens");

  Native950LaboratoryDragon d=r.dragon;
  check(d.f.maxLifePoints()==650000,"Black Stone Dragon current 650000 LP");
  a.move(r.tile(new WorldTile(4898,9030,0)));safe(a.player,2);a.npc(d.f.npc(),2);safe(a.player,3);check(Native950BossHud.shownStruct(a.player)==40152&&Native950BossHud.sentVarbit(a.player,53294)==d.f.maxLifePoints(),"retail HUD 40152 opens with live encounter maximum");
  d.f.setNextAttack(100000);Native950BossAminishiAcceptance.damage(w,a,d.f.npc());
  check(d.f.lifePoints()==520000&&!d.f.npc().isDead(),"large hit stops at first phase threshold hp="+d.f.lifePoints()+" phase="+d.phase+" started="+d.started);
  d.f.setNextAttack(0);safe(a.player,2);
  check(d.phase==2&&d.f.invulnerable()&&d.hands.size()==4,"80 percent transitions to four Black Hands");
  for(NPC hand:new java.util.ArrayList<NPC>(d.hands)) {check(r.battle.fight(hand).maxLifePoints()==80000,"Black Hand has unscaled 80000 LP");Native950BossAminishiAcceptance.damage(w,a,hand);}
  safe(a.player,4);d.f.setNextAttack(100000);
  check(d.phase==3&&!d.f.invulnerable()&&d.hands.isEmpty(),"four hand deaths unlock final phase");
  Native950Abilities.setAdrenaline(a.player,1000);d.shards();safe(a.player,4);
  check(Native950Abilities.adrenaline(a.player)==0&&d.adrenalineGain(a.player,90)==45&&Native950Abilities.modifiedGain(a.player,90)==45,"shards drain adrenaline and halve gain for 15 seconds");
  d.f.setNextAttack(100000);Native950BossAminishiAcceptance.damage(w,a,d.f.npc());
  check(d.f.lifePoints()==260000,"large hit stops at outrage threshold");
  d.f.setNextAttack(0);safe(a.player,1);check(d.phase==4&&d.f.invulnerable(),"40 percent starts invulnerable Outrage");
  for(int i=0;i<12&&d.phase==4;i++){d.nextFlight=Long.MAX_VALUE;safe(a.player,1);a.move(d.clearNear(new WorldTile(d.f.npc().getX()-2,d.f.npc().getY(),0),1));d.nextFlight=d.f.now();safe(a.player,1);}
  check(d.flights==8&&d.phase==3&&!d.f.invulnerable(),"eighth Outrage landing restores damage window phase="+d.phase+" flights="+d.flights+" started="+d.started+" failures="+Native950BossHooks.failures());
  d.f.setNextAttack(100000);Native950BossAminishiAcceptance.damage(w,a,d.f.npc());safe(a.player,5);
  check(d.done&&r.progress.bosses==7&&d.lines.isEmpty()&&d.adrenalineDebuff.isEmpty(),"Black Stone Dragon completes and removes encounter effects");
  check(Native950BSysEliteDungeons.tokens(a.player)==15000&&Native950EliteDungeonRecords.count(a.player,r.KEY,2,true)==1,"three independent boss records and token rewards");
 }
 static void rooms(Native950World w,Native950BossSeamAcceptance.Client a,Native950LaboratoryRun r) {
  int minis=Integer.bitCount(r.progress.minibosses);
  check(minis==(Native950EliteDungeonSpotlight.active(2)?5:4)&&r.rooms.actors.size()==130+minis,"130 regular actors and spotlight-aware saved miniboss selection");
  check(r.rooms.gates.size()==29,"29 exact native progress barrier slots");
  for(int i=0;i<13;i++){
   NPC npc=r.rooms.actors.get(200+i);boolean extra=npc==null;if(extra)npc=r.rooms.spawnMini(i);
   check(Native950BossAreas.floorFree(npc,npc.getSize()),"miniboss footprint is clear "+npc.getId());
   if(extra){r.battle.remove(npc);r.rooms.actors.remove(200+i);}
  }
  Native950LaboratoryRooms.Gate first=r.rooms.gates.get(0);check(!first.opened,"first barrier begins closed");
  for(int i=0;i<4;i++){
   NPC npc=r.rooms.actors.get(first.links[i]);a.move(new WorldTile(npc.getX()-1,npc.getY(),0));safe(a.player,1);Native950BossAminishiAcceptance.damage(w,a,npc);safe(a.player,1);
   if(i==2)check(!first.opened,"three slime kills leave four-kill barrier closed");
  }
  check(first.opened&&first.handle.object().getId()==111797,"four slime kills replace barrier with unclipped open form");
  check(Native950EliteDungeonProgress.decode(Native950BossState.get(a.player,r.KEY,0)).done(first.links[3]),"room death persists its actor bit");
 }
 static void lifecycle(Native950World w,Native950SaveStore store,Native950Content content,NPC banker,Native950BossSeamAcceptance.Client a,Native950BDragonkinLaboratory m) throws Exception {
  check(!Native950BossRewardContainers.contents(a.player,Native950BSysEliteDungeons.KEY).isEmpty(),"boss items reach the shared chest");
  int oldTokens=Native950BSysEliteDungeons.tokens(a.player);
  Native950BossInstances.leave(a.player);tick(2);m.create(a.player,false,true);safe(a.player,3);Native950LaboratoryRun resumed=m.of(a.player);
  check(resumed.progress.bosses==7&&resumed.astellarn==null&&resumed.verak==null&&resumed.dragon==null,"Continue reconstructs completed bosses without respawns");
  check(resumed.rooms.gates.get(0).opened&&!resumed.rooms.actors.containsKey(resumed.rooms.gates.get(0).links[0]),"Continue restores killed mobs and opened gates");
  Native950BossInstances.leave(a.player);tick(2);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));m.create(a.player,false,false);safe(a.player,3);Native950LaboratoryRun r=m.of(a.player);
  Native950BossSeamAcceptance.Client b=new Native950BossSeamAcceptance.Client(w,"laboratoryb",2,new int[]{3,9,14,27},m.EXIT,content,store,banker);
  Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(w,"laboratoryc",3,new int[]{4,10,15,28},m.EXIT,content,store,banker);
  try{
   Native950BossAminishiAcceptance.prepare(b.player);Native950BossAminishiAcceptance.prepare(c.player);
   b.object(Native950BossSeamAcceptance.objectAt(111737,m.ENTRANCE),1,111737);tick(3);Native950BossAminishiAcceptance.reply(b,23);tick(2);b.text(a.player.getUsername());tick(3);
   check(m.of(b.player)==r&&Native950BossInstances.join(c.player,m.KEY,a.player.getUsername()),"encrypted Join-by-name and third member share the dungeon");
   safe(a.player,2);for(Native950BossSeamAcceptance.Client client:new Native950BossSeamAcceptance.Client[]{a,b,c})client.move(r.tile(new WorldTile(4959,9137,0)));safe(a.player,2);
   Native950LaboratoryAstellarn boss=r.astellarn;a.npc(boss.f.npc(),2);safe(a.player,3);boss.nextHole=boss.nextPulsar=boss.nextRain=100000;boss.f.setNextAttack(100000);
   check(r.bossTeams[0]==3&&r.progress.group,"group starts with fixed trio reward classification");
   w.nativeCombat().abilityHit(a.player,boss.f.npc(),100,false);w.nativeCombat().abilityHit(b.player,boss.f.npc(),100,false);
   Native950BossInstances.leave(c.player);tick(1);check(r.bossTeams[0]==3,"departure cannot improve trio loot rates");
   for(int i=0;i<5&&!boss.done;i++){Native950BossAminishiAcceptance.damage(w,a,boss.f.npc());safe(a.player,1);}safe(a.player,3);
   check(boss.done&&Native950BSysEliteDungeons.tokens(a.player)==oldTokens+5000&&Native950BSysEliteDungeons.tokens(b.player)==5000,"each damaged present group member receives independent tokens");
   check(Native950BSysEliteDungeons.tokens(c.player)==0&&Native950EliteDungeonRecords.count(a.player,m.KEY,0,false)==1&&Native950EliteDungeonRecords.count(b.player,m.KEY,0,false)==1,"departed nondamaging member has no reward; present members receive group records");
   Native950BossState.setInt(a.player,Native950BSysEliteDungeons.KEY,0,1,2);WorldObject chest=Native950BossSeamAcceptance.objectAt(111765,r.tile(Native950LaboratoryRun.CHESTS[0]));
   check(m.acceptsObject(a.player,chest,4)&&!m.acceptsObject(b.player,chest,4),"guest cannot inherit owner's chest bank upgrade");
   Native950BossInstances.leave(b.player);Native950BossInstances.leave(a.player);tick(2);
   m.create(a.player,true,false);safe(a.player,3);Native950LaboratoryRun story=m.of(a.player);
   check(story.progress.story&&story.astellarn.f.maxLifePoints()==125000&&story.verak.f.maxLifePoints()==300000&&story.dragon.f.maxLifePoints()==325000,"Story halves all three boss health profiles");
   check(m.graveTile(a.player).matches(m.EXIT),"Story uses the real outside grave destination");
   a.move(story.tile(new WorldTile(4959,9137,0)));safe(a.player,2);a.npc(story.astellarn.f.npc(),2);safe(a.player,2);story.astellarn.f.setNextAttack(100000);
   int count=Native950EliteDungeonRecords.count(a.player,m.KEY,0,true),tokens=Native950BSysEliteDungeons.tokens(a.player);
   for(int i=0;i<5&&!story.astellarn.done;i++){Native950BossAminishiAcceptance.damage(w,a,story.astellarn.f.npc());safe(a.player,1);}safe(a.player,3);
   check(story.astellarn.done&&Native950BSysEliteDungeons.tokens(a.player)==tokens+500&&Native950EliteDungeonRecords.count(a.player,m.KEY,0,true)==count,"Story rewards 500 tokens without normal killcount");
   b.healthy("Laboratory guest");c.healthy("Laboratory third member");
  } finally {Native950BossRandom.overrideForTests(null);w.releaseForTest(b.session);b.released=true;w.releaseForTest(c.session);c.released=true;}
 }
 static void tick(int n){Native950BossSeamAcceptance.tick(n);}static void safe(Player p,int n){for(int i=0;i<n;i++){p.setHitpoints(50000);tick(1);}}static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);System.out.println("ok "+(++checks)+" "+s);}
}

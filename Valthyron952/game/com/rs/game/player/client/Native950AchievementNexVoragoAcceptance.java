package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.player.client.ui.Native950Bindings;import com.rs.utils.Utils;import java.nio.file.*;import java.util.concurrent.TimeUnit;

/** Real follower summons, prayer activations, final hits and encrypted maul/Defence actions.
 * Phase prerequisites are seeded here; the original Nex/Vorago acceptances cover full encounters. */
public final class Native950AchievementNexVoragoAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static void tick(Player p,int n){Native950AchievementKbdKingAcceptance.tick(p,n);}
 static boolean done(Player p,int task){return Native950AchievementKbdKingAcceptance.marked(p,task);}
 static void prepare(Player p){Native950AchievementKbdKingAcceptance.prepare(p);p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));p.getPrayer().setPrayerpoints(990);Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950Abilities.bootstrap(p);Native950PowersUi.bootstrap(p);}
 static Native950BossSeamAcceptance.Client client(Native950World w,Native950Content c,Native950SaveStore s,NPC bank,String name,WorldTile at)throws Exception{return Native950AchievementKbdKingAcceptance.client(w,c,s,bank,name,at);}
 static void finishNex(Native950World w,Native950BossSeamAcceptance.Client a,Native950NexEncounter e){
  e.phase=4;e.fight().transform(13448,true);Native950NexAcceptance.freeze(e);a.move(new WorldTile(e.npc.getX()+1,e.npc.getY(),e.npc.getPlane()));tick(a.player,2);a.npc(e.npc,2);tick(a.player,2);e.npc.setHitpoints(1);w.nativeCombat().abilityHit(a.player,e.npc,100000,false,Hit.HitLook.RANGE_DAMAGE,1);check(e.dying,"Final native hit triggers living Wrath completion");tick(a.player,3);
 }
 static void access()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("nex-access",new WorldTile(2903,5205,0));try{
   check(!done(f.player,1364),"Fresh account lacks permanent access");f.give(995,10000000);f.give(20120,1);for(int id:Native950NexAccess.ROBES)f.give(id,1);
   Native950AchievementRegionalSkillAcceptance.refuse(f);Native950NexAccess.purchase(f.player);check(!Native950NexAccess.unlocked(f.player)&&!done(f.player,1364)&&f.amount(995)==10000000,"Refused access purchase preserves cost and achievement");f.player.getControlerManager().removeControlerWithoutCheck();
   Native950NexAccess.purchase(f.player);check(Native950NexAccess.unlocked(f.player)&&done(f.player,1364)&&f.amount(995)==0,"Accepted access purchase completes task");f=f.relog("nex-access");check(done(f.player,1364)&&Native950NexAccess.unlocked(f.player),"Permanent access projects after relog");
  }finally{f.close();}
 }
 static void run(Native950World w,Native950SaveStore store)throws Exception{
  Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);
  Native950BNex nex=(Native950BNex)Native950BossRegistry.module("nex");
  for(int mode=0;mode<6;mode++){
   Native950BossSeamAcceptance.Client a=client(w,content,store,bank,"nex-ach"+mode,Native950BNex.LOBBY),guest=null;
   try{
    prepare(a.player);Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.maxPlayers=20;settings.practice=mode==4;
    Native950BossInstances.Session s=Native950BossInstances.create(a.player,nex.spec,settings);tick(a.player,4);Native950NexRun run=nex.of(a.player);check(run!=null&&run.nex!=null,"Existing Nex generation spawns");
    if(mode==3){guest=new Native950BossSeamAcceptance.Client(w,"nex-prayer",2,new int[]{19,8,7,6},Native950BNex.LOBBY,content,store,bank);prepare(guest.player);check(Native950BossInstances.join(guest.player,"nex",a.player.getUsername()),"Prayer-using teammate joins");tick(a.player,3);}
    int[] pouches={31410,31416,31412,31414};int kills=mode==0?4:1;
    for(int i=0;i<kills;i++){
     if(i>0){run.removeActors();run.spawn();tick(a.player,1);}Native950NexEncounter e=run.nex;e.phase=4;e.fight().transform(13448,true);Native950NexAcceptance.freeze(e);
     a.give(pouches[i],1);tick(a.player,1);a.itemOption(a.slot(pouches[i]),1);tick(a.player,2);check(Native950Familiars.active(a.player)!=null&&Native950Familiars.active(a.player).pouchId==pouches[i],"Encrypted pouch click summons correct nihil "+a.messages());
     if(mode==1)a.player.getPrayer().switchPrayer(0,false);
     e.fight().setUntargetable(false);w.nativeCombat().abilityHit(a.player,e.npc,10,false,Hit.HitLook.RANGE_DAMAGE,1);check(e.run.battle.startTick()>=0,"Real damage starts attempt");
     if(mode==2){a.player.getPrayer().switchPrayer(0,false);check(a.player.getPrayer().hasPrayersOn(),"Accepted prayer activated");a.player.getPrayer().closeAllPrayers();check(e.run.battle.achievementCombat.prayerUsed,"Immediate prayer flick retained");}
     if(mode==3){guest.player.getPrayer().switchPrayer(0,false);guest.player.getPrayer().closeAllPrayers();check(e.run.battle.achievementCombat.prayerUsed,"Teammate prayer use retained");}
     if(mode==5)Native950Familiars.dismiss(a.player,Native950Familiars.activeNpc(a.player));
     check(!done(a.player,1365),"Summon without full set of accepted kills cannot finish Matricide");finishNex(w,a,e);
     check(done(a.player,1366)==(mode==0||mode==5),"Whole-group prayer history and practice guards");
     int bits=Native950AchievementEvents.decode(Native950FeatureState.stored(a.player).get(301)).containsKey(1365<<16|i)?1:0;check(bits==(mode==0?1:mode==4||mode==5?0:1),"Corresponding follower step requires accepted kill and active follower");
     if(mode==0)check(done(a.player,1365)==(i==3),"All four nihil kills required");
     Native950Familiars.dismiss(a.player,Native950Familiars.activeNpc(a.player));a.player.getPrayer().closeAllPrayers();Native950KingBlackDragonAcceptance.level(a.player,Skills.SUMMONING,99);
    }
    Native950FeatureState.capture(a.player).commit(a.player);check(done(a.player,1365)==(mode==0),"Follower checklist survives save codec");
   }finally{if(guest!=null)Native950AchievementKbdKingAcceptance.release(w,guest);Native950AchievementKbdKingAcceptance.release(w,a);}
  }
  Native950BVorago vorago=(Native950BVorago)Native950BossRegistry.module("vorago");
  for(int mode=0;mode<5;mode++){
   Native950BossSeamAcceptance.Client a=client(w,content,store,bank,"vor-ach"+mode,Native950BVorago.OUT),guest=null;
   try{
    prepare(a.player);Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.maxPlayers=7;settings.practice=mode==3;Native950BossInstances.Session s=Native950BossInstances.create(a.player,vorago.spec,settings);tick(a.player,3);Native950BVoragoEncounter e=vorago.encounter(a.player);
    a.move(e.tile(3043,6129));tick(a.player,2);e.challenge(a.player);tick(a.player,32);check(e.phase==1&&e.fight!=null,"Accepted challenge starts real encounter");e.fight.setNextAttack(100000);
    e.phase=4;e.nextPhase();tick(a.player,8);e.fight.setNextAttack(100000);a.move(e.tile(3101,5984));tick(a.player,3);e.busyUntil=0;e.transition=false;
    if(mode==4){guest=new Native950BossSeamAcceptance.Client(w,"vor-mauler",2,new int[]{19,8,7,6},Native950BVorago.OUT,content,store,bank);prepare(guest.player);check(Native950BossInstances.join(guest.player,"vorago",a.player.getUsername()),"Second mauler joins");e.accepted.add(guest.player);guest.move(e.tile(3101,5985));tick(a.player,3);w.nativeCombat().abilityHit(guest.player,e.npc,100,false,Hit.HitLook.RANGE_DAMAGE,1);}
    a.npc(e.npc,2);tick(a.player,2);w.nativeCombat().abilityHit(a.player,e.npc,100,false,Hit.HitLook.RANGE_DAMAGE,1);check(Native950BossLoot.ranking(e.battle,e.npc).containsKey(a.player),"Actual damage qualifies player for kill credit");check(!done(a.player,1431)&&!done(a.player,1432),"Partial encounter cannot award");
    if(guest!=null){guest.npc(e.npc,2);tick(a.player,2);w.nativeCombat().abilityHit(guest.player,e.npc,100,false,Hit.HitLook.RANGE_DAMAGE,1);check(Native950BossLoot.ranking(e.battle,e.npc).containsKey(guest.player),"Other mauler earns actual damage credit");}
    for(int phase=0;phase<4;phase++)e.roles.add(new Native950BVoragoRewards.Roles(new java.util.HashMap<Player,Integer>(),a.player,new java.util.HashMap<Player,Integer>()));
    if(mode==1){Native950DefensiveAcceptance.ready(a.player);Native950DefensiveAcceptance.cast(a,"anticipation");check(e.battle.achievementCombat.defensives.contains(a.player),"Accepted encrypted Anticipation excludes Classic Rock");}
    if(mode==2){Native950DefensiveAcceptance.ready(a.player);Native950DefensiveAcceptance.cast(a,"resonance");check(!e.battle.achievementCombat.defensives.contains(a.player),"Refused shield ability preserves clean attempt");}
    Native950BossSeamAcceptance.Client mauler=guest==null?a:guest;mauler.give(28606,1);tick(a.player,1);e.push=6;mauler.itemOption(mauler.slot(28606),3);tick(a.player,2);check(!e.complete&&!done(a.player,1432),"Early maul refusal cannot award");e.push=7;mauler.itemOption(mauler.slot(28606),3);tick(a.player,3);
    check(e.complete&&e.mauler==mauler.player,"Encrypted finish consumes maul and completes encounter");check(done(a.player,1432)==(mode!=3&&mode!=4),"Only actual mauler earns Finish Him outside practice");check(done(a.player,1431)==(mode!=1&&mode!=3),"Personal Defence evidence and practice guard");if(guest!=null)check(done(guest.player,1432)&&done(guest.player,1431),"Second mauler receives own accepted awards");
    Native950FeatureState.capture(a.player).commit(a.player);check(done(a.player,1432)==(mode!=3&&mode!=4),"Maul achievement survives save codec");
   }finally{if(guest!=null)Native950AchievementKbdKingAcceptance.release(w,guest);Native950AchievementKbdKingAcceptance.release(w,a);}
  }
  check(Native950BossHooks.failures().isEmpty(),"No isolated boss hook failures");access();
 }
 public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-ach-nex-vor-"));w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementNexVoragoAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

/** Accepted native boss kills, revival/reset/practice exclusions and private solo equipment checks. */
public final class Native950AchievementKbdKingAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static boolean marked(Player p,int task){Native950Achievements.refresh(p);return Native950Achievements.complete(p,task);}
 static void tick(Player p,int n){for(int i=0;i<n;i++){p.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
 static void equip(Player p,int slot,int id){p.getEquipment().getItems().set(slot,new Item(id));p.getAppearence().generateAppearenceData();}
 static void prepare(Player p){for(int s=0;s<25;s++)Native950KingBlackDragonAcceptance.level(p,s,99);p.getCombatDefinitions().setAutoRetaliate(false);equip(p,Equipment.SLOT_WEAPON,861);equip(p,Equipment.SLOT_ARROWS,882);}
 static void outfit(Player p){int[] slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_SHIELD};int[] ids={12957,2503,2497,2491,41215,25800};for(int i=0;i<slots.length;i++)equip(p,slots[i],ids[i]);}
 static Native950BossSeamAcceptance.Client client(Native950World w,Native950Content c,Native950SaveStore s,NPC bank,String name,WorldTile at)throws Exception{return new Native950BossSeamAcceptance.Client(w,name,1,new int[]{17,23,29,31},at,c,s,bank);}
 static void release(Native950World w,Native950BossSeamAcceptance.Client a){w.releaseForTest(a.session);a.released=true;}
 static void run(Native950World w,Native950SaveStore store)throws Exception{
  Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
  Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);
  Native950BKingBlackDragon kbd=(Native950BKingBlackDragon)Native950BossRegistry.module(Native950BKingBlackDragon.KEY);
  for(int mode=0;mode<4;mode++){
   Native950BossSeamAcceptance.Client a=client(w,content,store,bank,"kbd-ach"+mode,Native950KingBlackDragon.EDGEVILLE_RETURN);
   try{
    prepare(a.player);equip(a.player,Equipment.SLOT_WEAPON,1277);outfit(a.player);check(Native950AchievementCombat.blackDragonhide(a.player),"Six correct equipment slots");
    if(mode==1){equip(a.player,Equipment.SLOT_SHIELD,1540);check(!Native950AchievementCombat.blackDragonhide(a.player),"Other dragonfire shield excluded");}
    Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.maxPlayers=mode==2?2:1;
    Native950BossInstances.Session s=Native950BossInstances.create(a.player,kbd.instanceSpec(),settings);if(mode==3)s.battle().setPractice(true);tick(a.player,3);
    NPC boss=null;for(NPC n:s.battle().npcs())if(n.getId()==50)boss=n;check(boss!=null,"Private KBD spawned");
    a.move(s.instance().tileOf(new WorldTile(2273,4696,0)));tick(a.player,2);check(!marked(a.player,1339),"Outfit and entry alone award nothing");
    boss.setHitpoints(1);a.npc(boss,2);tick(a.player,2);w.nativeCombat().abilityHit(a.player,boss,100000,false,Hit.HitLook.RANGE_DAMAGE,1);tick(a.player,8);
    check(boss.isDead(),"Native final hit kills KBD");check(marked(a.player,1339)==(mode==0),"Equipment, solo instance capacity and practice guards");
    Native950FeatureState.capture(a.player).commit(a.player);check(marked(a.player,1339)==(mode==0),"Result survives save codec");
    if(mode==0){equip(a.player,Equipment.SLOT_CHEST,13486);equip(a.player,Equipment.SLOT_LEGS,13494);equip(a.player,Equipment.SLOT_HANDS,13500);equip(a.player,Equipment.SLOT_FEET,41238);check(Native950AchievementCombat.blackDragonhide(a.player),"Lent black dragonhide variants accepted");for(int id=12958;id<=12962;id++){equip(a.player,Equipment.SLOT_HAT,id);check(Native950AchievementCombat.blackDragonhide(a.player),"Degraded black dragonhide coif "+id);}}
   }finally{release(w,a);}
  }
  Native950BKalphiteKing kk=(Native950BKalphiteKing)Native950BossRegistry.module(Native950BKalphiteKing.KEY);
  for(int mode=0;mode<4;mode++){
   Native950BossSeamAcceptance.Client a=client(w,content,store,bank,"kk-ach"+mode,Native950BKalphiteKing.OUTSIDE);
   try{
    prepare(a.player);WorldObject door=Native950BossSeamAcceptance.objectAt(82014,new WorldTile(2971,1657,0));a.object(door,1,82014);Native950BossInstanceWindowAcceptance.startOpen(a);tick(a.player,12);
    Native950BossInstances.Session s=Native950BossInstances.of(a.player);check(s!=null,"Encrypted Kalphite King entry");if(mode==2)s.battle().setPractice(true);
    NPC boss=null;for(NPC n:s.battle().npcs())if(n.getId()>=16697&&n.getId()<=16699)boss=n;Native950BossFight f=s.battle().fight(boss);Native950BKalphiteKingEncounter e=(Native950BKalphiteKingEncounter)f.encounter();e.next=Long.MAX_VALUE;
    a.move(s.instance().tileOf(new WorldTile(2975,1757,0)));tick(a.player,2);a.npc(boss,2);tick(a.player,2);
    if(mode!=1){
     e.changeForm(0);e.aura=0;boss.setHitpoints(2999);java.lang.reflect.Field rng=Native950BossBattle.class.getDeclaredField("random");rng.setAccessible(true);rng.set(s.battle(),Native950BossRandom.scripted(0));
     e.react(Native950BKalphiteKingAcceptance.incoming(a.player,1,Native950BossFight.Kind.ABILITY,"Tsunami"));rng.set(s.battle(),Native950BossRandom.scripted(.9));check(e.immortalityUsed,"Matching ability triggers existing Immortality");
     boss.setHitpoints(1);w.nativeCombat().abilityHit(a.player,boss,100000,false,Hit.HitLook.MAGIC_DAMAGE,2);check(e.revived&&!boss.isDead(),"Actual lethal hit revives King");check(!marked(a.player,1322),"Revival alone cannot complete achievement");
     if(mode==3){e.reset(f);tick(a.player,4);e.next=Long.MAX_VALUE;check(!e.revived,"Reset clears revival evidence");}
    }
    e.aura=0;e.barricadeUntil=0;e.heldUntil=0;e.immortalityUntil=0;e.next=Long.MAX_VALUE;f.setUntargetable(false);Native950BossStatus.clearAll(a.player);boss.setHitpoints(1);
    a.npc(boss,2);tick(a.player,2);w.nativeCombat().abilityHit(a.player,boss,100000,false,Hit.HitLook.RANGE_DAMAGE,1);tick(a.player,8);
    check(boss.isDead(),"Final native kill accepted");check(marked(a.player,1322)==(mode==0),"Revived kill awards; ordinary/practice/reset excluded");
    Native950FeatureState.capture(a.player).commit(a.player);check(marked(a.player,1322)==(mode==0),"Revival task survives save codec");
   }finally{release(w,a);}
  }
  check(Native950BossHooks.failures().isEmpty(),"No isolated boss hook failure");
 }
 public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-ach-kbd-kk-"));w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementKbdKingAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
}

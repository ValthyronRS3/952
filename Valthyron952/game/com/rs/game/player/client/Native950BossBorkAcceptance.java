package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.Equipment;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;


/** Native encrypted portal/NPC packets for Bork's solo repeat encounter. */
public final class Native950BossBorkAcceptance {
 private static int checks;
 private static final Native950MeleeCombat.Rolls HARMLESS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}};
 private static final Native950MeleeCombat.Rolls LETHAL=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 100000;}public double round(){return 0;}};
 public static void main(String[] args)throws Exception{
  try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"true");System.clearProperty(Native950SpawnScope.PROPERTY);System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();NPCSpawnsDataParser.init();Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-bork-"));w.execute(()->{run(w,store);return null;}).get(600,TimeUnit.SECONDS);System.out.println("PASS native Bork: "+checks+" checks; solo entry, Elite immunity, 50% legions, drops, collapse and repeat access");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}
 }
 private static void run(Native950World w,Native950SaveStore store)throws Exception{
  Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0.1));Native950BossModule module=Native950BossRegistry.module("bork");check(module!=null,"Bork module registered");module.verifyCacheBindings();check(true,"Bork pins, authored profiles and lair floor verify");
  Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);
  Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"borker",1,new int[]{35,1,5,7},Native950BBork.OUTSIDE,content,store,banker);prepare(a.player);w.nativeCombat().rollsForTest(HARMLESS);tick(3);WorldObject portal=Native950BossSeamAcceptance.objectAt(77745,Native950BBork.PORTAL);check(portal!=null,"Bork's actual Chaos Tunnels entrance loaded");a.object(portal,1,77745);tick(5);
  Native950BossInstances.Session session=Native950BossInstances.of(a.player);check(session!=null&&"bork".equals(session.key()),"encrypted portal enters a Bork solo instance");check(session.spec().localSolo()&&session.spec().maxPlayers()==1&&!session.spec().template().isTimed(),"solo chamber has no timed joinable instance rules");
  Native950BossBattle b=battle(session);NPC boss=find(b,7134),elite=find(b,7137);check(boss!=null&&elite!=null&&boss.getMaxHitpoints()==4500&&elite.getMaxHitpoints()==1000,"real combat ID7134 has45000LP and Elite10000LP");check(b.fight(elite).profile().combatLevel==0&&Native950BossProfiles.accuracy(b.fight(elite).profile(),2)==1486,"Elite N/A level does not replace authored magic accuracy");
  b.fight(boss).setNextAttack(1000);a.move(session.instance().tileOf(new WorldTile(3101,5540,0)));tick(2);w.nativeCombat().rollsForTest(LETHAL);a.npc(elite,1);healed(a,8);check(elite.getHitpoints()==1000&&a.said("Your weapon has no effect on him."),"encrypted Attack engages invulnerable Elite without damage");w.nativeCombat().cancelAttack(a.player);w.nativeCombat().rollsForTest(HARMLESS);b.fight(elite).setNextAttack(3);int hp=a.player.getMaxHitpoints();a.player.setHitpoints(hp);tick(4);check(hp-a.player.getHitpoints()>=49&&hp-a.player.getHitpoints()<=60,"Elite's always-hit magic lands in the authored500-600LP range");b.fight(elite).setNextAttack(1000);
  boss.setHitpoints(2250);healed(a,4);check(count(b,7135)==3,"50% life points summons three Ork legions");check(find(b,7135).getMaxHitpoints()==350,"Ork legions use3500LP");for(NPC n:b.npcs())if(n.getId()==7135)b.fight(n).setNextAttack(1000);healed(a,8);check(count(b,7135)==3,"summon happens only once");
  // A directly killed legion gives its own charm; surviving legions disappear without drops on Bork's death.
  NPC legion=find(b,7135);a.move(new WorldTile(legion.getX()-1,legion.getY(),legion.getPlane()));tick(2);legion.setHitpoints(1);w.nativeCombat().rollsForTest(LETHAL);int before=ground(legion);a.npc(legion,2);for(int i=0;i<15&&!legion.isDead();i++)healed(a,1);check(legion.isDead()&&ground(legion)==before+1,"killed legion drops one charm pile: hp="+legion.getHitpoints()+" before="+before+" now="+ground(legion));w.nativeCombat().rollsForTest(HARMLESS);
  a.move(new WorldTile(boss.getX()-1,boss.getY(),boss.getPlane()));tick(2);boss.setHitpoints(1);w.nativeCombat().rollsForTest(LETHAL);before=ground(boss);int kc=Native950BossKillCount.kills(a.player,"bork");a.npc(boss,2);for(int i=0;i<15&&!boss.isDead();i++)healed(a,1);check(boss.isDead()&&Native950BossKillCount.kills(a.player,"bork")==kc+1,"native Attack kills Bork and awards one generic kill count");check(ground(boss)>=before+4,"Bork drops guaranteed bones,coins,charm and gem");check(count(b,7135)==0,"surviving legions removed without ordinary deaths");tick(4);check(count(b,7137)==0,"Elite teleports out after Bork's death");check(a.said("Congratulations! You have slain Bork!"),"native death message delivered");
  healed(a,125);check(Native950BossInstances.of(a.player)==null&&same(a.player,Native950BBork.OUTSIDE),"collapse forces a living player outside the entrance");portal=Native950BossSeamAcceptance.objectAt(77745,Native950BBork.PORTAL);a.object(portal,1,77745);tick(5);session=Native950BossInstances.of(a.player);check(session!=null&&find(battle(session),7134).getHitpoints()==4500,"immediate re-entry starts a fresh fight without daily cooldown");
  a.move(session.instance().tileOf(Native950BBork.ARRIVAL));tick(2);WorldObject exit=Native950BossSeamAcceptance.objectAt(77745,session.instance().tileOf(Native950BBork.EXIT));a.object(exit,1,77745);tick(4);check(Native950BossInstances.of(a.player)==null&&same(a.player,Native950BBork.OUTSIDE),"encrypted exit works before killing Bork");check(Native950BossHooks.failures().isEmpty(),"no isolated boss hook failures "+Native950BossHooks.failures());a.healthy("after Bork");w.releaseForTest(a.session);a.released=true;
 }
 private static Native950BossBattle battle(Native950BossInstances.Session s){for(Native950BossBattle b:Native950BossBattle.live())if(b.session()==s)return b;throw new AssertionError("Missing Bork battle");}
 private static NPC find(Native950BossBattle b,int id){for(NPC n:b.npcs())if(n.getId()==id&&!n.isDead())return n;return null;}
 private static int count(Native950BossBattle b,int id){int count=0;for(NPC n:b.npcs())if(n.getId()==id)count++;return count;}
 private static int ground(NPC n){return World.getRegion(n.getRegionId()).getGroundItemsSafe().size();}
 private static void prepare(Player p){for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.HITPOINTS,Skills.RANGE,Skills.MAGIC,Skills.PRAYER})Native950KingBlackDragonAcceptance.level(p,skill,99);Native950KingBlackDragonAcceptance.level(p,Skills.DEFENCE,1);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));p.getAppearence().generateAppearenceData();p.getCombatDefinitions().setAutoRetaliate(false);}
 private static boolean same(WorldTile a,WorldTile b){return a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
 private static void tick(int n){Native950BossSeamAcceptance.tick(n);}
 private static void healed(Native950BossSeamAcceptance.Client a,int n){for(int i=0;i<n;i++){a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);}}
 private static void check(boolean condition,String why){if(!condition)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
}

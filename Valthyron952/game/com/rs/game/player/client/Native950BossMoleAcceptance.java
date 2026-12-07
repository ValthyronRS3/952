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


/** Encrypted Mole entry choices, copied multi-square lair and normal/hard native encounters. */
public final class Native950BossMoleAcceptance {
 private static int checks;
 private static final Native950MeleeCombat.Rolls HARMLESS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}};
 private static final Native950MeleeCombat.Rolls LETHAL=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 100000;}public double round(){return 0;}};
 public static void main(String[] args)throws Exception{try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"true");System.clearProperty(Native950SpawnScope.PROPERTY);System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();NPCSpawnsDataParser.init();Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-mole-"));w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS native Mole: "+checks+" checks; encrypted mode choice, full lair, five digs, chamber specials, normal/hard drops, respawn and rejoin");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
 private static void run(Native950World w,Native950SaveStore store)throws Exception{
  Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.1));Native950BossModule module=Native950BossRegistry.module("giant-mole");check(module!=null,"Giant Mole module registered");module.verifyCacheBindings();Native950BossDropTables.verify("giant-mole");check(true,"Mole cache identity, floor, entrance and exact drop pins verify");
  Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"moler",1,new int[]{37,5,3,9},Native950BGiantMole.OUTSIDE,content,store,banker);prepare(a.player);w.nativeCombat().rollsForTest(HARMLESS);tick(3);
  for(boolean hard:new boolean[]{false,true}){
   WorldObject roots=Native950BossSeamAcceptance.objectAt(89158,Native950BGiantMole.ROOTS);check(roots!=null,"actual Plant roots loaded");a.object(roots,1,89158);tick(2);check(Native950BossInstances.of(a.player)==null&&Native950BossInstanceWindow.isOpen(a.player),"Crawl down opens the 1591 instance window");if(hard)Native950BossInstanceWindowAcceptance.press(a,4);Native950BossInstanceWindowAcceptance.startSolo(a);tick(5);Native950BossInstances.Session s=Native950BossInstances.of(a.player);check(s!=null&&s.settings().hardMode==hard,"encrypted dialogue creates selected mode");Native950BossBattle b=s.battle();NPC mole=find(b,hard?18934:18932);Native950BossFight f=b.fight(mole);check(mole!=null&&mole.getMaxHitpoints()==7800&&f.profile().attackSpeed==(hard?3:4),"authentic mode HP and cadence");check(count(b,18938)==18,"eighteen authored baby moles populate all three groups");check(Native950Session.musicRegionId(a.player)==6993,"instanced lair plays the source Mole Lair region music");
   check(s.instance().containsTile(s.instance().tileOf(Native950BGiantMole.CHAMBERS[0]))&&s.instance().containsTile(s.instance().tileOf(Native950BGiantMole.CHAMBERS[2]))&&Math.abs(s.instance().tileOf(Native950BGiantMole.ARRIVAL).getY()-s.instance().tileOf(Native950BGiantMole.CHAMBERS[2]).getY())>40,"full northern and southern rooms mapped in extended instance");
   for(int stage=0;stage<5;stage++){Native950BossStatus.clearAll(a.player);
    a.move(adjacent(mole));tick(2);a.npc(mole,2);tick(2);check(w.nativeCombat().engagedTarget(a.player)==mole,"encrypted Attack engages mole before dig"+stage);int[] threshold=hard?new int[]{7000,5825,4650,3475,2300}:new int[]{7000,5625,4250,2875,1500};mole.setHitpoints(threshold[stage]);tick(1);check(w.nativeCombat().engagedTarget(a.player)==null,"dig cancels attack slot while preserving instance roster"+stage);healed(a,6);WorldTile target=stage==4?Native950BGiantMole.HOME:Native950BGiantMole.CHAMBERS[stage];check(same(mole,s.instance().tileOf(target)),"mole reaches expected new chamber"+stage);check(mole.getHitpoints()==threshold[stage],"dig preserves boss life points"+stage);
    a.move(adjacent(mole));tick(2);a.npc(mole,2);healed(a,12);
    if(stage==0)check(count(b,hard?18937:18936)>=3,"north-west chamber summons correct-mode minis");
    if(stage==1){check(!f.defences().stunImmune()&&f.profile().cacheArmour==732,"north-east berserk opens stun window without stale minion armour");check(Native950BossCombat.applyStatus(a.player,mole,Native950BossFight.StatusKind.STUN,2),"real stun lands during Berserk");check(b.achievementCombat!=null&&b.achievementCombat.moleStunned,"Berserk stun is retained for kill achievement");}
    if(stage==2)check(a.said("You hear a crumbling noise above."),"south-east rockfall gives its telegraph");
   }
   Native950BossStatus.clearAll(a.player);if(hard)a.player.getInventory().addItem(Native950BGiantMoleLoot.FALADOR_SHIELD_4,1);a.move(adjacent(mole));tick(2);int before=ground(mole),kc=hard?Native950BossKillCount.hardModeKills(a.player,"giant-mole"):Native950BossKillCount.kills(a.player,"giant-mole");mole.setHitpoints(1);w.nativeCombat().rollsForTest(LETHAL);a.npc(mole,2);for(int i=0;i<20&&!mole.isDead();i++)healed(a,1);check(mole.isDead(),"native Attack kills selected-mode mole");check(ground(mole)>=before+4,"solo drops include bones,claw,skins and current main roll");check(groundHas(mole,Native950BGiantMoleLoot.MOLE_NOSE)==hard,"mole nose drops only for a Falador shield 4 owner");if(hard)a.player.getInventory().deleteItem(Native950BGiantMoleLoot.FALADOR_SHIELD_4,1);check((hard?Native950BossKillCount.hardModeKills(a.player,"giant-mole"):Native950BossKillCount.kills(a.player,"giant-mole"))==kc+1,"mode-specific kill credit once");check(Native950Achievements.complete(a.player,3707),"successful solo kill earns Stunned and Done");check(count(b,18936)+count(b,18937)==0,"death removes summoned minis");w.nativeCombat().rollsForTest(HARMLESS);healed(a,130);check(!mole.isDead()&&mole.getHitpoints()==7800&&same(mole,s.instance().tileOf(Native950BGiantMole.HOME)),"respawn returns full-health mole to central chamber");
   a.move(s.instance().tileOf(Native950BGiantMole.ARRIVAL));tick(2);WorldObject exit=Native950BossSeamAcceptance.objectAt(89159,s.instance().tileOf(Native950BGiantMole.EXIT));check(exit!=null,"copied Surface tunnel exists");a.object(exit,2,89159);tick(4);check(Native950BossInstances.of(a.player)==null&&same(a.player,Native950BGiantMole.OUTSIDE),"encrypted Quick exit returns to Falador");a.object(Native950BossSeamAcceptance.objectAt(89158,Native950BGiantMole.ROOTS),3,89158);tick(4);check(Native950BossInstances.of(a.player)==s,"encrypted Rejoin last instance returns to same live room");Native950BossInstances.leave(a.player);tick(3);
  }
  check(Native950BossHooks.failures().isEmpty(),"no isolated boss callback failures "+Native950BossHooks.failures());a.healthy("after normal and hard Mole");w.releaseForTest(a.session);a.released=true;
 }
 private static NPC find(Native950BossBattle b,int id){for(NPC n:b.npcs())if(n.getId()==id)return n;return null;}
 private static int count(Native950BossBattle b,int id){int n=0;for(NPC x:b.npcs())if(x.getId()==id&&!x.isDead())n++;return n;}
 private static WorldTile adjacent(NPC n){for(int[] d:new int[][]{{-1,0},{3,0},{0,-1},{0,3}}){WorldTile t=new WorldTile(n.getX()+d[0],n.getY()+d[1],n.getPlane());if(Native950BossAreas.floorFree(t,1))return t;}throw new AssertionError("No adjacent floor");}
 private static void reply(Native950BossSeamAcceptance.Client a,int component){io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(6);b.writeInt((1188<<16)|component);b.writeByte(255);b.writeByte(127);a.send(101,b);}
 private static int ground(NPC n){return World.getRegion(n.getRegionId()).getGroundItemsSafe().size();}
 private static boolean groundHas(NPC n,int id){for(com.rs.game.item.floor.FloorItem i:World.getRegion(n.getRegionId()).getGroundItemsSafe())if(i.getId()==id)return true;return false;}
 private static void prepare(Player p){for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.HITPOINTS,Skills.RANGE,Skills.MAGIC,Skills.PRAYER})Native950KingBlackDragonAcceptance.level(p,skill,99);Native950KingBlackDragonAcceptance.level(p,Skills.DEFENCE,1);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));p.getAppearence().generateAppearenceData();p.getCombatDefinitions().setAutoRetaliate(false);}
 private static boolean same(WorldTile a,WorldTile b){return a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
 private static void tick(int n){Native950BossSeamAcceptance.tick(n);}
 private static void healed(Native950BossSeamAcceptance.Client a,int n){for(int i=0;i<n;i++){a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);}}
 private static void check(boolean yes,String text){if(!yes)throw new AssertionError(text);System.out.println("ok "+(++checks)+" "+text);}
}

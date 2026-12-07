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

/** Actual encrypted entrance/Attack packets and world ticks for Corp and the Chaos Elemental. */
public final class Native950BossCorpChaosAcceptance {
    private static int checks;
    private static final Native950MeleeCombat.Rolls HARMLESS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}};
    private static final Native950MeleeCombat.Rolls LETHAL=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 100000;}public double round(){return 0;}};
    public static void main(String[] args)throws Exception{
        try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"true");System.clearProperty(Native950SpawnScope.PROPERTY);System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();NPCSpawnsDataParser.init();Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-corp-chaos-"));w.execute(()->{run(w,store);return null;}).get(600,TimeUnit.SECONDS);System.out.println("PASS native Corp/Chaos: "+checks+" checks; encrypted entrances, attack/death, authored profiles and special effects");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}
    }
    private static void run(Native950World w,Native950SaveStore store)throws Exception{
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0.1));
        Native950BossModule corp=Native950BossRegistry.module("corporeal-beast"),chaos=Native950BossRegistry.module("chaos-elemental");check(corp!=null&&chaos!=null,"both native modules registered");corp.verifyCacheBindings();chaos.verifyCacheBindings();check(true,"both modules verify exact cache pins");
        check(Native950BCorporealBeastEncounter.fullDamageWeapon(1237)&&Native950BCorporealBeastEncounter.fullDamageWeapon(11716)&&!Native950BCorporealBeastEncounter.fullDamageWeapon(1277),"verified spear allowlist excludes sword");
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"corpa",1,new int[]{21,5,9,3},Native950BCorporealBeast.OUTSIDE,content,store,banker);prepare(a.player);w.nativeCombat().rollsForTest(HARMLESS);tick(3);
        WorldObject passage=object(38811,Native950BCorporealBeast.PASSAGE);check(passage!=null,"real final passage loaded");a.object(passage,1,38811);tick(3);check(a.said("peek through the passage"),"encrypted Investigate gives public roster count");
        a.object(passage,2,38811);tick(5);check(Native950BCorporealBeast.ARENA.contains(a.player),"encrypted public entry");NPC publicBoss=find(w,8133,null);check(publicBoss!=null&&publicBoss.getMaxHitpoints()==10000,"public authored 100,000 LP boss");a.move(Native950BCorporealBeast.ARRIVAL);tick(2);a.object(passage,1,38811);tick(4);check(same(a.player,Native950BCorporealBeast.OUTSIDE),"encrypted public exit");
        a.object(passage,3,38811);tick(4);Native950BossInstanceWindowAcceptance.startSolo(a);tick(3);Native950BossInstances.Session session=Native950BossInstances.of(a.player);check(session!=null&&"corporeal-beast".equals(session.key()),"encrypted private option creates instance");NPC boss=findPrivate(w,session);check(boss!=null&&boss!=publicBoss&&boss.getMaxHitpoints()==10000,"isolated authored private boss");
        a.move(session.instance().tileOf(new WorldTile(2984,4383,2)));tick(2);int before=Native950BossKillCount.kills(a.player,"corporeal-beast");boss.setHitpoints(1);w.nativeCombat().rollsForTest(LETHAL);a.npc(boss,2);for(int i=0;i<20&&!boss.isDead();i++)tick(1);check(boss.isDead()&&Native950BossKillCount.kills(a.player,"corporeal-beast")==before+1,"encrypted Attack kills Corp and credits once");tick(2);check(Native950BossKillCount.kills(a.player,"corporeal-beast")==before+1,"Corp cannot duplicate KC");
        a.move(session.instance().tileOf(Native950BCorporealBeast.ARRIVAL));tick(2);a.object(object(38811,session.instance().tileOf(Native950BCorporealBeast.PASSAGE)),1,38811);tick(4);check(Native950BossInstances.of(a.player)==null,"encrypted private passage exit");
        w.nativeCombat().rollsForTest(HARMLESS);a.move(new WorldTile(3264,3928,0));tick(3);NPC ce=find(w,3200,null);check(ce!=null&&ce.getMaxHitpoints()==1725&&w.nativeCombat().fight(ce)!=null,"real public Chaos Elemental receives authored encounter");int chaosBefore=Native950BossKillCount.kills(a.player,"chaos-elemental");int groundBefore=World.getRegion(ce.getRegionId()).getGroundItemsSafe().size();ce.setHitpoints(1);w.nativeCombat().rollsForTest(LETHAL);tick(2);a.npc(ce,2);for(int i=0;i<20&&!ce.isDead();i++)tick(1);check(ce.isDead()&&Native950BossKillCount.kills(a.player,"chaos-elemental")==chaosBefore+1,"encrypted Attack kills Chaos Elemental and credits once");check(World.getRegion(ce.getRegionId()).getGroundItemsSafe().size()>=groundBefore+2,"Chaos Elemental drops both minor and major loot");Native950BossBattle.of(ce).close();w.nativeCombat().rollsForTest(HARMLESS);
        Native950BossBattle madness=spawnCase(chaos,0.9);ce=madness.npcs().get(0);prepare(a.player);a.clearInventory();wear(a.player,Equipment.SLOT_WEAPON,1277);wear(a.player,Equipment.SLOT_HAT,1155);wear(a.player,Equipment.SLOT_CHEST,1117);wear(a.player,Equipment.SLOT_LEGS,1075);wear(a.player,Equipment.SLOT_FEET,1061);a.move(new WorldTile(3264,3928,0));tick(2);a.npc(ce,2);for(int i=0;i<8&&a.player.getEquipment().getItem(Equipment.SLOT_WEAPON)!=null;i++){a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);}check(a.player.getEquipment().getItem(Equipment.SLOT_WEAPON)==null&&a.amount(1277)==1,"Madness removes weapon first through inventory transaction");check(a.player.getInventory().getItems().getUsedSlots()==4,"Madness removes at most four equipped items");check(a.player.getVarsManager().getBitValue(37123)==1,"one Madness attack records one unequip occasion despite four removed items");madness.close();
        Native950BossBattle full=spawnCase(chaos,0.9);ce=full.npcs().get(0);wear(a.player,Equipment.SLOT_WEAPON,1277);for(int i=0;i<28;i++)a.player.getInventory().items.set(i,new Item(385,1));a.move(new WorldTile(3264,3928,0));tick(2);a.npc(ce,2);healed(a,10);check(a.player.getEquipment().getItem(Equipment.SLOT_WEAPON)!=null&&a.player.getInventory().getItems().getUsedSlots()==28,"full backpack prevents Madness without item loss");check(Native950Achievements.complete(a.player,3642),"actual blocked Madness awards Layering Up before a kill");full.close();
        Native950BossBattle confusion=spawnCase(chaos,0.6);ce=confusion.npcs().get(0);a.move(new WorldTile(3264,3928,0));tick(2);WorldTile start=new WorldTile(a.player);a.npc(ce,2);healed(a,10);check(!same(start,a.player)&&Native950BChaosElemental.ARENA.contains(a.player)&&a.player.getY()>=3905,"Confusion relocates to a valid northern arena tile");check(w.nativeCombat().engagedTarget(a.player)==null,"Confusion interrupts player's attack");confusion.close();
        Native950BossBattle.of(publicBoss).close();
        Native950BossBattle coreBattle=Native950BossBattle.open(corp,corp.bossKey(),null,Native950BCorporealBeast.ARENA,Native950BossRandom.scripted(0.01));
        NPC beast=coreBattle.spawn(8133,Native950BCorporealBeast.HOME,new Native950BCorporealBeastEncounter());prepare(a.player);wear(a.player,Equipment.SLOT_WEAPON,11716);a.move(new WorldTile(2984,4383,2));tick(2);
        w.nativeCombat().rollsForTest(new Native950MeleeCombat.Rolls(){public boolean accurate(long x,long y){return true;}public int damage(int max){return 600;}public double round(){return 0;}});a.npc(beast,2);
        NPC core=null;for(int i=0;i<15&&core==null;i++){a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);for(NPC n:coreBattle.npcs())if(n.getId()==8127)core=n;}
        check(core!=null,"active Corp combat naturally creates a dark energy core");w.nativeCombat().cancelAttack(a.player);w.nativeCombat().rollsForTest(HARMLESS);
        Native950BossFight bf=w.nativeCombat().fight(beast);bf.setNextAttack(100);Native950BossFight cf=w.nativeCombat().fight(core);cf.teleport(new WorldTile(a.player));beast.setHitpoints(8000);a.player.setHitpoints(a.player.getMaxHitpoints());a.player.getPrayer().setPrayerpoints(990);int hpBefore=a.player.getHitpoints();tick(1);
        check(hpBefore-a.player.getHitpoints()>=40&&hpBefore-a.player.getHitpoints()<=41&&a.player.getPrayer().getPrayerpoints()==970&&beast.getHitpoints()==8000+hpBefore-a.player.getHitpoints(),"core pulse deals its authored LP, drains 20 prayer points and heals beast for actual damage");
        int healedBeast=beast.getHitpoints();core.getPoison().makePoisoned(1);hpBefore=a.player.getHitpoints();tick(3);check(a.player.getHitpoints()==hpBefore&&beast.getHitpoints()==healedBeast,"poison stops core siphoning and healing");
        beast.setHitpoints(1);w.nativeCombat().rollsForTest(LETHAL);a.npc(beast,2);for(int i=0;i<12&&!beast.isDead();i++){a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);}check(beast.isDead()&&Native950BossBattle.of(core)==null,"beast death removes its surviving core");coreBattle.close();
        a.healthy("after Corp and Chaos encounters");check(Native950BossHooks.failures().isEmpty(),"no isolated boss callback failures: "+Native950BossHooks.failures());w.releaseForTest(a.session);a.released=true;
    }
    private static Native950BossBattle spawnCase(Native950BossModule module,double sample){Native950BossBattle b=Native950BossBattle.open(module,module.bossKey(),null,Native950BChaosElemental.ARENA,Native950BossRandom.scripted(sample));b.spawn(3200,Native950BChaosElemental.HOME,new Native950BChaosElementalEncounter());return b;}
    private static void prepare(Player p){for(int s:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.HITPOINTS,Skills.RANGE,Skills.MAGIC,Skills.PRAYER,Skills.SUMMONING})Native950KingBlackDragonAcceptance.level(p,s,99);Native950KingBlackDragonAcceptance.level(p,Skills.DEFENCE,1);wear(p,Equipment.SLOT_WEAPON,1277);p.getPrayer().setPrayerpoints(990);p.getCombatDefinitions().setAutoRetaliate(false);}
    private static void wear(Player p,int slot,int id){p.getEquipment().getItems().set(slot,new Item(id));p.getAppearence().generateAppearenceData();}
    private static void healed(Native950BossSeamAcceptance.Client a,int n){for(int i=0;i<n;i++){a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);}}
    private static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    private static NPC find(Native950World w,int id,WorldTile at){for(NPC n:w.nativeNpcs())if(n.getId()==id&&(at==null||same(n,at)))return n;return null;}
    private static NPC findPrivate(Native950World w,Native950BossInstances.Session s){for(NPC n:w.nativeNpcs())if(n.getId()==8133&&Native950BossBattle.of(n)!=null&&Native950BossBattle.of(n).session()==s)return n;return null;}
    private static WorldObject object(int id,WorldTile at){return Native950BossSeamAcceptance.objectAt(id,at);}
    private static boolean same(WorldTile a,WorldTile b){return a!=null&&b!=null&&a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
    private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);checks++;System.out.println("ok "+checks+" "+text);}
}




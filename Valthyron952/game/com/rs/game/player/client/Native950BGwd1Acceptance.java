package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** ISAAC-encrypted GWD entry packets, real world population and transactional faction costs. */
public final class Native950BGwd1Acceptance {
 private static int checks;
 private static void check(boolean b,String s){if(!b)throw new AssertionError(s);checks++;System.out.println("ok "+checks+" "+s);}
 public static void main(String[] args)throws Exception{try{
  System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0));
  Native950World world=Native950World.getInstance();world.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-gwd-acceptance-"));world.execute(()->{run(world,store);return null;}).get(900,TimeUnit.SECONDS);
  System.out.println("PASS Native950BGwd1Acceptance "+checks+" checks");System.exit(0);
 }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
 private static void run(Native950World world,Native950SaveStore store)throws Exception{
  Native950BossHooks.preload();for(Native950Gwd1Room r:Native950Gwd1Room.ALL){Native950BossModule m=Native950BossRegistry.module(r.key);check(m instanceof Native950BGwdGeneral,"registered "+r.key);m.verifyCacheBindings();check(true,"cache pins and clear homes "+r.key);}
  Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);
  Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(world,"gwda",1,new int[]{61,17,7,3},Native950Gwd1Room.ALL[0].lobby,content,store,bank);
  Native950BossSeamAcceptance.Client b=new Native950BossSeamAcceptance.Client(world,"gwdb",2,new int[]{63,19,9,5},Native950Gwd1Room.ALL[0].lobby,content,store,bank);
  world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);for(Player p:Arrays.asList(a.player,b.player)){for(int skill:new int[]{Skills.STRENGTH,Skills.AGILITY,Skills.RANGE,Skills.HITPOINTS,Skills.PRAYER})Native950KingBlackDragonAcceptance.level(p,skill,99);p.getCombatDefinitions().setAutoRetaliate(false);}
  try{tick(3);for(Native950Gwd1Room r:Native950Gwd1Room.ALL){
    a.move(r.lobby);tick(2);WorldObject door=Native950BossSeamAcceptance.objectAt(r.door,r.doorTile);check(door!=null,"placed chamber door "+r.name);
    Native950BSysGwd1Dungeon.setCount(a.player,r.faction,39);a.object(door,2,r.door);tick(15);check(!r.area.contains(a.player)&&Native950BSysGwd1Dungeon.count(a.player,r.faction)==39,"39KC refuses "+r.name);
    Native950BSysGwd1Dungeon.setCount(a.player,r.faction,80);a.object(door,2,r.door);tick(15);check(r.area.contains(a.player)&&Native950BSysGwd1Dungeon.count(a.player,r.faction)==40,"public entry spends exactly40 "+r.name);
    List<NPC> group=family(world,r.key,null);check(group.size()==4,"one public general plus three guards "+r.name);NPC boss=null;for(NPC n:group)if(n.getId()==r.id)boss=n;check(boss!=null&&world.nativeCombat().fight(boss)!=null,"general has native encounter "+r.name);Native950BossPassHudChecks.shown(a,new int[]{4929,4931,4935,4933}[r.faction],boss.getMaxHitpoints()*10,1);check(true,"decoded public boss HUD "+r.name);
    WorldObject altar=Native950BossSeamAcceptance.objectAt(r.altar,r.altarTile);check(altar!=null,"room altar "+r.name);a.move(altarContact(r));tick(2);a.object(altar,3,r.altar);for(int t=0;t<25&&!a.player.matches(r.lobby);t++)tick(1);check(a.player.matches(r.lobby),"altar Teleport exits "+r.name);Native950BossPassHudChecks.closed(a);check(true,"altar exit closes boss HUD "+r.name);
  }
  for(Native950Gwd1Room r:Native950Gwd1Room.ALL){
    a.move(r.lobby);b.move(r.lobby);tick(2);WorldObject door=Native950BossSeamAcceptance.objectAt(r.door,r.doorTile);
    Native950BSysGwd1Dungeon.setCount(a.player,r.faction,120);a.object(door,3,r.door);tick(15);check(Native950BossInstanceWindow.isOpen(a.player),"the 1591 instance window "+r.name);
    Native950BossInstanceWindowAcceptance.press(a,4);Native950BossInstanceWindowAcceptance.startOpen(a);tick(3);Native950BossInstances.Session session=Native950BossInstances.of(a.player);check(session!=null&&session.settings().hardMode,"encrypted hard-mode group choice creates instance "+r.name);check(session.battle().roster().contains(a.player),"creator is admitted to battle roster "+r.name);
    check(Native950BSysGwd1Dungeon.count(a.player,r.faction)==80,"private creation spends40 once "+r.name);
    List<NPC> group=family(world,r.key,session);NPC boss=null;for(NPC n:group)if(n.getId()==r.hard)boss=n;check(boss!=null,"hard-mode general identity "+r.name);Native950BossPassHudChecks.shown(a,new int[]{4930,4932,4936,4934}[r.faction],boss.getMaxHitpoints()*10,2);check(true,"decoded hard-mode boss HUD "+r.name);
    Native950BSysGwd1Dungeon.setCount(b.player,r.faction,39);check(!Native950BossInstances.join(b.player,r.key,"gwda"),"join checks own faction KC "+r.name);
    Native950BSysGwd1Dungeon.setCount(b.player,r.faction,80);check(Native950BossInstances.join(b.player,r.key,"gwda"),"second participant joins "+r.name);tick(2);check(Native950BSysGwd1Dungeon.count(b.player,r.faction)==40,"successful join spends40 "+r.name);check(session.battle().roster().contains(b.player),"join admits guest to battle roster "+r.name);
    check(Native950BossInstances.join(b.player,r.key,"gwda")&&Native950BSysGwd1Dungeon.count(b.player,r.faction)==40,"same-session replay does not spend again "+r.name);
    Native950BossFight f=world.nativeCombat().fight(boss);WorldTile contact=contact(boss);check(contact!=null,"attack contact "+r.name);a.move(contact);tick(2);a.npc(boss,2);tick(1);check(world.nativeCombat().engagedTarget(a.player)==boss,"encrypted Attack engages hard general "+r.name);world.nativeCombat().stop(a.player);
    Native950Gwd1HardMechanics mechanics=hard(f);f.setNextAttack(10000);a.player.setHitpoints(a.player.getMaxHitpoints());
    if(r.faction==0){
      mechanics.begin(f,1);int before=boss.getHitpoints();world.nativeCombat().abilityHit(a.player,boss,100,false);check(before-boss.getHitpoints()==110,"Graardor mad takes10percent extra damage");
      mechanics.begin(f,2);tick(2);before=boss.getHitpoints();int playerBefore=a.player.getHitpoints();world.nativeCombat().abilityHit(a.player,boss,100,false);check(before-boss.getHitpoints()>=12&&before-boss.getHitpoints()<=13,"Graardor protect reduces damage by87.5percent");check(a.player.getHitpoints()<playerBefore,"Graardor protect reflects incoming damage");
      mechanics.begin(f,3);before=boss.getHitpoints();world.nativeCombat().abilityHit(a.player,boss,100,false);check(before-boss.getHitpoints()==100,"Graardor smash shout: fists not yet on the ground (BOSSAUTH gwd1: GGS \"While Graardor's hands are on the ground, he will take 25% more damage\")");tick(2);before=boss.getHitpoints();world.nativeCombat().abilityHit(a.player,boss,100,false);check(before-boss.getHitpoints()==125,"Graardor smash fists down take25percent extra damage");tick(17);check(special(f,mechanics)==0,"Graardor smash and rock sequence ends");
    }else if(r.faction==2){
      check(family(world,r.key,session).size()==6,"Kree hard mode owns two whirlwind actors");mechanics.begin(f,1);int before=boss.getHitpoints();world.nativeCombat().abilityHit(a.player,boss,100,false);check(before==boss.getHitpoints()&&f.invulnerable(),"Kree alignment prevents incoming damage");tick(14);check(!f.invulnerable()&&mechanics.special()==0,"Kree alignment releases invulnerability");
    }else if(r.faction==3){
      mechanics.begin(f,1);check(f.invulnerable(),"Kril charge starts invulnerable");for(int step=0;step<30&&special(f,mechanics)!=0;step++)tick(1);check(!f.invulnerable()&&special(f,mechanics)==0,"Kril charge stops at wall or bounded duration");f.setNextAttack(10000);
      f.setTarget(a.player);mechanics.begin(f,2);WorldObject spike=Native950BossSeamAcceptance.objectAt(83098,new WorldTile(a.player));check(spike!=null,"Kril earth spike is a native temporary object");tick(16);check(Native950BossSeamAcceptance.objectAt(83098,spike)!=null,"Kril earth spike stands for 10 seconds (BOSSAUTH gwd1: wiki Earth spikes \"They disappear after 10 seconds has passed.\")");tick(1);check(Native950BossSeamAcceptance.objectAt(83098,spike)==null,"Kril earth spike expires after 17 ticks");
    }
    a.player.setHitpoints(a.player.getMaxHitpoints());
    if(r.faction==1){
      f.setNextAttack(1000);boss.setHitpoints(1);world.nativeCombat().abilityHit(a.player,boss,50,false);check(!boss.isDead()&&f.invulnerable(),"Zilyana first lethal starts invulnerable transition");tick(16);check(f.invulnerable(),"Zilyana transition lasts17ticks");tick(1);check(boss.getId()==17084&&f.lifePoints()==50000&&!f.invulnerable(),"Zilyana phase2 fresh50000LP");
      boss.setHitpoints(1);world.nativeCombat().abilityHit(a.player,boss,50,false);tick(1);check(boss.getId()==17085&&!boss.isDead(),"Zilyana second lethal collapses");
      int hp=boss.getHitpoints();world.nativeCombat().abilityHit(a.player,boss,50,false);check(boss.getHitpoints()==hp,"ordinary attack cannot finish collapsed Zilyana");tick(16);check(boss.getId()==17084&&f.lifePoints()==25000,"un-finished Zilyana revives25000LP");
      boss.setHitpoints(1);world.nativeCombat().abilityHit(a.player,boss,50,false);tick(1);Native950AbilityBook.Ability ultimate=null;for(Native950AbilityBook.Ability ab:Native950AbilityBook.all())if(ab.kind==Native950AbilityBook.ULTIMATE&&!ab.targetless){ultimate=ab;break;}
      check(ultimate!=null,"damaging ultimate fixture");world.nativeCombat().abilityHit(a.player,boss,50,false,com.rs.game.Hit.HitLook.MELEE_DAMAGE,0,ultimate);check(boss.isDead(),"damaging ultimate finishes hard Zilyana");
    }
    Native950BossInstances.leave(b.player);tick(2);check(!session.battle().roster().contains(b.player),"leaving releases guest from roster "+r.name);Native950BSysGwd1Dungeon.setCount(b.player,r.faction,39);check(!Native950BossInstances.rejoin(b.player,r.key),"rejoin checks own KC "+r.name);Native950BSysGwd1Dungeon.setCount(b.player,r.faction,80);check(Native950BossInstances.rejoin(b.player,r.key),"eligible rejoin "+r.name);tick(2);check(Native950BSysGwd1Dungeon.count(b.player,r.faction)==40,"rejoin spends40 exactly once "+r.name);
    Native950BossInstances.leave(b.player);Native950BossInstances.leave(a.player);tick(2);
  }
  a.healthy("GWD routes");b.healthy("second viewer");check(Native950BossHooks.failures().isEmpty(),"boss callbacks have no failures "+Native950BossHooks.failures());
  }finally{world.releaseForTest(a.session);a.released=true;world.releaseForTest(b.session);b.released=true;}
 }
 static List<NPC> family(Native950World w,String key,Native950BossInstances.Session s){List<NPC> list=new ArrayList<>();for(NPC n:w.nativeNpcs()){Native950BossBattle b=Native950BossBattle.of(n);if(b!=null&&b.key()!=null&&key.equals(b.key().key)&&b.session()==s)list.add(n);}return list;}
 private static WorldTile altarContact(Native950Gwd1Room r){for(int radius=1;radius<5;radius++)for(int x=-radius;x<=radius;x++)for(int y=-radius;y<=radius;y++){WorldTile t=r.altarTile.transform(x,y,0);if(r.area.contains(t)&&Native950BossAreas.floorFree(t,1))return t;}throw new AssertionError("No altar contact");}
 private static WorldTile contact(NPC n){int size=n.getSize();for(int x=-1;x<=size;x++)for(int y=-1;y<=size;y++){if(x>=0&&x<size&&y>=0&&y<size)continue;WorldTile t=n.transform(x,y,0);if(Native950BossAreas.floorFree(t,1))return t;}return null;}
 private static Native950Gwd1HardMechanics hard(Native950BossFight f)throws Exception{java.lang.reflect.Field field=Native950Gwd1Encounter.class.getDeclaredField("hard");field.setAccessible(true);return (Native950Gwd1HardMechanics)field.get(f.encounter());}
 private static void reply(Native950BossSeamAcceptance.Client a,int component){int hash=(1188<<16)|component;io.netty.buffer.ByteBuf buf=io.netty.buffer.Unpooled.buffer(6);buf.writeInt(hash);buf.writeByte(255);buf.writeByte(127);a.send(101,buf);}
 private static void tick(int n){Native950BossSeamAcceptance.tick(n);}
 /** BOSSAUTH gwd1: the special in progress - the gwd1 generals keep it on their encounter (reflection keeps this compiling on master). */ private static int special(Native950BossFight f,Native950Gwd1HardMechanics m){try{java.lang.reflect.Method s=f.encounter().getClass().getDeclaredMethod("special");s.setAccessible(true);return (Integer)s.invoke(f.encounter());}catch(NoSuchMethodException none){return m.special();}catch(Exception e){throw new AssertionError(e);}}
}

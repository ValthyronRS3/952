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


/** Encrypted public event actors, added/transform body masks, minion gates and multiplayer rewards. */
public final class Native950BossDemonFlashMobAcceptance {
 private static int checks;
 private static final Native950MeleeCombat.Rolls HARMLESS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}};
 private static final Native950MeleeCombat.Rolls LETHAL=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 100000;}public double round(){return 0;}};
 public static void main(String[] args)throws Exception{try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"true");System.clearProperty(Native950SpawnScope.PROPERTY);System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();NPCSpawnsDataParser.init();Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-dfm-"));w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS native Demon Flash Mob: "+checks+" checks; native14locations, appearance, gates, siphon, multiplayer eligibility and rewards");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
 private static void run(Native950World w,Native950SaveStore store)throws Exception{
  Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.1));Native950BDemonFlashMob module=(Native950BDemonFlashMob)Native950BossRegistry.module("demon-flash-mob");check(module!=null,"Demon Flash Mob registered");module.verifyCacheBindings();check(true,"all boss/minion profiles, presentation and exact loot pins verified");
  Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"demonone",1,new int[]{37,5,3,9},new WorldTile(2540,3354,0),content,store,banker);prepare(a.player);w.nativeCombat().rollsForTest(HARMLESS);tick(2);
  for(int loc=0;loc<14;loc++){Native950BDemonFlashMobEncounter e=module.start(loc,0,0,"Castellan Acidius the Blazing",Native950BossRandom.scripted(.1));check(e.b.npcs().size()==13&&e.f.lifePoints()==200000&&e.f.maxLifePoints()==400000,"location"+loc+" places half-health boss and exactly12 minions");for(NPC n:e.b.npcs())check(Native950BossAreas.floorFree(n,n.getSize()),"location"+loc+" clear actor footprint"+n.getId());e.close();}
  Native950BDemonFlashMobEncounter e=module.start(0,3,9,"General Acidius the Terrifying",Native950BossRandom.scripted(.1));Native950BossBattle b=e.b;NPC boss=e.f.npc();int from=a.frames.size();a.move(adjacent(boss));healed(a,2);check(models(a,from,3),"encrypted added NPC publishes verified950 body override and name");check(e.f.untargetable()&&count(b,16726)==6&&count(b,16727)==4&&count(b,16729)==2,"protected boss has6 imp,4 lesser,2black actors");a.npc(boss,2);tick(2);check(w.nativeCombat().engagedTarget(a.player)!=boss,"protected boss rejects forged encrypted Attack");adrenaline(a,45);a.move(new WorldTile(boss.getX()+10,boss.getY(),0));tick(3);adrenaline(a,90);
  // Advance to the exact first siphon deadline while protected; no player damage credit.
  long firstAt=firstSiphon(e);while(e.f.now()<firstAt)healed(a,1);check(e.f.lifePoints()==212000&&first(b,16727).getHitpoints()==2700,"100-tick siphon drains3000LP from eachlesser and heals12000LP");
  NPC imp=first(b,16726);a.move(adjacent(imp));tick(2);imp.setHitpoints(1);w.nativeCombat().rollsForTest(LETHAL);a.npc(imp,2);for(int i=0;i<12&&!imp.isDead();i++)healed(a,1);check(imp.isDead(),"encrypted Attack kills an imp herald");w.nativeCombat().rollsForTest(HARMLESS);for(NPC n:new java.util.ArrayList<NPC>(b.npcs()))if(n.getId()==16726&&!n.isDead())e.f.damageNpc(n,100000,com.rs.game.Hit.HitLook.REGULAR_DAMAGE);tick(1);check(count(b,16728)==4&&count(b,16729)==2,"last imp unlocks all lessers whileblacks stayprotected");
  int lesserHp=first(b,16728).getHitpoints(),blackHp=first(b,16729).getHitpoints();long until=nextSiphon(e);while(e.f.now()<until)healed(a,1);check(first(b,16728).getHitpoints()==lesserHp&&first(b,16729).getHitpoints()==blackHp-600,"siphon switches toblack immediately afterimps die");for(NPC n:new java.util.ArrayList<NPC>(b.npcs()))if(n.getId()==16728&&!n.isDead())e.f.damageNpc(n,100000,com.rs.game.Hit.HitLook.REGULAR_DAMAGE);tick(1);check(count(b,16730)==2&&e.blackReleased,"last lesser unlocksblack and permanentlystopssiphon");from=a.frames.size();for(NPC n:new java.util.ArrayList<NPC>(b.npcs()))if(n.getId()==16730&&!n.isDead())e.f.damageNpc(n,100000,com.rs.game.Hit.HitLook.REGULAR_DAMAGE);a.move(adjacent(boss));healed(a,2);check(boss.getId()==16732&&!e.f.untargetable(),"lastblack transforms andunlocks boss");check(models(a,from,3),"native transform resends body override");
  Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(w,"demontwo",2,new int[]{17,8,1,4},adjacent(boss),content,store,banker);prepare(c.player);tick(2);check(models(c,0,3),"later viewer receives body override foralreadytransformed boss");com.rs.network.protocol.modern950.Native950NpcMasks.Update ordinary=new com.rs.network.protocol.modern950.Native950NpcMasks.Update();check(!Native950BDemonFlashMobAppearance.extraMasks(banker,ordinary,true),"ordinary NPC receives no demonoverride");
  w.nativeCombat().rollsForTest(new Native950MeleeCombat.Rolls(){public boolean accurate(long x,long y){return true;}public int damage(int max){return 1000;}public double round(){return 0;}});a.npc(boss,2);healed(a,8);check(e.rewarded.contains(a.player),"native tier90 hit earns powerfulblow eligibility");c.npc(boss,2);for(int i=0;i<8;i++){a.player.setHitpoints(990);c.player.setHitpoints(990);tick(1);}check(e.rewarded.contains(c.player),"second nativeparticipant earns ownshare");
  a.move(new WorldTile(centreX(e)+40,centreY(e),0));tick(2);check(!e.rewarded.contains(a.player),"leaving eventarena loses eligibility");a.move(adjacent(boss));tick(2);a.npc(boss,2);healed(a,8);check(e.rewarded.contains(a.player),"returning participant must landnewpowerfulhit");w.nativeCombat().rollsForTest(HARMLESS);int before=ground(boss);boss.setHitpoints(1);w.nativeCombat().rollsForTest(LETHAL);a.npc(boss,2);for(int i=0;i<15&&!boss.isDead();i++){c.player.setHitpoints(990);healed(a,1);}check(boss.isDead()&&e.dead,"native bossdeath completes encounter");check(ground(boss)>=before+8,"two recipients receivefive mainshares,twoinfernalashes andoneaccursedstack");check(Native950BDemonFlashMob.adrenalineGain(a.player,90)==90,"deadboss immediatelyendsTerrifying");c.healthy("afterDemonFlashMob");w.releaseForTest(c.session);c.released=true;
  mechanics(module,w,a);resonance(module,w,a);
  check(Native950BossHooks.failures().isEmpty(),"zero isolatedboss failures "+Native950BossHooks.failures());a.healthy("afterDemonFlashMob");w.releaseForTest(a.session);a.released=true;
 }
 private static void mechanics(Native950BDemonFlashMob module,Native950World w,Native950BossSeamAcceptance.Client a)throws Exception{
  w.nativeCombat().rollsForTest(HARMLESS);
  for(int suffix:new int[]{0,7,4,6,1,3,2,5,8,9}){
   Native950BossStatus.clearAll(a.player);a.player.setPoisonImmune(0);Native950BDemonFlashMobEncounter e=module.start(0,3,suffix,"General Acidius the "+Native950BDemonFlashMob.SUFFIX[suffix],Native950BossRandom.scripted(.5));for(NPC n:new java.util.ArrayList<NPC>(e.b.npcs()))if(n!=e.f.npc())e.f.damageNpc(n,100000,com.rs.game.Hit.HitLook.REGULAR_DAMAGE);tick(1);a.move(adjacent(e.f.npc()));tick(3);a.npc(e.f.npc(),2);e.f.setNextAttack(0);a.player.setHitpoints(990);tick(2);e.f.setNextAttack(1000);
   if(suffix==0||suffix==7||suffix==4){check(e.f.dot(a.player,"dfm-bleed").active(),"suffix"+suffix+" appliesonactualnativehit");tick(2);check(e.f.dot(a.player,"dfm-bleed").hitsLanded()>0,"suffix"+suffix+" bleedticks");Native950BossStatus.freedom(a.player);tick(2);check(!e.f.dot(a.player,"dfm-bleed").active(),"Freedom clears suffix"+suffix+" bleed");}
   if(suffix==6||suffix==1){check(e.f.dot(a.player,"dfm-poison").active(),"suffix"+suffix+" poisons onnativehit");tick(5);check(e.f.dot(a.player,"dfm-poison").hitsLanded()==1,"poisonfirstpulse at5ticks");a.player.setPoisonImmune(Utils.currentTimeMillis()+10000);tick(5);check(!e.f.dot(a.player,"dfm-poison").active(),"antipoison endsincreasingpoison");}
   if(suffix==3||suffix==2){check(Native950BossStatus.walkRefusal(a.player)!=null&&Native950BossStatus.attackRefusal(a.player)!=null,"suffix"+suffix+" stunsandbinds");Native950BossStatus.freedom(a.player);check(Native950BossStatus.walkRefusal(a.player)==null,"Freedom removesDemonstun");}
   if(suffix==5){a.player.getSkills().setLevelWithoutRefresh(Skills.ATTACK,99);a.player.setAttackedByDelay(Utils.currentTimeMillis()+12000);tick(5);check(a.player.getSkills().getLevel(Skills.ATTACK)<99,"Obscured drainscombatstats nearby");a.player.getSkills().setLevelWithoutRefresh(Skills.ATTACK,99);a.player.setOverloadDelay(50);tick(5);check(a.player.getSkills().getLevel(Skills.ATTACK)>=99,"overload suppressesObscureddrain");a.player.setOverloadDelay(0);}
   if(suffix==9)check(Native950BDemonFlashMob.adrenalineGain(a.player,90)==45,"Terrifying range appliesafterunlock");e.close();
  }
  Native950BossStatus.clearAll(a.player);a.player.setPoisonImmune(0);
 }
 private static void resonance(Native950BDemonFlashMob module,Native950World w,Native950BossSeamAcceptance.Client a)throws Exception{
  Native950BDemonFlashMobEncounter e=module.start(0,3,9,"General Acidius the Terrifying",Native950BossRandom.scripted(.5));for(NPC n:new java.util.ArrayList<NPC>(e.b.npcs()))if(n!=e.f.npc())e.f.damageNpc(n,100000,com.rs.game.Hit.HitLook.REGULAR_DAMAGE);tick(1);a.move(adjacent(e.f.npc()));tick(3);e.f.setNextAttack(1000);a.npc(e.f.npc(),2);tick(1);e.f.setNextAttack(1000);
  Native950KingBlackDragonAcceptance.level(a.player,Skills.DEFENCE,99);a.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1189));a.player.getAppearence().generateAppearenceData();e.f.setProfile(Native950BossProfiles.derive("demon-flash-mob",16732,new Native950BossProfiles.Scale().accuracy(0,100000)),true);
  Native950Abilities.reset(a.player);Native950ActionBar.command(a.player,new String[]{"1","resonance"});a.button(1430,66,1,-1,-1);tick(1);check(Native950DefensiveAbilities.resonance(a.player),"encrypted action bar activates Resonance before demon launch");
  e.f.setNextAttack(0);e.tick(e.f);e.f.setNextAttack(1000);check(!Native950DefensiveAbilities.resonance(a.player),"demon launch cancels an already active Resonance");a.player.setHitpoints(500);tick(1);check(a.player.getHitpoints()<500,"cancelled Resonance does not heal the arriving attack");
  Native950Abilities.reset(a.player);e.f.setNextAttack(0);e.tick(e.f);e.f.setNextAttack(1000);a.player.setHitpoints(500);a.button(1430,66,1,-1,-1);tick(1);check(a.player.getHitpoints()>500,"encrypted Resonance after launch heals the in-flight attack");check(!Native950DefensiveAbilities.resonance(a.player),"post-launch Resonance is consumed at landing");e.close();a.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);a.player.getAppearence().generateAppearenceData();
 }
 private static void adrenaline(Native950BossSeamAcceptance.Client a,int expected){
  Native950Abilities.setAdrenaline(a.player,0);check(Native950Abilities.basicAttack(a.player),"actual basic attack gain boundary accepts at range "+expected);check(Native950Abilities.adrenaline(a.player)==expected,"actual basic attack grants "+expected+" tenths");
  Native950Abilities.setAdrenaline(a.player,0);Native950AbilityExpansion.pay(a.player,Native950MeleeAbilityExpansion.CHAOS);check(Native950Abilities.adrenaline(a.player)==expected,"actual offensive ability payment grants "+expected+" once");
  Native950Abilities.setAdrenaline(a.player,0);Native950BossPlayer.addAdrenaline(a.player,90);check(Native950Abilities.adrenaline(a.player)==expected,"scripted positive gain shares the modifier");
  Native950Abilities.setAdrenaline(a.player,500);Native950AbilityExpansion.pay(a.player,Native950MeleeAbilityExpansion.SLAUGHTER);check(Native950Abilities.adrenaline(a.player)==250,"Terrifying does not halve ability costs");
  Native950Abilities.setAdrenaline(a.player,90);check(Native950Abilities.adrenaline(a.player)==90,"explicit adrenaline assignment remains exact");
 }
 private static long firstSiphon(Native950BDemonFlashMobEncounter e)throws Exception{return nextSiphon(e);}
 private static long nextSiphon(Native950BDemonFlashMobEncounter e)throws Exception{java.lang.reflect.Field f=e.getClass().getDeclaredField("siphonAt");f.setAccessible(true);return f.getLong(e);}
 private static int centreX(Native950BDemonFlashMobEncounter e){return e.centre.getX();}private static int centreY(Native950BDemonFlashMobEncounter e){return e.centre.getY();}
 private static NPC first(Native950BossBattle b,int id){for(NPC n:b.npcs())if(n.getId()==id&&!n.isDead())return n;throw new AssertionError("No living"+id);}
 private static boolean models(Native950BossSeamAcceptance.Client a,int from,int prefix){byte[] bytes=new byte[16];for(int i=0;i<4;i++){int id=83210+5*i+prefix;bytes[4*i]=(byte)(0x80|id>>>24);bytes[4*i+1]=(byte)(id>>>16);bytes[4*i+2]=(byte)(id>>>8);bytes[4*i+3]=(byte)id;}for(int n=from;n<a.frames.size();n++){byte[] body=a.frames.get(n).body;outer:for(int j=0;j<=body.length-16;j++){for(int i=0;i<16;i++)if(body[i+j]!=bytes[i])continue outer;return true;}}return false;}
 private static NPC find(Native950BossBattle b,int id){for(NPC n:b.npcs())if(n.getId()==id)return n;return null;}
 private static int count(Native950BossBattle b,int id){int n=0;for(NPC x:b.npcs())if(x.getId()==id&&!x.isDead())n++;return n;}
 private static WorldTile adjacent(NPC n){for(int[] d:new int[][]{{-1,0},{1,0},{0,-1},{0,1}}){WorldTile t=new WorldTile(n.getX()+d[0],n.getY()+d[1],n.getPlane());if(Native950BossAreas.floorFree(t,1))return t;}throw new AssertionError("No adjacent floor");}
 private static void reply(Native950BossSeamAcceptance.Client a,int component){io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(6);b.writeInt((1188<<16)|component);b.writeByte(255);b.writeByte(127);a.send(101,b);}
 private static int ground(NPC n){return World.getRegion(n.getRegionId()).getGroundItemsSafe().size();}
 private static void prepare(Player p){for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.HITPOINTS,Skills.RANGE,Skills.MAGIC,Skills.PRAYER})Native950KingBlackDragonAcceptance.level(p,skill,99);Native950KingBlackDragonAcceptance.level(p,Skills.DEFENCE,1);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(26587));p.getAppearence().generateAppearenceData();p.getCombatDefinitions().setAutoRetaliate(false);}
 private static boolean same(WorldTile a,WorldTile b){return a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
 private static void tick(int n){Native950BossSeamAcceptance.tick(n);}
 private static void healed(Native950BossSeamAcceptance.Client a,int n){for(int i=0;i<n;i++){a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);}}
 private static void check(boolean yes,String text){if(!yes)throw new AssertionError(text);System.out.println("ok "+(++checks)+" "+text);}
}

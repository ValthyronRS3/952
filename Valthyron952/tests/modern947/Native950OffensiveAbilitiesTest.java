package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;
/** Independent arithmetic and strict-boundary checks for the current-cache Punish contract. */
public class Native950OffensiveAbilitiesTest {
 @Test public void modernLevelCurveHasPublishedEndpoints(){assertEquals(0,Native950OffensiveAbilities.scaledLevel(0),0);assertEquals(145,Native950OffensiveAbilities.scaledLevel(145),1e-10);assertTrue(Native950OffensiveAbilities.scaledLevel(60)>60);}
 @Test public void weaponTierIsCappedByBoostedStrength(){assertEquals(12,Native950OffensiveAbilities.baseDamage(1,5,0,false,0),0);assertEquals(12,Native950OffensiveAbilities.baseDamage(1,90,0,false,0),0);}
  // r6 combatmath: the two-handed row was 832 (floor(9.6t+b) + floor(4.8t+b/2) floored apart). The wiki's AD_2h floors the
 // weapon term once, floor(2.5 f) + floor(1.25 f) + floor(14.4 min(t,S) + 1.5 b) = 362 + 181 + floor(290.85) = 833 (Ability damage).
 @Test public void twoHandAndOffhandUseTheirOwnFloorOrder(){assertEquals(555,Native950OffensiveAbilities.baseDamage(145,20,0,false,1.9),0);assertEquals(832,Native950OffensiveAbilities.baseDamage(145,20,20,false,1.9),0);assertEquals(833,Native950OffensiveAbilities.baseDamage(145,20,0,true,1.9),0);}
 @Test public void punishCurrentDamageWindowIs110Through130(){assertEquals(110,damage(0,1,100,100));assertEquals(130,damage(1,1,100,100));assertEquals(120,damage(.5,1,100,100));}
 @Test public void executeUsesStrictlyBelowHalfNotRoundedPercent(){assertEquals(110,damage(0,1,50,100));assertEquals(275,damage(0,1,49,100));assertEquals(275,damage(0,1,50,101));}
 @Test public void currentCriticalCurveUsesStrengthAndNoOldTwentyPercentFloor(){assertEquals(1.1,Native950OffensiveAbilities.criticalMultiplier(1),0);assertEquals(1.15,Native950OffensiveAbilities.criticalMultiplier(20),0);assertEquals(1.35,Native950OffensiveAbilities.criticalMultiplier(60),0);assertEquals(1.5,Native950OffensiveAbilities.criticalMultiplier(145),0);}
 @Test public void criticalChanceHasExactTenPercentBoundary(){assertEquals(165,damage(0,.099,100,100));assertEquals(110,damage(0,.1,100,100));}
 @Test public void damagePotentialAndPrayerApplyBeforeOneHpConversion(){assertEquals(0,Native950OffensiveAbilities.damage(1000,.009,0,1,90,100,100,1));assertEquals(55,Native950OffensiveAbilities.damage(1000,.5,0,1,90,100,100,1));assertEquals(60,Native950OffensiveAbilities.damage(1000,.5,0,1,90,100,100,1.1));}
 @Test public void rawDamagePreservedForTargetPipelineAndRollClamped(){assertEquals(4875000,Native950OffensiveAbilities.damage(1e7,1,1,0,90,1,100,1));assertEquals(110,damage(-1,1,100,100));assertEquals(130,damage(2,1,100,100));}
 @Test public void explicitProvokeStartsOnlyNpcAndKeepsCadence(){try(Encounter f=new Encounter()){
  assertNull(f.combat.provoke(f.p,f.n));assertNull(f.combat.engagedTarget(f.p));f.step();assertEquals(50,f.n.getHitpoints());assertEquals(91,f.p.getHitpoints());
  assertNull(f.combat.provoke(f.p,f.n));f.step();assertEquals(91,f.p.getHitpoints());assertEquals(50,f.n.getHitpoints());
 }}
 @Test public void provokeRefusesTakenEncounterAndStaleNpcIdentity(){try(Encounter f=new Encounter()){
  com.rs.game.player.Player other=com.rs.game.player.Player.createNative950("other",new com.rs.game.WorldTile(3217,3258,0),f.channel);other.setActive(true);other.setIndex(2);f.people.add(other);f.combat.attach(other);
  assertNull(f.combat.provoke(f.p,f.n));assertNotNull(f.combat.provoke(other,f.n));
  f.creatures.remove(f.n);assertNotNull(f.combat.provoke(f.p,f.n));assertNull(f.combat.engagedTarget(other));f.combat.detach(other);
 }}
 @Test public void provokeRechecksControllerMutationAndTeleport(){try(Encounter f=new Encounter()){
  f.p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canHit(com.rs.game.Entity e){player.lock();return true;}});
  assertNotNull(f.combat.provoke(f.p,f.n));assertFalse(f.n.isNative950CombatEngaged());f.p.getControlerManager().forceStop();f.p.unlock();
  f.p.setNextWorldTile(new com.rs.game.WorldTile(3217,3258,1));assertNotNull(f.combat.provoke(f.p,f.n));
 }}
 @Test public void provokeRejectsOtherEncounterAndNeverResetsExistingAttack(){try(Encounter f=new Encounter()){
  com.rs.game.npc.NPC another=com.rs.game.npc.NPC.createNative950(12353,new com.rs.game.WorldTile(3218,3259,0),1);another.setIndex(2);f.creatures.add(another);f.combat.register(another,Encounter.profile());
  assertNull(f.combat.attack(f.p,f.n));assertNotNull(f.combat.provoke(f.p,another));assertNull(f.combat.provoke(f.p,f.n));assertSame(f.n,f.combat.engagedTarget(f.p));
 }}
 // ---- Ability book registry and adrenaline rules (TOP50 #9 contract; pure, no cache) ----
 @Test public void registryRowsAndNamesAgreeAndRemovedAbilitiesAreAbsent(){
  java.util.List<Native950AbilityBook.Ability> all=Native950AbilityBook.all();assertTrue(all.size()>19);
  for(Native950AbilityBook.Ability a:all){assertSame(a,Native950AbilityBook.byRow(a.book,a.row));assertSame(a,Native950AbilityBook.byName(a.kind==0?a.bookName()+" basic attack":a.name));}
  assertEquals("Punish",Native950AbilityBook.byRow(Native950AbilityBook.MELEE,9).name);assertEquals("Anticipation",Native950AbilityBook.byRow(Native950AbilityBook.DEFENCE,1).name);
  assertSame(Native950AbilityBook.byName("Adaptive Strike"),Native950AbilityBook.byName(" adaptive_strike "));
  for(String removed:new String[]{"Sever","Havoc","Kick","Cleave","Smash","Slice","Quake"})assertNull(removed,Native950AbilityBook.byName(removed));
  assertNotNull(Native950AbilityBook.byRow(Native950AbilityBook.MELEE,7));assertNotNull(Native950AbilityBook.byRow(Native950AbilityBook.MELEE,100));assertNull(Native950AbilityBook.byRow(0,0));assertNull(Native950AbilityBook.byName(null));
  assertEquals(10147,Native950AbilityBook.enumOf(Native950AbilityBook.MELEE));assertEquals(6736,Native950AbilityBook.enumOf(Native950AbilityBook.DEFENCE));assertEquals(6738,Native950AbilityBook.enumOf(Native950AbilityBook.RANGED));assertEquals(6740,Native950AbilityBook.enumOf(Native950AbilityBook.MAGIC));assertEquals(6737,Native950AbilityBook.enumOf(Native950AbilityBook.CONSTITUTION));
 }
 @Test public void kindsDecideRequirementAndSelfAbilitiesAreTargetless(){
  Native950AbilityBook.Ability punish=Native950AbilityBook.byName("Punish"),hurricane=Native950AbilityBook.byName("Hurricane"),overpower=Native950AbilityBook.byName("Overpower"),dismember=Native950AbilityBook.byName("Dismember");
  assertEquals(Native950AbilityBook.BASIC,punish.kind);assertEquals(Native950AbilityBook.ENHANCED,hurricane.kind);assertEquals(Native950AbilityBook.ULTIMATE,overpower.kind);
  assertEquals(0,punish.requirement());assertEquals(250,hurricane.requirement());assertEquals(600,overpower.requirement());assertEquals(0,dismember.requirement());
  assertEquals("basic",punish.kindName());assertEquals("enhanced",hurricane.kindName());assertEquals("ultimate",overpower.kindName());
  int targetless=0;for(Native950AbilityBook.Ability a:Native950AbilityBook.all()){if(a.targetless)targetless++;assertEquals(a.book!=Native950AbilityBook.DEFENCE&&a.book!=Native950AbilityBook.CONSTITUTION&&!a.targetless,a.offensive());}
  assertTrue("Self buffs, summons and movement have targetless rows",targetless>2);
  assertTrue(Native950AbilityBook.byName("Anticipation").targetless);assertTrue(Native950AbilityBook.byName("Berserk").targetless);
  assertTrue(hurricane.twoHanded);assertFalse(punish.twoHanded);
 }
 @Test public void adrenalineRefusalIsAnExactBoundaryOnTheRequirement(){
  Native950AbilityBook.Ability hurricane=Native950AbilityBook.byName("Hurricane"),overpower=Native950AbilityBook.byName("Overpower"),punish=Native950AbilityBook.byName("Punish");
  assertNotNull(Native950AbilityBook.adrenalineRefusal(hurricane,249));assertNull(Native950AbilityBook.adrenalineRefusal(hurricane,250));
  assertNotNull(Native950AbilityBook.adrenalineRefusal(overpower,599));assertNull(Native950AbilityBook.adrenalineRefusal(overpower,600));
  assertNull(Native950AbilityBook.adrenalineRefusal(punish,0));assertTrue(Native950AbilityBook.adrenalineRefusal(overpower,0).contains("60%"));
 }
 @Test public void basicsGenerateEnhancedAndUltimatesSpendWithinZeroAndHundredPercent(){
  Native950AbilityBook.Ability punish=Native950AbilityBook.byName("Punish"),adaptive=Native950AbilityBook.byName("Adaptive Strike"),hurricane=Native950AbilityBook.byName("Hurricane"),overpower=Native950AbilityBook.byName("Overpower"),dismember=Native950AbilityBook.byName("Dismember");
  assertEquals(90,Native950AbilityBook.afterActivation(punish,0));assertEquals(120,Native950AbilityBook.afterActivation(adaptive,0));assertEquals(1000,Native950AbilityBook.afterActivation(punish,950));
  assertEquals(50,Native950AbilityBook.afterActivation(hurricane,300));assertEquals(400,Native950AbilityBook.afterActivation(overpower,1000));assertEquals(0,Native950AbilityBook.afterActivation(overpower,600));
  assertEquals(0,Native950AbilityBook.afterActivation(overpower,100));assertEquals(370,Native950AbilityBook.afterActivation(dismember,370));
 }
 @Test public void drainHoldsSeventeenIdleTicksThenFivePercentEverySecondTick(){
  for(long idle=0;idle<=17;idle++)assertEquals(500,Native950AbilityBook.drained(500,idle));
  assertEquals(450,Native950AbilityBook.drained(500,18));assertEquals(500,Native950AbilityBook.drained(500,19));assertEquals(450,Native950AbilityBook.drained(500,20));
  assertEquals(0,Native950AbilityBook.drained(30,18));assertEquals(0,Native950AbilityBook.drained(0,18));assertEquals(0,Native950AbilityBook.drained(0,100));
  int bar=300;long idle=17;int drains=0;while(bar>0){idle++;int next=Native950AbilityBook.drained(bar,idle);if(next!=bar)drains++;bar=next;}
  assertEquals(6,drains);assertEquals(28,idle);
 }
 @Test public void damageWindowsFollowTheWikiRangesAndClampTheRoll(){
  Native950AbilityBook.Ability rend=Native950AbilityBook.byName("Rend"),backhand=Native950AbilityBook.byName("Backhand");
  assertEquals(1.35,rend.window(0),1e-12);assertEquals(1.65,rend.window(1),1e-12);assertEquals(1.5,rend.window(.5),1e-12);assertEquals(1.35,rend.window(-3),1e-12);assertEquals(1.65,rend.window(7),1e-12);
  assertEquals(95,Native950OffensiveAbilities.hit(1000,1,0,1,.1,60,backhand.minPercent,backhand.maxPercent,1,1));assertEquals(105,Native950OffensiveAbilities.hit(1000,1,1,1,.1,60,backhand.minPercent,backhand.maxPercent,1,1));
  assertEquals(520,Native950OffensiveAbilities.hit(1000,1,0,1,.1,60,520,570,1,1));assertEquals(570,Native950OffensiveAbilities.hit(1000,1,1,1,.1,60,520,570,1,1));
  assertEquals(148,Native950OffensiveAbilities.hit(1000,1,0,.34,.35,60,110,130,1,1));assertEquals(110,Native950OffensiveAbilities.hit(1000,1,0,.35,.35,60,110,130,1,1));
  assertEquals(Native950OffensiveAbilities.damage(1000,1,.5,1,60,100,100,1),Native950OffensiveAbilities.hit(1000,1,.5,1,.1,60,110,130,1,1));
 }
 @Test public void bleedHitsIgnorePotentialCriticalAndPrayerAndRoundDown(){
  Native950AbilityBook.Ability dismember=Native950AbilityBook.byName("Dismember");
  assertEquals(25,Native950OffensiveAbilities.bleedHit(1000,0,dismember));assertEquals(35,Native950OffensiveAbilities.bleedHit(1000,1,dismember));assertEquals(30,Native950OffensiveAbilities.bleedHit(1000,.5,dismember));
  assertEquals(2,Native950OffensiveAbilities.bleedHit(99,0,dismember));assertTrue(Native950OffensiveAbilities.bleedHit(1e7,1,dismember)>3000);assertEquals(8,dismember.effectHits);assertEquals(2,dismember.effectTicks);
 }
 @Test public void actionBarSlotArithmeticAndPackedVarpMatchTheClientLayout(){
  assertEquals((1<<17)|(9<<4),Native950ActionBar.packed(1,9));assertEquals((3<<17)|(1<<4),Native950ActionBar.packed(3,1));assertEquals(0,Native950ActionBar.packed(0,0));
  assertEquals(0,Native950ActionBar.slotOfUse(66));assertEquals(1,Native950ActionBar.slotOfUse(79));assertEquals(13,Native950ActionBar.slotOfUse(235));
  assertEquals(-1,Native950ActionBar.slotOfUse(65));assertEquals(-1,Native950ActionBar.slotOfUse(67));assertEquals(-1,Native950ActionBar.slotOfUse(248));assertEquals(-1,Native950ActionBar.slotOfUse(-1));
  assertEquals(0,Native950ActionBar.slotOfDrop(65));assertEquals(13,Native950ActionBar.slotOfDrop(234));assertEquals(-1,Native950ActionBar.slotOfDrop(66));
 }
 @Test public void actionBarLayoutRoundTripsAndRejectsUnknownRowsOrShapes(){
  int[] type=new int[Native950ActionBar.SLOTS],id=new int[Native950ActionBar.SLOTS];type[0]=1;id[0]=9;type[13]=3;id[13]=1;type[5]=1;id[5]=16;
  byte[] layout=Native950ActionBar.encode(type,id);assertEquals(2+3*Native950ActionBar.SLOTS+3,layout.length);
  int[][] back=Native950ActionBar.decode(layout);assertArrayEquals(type,back[0]);assertArrayEquals(id,back[1]);assertTrue(Native950ActionBar.validSaved(layout));
  byte[] corrupt=layout.clone();corrupt[2]=127;assertFalse(Native950ActionBar.validSaved(corrupt));
  corrupt=layout.clone();corrupt[4]=99;assertFalse(Native950ActionBar.validSaved(corrupt));
  corrupt=layout.clone();corrupt[0]=(byte)(Native950ActionBar.VERSION+1);assertFalse(Native950ActionBar.validSaved(corrupt));
  assertFalse(Native950ActionBar.validSaved(null));assertFalse(Native950ActionBar.validSaved(new byte[3]));assertFalse(Native950ActionBar.validSaved(java.util.Arrays.copyOf(layout,layout.length-1)));
  int[][] empty=Native950ActionBar.decode(Native950ActionBar.encode(new int[Native950ActionBar.SLOTS],new int[Native950ActionBar.SLOTS]));
  for(int slot=0;slot<Native950ActionBar.SLOTS;slot++){assertEquals(0,empty[0][slot]);assertEquals(0,empty[1][slot]);}
 }
 private static final class Encounter implements AutoCloseable {
  final io.netty.channel.embedded.EmbeddedChannel channel=new io.netty.channel.embedded.EmbeddedChannel();
  final java.util.Set<com.rs.game.player.Player> people=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<com.rs.game.player.Player,Boolean>());
  final java.util.Set<com.rs.game.npc.NPC> creatures=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<com.rs.game.npc.NPC,Boolean>());
  final com.rs.game.player.Player p=com.rs.game.player.Player.createNative950("provoke",new com.rs.game.WorldTile(3217,3258,0),channel);
  final com.rs.game.npc.NPC n=com.rs.game.npc.NPC.createNative950(12353,new com.rs.game.WorldTile(3218,3258,0),1);
  final Native950MeleeCombat combat;
  Encounter(){p.setIndex(1);p.setActive(true);n.setIndex(1);people.add(p);creatures.add(n);
   combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Access(){
    public void activate(com.rs.game.npc.NPC n){}public boolean player(com.rs.game.player.Player p){return people.contains(p);}public boolean npc(com.rs.game.npc.NPC n){return creatures.contains(n);}
    public boolean clear(com.rs.game.WorldTile t){return true;}public boolean reach(com.rs.game.Entity a,com.rs.game.Entity b){return a.getPlane()==b.getPlane();}
    public boolean approach(com.rs.game.player.Player p,com.rs.game.npc.NPC n){return true;}public boolean follow(com.rs.game.npc.NPC n,com.rs.game.WorldTile t){return true;}
    public Iterable<com.rs.game.player.Player> players(){return people;}
   },new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return max;}},q->new Native950MeleeCombat.Loadout(0,0,0,4,-1,-1));
   combat.attach(p);combat.register(n,profile());if(p.getCombatDefinitions().isAutoRetaliate())p.getCombatDefinitions().switchAutoRelatie();
  }
  static Native950NpcCombatProfile profile(){return new Native950NpcCombatProfile(12353,1,2,50,8,8,10,5,3,63,-1,-1,-1,2,12);}
  void step(){p.resetMasks();n.resetMasks();combat.beforeMovement();combat.afterMovement();}
  public void close(){combat.detach(p);combat.clear();channel.finishAndReleaseAll();}
 }
 // ---- Round 2: the style dimension, the new rows and the version-2 action bar layout ----
 @Test public void abilityDamageIsCappedByTheStyleTierNotOnlyTheLevel(){
  // Ranged caps on the ammunition tier and Magic on the spell tier (Ability damage).
  assertEquals(Native950OffensiveAbilities.baseDamage(99,20,0,false,0),Native950OffensiveAbilities.baseDamage(99,20,0,false,0,99),0);
  assertTrue(Native950OffensiveAbilities.baseDamage(99,20,0,false,0,1)<Native950OffensiveAbilities.baseDamage(99,20,0,false,0,20));
  assertEquals(Native950OffensiveAbilities.baseDamage(99,20,0,false,0,20),Native950OffensiveAbilities.baseDamage(99,20,0,false,0,40),0);
  assertEquals(Native950OffensiveAbilities.baseDamage(99,1,0,false,0,20),Native950OffensiveAbilities.baseDamage(99,1,0,false,0,1),0);
  // The two-handed and off-hand terms take the same cap.
  assertTrue(Native950OffensiveAbilities.baseDamage(99,20,0,true,0,1)<Native950OffensiveAbilities.baseDamage(99,20,0,true,0,20));
  assertTrue(Native950OffensiveAbilities.baseDamage(99,20,20,false,0,1)<Native950OffensiveAbilities.baseDamage(99,20,20,false,0,20));
 }
 @Test public void everyRegisteredRowResolvesItsOwnStyle(){
  for(Native950AbilityBook.Ability a:Native950AbilityBook.all()){
   int skill=a.book==Native950AbilityBook.RANGED?com.rs.game.player.Skills.RANGE
     :a.book==Native950AbilityBook.MAGIC?com.rs.game.player.Skills.MAGIC
     :a.book==Native950AbilityBook.NECROMANCY?28:a.book==Native950AbilityBook.DEFENCE?com.rs.game.player.Skills.DEFENCE:a.book==Native950AbilityBook.CONSTITUTION?com.rs.game.player.Skills.HITPOINTS:com.rs.game.player.Skills.ATTACK;
   if((a.book==1&&a.row==7)||(a.book==5&&a.row==3)||(a.book==6&&a.row==2))skill=com.rs.game.player.Skills.AGILITY;
   assertEquals(a.name,skill,a.skill());
   assertEquals(a.name,Native950AbilityBook.bookOfStyle(a.style()),a.book==Native950AbilityBook.DEFENCE||a.book==Native950AbilityBook.CONSTITUTION?Native950AbilityBook.MELEE:a.book);
   assertTrue(a.name,Native950AbilityBook.enumOf(a.book)>0);
   assertTrue(a.name,a.gain==0||a.kind==Native950AbilityBook.BASIC||a.kind==0);
   assertTrue(a.name,a.requirement()==(a.kind==Native950AbilityBook.THRESHOLD?500:a.kind==Native950AbilityBook.BASIC||a.kind==Native950AbilityBook.UTILITY?0:a.cost));
  }
  assertEquals(500,Native950AbilityBook.byName("reflect").requirement());
  assertEquals(150,Native950AbilityBook.byName("reflect").cost);
  assertTrue(Native950AbilityBook.all().size()>19);
  assertNull(Native950AbilityBook.byName("Fragmentation Shot"));
  assertNull(Native950AbilityBook.byName("Wrack"));
  assertEquals(Native950AbilityBook.NECROMANCY,Native950AbilityBook.bookOfStyle(Native950CombatStyles.NECROMANCY));
 }
 @Test public void newRowWindowsAndDurationsMatchTheirWikiPages(){
  Native950AbilityBook.Ability piercing=Native950AbilityBook.byName("piercing shot");
  assertEquals(2,piercing.effectHits);assertEquals(.45,piercing.window(0),1e-9);assertEquals(.55,piercing.window(1),1e-9);
  Native950AbilityBook.Ability binding=Native950AbilityBook.byName("binding shot");
  assertEquals(2,binding.effectTicks);assertEquals(16,binding.effectTicks2);
  Native950AbilityBook.Ability ricochet=Native950AbilityBook.byName("ricochet");
  assertEquals(5,ricochet.radius);assertEquals(2,ricochet.effectHits);assertEquals(15,ricochet.min3);assertEquals(20,ricochet.max3);
  Native950AbilityBook.Ability impact=Native950AbilityBook.byName("impact");
  assertEquals(3,impact.effectTicks);assertEquals(3,impact.effectTicks2);
  Native950AbilityBook.Ability combust=Native950AbilityBook.byName("combust");
  assertEquals(10,combust.effectHits);assertEquals(3,combust.effectTicks);
  assertEquals(27,Native950OffensiveAbilities.bleedHit(1000,0,combust));
  assertEquals(33,Native950OffensiveAbilities.bleedHit(1000,1,combust));
  Native950AbilityBook.Ability breath=Native950AbilityBook.byName("dragon breath");
  assertEquals(3,breath.effectHits);assertEquals(1,breath.radius);
  // Dragon Breath's 1.25x against a combusting creature, as a plain multiplier on the window.
  assertEquals(Native950OffensiveAbilities.hit(1000,1,1,1,.1,99,110,130,1,1)*5/4,
    Native950OffensiveAbilities.hit(1000,1,1,1,.1,99,110,130,1.25,1));
 }
 @Test public void actionBarLayoutCarriesTheCombatModeAndRejectsBadValues(){
  int[] type=new int[14],id=new int[14];type[0]=5;id[0]=1;type[5]=6;id[5]=5;
  byte[] v2=Native950ActionBar.encode(type,id,Native950ActionBar.MODE_CLASSIC,7,
    Native950ActionBar.KIND_BASIC|Native950ActionBar.KIND_ULTIMATE);
  assertEquals(47,v2.length);
  int[][] back=Native950ActionBar.decode(v2);
  assertNotNull(back);assertEquals(5,back[0][0]);assertEquals(1,back[1][0]);assertEquals(6,back[0][5]);assertEquals(5,back[1][5]);
  assertEquals(Native950ActionBar.MODE_CLASSIC,back[2][0]);assertEquals(7,back[2][1]);assertEquals(5,back[2][2]);
  byte[] v1=new byte[44];System.arraycopy(v2,0,v1,0,44);v1[0]=Native950ActionBar.LEGACY_VERSION;
  int[][] legacy=Native950ActionBar.decode(v1);
  assertNotNull(legacy);assertEquals(Native950ActionBar.MODE_FULL_MANUAL,legacy[2][0]);
  assertEquals(Native950ActionBar.SLOTS,legacy[2][1]);assertEquals(Native950ActionBar.KINDS_DEFAULT,legacy[2][2]);
  assertNull(Native950ActionBar.decode(null));
  assertNull(Native950ActionBar.decode(new byte[46]));
  byte[] shortV1=new byte[44];System.arraycopy(v2,0,shortV1,0,44);
  assertNull("version 2 must not decode at the version 1 length",Native950ActionBar.decode(shortV1));
  for(int[] bad:new int[][]{{44,3},{45,0},{45,15},{46,16}}){
   byte[] broken=v2.clone();broken[bad[0]]=(byte)bad[1];
   assertFalse("offset "+bad[0],Native950ActionBar.validSaved(broken));
  }
  byte[] unknownRow=v2.clone();unknownRow[3]=0;unknownRow[4]=99;
  assertFalse(Native950ActionBar.validSaved(unknownRow));
 }
 @Test public void cooldownOverlayArithmeticIsTheHostComponentAndAClearSentinel(){
  for(int slot=0;slot<Native950ActionBar.SLOTS;slot++)
   assertEquals(Native950ActionBar.FIRST_OVERLAY+Native950ActionBar.STRIDE*slot,Native950ActionBar.overlayComponent(slot));
  assertEquals(-1,Native950ActionBar.COOLDOWN_CLEAR);assertEquals(2,Native950ActionBar.COOLDOWN_SIZE);
  assertEquals(9524,Native950ActionBar.COOLDOWN_SCRIPT);
 }
 // ---- Round 3: the channel contract, the self buff and the buff-bar entries ----
 @Test public void channelRowsCarryTheCacheHitTableAndNothingElseDoes(){
  for(Native950AbilityBook.Ability a:Native950AbilityBook.all()){
   if(a.channelled()){
    assertTrue(a.name,a.channelInterval>0&&a.channelHits>1);
    assertEquals(a.name,a.channelInterval*(a.channelHits-1),a.channelTicks());
    assertEquals(a.name,Native950AbilityBook.ENHANCED,a.kind);
    assertTrue(a.name+" retains its historical cache identity",a.buff!=0);
    assertFalse(a.name+" uses the current Channel Bar, without its removed self buff",Native950BuffBar.driven(a.buff));
   } else {
    assertEquals(a.name,0,a.channelInterval);assertEquals(a.name,0,a.channelHits);assertEquals(a.name,0,a.channelTicks());
   }
  }
  Native950AbilityBook.Ability flurry=Native950AbilityBook.byName("flurry"),assault=Native950AbilityBook.byName("assault");
  assertEquals(1,flurry.channelInterval);assertEquals(8,flurry.channelHits);assertEquals(7,flurry.channelTicks());
  assertEquals(2,assault.channelInterval);assertEquals(4,assault.channelHits);assertEquals(6,assault.channelTicks());
  assertEquals(7,flurry.areaExtra);assertEquals(0,assault.areaExtra);
  assertTrue(flurry.dualWield);assertFalse(assault.dualWield);
  assertEquals(.60,flurry.window(0),1e-9);assertEquals(.70,flurry.window(1),1e-9);
  assertEquals(1.30,assault.window(0),1e-9);assertEquals(1.50,assault.window(1),1e-9);
 }
 @Test public void bloodlustEmpowermentHasTwoShapesAndOnlyOnePerRow(){
  Native950AbilityBook.Ability flurry=Native950AbilityBook.byName("flurry"),assault=Native950AbilityBook.byName("assault");
  assertEquals(4,flurry.stackCost);assertEquals(4,assault.stackCost);
  assertEquals(65,flurry.missingLifeBonus);assertEquals(0,assault.missingLifeBonus);
  assertEquals(0,flurry.min2);assertEquals(170,assault.min2);assertEquals(190,assault.max2);
  assertEquals(1.0,Native950OffensiveAbilities.empoweredMultiplier(flurry,100,100),1e-9);
  assertEquals(1.01,Native950OffensiveAbilities.empoweredMultiplier(flurry,99,100),1e-9);
  assertEquals(1.5,Native950OffensiveAbilities.empoweredMultiplier(flurry,50,100),1e-9);
  assertEquals(1.65,Native950OffensiveAbilities.empoweredMultiplier(flurry,35,100),1e-9);
  assertEquals("the bonus is capped at 65%",1.65,Native950OffensiveAbilities.empoweredMultiplier(flurry,0,100),1e-9);
  assertEquals(1.0,Native950OffensiveAbilities.empoweredMultiplier(flurry,50,0),1e-9);
  assertEquals("a flat-window row never scales on missing life",1.0,
    Native950OffensiveAbilities.empoweredMultiplier(assault,0,100),1e-9);
 }
 @Test public void berserkIsASelfBuffWithTheCacheDurationAndTheWikiMultipliers(){
  Native950AbilityBook.Ability berserk=Native950AbilityBook.byName("berserk");
  assertTrue(berserk.targetless);assertFalse(berserk.offensive());assertFalse(berserk.channelled());
  assertEquals(Native950AbilityBook.Effect.SELF_BUFF,berserk.effect);
  assertEquals(33,berserk.effectTicks);assertEquals(1000,berserk.cost);assertEquals(100,berserk.cooldown);
  assertEquals(0,berserk.gain);assertEquals(0,berserk.animationEnum);assertEquals(4,berserk.bloodlust);
  assertEquals(Native950BuffBar.BERSERK,berserk.buff);
  assertEquals(175,Native950OffensiveAbilities.BERSERK_NUMERATOR);
  assertEquals(100,Native950OffensiveAbilities.BERSERK_DENOMINATOR);
  assertEquals(15,Native950OffensiveAbilities.BERSERK_OVERPOWER_COOLDOWN);
  assertEquals(4,Native950OffensiveAbilities.BLOODLUST_STACKS);
 }
 @Test public void buffBarRoutesAndSidesAreDeclaredForEveryDrivenEntry(){
  int[] driven={Native950BuffBar.BLOODLUST,Native950BuffBar.BERSERK,Native950BuffBar.ANTICIPATION};
  for(int struct:driven){
   assertTrue(String.valueOf(struct),Native950BuffBar.driven(struct));
   assertEquals(String.valueOf(struct),Native950BuffBar.SIDE_BUFF,Native950BuffBar.side(struct));
   assertTrue(String.valueOf(struct),Native950BuffBar.route(struct)>=Native950BuffBar.ROUTE_NONE);
  }
  assertEquals(Native950BuffBar.ROUTE_NONE,Native950BuffBar.route(Native950BuffBar.BLOODLUST));
  assertEquals(Native950BuffBar.ROUTE_DURATION,Native950BuffBar.route(Native950BuffBar.BERSERK));
  assertEquals(Native950BuffBar.ROUTE_START_THEN_DERIVE,Native950BuffBar.route(Native950BuffBar.ANTICIPATION));
  assertFalse(Native950BuffBar.driven(Native950BuffBar.FLURRY));
  assertFalse(Native950BuffBar.driven(Native950BuffBar.ASSAULT));
  // Dismember, Combust and Fury are refused rather than published; see the round-3 report.
  for(int struct:new int[]{44244,14729,14701,49531,52795}){
   assertFalse(String.valueOf(struct),Native950BuffBar.driven(struct));
   assertEquals(String.valueOf(struct),-1,Native950BuffBar.side(struct));
   assertEquals(String.valueOf(struct),-1,Native950BuffBar.route(struct));
  }
  assertEquals(50,Native950BuffBar.ENTRIES);
  assertEquals(284,Native950BuffBar.BUFF_INTERFACE);assertEquals(291,Native950BuffBar.DEBUFF_INTERFACE);
  assertEquals(616,Native950BuffBar.BUFF_ATTACH);assertEquals(612,Native950BuffBar.DEBUFF_ATTACH); // OpenRS2 2721 (2691: 617/613)
  assertEquals(30,Native950BuffBar.CYCLES_PER_TICK);
 }
 private static int damage(double roll,double crit,int hp,int max){return Native950OffensiveAbilities.damage(1000,1,roll,crit,90,hp,max,1);}
}

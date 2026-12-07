package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Real native HP/death owner, tick deadlines, landing-time protection and cancellation. */
public class Native950BossDamageTest {
    EmbeddedChannel channel;Player p;NPC npc;Native950MeleeCombat core;Native950BossFight fight;long saved;
    final Set<Player> players=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    final Set<NPC> npcs=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
    @Before public void setup(){
        saved=World.currentTime;World.currentTime=100;
        channel=new EmbeddedChannel();p=Player.createNative950("boss-damage-test",new WorldTile(3217,3258,0),channel);p.setActive(true);p.setIndex(1);p.setHitpoints(1000);players.add(p);
        npc=NPC.createNative950(12353,new WorldTile(3218,3258,0),1);npc.setIndex(1);npcs.add(npc);
        Native950MeleeCombat.Access access=new Native950MeleeCombat.Access(){
            public void activate(NPC n){} public boolean player(Player p){return players.contains(p);} public boolean npc(NPC n){return npcs.contains(n);}
            public boolean clear(WorldTile t){return true;}public boolean reach(Entity a,Entity b){return a.getPlane()==b.getPlane();}
            public boolean approach(Player p,NPC n){return true;}public boolean follow(NPC n,WorldTile t){return true;}public Iterable<Player> players(){return players;}
        };
        core=new Native950MeleeCombat(Thread.currentThread(),access,new Native950MeleeCombat.Rolls(){public double unit(){return 0;}public boolean accurate(long a,long d){return true;}public int damage(int max){return max;}},
            target->new Native950MeleeCombat.Loadout(0,0,0,4,-1,-1),new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        core.attach(p);Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,2,1000,8,8,0,5,3,10,-1,-1,-1,2,12);
        core.register(npc,profile);fight=core.attachEncounter(npc,profile,new Native950BossEncounter(){public boolean aggressive(Native950BossFight f){return false;}},null);
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0.0));
    }
    @After public void cleanup(){Native950BossStatus.clearAll(p);core.clear();Native950BossRandom.overrideForTests(null);World.currentTime=saved;channel.finishAndReleaseAll();}
    private Native950BossAttack hard(int lp){return Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("hard").hardness(Native950BossAttack.Hardness.HARD).range(lp,lp).build();}
    private void tick(){World.currentTime++;Native950BossDamage.tickPending(fight);Native950BossStatus.tick();}
    @Test public void lobbyOptInCannotReachPlayersWithoutAnOwningInstance(){
        Native950BossAttack a=Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("lobby bounce").hardness(Native950BossAttack.Hardness.HARD).range(1000,1000).allowLobby(true).build();
        assertFalse(hard(1000).allowLobby());assertTrue(a.allowLobby());p.setLocation(new WorldTile(3400,3400,0));
        assertFalse(fight.hit(p,a).applied());assertEquals(1000,p.getHitpoints());
    }
    @Test public void delayedHitHasExactDeadlineAndLandsOnlyOnce(){
        Native950BossFight.Pending h=fight.hitLater(p,hard(1000),2);assertEquals(102,h.dueTick());assertFalse(h.landed());tick();assertEquals(1000,p.getHitpoints());tick();assertEquals(900,p.getHitpoints());assertTrue(h.landed());tick();assertEquals(900,p.getHitpoints());
    }
    @Test public void cancelPreventsDamageAndLandingEffects(){
        final int[] calls={0};Native950BossAttack a=Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("cancel").hardness(Native950BossAttack.Hardness.HARD).range(1000,1000).onLand(l->calls[0]++).build();
        Native950BossFight.Pending h=fight.hitLater(p,a,1);h.cancel();tick();assertEquals(1000,p.getHitpoints());assertEquals(0,calls[0]);assertFalse(h.landed());
    }
    @Test public void teleportOutBeforeImpactCancels(){fight.hitLater(p,hard(1000),1);p.setLocation(new WorldTile(3300,3300,0));tick();assertEquals(1000,p.getHitpoints());}
    @Test public void sourceDeathPreventsItsPendingHit(){fight.hitLater(p,hard(1000),1);npc.setHitpoints(0);tick();assertEquals(1000,p.getHitpoints());}
    @Test public void floorTelegraphCanBeDodged(){fight.tileHit(Collections.singletonList(new WorldTile(p)),hard(1000),1);p.setLocation(new WorldTile(3216,3258,0));tick();assertEquals(1000,p.getHitpoints());}
    @Test public void landingPrayerRatherThanLaunchPrayerIsUsed()throws Exception{
        Native950BossAttack a=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("magic").range(1000,1000).accuracy(Native950BossAttack.Accuracy.ALWAYS).deflectable(false).prayer(1).build();
        fight.hitLater(p,a,2);tick();prayer(0,11);tick();assertEquals(1000,p.getHitpoints());
        fight.hitLater(p,a,1);p.getPrayer().closeAllPrayers();tick();assertTrue(p.getHitpoints()<1000);
    }
    @Test public void splitUsesOneRollAndPreservesOnLandEffects(){
        final int[] effects={0};Native950BossAttack a=Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("split").hardness(Native950BossAttack.Hardness.HARD).range(1000,1000).onLand(l->effects[0]++).build();
        // Duplicated recipients never take or split the hit twice.
        List<Native950BossFight.Result> out=fight.splitHit(Arrays.asList(p,p),a);assertEquals(1,out.size());assertEquals(900,p.getHitpoints());assertEquals(1,effects[0]);
    }
    @Test public void dotStopsAtHitLimitAndCancelStopsFutureTicks(){
        Native950BossDot spec=Native950BossDot.builder("bleed").interval(2).maxHits(2).type(Native950BossAttack.Type.TYPELESS,Native950BossAttack.Hardness.HARD).lifePoints((l,r)->100).build();
        Native950BossFight.Dot d=fight.dot(p,spec);tick();assertEquals(1000,p.getHitpoints());tick();assertEquals(990,p.getHitpoints());tick();tick();assertEquals(980,p.getHitpoints());assertEquals(2,d.hitsLanded());assertFalse(d.active());
        Native950BossFight.Dot cancelled=fight.dot(p,spec);cancelled.cancel();tick();tick();assertEquals(980,p.getHitpoints());
    }
    @Test public void stunExpiresAtTickBoundaryAndBindStillAllowsEating(){
        Native950BossStatus.stun(p,2);assertNotNull(Native950BossStatus.walkRefusal(p));assertNotNull(Native950BossStatus.eatRefusal(p));tick();assertNotNull(Native950BossStatus.eatRefusal(p));tick();assertNull(Native950BossStatus.eatRefusal(p));
        Native950BossStatus.bind(p,2);assertNotNull(Native950BossStatus.walkRefusal(p));assertNull(Native950BossStatus.eatRefusal(p));
        Native950BossHooks.worldTick();assertNotNull("world ticks must preserve an unexpired bind",Native950BossStatus.walkRefusal(p));
    }
    @Test public void effectsStackWithABoundAndExpireOnce(){
        final int[] expiries={0};Native950BossStatus.Spec spec=new Native950BossStatus.Spec().maxStacks(3).onExpire(who->expiries[0]++);
        Native950BossStatus.Effect e=Native950BossStatus.apply(p,"stack",2,2,spec);e.add(4);assertEquals(3,e.stacks());tick();assertEquals(3,e.stacks());tick();assertEquals(0,e.stacks());assertEquals(1,expiries[0]);tick();assertEquals(1,expiries[0]);
    }
    @Test public void deflectUsesDocumentedChanceAndIncomingDamage()throws Exception{
        prayer(1,13);assertEquals(10,Native950CombatPrayer.reflected(p,0,100,0.66));assertEquals(0,Native950CombatPrayer.reflected(p,0,100,0.67));
    }
    @Test public void resourceDrainsAreBounded(){Native950Abilities.attach(p);Native950Abilities.setAdrenaline(p,500);Native950BossPlayer.drainAdrenaline(p,700);assertEquals(0,Native950Abilities.adrenaline(p));Native950BossPlayer.addAdrenaline(p,2000);assertEquals(1000,Native950Abilities.adrenaline(p));}
    @Test public void repeatedPoisonPreservesTheCadence(){
        Native950BossFight.Dot dot=fight.poison(p,100,4,Native950BossDot.Decay.LINEAR);
        tick();fight.poison(p,100,4,Native950BossDot.Decay.LINEAR);tick();fight.poison(p,100,4,Native950BossDot.Decay.LINEAR);tick();tick();
        assertEquals(1,dot.hitsLanded());assertEquals(990,p.getHitpoints());
        fight.poison(p,150,4,Native950BossDot.Decay.LINEAR);tick();tick();tick();tick();assertEquals(2,dot.hitsLanded());assertEquals(975,p.getHitpoints());
    }
    @Test public void explicitlyPersistentMissileSurvivesSourceDeathOnly(){
        Native950BossAttack missile=Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("lingering").hardness(Native950BossAttack.Hardness.HARD).range(100,100).landsAfterDeath(true).build();
        Native950BossFight.Pending keep=fight.hitLater(p,missile,1),cancel=fight.hitLater(p,hard(200),1);
        npc.setHitpoints(0);Native950BossDamage.cancelOnSourceDeath(fight);tick();assertTrue(keep.landed());assertFalse(cancel.landed());assertEquals(990,p.getHitpoints());
    }
    @Test public void timeStopBlocksAllActionClassesDespiteStunImmunityAndExpires(){
        p.setStunImmune(true);Native950BossStatus.freeze(p,2);
        assertTrue(Native950BossStatus.timeStopped(p));assertNotNull(Native950BossStatus.walkRefusal(p));
        assertNotNull(Native950BossStatus.eatRefusal(p));assertNotNull(Native950BossStatus.attackRefusal(p));
        assertNotNull(Native950BossStatus.teleportRefusal(p));assertNotNull(Native950BossStatus.actionBarRefusal(p));
        tick();assertTrue(Native950BossStatus.timeStopped(p));tick();assertFalse(Native950BossStatus.timeStopped(p));
        assertNull(Native950BossStatus.eatRefusal(p));
    }
    @Test public void endingTimeStopPreservesAnIndependentBind(){
        Native950BossStatus.bind(p,5);Native950BossStatus.freeze(p,3);Native950BossStatus.endFreeze(p);
        assertFalse(Native950BossStatus.timeStopped(p));assertNotNull(Native950BossStatus.walkRefusal(p));assertNull(Native950BossStatus.attackRefusal(p));
    }
    @Test public void armourBreakChangesAccuracyWithoutDrainingDefenceAndExpires(){
        p.getSkills().set(Skills.DEFENCE,99);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.99));
        Native950BossAttack hit=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("armour reduction").accuracyValue(1).range(100,100).build();
        assertTrue(fight.hit(p,hit).missed());
        Native950BossStatus.apply(p,"armour-break",100,2,new Native950BossStatus.Spec().maxStacks(100).armourReduction(.01));
        assertFalse(fight.hit(p,hit).missed());assertEquals(99,p.getSkills().getLevel(Skills.DEFENCE));
        tick();tick();assertTrue(fight.hit(p,hit).missed());assertEquals(1,Native950BossStatus.armourFactor(p),0);
    }
    @Test public void necromancyAffinityIsNeutralForEveryArmourClass() {
        for(double[] armour:new double[][]{{100,0,0,0},{0,100,0,0},{0,0,100,0},{0,0,0,100},{123,456,78,91},{0,0,0,0}})
            assertEquals(60,Native950CombatUnits.playerAffinity(armour,3),0);
    }
    @Test public void necromancyUsesItsOwnProtectionPrayerAndNativeHitsplat()throws Exception {
        Native950BossAttack hit=Native950BossAttack.of(Native950BossAttack.Type.NECROMANCY).name("Necrolord bolt").range(100,100).accuracy(Native950BossAttack.Accuracy.ALWAYS).prayer(1).build();
        prayer(0,11);Native950BossFight.Result wrong=fight.hit(p,hit);assertTrue(wrong.lifePoints()>0);
        assertEquals(Native950BossHitDisplay.Kind.NECROMANCY,Native950BossHitDisplay.kind(p.getNextHits().get(p.getNextHits().size()-1)));
        p.getPrayer().closeAllPrayers();prayer(0,Prayer.PROTECT_FROM_NECROMANCY);assertEquals(0,fight.hit(p,hit).lifePoints());
        p.getPrayer().closeAllPrayers();prayer(1,Prayer.DEFLECT_NECROMANCY);assertEquals(0,fight.hit(p,hit).lifePoints());
        assertEquals(Hit.HitLook.MAGIC_DAMAGE,Native950MeleeCombat.attackLook(3));
    }
    @Test public void necromancyProfileUsesTheFourthTypedColumns()throws Exception {
        java.util.Map<String,String> row=new java.util.HashMap<>(Native950BossDataTable.load("nomad","profiles.tsv").get(0));
        row.put("primaryStyle","3");row.put("maxNecro","500");row.put("accNecro","1486");row.put("affMelee","50");row.put("affRanged","50");row.put("affMagic","50");
        Native950BossProfiles.Row parsed=Native950BossProfiles.parse(row);
        java.lang.reflect.Method build=Native950BossProfiles.class.getDeclaredMethod("build",Native950BossProfiles.Row.class,Native950BossProfiles.Scale.class);build.setAccessible(true);
        Native950NpcCombatProfile profile=(Native950NpcCombatProfile)build.invoke(null,parsed,new Native950BossProfiles.Scale());
        assertEquals(3,profile.damageType);assertEquals(3,profile.attackStyle);assertEquals(500,profile.maxHitLifePoints());assertEquals(1486,Native950BossProfiles.accuracy(profile,3));
        assertEquals(50,Native950MeleeFormulas.affinity(profile.weaknessType,profile.combatClass,Native950MeleeFormulas.CLASS_NECROMANCY,-1,profile.affinities()));
        assertEquals(8879,Native950CombatUnits.accuracyParam(3));
    }
    @Test public void dodgePrecedesDefensivesAndDoesNotReflectOrApplyLandingEffects()throws Exception {
        Native950Abilities.attach(p);darkness();prayer(1,13);p.setHitpoints(800);
        java.lang.reflect.Method state=Native950DefensiveAbilities.class.getDeclaredMethod("state",Player.class);state.setAccessible(true);
        Object defence=state.invoke(null,p);java.lang.reflect.Field field=defence.getClass().getDeclaredField("until");field.setAccessible(true);
        ((long[])field.get(defence))[4]=Native950Abilities.clock(p)+10;
        final int[] landed={0};int npcBefore=npc.getHitpoints();
        Native950BossAttack hit=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("dodgeable hit").range(1000,1000).accuracyValue(10000).onLand(l->landed[0]++).build();
        Native950BossFight.Result result=fight.hit(p,hit);
        assertTrue(result.applied());assertTrue(result.missed());assertEquals(0,result.lifePoints());assertEquals(800,p.getHitpoints());
        assertTrue("dodge does not consume Resonance",Native950DefensiveAbilities.resonance(p));
        assertEquals(npcBefore,npc.getHitpoints());assertEquals(0,landed[0]);
        Hit display=p.getNextHits().get(p.getNextHits().size()-1);
        assertEquals(Native950BossHitDisplay.Kind.DODGED,Native950BossHitDisplay.kind(display));
    }
    @Test public void guaranteedAndUnavoidableMissFollowupsCannotBeDodged()throws Exception {
        darkness();Native950BossAttack guaranteed=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("guaranteed").range(1000,1000).accuracy(Native950BossAttack.Accuracy.ALWAYS).build();
        assertTrue(fight.hit(p,guaranteed).lifePoints()>0);
        Native950BossAttack fallback=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("half damage even when missed").range(500,500).accuracy(Native950BossAttack.Accuracy.ALWAYS).build();
        Native950BossAttack rolled=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("cannot dodge its unavoidable damage").range(1000,1000).accuracyValue(10000).onMiss(fallback).build();
        assertTrue(fight.hit(p,rolled).lifePoints()>0);
        assertNotEquals(Native950BossHitDisplay.Kind.DODGED,Native950BossHitDisplay.kind(p.getNextHits().get(p.getNextHits().size()-1)));
    }
    @Test public void dodgeDisplayWinsEvenWhenAccuracyWouldHaveMissed()throws Exception {
        darkness();p.getSkills().set(Skills.DEFENCE,99);
        Native950BossRandom random=Native950BossRandom.scripted(.99,0);Native950BossRandom.overrideForTests(()->random);
        Native950BossAttack hit=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("would miss").range(1000,1000).accuracyValue(1).build();
        assertTrue(fight.hit(p,hit).missed());assertEquals(1000,p.getHitpoints());
        assertEquals(Native950BossHitDisplay.Kind.DODGED,Native950BossHitDisplay.kind(p.getNextHits().get(p.getNextHits().size()-1)));
    }
    @Test public void enfeebleReducesBossDamageBeforeDefenceAndVulnerabilityPrecedesEncounterCaps(){
        Native950TargetModifiers.apply(npc,Native950TargetModifiers.HEX_DAMAGE,"enfeeble",Native950TargetModifiers.Stat.DAMAGE_DEALT,.9,60000);
        Native950BossAttack hit=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("enfeebled").range(1000,1000).accuracy(Native950BossAttack.Accuracy.ALWAYS).build();
        assertEquals(890,fight.hit(p,hit).lifePoints());
        Native950TargetModifiers.apply(npc,Native950TargetModifiers.HEX_VULNERABILITY,"vulnerability",Native950TargetModifiers.Stat.DAMAGE_TAKEN,1.1,60000);
        assertEquals(110,core.damage(p,npc,100));
        fight.setDefences(Native950BossDefences.builder().hardCap(500).build());assertEquals(50,core.damage(p,npc,100));
        Native950BossCombat.detach(npc);assertEquals(1,Native950TargetModifiers.factor(npc,Native950TargetModifiers.Stat.DAMAGE_TAKEN),0);
    }
    private void darkness()throws Exception {
        java.lang.reflect.Method method=Native950NecromancyAbilityExpansion.class.getDeclaredMethod("state",Player.class);method.setAccessible(true);
        Object state=method.invoke(null,p);java.lang.reflect.Field until=state.getClass().getDeclaredField("darknessUntil");until.setAccessible(true);
        until.setLong(state,Native950Abilities.clock(p)+100);
    }
    private void prayer(int book,int index)throws Exception{Prayer q=p.getPrayer();java.lang.reflect.Field on=q.getClass().getDeclaredField("onPrayers");on.setAccessible(true);boolean[][] flags={new boolean[30],new boolean[45]};flags[book][index]=true;on.set(q,flags);java.lang.reflect.Field count=q.getClass().getDeclaredField("onPrayersCount");count.setAccessible(true);count.setInt(q,1);java.lang.reflect.Field curses=q.getClass().getDeclaredField("ancientcurses");curses.setAccessible(true);curses.setBoolean(q,book==1);q.setPrayerpoints(990);q.refreshStaticPrayerBuffs();}
}

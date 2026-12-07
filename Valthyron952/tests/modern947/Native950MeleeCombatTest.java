package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Deterministic world-phase combat tests; real Player/NPC HP and queued masks, no sleeps/sockets.
 * Incoming typed hits include base Defence 1 (0.1%); Rolls.round=1 pins the engine-unit floor. */
public class Native950MeleeCombatTest {
    private EmbeddedChannel channel;
    private Player player;
    private NPC npc;
    private FakeAccess access;
    private FixedRolls rolls;
    private Native950MeleeCombat combat;
    private final RewardRecorder rewards = new RewardRecorder();
    private boolean supported=true;
    @Before public void setup(){
        channel=new EmbeddedChannel();player=Player.createNative950("melee-test",new WorldTile(3217,3258,0),channel);
        player.setIndex(1);player.setActive(true);npc=NPC.createNative950(12353,new WorldTile(3218,3258,0),1);npc.setIndex(1);
        access=new FakeAccess();access.players.add(player);access.npcs.add(npc);rolls=new FixedRolls();
        combat=new Native950MeleeCombat(Thread.currentThread(),access,rolls,p->{
            if(!supported)throw new IllegalArgumentException("Unsupported equipment");
            return new Native950MeleeCombat.Loadout(0,0,0,4,-1,-1);
        }, rewards);
        combat.attach(player);combat.register(npc,profile(50,10,3));
    }
    @After public void cleanup(){combat.clear();channel.finishAndReleaseAll();}
    @Test public void repeatedClicksRespectBothCadencesAndExchangeRealDamage(){
        assertNull(combat.attack(player,npc));step();
        assertEquals(40,npc.getHitpoints());assertEquals(91,player.getHitpoints());
        assertEquals(1,npc.getNextHits().size());assertEquals(10,npc.getNextHits().get(0).getDamage());
        for(int i=0;i<3;i++){assertNull(combat.attack(player,npc));step();}
        assertEquals(40,npc.getHitpoints());assertEquals(91,player.getHitpoints());
        step();assertEquals(30,npc.getHitpoints());assertEquals(91,player.getHitpoints());
        step();assertEquals(30,npc.getHitpoints());assertEquals(82,player.getHitpoints());
    }
    @Test public void missesKeepHpAndStillPublishAZeroHit(){
        rolls.accurate=false;combat.attack(player,npc);step();
        assertEquals(50,npc.getHitpoints());assertEquals(100,player.getHitpoints());
        assertEquals(0,npc.getNextHits().get(0).getDamage());assertFalse(npc.getNextHitBars().isEmpty());
    }
    @Test public void wallsAndApproachPreventHitsUntilPostMovementReach(){
        access.reachable=false;combat.attack(player,npc);step();
        assertEquals(1,access.approaches);assertEquals(50,npc.getHitpoints());assertEquals(100,player.getHitpoints());
        access.reachable=true;step();assertEquals(40,npc.getHitpoints());
    }
    @Test public void failedApproachCancelsWithoutSwing(){
        access.reachable=false;access.routePossible=false;combat.attack(player,npc);step();
        assertEquals(50,npc.getHitpoints());assertFalse(npc.isNative950CombatEngaged());
        access.reachable=true;step();assertEquals(50,npc.getHitpoints());
    }
    @Test public void cancellationAndRetargetingCannotBypassPlayerCooldown(){
        combat.attack(player,npc);step();combat.stop(player);assertFalse(npc.isNative950CombatEngaged());
        assertNull(combat.attack(player,npc));step();assertEquals(40,npc.getHitpoints());
        combat.stop(player);for(int i=0;i<3;i++)step();assertEquals(40,npc.getHitpoints());
    }
    @Test public void lethalHitIsCappedAndCorpseStaysVisibleBeforeRespawn(){
        npc.setHitpoints(5);combat.attack(player,npc);step();
        assertEquals(0,npc.getHitpoints());assertEquals(5,npc.getNextHits().get(0).getDamage());
        assertTrue(npc.isNative950DeathVisible());assertEquals(100,player.getHitpoints());
        assertNull("real lethal swing retires the dead attacker reference",player.getAttackedBy());
        assertNotNull(combat.attack(player,npc));
        step();step();assertTrue(npc.isNative950DeathVisible());
        step();assertFalse(npc.isNative950DeathVisible());assertTrue(npc.isDead());
        step();step();step();assertEquals(50,npc.getHitpoints());assertFalse(npc.isNative950CombatEngaged());
        assertNotNull(npc.getNextWorldTile());assertEquals(3218,npc.getNextWorldTile().getX());
    }
    @Test public void ordinaryDeathClearsOnlyItsAttackerReferenceAndKeepsCooldowns(){
        combat.attack(player,npc);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);
        npc.setHitpoints(0);combat.npcDied(combat.fighters.get(npc),player);
        assertNull(player.getAttackedBy());assertNull(combat.engagedTarget(player));
        assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
    }
    @Test public void ordinaryDeathNeverClearsAnotherCreaturesAttackerReference(){
        NPC newer=NPC.createNative950(12353,new WorldTile(3217,3259,0),1);newer.setIndex(2);
        combat.attack(player,npc);player.setAttackedBy(newer);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);
        npc.setHitpoints(0);combat.npcDied(combat.fighters.get(npc),player);
        assertSame(newer,player.getAttackedBy());assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
    }
    @Test public void secondaryDeathClearsItsVictimsAndContributorsWithoutRetiringPrimary(){
        NPC secondary=NPC.createNative950(12353,new WorldTile(3218,3259,0),1);secondary.setIndex(2);
        access.npcs.add(secondary);combat.register(secondary,profile(50,10,3));combat.attack(player,npc);
        Native950MeleeCombat.Fighter f=combat.fighters.get(secondary);f.target=player;f.retaliating=true;
        player.setAttackedBy(secondary);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);
        EmbeddedChannel otherChannel=new EmbeddedChannel();
        try{Player other=Player.createNative950("splash-contributor",new WorldTile(3219,3259,0),otherChannel);other.setActive(true);other.setIndex(2);
            access.players.add(other);combat.attach(other);other.setAttackedBy(secondary);other.setAttackedByDelay(345678L);other.setAttackingDelay(456789L);
            f.credit(other,Native950CombatStyles.MELEE,1);secondary.setHitpoints(0);combat.npcDied(f,null);
            assertNull(player.getAttackedBy());assertNull(other.getAttackedBy());assertSame(npc,combat.engagedTarget(player));
            assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
            assertEquals(345678L,other.getAttackedByDelay());assertEquals(456789L,other.getAttackingDelay());combat.detach(other);
        }finally{otherChannel.finishAndReleaseAll();}
    }
    @Test public void cancelBeforeFirstSwingReleasesOnlyTheCancelledAttackerReference(){
        access.reachable=false;combat.attack(player,npc);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);
        combat.cancelAttack(player);assertNull(player.getAttackedBy());assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
        NPC newer=NPC.createNative950(12353,new WorldTile(3217,3259,0),1);newer.setIndex(2);
        combat.attack(player,npc);player.setAttackedBy(newer);combat.cancelAttack(player);assertSame(newer,player.getAttackedBy());
    }
    @Test public void secondaryLeashRetirementReleasesOnlyItsOwnAttackerReference(){
        NPC secondary=NPC.createNative950(12353,new WorldTile(3218,3259,0),1);secondary.setIndex(2);
        access.npcs.add(secondary);combat.register(secondary,profile(50,10,3));combat.attack(player,npc);
        Native950MeleeCombat.Fighter f=combat.fighters.get(secondary);f.target=player;f.retaliating=true;secondary.setLocation(3238,3259,0);
        player.setAttackedBy(secondary);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);combat.beforeMovement();
        assertNull(player.getAttackedBy());assertSame(npc,combat.engagedTarget(player));assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
        f.returning=false;f.target=player;f.retaliating=true;player.setAttackedBy(npc);combat.beforeMovement();assertSame(npc,player.getAttackedBy());
    }
    @Test public void blockedRespawnStaysDeadUntilOriginalTileBecomesClear(){
        npc.setHitpoints(1);combat.attack(player,npc);step();access.clear=false;
        for(int i=0;i<9;i++)step();assertTrue(npc.isDead());assertFalse(npc.isNative950DeathVisible());
        access.clear=true;step();assertEquals(50,npc.getHitpoints());
    }
    @Test public void playerDeathStopsCombatAndRecoversWithoutChangingInventory(){
        player.setHitpoints(5);combat.attack(player,npc);step();
        assertTrue(player.isDead());assertTrue(player.isLocked());assertFalse(npc.isNative950CombatEngaged());
        for(int i=0;i<6;i++)step();assertEquals(player.getMaxHitpoints(),player.getHitpoints());assertFalse(player.isLocked());
        assertEquals(3221,player.getNextWorldTile().getX());assertEquals(3219,player.getNextWorldTile().getY()); // r6 vitals D7: wiki Spawning 3221,3219
        assertEquals(0,player.getInventory().getItems().getUsedSlots());
    }
    @Test public void disconnectAndReusedNpcIdentityReleaseOwnership(){
        combat.attack(player,npc);access.npcs.remove(npc);step();assertFalse(npc.isNative950CombatEngaged());
        assertFalse(combat.supports(npc));combat.detach(player);assertNull(player.getNative950Combat());
        assertNotNull(combat.attack(player,npc));
    }
    @Test public void lockedTeleportingOrUnsupportedPlayerNeverDealsDamage(){
        player.lock(1);assertNotNull(combat.attack(player,npc));player.unlock();
        supported=false;assertNotNull(combat.attack(player,npc));supported=true;
        combat.attack(player,npc);player.setNextWorldTile(new WorldTile(3220,3258,0));step();
        assertEquals(50,npc.getHitpoints());assertFalse(npc.isNative950CombatEngaged());
    }
    @Test public void secondPlayerCannotStealAnActiveSingleCombatCreature(){
        EmbeddedChannel otherChannel=new EmbeddedChannel();
        try{Player other=Player.createNative950("other",new WorldTile(3218,3257,0),otherChannel);other.setActive(true);other.setIndex(2);access.players.add(other);combat.attach(other);
            assertNull(combat.attack(player,npc));assertNotNull(combat.attack(other,npc));combat.stop(player);assertNull(combat.attack(other,npc));combat.detach(other);
        }finally{otherChannel.finishAndReleaseAll();}
    }
    @Test public void equipmentChangesCancelBeforeNextSwing(){
        combat.attack(player,npc);step();supported=false;step();assertEquals(40,npc.getHitpoints());assertFalse(npc.isNative950CombatEngaged());
    }
    @Test public void clearedWorldCannotRespawnAnOrphanedCorpse(){
        npc.setHitpoints(1);combat.attack(player,npc);step();combat.clear();
        for(int i=0;i<10;i++)step();assertTrue(npc.isDead());assertFalse(combat.supports(npc));
    }
    @Test public void walkingCancelsOnlyThePlayerAttackWhileNpcKeepsFollowing() {
        combat.attack(player,npc);step();
        combat.cancelAttack(player);access.reachable=false;step();
        assertTrue(npc.isNative950CombatEngaged());
        assertSame(player,access.followTarget);
        assertEquals(1,access.follows);
        assertEquals("walking must not restart the player's approach",0,access.approaches);
        assertEquals("walking must not cause another player hit",40,npc.getHitpoints());
        assertEquals(1,rewards.hitCalls);
    }
    @Test public void aMissStillProvokesNpcPursuitButNeverAwardsExperience() {
        rolls.accurate=false;combat.attack(player,npc);step();
        combat.cancelAttack(player);access.reachable=false;step();
        assertSame(player,access.followTarget);
        assertTrue(npc.isNative950CombatEngaged());
        assertEquals(0,rewards.hitCalls);
        assertEquals(0,rewards.deathCalls);
    }
    @Test public void disabledAutoRetaliateDoesNotResumePlayerSwingsAfterWalking() {
        player.getCombatDefinitions().setAutoRetaliate(false);
        combat.attack(player,npc);step();combat.cancelAttack(player);
        for(int i=0;i<10;i++)step();
        assertEquals("NPC keeps retaliating",73,player.getHitpoints());
        assertEquals("player action stays cancelled",40,npc.getHitpoints());
        assertEquals(1,rewards.hitCalls);
    }
    @Test public void enabledAutoRetaliateResumesAfterNpcNextHitWhenPlayerIsIdle() {
        combat.attack(player,npc);step();combat.cancelAttack(player);
        for(int i=0;i<5;i++)step();
        assertEquals("NPC hit resumes the action without an immediate extra player hit",40,npc.getHitpoints());
        step();assertEquals(30,npc.getHitpoints());assertEquals(2,rewards.hitCalls);
    }
    @Test public void walkingAwayBeforeTheFirstSwingDoesNotProvokeTheNpc() {
        access.reachable=false;combat.attack(player,npc);combat.cancelAttack(player);step();
        assertFalse(npc.isNative950CombatEngaged());assertEquals(0,access.follows);
        assertEquals(0,rewards.hitCalls);
    }
    @Test public void leavingSpawnLeashReleasesPlayerAndReturnsNpcToItsOriginalHome() {
        combat.attack(player,npc);step();combat.cancelAttack(player);
        npc.setLocation(3221,3258,0);player.setLocation(3235,3258,0);step();
        assertNull(player.getAttackedBy());
        assertTrue("return journey keeps random walking suppressed",npc.isNative950CombatEngaged());
        player.setLocation(3217,3258,0);
        assertEquals("That creature is returning home.",combat.attack(player,npc));
        access.moveOnFollow=true;step();
        assertFalse("the return target is a tile, not the departed player",access.followTarget instanceof Player);
        assertEquals(3218,npc.getX());assertEquals(3258,npc.getY());
        step();assertFalse(npc.isNative950CombatEngaged());
        assertNull(combat.attack(player,npc));
    }
    @Test public void detachHardStopsBothCombatOwnersAndCannotKeepFollowingTheDisconnectedPlayer() {
        combat.attack(player,npc);step();combat.cancelAttack(player);combat.detach(player);
        access.reachable=false;for(int i=0;i<5;i++)step();
        assertNull(player.getNative950Combat());assertNull(npc.getAttackedBy());
        assertFalse(npc.isNative950CombatEngaged());assertEquals(0,access.follows);
        assertEquals(1,rewards.hitCalls);assertEquals(0,rewards.deathCalls);
    }
    @Test public void rewardHooksReceiveOnlyCappedDamageAndOneDeathPerLife() {
        npc.setHitpoints(5);combat.attack(player,npc);step();
        assertEquals(1,rewards.hitCalls);assertEquals(5,rewards.damage);
        assertEquals(1,rewards.deathCalls);assertSame(player,rewards.deathOwner);
        for(int i=0;i<10;i++)step();
        assertEquals(1,rewards.hitCalls);assertEquals(1,rewards.deathCalls);
        assertEquals("the original damage ledger is cleared at respawn",0,npc.getReceivedDamage().size());
    }
    @Test public void originalDamageLedgerChoosesDropOwnerInsteadOfAlwaysGivingLootToFinalHitter() {
        EmbeddedChannel otherChannel=new EmbeddedChannel();
        try {
            Player other=Player.createNative950("earlier-hitter",new WorldTile(3218,3257,0),otherChannel);
            other.setActive(true);other.setIndex(2);
            npc.addReceivedDamage(other,20);npc.setHitpoints(5);
            combat.attack(player,npc);step();
            assertSame(other,rewards.deathOwner);
            assertEquals("XP remains tied to the final hitter's actual five damage",5,rewards.damage);
        } finally {otherChannel.finishAndReleaseAll();}
    }
    @Test public void repeatedFailedPursuitReleasesTheTargetAfterTheBoundedRetryWindow() {
        combat.attack(player,npc);step();combat.cancelAttack(player);
        access.reachable=false;access.routePossible=false;
        for(int i=0;i<25;i++)step();
        assertTrue(npc.isNative950CombatEngaged());
        step();assertFalse(npc.isNative950CombatEngaged());
        assertNull(npc.getAttackedBy());assertEquals(26,access.follows);
        assertEquals(1,rewards.hitCalls);
    }
    @Test public void blockedReturnPathFallsBackToTheVerifiedClearHomeAfterBoundedRetries() {
        combat.attack(player,npc);step();npc.setLocation(3221,3258,0);combat.stop(player);
        access.routePossible=false;
        for(int i=0;i<26;i++)step();
        assertNotNull(npc.getNextWorldTile());
        assertEquals(3218,npc.getNextWorldTile().getX());
        assertEquals(3258,npc.getNextWorldTile().getY());
        assertFalse(npc.isNative950CombatEngaged());
    }
    @Test public void blockedHomeDoesNotTeleportNpcInsideSceneryDuringReturnRecovery() {
        combat.attack(player,npc);step();npc.setLocation(3221,3258,0);combat.stop(player);
        access.routePossible=false;access.clear=false;
        for(int i=0;i<30;i++)step();
        assertNull(npc.getNextWorldTile());assertTrue(npc.isNative950CombatEngaged());
        access.clear=true;step();
        assertNotNull(npc.getNextWorldTile());assertFalse(npc.isNative950CombatEngaged());
    }
    @Test public void authoredAggressionStartsTheFightWithoutAnyPlayerClick(){
        NPC aggressive=NPC.createNative950(12353,new WorldTile(3218,3258,0),1);aggressive.setIndex(2);
        access.npcs.add(aggressive);
        combat.register(aggressive,styleProfile(50,10,3,0,1,true));
        step();
        assertTrue("the creature opened the fight on its own",aggressive.isNative950CombatEngaged());
        assertEquals("and swung on the same tick",91,player.getHitpoints());
        NPC passive=NPC.createNative950(12353,new WorldTile(3220,3258,0),1);passive.setIndex(3);
        access.npcs.add(passive);combat.register(passive,profile(50,10,3));
        step();
        assertFalse("a passive creature of the same shape never self-engages",passive.isNative950CombatEngaged());
    }
    @Test public void aRangedCreatureIsAdmittedAndCanBeFoughtBack(){
        NPC archer=NPC.createNative950(12353,new WorldTile(3223,3258,0),1);archer.setIndex(4);
        access.npcs.add(archer);
        combat.register(archer,styleProfile(50,10,3,1,7,false));
        assertNull(combat.attack(player,archer));
        step();
        assertEquals(40,archer.getHitpoints());
    }
    @Test public void protectionHalvesDamageBeforePassiveDefenceAndPinnedFloor() throws Exception {
        prayer(0,13);combat.attack(player,npc);step();
        assertEquals(96,player.getHitpoints());
        assertEquals(4,player.getNextHits().get(0).getDamage());
        assertEquals(1,Native950Hits.from(player).size());
        assertEquals(0,Native950Hits.from(player).refusals());
    }

    @Test public void wrongProtectionDoesNotMitigateAndExhaustedPrayerDoesNothing() throws Exception {
        prayer(0,12);combat.attack(player,npc);step();assertEquals(91,player.getHitpoints());
        prayer(0,13);player.getPrayer().setPrayerpoints(0);
        for(int i=0;i<5;i++)step();assertEquals(82,player.getHitpoints());
    }

    @Test public void rangedNpcHitsAtDistanceWithoutFollowingAndRespectsProjectileCollision() throws Exception {
        combat.clear();npc=NPC.createNative950(12353,new WorldTile(3223,3258,0),1);npc.setIndex(2);
        access.npcs.add(npc);combat.register(npc,styleProfile(50,10,3,1,7,false));
        prayer(0,12);combat.attack(player,npc);step();combat.cancelAttack(player);access.reachable=false;
        assertEquals("launch does not deal damage",100,player.getHitpoints());
        for(int i=0;i<Native950CombatProjectiles.ticks(npc,player);i++)step();
        assertEquals(96,player.getHitpoints());access.follows=0;
        for(int i=0;i<5;i++)step();
        assertEquals(92,player.getHitpoints());assertEquals(0,access.follows);
        assertEquals(com.rs.game.Hit.HitLook.RANGE_DAMAGE,player.getNextHits().get(0).getLook());
        access.projectileClear=false;for(int i=0;i<5;i++)step();assertEquals(92,player.getHitpoints());
    }

    @Test public void magicNpcUsesMagicHitAndOnlyMagicProtection() throws Exception {
        combat.clear();npc=NPC.createNative950(12353,new WorldTile(3218,3258,0),1);npc.setIndex(2);
        access.npcs.add(npc);combat.register(npc,styleProfile(50,10,3,2,7,false));
        prayer(0,11);combat.attack(player,npc);step();assertEquals(100,player.getHitpoints());
        for(int i=0;i<Native950CombatProjectiles.ticks(npc,player);i++)step();assertEquals(96,player.getHitpoints());
        assertEquals(com.rs.game.Hit.HitLook.MAGIC_DAMAGE,player.getNextHits().get(0).getLook());
    }

    @Test public void lethalDeflectionUsesOneDeathCallbackAndVisibleHitWithoutExtraCombatXp() throws Exception {
        // TOP50 #5 corrected Deflect to the wiki's "Deflection curses": it returns 10% of the BLOCKED
        // half, not 10% of the whole hit, so a 10-damage blow now deflects 0. The creature is rebuilt
        // with a 20 max hit (register is a no-op for an already-registered fighter, so it is replaced
        // the way the ranged/magic tests do) and the deflect is lethal again, so this test keeps
        // proving what it is named for: one death callback, a visible deflected hit, no extra XP.
        combat.clear();npc=NPC.createNative950(12353,new WorldTile(3218,3258,0),1);npc.setIndex(2);
        access.npcs.add(npc);combat.register(npc,profile(50,20,3));
        prayer(1,13);rolls.unit=0.0;npc.setHitpoints(11);combat.attack(player,npc);step();
        assertTrue(npc.isDead());assertEquals(91,player.getHitpoints());
        assertEquals(1,rewards.deathCalls);assertEquals(1,rewards.hitCalls);assertEquals(10,rewards.damage);
        assertEquals(2,Native950Hits.from(npc).size());assertEquals(0,Native950Hits.from(npc).refusals());
        step();assertEquals(1,rewards.deathCalls);
    }

    @Test public void deathClearsActivePrayerBeforeRecovery() throws Exception {
        prayer(0,12);player.setHitpoints(5);combat.attack(player,npc);step();
        assertTrue(player.isDead());assertFalse(player.getPrayer().hasPrayersOn());
        for(int i=0;i<6;i++)step();
        assertFalse(player.isDead());assertFalse(player.getPrayer().hasPrayersOn());
    }

    private void prayer(int book,int index) throws Exception {
        com.rs.game.player.Prayer p=player.getPrayer();
        java.lang.reflect.Field on=p.getClass().getDeclaredField("onPrayers");on.setAccessible(true);
        boolean[][] flags={new boolean[22],new boolean[38]};flags[book][index]=true;on.set(p,flags);
        java.lang.reflect.Field count=p.getClass().getDeclaredField("onPrayersCount");count.setAccessible(true);count.setInt(p,1);
        java.lang.reflect.Field curses=p.getClass().getDeclaredField("ancientcurses");curses.setAccessible(true);curses.setBoolean(p,book==1);
        p.setPrayerpoints(990);p.refreshStaticPrayerBuffs();
    }

    /** Hurricane's "up to 9 additional targets": the primary plus at most {@code extra} neighbours, never one more. */
    @Test public void areaTargetsAreCappedAtThePrimaryPlusTheExtraLimit(){
        for(int i=0;i<12;i++){NPC other=NPC.createNative950(12353,new WorldTile(3218,3259,0),1);other.setIndex(10+i);access.npcs.add(other);combat.register(other,profile(50,10,3));}
        java.util.List<NPC> nine=combat.areaTargets(player,npc,9);
        assertSame(npc,nine.get(0));assertEquals(10,nine.size());
        assertEquals(2,combat.areaTargets(player,npc,1).size());assertEquals(1,combat.areaTargets(player,npc,0).size());
    }
    private static Native950NpcCombatProfile styleProfile(int hp,int maxHit,int respawn,int style,int reach,boolean aggressive){
        return new Native950NpcCombatProfile(12353,1,126,hp,8,8,maxHit,5,3,respawn,-1,-1,-1,2,12,
                "test",false,false,false,3,0,0,1,-1,new int[]{-1,-1,-1,-1},style,reach,aggressive);
    }
    private static final class RewardRecorder implements Native950MeleeCombat.Rewards {
        int hitCalls,deathCalls,damage;Player deathOwner;
        public void hit(Player player,NPC npc,int value){hitCalls++;damage+=value;}
        public void death(NPC npc,Player owner){deathCalls++;deathOwner=owner;}
    }
    private void step(){player.resetMasks();npc.resetMasks();combat.beforeMovement();combat.afterMovement();}
    private static Native950NpcCombatProfile profile(int hp,int maxHit,int respawn){return new Native950NpcCombatProfile(12353,1,2,hp,8,8,maxHit,5,3,respawn,-1,-1,-1,2,12);}
    private static final class FixedRolls implements Native950MeleeCombat.Rolls {boolean accurate=true;double unit=1.0;public double unit(){return unit;}public boolean accurate(long attack,long defence){return accurate;}public int damage(int maximum){return maximum;}}
    private static final class FakeAccess implements Native950MeleeCombat.Access {
        final Set<Player> players=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        final Set<NPC> npcs=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
        boolean clear=true,reachable=true,routePossible=true,moveOnFollow,projectileClear=true;int approaches,follows;WorldTile followTarget;
        public void activate(NPC npc){}
        public boolean player(Player p){return players.contains(p);}
        public boolean npc(NPC n){return npcs.contains(n);}
        public boolean clear(WorldTile tile){return clear;}
        public boolean reach(Entity a,Entity b){return reachable&&a.getPlane()==b.getPlane();}
        public boolean approach(Player p,NPC n){approaches++;return routePossible;}
        public boolean follow(NPC npc,WorldTile target){follows++;followTarget=target;if(moveOnFollow)npc.setLocation(target);return routePossible;}
        public boolean npcRangedReach(NPC from,Player to,int range){return projectileClear
                &&from.getPlane()==to.getPlane()&&Native950MeleeCombat.distanceToFootprint(to,from,from.getSize())<=range;}
        public Iterable<Player> players(){return players;}
    }
}

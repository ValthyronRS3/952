package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real combat damage/lifecycle with deterministic rolls; no cache, sleeps, sockets or saves. */
public class Native950NecromancyDamageContractTest {
    @Test public void flankingSoulStrikeLosesBothControlsAndSecondaryCannotReusePrimaryBonus(){try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);
        Native950OffensiveAbilities.Strike soul=new Native950OffensiveAbilities.Strike(a(6),351,-1,null,1000,1,2.6,0,120,null);soul.flankingMultiplier=2.6;
        Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,soul,351,f.combat,f.rolls);
        assertFalse(f.primary.isStunned());assertFalse(f.primary.isFrozen());
        assertEquals(9900,other.getHitpoints()); //100% average AoE rather than260%.
        assertFalse(other.isStunned());assertFalse(other.isFrozen());
    }}
    @Test public void subOnePercentPotentialCannotMarkThreadedOrSpecialHitsCritical(){try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);Native950NecromancyAbilityExpansion.self(f.player,a(105));Native950EclipsedSoul.takeCriticals();
        Native950OffensiveAbilities.Strike touch=new Native950OffensiveAbilities.Strike(a(2),0,-1,null,1000,.005,1,1,120,null);
        Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,touch,0,f.combat,f.rolls);
        assertEquals(10000,other.getHitpoints());assertEquals(1,other.getNextHits().size());assertFalse(other.getNextHits().get(0).isCriticalHit());assertEquals(0,Native950EclipsedSoul.takeCriticals());
        Native950OffensiveAbilities.Strike dagger=new Native950OffensiveAbilities.Strike(Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE,0,-1,null,1000,.005,1,1,99,null);
        Native950MeleeWeaponSpecials.afterStrike(f.player,f.primary,dagger,f.combat,f.rolls);assertEquals(10000,f.primary.getHitpoints());assertEquals(1,f.primary.getNextHits().size());assertFalse(f.primary.getNextHits().get(0).isCriticalHit());assertEquals(0,Native950EclipsedSoul.takeCriticals());
    }}
    @Test public void lifeTransferSnapshotsBaseHealthAndLandsOnceOnTheFollowingTick(){try(Encounter f=new Encounter()){
        constitution99(f.player);Native950NecromancyAbilityExpansion.self(f.player,a(102));
        assertEquals(990,f.player.getHitpoints());assertTrue(f.player.getNextHits().isEmpty());
        f.player.getSkills().set(com.rs.game.player.Skills.HITPOINTS,120);
        Native950NecromancyAbilityExpansion.tick(f.player,f.combat,f.rolls);assertEquals(990,f.player.getHitpoints());
        f.effects(1);assertEquals(495,f.player.getHitpoints());assertEquals(1,f.player.getNextHits().size());
        assertEquals(Native950BossHitDisplay.Kind.TYPELESS,Native950BossHitDisplay.kind(f.player.getNextHits().get(0)));
        Native950NecromancyAbilityExpansion.tick(f.player,f.combat,f.rolls);f.effects(1);assertEquals(495,f.player.getHitpoints());
    }}
    @Test public void lifeTransferUsesDeathWardOnceAndResetCancelsItsPendingHit(){try(Encounter f=new Encounter()){
        constitution99(f.player);f.player.setHitpoints(800);
        Native950ArchaeologyState.Relics relics=new Native950ArchaeologyState.Relics();relics.unlocked=1L<<5;relics.loadouts[0][0]=5;Native950ArchaeologyState.storeRelics(f.player,relics);
        Native950NecromancyAbilityExpansion.self(f.player,a(102));f.effects(1);assertEquals(330,f.player.getHitpoints());
        f.player.setHitpoints(990);Native950NecromancyAbilityExpansion.self(f.player,a(102));Native950NecromancyAbilityExpansion.reset(f.player);f.effects(1);assertEquals(990,f.player.getHitpoints());
    }}
    @Test public void lifeTransferOnlyBarricadeBlocksAndDoesNotConsumeResonanceOrReflect() throws Exception {
        for(boolean barricade:new boolean[]{false,true})try(Encounter f=new Encounter()){
            constitution99(f.player);Native950DefensiveAbilities.attach(f.player);
            java.lang.reflect.Method method=Native950DefensiveAbilities.class.getDeclaredMethod("state",Player.class);method.setAccessible(true);Object state=method.invoke(null,f.player);
            java.lang.reflect.Field field=state.getClass().getDeclaredField("until");field.setAccessible(true);long[] until=(long[])field.get(state);
            until[4]=until[5]=Native950Abilities.clock(f.player)+5;if(barricade)until[10]=until[4];
            Native950NecromancyAbilityExpansion.self(f.player,a(102));f.effects(1);
            assertEquals(barricade?990:495,f.player.getHitpoints());assertTrue(Native950DefensiveAbilities.resonance(f.player));assertEquals(4,Native950DefensiveAbilities.effectRemaining(f.player,5));
        }
    }
    @Test public void conjureDurationHitmarkCarriesRawSecondsWithoutMutatingHealth(){try(Encounter f=new Encounter()){
        int hp=f.primary.getHitpoints();Native950BossHitDisplay.conjureDuration(f.player,f.primary,21);
        assertEquals(hp,f.primary.getHitpoints());assertTrue(f.primary.getReceivedDamage()==null||f.primary.getReceivedDamage().isEmpty());
        Native950Hits.Snapshot snap=Native950Hits.from(f.primary);assertEquals(1,snap.size());assertEquals(0,snap.refusals());
        for(int viewer:new int[]{f.player.getIndex(),-1})assertArrayEquals(new byte[]{0,0,0x20,(byte)0xff,(byte)0x81,(byte)0xf0,21,0,0},
            com.rs.network.protocol.modern950.Native950NpcMasks.maskBlock(new com.rs.network.protocol.modern950.Native950NpcMasks.Update().hits(snap.npcHits(viewer).toArray(new com.rs.network.protocol.modern950.Native950NpcMasks.Hit[0]),new com.rs.network.protocol.modern950.Native950NpcMasks.Hitbar[0])));
        f.primary.resetMasks();com.rs.game.Hit hit=new com.rs.game.Hit(f.player,21,com.rs.game.Hit.HitLook.MAGIC_DAMAGE);Native950BossHitDisplay.mark(hit,Native950BossHitDisplay.Kind.NECROMANCY);f.primary.getNextHits().add(hit);
        assertArrayEquals(new byte[]{0,0,0x20,(byte)0xff,(byte)0x81,(byte)0xdd,(byte)0x80,(byte)0xd2,0,0},
            com.rs.network.protocol.modern950.Native950NpcMasks.maskBlock(new com.rs.network.protocol.modern950.Native950NpcMasks.Update().hits(Native950Hits.from(f.primary).npcHits(1).toArray(new com.rs.network.protocol.modern950.Native950NpcMasks.Hit[0]),new com.rs.network.protocol.modern950.Native950NpcMasks.Hitbar[0])));
    }}
    private static void constitution99(Player p){p.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.HITPOINTS,com.rs.game.player.Skills.getXPForLevel(com.rs.game.player.Skills.HITPOINTS,99));p.getSkills().set(com.rs.game.player.Skills.HITPOINTS,99);p.setHitpoints(990);p.resetMasks();}
    @Test public void criticalDamageBonusAddsBeforeTheCapWithoutChangingOrdinaryHits(){
        try{
            assertEquals(165,Native950OffensiveAbilities.hit(1000,1,.5,0,.1,99,100,100,1,1,1,.15));
            assertEquals(156,Native950OffensiveAbilities.hit(1000,1,.5,0,.1,99,100,100,1,1,1,.06));
            assertEquals(100,Native950OffensiveAbilities.hit(1000,1,.5,1,.1,99,100,100,1,1,1,.15));
            assertEquals(3900,Native950OffensiveAbilities.hit(25000,1,.5,0,.1,99,100,100,1,1,1,.06)); // Final cap belongs to the admitted target transaction.
        }finally{Native950EclipsedSoul.takeCriticals();}
    }
    @Test public void smokeCloudUsesEachThreadsTargetsOwnDebuffAndSkullsStillCopiesTheInitialHit(){try(Encounter f=new Encounter()){
        NPC affected=f.add(3202,3200,10000),plain=f.add(3203,3200,10000);
        Native950TargetModifiers.apply(affected,Native950TargetModifiers.SMOKE_CLOUD,"smoke-cloud",Native950TargetModifiers.Stat.CRITICAL_DAMAGE,1.15,120000);
        try{
            Native950NecromancyAbilityExpansion.self(f.player,a(105));
            Native950OffensiveAbilities.Strike touch=new Native950OffensiveAbilities.Strike(a(2),150,-1,null,1000,1,1,1,120,null);
            Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,touch,150,f.combat,f.rolls);
            assertEquals(9844,affected.getHitpoints());assertEquals(9850,plain.getHitpoints());
            Native950NecromancyAbilityExpansion.reset(f.player);affected.setHitpoints(10000);plain.setHitpoints(10000);
            Native950OffensiveAbilities.Strike skulls=new Native950OffensiveAbilities.Strike(a(13),150,-1,null,1000,1,1,1,120,null);skulls.critical=true;
            Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,skulls,150,f.combat,f.rolls);f.effects(2);
            assertEquals(150,20000-affected.getHitpoints()-plain.getHitpoints());
        }finally{Native950TargetModifiers.clear(affected);}
    }}
    @Test public void basicThreadsUsesPersonalSnapshotEvenWhenPrimaryIsCappedOrImmune(){
        for(int primaryActual:new int[]{0,1,10})try(Encounter f=new Encounter()){
            NPC other=f.add(3202,3200,10000);Native950NecromancyAbilityExpansion.self(f.player,a(105));
            Native950OffensiveAbilities.Strike basic=new Native950OffensiveAbilities.Strike(a(1),200,-1,null,1000,1,2,0,120,null);
            Native950NecromancyAbilityExpansion.haunt(f.player,other,10000);
            Native950NecromancyAbilityExpansion.afterBasicAttack(f.player,f.primary,primaryActual,f.combat,f.rolls,basic);
            // Own target Haunted applies once to the snapshotted Death Spark double damage.
            assertEquals(9780,other.getHitpoints());
        }
    }
    @Test public void threadedCriticalKeepsItsStyleAndDoesNotMarkSplitSoulRedirect() throws Exception {try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);soulSplit(f.player);Native950NecromancyAbilityExpansion.self(f.player,a(108));Native950NecromancyAbilityExpansion.self(f.player,a(105));
        Native950OffensiveAbilities.Strike touch=new Native950OffensiveAbilities.Strike(a(2),100,-1,null,1000,1,1,1,120,null);
        Native950EclipsedSoul.takeCriticals();Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,touch,100,f.combat,f.rolls);
        assertEquals(1,Native950EclipsedSoul.takeCriticals());assertEquals(2,other.getNextHits().size());
        assertEquals(150,other.getNextHits().get(0).getDamage());assertTrue(other.getNextHits().get(0).isCriticalHit());
        assertEquals(Native950BossHitDisplay.Kind.NECROMANCY,Native950BossHitDisplay.kind(other.getNextHits().get(0)));
        // A secondary target halves Soul Split:150LP healing becomes75LP, seven whole
        // engine units (five LP carried), then Split Soul redirects7*4=28 engine damage.
        assertEquals(28,other.getNextHits().get(1).getDamage());assertFalse(other.getNextHits().get(1).isCriticalHit());
    }}
    @Test public void siphonCriticalsTriggerHealingPrayerAndPublishNativeHeal() throws Exception {try(Encounter f=new Encounter()){
        NPC other=f.add(3200,3201,10000);assertNull(f.combat.attack(f.player,f.primary));prayer(f.player,0,com.rs.game.player.Prayer.ECLIPSED_SOUL);f.player.setHitpoints(1);
        Native950OffensiveAbilities.Strike siphon=new Native950OffensiveAbilities.Strike(a(11),0,-1,null,1000,1,1,1,120,null);
        Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,siphon,0,f.combat,f.rolls);f.effects(1);
        assertEquals(37,other.getNextHits().get(0).getDamage());assertTrue(other.getNextHits().get(0).isCriticalHit());
        assertEquals(10,Native950EclipsedSoul.remaining(f.player));assertEquals(0,Native950EclipsedSoul.takeCriticals());
        assertEquals(26,f.player.getHitpoints());assertEquals(1,f.player.getNextHits().size());
        assertEquals(Native950BossHitDisplay.Kind.HEAL,Native950BossHitDisplay.kind(f.player.getNextHits().get(0)));assertEquals(25,f.player.getNextHits().get(0).getDamage());
    }}
    @Test public void deathGraspConsumesNecrosisOnceButMirrorsItsFullStackWindow(){try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);Native950NecromancyAbilityExpansion.self(f.player,a(105));Native950NecromancyAbilityExpansion.gainNecrosis(f.player,12);
        Ability special=Native950NecromancyWeaponSpecials.DEATH_GRASP;
        int damage=Native950NecromancyAbilityExpansion.primaryDamage(f.player,special,f.primary,1000,1,1,0,120,f.rolls);assertEquals(930,damage);
        Native950NecromancyAbilityExpansion.activated(f.player,special,f.primary);assertEquals(0,Native950NecromancyAbilityExpansion.necrosis(f.player));
        Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,new Native950OffensiveAbilities.Strike(special,damage,-1,null,1000,1,1,0,120,null),damage,f.combat,f.rolls);
        assertEquals(9070,other.getHitpoints());assertTrue(other.isStunned());
    }}
    @Test public void soulCrushConsumesSoulsOnceButMirrorsItsFullStackWindow(){try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);Native950NecromancyAbilityExpansion.self(f.player,a(105));Native950NecromancyAbilityExpansion.gainSouls(f.player,3);
        Ability special=Native950NecromancyWeaponSpecials.SOUL_CRUSH;
        int damage=Native950NecromancyAbilityExpansion.primaryDamage(f.player,special,f.primary,1000,1,1,0,120,f.rolls);assertEquals(600,damage);
        Native950NecromancyAbilityExpansion.activated(f.player,special,f.primary);assertEquals(0,Native950NecromancyAbilityExpansion.souls(f.player));
        Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,new Native950OffensiveAbilities.Strike(special,damage,-1,null,1000,1,1,0,120,null),damage,f.combat,f.rolls);
        assertEquals(9400,other.getHitpoints());
    }}
    @Test public void copiedCriticalDeathSkullsMarksOnlyItsOwnHitNotNestedSplitSoul() throws Exception {try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);soulSplit(f.player);Native950NecromancyAbilityExpansion.self(f.player,a(108));
        Native950OffensiveAbilities.Strike skulls=new Native950OffensiveAbilities.Strike(a(13),100,-1,null,1000,1,1,0,120,null);skulls.critical=true;
        Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,skulls,100,f.combat,f.rolls);f.effects(2);
        assertEquals(2,other.getNextHits().size());assertEquals(Native950BossHitDisplay.Kind.NECROMANCY,Native950BossHitDisplay.kind(other.getNextHits().get(0)));
        assertTrue(other.getNextHits().get(0).isCriticalHit());
        assertEquals(Native950BossHitDisplay.Kind.NECROMANCY,Native950BossHitDisplay.kind(other.getNextHits().get(1)));assertFalse(other.getNextHits().get(1).isCriticalHit());
    }}
    @Test public void simultaneousBloatDeathsCannotStackTwoSpreadDotsOnOneVictim(){try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);Native950NecromancyAbilityExpansion.self(f.player,a(105));f.cast(10,100);
        NPC recipient=f.add(3201,3201,10000);f.primary.setHitpoints(0);other.setHitpoints(0);f.effects(4);
        assertEquals(9975,recipient.getHitpoints());
    }}
    @Test public void deathSkullsSelectsMaximumLifePointsInsteadOfRemainingLife(){try(Encounter f=new Encounter()){
        NPC weaker=f.add(3202,3200,9000),stronger=f.add(3203,3200,20000);stronger.setHitpoints(3000);
        f.cast(13,137);f.effects(2);assertEquals(2863,stronger.getHitpoints());assertEquals(9000,weaker.getHitpoints());
    }}
    @Test public void deathSkullsSixTileFlightTakesThreeTicksForTheFirstBounce(){try(Encounter f=new Encounter()){
        NPC far=f.add(3207,3200,10000);f.cast(13,137);f.effects(2);assertEquals(10000,far.getHitpoints());
        f.effects(1);assertEquals(9863,far.getHitpoints());
    }}
    @Test public void deathSkullsPrefersPlayerOverAnImmuneBoss(){try(Encounter f=new Encounter()){
        NPC immune=f.add(3202,3200,20000);Native950BossFight boss=f.combat.attachEncounter(immune,new Native950NpcCombatProfile(12353,1,2,20000,8,8,0,5,3,63,-1,-1,-1,2,12),new Native950BossEncounter(){},null);
        boss.setInvulnerable(true);f.cast(13,137);f.effects(2);
        assertEquals(20000,immune.getHitpoints());assertTrue(immune.getNextHits().isEmpty());
        f.effects(2);assertEquals(9863,f.primary.getHitpoints());
    }}
    @Test public void ordinarySoulSplitIgnoresHauntedWhileSplitSoulIncludesIt() throws Exception {
        for(boolean split:new boolean[]{false,true})try(Encounter f=new Encounter()){
            soulSplit(f.player);if(split)Native950NecromancyAbilityExpansion.self(f.player,a(108));
            assertNull(f.combat.attack(f.player,f.primary));f.player.setHitpoints(1);
            Native950NecromancyAbilityExpansion.haunt(f.player,f.primary,10000);
            f.combat.abilityHit(f.player,f.primary,100,false,com.rs.game.Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);
            // Primary100+Haunted10; ordinary SS heals10. Split bases its44 on110 and Haunted
            // additionally boosts the redirected hit by4, producing110+48 target damage.
            assertEquals(split?1:11,f.player.getHitpoints());assertEquals(split?158:110,10000-f.primary.getHitpoints());
        }
    }
    @Test public void conjureHealingSnapshotIncludesHauntedBeforeOverkillAndDoesNotTriggerSoulSplit() throws Exception {try(Encounter f=new Encounter()){
        soulSplit(f.player);assertNull(f.combat.attack(f.player,f.primary));f.player.setHitpoints(1);f.primary.setHitpoints(5);
        Native950NecromancyAbilityExpansion.haunt(f.player,f.primary,10000);
        assertEquals(110,f.combat.conjureStrike(f.player,f.primary,100));assertEquals(0,f.primary.getHitpoints());assertEquals(1,f.player.getHitpoints());
    }}
    @Test public void threadedFingerUsesLivingDeathMultiplierExactlyOnce(){try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);
        Native950NecromancyAbilityExpansion.self(f.player,a(105));Native950NecromancyAbilityExpansion.self(f.player,a(14));
        Native950OffensiveAbilities.Strike finger=new Native950OffensiveAbilities.Strike(a(3),450,-1,null,1000,1,1.5,0,120,null);
        Native950NecromancyAbilityExpansion.afterStrike(f.player,f.primary,finger,450,f.combat,f.rolls);
        assertEquals(450,10000-other.getHitpoints());
    }}
    @Test public void deathSkullsBouncesCopyInitialRollInsteadOfRerolling(){try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);
        f.cast(13,137);int before=other.getHitpoints();f.effects(2);
        assertEquals(137,before-other.getHitpoints());
        before=f.primary.getHitpoints();f.effects(2);
        assertEquals(137,before-f.primary.getHitpoints());
    }}
    @Test public void threadsBloatUsesPrimaryRollAndReapplicationReplacesItsDot(){try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);
        Native950NecromancyAbilityExpansion.self(f.player,a(105));
        f.cast(10,100);f.cast(10,100);int before=other.getHitpoints();
        f.effects(3);assertEquals(25,before-other.getHitpoints());
        before=other.getHitpoints();f.effects(3);assertEquals(25,before-other.getHitpoints());
    }}
    @Test public void deathMarkOnlyExecutesFromNecromancyAndIsConsumed(){try(Encounter f=new Encounter()){
        Native950NecromancyAbilityExpansion.self(f.player,a(106));
        Native950NecromancyAbilityExpansion.afterBasicAttack(f.player,f.primary,1,f.combat,f.rolls);
        f.primary.setHitpoints(1000);
        for(int style:new int[]{Native950CombatStyles.MELEE,Native950CombatStyles.RANGED,Native950CombatStyles.MAGIC}){
            Native950NecromancyAbilityExpansion.onDamage(f.player,f.primary,1,f.combat,style);
            assertEquals(1000,f.primary.getHitpoints());
        }
        Native950NecromancyAbilityExpansion.onDamage(f.player,f.primary,1,f.combat,Native950CombatStyles.NECROMANCY);
        assertEquals(0,f.primary.getHitpoints());
        // Reusing the same NPC identity cannot retain a consumed mark.
        f.primary.setHitpoints(1000);
        Native950NecromancyAbilityExpansion.onDamage(f.player,f.primary,1,f.combat,Native950CombatStyles.NECROMANCY);
        assertEquals(1000,f.primary.getHitpoints());
    }}
    @Test public void bloodSiphonHasFourDrainsAndASeparateNinthTickFinalHit(){try(Encounter f=new Encounter()){
        NPC other=f.add(3200,3201,10000);assertNull(f.combat.attack(f.player,f.primary));
        f.cast(11,0);int primary=f.primary.getHitpoints(),secondary=other.getHitpoints();
        assertTrue(Native950NecromancyAbilityExpansion.channelling(f.player));
        for(int tick=1;tick<=8;tick++){
            f.effects(1);assertEquals(primary,f.primary.getHitpoints());
            assertEquals(25*((tick+1)/2),secondary-other.getHitpoints());
            assertTrue(Native950NecromancyAbilityExpansion.channelling(f.player));
        }
        f.effects(1);assertEquals(198,primary-f.primary.getHitpoints());
        assertFalse(Native950NecromancyAbilityExpansion.channelling(f.player));
    }}
    @Test public void bloodSiphonCancelsWhenPrimaryLeavesReach(){try(Encounter f=new Encounter()){
        f.add(3200,3201,10000);assertNull(f.combat.attack(f.player,f.primary));f.cast(11,0);
        f.access.reachable=false;f.effects(1);
        assertFalse(Native950NecromancyAbilityExpansion.channelling(f.player));
        assertEquals(10000,f.primary.getHitpoints());
    }}
    @Test public void laterDeathSkullsBouncesDoNotApplyFreshDeathMarks(){try(Encounter f=new Encounter()){
        NPC other=f.add(3202,3200,10000);other.setHitpoints(1000);
        Native950NecromancyAbilityExpansion.self(f.player,a(106));f.cast(13,100);f.effects(2);
        assertEquals(900,other.getHitpoints());
    }}
    @Test public void soulSapOnlyAwardsSoulsForTargetsActuallyDamaged(){try(Encounter f=new Encounter()){
        Native950NecromancyAbilityExpansion.activated(f.player,a(5),f.primary);
        f.cast(5,0);assertEquals(0,Native950NecromancyAbilityExpansion.souls(f.player));
        f.cast(5,100);assertEquals(1,Native950NecromancyAbilityExpansion.souls(f.player));
        f.add(3202,3200,10000);Native950NecromancyAbilityExpansion.self(f.player,a(105));
        f.cast(5,0);assertEquals(2,Native950NecromancyAbilityExpansion.souls(f.player));
    }}
    @Test public void splitSoulAtFullHealthRedirectsOnlyNecromancyDamage() throws Exception {
        for(int style:new int[]{Native950CombatStyles.MELEE,Native950CombatStyles.RANGED,Native950CombatStyles.MAGIC,Native950CombatStyles.NECROMANCY})try(Encounter f=new Encounter()){
            soulSplit(f.player);Native950NecromancyAbilityExpansion.self(f.player,a(108));
            assertNull(f.combat.attack(f.player,f.primary));f.player.setHitpoints(f.player.getMaxHitpoints());
            int before=f.primary.getHitpoints();f.combat.abilityHit(f.player,f.primary,100,false,Native950MeleeCombat.attackLook(style),style);
            assertEquals(style==Native950CombatStyles.NECROMANCY?140:100,before-f.primary.getHitpoints());
        }
    }
    @Test public void redirectedSoulSplitLethalHitCreditsBothPartsBeforePayingKill() throws Exception {try(Encounter f=new Encounter()){
        soulSplit(f.player);Native950NecromancyAbilityExpansion.self(f.player,a(108));
        assertNull(f.combat.attack(f.player,f.primary));f.primary.setHitpoints(120);
        f.combat.abilityHit(f.player,f.primary,100,false,com.rs.game.Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);
        assertEquals(0,f.primary.getHitpoints());assertEquals(120,f.rewardDamage);assertEquals(1,f.rewardDeaths);
    }}
    private static void soulSplit(Player player) throws Exception {
        prayer(player,1,30);
    }
    private static void prayer(Player player,int prayerBook,int prayerId) throws Exception {
        com.rs.game.player.Prayer prayer=player.getPrayer();
        boolean[][] active={new boolean[com.rs.game.player.Prayer.NORMAL_PRAYERS_SIZE],new boolean[com.rs.game.player.Prayer.CURSE_PRAYERS_SIZE]};active[prayerBook][prayerId]=true;
        java.lang.reflect.Field flags=prayer.getClass().getDeclaredField("onPrayers");flags.setAccessible(true);flags.set(prayer,active);
        java.lang.reflect.Field count=prayer.getClass().getDeclaredField("onPrayersCount");count.setAccessible(true);count.setInt(prayer,1);
        java.lang.reflect.Field book=prayer.getClass().getDeclaredField("ancientcurses");book.setAccessible(true);book.setBoolean(prayer,prayerBook==1);prayer.setPrayerpoints(990);
    }
    private static Ability a(int row){return Native950NecromancyAbilityExpansion.ability(row);}
    private static final class Encounter implements AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();
        final Player player=Player.createNative950("necro-damage-contract",new WorldTile(3200,3200,0),channel);
        final Access access=new Access();
        final Native950MeleeCombat.Rolls rolls=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int maximum){return maximum;}public double unit(){return .5;}public double round(){return 1;}};
        final Native950MeleeCombat combat;
        final NPC primary;
        int rewardDamage,rewardDeaths;
        Encounter(){
            player.setActive(true);player.setIndex(1);access.player=player;Native950Abilities.attach(player);
            combat=new Native950MeleeCombat(Thread.currentThread(),access,rolls,p->new Native950MeleeCombat.Loadout(0,0,0,4,-1,-1),new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){rewardDeaths++;}public void kill(Player p,NPC n,int max,int damage,int style){rewardDamage+=damage;}});
            combat.attach(player);primary=add(3201,3200,10000);
        }
        NPC add(int x,int y,int hp){NPC n=NPC.createNative950(12353,new WorldTile(x,y,0),1);n.setIndex(access.npcs.size()+1);access.npcs.add(n);combat.register(n,new Native950NpcCombatProfile(12353,1,2,hp,8,8,0,5,3,63,-1,-1,-1,2,12));return n;}
        void cast(int row,int damage){Native950NecromancyAbilityExpansion.afterStrike(player,primary,new Native950OffensiveAbilities.Strike(a(row),damage,-1,null,1000,1,1,0,120,null),damage,combat,rolls);}
        void effects(int ticks){for(int i=0;i<ticks;i++){Native950Abilities.tick(player);Native950NecromancyAbilityExpansion.tick(player,combat,rolls);}}
        public void close(){Native950EclipsedSoul.takeCriticals();combat.clear();Native950Abilities.close(player);channel.finishAndReleaseAll();}
    }
    private static final class Access implements Native950MeleeCombat.Access {
        Player player;boolean reachable=true;final Set<NPC> npcs=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
        public void activate(NPC n){}public boolean player(Player p){return p==player;}public boolean npc(NPC n){return npcs.contains(n);}
        public boolean clear(WorldTile t){return true;}public boolean reach(Entity a,Entity b){return reachable&&a.getPlane()==b.getPlane();}
        public boolean approach(Player p,NPC n){return true;}public boolean follow(NPC n,WorldTile t){return true;}
        public Iterable<Player> players(){return Collections.singleton(player);}
    }
}

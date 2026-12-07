package com.rs.game.player.client;

import com.rs.game.WorldTile;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950MeleeAbilityExpansionTest {
    @Test public void massacreHealingPublishesAnExplicitNativeHealHit(){
        io.netty.channel.embedded.EmbeddedChannel channel=new io.netty.channel.embedded.EmbeddedChannel();
        com.rs.game.player.Player player=com.rs.game.player.Player.createNative950("melee-heal-test",new WorldTile(3200,3200,0),channel);
        player.setActive(true);Native950Abilities.attach(player);player.setHitpoints(1);
        try{
            Native950AbilityBook.Ability massacre=Native950MeleeAbilityExpansion.MASSACRE;
            Native950OffensiveAbilities.Strike strike=new Native950OffensiveAbilities.Strike(massacre,100,-1,null,1000,1,1,0,99,null);
            Native950MeleeAbilityExpansion.afterStrike(player,null,strike,100,null,null);
            assertEquals(13,player.getHitpoints());assertEquals(1,player.getNextHits().size());
            assertEquals(Native950BossHitDisplay.Kind.HEAL,Native950BossHitDisplay.kind(player.getNextHits().get(0)));
            assertEquals(12,player.getNextHits().get(0).getDamage());
        }finally{Native950Abilities.close(player);channel.finishAndReleaseAll();}
    }
    @Test public void cooldownsRemainIndependentAndSecondCastCannotResetFirst(){
        Native950AbilityCharges.Pool p=new Native950AbilityCharges.Pool();
        assertTrue(p.cast(10,2,25));assertEquals(0,p.remaining(10,2));
        assertTrue(p.cast(13,2,25));assertEquals(22,p.remaining(13,2));assertFalse(p.cast(14,2,25));
        assertEquals(0,p.remaining(35,2));assertEquals(1,p.count(35,2));
        assertTrue(p.cast(35,2,25));assertEquals(3,p.remaining(35,2));assertEquals(1,p.count(38,2));
    }
    @Test public void lowLevelStunDoesNotGainSecondChargeOrDiscardSpentDeadline(){
        Native950AbilityCharges.Pool p=new Native950AbilityCharges.Pool();assertTrue(p.cast(4,1,25));assertFalse(p.cast(5,1,25));
        assertEquals(24,p.remaining(5,1));assertEquals(0,p.remaining(5,2));assertTrue(p.cast(5,2,25));
        assertEquals(23,p.remaining(6,1));assertEquals(1,p.count(29,2));assertEquals(2,p.count(30,2));
    }
    @Test public void explicitRechargeRestoresBothCharges(){
        Native950AbilityCharges.Pool p=new Native950AbilityCharges.Pool();assertTrue(p.cast(1,2,34));assertTrue(p.cast(2,2,34));
        assertEquals(0,p.count(3,2));p.reset();assertEquals(2,p.count(3,2));
    }
    @Test public void recastsRespectLevelsAndRefreshTheirOwnFortyTickWindow(){
        Native950MeleeAbilityExpansion.State s=new Native950MeleeAbilityExpansion.State();
        s.castBleed(44244,100,59);assertEquals(0,s.nextBleed(101));assertEquals(140,s.bleedReady);
        s.castBleed(44244,150,60);assertEquals(1,s.nextBleed(189));assertEquals(0,s.nextBleed(190));
        s.castBleed(44244,200,75);s.castBleed(52788,239,75);assertEquals(2,s.nextBleed(278));assertEquals(0,s.nextBleed(279));
        s.castBleed(44244,300,75);s.castBleed(52788,303,75);s.castBleed(52789,306,75);assertEquals(0,s.nextBleed(307));
    }
    @Test public void chaosIsMeleeOnlyOneUseAndExpiresAtBoundary(){
        Native950MeleeAbilityExpansion.State s=new Native950MeleeAbilityExpansion.State();s.chaosUntil=22;
        assertEquals(1,s.takeChaos(12,false),0);assertEquals(1.75,s.takeChaos(13,true),0);assertEquals(1,s.takeChaos(14,true),0);
        s.chaosUntil=32;assertEquals(1,s.takeChaos(32,true),0);
    }
    @Test public void meteorBasicGainUsesExactHalfPercentUnits(){
        Native950MeleeAbilityExpansion.State s=new Native950MeleeAbilityExpansion.State();s.meteorUntil=60;
        assertEquals(135,s.basicGain(59,90));assertEquals(180,s.basicGain(59,120));assertEquals(90,s.basicGain(60,90));
    }
    @Test public void meteorMakesExactlyFiftyTickPaymentsAndCannotPayTwice(){
        Native950MeleeAbilityExpansion.State s=new Native950MeleeAbilityExpansion.State();s.meteorStart=10;s.meteorUntil=60;
        assertFalse(s.meteorPayment(10));int paid=0;
        for(int t=11;t<=60;t++){assertTrue(s.meteorPayment(t));paid+=45;assertFalse(s.meteorPayment(t));}
        assertEquals(2250,paid);assertFalse(s.meteorPayment(61));
    }
    @Test public void adaptiveConeIncludesForwardEdgesAndExcludesBehind(){
        assertTrue(Native950MeleeAbilityExpansion.coneTile(10,0,1,0));
        assertTrue(Native950MeleeAbilityExpansion.coneTile(10,0,1,1));
        assertFalse(Native950MeleeAbilityExpansion.coneTile(10,0,0,1));
        assertFalse(Native950MeleeAbilityExpansion.coneTile(10,0,-1,0));
        assertTrue(Native950MeleeAbilityExpansion.coneTile(1,1,0,1));
        assertFalse(Native950MeleeAbilityExpansion.coneTile(1,1,-1,1));
    }
    @Test public void bargeIdleTracksLeavingTargetRatherThanTimeBetweenAutoAttacks(){
        Native950MeleeAbilityExpansion.State s=new Native950MeleeAbilityExpansion.State();
        assertEquals(10,s.bargeIdle(0));s.attacked(100);assertEquals(0,s.bargeIdle(120));
        s.offTargetSince=120;assertEquals(0,s.bargeIdle(120));assertEquals(8,s.bargeIdle(128));assertEquals(10,s.bargeIdle(200));
        s.attacked(200);assertEquals(0,s.bargeIdle(205));
    }
    @Test public void doubleMovementUsesDefaultTwoTickSecondUseDelay(){
        Native950AbilityCharges.Pool p=new Native950AbilityCharges.Pool();assertEquals(0,p.shortDelay(50));p.cast(50,2,34);
        assertEquals(2,p.shortDelay(50));assertEquals(1,p.shortDelay(51));assertEquals(0,p.shortDelay(52));assertEquals(0,p.remaining(52,2));
    }
    private static final Native950MeleeAbilityExpansion.Steps OPEN=new Native950MeleeAbilityExpansion.Steps(){
        public boolean free(int p,int x,int y){return true;}public boolean step(int p,int x,int y,int dx,int dy){return true;}};
    @Test public void movementNeverCrossesPlaneWorldBoundsOrTenTileLimit(){
        WorldTile from=new WorldTile(3200,3200,0);
        assertNull(Native950MeleeAbilityExpansion.clipped(from,new WorldTile(3201,3201,1),10,OPEN));
        assertNull(Native950MeleeAbilityExpansion.clipped(from,from,10,OPEN));
        WorldTile end=Native950MeleeAbilityExpansion.clipped(from,new WorldTile(3300,3250,0),999,OPEN);
        assertEquals(3210,end.getX());assertEquals(3205,end.getY());
        end=Native950MeleeAbilityExpansion.clipped(new WorldTile(16380,100,0),new WorldTile(16400,100,0),10,OPEN);
        assertEquals(16383,end.getX());
    }
    @Test public void movementChecksReverseWallEdgeAndStopsBeforeBlockedFloor(){
        Native950MeleeAbilityExpansion.Steps wall=new Native950MeleeAbilityExpansion.Steps(){
            public boolean free(int p,int x,int y){return x!=3208;}
            public boolean step(int p,int x,int y,int dx,int dy){return !(x==3205&&dx==-1);}};
        WorldTile end=Native950MeleeAbilityExpansion.clipped(new WorldTile(3200,3200,0),new WorldTile(3210,3200,0),10,wall);
        assertEquals(3204,end.getX());
    }
    @Test public void newRowsAreUniqueAndAllRetainThePairedCacheIdentity(){
        java.util.Set<Integer> rows=new java.util.HashSet<>();for(Native950AbilityBook.Ability a:Native950MeleeAbilityExpansion.abilities())assertTrue(rows.add(a.row));
        assertEquals(6,rows.size());assertEquals(52788,Native950MeleeAbilityExpansion.SLAUGHTER.struct);
        assertEquals(52789,Native950MeleeAbilityExpansion.MASSACRE.struct);assertEquals(0,Native950MeleeAbilityExpansion.BASIC.kind);
        assertEquals(47129,Native950MeleeAbilityExpansion.DIVE.struct);
    }
    @Test public void chaosRoarNeedsDamageBeforeItArmsTheNextAttack(){
        io.netty.channel.embedded.EmbeddedChannel channel=new io.netty.channel.embedded.EmbeddedChannel();
        com.rs.game.player.Player player=com.rs.game.player.Player.createNative950("chaos-hit-test",new WorldTile(3200,3200,0),channel);
        player.setActive(true);Native950Abilities.attach(player);
        try{
            Native950AbilityBook.Ability roar=Native950MeleeAbilityExpansion.CHAOS;
            Native950OffensiveAbilities.Strike strike=new Native950OffensiveAbilities.Strike(roar,110,-1,null,1000,1,1,0,99,null);
            Native950MeleeAbilityExpansion.activated(player,roar,null);
            Native950MeleeAbilityExpansion.afterStrike(player,null,strike,0,null,null);
            assertEquals(1,Native950MeleeAbilityExpansion.basicMultiplier(player,Native950CombatStyles.MELEE),0);
            Native950MeleeAbilityExpansion.afterStrike(player,null,strike,110,null,null);
            assertEquals(1.75,Native950MeleeAbilityExpansion.basicMultiplier(player,Native950CombatStyles.MELEE),0);
            assertEquals(1,Native950MeleeAbilityExpansion.basicMultiplier(player,Native950CombatStyles.MELEE),0);
        }finally{Native950Abilities.close(player);channel.finishAndReleaseAll();}
    }
    @Test public void bladedDiveNeverDropsItsSelectedTargetFromCrowdedArea(){
        java.util.List<Object> crowded=new java.util.ArrayList<>();for(int i=0;i<12;i++)crowded.add(new Object());
        Object primary=crowded.get(11);java.util.List<Object> victims=Native950MeleeAbilityExpansion.primaryFirst(primary,crowded,8);
        assertEquals(9,victims.size());assertSame(primary,victims.get(0));assertEquals(9,new java.util.HashSet<>(victims).size());
    }
    @Test public void passageWaitsForSameTargetMeleeAndExpiresExactly(){
        Object a=new Object(),b=new Object();Native950MeleeAbilityModifiers.Pending pending=new Native950MeleeAbilityModifiers.Pending(a,110);
        assertEquals(1,pending.take(b,Native950CombatStyles.MELEE,101),0);
        assertEquals(1,pending.take(a,Native950CombatStyles.MAGIC,102),0);
        assertEquals(1.1,pending.take(a,Native950CombatStyles.MELEE,109),0);
        assertEquals(1,pending.take(a,Native950CombatStyles.MELEE,109),0);
        pending=new Native950MeleeAbilityModifiers.Pending(a,110);assertEquals(1,pending.take(a,Native950CombatStyles.MELEE,110),0);
    }
    @Test public void passageNeverAdmitsNotesOrBrokenGloves(){
        for(int id:new int[]{40320,40322,52028,52030})assertTrue(Native950MeleeAbilityModifiers.glove(id));
        for(int id:new int[]{40321,40323,52029,52031,-1})assertFalse(Native950MeleeAbilityModifiers.glove(id));
    }
}

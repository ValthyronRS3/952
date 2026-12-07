package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/** Boundary and sequencing checks for the post-2026 ability contract, independent of RNG. */
public class Native950RangedMagicAbilityExpansionTest {
    private static final int R=Native950AbilityBook.RANGED,M=Native950AbilityBook.MAGIC;
    private static Ability ability(int book,int row){for(Ability a:Native950RangedMagicAbilityExpansion.abilities())if(a.book==book&&a.row==row)return a;throw new AssertionError(row);}
    @Test public void everyNewRowHasUniqueNativeIdentity(){Set<String> ids=new HashSet<String>();for(Ability a:Native950RangedMagicAbilityExpansion.abilities()){
        assertTrue(a.name,ids.add(a.book+":"+a.row));assertTrue(a.struct>0);assertEquals(Native950AbilityBook.Effect.EXTERNAL,a.effect);
    }assertEquals(29,ids.size());}
    @Test public void rangedEnhancedCostsDoNotCarryLegacyThresholdGate(){assertEquals(250,ability(R,6).requirement());assertEquals(0,ability(R,4).requirement());assertEquals(0,ability(R,12).requirement());assertEquals(400,ability(R,19).requirement());assertEquals(600,ability(R,9).requirement());}
    @Test public void currentCacheHasNoCooldownOnCoreRangedSpenders(){assertEquals(0,ability(R,6).cooldown);assertEquals(0,ability(R,8).cooldown);assertEquals(100,ability(R,4).cooldown);}
    @Test public void utilityCastDoesNotUseTheGlobalCooldown(){assertTrue(Native950RangedMagicAbilityExpansion.offGlobal(ability(M,1)));assertTrue(Native950RangedMagicAbilityExpansion.offGlobal(ability(M,2)));assertTrue(Native950RangedMagicAbilityExpansion.offGlobal(ability(R,3)));assertFalse(Native950RangedMagicAbilityExpansion.offGlobal(ability(R,19)));assertFalse(Native950RangedMagicAbilityExpansion.revolution(ability(M,1)));}
    @Test public void flowSubtractsPercentagePointsAndNeverMakesAdrenaline(){assertEquals(150,Native950RangedMagicAbilityExpansion.reducedCost(250,100));assertEquals(0,Native950RangedMagicAbilityExpansion.reducedCost(250,350));assertEquals(550,Native950RangedMagicAbilityExpansion.reducedCost(1000,450));assertEquals(0,Native950RangedMagicAbilityExpansion.reducedCost(0,450));}
    @Test public void channelsDoNotEmitAnImpactOnTheCastTick(){
        for(int[] row:new int[][]{{R,4},{R,7},{M,7},{M,166},{M,169}})
            assertTrue(ability(row[0],row[1]).name,Native950RangedMagicAbilityExpansion.suppressPrimaryHit(ability(row[0],row[1])));
        assertFalse(Native950RangedMagicAbilityExpansion.suppressPrimaryHit(ability(R,6)));
        assertArrayEquals(new int[]{300,360},window(R,4,0,false,false,false));
    }
    @Test public void deadshotCapeChangesNumberAndWindowNotCost(){assertArrayEquals(new int[]{105,125},window(R,9,0,false,false,false));assertArrayEquals(new int[]{55,75},window(R,9,0,false,true,false));assertEquals(600,ability(R,9).cost);}
    @Test public void omnipowerHasCurrentBaseAndCapeWindows(){assertArrayEquals(new int[]{420,500},window(M,11,0,false,false,false));assertArrayEquals(new int[]{120,150},window(M,11,0,false,true,false));}
    @Test public void smokeTendrilsHasItsAuthoredIncreasingFourHitSequence(){assertArrayEquals(new int[]{55,65},window(M,169,0,false,false,false));assertArrayEquals(new int[]{65,80},window(M,169,1,false,false,false));assertArrayEquals(new int[]{75,95},window(M,169,2,false,false,false));assertArrayEquals(new int[]{85,110},window(M,169,3,false,false,false));}
    @Test public void march2026AsphyxiateBuffUses130AverageAndSetVariant(){assertArrayEquals(new int[]{120,140},window(M,7,0,false,false,false));assertArrayEquals(new int[]{72,84},window(M,7,0,false,false,true));}
    @Test public void greaterConcentratedAndSonicKeepTheirDistinctBenefits(){assertArrayEquals(new int[]{30,40},window(M,166,0,false,false,false));assertArrayEquals(new int[]{40,50},window(M,166,0,true,false,false));assertArrayEquals(new int[]{115,135},window(M,165,0,true,false,false));assertArrayEquals(new int[]{80,100},window(M,4,0,true,false,false));}
    @Test public void stationaryAreaIncludesBoundaryButNotOtherPlane(){WorldTile center=new WorldTile(3200,3200,0);assertTrue(Native950RangedMagicAbilityExpansion.within(new WorldTile(3203,3197,0),center,3));assertFalse(Native950RangedMagicAbilityExpansion.within(new WorldTile(3204,3200,0),center,3));assertFalse(Native950RangedMagicAbilityExpansion.within(new WorldTile(3200,3200,1),center,3));}
    @Test public void runicChargeOnlyConsumesOnSupportedMagicAbility(){try(Fixture f=new Fixture()){
        Ability runic=ability(M,1);assertTrue(Native950RangedMagicAbilityExpansion.self(f.p,runic));assertEquals(25,Native950RangedMagicAbilityExpansion.effectTicks(f.p,"runic"));
        Native950RangedMagicAbilityExpansion.activated(f.p,ability(M,9),null);assertEquals(25,Native950RangedMagicAbilityExpansion.effectTicks(f.p,"runic"));
        Native950RangedMagicAbilityExpansion.activated(f.p,ability(M,165),null);assertEquals(0,Native950RangedMagicAbilityExpansion.effectTicks(f.p,"runic"));
    }}
    @Test public void shadowImbueCreditsDirectRangedImpactsButNotCorruption(){try(Fixture f=new Fixture()){
        Native950Abilities.setAdrenaline(f.p,0);assertTrue(Native950RangedMagicAbilityExpansion.self(f.p,ability(R,19)));
        assertEquals(100,Native950RangedMagicAbilityExpansion.outgoing(f.p,null,Native950CombatStyles.RANGED,1000,100,false,false));assertEquals(50,Native950Abilities.adrenaline(f.p));
        Native950RangedMagicAbilityExpansion.outgoing(f.p,null,Native950CombatStyles.RANGED,1000,100,false,true);assertEquals(50,Native950Abilities.adrenaline(f.p));
        Native950RangedMagicAbilityExpansion.outgoing(f.p,null,Native950CombatStyles.MAGIC,1000,100,false,false);assertEquals(50,Native950Abilities.adrenaline(f.p));
        Native950RangedMagicAbilityExpansion.outgoing(f.p,null,Native950CombatStyles.RANGED,1000,0,false,false);assertEquals(50,Native950Abilities.adrenaline(f.p));
    }}
    @Test public void sanguineOfferingUsesBaseConstitutionAndManualOffGlobalActivation(){
        assertEquals(396,Native950RangedMagicAbilityExpansion.sanguineDamage(99));
        assertEquals(40,Native950RangedMagicAbilityExpansion.sanguineDamage(10));
        Ability a=ability(M,265);assertTrue(a.targetless);assertEquals(96,a.level);assertEquals(150,a.cooldown);
        assertTrue(Native950RangedMagicAbilityExpansion.offGlobal(a));assertFalse(Native950RangedMagicAbilityExpansion.revolution(a));
        try(Fixture f=new Fixture()) {assertNotNull(Native950RangedMagicAbilityExpansion.refusal(f.p,a));
            Native950AbilityUnlocks.grant(f.p,"sanguine_offering");assertNull(Native950RangedMagicAbilityExpansion.refusal(f.p,a));}
    }
    @Test public void resetRemovesAllSessionBuffs(){try(Fixture f=new Fixture()){Native950RangedMagicAbilityExpansion.self(f.p,ability(R,19));Native950RangedMagicAbilityExpansion.self(f.p,ability(M,1));Native950RangedMagicAbilityExpansion.self(f.p,ability(M,204));Native950RangedMagicAbilityExpansion.reset(f.p);assertEquals(0,Native950RangedMagicAbilityExpansion.effectTicks(f.p,"runic"));assertEquals(0,Native950RangedMagicAbilityExpansion.effectTicks(f.p,"shadows"));assertFalse(Native950RangedMagicAbilityExpansion.goldenTouch(f.p));}}
    @Test public void escapeUsesWeaponRangeAndUnarmedFallback(){assertEquals(7,Native950RangedMagicAbilityExpansion.escapeDistanceForRange(0));assertEquals(3,Native950RangedMagicAbilityExpansion.escapeDistanceForRange(2));assertEquals(6,Native950RangedMagicAbilityExpansion.escapeDistanceForRange(7));assertEquals(8,Native950RangedMagicAbilityExpansion.escapeDistanceForRange(10));}
    @Test public void targetedMagmaNeverFiresThroughRevolution(){assertFalse(Native950RangedMagicAbilityExpansion.revolution(ability(M,216)));assertTrue(Native950RangedMagicAbilityExpansion.revolution(ability(M,217)));}
    @Test public void tsunamiFootprintRotatesAndDoesNotHitBehindCaster(){assertTrue(Native950RangedMagicAbilityExpansion.tsunamiTile(1,4,0,1));assertFalse(Native950RangedMagicAbilityExpansion.tsunamiTile(2,4,0,1));assertFalse(Native950RangedMagicAbilityExpansion.tsunamiTile(0,-1,0,1));assertTrue(Native950RangedMagicAbilityExpansion.tsunamiTile(3,3,1,1));assertTrue(Native950RangedMagicAbilityExpansion.tsunamiTile(1,0,1,1));assertFalse(Native950RangedMagicAbilityExpansion.tsunamiTile(2,0,1,1));}
    @Test public void codexAbilitiesRequireServerOwnedPersistentUnlock(){try(Fixture f=new Fixture()){assertNotNull(Native950RangedMagicAbilityExpansion.refusal(f.p,ability(M,217)));Native950AbilityUnlocks.grant(f.p,"magma_tempest");assertNull(Native950RangedMagicAbilityExpansion.refusal(f.p,ability(M,217)));}}
    private static int[] window(int book,int row,int hit,boolean greater,boolean cape,boolean set){return Native950RangedMagicAbilityExpansion.damageWindow(book,row,hit,greater,cape,set);}
    private static class Fixture implements AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();final Player p=Player.createNative950("ability-rm",new WorldTile(3200,3200,0),channel);
        Fixture(){p.setActive(true);Native950Abilities.attach(p);}
        public void close(){Native950Abilities.close(p);Native950RangedMagicAbilityExpansion.reset(p);channel.finishAndReleaseAll();}
    }
}

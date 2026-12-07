package com.rs.game.player.client;

import java.util.LinkedHashMap;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950AbyssalParasiteTest {
    @Test public void oneStackHasFiveThreeTickHitsAndRefreshDoesNotResetTheCadence(){
        Native950AbyssalParasite.Ledger l=new Native950AbyssalParasite.Ledger();Object a=new Object();l.add(a,1,0);
        for(int t=0;t<=15;t++){LinkedHashMap<Object,Integer> due=l.due(t);assertEquals(t>0&&t%3==0?1:0,due.size());}
        assertTrue(l.due(18).isEmpty());l.add(a,1,20);assertEquals(1,l.count());assertEquals(23,l.next);
        l.add(a,1,21);assertEquals(2,l.count());assertEquals(23,l.next);assertEquals(36,l.until);assertEquals(Integer.valueOf(2),l.due(23).get(a));
    }
    @Test public void newlyAddedSameTickStackDoesNotChangeThatTicksHit(){
        Native950AbyssalParasite.Ledger l=new Native950AbyssalParasite.Ledger();Object a=new Object(),b=new Object();l.add(a,1,0);l.add(b,2,3);
        LinkedHashMap<Object,Integer> due=l.due(3);assertEquals(Integer.valueOf(1),due.get(a));assertFalse(due.containsKey(b));assertTrue(l.due(3).isEmpty());
        due=l.due(6);assertEquals(Integer.valueOf(1),due.get(a));assertEquals(Integer.valueOf(2),due.get(b));
    }
    @Test public void fiftyStackTargetCapPreservesContributorsAndRemovingOneOwnerLeavesTheOther(){
        Native950AbyssalParasite.Ledger l=new Native950AbyssalParasite.Ledger();Object a=new Object(),b=new Object();l.add(a,30,0);l.add(b,30,1);l.add(b,9,2);assertEquals(50,l.count());assertEquals(17,l.until);
        LinkedHashMap<Object,Integer> due=l.due(3);assertEquals(Integer.valueOf(30),due.get(a));assertEquals(Integer.valueOf(20),due.get(b));l.remove(a);assertEquals(20,l.count());
    }
    @Test public void damageUsesCurrentFlooredLifePointBoundsAndNeverAbilityDamage(){
        assertEquals(18,Native950AbyssalParasite.lifePoints(1,0));assertEquals(31,Native950AbyssalParasite.lifePoints(1,1));assertEquals(937,Native950AbyssalParasite.lifePoints(50,0));assertEquals(1562,Native950AbyssalParasite.lifePoints(50,1));assertEquals(1562,Native950AbyssalParasite.lifePoints(100,2));assertEquals(0,Native950AbyssalParasite.lifePoints(0,.5));
    }
    @Test public void inferredProportionalAttributionPreservesTotalWithoutDuplicateDamage(){
        assertArrayEquals(new int[]{6,4},Native950AbyssalParasite.shares(10,new int[]{30,20}));assertArrayEquals(new int[]{1,0},Native950AbyssalParasite.shares(1,new int[]{1,1}));assertArrayEquals(new int[]{0,10},Native950AbyssalParasite.shares(10,new int[]{0,1}));
        for(int damage=0;damage<200;damage++)for(int a=1;a<50;a++){int[] result=Native950AbyssalParasite.shares(damage,new int[]{a,50-a});assertEquals(damage,result[0]+result[1]);}
    }
    @Test public void jawsAcceptsCurrentBasicAttacksButNotEnhancedOrNonMeleeAbilities(){
        assertTrue(Native950JawsOfTheAbyss.eligible(Native950AbilityBook.byRow(1,100)));assertTrue(Native950JawsOfTheAbyss.eligible(Native950AbilityBook.byRow(1,16)));assertFalse(Native950JawsOfTheAbyss.eligible(Native950AbilityBook.byRow(1,8)));assertFalse(Native950JawsOfTheAbyss.eligible(Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE));assertFalse(Native950JawsOfTheAbyss.eligible(Native950NecromancyAbilityExpansion.ability(1)));
    }
}

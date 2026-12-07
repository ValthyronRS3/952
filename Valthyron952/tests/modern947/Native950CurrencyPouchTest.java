package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** CURRENCYPOUCH: cache-free contracts on the generated table-66 registry and the saved format (tag 231). */
public class Native950CurrencyPouchTest {
    @Test public void registryHasEveryTable66Row(){
        assertEquals(78,Native950CurrencyPouch.rows().size());
        Native950CurrencyPouch.Row tokkul=Native950CurrencyPouch.byObject(6529);
        assertEquals(2066,tokkul.row);assertEquals(2,tokkul.id);assertEquals(6526,tokkul.var);assertTrue(tokkul.held());
        assertTrue(Native950CurrencyPouch.byRow(14694).inventory);
        assertFalse(Native950CurrencyPouch.byRow(18102).held());assertFalse(Native950CurrencyPouch.byRow(2067).held());
        for(Native950CurrencyPouch.Row r:Native950CurrencyPouch.rows())assertTrue(r.name,r.id>=0&&r.id<=Native950CurrencyPouch.MAX_CURRENCY_ID&&r.max>0);
    }
    @Test public void depositOptionsAreTheCacheLabels(){
        assertTrue(Native950CurrencyPouch.depositOption("Convert"));assertTrue(Native950CurrencyPouch.depositOption("Add to currency pouch"));
        assertTrue(Native950CurrencyPouch.depositOption("Add to Currency Pouch"));assertFalse(Native950CurrencyPouch.depositOption("Drop"));
    }
    @Test public void savedStateRoundTripsAndRejectsCorruption()throws Exception{
        Native950CurrencyPouch.State s=new Native950CurrencyPouch.State();s.balances.put(2066,1000L);s.balances.put(2285,5L);s.favourites[0]=2;s.favourites[7]=44;
        Native950CurrencyPouch.State back=Native950CurrencyPouch.decode(Native950CurrencyPouch.encode(s));
        assertEquals(Long.valueOf(1000),back.balances.get(2066));assertEquals(Long.valueOf(5),back.balances.get(2285));assertEquals(2,back.favourites[0]);assertEquals(44,back.favourites[7]);assertEquals(-1,back.favourites[3]);
        Native950CurrencyPouch.State owned=new Native950CurrencyPouch.State();owned.balances.put(18102,5L); // Dungeoneering tokens belong to their owner
        try{Native950CurrencyPouch.decode(Native950CurrencyPouch.encode(owned));fail("owner-backed balance accepted");}catch(java.io.IOException expected){}
        Native950CurrencyPouch.State over=new Native950CurrencyPouch.State();over.balances.put(2071,16001L); // Reaper points cap 16,000
        try{Native950CurrencyPouch.decode(Native950CurrencyPouch.encode(over));fail("over-cap balance accepted");}catch(java.io.IOException expected){}
        byte[] bytes=Native950CurrencyPouch.encode(s);bytes[0]=9;
        try{Native950CurrencyPouch.decode(bytes);fail("unknown version accepted");}catch(java.io.IOException expected){}
    }
    @Test public void duplicateFavouritesAndTrailingBytesAreRejected()throws Exception{
        Native950CurrencyPouch.State s=new Native950CurrencyPouch.State();s.favourites[0]=2;s.favourites[1]=2;
        try{Native950CurrencyPouch.decode(Native950CurrencyPouch.encode(s));fail("duplicate favourite accepted");}catch(java.io.IOException expected){}
        byte[] data=Native950CurrencyPouch.encode(new Native950CurrencyPouch.State());
        try{Native950CurrencyPouch.decode(java.util.Arrays.copyOf(data,data.length+1));fail("trailing byte accepted");}catch(java.io.IOException expected){}
    }
    @Test public void nativeOwnersCannotHaveNewShadowBalances(){
        for(int row:new int[]{2065,3580,6943})assertFalse(Native950CurrencyPouch.byRow(row).held());
        assertTrue(Native950CurrencyPouch.byObject(49430).inventory);
        assertTrue(Native950CurrencyPouch.byObject(13727).inventory);
        assertFalse(Native950CurrencyPouch.byObject(6529).inventory);
    }
    @Test public void premiumSaveEnforcesCombinedBondAndTokenCapacity()throws Exception{
        java.util.Map<Integer,Integer> values=new java.util.TreeMap<>();
        values.put(29492,250);values.put(29494,250);values.put(56018,123);
        assertEquals(values,Native950PremiumCurrencyPouch.decode(Native950PremiumCurrencyPouch.encode(values)));
        values.put(29494,251);
        try{Native950PremiumCurrencyPouch.encode(values);fail("combined bond cap ignored");}catch(IllegalArgumentException expected){}
        values.clear();for(int i=0;i<9;i++)values.put(Native950PremiumCurrencyPouch.TOKENS[i],1);
        try{Native950PremiumCurrencyPouch.encode(values);fail("ninth token slot accepted");}catch(IllegalArgumentException expected){}
        values.clear();values.put(995,1);
        try{Native950PremiumCurrencyPouch.encode(values);fail("arbitrary item accepted");}catch(IllegalArgumentException expected){}
    }
}

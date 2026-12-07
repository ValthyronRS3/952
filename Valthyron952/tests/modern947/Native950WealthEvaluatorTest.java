package com.rs.game.player.client;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class Native950WealthEvaluatorTest {
    @Test public void zerosStayUncolouredAndOtherAmountsUseTheCoinColour() {
        assertEquals("0", Native950WealthEvaluator.figure(0));
        assertFalse(Native950WealthEvaluator.figure(0).contains("col"));
        String small = Native950WealthEvaluator.figure(3_954);
        assertTrue(small.contains("3,954"));
        assertTrue(small.contains("FFFF00"));
        String worn = Native950WealthEvaluator.figure(42_101_308);
        assertTrue(worn.contains("42,101,308"));
        assertTrue(worn.contains("1EFF00"));
        String mid = Native950WealthEvaluator.figure(370_440);
        assertTrue(mid.contains("370,440"));
        assertTrue(mid.contains("FFFFFF"));
    }

    @Test public void coinStacksUseFaceValueAndTheTotalAddsEveryLine() {
        assertEquals(1, Native950WealthEvaluator.unitPrice(995, false));
        assertEquals(1_000_000_000L, Native950WealthEvaluator.unitPrice(54830, false));
        assertEquals(Native950Coins.MAX, Native950WealthEvaluator.scale(Native950Coins.MAX, 2));
        assertEquals(0, Native950WealthEvaluator.scale(100, 0));
        assertEquals(548_271_428L, Native950WealthEvaluator.sum(new long[] {
                0, 42_101_308, 319_539_316, 3_954, 370_440, 0, 158_378_195, 0, 0, 0, 0, 0, 27_878_215}));
    }
}

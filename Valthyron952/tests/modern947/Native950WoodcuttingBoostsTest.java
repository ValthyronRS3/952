package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure-logic cover for the RS3 wiki Woodcutting "Buffs" (high-chance multipliers floored one at a time, then the
 * familiar's invisible levels added to both chances). No cache is opened.
 */
public class Native950WoodcuttingBoostsTest {
    // The wiki's worked example: a yew (chance 6) with a 700-power hatchet has low 24 and high 75 (/256 units).
    static final int YEW = 60000, RATIO = 31250, POWER = 700;

    @Test public void noBuffsIsTheUnbuffedRoll() {
        for (int level = 1; level <= 120; level++)
            assertEquals(Native950WoodcuttingRates.roll(YEW, RATIO, POWER, level),
                    Native950WoodcuttingRates.roll(YEW, RATIO, POWER, level, new int[0], 0));
    }

    @Test public void wikiExampleEndpoints() {
        assertEquals(240000, Native950WoodcuttingRates.low(YEW, POWER));
        assertEquals(750000, Native950WoodcuttingRates.high(YEW, RATIO, POWER));
    }

    @Test public void highChanceMultipliersAffectOnlyHighAndFloorEachStep() {
        // Level 1 reads only the low chance, so a high-chance multiplier cannot change it.
        assertEquals(Native950WoodcuttingRates.roll(YEW, RATIO, POWER, 1),
                Native950WoodcuttingRates.roll(YEW, RATIO, POWER, 1, new int[]{1070}, 0));
        // Level 99 reads only the high chance: 750000 * 1.07 = 802500, then * 1.03 = 826575 (floored).
        assertEquals(802500, Native950WoodcuttingRates.roll(YEW, RATIO, POWER, 99, new int[]{1070}, 0));
        assertEquals(826575, Native950WoodcuttingRates.roll(YEW, RATIO, POWER, 99, new int[]{1070, 1030}, 0));
    }

    @Test public void beaverAddsTheWikiFamiliarChanceBuffToBothChances() {
        // high - low = 51 (/256 units): floor(10 * 51 / 98) = 5; floor(2 * 5 / 10) = 1 -> +1 to both chances.
        assertEquals(250000, Native950WoodcuttingRates.roll(YEW, RATIO, POWER, 1, new int[0], 2));
        assertEquals(760000, Native950WoodcuttingRates.roll(YEW, RATIO, POWER, 99, new int[0], 2));
        // A normal tree at bronze (low 64, high 200, spread 136): floor(1360/98)=13, floor(26/10)=2 -> +2.
        assertEquals(2000000 + 20000, Native950WoodcuttingRates.roll(640000, RATIO, 100, 99, new int[0], 2));
    }
}

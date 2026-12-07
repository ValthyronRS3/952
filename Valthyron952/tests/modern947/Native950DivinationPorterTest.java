package com.rs.game.player.client;

import org.junit.Test;

import static org.junit.Assert.*;

/** SKILLS11 divination: sign of the porter charges and the degradation/death portent tables against the RS3 wiki. */
public class Native950DivinationPorterTest {
    @Test public void porterTiersMatchWiki() {
        // "Sign of the porter" #Types of signs: charges 5/10/15/20/25/30/50.
        int[] charges = {5, 10, 15, 20, 25, 30, 50};
        int[] inactive = {29275, 29277, 29279, 29281, 29283, 29285, 51490};
        int[] active = {29276, 29278, 29280, 29282, 29284, 29286, 51491};
        assertEquals(7, Native950DivinationPorter.TIERS.length);
        for (int t = 0; t < 7; t++) {
            assertEquals(inactive[t], Native950DivinationPorter.TIERS[t][0]);
            assertEquals(active[t], Native950DivinationPorter.TIERS[t][1]);
            assertEquals(charges[t], Native950DivinationPorter.TIERS[t][2]);
        }
        assertEquals(156, Native950DivinationPorter.TAG);
    }

    @Test public void porterSaveValidation() {
        assertTrue(Native950DivinationPorter.validSaved(new byte[]{1, 0, 0, 5}));
        assertFalse(Native950DivinationPorter.validSaved(new byte[]{1, 0, 0, 6}));   // tier I holds 5
        assertTrue(Native950DivinationPorter.validSaved(new byte[]{1, 6, 0, 50}));
        assertFalse(Native950DivinationPorter.validSaved(new byte[]{1, 7, 0, 1}));   // no tier VIII
        assertFalse(Native950DivinationPorter.validSaved(new byte[]{1, 0, 0, 0}));   // spent signs are not stored
        assertFalse(Native950DivinationPorter.validSaved(new byte[]{2, 0, 0, 1}));
        assertFalse(Native950DivinationPorter.validSaved(null));
    }

    @Test public void porterItemListLoads() {
        java.util.Map<String, String> c = Native950DivinationPorter.categories();
        assertEquals("Woodcutting", c.get("logs"));
        assertEquals("Mining", c.get("copper ore"));
        assertEquals("Farming", c.get("grimy guam"));
        assertEquals("Archaeology", c.get("samite silk"));
        assertTrue(c.size() >= 300);
    }

    @Test public void degradationTableMatchesWiki() {
        // {id, heal, damage, Constitution, attuned Divination}
        int[][] expected = {{31321, 1610, 920, 93, 98}, {31317, 1200, 690, 93, 0}, {31320, 1540, 880, 88, 87}, {31315, 1155, 660, 88, 0},
                {31319, 1400, 800, 80, 77}, {31313, 1050, 600, 80, 0}};
        assertArrayEquals(expected, Native950DivinationPortents.DEGRADATION);
        assertEquals(15, Native950DivinationPortents.DEATH_HEAL_PERCENT);
        assertEquals(148, Native950DivinationPortents.reviveHeal(31322, 990));
        assertEquals(148, Native950DivinationPortents.reviveHeal(31324, 990));
        assertEquals(247, Native950DivinationPortents.reviveHeal(29290, 990));
    }
}

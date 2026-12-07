package com.rs.game.player.client;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static com.rs.game.player.client.Native950QLetThemEatPie.*;
import static org.junit.Assert.*;

/**
 * Let Them Eat Pie's pure rules without a cache: exactly the legal (stage, flags) rows (legalRow's DELIVERED rule needs the catalogue,
 * so the acceptance's malformed rows prove it), and the
 * stage values against the cache's own multi tables (every stage draws Kepple; Rolo until 20 - the eating stage, his chair from 25
 * when he is carted away; the bait barrel searchable through 13 and never after), and the range list's shape.
 */
public final class Native950QLetThemEatPieTest {
    private static final int[][] ROWS = {{0, 0}, {STARTED, 0}, {STARTED, HOPPER}, {STARTED, MILLED}, {SHELL, 0}, {POTATO, 0}, {POTATO, ASSEMBLED},
            {POTATO, ASSEMBLED | COOKED}, {BAKE, 0}, {BAKE, ASSEMBLED}, {BAKE, ASSEMBLED | COOKED}, {SPICES, 0}, {STOLEN, 0}, {STOLEN, SPICED},
            {SERVED, 0}, {EATING, 1}, {EATING, 2}, {EATING, 3}, {SEAL, CARTED}, {SEAL, 0}, {SEAL, SEAL_FOUND}, {SEAL, SEAL_FOUND | CHEST_OPEN},
            {LETTER, 0}, {TOLD, 0}, {COMPLETE, 0}, {COMPLETE, 1}, {COMPLETE, 2}, {COMPLETE, 3}, {COMPLETE, 4}, {COMPLETE, 5}};

    @Test public void exactlyTheLegalRows() {
        Native950QLetThemEatPie q = new Native950QLetThemEatPie();
        Set<Long> legal = new HashSet<>();
        for (int[] r : ROWS) legal.add(((long) r[0] << 32) | r[1]);
        for (int stage = 0; stage <= 64; stage++) for (int flags = 0; flags <= 64; flags++)
            assertEquals("row " + stage + "/" + flags, legal.contains(((long) stage << 32) | flags), q.legal(stage, flags));
        assertFalse("the DELIVERED bit is the framework's, never a quest flag", q.legal(COMPLETE, Native950QuestRewards.DELIVERED));
    }

    @Test public void stagesMatchTheCacheTables() {
        int[] stages = {0, STARTED, SHELL, POTATO, BAKE, SPICES, STOLEN, SERVED, EATING, SEAL, LETTER, TOLD, COMPLETE};
        for (int s : stages) {
            int kepple = form(KEPPLE_FORMS, s), rolo = form(ROLO_FORMS, s), barrel = form(BARREL_FORMS, s);
            assertEquals("Kepple at " + s, s >= SEAL ? KEPPLE_AFTER : KEPPLE, kepple);
            assertEquals("Rolo at " + s, s >= SEAL ? CHAIR : ROLO, rolo);
            assertEquals("barrel at " + s, s >= STARTED && s <= STOLEN ? BARREL_SEARCH : BARREL_INERT, barrel);
        }
        assertEquals(42, KEPPLE_FORMS.length);
        assertEquals("a value past the table takes the last entry", CHAIR, form(ROLO_FORMS, 63));
    }

    @Test public void rangesAreSortedAndIncludeThePubOvens() {
        for (int i = 1; i < RANGES.length; i++) assertTrue("RANGES ascending (binarySearch) at " + i, RANGES[i - 1] < RANGES[i]);
        assertTrue(java.util.Arrays.binarySearch(RANGES, OVEN) >= 0);
        assertTrue(java.util.Arrays.binarySearch(RANGES, OVEN_WEST) >= 0);
        assertEquals(194, RANGES.length);
    }

    @Test public void rewardsAreTheWikis() {
        Native950QuestRewards.Reward full = fullReward(), xp = xpReward();
        assertEquals(6, full.items.length);
        int pies = 0; for (com.rs.game.item.Item i : full.items) if (i.getId() == MEAT_PIE && i.getAmount() == 1) pies++;
        assertEquals(PIES, pies);
        assertEquals(REWARD_SPICES, full.items[0].getId());
        assertArrayEquals(new double[]{100, 150}, full.xp, 0.0);
        assertEquals(0, xp.items.length);
        assertArrayEquals(full.skills, xp.skills);
    }

    /** "With potatoes growing in the nearby patch": a live potato crop in the Taverley potato patch (66572), nothing else. */
    @Test public void potatoCropOnlyInTheTaverleyPatch() {
        long t = 1_700_000_000_000L;
        Native950Farming.Plot taverley = new Native950Farming.Plot(POTATO_PATCH, 2890, 3467, 0, POTATO_SEED, t, true, 0, 3);
        Native950Farming.Plot catherby = new Native950Farming.Plot(8552, 2805, 3466, 0, POTATO_SEED, t, true, 0, 3);
        Native950Farming.Plot onion = new Native950Farming.Plot(POTATO_PATCH, 2890, 3467, 0, 5319, t, true, 0, 3);
        Native950Farming.Plot dead = new Native950Farming.Plot(POTATO_PATCH, 2890, 3467, 0, POTATO_SEED, t, true, 0, 3, Native950Farming.DEAD, 0L);
        Native950Farming.Plot raked = new Native950Farming.Plot(POTATO_PATCH, 2890, 3467, 0, 0, 0L, true, 0, 0);
        assertTrue(potatoesGrowing(java.util.Arrays.asList(catherby, taverley)));
        assertFalse(potatoesGrowing(java.util.Arrays.asList(catherby, onion, dead, raked)));
        assertFalse(potatoesGrowing(java.util.Collections.<Native950Farming.Plot>emptyList()));
        assertFalse(potatoesGrowing((java.util.List<Native950Farming.Plot>) null));
    }
}

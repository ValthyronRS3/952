package com.rs.game.player.client;

import static org.junit.Assert.*;

import org.junit.Test;

/** SKILLS15 hunter: pure formulas and tables (wiki Magical wheat, Imp defender, Skilling success chance; trigger-loc map). */
public class Native950HunterSkills15Test {
    @Test public void wheatPushCascade() {
        // Mod Ash: "First roll for fast: 0% at level 1, 39% at level 99. If that fails, roll for medium: 4% at level 1, 100% at level 99."
        assertEquals(0, Native950HunterChance.interpolate(0, 100, 1));
        assertEquals(100, Native950HunterChance.interpolate(0, 100, 99)); // 100/256 = 39%
        assertEquals(10, Native950HunterChance.interpolate(10, 256, 1)); // 10/256 = 4%
        assertEquals(256, Native950HunterChance.interpolate(10, 256, 99)); // 100%
        assertEquals(2, Native950HunterSkills15PuroPuro.pushResult(1, b -> 255));
        assertEquals(1, Native950HunterSkills15PuroPuro.pushResult(1, b -> 9));
        assertEquals(0, Native950HunterSkills15PuroPuro.pushResult(99, b -> 99));
        assertEquals(1, Native950HunterSkills15PuroPuro.pushResult(99, b -> 100));
        assertArrayEquals(new int[]{6, 8, 10}, Native950HunterSkills15PuroPuro.PUSH_TICKS);
        assertArrayEquals(new double[]{4, 2, 0}, Native950HunterSkills15PuroPuro.PUSH_XP, 0);
        assertEquals("You use your strength to push through the wheat in the most efficient fashion.", Native950HunterSkills15PuroPuro.PUSH_TEXT[0]);
        assertEquals("You use your strength to push through the wheat.", Native950HunterSkills15PuroPuro.PUSH_TEXT[1]);
        assertEquals("You push through the wheat. It's hard work, though.", Native950HunterSkills15PuroPuro.PUSH_TEXT[2]);
    }

    @Test public void impDefenderChart() {
        // wiki Imp defender: base low 80 high 230; imp repellent low 177 high 252 ("(0.5 + ((80+20)/255)*0.5)*255").
        assertEquals(80, Native950HunterChance.interpolate(80, 230, 1));
        assertEquals(230, Native950HunterChance.interpolate(80, 230, 99));
        assertEquals(177, Native950HunterChance.interpolate(177, 252, 1));
        assertEquals(252, Native950HunterChance.interpolate(177, 252, 99));
        assertEquals(200, Native950HunterSkills15PuroPuro.IMMUNE_TICKS); // 2 minutes
        assertEquals(100, Native950HunterSkills15PuroPuro.REPELLENT_IMMUNE_TICKS); // 1 minute
        assertEquals(32, Native950HunterSkills15PuroPuro.DEFENDER_PINS.length);
    }

    @Test public void exchangeRecipesMatchInterfaceTooltips() {
        // interface 540: "Exchange Baby x 3, Young x 2, Gourmet x 1 for Imp repellent x 1." etc.
        int[][][] r = Native950HunterSkills15PuroPuro.RECIPES;
        assertArrayEquals(new int[]{11238, 3}, r[0][0]); assertArrayEquals(new int[]{11240, 2}, r[0][1]); assertArrayEquals(new int[]{11242, 1}, r[0][2]);
        assertArrayEquals(new int[]{11242, 3}, r[1][0]); assertArrayEquals(new int[]{11244, 2}, r[1][1]); assertArrayEquals(new int[]{11246, 1}, r[1][2]);
        assertArrayEquals(new int[]{11246, 3}, r[2][0]); assertArrayEquals(new int[]{11248, 2}, r[2][1]); assertArrayEquals(new int[]{11250, 1}, r[2][2]);
        assertArrayEquals(new int[]{11262, 1}, Native950HunterSkills15PuroPuro.PRODUCTS[0]);
        assertArrayEquals(new int[]{11259, 1}, Native950HunterSkills15PuroPuro.PRODUCTS[1]);
        assertArrayEquals(new int[]{11258, 1}, Native950HunterSkills15PuroPuro.PRODUCTS[2]);
        assertArrayEquals(new int[]{11260, 3}, Native950HunterSkills15PuroPuro.PRODUCTS[3]);
    }

    @Test public void areaMusic() {
        assertEquals("Impetuous", Native950HunterSkills15.areaMusic((40 << 8) | 67));
        assertEquals("Impetuous", Native950HunterSkills15.areaMusic((39 << 8) | 66));
        assertEquals("Ice Day for Penguins", Native950HunterSkills15.areaMusic(10814));
        assertNull(Native950HunterSkills15.areaMusic(9541)); // Zanaris keeps its own
    }

    @Test public void penguinPinsAndFloes() {
        assertEquals(38, Native950HunterSkills15Penguins.PINS.length);
        for (int[] p : Native950HunterSkills15Penguins.PINS) assertTrue(p[0] >= 8690 && p[0] <= 8692);
        assertEquals(14, Native950HunterSkills15Penguins.STONES.length);
        assertArrayEquals(new int[]{2673, 4004}, Native950HunterSkills15Penguins.STONES[0]);
        assertArrayEquals(new int[]{2692, 4010}, Native950HunterSkills15Penguins.STONES[13]);
    }
}

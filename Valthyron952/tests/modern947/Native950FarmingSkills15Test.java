package com.rs.game.player.client;

import org.junit.Test;

import static org.junit.Assert.*;

/** SKILLS15 Farming pure formulas: the raking and seed-salvage skilling chances and the version-5 plot flag mask. */
public class Native950FarmingSkills15Test {
    /** [[Weeds]] "Raking patch chance" low 180 / high 255 through [[Module:Skilling success chart]] (stat_random * 10000 / 2550001). */
    @Test public void rakingChanceFollowsTheJagexPair() {
        assertEquals(180, Native950Farming.statRandom(180, 255, 1));
        assertEquals(255, Native950Farming.statRandom(180, 255, 99));
        assertTrue(Native950FarmingSkills15.rakeSucceeds(1, b -> 1799999));
        assertFalse(Native950FarmingSkills15.rakeSucceeds(1, b -> 1800000));
        assertTrue(Native950FarmingSkills15.rakeSucceeds(99, b -> 2549999));
        assertFalse(Native950FarmingSkills15.rakeSucceeds(99, b -> 2550000));
        assertTrue(Native950FarmingSkills15.rakeSucceeds(120, b -> 2549999)); // StatRandom uses min(level, 99)
    }
    /** {{Seed salvaging success}}: low 64 / high 191. */
    @Test public void salvageChanceFollowsTheJagexPair() {
        assertEquals(64, Native950Farming.statRandom(64, 191, 1));
        assertEquals(191, Native950Farming.statRandom(64, 191, 99));
        assertTrue(Native950FarmingSkills15.rolls(1, 64, 191, b -> 639999));
        assertFalse(Native950FarmingSkills15.rolls(1, 64, 191, b -> 640000));
    }
    /** Plant Power (bits 23-25) and the vine frame (bit 26) survive the version-5 Farming block; bit 27 still fails closed. */
    @Test public void versionFiveFlagsKeepPlantPowerAndFrame() {
        int power = Native950Farming.LIVES | (4 << 23) | (2 << 13), frame = Native950FarmingSkills15.FRAME;
        Native950SkillProgress.V5 v5 = Native950SkillProgress.V5.create().farmingPlots(new int[]{power, frame, 1 << 27}, new long[]{5L, 6L, 7L});
        assertArrayEquals(new int[]{power, frame, 0}, v5.farmingFlags);
        assertArrayEquals(new long[]{5L, 6L, 0L}, v5.farmingCycleAt);
    }
    /** [[Vine frame]]: only grapevines need the frame; the empty frame is hops morph 64 and keeps the patch weed-free. */
    @Test public void vineFramePlotRules() {
        assertTrue(Native950FarmingSkills15.needsFrame(58882) && Native950FarmingSkills15.needsFrame(28264));
        assertFalse(Native950FarmingSkills15.needsFrame(28263) || Native950FarmingSkills15.needsFrame(5305));
        Native950Farming.Plot framed = new Native950Farming.Plot(8173, 2575, 3103, 0, 0, 0, true, 0, 0, Native950FarmingSkills15.FRAME, 1L);
        assertTrue(Native950Farming.valid(framed));
        assertEquals(64, framed.value());
        assertEquals(0, framed.weeds());
        assertFalse(Native950Farming.valid(new Native950Farming.Plot(8550, 3050, 3307, 0, 0, 0, true, 0, 0, Native950FarmingSkills15.FRAME, 1L)));
        assertNotNull(Native950FarmingSkills15.frameRefusal(new Native950Farming.Plot(8173, 2575, 3103, 0, 0, 0, true, 0, 0, 0, 1L), 58882));
        assertNull(Native950FarmingSkills15.frameRefusal(framed, 58882));
        assertNotNull(Native950FarmingSkills15.frameRefusal(framed, 5305));
    }
}

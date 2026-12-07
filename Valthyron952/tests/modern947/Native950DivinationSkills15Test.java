package com.rs.game.player.client;

import com.rs.game.player.actions.divination.DivinationHarvest;
import com.rs.game.player.actions.divination.WispInfo;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * SKILLS15 divination: pure formulas and tables against the RS3 wiki (fetched 4 Oct 2026): Divination#Update history (Early-Game
 * Rebalance 16 Feb 2026 "+5% success"; Mid-Game Rebalance 20 Jul 2026 "+4.0 / 3.0 / 2.0 / 1.0 / 1.0 / 0.6 / 0.5%"),
 * Divination training ("1/25 chance of spawning a chronicle fragment"), Skillchompa ("Skillchompa tiers"), the scrimshaw pages,
 * Divination#Critical chance ("At 150% ... one enriched memory and a 50% chance to get another"), Divination#Harvesting (the
 * spring bar "will begin at 50% filled"), the wiki recipe Bucket ticks and the area music fields.
 */
public class Native950DivinationSkills15Test {
    @Test public void publishedRebalanceSuccessDeltasPerTier() {
        double[] expected = {5, 5, 5, 5, 5, 4, 3, 2, 1, 1, 0.6, 0.5, 0};
        WispInfo[] order = {WispInfo.PALE, WispInfo.FLICKERING, WispInfo.BRIGHT, WispInfo.GLOWING, WispInfo.SPARKLING, WispInfo.GLEAMING,
                WispInfo.VIBRANT, WispInfo.LUSTROUS, WispInfo.BRILLIANT, WispInfo.RADIANT, WispInfo.LUMINOUS, WispInfo.INCANDESCENT, WispInfo.ELDER};
        for (int i = 0; i < order.length; i++) assertEquals(order[i].name(), expected[i], DivinationHarvest.rebalanceSuccessDelta(order[i]), 1e-9);
        // The success chance stays below 100% ("a good but not 100% chance").
        for (WispInfo w : WispInfo.values()) assertTrue(DivinationHarvest.ordinaryMemoryChance(120, w) < 100);
    }
    @Test public void chronicleRateIsOneInTwentyFive() {
        assertEquals(25, Native950Divination.CHRONICLE_SPAWN_ODDS);
    }
    @Test public void fractionalCriticalChanceFollowsTheWikiRule() {
        assertEquals(1, DivinationHarvest.enrichedMemories(150.0, 0.6));   // 150%: one, and 50% for another (roll 0.6 misses)
        assertEquals(2, DivinationHarvest.enrichedMemories(150.0, 0.49));
        assertEquals(2, DivinationHarvest.enrichedMemories(220.0, 0.3));   // 220%: two and a 20% chance
        assertEquals(3, DivinationHarvest.enrichedMemories(220.0, 0.19));
        assertEquals(1, DivinationHarvest.enrichedMemories(57.5, 0.57));   // crystal skillchompa's .5 counts
        assertEquals(0, DivinationHarvest.enrichedMemories(57.5, 0.58));
        assertEquals(0, DivinationHarvest.enrichedMemories(0.0, 0.0));
    }
    @Test public void skillchompaTiersMatchTheWikiTable() {
        assertArrayEquals(new int[]{31595, 31596, 31597, 31598, 40995}, Native950DivinationSkills15.CHOMPAS);
        assertArrayEquals(new int[]{31, 41, 51, 61, 71}, Native950DivinationSkills15.CHOMPA_LEVEL);
        assertArrayEquals(new double[]{3, 6, 10, 15, 22.5}, Native950DivinationSkills15.CHOMPA_CRIT, 1e-9);
    }
    @Test public void scrimshawRowsMatchTheWikiPages() {
        // {fresh, worn, percent, Divination level, ticks (3 h / 4 h), kind}
        int[][] rows = Native950DivinationSkills15.SCRIMSHAWS;
        assertArrayEquals(new int[]{38823, 38825, 15, 70, 18000, 0}, rows[0]);
        assertArrayEquals(new int[]{38827, 38826, 20, 80, 24000, 0}, rows[1]);
        assertArrayEquals(new int[]{38828, 38830, 15, 80, 18000, 1}, rows[2]);
        assertArrayEquals(new int[]{38832, 38831, 20, 80, 24000, 1}, rows[3]);
        assertEquals(18000, 3 * 60 * 60 * 1000 / 600);
        assertEquals(24000, 4 * 60 * 60 * 1000 / 600);
    }
    @Test public void springBarStartsHalfFull() {
        assertEquals(120_000L, Native950DivinationSkills15.SPRING_BAR_FULL_MS);
        assertEquals(60_000L * 100 / Native950DivinationSkills15.SPRING_BAR_FULL_MS, 50);
        Native950DivinationSkills15.SpringBar bar = new Native950DivinationSkills15.SpringBar(50, false);
        assertEquals(49, bar.getType());
        assertEquals(127, bar.getPercentage());
        assertTrue(new Native950DivinationSkills15.SpringBar(0, true).isRemoval());
    }
    @Test public void weaveTicksComeFromTheWikiBucket() {
        assertEquals(10, Native950DivinationProducts.weaveTicks(29373)); // Boon of flickering energy
        assertEquals(1, Native950DivinationProducts.weaveTicks(15005));  // Inferior locator
        assertEquals(3, Native950DivinationProducts.weaveTicks(440));    // Iron ore transmutation
        assertEquals(4, Native950DivinationProducts.weaveTicks(29239));  // Portent of restoration I
        assertEquals(Native950DivinationProducts.WEAVE_DELAY, Native950DivinationProducts.weaveTicks(1));
        assertEquals(21248, Native950DivinationProducts.WEAVE_ANIMATION);
        assertEquals(4249, Native950DivinationProducts.WEAVE_SPOT);
    }
    @Test public void areaMusicNamesTheWikiTracks() {
        assertEquals("Hall of Memories", Native950DivinationSkills15.areaMusic(8846));
        assertEquals("Invaders Must Die II", Native950DivinationSkills15.areaMusic(23130));
        assertEquals("The Elder Halls", Native950DivinationSkills15.areaMusic(16994));
        assertNull(Native950DivinationSkills15.areaMusic(12850));
    }
    @Test public void transcriptLinesAreVerbatim() {
        assertEquals("To use a crater, you will need some memories. These can be gathered from nearby wisps.", Native950DivinationSkills15.NO_MEMORIES);
        assertEquals("To empower a crater, you will need some chronicles. These can be captured while gathering from nearby wisps.", Native950DivinationSkills15.NO_CHRONICLES);
    }
}

package com.rs.game.player.client;

import org.junit.Test;

import static org.junit.Assert.*;

/** SKILLS15 mining: pure formulas and tables of the pass (no cache needed). */
public class Native950MiningSkills15Test {

    @Test
    public void newRockRowsMatchTheirInfoboxes() {
        Native950MiningData.Rock haven = Native950MiningData.rockByKey("havensilver");
        assertEquals(1, haven.level); assertEquals(40, haven.durability); assertEquals(0, haven.hardness); assertEquals(0.66, haven.xpMultiplier, 1e-9); assertEquals(60295, haven.outputItem);
        Native950MiningData.Rock crystal = Native950MiningData.rockByKey("solid_crystal");
        assertEquals(75, crystal.level); assertEquals(800, crystal.durability); assertEquals(105, crystal.hardness); assertEquals(0.80, crystal.xpMultiplier, 1e-9); assertEquals(35442, crystal.outputItem);
        Native950MiningData.Rock meteorite = Native950MiningData.rockByKey("meteorite");
        assertEquals(85, meteorite.level); assertEquals(600, meteorite.durability); assertEquals(125, meteorite.hardness); assertEquals(0.94, meteorite.xpMultiplier, 1e-9); assertEquals(59757, meteorite.outputItem);
        Native950MiningData.Rock guard = Native950MiningData.rockByKey("moulding_guard");
        assertEquals(88, guard.level); assertEquals(1800, guard.durability); assertEquals(140, guard.hardness); assertEquals(0.82, guard.xpMultiplier, 1e-9); assertEquals(52317, guard.outputItem);
        Native950MiningData.Rock crust = Native950MiningData.rockByKey("crust");
        assertEquals(68, crust.level); assertEquals(65000, crust.durability); assertEquals(105, crust.hardness); assertEquals(0.78, crust.xpMultiplier, 1e-9);
        assertTrue(crust.noOutput); assertEquals(-1, crust.outputItem);
        for (Native950MiningData.Rock r : new Native950MiningData.Rock[]{haven, crystal, meteorite, guard, crust}) {
            assertFalse(r.key, r.core); assertFalse(r.key, r.rockertunity); assertTrue(r.key, r.staminaDrain);
            assertEquals(r.key, '-', r.geodeType); assertEquals(r.key, 0.10, r.criticalChance(1), 1e-9);
        }
    }

    @Test
    public void enrichedGuardIsBuiltById() {
        Native950MiningData.Rock regular = Native950MiningData.rockByKey("moulding_guard");
        for (int id : new int[]{121760, 121763, 121766, 121769}) {
            Native950MiningData.Rock enriched = Native950MiningSkills15.variant(id, regular);
            assertEquals(92, enriched.level); assertEquals(1900, enriched.durability); assertEquals(225, enriched.hardness);
            assertEquals(0.84, enriched.xpMultiplier, 1e-9); assertEquals(52319, enriched.outputItem);
        }
        for (int id : new int[]{121759, 121762, 121765, 121768}) assertSame(regular, Native950MiningSkills15.variant(id, regular));
        assertEquals(121759, Native950MiningSkills15.guardRegular(121758));
        assertEquals(121768, Native950MiningSkills15.guardRegular(121769));
        assertEquals(150, Native950MiningSkills15.ENRICHED_TICKS); // "Enriched nodes now remain active for 90 seconds"
    }

    @Test
    public void sealedClueRatesAreTheRockPagesOver22500000() {
        // copper: easy 70/225,000 then medium 30/225,000
        assertEquals(42006, Native950MiningSkills15.clueFor("copper", 0));
        assertEquals(42006, Native950MiningSkills15.clueFor("copper", 6999));
        assertEquals(42007, Native950MiningSkills15.clueFor("copper", 7000));
        assertEquals(42007, Native950MiningSkills15.clueFor("copper", 9999));
        assertEquals(-1, Native950MiningSkills15.clueFor("copper", 10000));
        // runite 50/40/10 per 225,000
        assertEquals(42008, Native950MiningSkills15.clueFor("runite", 9000));
        assertEquals(-1, Native950MiningSkills15.clueFor("runite", 10000));
        // primal/platinum: hard 60/225,000, elite 3,960 and master 40 per 22,500,000
        assertEquals(42008, Native950MiningSkills15.clueFor("platinum", 5999));
        assertEquals(42009, Native950MiningSkills15.clueFor("platinum", 6000));
        assertEquals(42009, Native950MiningSkills15.clueFor("platinum", 9959));
        assertEquals(42010, Native950MiningSkills15.clueFor("novite", 9960));
        assertEquals(42010, Native950MiningSkills15.clueFor("novite", 9999));
        assertEquals(-1, Native950MiningSkills15.clueFor("novite", 10000));
        // pages that list no clue rows roll nothing
        assertEquals(-1, Native950MiningSkills15.clueFor("necrite", 0));
        assertEquals(-1, Native950MiningSkills15.clueFor("gold", 0));
    }

    @Test
    public void lavaFlowSegmentsAndExperienceScale() {
        assertEquals(0, Native950MiningLavaFlow.channel(2187)); assertEquals(0, Native950MiningLavaFlow.channel(2189));
        assertEquals(1, Native950MiningLavaFlow.channel(2195)); assertEquals(2, Native950MiningLavaFlow.channel(2202)); assertEquals(3, Native950MiningLavaFlow.channel(2210));
        assertEquals(0, Native950MiningLavaFlow.segment(5633)); assertEquals(0, Native950MiningLavaFlow.segment(5638));
        assertEquals(1, Native950MiningLavaFlow.segment(5641)); assertEquals(7, Native950MiningLavaFlow.segment(5694));
        int savedC = Native950MiningLavaFlow.blockedChannel, savedS = Native950MiningLavaFlow.blockedSegment;
        try {
            Native950MiningLavaFlow.blockedChannel = 1; Native950MiningLavaFlow.blockedSegment = 4;
            // wiki "Finding the blockage": blockage 5 -> segment 5 at 50%, segment 4 at 60%
            assertEquals(50, Native950MiningLavaFlow.flow(1, 4)); assertEquals(60, Native950MiningLavaFlow.flow(1, 3));
            assertEquals(90, Native950MiningLavaFlow.flow(1, 0)); assertEquals(80, Native950MiningLavaFlow.flow(1, 7));
            assertEquals(100, Native950MiningLavaFlow.flow(0, 4)); assertEquals(100, Native950MiningLavaFlow.flow(3, 4));
            assertEquals(1.0, (150 - Native950MiningLavaFlow.flow(1, 4)) / 100.0, 1e-9); // 50% flow: 100 per cut
            assertEquals(0.5, (150 - Native950MiningLavaFlow.flow(0, 0)) / 100.0, 1e-9); // 100% flow: 50 per cut
            assertEquals('B', Native950MiningLavaFlow.channelLetter(1));
        } finally { Native950MiningLavaFlow.blockedChannel = savedC; Native950MiningLavaFlow.blockedSegment = savedS; }
    }

    @Test
    public void boilerExperienceIs150LMinus7500() {
        assertEquals(3000, Native950MiningLavaFlowBoilers.experience(70));
        assertEquals(6000, Native950MiningLavaFlowBoilers.experience(90));
    }

    @Test
    public void gildingPairsAndSuitOrder() {
        assertEquals(20780, Native950MiningLavaFlow.gilded(1265)); assertEquals(20786, Native950MiningLavaFlow.gilded(15259));
        assertEquals(45467, Native950MiningLavaFlow.ungilded(20782)); assertEquals(-1, Native950MiningLavaFlow.gilded(32646)); // crystal cannot be gilded
        assertArrayEquals(new int[]{20788}, Native950MiningLavaFlow.SUIT[0]); // boots first
        assertArrayEquals(new int[]{20791}, Native950MiningLavaFlow.SUIT[4]); // top last
    }

    @Test
    public void prospectTextHasTheTooltipFields() {
        String text = Native950Mining.prospectText("Runite rock", Native950MiningData.rockByKey("runite"));
        assertEquals("This is a Runite rock. Level requirement : <col=ff981f>50</col>, Hitpoints : <col=ff981f>600</col>, Hardness : <col=ff981f>75</col>, XP Multiplier : <col=ff981f>76</col>", text);
    }

    @Test
    public void questGatesNameTheWikiQuests() {
        assertEquals("King of the Dwarves", Native950MiningSkills15.questFor(Native950MiningData.rockByKey("crust")));
        assertEquals("The Light Within", Native950MiningSkills15.questFor(Native950MiningData.rockByKey("solid_crystal")));
        assertEquals("Stellar Born", Native950MiningSkills15.questFor(Native950MiningData.rockByKey("meteorite")));
        assertEquals("Hearts of Sanguine", Native950MiningSkills15.questFor(Native950MiningData.rockByKey("havensilver")));
        assertNull(Native950MiningSkills15.questFor(Native950MiningData.rockByKey("copper")));
    }
}

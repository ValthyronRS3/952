package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** Current Wiki/cache regression cases omitted by the older family-only import. */
public final class Native950SlayerCatalog120Test {
    @Test public void currentCacheFamiliesCarryExactWikiLevelsAndExperience() {
        assertEquals("Sanguine werewolves", Native950SlayerAssets.categoryName(196));
        assertEquals("Ravenous strigoi", Native950SlayerAssets.categoryName(197));
        assertEquals(196, Native950SlayerAssets.categoryOf(32902, null));
        assertEquals(197, Native950SlayerAssets.categoryOf(32904, null));
        assertEquals(104, Native950SlayerAssets.slayerLevel(32904));
        assertEquals(4549.0, Native950SlayerAssets.baseXp(32904), 0.0001);
        assertEquals(1877.5, Native950SlayerAssets.baseXp(32902), 0.0001);
    }

    @Test public void missingCacheFamilyDoesNotLoseDocumentedTaskAndXp() {
        assertEquals(18, Native950SlayerAssets.categoryOf(5473, null));
        assertEquals(24.8, Native950SlayerAssets.baseXp(5473), 0.0001);
        assertEquals(41.5, Native950SlayerAssets.baseXp(5474), 0.0001);
        assertEquals(124.2, Native950SlayerAssets.baseXp(5475), 0.0001);
        assertEquals(160, Native950SlayerAssets.categoryOf(13761, null));
        assertEquals(99, Native950SlayerAssets.slayerLevel(13761));
        assertTrue(Native950SlayerTaskCredit.credits(175, 13761));
        assertTrue(Native950SlayerTaskCredit.credits(191, 20744));
        assertTrue(Native950SlayerTaskCredit.credits(191, 20745));
    }

    @Test public void undocumentedExperienceAndAssignmentWeightsAreNotInvented() {
        for (int id : new int[] {32853, 32854, 32903}) {
            assertNotNull(Native950SlayerAssets.monster(id));
            assertEquals(0.0, Native950SlayerAssets.baseXp(id), 0.0);
        }
        // The current Wiki modules list these tasks with weight zero.
        for (int master : new int[] {9085, 20112, 26558}) {
            assertNull(Native950SlayerAssets.assignment(master, 196));
            assertNull(Native950SlayerAssets.assignment(master, 197));
        }
    }

    @Test public void catalogRequirementsRemainWithinTheRealSlayerRange() {
        for (Native950SlayerAssets.Monster monster : Native950SlayerAssets.monsters().values()) {
            assertTrue("level for " + monster.npcId, monster.slayerLevel >= 1 && monster.slayerLevel <= 120);
            assertTrue("family for " + monster.npcId, Native950SlayerAssets.isCategory(monster.categoryId));
            assertTrue("XP for " + monster.npcId, monster.baseXpTimes10 >= 0);
        }
        assertEquals(115, Native950SlayerAssets.slayerLevel(28783));
        assertEquals(117, Native950SlayerAssets.slayerLevel(24605));
        assertEquals("Celestial dragons have no Slayer gate; legacy level 90 must not override the Wiki", 1,
                Native950Slayer.requiredLevel(19109, "Celestial dragon"));
    }

    @Test public void nonassignableEncountersReceiveLevelGatesWithoutTasksOrXp() {
        int[][] gates = {{3409,59},{3412,59},{3943,40},{4890,30},{8549,51},{13603,61},
                         {16685,25},{16689,50},{16693,75},{16960,68},{16961,63},{16962,83},
                         {20097,25},{20098,50},{20099,75},{23075,96}};
        for (int[] gate : gates) {
            assertEquals("Slayer level for " + gate[0], gate[1], Native950SlayerAssets.slayerLevel(gate[0]));
            assertEquals("attack gate for " + gate[0], gate[1], Native950Slayer.requiredLevel(gate[0], ""));
            assertEquals(0, Native950SlayerAssets.categoryOf(gate[0], null));
            assertEquals(0.0, Native950SlayerAssets.baseXp(gate[0]), 0.0);
        }
        assertEquals(41, Native950SlayerAssets.slayerLevel(10698));
        assertEquals(0.0, Native950SlayerAssets.baseXp(10698), 0.0);
        assertTrue(Native950SlayerTaskCredit.credits(4, 10698));
        assertEquals(0, Native950SlayerAssets.slayerLevel(100000));
    }
}

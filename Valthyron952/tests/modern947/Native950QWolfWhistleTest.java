package com.rs.game.player.client;

import org.junit.Test;

import static com.rs.game.player.client.Native950QWolfWhistle.*;
import static org.junit.Assert.*;

/** Wolf Whistle's pure rules (no cache): the legal rows, the stage order, the flag budget, the troll cave rows. */
public final class Native950QWolfWhistleTest {
    private final Native950QWolfWhistle quest = new Native950QWolfWhistle();

    @Test public void stagesAreMonotonicInsideTheCacheRange() {
        int[] order = {STARTED, MET_SCALECTRIX, GATHERING, ENCHANTED, POUCH_MADE, POUCH_APPROVED, TROLLS_ROUTED, COMPLETE};
        assertEquals("the cache's started value", 5, STARTED);
        assertEquals("the cache's completed value", 35, COMPLETE);
        for (int i = 1; i < order.length; i++) assertTrue(order[i - 1] < order[i]);
        for (int s : order) assertTrue("varbit 12334 is six bits wide", s >= 0 && s < 64);
    }

    @Test public void everyWrittenRowIsLegalAndNothingElse() {
        assertTrue(quest.legal(0, 0));
        for (int s : new int[]{STARTED, MET_SCALECTRIX, ENCHANTED, POUCH_MADE, POUCH_APPROVED, TROLLS_ROUTED}) {
            assertTrue(quest.legal(s, 0));
            for (int f = 1; f < 64; f++) assertFalse(s + "/" + f, quest.legal(s, f));
        }
        for (int f = 0; f <= GATHER_MASK; f++) assertTrue("gathering flags " + f, quest.legal(GATHERING, f));
        assertFalse(quest.legal(GATHERING, CHARMS_GIVEN));
        assertTrue(quest.legal(COMPLETE, 0));
        assertTrue(quest.legal(COMPLETE, CHARMS_GIVEN));
        assertFalse(quest.legal(COMPLETE, POUCH_FOUND));
        for (int s = 1; s < 64; s++) {
            boolean used = s == STARTED || s == MET_SCALECTRIX || s == GATHERING || s == ENCHANTED || s == POUCH_MADE || s == POUCH_APPROVED || s == TROLLS_ROUTED || s == COMPLETE;
            if (!used) assertFalse("unused stage " + s, quest.legal(s, 0));
        }
    }

    @Test public void flagsStayBelowTheFrameworkBit() {
        assertEquals(0, (GATHER_MASK | CHARMS_GIVEN) & ~((1 << 30) - 1));
        assertEquals(0, GATHER_MASK & CHARMS_GIVEN);
        assertEquals(GATHER_MASK, POUCH_FOUND | MEAT_GIVEN | AMULET_TAKEN | RARE_GIVEN);
        int[] completed = quest.completedState();
        assertEquals(COMPLETE, completed[0]);
        assertTrue("completedState is a legal completed row", quest.legal(completed[0], completed[1] & ~Native950QuestRewards.DELIVERED));
    }

    /** RS3 wiki "Wolf Whistle" Rewards (read 23 Sep 2026): a 276 XP Summoning lamp and 275 gold charms. */
    @Test public void rewardAmountsAreTheWikis() {
        assertEquals(275, GOLD_CHARMS);
        assertEquals(276, LAMP_XP);
        assertEquals("the ordinary obelisk infusion's sequence", Native950Summoning.ANIMATION, INFUSE_ANIMATION);
    }

    @Test public void onlyTheFiveQuestItemsAreQuestItems() {
        for (int id : new int[]{AMULET, HARE_MEAT, EMBROIDERED_POUCH, RARE_ITEMS, WOLPERTINGER_POUCH}) assertTrue(id + "", questItem(id));
        for (int id : new int[]{AMULET - 1, WOLPERTINGER_POUCH + 1, LAMP, GOLD_CHARM}) assertFalse(id + "", questItem(id));
    }

    @Test public void caveTrollRowsNeverHideEachOther() {
        assertEquals(7, CAVE_TROLLS.length);
        for (int i = 0; i < CAVE_TROLLS.length; i++) for (int j = i + 1; j < CAVE_TROLLS.length; j++) {
            int d = Math.max(Math.abs(CAVE_TROLLS[i][1] - CAVE_TROLLS[j][1]), Math.abs(CAVE_TROLLS[i][2] - CAVE_TROLLS[j][2]));
            assertTrue("distinct tiles", d > 0);
            // a same-id row is skipped when that id stands within the dedupe radius (3); a troll wanders at most 2
            if (CAVE_TROLLS[i][0] == CAVE_TROLLS[j][0]) assertTrue("same-id rows " + i + "," + j + " are " + d + " apart", d > 3 + 2);
        }
    }
}

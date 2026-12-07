package com.rs.game.player.client;

import org.junit.Test;

import java.util.List;

import static com.rs.game.player.client.Native950QJunglePotion.*;
import static org.junit.Assert.*;

/** Jungle Potion's pure rules (no cache): the legal rows, the herb chain and the journal. */
public class Native950QJunglePotionTest {
    private final Native950QJunglePotion quest = new Native950QJunglePotion();

    @Test public void legalRowsAreTheStagesZeroToTwelveWithoutFlags() {
        for (int stage = 0; stage <= COMPLETE; stage++) {
            assertTrue("stage " + stage, quest.legal(stage, 0));
            for (int flags : new int[]{1, 2, 255, 1 << 29}) assertFalse("stage " + stage + " flags " + flags, quest.legal(stage, flags));
        }
        assertFalse(quest.legal(-1, 0));
        assertFalse(quest.legal(COMPLETE + 1, 0));
    }

    /** The asked stages are the thresholds of the client's cleaning check (script 7163, requirement ids 25-29 on varp 2484). */
    @Test public void theHerbChainFollowsTheClientCleaningGate() {
        int[] asked = {1, 3, 5, 7, 9};
        assertEquals(5, HERBS.length);
        for (int i = 0; i < HERBS.length; i++) {
            Herb h = HERBS[i];
            assertEquals(asked[i], h.asked);
            assertEquals(h.asked + 1, h.found);
            assertEquals(i + 1 < HERBS.length ? HERBS[i + 1].asked : HERBS_RETURNED, h.next);
            assertEquals(25 + i, h.requirement);
            assertEquals(h.grimy + 1, h.clean);
            assertSame(h, herbAt(h.asked)); assertSame(h, herbAt(h.found));
            assertSame(h, herbByObject(h.object)); assertSame(h, herbByGrimy(h.grimy)); assertSame(h, herbByClean(h.clean));
        }
        assertNull(herbAt(0)); assertNull(herbAt(HERBS_RETURNED)); assertNull(herbAt(COMPLETE));
        assertEquals(STARTED, HERBS[0].asked);
        assertEquals(COMPLETE, HERBS_RETURNED + 1);
    }

    /** Only the rogue's purse is refused when it did not come from the walls; only snake weed's lines lead back to the menu. */
    @Test public void transcriptShapes() {
        for (Herb h : HERBS) {
            assertEquals(h.asked == SNAKE_WEED, h.deceiveReturnsToMenu);
            assertEquals(h.asked != SNAKE_WEED, h.clueReturnsToMenu);
            assertTrue(h.thanks.length >= 2);
        }
        assertEquals(EXCELLENT, HERBS[4].thanks[0]);
    }

    /** The journal is never wrapped: every stage has lines, each short enough for the quest journal. */
    @Test public void everyStageHasAShortJournal() {
        for (int stage = 0; stage <= COMPLETE; stage++) {
            List<String> lines = quest.journal(null, stage, 0);
            assertFalse("stage " + stage, lines.isEmpty());
            for (String line : lines) assertTrue("stage " + stage + ": " + line, line.replaceAll("<[^>]*>", "").length() <= 62);
        }
        assertTrue(quest.journal(null, COMPLETE, 0).contains("<col=ffcc66>QUEST COMPLETE!</col>"));
        assertTrue(quest.journal(null, HERBS_RETURNED, 0).get(quest.journal(null, HERBS_RETURNED, 0).size() - 2).startsWith("I have given Trufitus all five herbs."));
    }
}

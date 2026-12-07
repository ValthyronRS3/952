package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Strict saved-state rules for the native quests, without a cache: every legal row maps to the
 * cache's own status thresholds, every malformed row is reported in progress (never complete),
 * published as the started value, exposes no sub-state, refuses a fresh start and is left intact.
 *
 * <p>Before this pass Druidic Ritual reported any stage >= 8 complete and masked flags with {@code &7},
 * Sheep Shearer reported stage 21 complete whatever its flags, and Cook's Assistant let a fresh
 * start overwrite an out-of-range row; each of those is a red assertion here against the old code.</p>
 */
public class Native950QuestStrictStatesTest {
    private static final int DRUIDIC = Native950DruidicRitual.QUEST_KEY, SHEARER = Native950SheepShearer.QUEST_KEY, COOK = Native950CooksAssistant.QUEST_KEY;
    private Player player;
    private EmbeddedChannel channel;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("strict-quests", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
    }
    @After public void teardown() { channel.finishAndReleaseAll(); }

    // ---- Druidic Ritual: legal rows ---------------------------------------------------------------
    @Test public void druidicLegalRowsFollowTheCacheThresholds() {
        assertEquals(0, Native950DruidicRitual.status(0, 0));
        for (int flags = 0; flags <= 7; flags++) {
            assertTrue("flags " + flags, Native950DruidicRitual.legal(2, flags));
            assertEquals(1, Native950DruidicRitual.status(2, flags));
            assertEquals(2, Native950DruidicRitual.publishedStage(2, flags));
        }
        assertTrue(Native950DruidicRitual.legal(8, 0));
        assertEquals(2, Native950DruidicRitual.status(8, 0));
        assertEquals(8, Native950DruidicRitual.publishedStage(8, 0));
        Native950QuestProgress.set(player, DRUIDIC, 2, 5);
        assertTrue(Native950DruidicRitual.valid(player));
        assertEquals(5, Native950DruidicRitual.flags(player));
        assertEquals(1, Native950DruidicRitual.status(player));
        Native950QuestProgress.set(player, DRUIDIC, 8, 0);
        assertEquals(2, Native950DruidicRitual.status(player));
        assertEquals(0, Native950DruidicRitual.flags(player));
    }

    // ---- Druidic Ritual: malformed rows -----------------------------------------------------------
    @Test public void druidicMalformedRowsAreNeverCompleteAndNeverExposeSubState() {
        int[][] malformed = { {9, 0}, {15, 0}, {175, 0}, {Native950QuestProgress.MAX_STAGE, 0}, {3, 0}, {7, 0}, {1, 0},
                {2, 8}, {2, 15}, {2, 255}, {8, 1}, {8, 7}, {8, 255}, {0, 1}, {0, 7}, {9, 3} };
        for (int[] row : malformed) {
            String label = "stage " + row[0] + " flags " + row[1];
            assertFalse(label, Native950DruidicRitual.legal(row[0], row[1]));
            assertEquals(label, row[0] > 0 ? 1 : 0, Native950DruidicRitual.status(row[0], row[1]));
            assertEquals(label, row[0] > 0 ? Native950DruidicRitual.STARTED : 0, Native950DruidicRitual.publishedStage(row[0], row[1]));
            Native950QuestProgress.set(player, DRUIDIC, row[0], row[1]);
            assertFalse(label, Native950DruidicRitual.valid(player));
            assertEquals(label, row[0] > 0 ? 1 : 0, Native950DruidicRitual.status(player));
            assertEquals(label, 0, Native950DruidicRitual.flags(player));
            assertFalse(label, Native950DruidicRitual.collecting(player));
            assertEquals(label, "This saved quest state is not supported by the current quest implementation.",
                    Native950DruidicRitual.journal(player).get(0));
            // the row is preserved exactly: nothing rewrote it
            assertEquals(label, row[0], Native950QuestProgress.stage(player, DRUIDIC));
            assertEquals(label, row[1], Native950QuestProgress.flags(player, DRUIDIC));
            Native950QuestProgress.clear(player, DRUIDIC);
        }
        // negative and oversized values cannot even be stored; the pure rule still refuses them
        assertEquals(0, Native950DruidicRitual.status(-1, 0));
        assertEquals(1, Native950DruidicRitual.status(Integer.MAX_VALUE, 0));
        // negative flags on a saved stage: still "in progress", never complete, and no sub-state
        assertEquals(1, Native950DruidicRitual.status(2, -1));
        assertEquals(Native950DruidicRitual.STARTED, Native950DruidicRitual.publishedStage(2, -1));
    }

    @Test public void druidicRegistryStatusAndPointsFollowTheStrictRule() {
        Native950QuestProgress.set(player, DRUIDIC, 175, 0);
        assertEquals(1, Native950QuestRegistry.status(player, DRUIDIC));
        // a fresh start is refused from a malformed row and the row survives
        assertFalse(Native950QuestRegistry.implementation(DRUIDIC).start(player));
        assertEquals(175, Native950QuestProgress.stage(player, DRUIDIC));
        Native950QuestProgress.set(player, DRUIDIC, 0, 3);
        assertEquals(0, Native950QuestRegistry.status(player, DRUIDIC));
        assertFalse(Native950QuestRegistry.implementation(DRUIDIC).start(player));
        assertEquals(3, Native950QuestProgress.flags(player, DRUIDIC));
    }

    // ---- Sheep Shearer -------------------------------------------------------------------------------
    @Test public void sheepShearerStatusRequiresALegalRow() {
        for (int stage = 0; stage <= 21; stage++) assertEquals(stage == 21 ? 2 : stage > 0 ? 1 : 0, Native950SheepShearer.status(stage, 0));
        assertEquals(2, Native950SheepShearer.status(21, Native950SheepShearer.BONUS_CLAIMED));
        int[][] malformed = { {21, 2}, {21, 3}, {21, 255}, {22, 0}, {175, 0}, {5, 1}, {1, 255}, {0, 1} };
        for (int[] row : malformed) {
            String label = "stage " + row[0] + " flags " + row[1];
            assertFalse(label, Native950SheepShearer.legal(row[0], row[1]));
            assertEquals(label, row[0] > 0 ? 1 : 0, Native950SheepShearer.status(row[0], row[1]));
            Native950QuestProgress.set(player, SHEARER, row[0], row[1]);
            assertFalse(label, Native950SheepShearer.valid(player));
            assertEquals(label, row[0] > 0 ? 1 : 0, Native950SheepShearer.status(player));
            assertEquals(label, "This saved miniquest stage is not supported.", Native950SheepShearer.journal(player).get(0));
            assertEquals(label, row[0], Native950QuestProgress.stage(player, SHEARER));
            Native950QuestProgress.clear(player, SHEARER);
        }
    }

    // ---- Cook's Assistant ----------------------------------------------------------------------------
    @Test public void cooksAssistantMalformedRowsAreNeitherRestartedNorRewarded() {
        assertTrue(Native950CooksAssistant.legal(0, 0));
        assertTrue(Native950CooksAssistant.legal(0, Native950CooksAssistant.FLAG_REFUSED));
        assertTrue(Native950CooksAssistant.legal(1, Native950CooksAssistant.FLAG_ALL));
        assertTrue(Native950CooksAssistant.legal(2, 0));
        int[][] malformed = { {99, 0}, {3, 0}, {175, 0}, {1, 8}, {1, 128}, {1, 255}, {2, 1}, {2, 8}, {0, 1}, {0, 16} };
        for (int[] row : malformed) {
            String label = "stage " + row[0] + " flags " + row[1];
            assertFalse(label, Native950CooksAssistant.legal(row[0], row[1]));
            Native950QuestProgress.restore(player, new int[] {COOK, row[0], row[1]});
            assertFalse(label, Native950CooksAssistant.valid(player));
            assertEquals(label, row[0] > 0 ? 1 : 0, Native950CooksAssistant.status(player));
            assertFalse(label, Native950CooksAssistant.complete(player));
            assertFalse(label, Native950CooksAssistant.started(player));
            assertEquals(label, 0, Native950CooksAssistant.delivered(player));
            assertFalse(label, Native950CooksAssistant.readyToFinish(player));
            assertEquals(label, null, Native950CooksAssistant.nextHandover(player));
            assertFalse(label, Native950CooksAssistant.handOver(player, Native950CooksAssistant.MILK, Native950CooksAssistant.FLAG_MILK));
            assertEquals(label, "This saved quest state is not supported by the current quest implementation.",
                    Native950CooksAssistant.journal(player).get(0));
            // the old reader clamped stage 99 to "not started" and start() then overwrote the row
            assertFalse(label, Native950CooksAssistant.start(player, cookDefinition()));
            assertEquals(label, row[0], Native950QuestProgress.stage(player, COOK));
            assertEquals(label, row[1], Native950QuestProgress.flags(player, COOK));
            Native950QuestProgress.clear(player, COOK);
        }
        // the same definition admits a legal fresh row, so the refusal above is the strict rule and not a dead gate
        assertTrue(Native950CooksAssistant.start(player, cookDefinition()));
        assertEquals(Native950CooksAssistant.STARTED, Native950QuestProgress.stage(player, COOK));
        Native950QuestProgress.clear(player, COOK);
    }

    /** A requirement-free Cook's Assistant definition built without the cache (the catalogue constructor is private). */
    private static Native950QuestCatalog.Quest cookDefinition() {
        try {
            java.lang.reflect.Constructor<Native950QuestCatalog.Quest> constructor =
                    Native950QuestCatalog.Quest.class.getDeclaredConstructor(int.class, int.class);
            constructor.setAccessible(true);
            Native950QuestCatalog.Quest quest = constructor.newInstance(COOK, 257);
            quest.name = "Cook's Assistant";
            return quest;
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }

    @Test public void warningIsLoggedOncePerPlayerQuestAndSession() {
        Native950QuestProgress.set(player, DRUIDIC, 9, 0);
        Native950DruidicRitual.status(player);
        assertEquals(Boolean.TRUE, player.getTemporaryAttributtes().get("native950.quest.unsupported." + DRUIDIC));
        assertEquals(null, player.getTemporaryAttributtes().get("native950.quest.unsupported." + SHEARER));
    }
}

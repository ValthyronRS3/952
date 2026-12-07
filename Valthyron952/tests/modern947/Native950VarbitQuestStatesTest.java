package com.rs.game.player.client;

import com.rs.game.WorldObject;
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
 * Pure state rules of the two multistage varbit quests, without a cache: the legal rows each owner
 * writes, the cache status thresholds (Goblin Diplomacy varbit 9363 started 1 / completed 6, Vampyre
 * Slayer varbit 9655 started 1 / completed 3), and the strict treatment of every malformed row.
 */
public class Native950VarbitQuestStatesTest {
    private static final int GD = Native950GoblinDiplomacy.QUEST_KEY, VS = Native950VampyreSlayer.QUEST_KEY;
    private Player player;
    private EmbeddedChannel channel;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("varbit-quests", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
    }
    @After public void teardown() { channel.finishAndReleaseAll(); }

    // ---- Goblin Diplomacy ---------------------------------------------------------------------------
    @Test public void goblinDiplomacyLegalRowsFollowTheCacheThresholds() {
        assertTrue(Native950GoblinDiplomacy.legal(0, 0));
        assertEquals(0, Native950GoblinDiplomacy.status(0, 0));
        for (int stage : new int[] {1, 2, 3}) for (int flags = 0; flags <= 7; flags++) {
            assertTrue(stage + "/" + flags, Native950GoblinDiplomacy.legal(stage, flags));
            assertEquals(1, Native950GoblinDiplomacy.status(stage, flags));
            assertEquals(stage, Native950GoblinDiplomacy.publishedStage(stage, flags));
        }
        for (int flags = 0; flags <= 15; flags++) {
            assertTrue("6/" + flags, Native950GoblinDiplomacy.legal(6, flags));
            assertEquals(2, Native950GoblinDiplomacy.status(6, flags));
            assertEquals(6, Native950GoblinDiplomacy.publishedStage(6, flags));
        }
        Native950QuestProgress.set(player, GD, 6, 15);
        assertTrue(Native950GoblinDiplomacy.valid(player));
        assertTrue(Native950GoblinDiplomacy.rewarded(player));
        assertEquals(2, Native950QuestRegistry.status(player, GD));
        assertTrue(Native950GoblinDiplomacy.journal(player).get(1).startsWith("Rewards received"));
        Native950QuestProgress.set(player, GD, 6, 7);
        assertFalse(Native950GoblinDiplomacy.rewarded(player));
        assertEquals(2, Native950GoblinDiplomacy.status(player));
        assertTrue(Native950GoblinDiplomacy.journal(player).get(1).startsWith("Make two backpack spaces"));
        Native950QuestProgress.set(player, GD, 2, 5);
        assertEquals(5, Native950GoblinDiplomacy.flags(player));
        assertTrue(Native950GoblinDiplomacy.journal(player).get(0).startsWith("Grubfoot tried the orange armour"));
    }

    @Test public void goblinDiplomacyMalformedRowsAreNeverCompleteAndNeverExposeSubState() {
        int[][] malformed = { {4, 0}, {5, 0}, {7, 0}, {9, 0}, {175, 0}, {Native950QuestProgress.MAX_STAGE, 0},
                {1, 8}, {2, 128}, {3, 255}, {6, 16}, {6, 255}, {0, 1}, {0, 15} };
        for (int[] row : malformed) {
            String label = "stage " + row[0] + " flags " + row[1];
            assertFalse(label, Native950GoblinDiplomacy.legal(row[0], row[1]));
            assertEquals(label, row[0] > 0 ? 1 : 0, Native950GoblinDiplomacy.status(row[0], row[1]));
            assertEquals(label, row[0] > 0 ? Native950GoblinDiplomacy.STARTED : 0, Native950GoblinDiplomacy.publishedStage(row[0], row[1]));
            Native950QuestProgress.set(player, GD, row[0], row[1]);
            assertFalse(label, Native950GoblinDiplomacy.valid(player));
            assertEquals(label, row[0] > 0 ? 1 : 0, Native950GoblinDiplomacy.status(player));
            assertEquals(label, 0, Native950GoblinDiplomacy.flags(player));
            assertFalse(label, Native950GoblinDiplomacy.rewarded(player));
            assertEquals(label, "This saved quest state is not supported by the current quest implementation.", Native950GoblinDiplomacy.journal(player).get(0));
            assertFalse(label, Native950QuestRegistry.implementation(GD).start(player));
            assertEquals(label, row[0], Native950QuestProgress.stage(player, GD));
            assertEquals(label, row[1], Native950QuestProgress.flags(player, GD));
            Native950QuestProgress.clear(player, GD);
        }
        assertEquals(0, Native950GoblinDiplomacy.status(-1, 0));
        assertEquals(1, Native950GoblinDiplomacy.status(Integer.MAX_VALUE, 0));
        assertEquals(1, Native950GoblinDiplomacy.status(2, -1));
        assertEquals(Native950GoblinDiplomacy.STARTED, Native950GoblinDiplomacy.publishedStage(2, -1));
    }

    @Test public void goblinDiplomacyHandoverTableAndCrateIdentity() {
        assertEquals(Native950GoblinDiplomacy.ORANGE_MAIL, Native950GoblinDiplomacy.wanted(Native950GoblinDiplomacy.STARTED));
        assertEquals(Native950GoblinDiplomacy.BLUE_MAIL, Native950GoblinDiplomacy.wanted(Native950GoblinDiplomacy.BLUE_ASKED));
        assertEquals(Native950GoblinDiplomacy.MAIL, Native950GoblinDiplomacy.wanted(Native950GoblinDiplomacy.BROWN_ASKED));
        assertEquals(-1, Native950GoblinDiplomacy.wanted(0));
        assertEquals(-1, Native950GoblinDiplomacy.wanted(Native950GoblinDiplomacy.COMPLETE));
        assertEquals("orange", Native950GoblinDiplomacy.colour(1));
        assertEquals("blue", Native950GoblinDiplomacy.colour(2));
        assertEquals("brown", Native950GoblinDiplomacy.colour(3));
        assertEquals(Native950GoblinDiplomacy.CRATE_WEST, Native950GoblinDiplomacy.crateFlag(new WorldObject(16560, 10, 2, 2949, 3507, 0)));
        assertEquals(Native950GoblinDiplomacy.CRATE_GENERALS, Native950GoblinDiplomacy.crateFlag(new WorldObject(16559, 10, 2, 2959, 3517, 0)));
        assertEquals(Native950GoblinDiplomacy.CRATE_LADDER, Native950GoblinDiplomacy.crateFlag(new WorldObject(16561, 10, 0, 2955, 3497, 2)));
        assertEquals(0, Native950GoblinDiplomacy.crateFlag(new WorldObject(16560, 10, 0, 2949, 3507, 0)));
        assertEquals(0, Native950GoblinDiplomacy.crateFlag(new WorldObject(16560, 10, 2, 2949, 3507, 1)));
        assertEquals(0, Native950GoblinDiplomacy.crateFlag(new WorldObject(16561, 10, 0, 2955, 3497, 0)));
        assertEquals(0, Native950GoblinDiplomacy.crateFlag(new WorldObject(12443, 10, 2, 2949, 3507, 0)));
        assertEquals(0, Native950GoblinDiplomacy.crateFlag(new WorldObject(16560, 0, 2, 2949, 3507, 0)));
        assertEquals(0, Native950GoblinDiplomacy.crateFlag(null));
    }

    // ---- Vampyre Slayer -------------------------------------------------------------------------------
    @Test public void vampyreSlayerLegalRowsFollowTheCacheThresholds() {
        assertTrue(Native950VampyreSlayer.legal(0, 0));
        assertEquals(0, Native950VampyreSlayer.status(0, 0));
        for (int stage = 1; stage <= 3; stage++) for (int flags = 0; flags <= 1; flags++) {
            assertTrue(stage + "/" + flags, Native950VampyreSlayer.legal(stage, flags));
            assertEquals(stage == 3 ? 2 : 1, Native950VampyreSlayer.status(stage, flags));
            assertEquals(stage, Native950VampyreSlayer.publishedStage(stage, flags));
            Native950QuestProgress.set(player, VS, stage, flags);
            assertTrue(Native950VampyreSlayer.valid(player));
            assertEquals(flags, Native950VampyreSlayer.flags(player));
            assertEquals(stage == 1 && flags == 1, Native950VampyreSlayer.askedBeer(player));
            assertEquals(stage == 2 && flags == 1, Native950VampyreSlayer.slain(player));
            assertEquals(stage == 3 && flags == 1, Native950VampyreSlayer.rewarded(player));
        }
        Native950QuestProgress.set(player, VS, 2, 1);
        assertEquals("I have slain Count Draynor!", Native950VampyreSlayer.journal(player).get(0));
        Native950QuestProgress.set(player, VS, 3, 0);
        assertTrue(Native950VampyreSlayer.journal(player).get(1).startsWith("Make a backpack space"));
        assertEquals(2, Native950QuestRegistry.status(player, VS));
    }

    @Test public void vampyreSlayerMalformedRowsAreNeverCompleteAndNeverExposeSubState() {
        int[][] malformed = { {4, 0}, {9, 0}, {175, 0}, {Native950QuestProgress.MAX_STAGE, 1}, {1, 2}, {2, 255}, {3, 3}, {3, 2}, {0, 1} };
        for (int[] row : malformed) {
            String label = "stage " + row[0] + " flags " + row[1];
            assertFalse(label, Native950VampyreSlayer.legal(row[0], row[1]));
            assertEquals(label, row[0] > 0 ? 1 : 0, Native950VampyreSlayer.status(row[0], row[1]));
            assertEquals(label, row[0] > 0 ? Native950VampyreSlayer.STARTED : 0, Native950VampyreSlayer.publishedStage(row[0], row[1]));
            Native950QuestProgress.set(player, VS, row[0], row[1]);
            assertFalse(label, Native950VampyreSlayer.valid(player));
            assertEquals(label, row[0] > 0 ? 1 : 0, Native950VampyreSlayer.status(player));
            assertEquals(label, 0, Native950VampyreSlayer.flags(player));
            assertFalse(label, Native950VampyreSlayer.askedBeer(player) || Native950VampyreSlayer.slain(player) || Native950VampyreSlayer.rewarded(player));
            assertEquals(label, "This saved quest state is not supported by the current quest implementation.", Native950VampyreSlayer.journal(player).get(0));
            assertFalse(label, Native950QuestRegistry.implementation(VS).start(player));
            assertEquals(label, row[0], Native950QuestProgress.stage(player, VS));
            assertEquals(label, row[1], Native950QuestProgress.flags(player, VS));
            Native950QuestProgress.clear(player, VS);
        }
        assertEquals(0, Native950VampyreSlayer.status(-1, 0));
        assertEquals(1, Native950VampyreSlayer.status(Integer.MAX_VALUE, 0));
        assertEquals(1, Native950VampyreSlayer.status(2, -1));
    }

    @Test public void vampyreSlayerSceneryIdentityIsExact() {
        assertTrue(Native950VampyreSlayer.drawers(new WorldObject(46250, 10, 3, 3096, 3270, 1)));
        assertFalse(Native950VampyreSlayer.drawers(new WorldObject(46250, 10, 3, 3096, 3270, 0)));
        assertFalse(Native950VampyreSlayer.drawers(new WorldObject(2631, 10, 3, 3096, 3267, 1)));
        assertTrue(Native950VampyreSlayer.coffin(new WorldObject(158, 10, 0, 3080, 9785, 0)));
        assertFalse(Native950VampyreSlayer.coffin(new WorldObject(158, 10, 1, 3080, 9785, 0)));
        assertFalse(Native950VampyreSlayer.coffin(new WorldObject(159, 10, 0, 3080, 9785, 0)));
        assertFalse(Native950VampyreSlayer.coffin(null));
    }

    @Test public void registryOwnsBothVarbitQuests() {
        assertTrue(Native950QuestRegistry.implemented(GD));
        assertTrue(Native950QuestRegistry.implemented(VS));
        assertEquals(GD, Native950QuestRegistry.implementation(GD).key());
        assertEquals(VS, Native950QuestRegistry.implementation(VS).key());
        assertEquals(0, Native950QuestRegistry.status(player, GD));
        assertEquals(0, Native950QuestRegistry.status(player, VS));
    }
}

package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Pure Cook's Assistant logic that needs no cache: the quest-state store and its bounds, the
 * ingredient hand-over rules, the outstanding list and the journal text per stage.
 *
 * <p>The cache-derived values (varp 2492, 300 Cooking XP, 500 coins, 3 noted sardines, 1 quest
 * point) are checked against the running cache by {@code Native950CooksAssistant.verifyCacheBindings}
 * and by {@code Native950CooksAssistantAcceptance}; there is nothing to assert about them here that
 * would not just restate a constant.</p>
 */
public class Native950CooksAssistantTest {
    private Player player;
    private EmbeddedChannel channel;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("cooks-assistant", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
        List<Native950ItemCatalog.Entry> rows = new ArrayList<>();
        for (int id : new int[] {Native950CooksAssistant.MILK, Native950CooksAssistant.EGG,
                Native950CooksAssistant.FLOUR, Native950CooksAssistant.BUCKET, Native950CooksAssistant.EMPTY_POT})
            rows.add(new Native950ItemCatalog.Entry(id, "Item " + id, false, new String[5]));
        for (int id : new int[] {Native950CooksAssistant.COINS, Native950CooksAssistant.NOTED_SARDINE})
            rows.add(new Native950ItemCatalog.Entry(id, "Item " + id, true, new String[5]));
        Native950Skilling.attach(player, new Native950Containers(player, new Native950ItemCatalog(rows)));
    }

    @After public void close() {
        Native950Skilling.detach(player);
        channel.finishAndReleaseAll();
    }

    private static Native950QuestCatalog.Quest requirements() {
        // Explicit isolated requirement-free definition. Production always resolves the paired cache.
        return Native950QuestCatalog.decode(Native950CooksAssistant.QUEST_KEY,257,new byte[]{0});
    }

    private void give(int id, int amount) {
        assertTrue("fixture item " + id, Native950Skilling.giveItem(player, id, amount));
    }

    private int held(int id) { return player.getInventory().items.getNumberOf(id); }

    // ---------------------------------------------------------------- the quest-state store

    @Test public void freshCharacterHasNoQuestState() {
        assertEquals(0, Native950QuestProgress.snapshot(player).length);
        assertEquals(0, Native950CooksAssistant.stage(player));
        assertEquals(0, Native950CooksAssistant.status(player));
        assertFalse(Native950CooksAssistant.started(player));
        assertFalse(Native950CooksAssistant.complete(player));
        assertFalse(Native950CooksAssistant.refused(player));
    }

    @Test public void stageAndFlagsRoundTripThroughTheStore() {
        Native950QuestProgress.set(player, 7, 5, 3);
        Native950QuestProgress.set(player, 1, 2, 0);
        Native950QuestProgress.set(player, 4, 1, 255);
        assertArrayEquals(new int[] {1, 2, 0, 4, 1, 255, 7, 5, 3}, Native950QuestProgress.snapshot(player));
        assertEquals(5, Native950QuestProgress.stage(player, 7));
        assertEquals(255, Native950QuestProgress.flags(player, 4));
        assertEquals(0, Native950QuestProgress.stage(player, 999));
    }

    @Test public void anEmptyRowIsRemovedRatherThanSaved() {
        Native950QuestProgress.set(player, 1, 1, 0);
        assertEquals(Native950QuestProgress.ROW, Native950QuestProgress.snapshot(player).length);
        Native950QuestProgress.set(player, 1, 0, 0);
        assertEquals(0, Native950QuestProgress.snapshot(player).length);
    }

    @Test public void theStoreRefusesOutOfRangeWritesFromServerCode() {
        // QUESTS100 foundation: flags are 31 non-negative bits (a negative word is the corruption case), so 256 is legal now.
        for (int[] bad : new int[][] {{-1, 1, 0}, {70000, 1, 0}, {1, -1, 0},
                {1, Native950QuestProgress.MAX_STAGE + 1, 0}, {1, 1, Integer.MIN_VALUE}, {1, 1, -1}}) {
            try {
                Native950QuestProgress.set(player, bad[0], bad[1], bad[2]);
                fail("accepted " + bad[0] + "/" + bad[1] + "/" + bad[2]);
            } catch (IllegalArgumentException expected) { /* correct */ }
        }
    }

    /** A bad saved row must be dropped on its own; nothing here may throw, because the caller is decode(). */
    @Test public void validationDropsOnlyTheOffendingRow() {
        assertEquals(0, Native950QuestProgress.validateSnapshot(null).length);
        assertEquals(0, Native950QuestProgress.validateSnapshot(new int[] {1, 1}).length);
        assertArrayEquals(new int[] {1, 1, 0, 9, 2, 0},
                Native950QuestProgress.validateSnapshot(new int[] {1, 1, 0, 9, 2, 0}));
        // out of order, duplicated, over-range stage, over-range flags and empty rows all vanish alone
        assertArrayEquals(new int[] {1, 1, 0},
                Native950QuestProgress.validateSnapshot(new int[] {1, 1, 0, 1, 2, 0}));
        assertArrayEquals(new int[] {5, 1, 0},
                Native950QuestProgress.validateSnapshot(new int[] {5, 1, 0, 2, 1, 0}));
        assertArrayEquals(new int[] {2, 1, 0},
                Native950QuestProgress.validateSnapshot(new int[] {2, 1, 0, 3, Native950QuestProgress.MAX_STAGE + 1, 0}));
        assertArrayEquals(new int[] {2, 1, 0},
                Native950QuestProgress.validateSnapshot(new int[] {2, 1, 0, 3, 1, -256}));
        assertArrayEquals(new int[] {2, 1, 0, 3, 1, 256},
                Native950QuestProgress.validateSnapshot(new int[] {2, 1, 0, 3, 1, 256}));
        assertArrayEquals(new int[] {2, 1, 0},
                Native950QuestProgress.validateSnapshot(new int[] {2, 1, 0, 3, 0, 0}));
        int[] tooMany = new int[(Native950QuestProgress.MAX_QUESTS + 1) * Native950QuestProgress.ROW];
        for (int i = 0; i <= Native950QuestProgress.MAX_QUESTS; i++) {
            tooMany[i * Native950QuestProgress.ROW] = i + 1;
            tooMany[i * Native950QuestProgress.ROW + 1] = 1;
        }
        // QUESTS100 foundation: more rows than the cap are clamped to the first MAX_QUESTS, never wiped.
        int[] clamped = Native950QuestProgress.validateSnapshot(tooMany);
        assertEquals(Native950QuestProgress.MAX_QUESTS * Native950QuestProgress.ROW, clamped.length);
        assertEquals(1, clamped[0]);
        assertEquals(Native950QuestProgress.MAX_QUESTS, clamped[clamped.length - Native950QuestProgress.ROW]);
    }

    @Test public void aCorruptStageReadsBackAsNotStarted() {
        Native950QuestProgress.restore(player, new int[] {Native950CooksAssistant.QUEST_KEY, 99, 0});
        assertEquals(0, Native950CooksAssistant.stage(player));
        assertFalse(Native950CooksAssistant.complete(player));
        Native950QuestProgress.restore(player, new int[] {Native950CooksAssistant.QUEST_KEY, 2, 0});
        assertEquals(2, Native950CooksAssistant.stage(player));
        assertTrue(Native950CooksAssistant.complete(player));
    }

    /**
     * The version-5 quest block is appended after V4 Woodcutting and the merge-round-2 blocks; an
     * out-of-range row must be dropped without losing the rest of the profile, which is why decode()
     * never throws here (Native950SaveStore has no per-section fallback).
     */
    @Test public void theQuestBlockSurvivesTheVersionFiveSaveRoundTrip() throws Exception {
        Native950SkillProgress.V5 v5 = Native950SkillProgress.V5.create()
                .quests(new int[] {Native950CooksAssistant.QUEST_KEY, 2, 0, 9, 55, 7});
        Native950SkillProgress progress = new Native950SkillProgress(new int[128], new int[64],
                java.util.Collections.<Native950Farming.Plot>emptyList(), 0, 0, false, new int[2], 0,
                new boolean[12], new int[2], new int[0], v5);
        byte[] bytes = progress.encode();
        java.io.DataInputStream in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes));
        Native950SkillProgress decoded = Native950SkillProgress.decode(in);
        assertEquals("decode() must consume exactly what encode() wrote", 0, in.available());
        assertArrayEquals(new int[] {Native950CooksAssistant.QUEST_KEY, 2, 0, 9, 55, 7}, decoded.quests());
        assertEquals(progress, decoded);
        // a version-4 profile simply has no quest block and decodes to an empty progress
        Native950SkillProgress none = new Native950SkillProgress(new int[128], new int[64],
                java.util.Collections.<Native950Farming.Plot>emptyList(), 0, 0, false, new int[2]);
        assertEquals(0, none.quests().length);
    }

    @Test public void restoringTheQuestBlockRebuildsTheQuestState() {
        Native950SkillProgress.V5 v5 = Native950SkillProgress.V5.create()
                .quests(new int[] {Native950CooksAssistant.QUEST_KEY, 1, Native950CooksAssistant.FLAG_MILK});
        Native950SkillProgress progress = new Native950SkillProgress(new int[128], new int[64],
                java.util.Collections.<Native950Farming.Plot>emptyList(), 0, 0, false, new int[2], 0,
                new boolean[12], new int[2], new int[0], v5);
        Native950QuestProgress.restore(player, progress.quests());
        assertEquals(Native950CooksAssistant.STARTED, Native950CooksAssistant.stage(player));
        assertTrue(Native950CooksAssistant.delivered(player, Native950CooksAssistant.FLAG_MILK));
        assertFalse(Native950CooksAssistant.delivered(player, Native950CooksAssistant.FLAG_EGG));
        assertEquals(2, Native950CooksAssistant.outstanding(player).size());
    }

    // ---------------------------------------------------------------- quest rules

    @Test public void theQuestOnlyStartsOnce() {
        assertTrue(Native950CooksAssistant.start(player,requirements()));
        assertEquals(Native950CooksAssistant.STARTED, Native950CooksAssistant.stage(player));
        assertFalse(Native950CooksAssistant.start(player,requirements()));
        Native950CooksAssistant.setStage(player, Native950CooksAssistant.COMPLETE, 0);
        assertFalse(Native950CooksAssistant.start(player,requirements()));
    }

    @Test public void refusingIsRememberedUntilTheQuestStarts() {
        Native950CooksAssistant.recordRefusal(player);
        assertTrue(Native950CooksAssistant.refused(player));
        assertEquals(0, Native950CooksAssistant.stage(player));
        Native950CooksAssistant.start(player,requirements());
        assertFalse("a started quest is never 'refused'", Native950CooksAssistant.refused(player));
        Native950CooksAssistant.reset(player);
        assertFalse(Native950CooksAssistant.refused(player));
    }

    @Test public void handOverIsAtomicAndHappensOnlyOncePerIngredient() {
        Native950CooksAssistant.start(player,requirements());
        // nothing in the backpack: no flag, no consumption
        assertFalse(Native950CooksAssistant.handOver(player, Native950CooksAssistant.MILK,
                Native950CooksAssistant.FLAG_MILK));
        assertEquals(0, Native950CooksAssistant.delivered(player));

        give(Native950CooksAssistant.MILK, 2);
        assertTrue(Native950CooksAssistant.handOver(player, Native950CooksAssistant.MILK,
                Native950CooksAssistant.FLAG_MILK));
        assertEquals(1, held(Native950CooksAssistant.MILK));
        assertTrue(Native950CooksAssistant.delivered(player, Native950CooksAssistant.FLAG_MILK));
        // the second bucket is refused and, crucially, not eaten
        assertFalse(Native950CooksAssistant.handOver(player, Native950CooksAssistant.MILK,
                Native950CooksAssistant.FLAG_MILK));
        assertEquals(1, held(Native950CooksAssistant.MILK));
    }

    @Test public void ingredientsAreOnlyAcceptedWhileTheQuestIsInProgress() {
        give(Native950CooksAssistant.EGG, 1);
        assertFalse("not started", Native950CooksAssistant.handOver(player, Native950CooksAssistant.EGG,
                Native950CooksAssistant.FLAG_EGG));
        Native950CooksAssistant.setStage(player, Native950CooksAssistant.COMPLETE, 0);
        assertFalse("already complete", Native950CooksAssistant.handOver(player, Native950CooksAssistant.EGG,
                Native950CooksAssistant.FLAG_EGG));
        assertEquals(1, held(Native950CooksAssistant.EGG));
    }

    @Test public void nextHandoverFollowsTheTranscriptOrder() {
        Native950CooksAssistant.start(player,requirements());
        give(Native950CooksAssistant.EGG, 1);
        give(Native950CooksAssistant.FLOUR, 1);
        give(Native950CooksAssistant.MILK, 1);
        assertEquals(Native950CooksAssistant.MILK, Native950CooksAssistant.nextHandover(player)[0]);
        Native950CooksAssistant.handOver(player, Native950CooksAssistant.MILK, Native950CooksAssistant.FLAG_MILK);
        assertEquals(Native950CooksAssistant.FLOUR, Native950CooksAssistant.nextHandover(player)[0]);
        Native950CooksAssistant.handOver(player, Native950CooksAssistant.FLOUR, Native950CooksAssistant.FLAG_FLOUR);
        assertEquals(Native950CooksAssistant.EGG, Native950CooksAssistant.nextHandover(player)[0]);
        Native950CooksAssistant.handOver(player, Native950CooksAssistant.EGG, Native950CooksAssistant.FLAG_EGG);
        assertEquals(null, Native950CooksAssistant.nextHandover(player));
        assertTrue(Native950CooksAssistant.readyToFinish(player));
    }

    @Test public void theOutstandingListShrinksAsIngredientsArrive() {
        Native950CooksAssistant.start(player,requirements());
        assertEquals(java.util.Arrays.asList("A bucket of milk", "A pot of flour", "An egg"),
                Native950CooksAssistant.outstanding(player));
        give(Native950CooksAssistant.FLOUR, 1);
        Native950CooksAssistant.handOver(player, Native950CooksAssistant.FLOUR, Native950CooksAssistant.FLAG_FLOUR);
        assertEquals(java.util.Arrays.asList("A bucket of milk", "An egg"),
                Native950CooksAssistant.outstanding(player));
    }

    @Test public void nothingIsGrantedUntilEveryIngredientHasArrived() {
        Native950CooksAssistant.start(player,requirements());
        assertFalse(Native950CooksAssistant.finish(player));
        give(Native950CooksAssistant.MILK, 1);
        Native950CooksAssistant.handOver(player, Native950CooksAssistant.MILK, Native950CooksAssistant.FLAG_MILK);
        assertFalse(Native950CooksAssistant.finish(player));
        assertEquals(0, held(Native950CooksAssistant.COINS));
        assertEquals(0, held(Native950CooksAssistant.NOTED_SARDINE));
        assertEquals(Native950CooksAssistant.STARTED, Native950CooksAssistant.stage(player));
    }

    @Test public void theRewardIsTheQuestDefinitionsTwoItems() {
        Item[] rewards = Native950CooksAssistant.rewardItems();
        assertEquals(2, rewards.length);
        assertEquals(Native950CooksAssistant.COINS, rewards[0].getId());
        assertEquals(500, rewards[0].getAmount());
        assertEquals(Native950CooksAssistant.NOTED_SARDINE, rewards[1].getId());
        assertEquals(3, rewards[1].getAmount());
    }

    @Test public void aFullBackpackRefusesTheRewardAndLeavesTheQuestInProgress() {
        Native950CooksAssistant.start(player,requirements());
        for (int[] row : new int[][] {{Native950CooksAssistant.MILK, Native950CooksAssistant.FLAG_MILK},
                {Native950CooksAssistant.FLOUR, Native950CooksAssistant.FLAG_FLOUR},
                {Native950CooksAssistant.EGG, Native950CooksAssistant.FLAG_EGG}}) {
            give(row[0], 1);
            assertTrue(Native950CooksAssistant.handOver(player, row[0], row[1]));
        }
        int filler = 0;
        while (Native950Skilling.giveItem(player, Native950CooksAssistant.BUCKET, 1)) filler++;
        assertTrue(filler > 0);
        assertFalse(Native950CooksAssistant.canReceiveRewards(player));
        assertFalse(Native950CooksAssistant.finish(player));
        assertEquals(Native950CooksAssistant.STARTED, Native950CooksAssistant.stage(player));
        assertTrue(Native950CooksAssistant.readyToFinish(player));
        assertEquals(0, held(Native950CooksAssistant.COINS));
        // free two slots and the same conversation finishes
        assertTrue(Native950Skilling.consumeItem(player, Native950CooksAssistant.BUCKET, 2));
        assertTrue(Native950CooksAssistant.canReceiveRewards(player));
        assertTrue(Native950CooksAssistant.finish(player));
        assertEquals(Native950CooksAssistant.COMPLETE, Native950CooksAssistant.stage(player));
        assertEquals(500, held(Native950CooksAssistant.COINS));
        assertEquals(3, held(Native950CooksAssistant.NOTED_SARDINE));
        assertEquals(0, Native950CooksAssistant.delivered(player));
        // and never a second time
        assertFalse(Native950CooksAssistant.finish(player));
        assertEquals(500, held(Native950CooksAssistant.COINS));
    }

    // ---------------------------------------------------------------- the journal

    @Test public void theJournalReportsEachStage() {
        assertTrue(Native950CooksAssistant.journal(player).get(0).startsWith("I have not started"));
        assertTrue(Native950CooksAssistant.describe(player).contains("not started"));

        Native950CooksAssistant.start(player,requirements());
        List<String> started = Native950CooksAssistant.journal(player);
        assertTrue(started.contains("I still need to get:"));
        assertTrue(started.contains("  A bucket of milk"));
        assertTrue(started.contains("  A pot of flour"));
        assertTrue(started.contains("  An egg"));
        assertFalse(started.contains("I have already given the cook some of what he asked for."));

        give(Native950CooksAssistant.MILK, 1);
        Native950CooksAssistant.handOver(player, Native950CooksAssistant.MILK, Native950CooksAssistant.FLAG_MILK);
        List<String> partial = Native950CooksAssistant.journal(player);
        assertTrue(partial.contains("I have already given the cook some of what he asked for."));
        assertFalse(partial.contains("  A bucket of milk"));
        assertTrue(Native950CooksAssistant.describe(player).contains("still to deliver"));

        Native950CooksAssistant.setStage(player, Native950CooksAssistant.COMPLETE, 0);
        List<String> done = Native950CooksAssistant.journal(player);
        assertTrue(done.contains("<col=ffcc66>QUEST COMPLETE!</col>"));
        assertTrue(done.toString().contains("300 Cooking experience"));
        assertTrue(done.toString().contains("500"));
        assertTrue(done.toString().contains("3 noted sardines"));
        assertTrue(Native950CooksAssistant.describe(player).contains("complete"));
    }

    @Test public void onlyTheImplementedQuestClaimsTheJournal() {
        assertTrue(Native950CooksAssistant.implemented(Native950CooksAssistant.QUEST_KEY));
        assertFalse(Native950CooksAssistant.implemented(126));
        assertFalse(Native950CooksAssistant.implemented(0));
    }

    // ---------------------------------------------------------------- the development route

    /**
     * ";;nxt cooksassistant" takes an argument, so it has to be dispatched before the one-word guard
     * in the ;;nxt switch. This test fails if it is ever moved back below that guard.
     */
    @Test public void theDevelopmentRouteAcceptsItsArguments() {
        String previous = System.getProperty(Native950DevelopmentCommands.PROPERTY);
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
        // Development commands are refused unless the connection is loopback, so this test needs a
        // channel that reports one; everything else is the real handler.
        EmbeddedChannel local = new EmbeddedChannel() {
            @Override protected java.net.SocketAddress remoteAddress0() {
                return new java.net.InetSocketAddress("127.0.0.1", 43650);
            }
        };
        Player devPlayer = Player.createNative950("cooks-dev", new WorldTile(3217, 3258, 0), local);
        devPlayer.setActive(true);
        List<Native950ItemCatalog.Entry> rows = new ArrayList<>();
        for (int id : new int[] {Native950CooksAssistant.MILK, Native950CooksAssistant.EGG,
                Native950CooksAssistant.FLOUR})
            rows.add(new Native950ItemCatalog.Entry(id, "Item " + id, false, new String[5]));
        Native950Skilling.attach(devPlayer, new Native950Containers(devPlayer, new Native950ItemCatalog(rows)));
        try {
            Native950CooksAssistant.start(devPlayer,requirements());
            Native950Skilling.giveItem(devPlayer, Native950CooksAssistant.MILK, 1);
            Native950CooksAssistant.handOver(devPlayer, Native950CooksAssistant.MILK, Native950CooksAssistant.FLAG_MILK);

            Native950DevelopmentCommands.handle(devPlayer, local, ";;nxt cooksassistant status");
            assertEquals(Native950CooksAssistant.STARTED, Native950CooksAssistant.stage(devPlayer));

            Native950DevelopmentCommands.handle(devPlayer, local, ";;nxt cooksassistant items");
            assertEquals(1, devPlayer.getInventory().items.getNumberOf(Native950CooksAssistant.MILK));
            assertEquals(1, devPlayer.getInventory().items.getNumberOf(Native950CooksAssistant.EGG));
            assertEquals(1, devPlayer.getInventory().items.getNumberOf(Native950CooksAssistant.FLOUR));
            assertEquals("the item route must not deliver anything by itself",
                    Native950CooksAssistant.FLAG_MILK, Native950CooksAssistant.delivered(devPlayer));

            Native950DevelopmentCommands.handle(devPlayer, local, ";;nxt cooksassistant reset");
            assertEquals(0, Native950CooksAssistant.stage(devPlayer));
            assertEquals(0, Native950CooksAssistant.delivered(devPlayer));
            // and it never completes the quest or pays a reward on its own
            assertEquals(0, devPlayer.getInventory().items.getNumberOf(Native950CooksAssistant.COINS));
        } finally {
            Native950Skilling.detach(devPlayer);
            local.finishAndReleaseAll();
            if (previous == null) System.clearProperty(Native950DevelopmentCommands.PROPERTY);
            else System.setProperty(Native950DevelopmentCommands.PROPERTY, previous);
        }
    }

    // ---------------------------------------------------------------- the range reward

    @Test public void onlyTheLumbridgeRangeIsGatedAndOnlyUntilTheQuestIsDone() {
        com.rs.game.WorldObject lumbridge =
                new com.rs.game.WorldObject(Native950CooksAssistant.LUMBRIDGE_RANGE, 10, 0, 3212, 3215, 0);
        com.rs.game.WorldObject other = new com.rs.game.WorldObject(114 + 1, 10, 0, 3212, 3216, 0);
        assertTrue(Native950CooksAssistant.gatesStation(lumbridge));
        assertFalse(Native950CooksAssistant.gatesStation(other));
        assertFalse(Native950CooksAssistant.gatesStation(null));
        assertFalse(Native950CooksAssistant.mayUseStation(player, lumbridge));
        assertTrue(Native950CooksAssistant.mayUseStation(player, other));
        assertTrue(Native950CooksAssistant.mayUseStation(player, null));
        Native950CooksAssistant.start(player,requirements());
        assertFalse("starting the quest is not permission", Native950CooksAssistant.mayUseStation(player, lumbridge));
        Native950CooksAssistant.setStage(player, Native950CooksAssistant.COMPLETE, 0);
        assertTrue(Native950CooksAssistant.mayUseStation(player, lumbridge));
    }
}

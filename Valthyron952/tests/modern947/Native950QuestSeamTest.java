package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * QUESTS100 foundation verification fixes that need no cache: the DELIVERED bit's save format (stated, not hidden),
 * a quest sub-state field of another version kept opaque, a prepared sub-state that never reverts another write,
 * Cook's Assistant's flour bin across the real death reset, index-build Errors isolated, the per-viewer spawn
 * rows read once per index, and a stale hook index built concurrently (by the world thread) never served.
 */
public final class Native950QuestSeamTest {
    private EmbeddedChannel channel;
    private Player player;

    @Before public void login() { channel = new EmbeddedChannel(); player = Player.createNative950("quest-seam", new WorldTile(3222, 3218, 0), channel); }
    @After public void logout() { channel.finishAndReleaseAll(); }

    private static Native950SkillProgress profile(int[] rows) {
        Native950SkillProgress.V5 v5 = Native950SkillProgress.V5.create().quests(rows);
        return new Native950SkillProgress(new int[128], new int[64], Collections.<Native950Farming.Plot>emptyList(), 0, 0, false,
                new int[2], 0, new boolean[Native950Divination.BOON_SLOTS], new int[2], new int[0], v5);
    }
    private static int version(byte[] b) { return ((b[0] & 255) << 24) | ((b[1] & 255) << 16) | ((b[2] & 255) << 8) | (b[3] & 255); }
    private static byte[] encode(Native950FeatureState state) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); state.encode(new DataOutputStream(bytes)); return bytes.toByteArray();
    }
    private static Native950FeatureState decode(byte[] bytes) throws Exception { return Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes))); }

    /**
     * The documented format consequence of FRAMEWORK 19.6's DELIVERED = bit 30: one delivered module completion makes
     * the character's save layout 7 (which a pre-foundation build refuses); a row without it stays narrow.
     */
    @Test public void aDeliveredCompletionIsSavedInLayoutSeven() throws Exception {
        Native950QuestProgress.set(player, 1, 2, 0);
        assertEquals("an ordinary completed row keeps the narrow layout", 5, version(profile(Native950QuestProgress.snapshot(player)).encode()));
        Native950QuestProgress.set(player, 1, 2, Native950QuestRewards.DELIVERED);
        assertTrue(Native950QuestProgress.needsWideRows(Native950QuestProgress.snapshot(player)));
        assertEquals("a delivered completion needs layout 7", 7, version(profile(Native950QuestProgress.snapshot(player)).encode()));
    }

    /** A tag-34 field written by another (later) sub-state version survives load and save byte for byte, like an unknown tag. */
    @Test public void aSubStateFieldOfAnotherVersionIsKeptOpaque() throws Exception {
        byte[] newer = {2, 0, 1, 0, 5, 1, 7};
        Native950FeatureState loaded = decode(encode(Native950FeatureState.EMPTY.with(Native950QuestAux.TAG, newer).with(40001, new byte[]{2, 0, 1})));
        assertArrayEquals("an unknown tag survives", new byte[]{2, 0, 1}, loaded.get(40001));
        assertArrayEquals("a newer tag-34 version survives the load", newer, loaded.get(Native950QuestAux.TAG));
        loaded.commit(player);
        assertNull("this build never reads another version", Native950QuestAux.get(player, 5));
        assertFalse("nor rewrites it", Native950QuestAux.set(player, 5, new byte[]{1}));
        try { Native950QuestAux.prepare(player, 6, new byte[]{1}); fail("prepare accepted a field of another version"); } catch (IllegalArgumentException expected) { }
        assertArrayEquals("and the next save carries it unchanged", newer, decode(encode(Native950FeatureState.stored(player))).get(Native950QuestAux.TAG));
        // a structurally corrupt version-1 field is still dropped alone
        assertFalse(Native950QuestAux.validSaved(new byte[]{1, 0, 2, 0, 5, 1, 7, 0, 3, 1, 8}));
        assertFalse(Native950QuestAux.validSaved(new byte[0]));
    }

    /** prepare, another stream's and another quest's writes, commit: nothing is reverted. */
    @Test public void aPreparedSubStateNeverRevertsAnotherWrite() {
        assertTrue(Native950QuestAux.set(player, 7, new byte[]{9}));
        Native950QuestAux.Prepared prepared = Native950QuestAux.prepare(player, 5, new byte[]{1});
        Native950FeatureState.put(player, 40002, new byte[]{7});      // another stream's feature write in between
        assertTrue(Native950QuestAux.set(player, 8, new byte[]{3}));  // another quest's sub-state in between
        assertTrue(Native950QuestAux.commit(player, prepared));
        assertArrayEquals(new byte[]{1}, Native950QuestAux.get(player, 5));
        assertArrayEquals("the other stream's write", new byte[]{7}, Native950FeatureState.stored(player).get(40002));
        assertArrayEquals("the other quest's row", new byte[]{3}, Native950QuestAux.get(player, 8));
        assertArrayEquals(new byte[]{9}, Native950QuestAux.get(player, 7));
        // with nothing written in between, the prepared envelope itself is installed
        Native950QuestAux.Prepared quiet = Native950QuestAux.prepare(player, 5, null);
        assertTrue(Native950QuestAux.commit(player, quiet));
        assertSame(quiet.envelope(), Native950FeatureState.stored(player));
        assertNull(Native950QuestAux.get(player, 5));
    }

    /** Cook's Assistant's hopper and flour bin live in temporary attributes: the real Player.reset(true) keeps them. */
    @Test public void theFlourBinSurvivesTheRealDeathReset() {
        Native950QuestIngredients.restore(player, new int[]{1, 12});
        Native950QuestProgress.set(player, 52, 3, 0);
        player.reset();
        assertArrayEquals("the flour bin after Player.reset(true) and a checkpoint", new byte[]{1, 12}, Native950FeatureState.capture(player).get(Native950FeatureState.MILL));
        assertEquals(3, Native950QuestProgress.stage(player, 52));
    }

    static final class AssertingIds implements Native950QuestModule {
        public int key() { return 61021; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] npcIds() { throw new AssertionError("npcIds assert"); }
        public List<Native950QuestSpawns.Spawn> spawns() { throw new StackOverflowError("spawns recursion"); }
        public int[] itemIds() { return itemIds(); } // real recursion: a StackOverflowError at index build
    }
    static final class Pairs implements Native950QuestModule {
        int uses;
        public int key() { return 61022; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] itemIds() { return new int[]{50011}; }
        public boolean handlesPair(Player p, int a, int b) { return a == 50011 || b == 50011; }
        public boolean combine(Player p, int slotA, int idA, int slotB, int idB) { uses++; return true; }
    }

    /** AssertionError and StackOverflowError while the index is built are isolated like every other hook failure. */
    @Test public void anIndexBuildErrorIsIsolated() {
        AssertingIds bad = new AssertingIds(); Pairs good = new Pairs();
        Native950QuestRegistry.registerTestModule(bad); Native950QuestRegistry.registerTestModule(good);
        try {
            Native950QuestHooks.worldTick(); // builds the index: the failing module's ids and rows are isolated, logged and skipped
            Native950QuestHooks.afterMovement(player, 3222, 3217, 0);
            Native950QuestHooks.onLogout(player);
            assertTrue("the other module still answers", Native950QuestHooks.combine(player, 0, 50011, 1, 50012));
            assertEquals(1, good.uses);
            assertTrue(Native950QuestHooks.failures().containsKey("AssertingIds#61021.npcIds"));
            assertTrue(Native950QuestHooks.failures().containsKey("AssertingIds#61021.spawns"));
            assertTrue(Native950QuestHooks.failures().containsKey("AssertingIds#61021.itemIds"));
            boolean reported = false;
            for (String problem : Native950QuestHooks.audit()) if (problem.contains("AssertingIds#61021.npcIds")) reported = true;
            assertTrue("the preflight audit reports it", reported);
        } finally { Native950QuestRegistry.unregisterTestModule(good); Native950QuestRegistry.unregisterTestModule(bad); }
    }

    static final class Rows implements Native950QuestModule {
        int reads;
        final List<Native950QuestSpawns.Spawn> rows = Arrays.asList(
                Native950QuestSpawns.at(4001, 3200, 3200, 0),
                Native950QuestSpawns.at(4002, 3201, 3200, 0).shownTo((viewer, n) -> false),
                Native950QuestSpawns.at(4002, 3205, 3200, 0).shownTo((viewer, n) -> true));
        public int key() { return 61023; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public List<Native950QuestSpawns.Spawn> spawns() { reads++; return rows; }
    }

    /** The per-viewer rows are read once per index build; visibility then costs one table probe per NPC id. */
    @Test public void perViewerRowsAreReadOncePerIndex() {
        Rows m = new Rows();
        Native950QuestRegistry.registerTestModule(m);
        try {
            assertEquals(0, Native950QuestHooks.shownRows(m, 4001).length);
            int reads = m.reads;
            for (int i = 0; i < 1000; i++) { Native950QuestHooks.shownRows(m, 4001); Native950QuestHooks.shownRows(m, 4002); Native950QuestHooks.shownRows(m, 9999); }
            assertEquals("spawns() is not read per visibility check", reads, m.reads);
            assertEquals("only the rows that restrict viewers, for this id", 2, Native950QuestHooks.shownRows(m, 4002).length);
            assertEquals(0, Native950QuestHooks.shownRows(m, 9999).length);
        } finally { Native950QuestRegistry.unregisterTestModule(m); }
        assertNull("an unregistered module is not indexed (its spawns() is scanned instead)", Native950QuestHooks.shownRows(m, 4002));
    }

    /** A module whose npcIds() parks the first index build it takes part in until released (a slow build on another thread). */
    static final class Parking implements Native950QuestModule {
        final java.util.concurrent.CountDownLatch entered = new java.util.concurrent.CountDownLatch(1), release = new java.util.concurrent.CountDownLatch(1);
        final java.util.concurrent.atomic.AtomicBoolean armed = new java.util.concurrent.atomic.AtomicBoolean();
        public int key() { return 61024; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] npcIds() {
            if (armed.compareAndSet(true, false)) {
                entered.countDown();
                try { release.await(10, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
            return new int[0];
        }
    }

    /**
     * The JUnit gate caught this race: a world thread (started by an earlier suite) built the index from the module list
     * as it was BEFORE a test registered its module, and published it after the test's own build, so the test read an
     * index without its module. An index built at an older registration generation must be rebuilt, never served.
     */
    @Test public void aStaleIndexBuiltConcurrentlyIsNeverServed() throws Exception {
        Parking parking = new Parking();
        Rows m = new Rows();
        Native950QuestRegistry.registerTestModule(parking);
        Thread world = null;
        try {
            parking.armed.set(true);
            world = new Thread(() -> Native950QuestHooks.shownRows(parking, 1), "quest-seam-world");
            world.start();
            assertTrue("the other thread's build copied the module list and is parked", parking.entered.await(10, java.util.concurrent.TimeUnit.SECONDS));
            Native950QuestRegistry.registerTestModule(m);             // after that copy: its build does not know m
            assertNotNull("this thread's own build knows m", Native950QuestHooks.shownRows(m, 4001));
            parking.release.countDown(); world.join(10000);           // the parked build finishes and publishes its index
            assertFalse(world.isAlive());
            assertNotNull("the stale index (built before m registered) is never served", Native950QuestHooks.shownRows(m, 4001));
            assertEquals(2, Native950QuestHooks.shownRows(m, 4002).length);
        } finally {
            parking.release.countDown(); if (world != null) world.join(10000);
            Native950QuestRegistry.unregisterTestModule(m); Native950QuestRegistry.unregisterTestModule(parking);
        }
    }
}

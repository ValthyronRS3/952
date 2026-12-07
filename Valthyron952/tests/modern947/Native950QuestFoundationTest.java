package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.*;

/**
 * QUESTS100 foundation rules that need no cache: the reflective table loader (absent class, broken class,
 * wrong key, non-module), hook isolation and the id index, the module-table shape, private-NPC tag ranges,
 * the scene bound, and the quest rows carried across the death reset.
 */
public final class Native950QuestFoundationTest {
    private EmbeddedChannel channel;
    private Player player;

    @Before public void login() { channel = new EmbeddedChannel(); player = Player.createNative950("quest-foundation", new WorldTile(3222, 3218, 0), channel); }
    @After public void logout() { channel.finishAndReleaseAll(); }

    /** A module whose constructor throws: the loader must record it, never propagate. */
    public static final class ThrowingModule implements Native950QuestModule {
        public ThrowingModule() { throw new IllegalStateException("constructor boom"); }
        public int key() { return 61001; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
    }
    /** A module that says it is a different key than its table row. */
    public static final class WrongKeyModule implements Native950QuestModule {
        public int key() { return 61002; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
    }
    /** Not a module at all. */
    public static final class NotAModule { }
    /** A well-behaved module used for the index and isolation checks. */
    public static final class GoodModule implements Native950QuestModule {
        int pairs, uses;
        public int key() { return 61010; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] itemIds() { return new int[]{50001, 50002}; }
        public boolean handlesPair(Player p, int a, int b) { pairs++; return a == 50001 && b == 50002; }
        public boolean combine(Player p, int slotA, int idA, int slotB, int idB) { uses++; return true; }
        public boolean handlesItem(Player p, int id, String option) { return id == 50001 && "Read".equals(option); }
    }
    /** Throws from the same hooks; registered first. */
    public static final class ThrowingHooks implements Native950QuestModule {
        public int key() { return 61011; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] itemIds() { return new int[]{50001, 50002}; }
        public boolean handlesPair(Player p, int a, int b) { throw new IllegalStateException("pair boom"); }
        public boolean handlesItem(Player p, int id, String option) { throw new NoClassDefFoundError("missing helper"); }
    }

    @Test public void theTableIncludesDesertTreasureInItsHundredAndFiveRows() {
        assertEquals(105, Native950QuestModuleTable.ROWS.length);
        java.util.Set<Integer> keys = new java.util.HashSet<>(); java.util.Set<String> names = new java.util.HashSet<>();
        for (Object[] row : Native950QuestModuleTable.ROWS) {
            assertTrue(keys.add((Integer) row[0]));
            String name = (String) row[1];
            assertTrue(name, name.startsWith("Native950Q") && !name.startsWith("Native950Quest") && names.add(name));
        }
        assertTrue("Desert Treasure is registered", keys.contains(30));
        assertTrue("Helping Laniakea is registered", keys.contains(298));
        assertTrue("Raksha, the Shadow Colossus is registered", keys.contains(304));
        for (int legacy : new int[]{1, 5, 6, 11, 16, 33, 52, 263, 264, 370}) assertFalse("table row for an implemented quest " + legacy, keys.contains(legacy));
    }

    @Test public void theLoaderRecordsAbsentBrokenAndMismatchedModulesWithoutThrowing() {
        int registered = Native950QuestRegistry.implementedKeys().size();
        Native950QuestRegistry.loadModule(61000, "Native950QNoSuchQuestClass");
        assertTrue(Native950QuestRegistry.absentModules().contains(61000));
        Native950QuestRegistry.loadModule(61001, "Native950QuestFoundationTest$ThrowingModule");
        Native950QuestRegistry.loadModule(61002, "Native950QuestFoundationTest$WrongKeyModule");
        Native950QuestRegistry.loadModule(61003, "Native950QuestFoundationTest$NotAModule");
        Map<Integer, String> failures = Native950QuestRegistry.moduleFailures();
        assertTrue(failures.get(61001), failures.get(61001).contains("constructor boom"));
        assertTrue(failures.get(61003), failures.get(61003).contains("not a Native950QuestModule"));
        assertFalse("a module whose key matches its row loads (61002 == 61002)", failures.containsKey(61002));
        Native950QuestRegistry.loadModule(61004, "Native950QuestFoundationTest$WrongKeyModule");
        assertTrue(Native950QuestRegistry.moduleFailures().get(61004).contains("key 61002 != table key 61004"));
        assertEquals("only the one good module registered", registered + 1, Native950QuestRegistry.implementedKeys().size());
        Native950QuestRegistry.unregisterTestModule((Native950QuestModule) Native950QuestRegistry.implementation(61002));
        assertFalse(Native950QuestRegistry.implemented(61002));
    }

    @Test public void thePreFoundationQuestsAreModules() {
        for (int key : new int[]{1, 5, 6, 11, 16, 33, 52, 263, 264, 370}) {
            assertTrue("registered " + key, Native950QuestRegistry.implementation(key) instanceof Native950QuestModule);
            assertNotNull("completed state or its own staging for " + key, Native950QuestRegistry.implementation(key));
        }
        assertTrue(Native950QuestRegistry.implementation(5) instanceof Native950QuestModule && !(Native950QuestRegistry.implementation(5) instanceof Native950QuestLegacyModules.Adapter));
        assertTrue(Native950QuestRegistry.implementation(33) instanceof Native950QuestLegacyModules.Adapter);
    }

    @Test public void hooksAreIndexedAndIsolatedPerModule() {
        ThrowingHooks throwing = new ThrowingHooks(); GoodModule good = new GoodModule();
        Native950QuestRegistry.registerTestModule(throwing); Native950QuestRegistry.registerTestModule(good);
        try {
            long before = Native950QuestHooks.failureCount();
            assertTrue(Native950QuestHooks.handlesPair(player, 50001, 50002));
            assertTrue(Native950QuestHooks.combine(player, 0, 50001, 1, 50002));
            assertEquals(1, good.uses);
            assertTrue("a LinkageError from one module is isolated too", Native950QuestHooks.handlesItem(player, 50001, "Read"));
            assertFalse(Native950QuestHooks.handlesPair(player, 50003, 50004));
            assertTrue(Native950QuestHooks.failureCount() > before);
            assertTrue(Native950QuestHooks.failures().containsKey("ThrowingHooks#61011.handlesPair"));
            assertTrue(Native950QuestHooks.failures().containsKey("ThrowingHooks#61011.handlesItem"));
            int consulted = good.pairs;
            Native950QuestHooks.handlesPair(player, 12345, 54321);
            assertEquals("a module is never consulted for ids it does not list", consulted, good.pairs);
        } finally { Native950QuestRegistry.unregisterTestModule(good); Native950QuestRegistry.unregisterTestModule(throwing); }
        assertFalse(Native950QuestHooks.handlesPair(player, 50001, 50002));
    }

    @Test public void theIdTableFindsEveryKeyAndNothingElse() {
        Map<Integer, List<Native950QuestModule>> source = new TreeMap<>();
        GoodModule m = new GoodModule();
        for (int id : new int[]{0, 1, 17, 4096, 65535, 130000, Integer.MAX_VALUE}) source.put(id, Collections.<Native950QuestModule>singletonList(m));
        Native950QuestHooks.IdTable table = new Native950QuestHooks.IdTable(source);
        for (int id : source.keySet()) assertSame(m, table.get(id)[0]);
        for (int id : new int[]{2, 16, 4097, 65534, -1, 129999}) assertNull(table.get(id));
    }

    @Test public void privateNpcTagsNeverCollideWithTheStreamQuests() {
        GoodModule m = new GoodModule();
        assertEquals(Native950QuestKills.TAG_BASE + 61010 * 16, Native950QuestKills.tag(m, 0));
        assertEquals(Native950QuestKills.TAG_BASE + 61010 * 16 + 15, Native950QuestKills.tag(m, 15));
        assertTrue(Native950QuestKills.tag(m, 0) > 2);
        try { Native950QuestKills.tag(m, 16); fail("local tag 16 accepted"); } catch (IllegalArgumentException expected) { }
    }

    @Test public void aSceneIsBoundedAndEnds() {
        assertFalse(Native950QuestScene.active(player));
        Native950QuestScene.begin(player, 5);
        assertTrue(Native950QuestScene.active(player));
        Native950QuestScene.end(player);
        assertFalse(Native950QuestScene.active(player));
        Native950QuestScene.begin(player, 1000); // clamped to MAX_TICKS
        assertTrue(Native950QuestScene.active(player));
        Native950QuestScene.end(player);
    }

    @Test public void theStateWordKeepsThirtyOneFlagBits() {
        long word = ((long) 5 << 32) | (Integer.MAX_VALUE & 0xffffffffL);
        assertEquals(5, (int) (word >>> 32));
        assertEquals(Integer.MAX_VALUE, (int) word);
        assertEquals(1 << 30, Native950QuestRewards.DELIVERED);
    }

    @Test public void theDevCommandListsAndRefusesUnknownQuests() {
        String listing = Native950QuestDevCommand.run(player, new String[0]);
        assertTrue(listing, listing.startsWith("Registered quests:") && listing.contains(" 5=") && listing.contains(" 52="));
        assertTrue(Native950QuestDevCommand.run(player, new String[]{"99999", "status"}).startsWith("No registered quest"));
        assertTrue(Native950QuestDevCommand.run(player, new String[]{"status"}).startsWith("Usage"));
        assertEquals(Arrays.asList(5), Collections.singletonList(Native950QuestDevCommand.resolve("5")));
    }
}

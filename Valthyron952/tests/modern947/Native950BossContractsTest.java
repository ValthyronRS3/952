package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.*;

/**
 * BOSSES contracts step (C0, FOUNDATION 3.1): the checks of the boss foundation that need neither the 950 cache nor a
 * shared-file hook - the module table (every roster "port" key and system key present with its never-reused id, budgets,
 * class naming), the reflective registry and test-module seam, the id index, the dispatcher's isolation, owner-first
 * death precedence and standing rows, identity parsing, the battle (roster, timeline, script, abort-after-3, deferred
 * mutations), randomness, the clock, attack/DoT validation, the defence order, the neutral skeletons and the tag 40/41
 * constant scan. C0-2 adds: every H1-H47 call site is wired in its shared file (a source scan, the merge guard), the
 * combat owner's {@code attachEncounter/detachEncounter/fight} stubs, {@code rollsForTest} and the
 * {@code Utils.advanceClockForTests} gate. The production-tick seams ({@code tickForTest}, {@code manualTicksForTest})
 * need the JVM-wide world thread and are checked by {@code Native950WorldTestSeamsTest}.
 */
public final class Native950BossContractsTest {
    /** understand/roster.json "port" keys (24 Sep 2026), roster order; the table must contain each (presence, not equality). */
    static final String[] ROSTER_PORT_KEYS = {
        "general-graardor", "commander-zilyana", "kree-arra", "kril-tsutsaroth", "nex", "nex-angel-of-death", "vindicta-gorvek",
        "helwyr", "twin-furies", "gregorovic", "telos", "vorago", "araxxor", "the-magister", "legiones", "solak", "king-black-dragon",
        "kalphite-queen", "exiled-kalphite-queen", "kalphite-king", "corporeal-beast", "giant-mole", "chaos-elemental", "dagannoth-kings",
        "bork", "queen-black-dragon", "barrows-brothers", "rise-of-the-six", "tztok-jad", "har-aken", "demon-flash-mob",
        "temple-of-aminishi", "dragonkin-laboratory", "the-shadow-reef"};
    /** The 13 system keys (FOUNDATION 2.1). */
    static final String[] SYSTEM_KEYS = {
        "sys:boss-instances", "sys:boss-rewards", "sys:standing", "sys:lair-state", "sys:wave-minigames", "sys:wilderness-areas",
        "sys:gwd1-dungeon", "sys:boss-hud", "sys:heart-of-gielinor", "sys:rotations-enrage", "sys:world-event-scheduler",
        "sys:elite-dungeons", "sys:boss-portals"};

    private EmbeddedChannel channel;
    private Player player;
    private final List<Native950BossModule> registered = new ArrayList<Native950BossModule>();
    private final List<Native950BossBattle> opened = new ArrayList<Native950BossBattle>();
    private long savedTime;

    @Before public void setUp() {
        savedTime = World.currentTime;
        channel = new EmbeddedChannel();
        player = Player.createNative950("boss-contracts", new WorldTile(3222, 3218, 0), channel);
    }

    @After public void tearDown() {
        for (Native950BossBattle b : opened) if (!b.closed()) b.close();
        for (Native950BossModule m : registered) Native950BossRegistry.unregisterTestModule(m);
        Native950BossRandom.overrideForTests(null);
        Native950PlayerDefensives.install(null);
        World.currentTime = savedTime;
        channel.finishAndReleaseAll();
    }

    private <M extends Native950BossModule> M register(M m) { Native950BossRegistry.registerTestModule(m); registered.add(m); return m; }
    private Native950BossBattle track(Native950BossBattle b) { opened.add(b); return b; }

    // ================================================================= module table

    @Test public void tableListsEveryRosterPortKeyAndSystemKeyWithUniqueIds() {
        Map<String, Integer> ids = new HashMap<String, Integer>();
        Set<Integer> seen = new HashSet<Integer>();
        for (Object[] row : Native950BossModuleTable.ROWS) {
            assertEquals("row shape {id, key, class, budget}", 4, row.length);
            assertTrue(row[0] instanceof Integer && row[1] instanceof String && row[2] instanceof String && row[3] instanceof Integer);
            int id = (Integer) row[0];
            assertTrue("id in 1..0xFFFE: " + id, id >= 1 && id < Native950BossModuleTable.TEST_MODULE_ID);
            assertTrue("duplicate id " + id, seen.add(id));
            assertNull("duplicate key " + row[1], ids.put((String) row[1], id));
        }
        for (String key : ROSTER_PORT_KEYS) assertTrue("roster port key missing from the table: " + key, ids.containsKey(key));
        for (String key : SYSTEM_KEYS) assertTrue("system key missing from the table: " + key, ids.containsKey(key));
        assertEquals(34, ROSTER_PORT_KEYS.length);
        assertEquals(13, SYSTEM_KEYS.length);
    }

    /** Ids are never reused: every id C0 assigned keeps its key (rows may be appended, never renumbered). */
    @Test public void assignedIdsAreStable() {
        Map<String, Integer> expected = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < SYSTEM_KEYS.length; i++) expected.put(SYSTEM_KEYS[i], i + 1);
        for (int i = 0; i < ROSTER_PORT_KEYS.length; i++) expected.put(ROSTER_PORT_KEYS[i], 101 + i);
        for (Map.Entry<String, Integer> e : expected.entrySet()) {
            Object[] row = Native950BossModuleTable.row(e.getKey());
            assertNotNull(e.getKey(), row);
            assertEquals("id of " + e.getKey(), e.getValue(), row[0]);
            assertEquals(e.getValue().intValue(), Native950BossRegistry.moduleId(e.getKey()));
        }
    }

    @Test public void budgetsFitTheTag40Field() {
        int sum = 0;
        for (Object[] row : Native950BossModuleTable.ROWS) {
            int budget = (Integer) row[3];
            assertTrue(row[1] + " budget 0.." + Native950BossModuleTable.MAX_BUDGET + ": " + budget, budget >= 0 && budget <= Native950BossModuleTable.MAX_BUDGET);
            assertEquals(budget, Native950BossRegistry.budget((String) row[1]));
            sum += budget;
        }
        assertTrue("sum of budgets " + sum + " <= " + Native950BossModuleTable.FIELD_BOUND, sum <= Native950BossModuleTable.FIELD_BOUND);
        assertEquals(Native950BossModuleTable.FIELD_BOUND, Native950BossState.FIELD_BOUND);
    }

    @Test public void classNamesFollowTheConvention() {
        for (Object[] row : Native950BossModuleTable.ROWS)
            assertTrue(row[1] + " -> " + row[2], Native950BossModuleTable.conventional((String) row[1], (String) row[2]));
        assertEquals("Native950BKingBlackDragon", Native950BossModuleTable.camelClass("king-black-dragon"));
        assertEquals("Native950BNexAngelOfDeath", Native950BossModuleTable.camelClass("nex-angel-of-death"));
        assertEquals("Native950BSysGwd1Dungeon", Native950BossModuleTable.camelClass("sys:gwd1-dungeon"));
        assertFalse(Native950BossModuleTable.conventional("king-black-dragon", "Native950BossKingBlackDragon"));
        assertFalse(Native950BossModuleTable.conventional("sys:standing", "Native950BStanding"));
        assertFalse(Native950BossModuleTable.conventional("bork", "Native950BBorks"));
    }

    // ================================================================= registry

    @Test public void everyTableRowIsAccountedForAndNothingFailed() {
        Set<String> landed = new HashSet<String>();
        for (Native950BossModule m : Native950BossRegistry.modules()) landed.add(m.key());
        Set<String> absent = Native950BossRegistry.absent();
        Map<String, String> failures = Native950BossRegistry.failures();
        assertTrue("module load failures: " + failures, failures.isEmpty());
        for (Object[] row : Native950BossModuleTable.ROWS) {
            String key = (String) row[1];
            int where = (landed.contains(key) ? 1 : 0) + (absent.contains(key) ? 1 : 0) + (failures.containsKey(key) ? 1 : 0);
            assertEquals(key + " is exactly one of landed/absent/failed", 1, where);
        }
    }

    /** A module whose constructor throws. */
    public static final class ThrowingModule implements Native950BossModule {
        public ThrowingModule() { throw new IllegalStateException("constructor boom"); }
        public String key() { return "test:throwing"; }
    }
    /** A module answering another key. */
    public static final class WrongKeyModule implements Native950BossModule {
        public String key() { return "test:other"; }
    }
    public static final class NotAModule { }
    public static final class LoadableModule implements Native950BossModule {
        public String key() { return "test:loadable"; }
    }

    @Test public void loaderSeparatesAbsentBrokenAndLoadedClasses() {
        assertNull(Native950BossRegistry.instantiate("test:none", "Native950BNoSuchBossClassAnywhere"));
        assertLoadFailure("test:throwing", "Native950BossContractsTest$ThrowingModule", "constructor boom");
        assertLoadFailure("test:wrong", "Native950BossContractsTest$WrongKeyModule", "table key");
        assertLoadFailure("test:not", "Native950BossContractsTest$NotAModule", "is not a Native950BossModule");
        Native950BossModule loaded = Native950BossRegistry.instantiate("test:loadable", "Native950BossContractsTest$LoadableModule");
        assertNotNull(loaded);
        assertEquals("test:loadable", loaded.key());
        assertNull("instantiate registers nothing", Native950BossRegistry.module("test:loadable"));
    }

    private static void assertLoadFailure(String key, String simpleName, String reason) {
        try { Native950BossRegistry.instantiate(key, simpleName); fail(simpleName + " should fail to load"); }
        catch (Native950BossRegistry.LoadFailure expected) { assertTrue(expected.getMessage(), expected.getMessage().contains(reason)); }
    }

    @Test public void testModulesRegisterLastWithTheTestIdAndNoBudget() {
        int before = Native950BossRegistry.generation();
        Native950BossModule m = register(new Native950BossModule() { public String key() { return "test:registry"; } });
        assertTrue(Native950BossRegistry.generation() > before);
        List<Native950BossModule> all = Native950BossRegistry.modules();
        assertSame(m, all.get(all.size() - 1));
        assertSame(m, Native950BossRegistry.module("test:registry"));
        assertEquals(Native950BossModuleTable.TEST_MODULE_ID, Native950BossRegistry.moduleId("test:registry"));
        assertEquals(0, Native950BossRegistry.budget("test:registry"));
        assertEquals(-1, Native950BossRegistry.moduleId("test:unknown"));
        try { Native950BossRegistry.registerTestModule(new Native950BossModule() { public String key() { return "test:registry"; } }); fail("duplicate key"); }
        catch (IllegalStateException expected) { }
        Native950BossRegistry.unregisterTestModule(m);
        registered.remove(m);
        assertNull(Native950BossRegistry.module("test:registry"));
    }

    // ================================================================= id index

    @Test public void idTableFindsEveryKeyAndMissesTheRest() {
        Map<Integer, List<Native950BossModule>> source = new TreeMap<Integer, List<Native950BossModule>>();
        Native950BossModule a = new Native950BossModule() { public String key() { return "a"; } };
        Native950BossModule b = new Native950BossModule() { public String key() { return "b"; } };
        int[] ids = {0, 1, 50, 1816, 65535, 131071, Integer.MAX_VALUE, -7};
        for (int id : ids) source.put(id, Arrays.asList(a, b));
        for (int i = 2000; i < 2600; i += 3) source.put(i, Collections.singletonList(a));
        Native950BossHooks.IdTable table = new Native950BossHooks.IdTable(source);
        assertEquals(source.size(), table.size);
        for (int id : ids) assertArrayEquals(new Native950BossModule[]{a, b}, table.get(id));
        for (int i = 2000; i < 2600; i++) {
            if ((i - 2000) % 3 == 0) assertArrayEquals(new Native950BossModule[]{a}, table.get(i));
            else assertNull(table.get(i));
        }
        assertNull(table.get(2)); assertNull(table.get(Integer.MIN_VALUE));
        assertNull(new Native950BossHooks.IdTable(Collections.<Integer, List<Native950BossModule>>emptyMap()).get(0));
    }

    // ================================================================= dispatcher

    /** A module that claims NPC 9001 option 1, object 9002 option 2, item 9003 and suppresses/adopts two rows. */
    static final class ClaimingModule implements Native950BossModule {
        final String key; int interactions, uses, adopted; final WorldTile grave;
        ClaimingModule(String key, WorldTile grave) { this.key = key; this.grave = grave; }
        public String key() { return key; }
        public int[] npcIds() { return new int[]{9001}; }
        public int[] objectIds() { return new int[]{9002}; }
        public int[] itemIds() { return new int[]{9003}; }
        public boolean handlesNpc(Player p, NPC n, int option) { return option == 1; }
        public void interactNpc(Player p, NPC n, int option) { interactions++; }
        public boolean acceptsObject(Player p, WorldObject o, int option) { return option == 2; }
        public void useObject(Player p, WorldObject o, int option) { uses++; }
        public boolean handlesItem(Player p, int id, String option) { return "Rub".equals(option); }
        public boolean visible(Player viewer, NPC n) { return n.getX() != 3000; }
        public WorldTile graveTile(Player p) { return grave; }
        public int populateRegion(int region) { return region == 12850 ? 2 : 0; }
        public void adopt(NPC standing) { adopted++; }
        public List<Native950BossStanding.Row> standing() {
            return Arrays.asList(new Native950BossStanding.Row(9001, 3200, 3200, 0, Native950BossStanding.Action.SUPPRESS, key, "test legacy row"),
                    new Native950BossStanding.Row(9001, 3201, 3201, 0, Native950BossStanding.Action.ADOPT, key, "test table row"));
        }
    }

    /** Throws from every hook it overrides, including its id lists. */
    static final class ThrowingHooks implements Native950BossModule {
        public String key() { return "test:throws"; }
        public int[] npcIds() { return new int[]{9001, -5}; }
        public int[] objectIds() { throw new IllegalStateException("objectIds boom"); }
        public boolean handlesNpc(Player p, NPC n, int option) { throw new IllegalStateException("claim boom"); }
        public boolean visible(Player viewer, NPC n) { throw new IllegalStateException("visible boom"); }
        public int populateRegion(int region) { throw new StackOverflowError("populate boom"); }
        public void worldTick() { throw new AssertionError("tick boom"); }
        public String examineNpc(Player p, NPC n) { throw new IllegalStateException("examine boom"); }
    }

    @Test public void dispatcherRoutesClaimsAndIsolatesEveryFailure() {
        ThrowingHooks throwing = register(new ThrowingHooks());
        ClaimingModule claiming = register(new ClaimingModule("test:claims", new WorldTile(3100, 3100, 0)));
        long failures = Native950BossHooks.failureCount();
        NPC npc = NPC.createNative950(9001, new WorldTile(3222, 3219, 0), 1);
        NPC hidden = NPC.createNative950(9001, new WorldTile(3000, 3219, 0), 1);
        NPC other = NPC.createNative950(9100, new WorldTile(3222, 3219, 0), 1);

        assertTrue("the second module claims after the first threw", Native950BossHooks.handlesNpc(player, npc, 1));
        assertFalse(Native950BossHooks.handlesNpc(player, npc, 3));
        assertFalse("unindexed NPC", Native950BossHooks.handlesNpc(player, other, 1));
        Native950BossHooks.interactNpc(player, npc, 1);
        assertEquals(1, claiming.interactions);
        assertTrue(Native950BossHooks.visible(player, npc));
        assertFalse("a module hides its NPC", Native950BossHooks.visible(player, hidden));
        assertTrue(Native950BossHooks.visible(player, other));
        assertNull(Native950BossHooks.examineNpc(player, npc));

        WorldObject object = new WorldObject(9002, 10, 0, 3222, 3220, 0);
        assertTrue(Native950BossHooks.acceptsObject(player, object, 2));
        assertFalse("option 6 (examine) and unowned options are never claimed", Native950BossHooks.acceptsObject(player, object, 6));
        Native950BossHooks.useObject(player, object, 2);
        assertEquals(1, claiming.uses);
        assertTrue(Native950BossHooks.handlesItem(player, 9003, "Rub"));
        assertFalse(Native950BossHooks.handlesItem(player, 9003, "Drop"));

        assertEquals("throwing populate isolated, the other counted", 2, Native950BossHooks.populateRegion(12850));
        Native950BossHooks.worldTick();
        assertTrue("every failure isolated and counted", Native950BossHooks.failureCount() - failures >= 5);
        Map<String, Integer> byHook = Native950BossHooks.failures();
        assertTrue(byHook.toString(), byHook.containsKey("ThrowingHooks#test:throws.visible"));
        assertTrue(byHook.toString(), byHook.containsKey("ThrowingHooks#test:throws.worldTick"));
        List<String> audit = Native950BossHooks.audit();
        assertTrue(audit.toString(), audit.toString().contains("negative id -5"));
        assertTrue(audit.toString(), audit.toString().contains("objectIds() threw"));
        assertNotNull(throwing);
    }

    @Test public void standingRowsSuppressAndAdoptExactTiles() {
        ClaimingModule claiming = register(new ClaimingModule("test:standing", null));
        assertTrue(Native950BossHooks.suppressesStanding(9001, 3200, 3200, 0));
        assertFalse("tile-precise", Native950BossHooks.suppressesStanding(9001, 3200, 3201, 0));
        assertFalse("an ADOPT row is not suppressed", Native950BossHooks.suppressesStanding(9001, 3201, 3201, 0));
        Native950BossHooks.placed(NPC.createNative950(9001, new WorldTile(3201, 3201, 0), 1));
        assertEquals(1, claiming.adopted);
        Native950BossHooks.placed(NPC.createNative950(9001, new WorldTile(3200, 3200, 0), 1));
        assertEquals("a SUPPRESS row is never adopted", 1, claiming.adopted);
        // a second module naming the same row is reported, the first row wins
        register(new ClaimingModule("test:standing-dup", null));
        assertTrue(Native950BossStanding.problems().toString().contains("duplicate standing row"));
        assertEquals("test:standing", Native950BossStanding.row(9001, 3200, 3200, 0).owner);
        try { new Native950BossStanding.Row(1, 2, 3, 4, Native950BossStanding.Action.SUPPRESS, "k", "r"); fail("plane 4"); }
        catch (IllegalArgumentException expected) { }
    }

    @Test public void deathPolicyAsksTheContextOwnerFirst() {
        WorldTile firstGrave = new WorldTile(3100, 3100, 0), ownerGrave = new WorldTile(3150, 3150, 0);
        register(new ClaimingModule("test:first", firstGrave));
        ClaimingModule owner = register(new ClaimingModule("test:owner", ownerGrave));
        assertEquals("table order without a context", firstGrave, Native950BossHooks.graveTile(player));
        Native950BossBattle battle = track(Native950BossBattle.open(owner, null, null,
                Native950BossAreas.rect(3215, 3210, 3230, 3225, 0), Native950BossRandom.scripted(0.5)));
        assertEquals("the owner of the public battle containing the player answers first", ownerGrave, Native950BossHooks.graveTile(player));
        battle.close();
        assertEquals(firstGrave, Native950BossHooks.graveTile(player));
        assertNull("no module answers: the (null) defaults", Native950BossHooks.safeDeath(player));
        assertNull(Native950BossHooks.teleportRefusal(player, null));
        assertNull(Native950BossHooks.logoutRequest(player));
    }

    @Test public void neutralEntriesAnswerTheirFailSafes() {
        assertFalse(Native950BossHooks.walkRefused(player));
        assertEquals(-1, Native950BossHooks.profileAccuracy(null));
        assertFalse(Native950BossHooks.rewardsDeath(NPC.createNative950(50, new WorldTile(2269, 4697, 0), 5), player));
        assertFalse(Native950BossHooks.allowsGraphic(new com.rs.game.Graphics(1000)));
        assertFalse(Native950BossHooks.allowsTransform(NPC.createNative950(50, new WorldTile(2269, 4697, 0), 5), 51));
        assertFalse(Native950BossHooks.extraPlayerMasks(player, null, 1));
        assertFalse(Native950BossHooks.handleButton(player, null));
        assertFalse(Native950BossHooks.text(player, null));
        assertEquals(61, Native950BossHooks.ITEM_ON_OBJECT_MODE);
        assertTrue(Native950BossHooks.devCommand(player, new String[0]).startsWith("Boss modules:"));
        assertTrue(Native950BossHooks.devCommand(player, new String[]{"no-such-boss"}).contains("No registered boss module"));
    }

    // ================================================================= identity

    private static Properties identity(String key, String kills, String forms) {
        Properties p = new Properties();
        p.setProperty("key", key); p.setProperty("name", "Test Boss"); p.setProperty("killIds", kills); p.setProperty("forms", forms);
        return p;
    }

    @Test public void identityParsesAndRejectsInvalidRows() {
        Properties p = identity("test-boss", "50", "50,51");
        p.setProperty("hardModeKillIds", "51"); p.setProperty("hardMode.50", "51"); p.setProperty("credit.51", "other-boss");
        p.setProperty("beastsStruct", "28652"); p.setProperty("maxPlayers", "200"); p.setProperty("timerMaxPlayers", "1");
        Native950BossKey k = Native950BossKey.parse("test-boss", p);
        assertTrue(k.kills(50)); assertTrue(k.kills(51)); assertTrue(k.hardMode(51)); assertFalse(k.hardMode(50));
        assertEquals(51, k.hardModeForm(50)); assertEquals(-1, k.hardModeForm(51));
        assertEquals("other-boss", k.alsoCredits.get(51));
        assertEquals(28652, k.beastsStruct); assertEquals(-1, k.log); assertEquals(200, k.maxPlayers);
        assertInvalid(identity("wrong", "50", "50"), "does not match");
        assertInvalid(identity("test-boss", "30970", "30970"), "size-1 cache copy");
        assertInvalid(identity("test-boss", "21000", "21000"), "size-1 cache copy");
        assertInvalid(identity("test-boss", "50", "51"), "not listed in forms");
        assertInvalid(identity("test-boss", "", "50"), "at least one id");
        assertInvalid(identity("test-boss", "50,50", "50"), "twice");
        assertNull("system keys have no identity", Native950BossKey.of("sys:standing"));
    }

    private static void assertInvalid(Properties p, String reason) {
        try { Native950BossKey.parse("test-boss", p); fail("expected " + reason); }
        catch (IllegalStateException expected) { assertTrue(expected.getMessage(), expected.getMessage().contains(reason)); }
    }

    @Test public void reverseIndexCoversLandedKeysAndReportsSharedKillIds() {
        final Native950BossKey one = Native950BossKey.parse("test-one", identity("test-one", "9101", "9101,9102"));
        final Native950BossKey two = Native950BossKey.parse("test-two", identity("test-two", "9101", "9101"));
        Native950BossKey.registerTestKey(one);
        Native950BossKey.registerTestKey(two);
        try {
            assertNull("not landed yet", Native950BossKey.forNpc(9102));
            register(new Native950BossModule() { public String key() { return "test-one"; } });
            assertSame(one, Native950BossKey.forNpc(9102));
            assertTrue("forms are indexed for the NPC hooks", Native950BossHooks.modules().size() > 0);
            register(new Native950BossModule() { public String key() { return "test-two"; } });
            assertTrue(Native950BossKey.problems().toString(), Native950BossKey.problems().toString().contains("kill id 9101 is claimed by test-one and test-two"));
        } finally {
            Native950BossKey.unregisterTestKey("test-one");
            Native950BossKey.unregisterTestKey("test-two");
        }
    }

    // ================================================================= battle

    private static final class FakeAccess implements Native950MeleeCombat.Access {
        public void activate(NPC npc) { }
        public boolean player(Player p) { return true; }
        public boolean npc(NPC n) { return true; }
        public boolean clear(WorldTile tile) { return true; }
        public boolean reach(Entity a, Entity b) { return a.getPlane() == b.getPlane(); }
        public boolean approach(Player p, NPC n) { return true; }
    }

    private static Native950MeleeCombat testCombat() {
        return new Native950MeleeCombat(Thread.currentThread(), new FakeAccess(), new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return true; }
            public int damage(int maximum) { return maximum; }
        }, p -> new Native950MeleeCombat.Loadout(0, 0, 0, 4, -1, -1));
    }

    private static Native950NpcCombatProfile profile() { return new Native950NpcCombatProfile(12353, 1, 2, 100, 8, 8, 10, 5, 3, 10, -1, -1, -1, 2, 12); }

    @Test public void timelineRunsDueTimersFifoThenTheScriptAndReArmsEvery() {
        World.currentTime = 1000;
        Native950BossBattle b = track(Native950BossBattle.forTests(testCombat(), null, Native950BossRandom.scripted(0.5)));
        final List<String> log = new ArrayList<String>();
        final int[] every = {0};
        b.after(2, "a", x -> log.add("a"));
        b.after(0, "b", x -> log.add("b"));
        b.after(0, "c", x -> log.add("c"));
        b.every(3, "e", x -> { log.add("e" + (++every[0])); return every[0] < 2; });
        Native950BossBattle.Timer cancelled = b.after(1, "x", x -> log.add("x"));
        cancelled.cancel();
        b.setScript(x -> log.add("script@" + World.currentTime));
        for (long t = 1000; t <= 1010; t++) { World.currentTime = t; b.runCombatStep(); }
        assertEquals(Arrays.asList("b", "c", "script@1000", "script@1001", "a", "script@1002", "e1", "script@1003", "script@1004",
                "script@1005", "e2", "script@1006", "script@1007", "script@1008", "script@1009", "script@1010"), log);
        assertTrue(cancelled.done());
        assertTrue("finished timers are dropped", b.timers().isEmpty());
    }

    @Test public void threeConsecutiveFailingStepsAbortTheBattle() {
        World.currentTime = 50;
        Native950BossBattle b = track(Native950BossBattle.forTests(testCombat(), null, Native950BossRandom.scripted(0.5)));
        long before = Native950BossHooks.failureCount();
        final boolean[] fail = {true};
        b.setScript(x -> { if (fail[0]) throw new IllegalStateException("script boom"); });
        b.runCombatStep(); b.runCombatStep();
        fail[0] = false; b.runCombatStep();                 // a clean step resets the count
        fail[0] = true; b.runCombatStep(); b.runCombatStep();
        assertFalse(b.closed());
        b.runCombatStep();
        assertTrue("aborted after the third consecutive failing step", b.closed());
        assertEquals(5, Native950BossHooks.failureCount() - before);
        try { b.after(1, "late", x -> { }); fail("closed battles refuse timers"); } catch (IllegalStateException expected) { }
    }

    @Test public void rosterFreezesAtTheClockStartAndParticipantsComeFromTheLedger() {
        World.currentTime = 10;
        Native950MeleeCombat combat = testCombat();
        Native950BossBattle b = track(Native950BossBattle.forTests(combat, null, Native950BossRandom.scripted(0.5)));
        EmbeddedChannel otherChannel = new EmbeddedChannel();
        try {
            Player other = Player.createNative950("boss-contracts-2", new WorldTile(3223, 3218, 0), otherChannel);
            b.roster().admit(player); b.roster().admit(player);
            assertEquals(1, b.roster().members().size());
            assertEquals(-1L, b.startTick()); assertEquals(0L, b.elapsedTicks());
            b.startClock();
            b.roster().admit(other);
            assertEquals(Arrays.asList(player), b.roster().atStart());
            assertEquals(2, b.roster().members().size());
            World.currentTime = 25;
            assertEquals(15L, b.elapsedTicks());
            b.startClock();
            assertEquals("startClock runs once", 10L, b.startTick());
            b.roster().release(player);
            assertFalse(b.roster().contains(player));

            NPC npc = b.spawn(12353, new WorldTile(3222, 3219, 0), profile(), new Native950BossEncounter() { });
            npc.addReceivedDamage(player, 5);
            npc.addReceivedDamage(other, 12);
            Map<Player, Integer> ledger = b.participants();
            assertEquals(Integer.valueOf(50), ledger.get(player));
            assertEquals(Integer.valueOf(120), ledger.get(other));
            b.recordDamage(player, 30);
            World.currentTime = 30;
            b.recordDamage(other, 40);
            assertEquals(Integer.valueOf(40), b.participantsSince(30).get(other));
            assertNull(b.participantsSince(30).get(player));
            b.recordAggressionTick(other); b.recordAggressionTick(other);
            assertEquals(2L, b.aggressionTicks(other));
            b.resetParticipants();
            assertTrue(b.participants().isEmpty());
            assertEquals(0L, b.aggressionTicks(other));
        } finally { otherChannel.finishAndReleaseAll(); }
    }

    @Test public void mutationsDuringAPassApplyAfterIt() {
        Native950MeleeCombat combat = testCombat();
        Native950BossBattle b = track(Native950BossBattle.forTests(combat, null, Native950BossRandom.scripted(0.5)));
        NPC deferred;
        Native950BossBattle.beginPass();
        try {
            deferred = b.spawn(12353, new WorldTile(3222, 3219, 0), profile(), new Native950BossEncounter() { });
            assertSame("the battle knows the NPC at once", b, Native950BossBattle.of(deferred));
            assertFalse("not placed during the pass", combat.supports(deferred));
            assertNull(b.fight(deferred));
        } finally { Native950BossBattle.endPass(); }
        assertTrue("placed right after the pass", combat.supports(deferred));
        assertNotNull(b.fight(deferred));
        assertSame(deferred, b.fight(deferred).npc());
        Native950BossBattle.beginPass();
        try { b.remove(deferred); assertSame(b, Native950BossBattle.of(deferred)); }
        finally { Native950BossBattle.endPass(); }
        assertNull("removed after the pass", Native950BossBattle.of(deferred));
        assertNull(Native950BossCombat.fight(deferred));
        try { Native950BossBattle.endPass(); fail("unbalanced endPass"); } catch (IllegalStateException expected) { }
    }

    @Test public void hardModeIsChosenBeforeTheFirstSpawnAndCloseForgetsTheNpcs() {
        Native950BossBattle b = track(Native950BossBattle.forTests(testCombat(), null, Native950BossRandom.scripted(0.5)));
        b.setHardMode(true); b.setHardMode(false);
        NPC npc = b.spawn(12353, new WorldTile(3222, 3219, 0), profile(), new Native950BossEncounter() { });
        try { b.setHardMode(true); fail("after the first spawn"); } catch (IllegalStateException expected) { }
        try { b.spawn(12353, new WorldTile(3222, 3219, 0), new Native950BossEncounter() { }); fail("no identity, no profile lookup"); }
        catch (IllegalStateException expected) { }
        b.setPhase(2); assertEquals(2, b.phase());
        b.setState("phase-two"); assertEquals("phase-two", b.state(String.class));
        try { b.state(Integer.class); fail("wrong state type"); } catch (ClassCastException expected) { }
        assertEquals(Native950BossLoot.Kind.MOST_DAMAGE, b.lootPolicy().kind);
        assertEquals(Native950BossBattle.AddRewards.ORDINARY, b.addRewards(1234));
        b.setAddRewards(1234, Native950BossBattle.AddRewards.NONE);
        assertEquals(Native950BossBattle.AddRewards.NONE, b.addRewards(1234));
        assertTrue(Native950BossBattle.live().contains(b));
        b.close();
        assertTrue(b.closed());
        assertNull(Native950BossBattle.of(npc));
        assertFalse(Native950BossBattle.live().contains(b));
        try { b.spawn(12353, new WorldTile(3222, 3219, 0), profile(), new Native950BossEncounter() { }); fail("closed"); }
        catch (IllegalStateException expected) { }
    }

    @Test public void refusalsAreAttributedToTheEntitysBattle() {
        Native950BossBattle b = track(Native950BossBattle.forTests(testCombat(), null, Native950BossRandom.scripted(0.5)));
        NPC npc = b.spawn(12353, new WorldTile(3222, 3219, 0), profile(), new Native950BossEncounter() { });
        Native950BossHooks.refused(npc, "spotanim", 2);
        Native950BossHooks.refused(npc, "spotanim", 1);
        Native950BossHooks.refused(NPC.createNative950(1, new WorldTile(3222, 3219, 0), 1), "spotanim", 5);
        assertEquals(3, Native950BossPresentation.refusals(b));
        assertEquals(Integer.valueOf(3), Native950BossPresentation.refusalReasons(b).get("spotanim"));
    }

    // ================================================================= randomness and clock

    @Test public void randomSourcesAreDeterministicWhereTheyMustBe() {
        Native950BossRandom r = Native950BossRandom.scripted(0.0, 0.5, 0.99);
        assertEquals(0.0, r.unit(), 0); assertEquals(0.5, r.unit(), 0); assertEquals(0.99, r.unit(), 0); assertEquals(0.0, r.unit(), 0);
        r = Native950BossRandom.scripted(0.0, 0.5, 0.99);
        assertEquals(1, r.between(1, 6)); assertEquals(4, r.between(1, 6)); assertEquals(6, r.between(1, 6));
        assertEquals("a single value consumes nothing", 7, r.between(7, 7));
        assertEquals(1, r.between(1, 6));
        r = Native950BossRandom.scripted(0.2, 0.8);
        assertTrue(r.chance(0.5)); assertFalse(r.chance(0.5));
        assertEquals(1.0, r.round(), 0);
        r = Native950BossRandom.scripted(0.1, 0.5, 0.9);
        List<String> pool = Arrays.asList("melee", "dragonfire", "special");
        double[] weights = {1, 2, 0};
        assertEquals("melee", r.weighted(pool, weights)); assertEquals("dragonfire", r.weighted(pool, weights)); assertEquals("dragonfire", r.weighted(pool, weights));
        assertEquals("x", Native950BossRandom.scripted(0.3).pick(Collections.singletonList("x")));
        Native950BossRandom s1 = Native950BossRandom.seeded(42), s2 = Native950BossRandom.seeded(42);
        for (int i = 0; i < 50; i++) assertEquals(s1.between(0, 1000), s2.between(0, 1000));
        int ones = 0; Native950BossRandom seeded = Native950BossRandom.seeded(7);
        for (int i = 0; i < 10000; i++) if (seeded.weighted(pool, weights).equals("melee")) ones++;
        assertTrue("weights 1:2 give about a third: " + ones, ones > 3100 && ones < 3570);
        Native950BossRandom pinned = Native950BossRandom.scripted(0.25);
        Native950BossRandom.overrideForTests(() -> pinned);
        assertSame(pinned, Native950BossRandom.live());
        Native950BossRandom.overrideForTests(null);
        assertNotSame(pinned, Native950BossRandom.live());
        double live = Native950BossRandom.live().unit();
        assertTrue(live >= 0 && live < 1);
        assertEquals(3, Native950BossRandom.scripted(0.5).dropRolls().between(3, 3));
        assertEquals(49, Native950BossRandom.scripted(0.99).clueRolls().applyAsInt(50));
        for (double bad : new double[]{-0.1, 1.0, Double.NaN})
            try { Native950BossRandom.scripted(bad); fail("sample " + bad); } catch (IllegalArgumentException expected) { }
        try { Native950BossRandom.scripted(0.5).weighted(pool, new double[]{0, 0, 0}); fail("zero weights"); } catch (IllegalArgumentException expected) { }
    }

    @Test public void clockConvertsWikiSecondsToTicks() {
        assertEquals(3, Native950BossClock.ticks(1.8));
        assertEquals(120, Native950BossClock.ticks(72));
        assertEquals(83, Native950BossClock.ticks(50));
        assertEquals(45, Native950BossClock.ticks(27));
        assertEquals(0, Native950BossClock.ticks(0));
        World.currentTime = 777;
        assertEquals(777L, Native950BossClock.now());
        try { Native950BossClock.ticks(-1); fail("negative"); } catch (IllegalArgumentException expected) { }
        try { Native950BossClock.ticks(Double.POSITIVE_INFINITY); fail("infinite"); } catch (IllegalArgumentException expected) { }
    }

    // ================================================================= attacks, DoTs, defences

    @Test public void attackBuilderAppliesTheDefaultsOfItsType() {
        Native950BossAttack melee = Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Melee").range(0, 864).build();
        assertEquals(0.5, melee.prayer(), 0); assertEquals(Native950BossAttack.Accuracy.ROLL, melee.accuracy());
        assertTrue(melee.deflectable()); assertEquals(Hit.HitLook.MELEE_DAMAGE, melee.look()); assertEquals(0, melee.style());
        assertEquals(Native950BossAttack.Resolve.LANDING, melee.resolve()); assertTrue(melee.prayerModifiers());
        Native950BossAttack hard = Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Blast").range(100, 200).hardness(Native950BossAttack.Hardness.HARD).build();
        assertEquals(0.0, hard.prayer(), 0); assertEquals(Native950BossAttack.Accuracy.ALWAYS, hard.accuracy());
        assertFalse(hard.deflectable()); assertEquals(Hit.HitLook.REGULAR_DAMAGE, hard.look()); assertEquals(-1, hard.style());
        Native950BossAttack breath = Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Dragonfire").range(0, 4960).dragonfire("KBD")
                .binds(11).drains(0, 2).poisons(100).adrenaline(-50).telegraphTicks(2).build();
        assertEquals("KBD", breath.dragonfireTier()); assertEquals(2, breath.telegraphTicks());
        assertEquals("[BIND(11), DRAIN(0:2), POISON(100), ADRENALINE(-50)]", breath.effects().toString());
        Native950BossAttack jad = Native950BossAttack.of(Native950BossAttack.Type.RANGED).name("Range").range(0, 970).prayer(Native950BossAttack.BLOCKS).build();
        assertEquals(1.0, jad.prayer(), 0);
        Native950BossAttack big = Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Enrage").range(0, 100000).hardness(Native950BossAttack.Hardness.SOFT).oversized().build();
        assertEquals(100000, big.maxLifePoints());
        Native950BossAttack rolled = Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Roll").range(5, 5).build();
        assertEquals(5.0, rolled.roll(null, Native950BossRandom.scripted(0.5)), 0);
        Native950BossAttack follow = Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Follow-up").range(10, 10).hardness(Native950BossAttack.Hardness.HARD).build();
        assertSame(follow, Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Barrage").range(0, 10).onMiss(follow).build().onMiss());
    }

    @Test public void attackBuilderRefusesInvalidAttacks() {
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).range(0, 10), "wiki name");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a"), "range(...) or lifePoints(...)");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a").range(10, 5), "min <= max");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a").range(0, 40000), "32767");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a").range(-1, 5), "0 <= min");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("a").range(0, 5), "hardness");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("a").range(0, 5).hardness(Native950BossAttack.Hardness.SOFT), "TYPELESS only");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a").range(0, 5).prayer(1.5), "[0,1]");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("a").range(0, 5).hardness(Native950BossAttack.Hardness.SOFT).prayer(0.5), "forced to 0");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("a").range(0, 5).hardness(Native950BossAttack.Hardness.SOFT).accuracy(Native950BossAttack.Accuracy.ROLL), "defenceType");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a").range(0, 5).dragonfire("KBD"), "MAGIC only");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("a").range(0, 5).hardness(Native950BossAttack.Hardness.HARD).deflectable(true), "deflected");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.RANGED).name("a").range(0, 5).look(Hit.HitLook.MELEE_DAMAGE), "contradicts");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a").range(0, 5).binds(0), "positive");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a").range(0, 5).splash(0, Native950BossAttack.Splash.SAME, 0), "needs a radius");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a").range(0, 5).splash(2, Native950BossAttack.Splash.FALLOFF, 0), "falloffPerTile");
        assertRefused(Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("a").range(0, 5).telegraphTicks(-1), "telegraphTicks");
        assertEquals(3, Native950BossAttack.of(Native950BossAttack.Type.NECROMANCY).name("a").range(0, 5).build().style());
    }

    private static void assertRefused(Native950BossAttack.Builder builder, String reason) {
        try { builder.build(); fail("expected refusal: " + reason); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage() + " should mention " + reason, expected.getMessage().contains(reason)); }
    }

    @Test public void dotBuilderNeedsAnEndAndATypedDamage() {
        Native950BossDot dot = Native950BossDot.builder("bleed").interval(2).maxHits(5).lifePoints((l, r) -> 100)
                .type(Native950BossAttack.Type.TYPELESS, Native950BossAttack.Hardness.SOFT).build();
        assertEquals(Native950BossDot.Stacking.REPLACE, dot.stacking());
        assertEquals(2, dot.interval());
        assertDotRefused(Native950BossDot.builder("x").interval(0).maxHits(1).lifePoints((l, r) -> 1).type(Native950BossAttack.Type.MELEE, null), "interval");
        assertDotRefused(Native950BossDot.builder("x").interval(1).lifePoints((l, r) -> 1).type(Native950BossAttack.Type.MELEE, null), "needs an end");
        assertDotRefused(Native950BossDot.builder("x").interval(1).maxHits(1).type(Native950BossAttack.Type.MELEE, null), "lifePoints");
        assertDotRefused(Native950BossDot.builder("x").interval(1).maxHits(1).lifePoints((l, r) -> 1).type(Native950BossAttack.Type.TYPELESS, null), "hardness");
        assertDotRefused(Native950BossDot.builder("").interval(1).maxHits(1).lifePoints((l, r) -> 1).type(Native950BossAttack.Type.MELEE, null), "key");
        Native950BossDot cleared = Native950BossDot.builder("virus").interval(1).clearWhen(p -> true).lifePoints((l, r) -> 1).type(Native950BossAttack.Type.MAGIC, null).stacking(Native950BossDot.Stacking.STACK).build();
        assertEquals(Native950BossDot.Stacking.STACK, cleared.stacking());
    }

    private static void assertDotRefused(Native950BossDot.Builder builder, String reason) {
        try { builder.build(); fail("expected refusal: " + reason); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage() + " should mention " + reason, expected.getMessage().contains(reason)); }
    }

    private static Native950BossFight.Incoming hit(double lp, int style, Native950BossFight.Kind kind) {
        return new Native950BossFight.Incoming(null, null, lp, Hit.HitLook.MELEE_DAMAGE, style, kind, null, false, -1);
    }

    @Test public void defencesApplyImmunityThenPrayerThenSoftThenHardCap() {
        Native950BossDefences d = Native950BossDefences.builder().immune(1, 2).prayer(0).softCap(2000, 0.5).hardCap(3000).build();
        assertEquals("style immunity", 0.0, d.apply(hit(5000, 1, Native950BossFight.Kind.BASIC)), 0);
        assertEquals("NPC prayer blocks its style", 0.0, d.apply(hit(5000, 0, Native950BossFight.Kind.BASIC)), 0);
        assertEquals("under the soft cap", 1500.0, d.apply(hit(1500, 3, Native950BossFight.Kind.ABILITY)), 0);
        assertEquals("soft cap: 2000 + (2800 - 2000) * 0.5", 2400.0, d.apply(hit(2800, 3, Native950BossFight.Kind.ABILITY)), 0);
        assertEquals("soft cap then hard cap: 2000 + 3000 * 0.5 = 3500 -> 3000", 3000.0, d.apply(hit(5000, 3, Native950BossFight.Kind.ABILITY)), 0);
        assertEquals("typeless (-1) passes immunity and prayer", 1000.0, d.apply(hit(1000, -1, Native950BossFight.Kind.HAZARD)), 0);
        Native950BossDefences familiars = Native950BossDefences.builder().immuneToFamiliars(true).build();
        assertEquals(0.0, familiars.apply(hit(400, 0, Native950BossFight.Kind.FAMILIAR)), 0);
        assertEquals(400.0, familiars.apply(hit(400, 0, Native950BossFight.Kind.BASIC)), 0);
        assertEquals("the split halves compose to apply", d.apply(hit(2800, 3, Native950BossFight.Kind.BASIC)),
                d.afterIncoming(d.beforeIncoming(hit(2800, 3, Native950BossFight.Kind.BASIC))), 0);
        Native950BossFight.Incoming in = hit(900, 2, Native950BossFight.Kind.BASIC);
        d.apply(in);
        assertEquals("apply is pure", 900.0, in.lifePoints(), 0);
        try { Native950BossDefences.builder().softCap(3000, 0.5).hardCap(2000).build(); fail("soft cap above hard cap"); } catch (IllegalArgumentException expected) { }
        try { Native950BossDefences.builder().immune(4).build(); fail("style 4"); } catch (IllegalArgumentException expected) { }
        try { Native950BossDefences.builder().threshold(100).build(); fail("threshold 100"); } catch (IllegalArgumentException expected) { }
    }

    // ================================================================= small complete classes

    @Test public void hitDisplayMarksByIdentityUntilCleared() {
        Hit a = new Hit(player, 10, Hit.HitLook.REGULAR_DAMAGE, 0), b = new Hit(player, 10, Hit.HitLook.REGULAR_DAMAGE, 0);
        Native950BossHitDisplay.clear();
        Native950BossHitDisplay.mark(a, Native950BossHitDisplay.Kind.TYPELESS);
        assertEquals(Native950BossHitDisplay.Kind.TYPELESS, Native950BossHitDisplay.kind(a));
        assertNull("identity, never equals", Native950BossHitDisplay.kind(b));
        Native950BossHooks.worldTick();
        assertNull("H23 clears last tick's marks", Native950BossHitDisplay.kind(a));
        assertEquals(Native950BossHitDisplay.Kind.NECROMANCY, Native950BossHitDisplay.of(Native950BossAttack.Type.NECROMANCY));
        assertEquals(Native950BossHitDisplay.Kind.TYPELESS, Native950BossHitDisplay.of(Native950BossAttack.Type.TYPELESS));
    }

    @Test public void playerDefensivesAreTheIdentityUntilInstalled() {
        Native950BossAttack a = Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Melee").range(0, 10).build();
        assertSame(Native950PlayerDefensives.IDENTITY, Native950PlayerDefensives.active());
        assertEquals(123.5, Native950PlayerDefensives.active().incoming(player, a, 123.5), 0);
        Native950PlayerDefensives.install((p, attack, lp) -> lp / 2);
        assertEquals(50.0, Native950PlayerDefensives.active().incoming(player, a, 100), 0);
        Native950PlayerDefensives.install(null);
        assertSame(Native950PlayerDefensives.IDENTITY, Native950PlayerDefensives.active());
    }

    @Test public void areasRectUnionAndWatch() {
        Native950BossAreas.Area lair = Native950BossAreas.rect(2289, 4712, 2255, 4678, 0);
        assertTrue(lair.contains(new WorldTile(2255, 4678, 0))); assertTrue(lair.contains(new WorldTile(2289, 4712, 0)));
        assertFalse(lair.contains(new WorldTile(2290, 4700, 0))); assertFalse(lair.contains(new WorldTile(2260, 4700, 1)));
        assertEquals(new WorldTile(2255, 4678, 0), lair.anchor());
        Native950BossAreas.Area both = Native950BossAreas.union(lair, Native950BossAreas.rect(3000, 3000, 3001, 3001, 1));
        assertTrue(both.contains(new WorldTile(3001, 3000, 1)));
        assertSame(lair, lair.mapped(null));
        final List<String> events = new ArrayList<String>();
        Native950BossAreas.Watch watch = new Native950BossAreas.Watch(Native950BossAreas.rect(3220, 3215, 3225, 3220, 0), (p, in) -> events.add(in ? "in" : "out"));
        watch.moved(player, 3219, 3218, 0);
        assertEquals(Collections.singletonList("in"), events);
        assertTrue(watch.inside(player));
        watch.moved(player, 3221, 3218, 0);
        assertEquals("no event while staying inside", 1, events.size());
        player.setLocation(new WorldTile(3230, 3218, 0));
        watch.moved(player, 3222, 3218, 0);
        assertEquals(Arrays.asList("in", "out"), events);
        assertFalse(watch.inside(player));
    }

    @Test public void valueObjectsOfTheSkeletonsValidate() {
        assertEquals(1.0 / 2500, Native950BossPets.chance(0, 0, 2500, 1), 1e-12);
        assertEquals(2.0 / 2500, Native950BossPets.chance(500, 0, 2500, 1), 1e-12);
        assertEquals(10.0 / 2500, Native950BossPets.chance(4000, 1000, 2500, 1), 1e-12);
        assertEquals("P pets raise the threshold", 1.0 / 2500, Native950BossPets.chance(999, 0, 2500, 2), 1e-12);
        assertEquals(Native950BossLoot.Kind.TOP_N_RARE, Native950BossLoot.Policy.topNRare(3, 0.1, "uniques").kind);
        assertEquals(Native950BossLoot.Kind.CONTAINER, Native950BossLoot.Policy.container(Native950BossRewardContainers.Kind.CHEST, Native950BossLoot.Policy.eachParticipant(0.1)).kind);
        try { Native950BossLoot.Policy.eachParticipant(1.5); fail("share > 1"); } catch (IllegalArgumentException expected) { }
        assertEquals(Native950BossEntrances.Kind.START_PRIVATE, Native950BossEntrances.kindOf("Private encounter"));
        assertEquals(Native950BossEntrances.Kind.REJOIN_PRIVATE, Native950BossEntrances.kindOf("Rejoin last instance"));
        assertEquals(Native950BossEntrances.Kind.ENTER_PUBLIC, Native950BossEntrances.kindOf("Public encounter"));
        assertNull(Native950BossEntrances.kindOf("Activate"));
        Native950BossEntrances.Entrance e = new Native950BossEntrances.Entrance(77834, new WorldTile(3051, 3521, 0),
                new String[]{"Activate", "Public encounter", "Private encounter"}, new Native950BossEntrances.Kind[]{null, Native950BossEntrances.Kind.ENTER_PUBLIC, Native950BossEntrances.Kind.START_PRIVATE});
        assertNull(e.kind(1)); assertEquals(Native950BossEntrances.Kind.START_PRIVATE, e.kind(3)); assertNull(e.kind(6));
        try { new Native950BossEntrances.Entrance(1, new WorldTile(0, 0, 0), new String[]{"a"}, new Native950BossEntrances.Kind[]{null}); fail("claims nothing"); }
        catch (IllegalArgumentException expected) { }
        Native950Instances.Template template = Native950Instances.Template.timed("kbd", new WorldTile(33, 9, 0), new Native950Instances.Copy(280, 584, 8, 8, 0, 0, 0, 0, 0));
        Native950BossInstanceSpec spec = Native950BossInstanceSpec.builder("king-black-dragon").template(template).arrival(new WorldTile(2273, 4681, 0))
                .exit(new WorldTile(3051, 3520, 0)).maxPlayers(200).timerMaxPlayers(1).onBuilt(s -> { }).build();
        assertEquals(60, spec.lifetimeMinutes()); assertEquals(6000L, spec.lifetimeTicks());
        Native950Instances.Template untimed = new Native950Instances.Template("ordinary", new WorldTile(2273, 4681, 0), new Native950Instances.Copy(280, 584, 8, 8, 0, 0, 0, 0, 0));
        try { Native950BossInstanceSpec.builder("x").template(untimed).arrival(new WorldTile(2273, 4681, 0)).exit(new WorldTile(3051, 3520, 0)).onBuilt(s -> { }).build(); fail("accepted an ordinary template for a boss instance"); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("timed template")); }
        try { Native950BossInstanceSpec.builder("x").template(template).arrival(new WorldTile(3200, 3200, 0)).exit(new WorldTile(0, 0, 0)).onBuilt(s -> { }).build(); fail("arrival outside"); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("arrival")); }
        assertEquals(-1, Native950BossHardMode.form("no-such-key", 50));
        Native950BossKey k = Native950BossKey.parse("test-boss", identity("test-boss", "50", "50"));
        assertEquals("Your Test Boss kill count is: 7.", Native950BossKillCount.message(k, 7, false));
        assertFalse(Native950BossKillCount.MESSAGE_VERIFIED);
    }

    @Test public void implementedServicesAndExplicitRemainingContracts() {
        assertNull(Native950BossStatus.walkRefusal(player)); assertNull(Native950BossStatus.eatRefusal(player));
        assertNull(Native950BossStatus.teleportRefusal(player)); assertNull(Native950BossStatus.attackRefusal(player));
        assertEquals(1, Native950BossStatus.apply(player, "k", 1, 5, new Native950BossStatus.Spec()).stacks());
        Native950BossStatus.clearAll(player);
        assertFalse(Native950BossQuestGates.satisfied(player, 113)); assertNotNull(Native950BossQuestGates.refusal(player, 113, "enter"));
        assertEquals(Native950BossQuestGates.Mode.ENFORCED, Native950BossQuestGates.mode(113));
        assertEquals(Native950BossQuestGates.Mode.ENFORCED, Native950BossQuestGates.mode(32));
        assertEquals(Native950BossQuestGates.Mode.ENFORCED, Native950BossQuestGates.mode(4));
        assertNull(Native950BossDeath.graveTile(player)); assertNull(Native950BossDeath.respawnTile(player));
        assertNull(Native950BossDeath.safeDeath(player)); assertNull(Native950BossDeath.teleportRefusal(player));
        assertFalse(Native950BossRewards.handles(NPC.createNative950(50, new WorldTile(2269, 4697, 0), 5)));
        assertEquals(-1, Native950BossProfiles.accuracy(profile(), 0));
        assertFalse(Native950BossPresentation.allowsGraphic(new com.rs.game.Graphics(1000)));
        assertNull(Native950BossInstances.of(player));
        try { Native950BossDropTables.table("king-black-dragon", 50, false); fail("drops require cache verification"); }
        catch (IllegalStateException expected) { assertTrue(expected.getMessage().contains("cache")); }
        assertNull(Native950BossState.get(player, "king-black-dragon", 0));
        assertEquals(40, Native950BossState.TAG); assertEquals(41, Native950BossRewardContainers.TAG);
        Native950BossHud.track(null, null); Native950BossWaves.hud(null, 1);
        // Valid HUD writes need the paired cache and are exercised by native wave acceptance.
        try { Native950BossWaves.hud(player, 64); fail("wave HUD exceeded six-bit domain"); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("six-bit")); }
        assertNotNull(Native950BossProfiles.profile("king-black-dragon", 50));
        assertNotNull(Native950BossAttacks.load("king-black-dragon"));
        try { Native950BossInstances.create(player, null, new Native950BossInstances.Settings()); fail("accepted a null instance spec"); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("spec")); }
        try { Native950Dragonfire.resolve(player, null, 100); fail("accepted a null dragonfire attack"); }
        catch (IllegalArgumentException expected) { }
        try { Native950BossLairState.register("k", 1, 2, v -> v, false, 0); fail("unregistered module"); }
        catch (IllegalArgumentException expected) { }
        assertNull("No wave run exists for this unattached player", Native950BossWaves.of(player));
        assertTrue(Native950BossRotations.current("vorago") >= 0);
        assertEquals(0, Native950BossEnrage.get(player, "telos"));
        assertNotLanded(() -> Native950BossGwd1.zarosAccess(player), "gwd1-dungeon not landed");
        assertNotLanded(() -> Native950BossHeart.hasAncientSigil(player), "heart-of-gielinor not landed");
        assertNotLanded(() -> Native950BossWorldEvents.next("demon-flash-mob"), "world-event-scheduler not landed");
        assertNotLanded(() -> Native950BossEliteDungeons.of(player), "elite-dungeons not landed");
        assertNotLanded(() -> new Native950BossAcceptanceKit("u", new WorldTile(0, 0, 0)), "kit not landed");
        assertNotLanded(() -> Native950BossWire.forViewer(player), "kit not landed");
    }

    private static void assertNotLanded(Runnable call, String message) {
        try { call.run(); fail("expected: " + message); }
        catch (IllegalStateException expected) { assertTrue(expected.getMessage() + " should say " + message, expected.getMessage().contains(message)); }
    }

    // ================================================================= C0-2: shared-file call sites and engine seams

    private static final String CLIENT = "game/com/rs/game/player/client/";
    /** {hook, shared file, minimum number of lines that carry the hook's "BOSSES C0 H<n>" marker AND a boss call} (FOUNDATION 1.2). */
    private static final Object[][] CALL_SITES = {
        {"H1", "Native950Interactions", 1}, {"H2", "Native950Interactions", 1}, {"H3", "Native950Interactions", 1},
        {"H4", "Native950Interactions", 1}, {"H5", "Native950Interactions", 1}, {"H6", "Native950Interactions", 1},
        {"H7", "Native950Interactions", 1}, {"H8", "Native950Interactions", 1}, {"H9", "Native950Interactions", 1},
        {"H10", "Native950Interactions", 1}, {"H11", "Native950Interactions", 1}, {"H12", "Native950Interactions", 1},
        {"H13", "Native950Interactions", 1}, {"H14", "Native950Interactions", 1}, {"H15", "Native950Interactions", 2},
        {"H16", "Native950Interactions", 1}, {"H17", "Native950Interactions", 1}, {"H42", "Native950Interactions", 1},
        {"H18", "Native950Session", 1}, {"H19", "Native950Session", 1}, {"H20", "Native950Session", 1}, {"H41", "Native950Session", 1},
        {"H21", "Native950World", 1}, {"H22", "Native950World", 2}, {"H23", "Native950World", 1}, {"H39", "Native950World", 1},
        {"H24", "Native950Cities", 2}, {"H25", "Native950QuestNpcs", 1}, {"H26", "Native950AuthoredSources", 1},
        {"H27", "Native950Death", 1}, {"H28", "Native950Death", 1}, {"H28", "Native950MeleeCombat", 1},
        {"H29", "Native950DeathPolicy", 2}, {"H30", "Native950Gravestones", 1},
        {"H31", "Native950MagicTeleports", 1}, {"H31", "Native950LodestoneTeleport", 1}, {"H31", "Native950HousingTeleport", 1},
        {"H31", "Native950NecromancyAbilityExpansion", 1},
        {"H32", "Native950MeleeCombat", 1}, {"H33", "Native950MeleeCombat", 5},
        {"H34", "Native950EntityMasks", 1}, {"H34", "Native950PlayerEffects", 1}, {"H35", "Native950EntityMasks", 1},
        {"H36", "Native950EntityMasks", 1}, {"H47", "Native950EntityMasks", 1},
        {"H37", "../../../tools/modern/Native950CachePreflight", 1}, {"H38", "Native950DevelopmentCommands", 1},
        {"H40", "Native950ExitUi", 1}, {"H43", "Native950PlacedCreatureIndex", 3}, {"H45", "Native950CombatUnits", 1},
    };
    private static final Pattern MARKER = Pattern.compile("BOSSES C0 (H\\d+)\\b");

    private static List<String> lines(String file) throws IOException {
        Path path = Paths.get(CLIENT + file + ".java").normalize();
        assertTrue("run from a source tree root: " + path.toAbsolutePath(), Files.isRegularFile(path));
        return Arrays.asList(new String(Files.readAllBytes(path), StandardCharsets.ISO_8859_1).split("\r?\n"));
    }

    /** Every H1-H47 call site of FOUNDATION 1.2 is wired in its shared file (a merge or a rebase that drops one fails here). */
    @Test public void everyHookCallSiteIsWiredInItsSharedFile() throws IOException {
        Set<String> covered = new HashSet<String>();
        Map<String, List<String>> cache = new HashMap<String, List<String>>();
        for (Object[] site : CALL_SITES) {
            String hook = (String) site[0], file = (String) site[1];
            List<String> lines = cache.get(file);
            if (lines == null) cache.put(file, lines = lines(file));
            Pattern marker = Pattern.compile("BOSSES C0 " + hook + "\\b");
            int wired = 0;
            for (String line : lines)
                if (marker.matcher(line).find() && (line.contains("Native950BossHooks.") || line.contains("Native950BossRegistry.verifyModules()"))) wired++;
            assertTrue(hook + " in " + file + ": " + wired + " wired line(s), expected at least " + site[2], wired >= (Integer) site[2]);
            covered.add(hook);
        }
        // H32: first statement claims a boss kill's rewards, last statement runs the modules' onNpcDeath.
        boolean h32 = false;
        for (String line : lines("Native950MeleeCombat"))
            if (line.contains("public void death(NPC npc,Player player){if(Native950BossHooks.rewardsDeath(npc,player))return;")
                    && line.trim().endsWith("Native950BossHooks.onNpcDeath(player,npc); /* BOSSES C0 H32 */}")) h32 = true;
        assertTrue("H32 wraps the live Rewards.death lambda", h32);
        // H44: the bootstrap task.
        String bootstrap = String.join("\n", lines("Native950Bootstrap"));
        assertTrue(bootstrap.contains("BOSSES C0 H44") && bootstrap.contains("new Initialiser(\"Native950BossHooks.preload\"")
                && bootstrap.contains("Native950BossHooks.preload();"));
        covered.add("H44");
        // H46: every EntityMasks refusal goes through refuse(entity, reason, n), which keeps the global counter.
        String masks = String.join("\n", lines("Native950EntityMasks"));
        assertFalse("no refusal bypasses the per-entity attribution", masks.contains("REFUSALS.incrementAndGet()"));
        assertEquals("the one global counter update is inside refuse()", masks.indexOf("REFUSALS.addAndGet("), masks.lastIndexOf("REFUSALS.addAndGet("));
        assertTrue(masks.contains("BOSSES C0 H46") && masks.contains("Native950BossHooks.refused(entity, reason, n)"));
        covered.add("H46");
        for (int h = 1; h <= 47; h++) assertTrue("H" + h + " has a call-site check", covered.contains("H" + h));
        // No stray marker names a hook outside H1-H47.
        for (Map.Entry<String, List<String>> file : cache.entrySet())
            for (String line : file.getValue()) {
                Matcher m = MARKER.matcher(line);
                while (m.find()) { int n = Integer.parseInt(m.group(1).substring(1)); assertTrue(file.getKey() + ": " + line.trim(), n >= 1 && n <= 47); }
            }
    }

    /** Attaching registers an ordinary fighter and invokes the encounter exactly once. */
    @Test public void combatOwnerAttachRegistersAndCallsEncounterOnce() throws Exception {
        final Native950MeleeCombat combat = testCombat();
        final NPC npc = NPC.createNative950(12353, new WorldTile(3222, 3219, 0), 1);
        final int[] attached = {0};
        final Native950BossEncounter encounter = new Native950BossEncounter() {
            public void attached(Native950BossFight f) { attached[0]++; }
        };
        try {
            assertNull(combat.fight(npc));
            assertFalse(combat.supports(npc));
            Native950BossFight fight = combat.attachEncounter(npc, profile(), encounter, null);
            assertNotNull(fight);
            assertSame(npc, fight.npc());
            assertTrue("register(npc, profile): the ordinary Fighter exists", combat.supports(npc));
            assertSame(fight, combat.fight(npc));
            assertEquals("Encounter is attached once", 1, attached[0]);
            try { combat.attachEncounter(npc, profile(), encounter, null); fail("one encounter per NPC"); } catch (IllegalStateException expected) { }
            try { combat.attachEncounter(npc, profile(), null, null); fail("an encounter is required"); } catch (IllegalArgumentException expected) { }
            final String[] offThread = {null};
            Thread other = new Thread(() -> {
                try { combat.fight(npc); offThread[0] = "answered"; } catch (IllegalStateException expected) { offThread[0] = "refused"; }
            }, "not-the-combat-owner");
            other.start(); other.join(5000);
            assertEquals("the combat owner's thread only", "refused", offThread[0]);
            combat.detachEncounter(npc);
            assertNull(combat.fight(npc));
            assertFalse("detaching removes the encounter fighter", combat.supports(npc));
        } finally {
            combat.detachEncounter(npc);
        }
    }

    /** FOUNDATION 2.23: rollsForTest pins the owner's rolls; null restores the live rolls. */
    @Test public void rollsForTestPinsTheOwnersRollsAndNullRestoresTheLiveRolls() throws Exception {
        Native950MeleeCombat combat = testCombat();
        assertEquals("the fixture's rolls answer the default unit", 1.0, combat.familiarRoll(), 0.0);
        combat.rollsForTest(new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return false; }
            public int damage(int maximum) { return 0; }
            public double unit() { return 0.25; }
        });
        assertEquals(0.25, combat.familiarRoll(), 0.0);
        combat.rollsForTest(null);
        java.lang.reflect.Field field = Native950MeleeCombat.class.getDeclaredField("rolls");
        field.setAccessible(true);
        assertEquals("null restores the live rolls", "LiveRolls", field.get(combat).getClass().getSimpleName());
        double live = combat.familiarRoll();
        assertTrue(live >= 0.0 && live < 1.0);
    }

    /** FOUNDATION 2.23 / E29: the virtual clock seam moves Utils.currentTimeMillis only under -Dvalthyron952.testClock=true. */
    @Test public void clockSeamIsRefusedWithoutThePropertyAndOnlyMovesForward() {
        String property = com.rs.utils.Utils.TEST_CLOCK_PROPERTY;
        assertEquals("valthyron952.testClock", property);
        String was = System.getProperty(property);
        try {
            System.clearProperty(property);
            long before = com.rs.utils.Utils.currentTimeMillis();
            try { com.rs.utils.Utils.advanceClockForTests(3_600_000L); fail("refused without the property"); }
            catch (IllegalStateException expected) { assertTrue(expected.getMessage().contains(property)); }
            assertTrue("the clock did not move", com.rs.utils.Utils.currentTimeMillis() - before < 3_600_000L);
            System.setProperty(property, "true");
            long start = com.rs.utils.Utils.currentTimeMillis();
            com.rs.utils.Utils.advanceClockForTests(5L);
            assertTrue("advanced by at least 5 ms", com.rs.utils.Utils.currentTimeMillis() - start >= 5L);
            try { com.rs.utils.Utils.advanceClockForTests(-1L); fail("the test clock never moves back"); }
            catch (IllegalArgumentException expected) { }
        } finally {
            if (was == null) System.clearProperty(property); else System.setProperty(property, was);
        }
    }

    // ================================================================= tags 40/41 and foundation hygiene

    private static final String[] ROOTS = {"game", "content", "npc", "core", "network", "api"};
    private static final Pattern TAG_CONSTANT = Pattern.compile("\\b(TAG|FEATURE_TAG|FEATURE)\\s*=\\s*(\\d+)\\b");

    private static List<Path> sources() throws IOException {
        List<Path> out = new ArrayList<Path>();
        for (String root : ROOTS) {
            Path dir = Paths.get(root);
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> walk = Files.walk(dir)) { out.addAll(walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList())); }
        }
        return out;
    }

    /** FOUNDATION 1.5: feature tags 40 and 41 belong to the boss state and reward containers only (the C0 scan, repeated on this tree). */
    @Test public void featureTags40And41AreTheBossesAlone() throws IOException {
        List<Path> files = sources();
        assertTrue("run from a source tree root (game/ must exist under " + Paths.get("").toAbsolutePath() + ")", files.size() > 100);
        Map<Integer, List<String>> owners = new TreeMap<Integer, List<String>>();
        for (Path file : files) {
            String name = file.getFileName().toString();
            if (name.endsWith("Acceptance.java")) continue;
            String text = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
            if (!text.contains("TAG") && !text.contains("FEATURE")) continue;
            Matcher m = TAG_CONSTANT.matcher(text);
            while (m.find()) {
                int tag = Integer.parseInt(m.group(2));
                List<String> list = owners.get(tag);
                if (list == null) owners.put(tag, list = new ArrayList<String>());
                list.add(name);
            }
        }
        assertEquals(Collections.singletonList("Native950BossState.java"), owners.get(40));
        assertEquals(Collections.singletonList("Native950BossRewardContainers.java"), owners.get(41));
        assertTrue("the known tags are found: " + owners.keySet(), owners.containsKey(34) && owners.containsKey(26));
    }

    /** R1: foundation code never starts threads, sleeps, schedules on legacy task managers or draws unmanaged randomness. */
    @Test public void foundationFilesUseOnlyTheBossClockAndBossRandom() throws IOException {
        Path dir = Paths.get("game", "com", "rs", "game", "player", "client");
        String[] banned = {"ThreadLocalRandom", "Math.random", "new Random(", "Utils.random", "Thread.sleep", "WorldTasksManager", "CoresManager",
                "spawnTemporaryObject", "new Thread(", "System.currentTimeMillis"};
        int checked = 0;
        try (Stream<Path> list = Files.list(dir)) {
            for (Path file : list.collect(Collectors.toList())) {
                String name = file.getFileName().toString();
                if (!(name.startsWith("Native950Boss") && !name.equals("Native950BossRecords.java") || name.equals("Native950Dragonfire.java")
                        || name.equals("Native950PlayerDefensives.java")) || !name.endsWith(".java")) continue;
                String text = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
                for (String token : banned) assertFalse(name + " uses " + token, text.contains(token));
                checked++;
            }
        }
        assertTrue("foundation files found: " + checked, checked >= 50);
    }
}

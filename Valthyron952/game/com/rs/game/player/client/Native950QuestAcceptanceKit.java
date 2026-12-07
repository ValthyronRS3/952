package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

/**
 * The quest acceptance kit: a quest-agnostic layer over {@link Native950QuestTestFixture} so a quest's acceptance
 * reads like the wiki walkthrough while every step is still proved the hard way.
 *
 * <ul>
 * <li><b>Inputs are real.</b> Every NPC/object/backpack/worn-item option, item-on-X, pickup, attack, dialogue answer,
 *     interface button, ground click and typed number/text is an ISAAC-encrypted 950 client packet that goes through
 *     {@link Native950GameTransport} into the real router ({@link Native950Interactions}); the fixture asserts that
 *     exactly one decoded action reached it, and the kit then checks that decoded action against what it meant to send
 *     (every kit encoder, including dialogue Continue/option answers, replays, close-modal, ground-item Take and the
 *     completion screen's Continue). Forged and stale NPC/object inputs are sent from beside the target, where the
 *     right input would be answered, so their refusal is never merely "out of reach". The only server-side calls
 *     are <em>setup</em> ({@link #at}, {@link #give}, {@link #stage}, {@link #setPrerequisitesComplete},
 *     {@link #spawn} ...), never a quest step.</li>
 * <li><b>Options by label.</b> NPC options come from the drawn NPC form's cache menu, object options from the drawn
 *     multiloc form's cache options, backpack options from the item's cache captions (with the router's equipment
 *     caption mapping), worn-item options from the worn captions, dialogue choices from the script-5589 frame.</li>
 * <li><b>A client model from the wire.</b> Decrypted VARP/VARBIT frames are replayed in order into client varps
 *     (varbits as bit ranges of their base varp), so {@link #expectStage}, {@link #expectVarbit}, {@link #clientForm}
 *     and {@link #clientNpcForm} see what the client would see - a value the server set but never sent is caught.</li>
 * <li><b>Transcript, chat, jingles and mounts</b> are recorded from the frames ({@code npc: / me: / box: / menu:} lines,
 *     MESSAGE_GAME lines, MUSIC/MUSIC_JINGLE archives, IF_OPENSUB mounts). Expectations about "what just happened"
 *     ({@link #expectMessage}, {@link #expectChat}, {@link #expectLine}, {@link #expectTranscript}, {@link #expectOpened},
 *     {@link #expectCompleted}) look only at what arrived since the current <b>step</b> began: every world input
 *     (NPC/object/item/worn/use/pickup/kill/walk/button/typed input) starts a step; dialogue answers continue it.</li>
 * <li><b>Relog is the real save codec</b> in memory ({@link Native950QuestTestFixture#relog}); {@link #relog} checks the
 *     quest row, backpack, worn items, bank, XP, quest points and the republished quest variables.</li>
 * </ul>
 *
 * <p>Deterministic settling: world inputs tick {@link #settle} (3) times; item-on-item and item-on-NPC tick once;
 * backpack/worn options twice; dialogue answers never tick (the router answers them synchronously); server-side
 * backpack changes tick twice so the client has been shown the item before it is clicked (a click on a slot changed
 * this tick is refused as "That item has changed").
 *
 * <p>The kit does not depend on how a quest is registered (a legacy {@code registryEntry()} or a module loaded from
 * {@code Native950QuestModuleTable}): it only needs {@link Native950QuestRegistry#implemented} for the key under test.
 * See {@code notes/QUEST-TESTING-950.md}.
 */
final class Native950QuestAcceptanceKit implements AutoCloseable {
    interface Body { void run(Native950QuestAcceptanceKit k) throws Exception; }
    /** A step that is expected to fail an expectation (negative controls). */
    interface Failing { void run() throws Exception; }

    private static final Charset CP1252 = Charset.forName("windows-1252");
    /** Client opcodes, from {@code Native950Actions} (950 client thunk chains). */
    private static final int[] NPC_OPS = {60, 92, 27, 107, 13, 36};
    private static final int DIALOGUE_CLICK = 101, COUNT_DIALOGUE = 120, STRING_DIALOGUE = 17, WALK = 88;
    /** Backpack UI operations the client menu can send for cache options 1-5 (script 2410). */
    private static final int[] BACKPACK_UI_OPS = {1, 2, 3, 7, 8};
    static final int BACKPACK = 1473, BACKPACK_ITEMS = 5, WORN = 1462, WORN_ITEMS = 31, NATIVE_EXAMINE = 10;
    /** Ordinary logs: the filler {@link #fill} packs the backpack with. */
    static final int FILLER = 1511;
    /** Varp 1297: the client's quest-point counter. */
    static final int QUEST_POINTS_VARP = 1297;
    /** The wiki city overlays the live server enables (Start-950Server.ps1), for {@link #liveWorld}. */
    private static final String[] LIVE_OVERLAYS = {"valthyron952.cities", "valthyron952.lumbridgeOverlay", "valthyron952.ardougne",
            "valthyron952.falador", "valthyron952.varrock", "valthyron952.havenhythe", "valthyron952.rellekka", "valthyron952.yanille",
            "valthyron952.taverley", "valthyron952.alkharid", "valthyron952.edgeville"};

    final int key; final String name; final Native950QuestCatalog.Quest def;
    Native950QuestTestFixture f;
    /** Ticks after a world input. */
    int settle = 3;
    int checks, relogs, inputsBefore, negatives;
    private final List<NPC> tracked = new ArrayList<>();
    private final List<Native950QuestTestFixture> viewers = new ArrayList<>();
    private final List<Integer> stubbed = new ArrayList<>();
    private boolean fighting, liveSpawns;
    private String summary = "";

    // ---- client model, rebuilt from the frames of the current session ----
    private Native950QuestTestFixture seenFixture; private int seen;
    private final Map<Integer, Integer> clientVarps = new HashMap<>();
    // ---- recorded events (kit lifetime, across relogs); marks are indices into these lists ----
    private final List<String> transcript = new ArrayList<>(), chat = new ArrayList<>();
    private final List<Integer> audio = new ArrayList<>();
    /** IF_OPENSUB mounts as {root:host hash, interface}. */
    private final List<int[]> mounts = new ArrayList<>();
    private int transcriptMark, chatMark, audioMark, mountMark; private long rejectMark, inputMark;
    private String[] menu = new String[0];
    private int lastFace = -1, lastComponent = -1;
    // ---- mark() snapshot for expectXp / expectNoReward ----
    private double[] xpMark = new double[Skills.SKILL_NAME.length];
    private Map<Integer, Long> itemsMark = new HashMap<>();
    private int qpMark, statusMark, completionsMark; private long pouchMark;
    /** Every ground item in a loaded region at the mark (identity -> amount), and those regions. */
    private final Map<FloorItem, Integer> groundMark = new IdentityHashMap<>();
    private final Set<Integer> groundRegionsMark = new HashSet<>();

    // ================================================================================================ program
    /**
     * The whole acceptance program: spawns off, the read-only 950 cache from {@code args[0]}, NPC combat data, the quest
     * catalogue/completion/jingle pins, the quest's own {@code verifyCache} (obligation A), then {@code body} on the world
     * thread, cleanup, a {@code PASS <title>: ...} line and exit code 0 - or {@code FAIL <title>: <assertion>} and 1.
     */
    static void main(String[] args, String title, int key, WorldTile start, Body body) { main(args, title, key, VERIFY_REGISTERED, start, body); }
    /** Marker for {@link #main(String[], String, int, WorldTile, Body)}: verify through the registered implementation. */
    private static final Runnable VERIFY_REGISTERED = () -> { };
    static void main(String[] args, String title, int key, Runnable verifyCache, WorldTile start, Body body) {
        String[] result = {null};
        try {
            if (args.length < 1) throw new IllegalArgumentException("usage: <Acceptance> <flat 950 cache directory>");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
            Native950QuestCatalog.verify(); Native950QuestR6Pins.verify(); Native950QuestCompletion.verify();
            if (verifyCache == VERIFY_REGISTERED) verifyRegistered(key); else if (verifyCache != null) verifyCache.run();
            Native950World.getInstance().execute(() -> {
                try (Native950QuestAcceptanceKit k = new Native950QuestAcceptanceKit(key, "kit" + key, start)) {
                    body.run(k);
                    k.pump();
                    result[0] = k.checks + " checks, " + k.inputs() + " encrypted inputs, " + k.relogs + " in-memory save/relog rounds, "
                            + k.transcript.size() + " dialogue lines, " + k.negatives + " negative controls" + (k.summary.isEmpty() ? "" : "; " + k.summary);
                }
                return null;
            }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS " + title + ": " + result[0]);
            System.exit(0);
        } catch (Throwable t) {
            Throwable cause = t instanceof java.util.concurrent.ExecutionException && t.getCause() != null ? t.getCause() : t;
            System.out.println("FAIL " + title + ": " + cause);
            cause.printStackTrace(System.out);
            System.exit(1);
        }
    }

    /**
     * Obligation A without naming the quest's class: calls {@code verifyCacheBindings()} on the implementation the
     * registry holds for {@code key} (a quest module declares it; the kit finds it by reflection, so it does not depend
     * on the module interface). A registry entry without such a method fails: pass {@code verifyCache} explicitly. So
     * does one that only inherits an interface's default (the foundation module interface declares a no-op
     * {@code verifyCacheBindings()}): a verify that pins nothing is not a proof of obligation A.
     */
    static void verifyRegistered(int key) {
        Object quest = Native950QuestRegistry.implementation(key);
        if (quest == null) throw new AssertionError("quest " + key + " is not registered in Native950QuestRegistry");
        Method verify;
        try { verify = quest.getClass().getMethod("verifyCacheBindings"); }
        catch (NoSuchMethodException none) { throw new AssertionError("quest " + key + " (" + quest.getClass().getName() + ") has no verifyCacheBindings(); pass verifyCache to main()"); }
        if (verify.getDeclaringClass().isInterface())
            throw new AssertionError("quest " + key + " (" + quest.getClass().getName() + ") does not pin anything: its verifyCacheBindings() is only the default of "
                    + verify.getDeclaringClass().getName() + "; override verifyCacheBindings() (obligation A)");
        try { verify.setAccessible(true); verify.invoke(quest); }
        catch (java.lang.reflect.InvocationTargetException failed) { throw new AssertionError("verifyCacheBindings() failed for quest " + key + ": " + failed.getCause(), failed.getCause()); }
        catch (IllegalAccessException e) { throw new AssertionError(e); }
    }

    Native950QuestAcceptanceKit(int key, String username, WorldTile start) throws Exception {
        this.key = key; this.def = Native950QuestCatalog.get(key); this.name = username;
        check(def != null, "catalogue key " + key + " exists in enum 2252");
        check(Native950QuestRegistry.implemented(key), "quest " + key + " (" + def.name + ") is registered in Native950QuestRegistry");
        f = new Native950QuestTestFixture(username, start);
        seenFixture = f; pump(); mark();
    }

    /** Appends a plain description of what the program proved to the PASS line. */
    Native950QuestAcceptanceKit summary(String whatPassed) { summary = summary.isEmpty() ? whatPassed : summary + "; " + whatPassed; return this; }

    Player p() { return f.player; }
    int inputs() { int n = inputsBefore + f.inputs; for (Native950QuestTestFixture v : viewers) n += v.inputs; return n; }

    @Override public void close() {
        Player p = f.player;
        try {
            if (fighting) { Native950World.getInstance().nativeCombat().detach(p); fighting = false; }
            Native950QuestNpcs.onLogout(p);
            for (Native950QuestTestFixture v : viewers) { Native950QuestNpcs.onLogout(v.player); v.close(); }
            viewers.clear();
            f.close();
        } finally {
            for (NPC n : tracked) { Native950World.getInstance().removeAuthoredNpc(n); if (World.containsNPC(n)) World.removeNative950Npc(n); }
            tracked.clear();
            if (liveSpawns) Native950World.getInstance().setDataSpawnsEnabled(false);
        }
    }

    // ================================================================================================ world
    /**
     * Obligation B for authored NPCs: runs {@code populator} over the regions of {@code tiles} and requires exactly
     * {@code expected} placements, then a second pass that places none. Placed NPCs are removed on close.
     */
    Native950QuestAcceptanceKit populate(IntUnaryOperator populator, int expected, WorldTile... tiles) {
        Set<Integer> regions = regions(tiles);
        Set<NPC> before = npcsNow();
        int count = 0; for (int r : regions) count += populator.applyAsInt(r);
        trackNew(before);
        check(count == expected, "populator placed " + expected + " NPCs, got " + count);
        int again = 0; for (int r : regions) again += populator.applyAsInt(r);
        check(again == 0, "population is idempotent, second pass placed " + again);
        return this;
    }

    /**
     * The regions of {@code tiles} populated exactly as the live server does when a player first enters them: data
     * spawns ({@code data/npcs/spawns.json}) through the id-validity gate, the wiki city overlays the live launcher
     * enables, and every region populator {@code Native950World} runs (quest populators included). Use it to prove a
     * quest uses the NPC that already stands in the world instead of a duplicate. NPCs it adds are removed on close.
     */
    Native950QuestAcceptanceKit liveWorld(WorldTile... tiles) throws Exception {
        for (String overlay : LIVE_OVERLAYS) System.setProperty(overlay, "true");
        if (com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.native947SpawnRegions() == 0) com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.init();
        Native950World world = Native950World.getInstance();
        Set<NPC> before = npcsNow();
        if (!world.isDataSpawnsEnabled()) { world.setDataSpawnsEnabled(true); liveSpawns = true; }
        Region.Native950SpawnListener listener = Region.getNative950SpawnListener();
        check(listener != null, "the live spawn listener is installed");
        for (int r : regions(tiles)) listener.regionLoaded(r);
        Method drain = Native950World.class.getDeclaredMethod("drainSpawnRegions"); drain.setAccessible(true);
        drain.invoke(world);
        trackNew(before);
        f.sync(); pump();
        return this;
    }
    private static Set<Integer> regions(WorldTile... tiles) {
        Set<Integer> regions = new TreeSet<>();
        for (WorldTile t : tiles) { regions.add(t.getRegionId()); World.getRegion(t.getRegionId(), true); }
        return regions;
    }
    private static Set<NPC> npcsNow() { Set<NPC> s = Collections.newSetFromMap(new IdentityHashMap<>()); for (NPC n : World.getNPCs()) if (n != null) s.add(n); return s; }
    private void trackNew(Set<NPC> before) { for (NPC n : World.getNPCs()) if (n != null && !before.contains(n) && !tracked.contains(n)) tracked.add(n); }

    /** The live NPC with this id within 3 tiles of the tile. */
    NPC npc(int id, int x, int y, int plane) {
        WorldTile near = new WorldTile(x, y, plane);
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getPlane() == plane && n.withinDistance(near, 3)) return n;
        throw new AssertionError("NPC " + id + " (" + npcName(id) + ") not placed near " + near);
    }
    NPC npc(int id, WorldTile near) { return npc(id, near.getX(), near.getY(), near.getPlane()); }
    /** Every live NPC with this id within {@code distance} of the tile (duplicate checks). */
    List<NPC> npcs(int id, WorldTile near, int distance) {
        List<NPC> out = new ArrayList<>();
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getPlane() == near.getPlane() && n.withinDistance(near, distance)) out.add(n);
        return out;
    }
    /** Exactly one live NPC with this id stands within 3 tiles of {@code tile} (no duplicate of a standing NPC). */
    Native950QuestAcceptanceKit expectPlacedOnce(int id, WorldTile tile) { int n = npcs(id, tile, 3).size(); return check(n == 1, "exactly one NPC " + id + " (" + npcName(id) + ") near " + tile + ", got " + n); }
    /**
     * An NPC placed by the test (e.g. a monster to kill) through the production channel a quest uses for its own NPCs:
     * {@code NPC.createNative950Diagnostic} (the installed 950 definition, concrete form only) and
     * {@code Native950World.addAuthoredNpc(npc, null, 0)}, which registers it with the native combat owner by the world's
     * own {@code combat.register} - exactly {@code Native950QuestNpcs.summon} without an owner. The kit never registers
     * combat itself, so {@link #kill} fails on an NPC the live world would refuse to fight. Removed on close.
     */
    NPC spawn(int id, int x, int y, int plane) { return spawn(id, x, y, plane, null); }
    /** {@link #spawn(int, int, int, int)} with an explicit combat profile, as a quest populator passes one. */
    NPC spawn(int id, int x, int y, int plane, Native950NpcCombatProfile profile) {
        WorldTile t = new WorldTile(x, y, plane); World.getRegion(t.getRegionId(), true);
        check(World.isFloorFree(plane, x, y, 1), "spawn tile " + t + " is free floor");
        NPC n = NPC.createNative950Diagnostic(id, t);
        Native950World.getInstance().addAuthoredNpc(n, profile, 0); tracked.add(n); return n;
    }
    /** The map object with this id on this tile, in whichever of the four slots it occupies. */
    WorldObject object(int id, int x, int y, int plane) {
        WorldTile t = new WorldTile(x, y, plane); World.getRegion(t.getRegionId(), true);
        for (int slot = 0; slot <= 3; slot++) { WorldObject o = World.getObjectWithSlot(t, slot); if (o != null && o.getId() == id) return o; }
        throw new AssertionError("map object " + id + " not at " + t);
    }
    /** The nearest ground item with this id this player may take. */
    FloorItem floorItem(int id) {
        FloorItem best = null; Player p = p();
        for (FloorItem i : World.getRegion(p.getRegionId()).getGroundItemsSafe())
            if (i.getId() == id && (i.getOwner() == null || p.getUsername().equals(i.getOwner()) || i.isPublicTransferAllowed())
                    && (best == null || distance(p, i.getTile()) < distance(p, best.getTile()))) best = i;
        if (best == null) throw new AssertionError("no ground item " + id + " near " + p);
        return best;
    }
    boolean groundItemPresent(int id) {
        for (FloorItem i : World.getRegion(p().getRegionId()).getGroundItemsSafe()) if (i.getId() == id) return true;
        return false;
    }
    private static int distance(Player p, WorldTile t) { return Math.max(Math.abs(p.getX() - t.getX()), Math.abs(p.getY() - t.getY())); }

    /**
     * A second logged-in character (its own channel, ISAAC pair, router and NPC view) for per-viewer checks such as
     * {@link #expectNpcVisible(Native950QuestTestFixture, NPC, boolean)}. Closed with the kit.
     */
    Native950QuestTestFixture viewer(String username, int x, int y, int plane) throws Exception {
        Native950QuestTestFixture v = new Native950QuestTestFixture(username, new WorldTile(x, y, plane), 2 + viewers.size());
        viewers.add(v); v.move(x, y, plane); return v;
    }

    // ================================================================================================ setup (server-side, never a quest step)
    /** Teleport-style placement plus an NPC sync. Setup only: a step's own movement is {@link #walkTo}. */
    Native950QuestAcceptanceKit at(int x, int y, int plane) { f.move(x, y, plane); pump(); return this; }
    Native950QuestAcceptanceKit at(WorldTile t) { return at(t.getX(), t.getY(), t.getPlane()); }
    /** Server-side backpack change, then two ticks (the client is shown the item before it is clicked). */
    Native950QuestAcceptanceKit give(int id, int amount) { f.give(id, amount); return tick(2); }
    /** Removes every unit of {@code id} from the backpack. */
    Native950QuestAcceptanceKit take(int id) { while (Native950Skilling.consumeItem(p(), id, 1)) { } return tick(2); }
    /** Packs the backpack with {@link #FILLER} logs until exactly {@code free} slots remain. */
    Native950QuestAcceptanceKit fill(int free) { int n = p().getInventory().getFreeSlots() - free; if (n > 0) give(FILLER, n); return check(p().getInventory().getFreeSlots() == free, "backpack left with " + free + " free, got " + p().getInventory().getFreeSlots()); }
    Native950QuestAcceptanceKit unfill() { return take(FILLER); }
    Native950QuestAcceptanceKit clearBackpack() { f.clearInventory(); return tick(2); }
    /** Puts {@code amount} x {@code id} straight into the bank (setup for "owned anywhere" checks). */
    Native950QuestAcceptanceKit bank(int id, int amount) { p().getBank().addItem(new Item(id, amount), false); return check(banked(id) >= amount, "banked " + amount + " x " + id); }
    Native950QuestAcceptanceKit level(int skill, int level) { f.level(skill, level); return this; }
    /** {@code giveSkills(Skills.COOKING, 10, Skills.MINING, 20)}: sets each named skill's XP and level. */
    Native950QuestAcceptanceKit giveSkills(int... skillLevelPairs) {
        if (skillLevelPairs.length % 2 != 0) throw new IllegalArgumentException("giveSkills takes (skill, level) pairs");
        for (int i = 0; i < skillLevelPairs.length; i += 2) level(skillLevelPairs[i], skillLevelPairs[i + 1]);
        return this;
    }
    /** Raises every skill the cache definition requires to its level and completes every cache prerequisite. */
    Native950QuestAcceptanceKit meetRequirements() {
        for (int[] s : def.skills) if (p().getSkills().getLevelForXp(s[0]) < s[1]) level(s[0], s[1]);
        List<Integer> keys = new ArrayList<>();
        for (Integer id : def.prerequisites) { Native950QuestCatalog.Quest q = Native950QuestCatalog.byDefinition(id); check(q != null, "prerequisite definition " + id + " resolves"); keys.add(q.key); }
        int[] array = new int[keys.size()]; for (int i = 0; i < array.length; i++) array[i] = keys.get(i);
        setPrerequisitesComplete(array);
        return check(Native950QuestRequirements.met(p(), def), "every requirement of " + def.name + " is met: " + Native950QuestRequirements.unmet(p(), def));
    }
    /** The requirement lines the cache states and whether each is met now. */
    List<Native950QuestRequirements.Requirement> requirements() { return Native950QuestRequirements.evaluate(p(), def); }

    /** Writes this quest's saved row directly (staging, malformed rows) and publishes it exactly as login does. */
    Native950QuestAcceptanceKit stage(int stage, int flags) { return questRow(key, stage, flags); }
    /** Writes any quest's saved row and republishes every quest variable and varp 1297. */
    Native950QuestAcceptanceKit questRow(int questKey, int stage, int flags) {
        Native950QuestProgress.set(p(), questKey, stage, flags); Native950QuestRegistry.publish(p()); f.drain(); pump(); return this;
    }

    /**
     * Marks quests complete the way a character who finished them would be - completed <em>and</em> nothing left to
     * collect - so a prerequisite's NPC in the quest's area hands out nothing: each key's row is {@link #finishedRow}
     * (the pre-foundation quests' rewarded rows, a module's own {@code completedState()}), or the module's own
     * {@code devComplete(Player)} when it names no row; then everything is republished. Every key must read status 2
     * and owe no reward ({@link #rewardsOwed}); an implemented quest with neither a row nor {@code devComplete} fails
     * loudly - stage it with {@link #setPrerequisiteComplete(int, int, int)}.
     *
     * <p>A key the registry does not implement in this build (a prerequisite whose module has not landed, or never
     * will) would still read "not started" to the requirement gate, so the kit registers a <b>test-only stand-in</b>
     * for it (status from its saved row {first variable's completed value, 0}, publishing each cache variable at its
     * completed value); it counts its cache quest points like any completed quest.
     */
    Native950QuestAcceptanceKit setPrerequisitesComplete(int... keys) {
        for (int k : keys) {
            Native950QuestCatalog.Quest q = Native950QuestCatalog.get(k);
            check(q != null, "prerequisite key " + k + " exists in the catalogue");
            if (!Native950QuestRegistry.implemented(k)) { Native950QuestRegistry.register(new StandIn(q)); stubbed.add(k); }
            int[] row = finishedRow(k);
            if (row != null) Native950QuestProgress.set(p(), k, row[0], row[1]);
            else check(devComplete(k), "quest " + k + " (" + q.name + ") is implemented but names no finished row: declare completedState() in its module, "
                    + "or stage it with setPrerequisiteComplete(key, stage, flags)");
        }
        return prerequisitesRead(keys);
    }
    /** One prerequisite at an explicit finished row (a quest whose finished row the kit cannot derive). */
    Native950QuestAcceptanceKit setPrerequisiteComplete(int key, int stage, int flags) {
        check(Native950QuestCatalog.get(key) != null, "prerequisite key " + key + " exists in the catalogue");
        check(Native950QuestRegistry.implemented(key), "quest " + key + " is implemented (an unimplemented key takes setPrerequisitesComplete's stand-in)");
        Native950QuestProgress.set(p(), key, stage, flags);
        return prerequisitesRead(key);
    }
    private Native950QuestAcceptanceKit prerequisitesRead(int... keys) {
        Native950QuestRegistry.publish(p()); f.drain(); pump();
        for (int k : keys) {
            String name = Native950QuestCatalog.get(k).name;
            check(Native950QuestRegistry.status(p(), k) == 2, "prerequisite " + k + " (" + name + ") reads complete");
            check(!rewardsOwed(p(), k), "prerequisite " + k + " (" + name + ") owes no reward at row " + Native950QuestProgress.stage(p(), k) + "/" + Native950QuestProgress.flags(p(), k));
        }
        return this;
    }
    /** Keys that {@link #setPrerequisitesComplete} had to stand in for (not implemented in this build). */
    List<Integer> stoodIn() { return Collections.unmodifiableList(stubbed); }

    /**
     * The saved row of a character who finished the pre-foundation quests and collected everything they hand out: the
     * saved/owed rewards (Vampyre Slayer, Goblin Diplomacy, The Restless Ghost, Ernest the Chicken), Fred's once-only
     * 1,940 coins (Sheep Shearer) and the three once-only goblin-mail crates (Goblin Diplomacy). At {completed, 0} the
     * first five still pay out (tools/quests100/KitPrereqProbe.java proves each row both ways).
     */
    private static final int[][] LEGACY_FINISHED = {
            {Native950CooksAssistant.QUEST_KEY, Native950CooksAssistant.COMPLETE, 0},
            {Native950DruidicRitual.QUEST_KEY, Native950DruidicRitual.COMPLETE, 0},
            {Native950SheepShearer.QUEST_KEY, Native950SheepShearer.COMPLETE, Native950SheepShearer.BONUS_CLAIMED},
            {Native950WitchsPotion.QUEST_KEY, Native950WitchsPotion.COMPLETE, 0},
            {Native950RestlessGhost.QUEST_KEY, Native950RestlessGhost.COMPLETE, 1},     // RestlessGhost.claimRewards commits COMPLETE/1
            {Native950GoblinDiplomacy.QUEST_KEY, Native950GoblinDiplomacy.COMPLETE, Native950GoblinDiplomacy.CRATES_MASK | Native950GoblinDiplomacy.REWARDED},
            {Native950VampyreSlayer.QUEST_KEY, Native950VampyreSlayer.COMPLETE, Native950VampyreSlayer.REWARDED},
            {Native950ErnestTheChicken.QUEST_KEY, Native950ErnestTheChicken.COMPLETE, Native950ErnestTheChicken.REWARDED},
            {Native950GertrudesCat.QUEST_KEY, Native950GertrudesCat.COMPLETE, 0}};
    /**
     * The finished row the kit writes for {@code key}: the pre-foundation table above; else the implementation's own
     * {@code completedState()} (a foundation module: {completed, DELIVERED} for a {@code Native950QuestBase}), found by
     * reflection; else, for a key this build does not implement, {first variable's completed value, 0} (the stand-in's
     * rule). Null when the quest is implemented but names no row ({@link #devComplete} is tried next).
     */
    static int[] finishedRow(int key) {
        for (int[] row : LEGACY_FINISHED) if (row[0] == key) return new int[]{row[1], row[2]};
        Object quest = Native950QuestRegistry.implementation(key);
        if (quest != null && !(quest instanceof StandIn)) {
            Object state = invoke(quest, "completedState");
            return state instanceof int[] && ((int[]) state).length == 2 ? ((int[]) state).clone() : null;
        }
        return new int[]{completedValue(Native950QuestCatalog.get(key)), 0};
    }
    /** A module's own {@code devComplete(Player)} (e.g. the foundation's housing tutorial adapter); false when it has none. */
    private boolean devComplete(int key) {
        Object quest = Native950QuestRegistry.implementation(key);
        try {
            Method m = quest.getClass().getMethod("devComplete", Player.class);
            if (m.getDeclaringClass().isInterface()) return false;
            m.setAccessible(true); return Boolean.TRUE.equals(m.invoke(quest, p()));
        } catch (NoSuchMethodException none) { return false; }
        catch (ReflectiveOperationException e) { throw new AssertionError("devComplete for quest " + key + ": " + e, e); }
    }
    /**
     * Whether quest {@code key} still owes this player a reward: the foundation's {@code Native950QuestRewards.owed}
     * for a {@code Native950QuestBase} module (found by reflection, so the kit also runs before the foundation lands),
     * the quest's own saved-reward rule for the pre-foundation quests; false otherwise.
     */
    static boolean rewardsOwed(Player p, int key) {
        Object quest = Native950QuestRegistry.implementation(key);
        try {
            Class<?> base = Class.forName("com.rs.game.player.client.Native950QuestBase"), rewards = Class.forName("com.rs.game.player.client.Native950QuestRewards");
            if (base.isInstance(quest)) { Method owed = rewards.getDeclaredMethod("owed", Player.class, base); owed.setAccessible(true); return Boolean.TRUE.equals(owed.invoke(null, p, quest)); }
        } catch (ClassNotFoundException | NoSuchMethodException beforeFoundation) { /* no foundation reward ledger in this build */ }
        catch (ReflectiveOperationException e) { throw new AssertionError("Native950QuestRewards.owed for quest " + key + ": " + e, e); }
        int stage = Native950QuestProgress.stage(p, key), flags = Native950QuestProgress.flags(p, key);
        if (key == Native950VampyreSlayer.QUEST_KEY) return stage == Native950VampyreSlayer.COMPLETE && !Native950VampyreSlayer.rewarded(p);
        if (key == Native950GoblinDiplomacy.QUEST_KEY) return stage == Native950GoblinDiplomacy.COMPLETE && !Native950GoblinDiplomacy.rewarded(p);
        if (key == Native950ErnestTheChicken.QUEST_KEY) return stage == Native950ErnestTheChicken.COMPLETE && !Native950ErnestTheChicken.rewarded(p);
        if (key == Native950RestlessGhost.QUEST_KEY) return stage == Native950RestlessGhost.COMPLETE && flags == 0;
        if (key == Native950SheepShearer.QUEST_KEY) return stage == Native950SheepShearer.COMPLETE && flags == 0;
        return false;
    }
    private static Object invoke(Object target, String method) {
        try { Method m = target.getClass().getMethod(method); m.setAccessible(true); return m.invoke(target); }
        catch (NoSuchMethodException none) { return null; }
        catch (ReflectiveOperationException e) { throw new AssertionError(method + "() on " + target.getClass().getName() + ": " + e, e); }
    }
    static int completedValue(Native950QuestCatalog.Quest q) { return !q.varps.isEmpty() ? q.varps.get(0)[2] : q.varbits.get(0)[2]; }
    static int startedValue(Native950QuestCatalog.Quest q) { return !q.varps.isEmpty() ? q.varps.get(0)[1] : q.varbits.get(0)[1]; }

    /** Test-only registry entry for a completed prerequisite the build does not implement. */
    private static final class StandIn implements Native950QuestRegistry.Native950Quest {
        private final Native950QuestCatalog.Quest q;
        StandIn(Native950QuestCatalog.Quest q) { this.q = q; }
        @Override public int key() { return q.key; }
        @Override public int status(Player p) { int s = Native950QuestProgress.stage(p, q.key); return s >= completedValue(q) ? 2 : s > 0 ? 1 : 0; }
        @Override public boolean start(Player p) { return false; }
        @Override public void publish(Player p) {
            boolean done = status(p) == 2;
            for (int[] v : q.varps) p.getVarsManager().setVar(v[0], done ? v[2] : 0);
            for (int[] v : q.varbits) p.getVarsManager().setVarBit(v[0], done ? v[2] : 0);
        }
    }

    /**
     * Snapshot for {@link #expectXp} and {@link #expectNoReward}: XP, items owned anywhere, pouch, QP, row, completion
     * screens, and every ground item in the loaded regions (a reward dropped at the player's feet is still a reward).
     */
    Native950QuestAcceptanceKit mark() {
        pump();
        for (int s = 0; s < xpMark.length; s++) xpMark[s] = f.xp(s);
        itemsMark = ownedItems(); pouchMark = p().getMoneyPouchValue(); qpMark = questPoints();
        statusMark = Native950QuestRegistry.status(p(), key); completionsMark = completionScreens(0);
        groundMark.clear(); groundRegionsMark.clear();
        for (Map.Entry<Integer, Region> e : new ArrayList<>(World.getRegions().entrySet())) {
            if (e.getValue() == null) continue;
            groundRegionsMark.add(e.getKey());
            for (FloorItem i : e.getValue().getGroundItemsSafe()) groundMark.put(i, i.getAmount());
        }
        return this;
    }
    /**
     * Ground items this player can see that appeared (or grew) since {@link #mark}: new in a region that was loaded at
     * the mark, or owned by this player anywhere (a region loaded later may hold its own world spawns).
     */
    List<String> groundGainsSinceMark() {
        List<String> out = new ArrayList<>(); String me = p().getUsername();
        for (Map.Entry<Integer, Region> e : new ArrayList<>(World.getRegions().entrySet())) {
            if (e.getValue() == null) continue;
            for (FloorItem i : e.getValue().getGroundItemsSafe()) {
                boolean mine = me.equals(i.getOwner());
                if (!mine && i.getOwner() != null && i.isInvisible()) continue;          // another player's private drop
                Integer before = groundMark.get(i);
                if (before != null ? i.getAmount() <= before : !mine && !groundRegionsMark.contains(e.getKey())) continue;
                out.add(i.getAmount() + " x " + i.getId() + " (" + itemName(i.getId()) + ") at " + i.getTile().getX() + "," + i.getTile().getY() + "," + i.getTile().getPlane()
                        + (mine ? " owned by " + me : ""));
            }
        }
        return out;
    }
    int questPoints() { return Native950QuestRegistry.questPoints(p()); }

    // ================================================================================================ encrypted inputs
    Native950QuestAcceptanceKit tick(int n) { f.run(n); pump(); return this; }
    /** Starts a step: "since the step" expectations look at what arrives from here on. */
    private void step() { pump(); transcriptMark = transcript.size(); chatMark = chat.size(); audioMark = audio.size(); mountMark = mounts.size(); rejectMark = inputMark = rejections(); }
    /** Every input marks the router's refusal counter so {@link #expectRejected} can judge that one input. */
    private void input() { inputMark = rejections(); }
    /** The router's refused-input counter for the current session. */
    long rejections() { return f.input.snapshot().rejectedActions; }
    /** The action the real transport decoded from the last encrypted input (what the router received). */
    Native950Actions.Action decoded() { return f.lastAction; }
    /** Asserts the last input decoded as {@code type} and satisfies {@code ok}: every kit encoder is checked against the real decoder. */
    private <T extends Native950Actions.Action> void decodedAs(Class<T> type, java.util.function.Predicate<T> ok, String what) {
        Native950Actions.Action a = f.lastAction;
        check(type.isInstance(a) && ok.test(type.cast(a)), "the client frame decodes as " + what + ", got " + a);
    }

    /**
     * Encrypted ground click (opcode 88) routed exactly as {@code Native950Session.route} does (same refusals, the
     * router's walkingFromInput, the shared route finder), then ticks until the player arrives.
     */
    Native950QuestAcceptanceKit walkTo(int x, int y) {
        step();
        ByteBuf b = Unpooled.buffer(6); b.writeByte((WALK + f.clientCipher.getAsInt()) & 255); b.writeShort(y); b.writeByte(128); b.writeByte((x & 255) + 128); b.writeByte(x >>> 8);
        f.channel.writeInbound(b); f.channel.runPendingTasks(); f.inputs++;
        int n = f.transport.drainActions(a -> {
            check(a instanceof Native950Actions.WalkRequest, "ground click decodes as a walk, got " + a);
            Native950Actions.WalkRequest w = (Native950Actions.WalkRequest) a; Player p = p();
            check(w.x() == x && w.y() == y, "walk decodes to " + x + "," + y);
            check(p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked() && !p.isNative950ForceMovementActive()
                    && Math.abs(x - p.getX()) <= 48 && Math.abs(y - p.getY()) <= 48, "the session would accept this walk (not locked/dead, within 48 tiles)");
            WorldTile target = new WorldTile(x, y, p.getPlane());
            if (Native950RangedMagicAbilityExpansion.consumeTile(p, target) || Native950MeleeAbilityExpansion.consumeTile(p, target)) return;
            f.input.walkingFromInput(); p.resetWalkSteps();
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new FixedTileStrategy(x, y), true);
            check(steps >= 0, "a route exists to " + x + "," + y);
            int[] px = RouteFinder.getLastPathBufferX(), py = RouteFinder.getLastPathBufferY(); int remaining = 128;
            for (int s = steps - 1; s >= 0 && remaining > 0; s--) { if (!p.addWalkSteps(px[s], py[s], remaining, true)) break; remaining = 128 - p.getWalkSteps().size(); }
        });
        check(n == 1, "one walk crossed the encrypted transport");
        f.drain();
        for (int i = 0; i < 96 && (p().getX() != x || p().getY() != y); i++) f.run(1);
        f.sync(); pump(); return check(p().getX() == x && p().getY() == y, "walked to " + x + "," + y + ", at " + p().getX() + "," + p().getY());
    }
    /** A floor tile {@code min..max} tiles (Chebyshev) from the player with a direct walk route to it. */
    WorldTile reachableTile(int min, int max) {
        Player p = p();
        for (int r = min; r <= max; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r || !World.isFloorFree(p.getPlane(), p.getX() + dx, p.getY() + dy, 1)) continue;
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new FixedTileStrategy(p.getX() + dx, p.getY() + dy), false);
            if (steps > 0 && !RouteFinder.lastIsAlternative()) return new WorldTile(p.getX() + dx, p.getY() + dy, p.getPlane());
        }
        throw new AssertionError("no reachable tile " + min + "-" + max + " from " + p);
    }

    /** Stand beside the NPC (server placement, router route empty) and click the option with this cache label. */
    Native950QuestAcceptanceKit npc(NPC n, String option) {
        f.approachNpc(n); pump(); int op = npcOption(n, option);
        return clickNpc(n, op);
    }
    /**
     * Raw NPC option index 1-6 (opcodes 60,92,27,107,13,36) without a label lookup (forged/unarmed options), sent from
     * beside the NPC exactly like {@link #npc}: a refusal then says the option was refused, not that the NPC was out of
     * reach.
     */
    Native950QuestAcceptanceKit npcAs(NPC n, int option) { f.approachNpc(n); pump(); return clickNpc(n, option); }
    private Native950QuestAcceptanceKit clickNpc(NPC n, int option) {
        check(f.view.canInteract(p(), n.getIndex()) && p().getPlane() == n.getPlane(), "NPC " + n.getId() + " at " + n + " is clickable from " + p());
        step(); f.npcClick(n, option);
        decodedAs(Native950Actions.NpcAction.class, a -> a.option() == option && a.index() == n.getIndex(), "NPC option " + option + " on index " + n.getIndex());
        return tick(settle);
    }
    private int npcOption(NPC n, String option) {
        String[] labels = npcOptions(n);
        for (int i = 0; i < labels.length; i++) if (labels[i] != null && sameLabel(labels[i], option)) return i + 1;
        if ("Examine".equalsIgnoreCase(option)) return Native950ActionRouter.NATIVE_NPC_EXAMINE_OPTION;
        throw new AssertionError("NPC " + n.getId() + " drawn as " + clientNpcForm(n) + " has no '" + option + "' option: " + Arrays.toString(labels));
    }
    private static boolean sameLabel(String label, String option) {
        return label.equalsIgnoreCase(option) || label.replace('-', ' ').equalsIgnoreCase(option.replace('-', ' '));
    }
    /** The five cache menu labels of the form this client draws for {@code n}. */
    String[] npcOptions(NPC n) {
        int form = clientNpcForm(n);
        check(form >= 0, "NPC " + n.getId() + " is drawn by this client (multi-NPC form " + form + ")");
        if (form == n.getId()) { String[] out = new String[5]; for (int i = 1; i <= 5; i++) out[i - 1] = n.getNative950MenuOption(i); return out; }
        return strictNpc(form).menuOptions.clone();
    }
    /**
     * The NPC id this client draws for {@code n}: {@code n}'s own id, or for a multi-NPC the entry of its transform
     * list selected by the varbit/varp value the client holds (the last entry when out of range), -1 when hidden.
     */
    int clientNpcForm(NPC n) {
        NPCDefinitions d = strictNpc(n.getId());
        if (d.transformTo == null) return n.getId();
        Integer v = d.varbitId != -1 ? wireVarbit(d.varbitId) : d.varId != -1 ? wireVarp(d.varId) : null;
        int value = v == null ? 0 : v;
        return value < 0 || value >= d.transformTo.length - 1 ? d.transformTo[d.transformTo.length - 1] : d.transformTo[value];
    }
    private static NPCDefinitions strictNpc(int id) {
        byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
        if (raw == null) throw new AssertionError("no NPC definition " + id);
        return NPCDefinitions.decodeStrict947(id, raw, null);
    }
    private static String npcName(int id) { try { return strictNpc(id).name; } catch (RuntimeException | AssertionError e) { return "?"; } }

    /** Opens a conversation ("Talk to") without answering anything. */
    Native950QuestAcceptanceKit open(NPC n) { npc(n, "Talk to"); return check(conversing(), "Talk to " + n.getId() + " opens a conversation"); }
    /** Talk to, then {@link #dialogue}. */
    Native950QuestAcceptanceKit talk(NPC n, Object... choices) { open(n); return dialogue(choices); }
    boolean conversing() { return p().getDialogueManager().hasDialogue(); }
    /**
     * Continues every page; at each option menu takes the next choice (an Integer row, or a String label decoded from
     * the menu's script-5589 frame). A one-option choice drawn as the player's own line consumes a choice too. Stops
     * when the conversation ends, or at a menu when the choices are used up (so the caller can inspect it).
     */
    Native950QuestAcceptanceKit dialogue(Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 250 && conversing(); guard++) {
            int face = f.dialogue();
            if (face == 1188 || offerOpen() || skillScreenOpen()) { if (used == choices.length) break; choose(choices[used++]); } // DIALOGUE-UI: or the quest accept / lamp skill screen
            else if (face == 1184 || face == 1191 || face == 1186) {
                if (face == 1191 && p().getNative950Dialogues().singleChoice() && used < choices.length) {
                    Object c = choices[used++];
                    check(c instanceof Integer ? (Integer) c == 1 : lastLine().endsWith((String) c), "the one-option choice is '" + c + "', got " + lastLine());
                }
                cont();
            } else break;
        }
        return check(used == choices.length, "all " + choices.length + " choices were offered, used " + used + " (menu " + Arrays.toString(menu) + ")");
    }
    private String lastLine() { pump(); return transcript.isEmpty() ? "" : transcript.get(transcript.size() - 1); }
    /** Continue on the NPC/player/message box that is up. */
    Native950QuestAcceptanceKit cont() {
        int face = f.dialogue(); lastFace = face; lastComponent = face == 1186 ? 8 : 15; input(); f.cont();
        decodedDialogue(face, lastComponent); pump(); return this;
    }
    /** Answers the open option menu by row (Integer) or label (String). */
    Native950QuestAcceptanceKit choose(Object choice) {
        if (offerOpen()) return chooseOffer(choice);
        if (skillScreenOpen()) return chooseSkill(choice);
        check(f.dialogue() == 1188, "an option menu is open, got " + f.dialogue());
        int row = choice instanceof Integer ? (Integer) choice : menuRow((String) choice);
        lastFace = 1188; lastComponent = 8 + 5 * (row - 1); input(); f.choose(row);
        decodedDialogue(1188, lastComponent); pump(); return this;
    }
    /** DIALOGUE-UI: the two rows of a quest offer, now the Quest Overview's accept bar (1500:410 / 1500:407). */
    static final String[] OFFER = {"Accept Quest", "Not Right Now"};
    boolean offerOpen() { return Native950QuestOffer.isOpen(p()); }
    private Native950QuestAcceptanceKit chooseOffer(Object choice) {
        int row = choice instanceof Integer ? (Integer) choice : "Accept Quest".equalsIgnoreCase((String) choice) ? 1 : "Not Right Now".equalsIgnoreCase((String) choice) ? 2 : 0;
        check(row == 1 || row == 2, "the quest accept screen offers " + Arrays.toString(OFFER) + ", not '" + choice + "'");
        int component = row == 1 ? 410 : 407;
        lastFace = 1500; lastComponent = component; input(); f.button(1500, component, 1, -1, -1);
        decodedAs(Native950Actions.InterfaceAction.class, a -> a.interfaceId() == 1500 && a.componentId() == component && a.option() == 1 && a.slot() == -1,
                "quest accept screen button 1500:" + component);
        pump(); return this;
    }
    /**
     * DIALOGUE-UI: a quest lamp's skill choice is the retail lamp skill screen (1263, {@link Native950DndSkillChoice}); a
     * skill name answers 1263:74 with that skill's client code, and the former chatbox page turners ("More...") are no-ops.
     */
    boolean skillScreenOpen() { return Native950DndSkillChoice.isOpen(p()); }
    private static boolean pageTurner(Object c) { return c instanceof String && ((String) c).toLowerCase(java.util.Locale.ROOT).startsWith("more"); }
    private static int skillNamed(String name) {
        for (int s = 0; s < Skills.SKILL_NAME.length; s++) if (Skills.SKILL_NAME[s].equalsIgnoreCase(name)) return s;
        return -1;
    }
    private List<String> skillScreenRows() { List<String> out = new ArrayList<>(); for (int s : Native950DndSkillChoice.allowed(p())) out.add(Skills.SKILL_NAME[s]); return out; }
    private Native950QuestAcceptanceKit chooseSkill(Object choice) {
        if (pageTurner(choice)) return this;
        int skill = choice instanceof Integer ? Native950DndSkillChoice.allowed(p())[(Integer) choice - 1] : skillNamed((String) choice);
        check(skill >= 0, "the lamp skill screen has no skill '" + choice + "'");
        lastFace = 1263; lastComponent = 74;
        return respond(1263, 74, Native950DndSkillChoice.code(skill));
    }
    /** Opcode 101 as the dialogue rows send it: this interface:component and the 65535 (-1) slot sentinel. */
    private void decodedDialogue(int iface, int component) {
        decodedAs(Native950Actions.DialogueClickAction.class, a -> a.interfaceId() == iface && a.componentId() == component && a.slot() == -1,
                "dialogue click " + iface + ":" + component + " slot -1");
    }
    private int menuRow(String label) { pump(); for (int i = 0; i < menu.length; i++) if (menu[i].equalsIgnoreCase(label)) return i + 1; throw new AssertionError("menu " + Arrays.toString(menu) + " has no '" + label + "'"); }
    /** The labels of the last option menu the client was sent. */
    List<String> menu() { pump(); if (skillScreenOpen()) return skillScreenRows(); if (offerOpen()) return Arrays.asList(OFFER.clone()); return Arrays.asList(menu.clone()); }

    /** Object option by the label of the form the client draws for this player (multiloc resolved from wire vars). */
    Native950QuestAcceptanceKit object(WorldObject o, String option) {
        f.approach(o); pump(); int form = clientForm(o);
        check(form >= 0, "object " + o.getId() + " is drawn by this client");
        String[] ops = ObjectDefinitions.getObjectDefinitions(form).options;
        for (int i = 0; ops != null && i < ops.length; i++) if (ops[i] != null && sameLabel(ops[i], option)) return clickObject(o, i + 1, form);
        if ("Examine".equalsIgnoreCase(option)) return clickObject(o, 6, form);
        throw new AssertionError("object " + o.getId() + " drawn as " + form + " has no '" + option + "': " + Arrays.toString(ops));
    }
    /**
     * Raw object option 1-6 (opcodes 34,48,24,41,73,79) with an explicit client-drawn id (stale or forged forms), sent
     * from beside the object exactly like {@link #object}. The router resolves the clicked tile on the <em>player's</em>
     * plane, so a click from elsewhere is refused for a reason that has nothing to do with the form; this one is not.
     */
    Native950QuestAcceptanceKit objectAs(WorldObject o, int option, int clickedId) { f.approach(o); pump(); return clickObject(o, option, clickedId); }
    private Native950QuestAcceptanceKit clickObject(WorldObject o, int option, int clickedId) {
        boolean resolvable = false; WorldTile here = new WorldTile(o.getX(), o.getY(), p().getPlane());
        for (int slot = 0; slot <= 3; slot++) { WorldObject r = World.getObjectWithSlot(here, slot); if (r != null && r.getId() == o.getId() && r.getX() == o.getX() && r.getY() == o.getY() && r.getPlane() == o.getPlane()) resolvable = true; }
        // f.approach already refused a tile the router could not use the object from (Native950Mining.inReach / an empty route)
        check(resolvable, "object " + o.getId() + " at " + o.getX() + "," + o.getY() + "," + o.getPlane() + " is what the router resolves on the player's plane (player at " + p() + ")");
        step(); f.objectClick(o, option, clickedId);
        decodedAs(Native950Actions.ObjectAction.class, a -> a.option() == option && a.objectId() == clickedId && a.x() == o.getX() && a.y() == o.getY(),
                "object option " + option + " on " + clickedId + " at " + o.getX() + "," + o.getY());
        return tick(settle);
    }
    /** The multiloc form the client would draw, from the varp/varbit values actually sent. -1 = not drawn. */
    int clientForm(WorldObject o) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
        if (d.transforms == null) return o.getId();
        Integer v = d.configFileId != -1 ? wireVarbit(d.configFileId) : d.configId != -1 ? wireVarp(d.configId) : null;
        int value = v == null ? 0 : v;
        return value < 0 || value >= d.transforms.length - 1 ? d.transforms[d.transforms.length - 1] : d.transforms[value];
    }

    /** Backpack option by its cache caption; Wear/Wield/Equip go through the router's equipment caption mapping. */
    Native950QuestAcceptanceKit item(int id, String option) {
        int slot = f.slot(id), op = backpackOp(id, option);
        check(op > 0, "item " + id + " (" + itemName(id) + ") has a '" + option + "' option: " + Arrays.toString(Native950CacheItems.definition(id).inventoryOptions));
        step(); f.button(BACKPACK, BACKPACK_ITEMS, op, slot, id); decodedButton(BACKPACK, BACKPACK_ITEMS, op, slot, id); return tick(2);
    }
    private int backpackOp(int id, String option) {
        String[] labels = Native950CacheItems.definition(id).inventoryOptions;
        if ("Examine".equalsIgnoreCase(option)) return NATIVE_EXAMINE;
        for (int ui : BACKPACK_UI_OPS) {
            int cache = Native950InventoryMenu.equipmentCacheOption(p(), id, ui);
            if (cache <= 0) cache = Native950InventoryMenu.ordinaryCacheOption(ui);
            if (labels != null && cache >= 1 && cache <= labels.length && labels[cache - 1] != null && labels[cache - 1].equalsIgnoreCase(option)) return ui;
        }
        return -1;
    }
    /** Gives the item and wears it through its real Wear/Wield/Equip option. */
    Native950QuestAcceptanceKit equip(int id) {
        give(id, 1);
        for (String wear : new String[]{"Wear", "Wield", "Equip"}) if (backpackOp(id, wear) > 0) return item(id, wear).expectWorn(id);
        throw new AssertionError("item " + id + " (" + itemName(id) + ") has no Wear/Wield/Equip option");
    }
    /** Worn-item option (equipment interface 1462:31) by the item's worn caption, e.g. "Remove" or an Operate caption. */
    Native950QuestAcceptanceKit worn(int id, String option) {
        int slot = wornSlot(id); check(slot >= 0, "item " + id + " is worn");
        String[] labels = ItemDefinitions.getItemDefinitions(id).getEquipmentOptions(); int op = -1;
        if ("Examine".equalsIgnoreCase(option)) op = NATIVE_EXAMINE;
        else for (int i = 0; i < labels.length - 1; i++) if (labels[i] != null && labels[i].equalsIgnoreCase(option)) { op = i + 1; break; }
        check(op > 0, "worn item " + id + " has a '" + option + "' option: " + Arrays.toString(labels));
        step(); f.button(WORN, WORN_ITEMS, op, slot, id); decodedButton(WORN, WORN_ITEMS, op, slot, id); return tick(2);
    }
    int wornSlot(int id) { for (int s = 0; s < p().getEquipment().getItems().getSize(); s++) { Item i = p().getEquipment().getItems().get(s); if (i != null && i.getId() == id) return s; } return -1; }
    Native950QuestAcceptanceKit use(int item, int targetItem) {
        step(); f.useItemOnItem(item, targetItem);
        decodedAs(Native950Actions.ItemOnItemAction.class, a -> a.sourceItemId() == item && a.targetItemId() == targetItem, "item " + item + " on item " + targetItem);
        return tick(1);
    }
    Native950QuestAcceptanceKit use(int item, WorldObject o) {
        f.approach(o); step(); f.useItemOnObject(item, o);
        decodedAs(Native950Actions.ItemOnObjectAction.class, a -> a.sourceItemId() == item && a.objectId() == o.getId() && a.x() == o.getX() && a.y() == o.getY(), "item " + item + " on object " + o.getId());
        return tick(settle);
    }
    Native950QuestAcceptanceKit use(int item, NPC n) {
        f.approachNpc(n); step(); f.useItemOnNpc(item, n);
        decodedAs(Native950Actions.ItemOnNpcAction.class, a -> a.sourceItemId() == item && a.index() == n.getIndex(), "item " + item + " on NPC index " + n.getIndex());
        return tick(1);
    }
    /**
     * Ground-item Take (opcode 22, option 3) on the nearest takeable {@code id}; ticks until it is taken or 20 ticks
     * pass, then requires it taken: the backpack gained the floor stack and the ground item is gone. For a Take that
     * should be refused use {@link #tryPickup}.
     */
    Native950QuestAcceptanceKit pickup(int id) {
        FloorItem item = floorItem(id); int before = f.amount(id), amount = item.getAmount();
        takeGround(item);
        return check(f.amount(id) == before + amount && !World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe().contains(item),
                "Take picked up " + amount + " x " + id + " (" + itemName(id) + "): backpack " + before + " -> " + f.amount(id) + ", still on the ground "
                        + World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe().contains(item));
    }
    /** Ground-item Take on the nearest takeable {@code id} without requiring it taken (refusals; check with {@link #expectRejected} / {@link #expectItem}). */
    Native950QuestAcceptanceKit tryPickup(int id) { takeGround(floorItem(id)); return this; }
    private void takeGround(FloorItem item) {
        int id = item.getId(), before = f.amount(id); step(); f.pickup(item);
        decodedAs(Native950Actions.GroundItemAction.class, a -> a.option() == 3 && a.itemId() == id && a.x() == item.getTile().getX() && a.y() == item.getTile().getY(),
                "ground-item Take (option 3) of " + id + " at " + item.getTile().getX() + "," + item.getTile().getY());
        for (int i = 0; i < 20 && f.amount(id) == before && World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe().contains(item); i++) f.run(1);
        pump();
    }
    /** IF_BUTTON option 1-10 on any interface component. */
    Native950QuestAcceptanceKit button(int iface, int component, int option, int slot, int item) { step(); f.button(iface, component, option, slot, item); decodedButton(iface, component, option, slot, item); pump(); return this; }
    private void decodedButton(int iface, int component, int option, int slot, int item) {
        decodedAs(Native950Actions.InterfaceAction.class, a -> a.interfaceId() == iface && a.componentId() == component && a.option() == option && a.slot() == slot && a.itemId() == item,
                "IF_BUTTON" + option + " " + iface + ":" + component + " slot " + slot + " item " + item);
    }
    /** Opcode 101 answer with a slot (e.g. a lamp's skill actor); the plain {@link #cont}/{@link #choose} send slot -1. */
    Native950QuestAcceptanceKit respond(int iface, int component, int slot) {
        input(); ByteBuf b = Unpooled.buffer(7); b.writeByte((DIALOGUE_CLICK + f.clientCipher.getAsInt()) & 255); b.writeInt((iface << 16) | component);
        b.writeByte(slot >>> 8); b.writeByte(slot + 128); f.send(b);
        decodedAs(Native950Actions.DialogueClickAction.class, a -> a.interfaceId() == iface && a.componentId() == component && a.slot() == slot, "dialogue click " + iface + ":" + component + " slot " + slot);
        pump(); return this;
    }
    /** Typed amount (opcode 120, signed big-endian i64) answering an open numeric prompt. */
    Native950QuestAcceptanceKit amount(long value) { step(); ByteBuf b = Unpooled.buffer(9); b.writeByte((COUNT_DIALOGUE + f.clientCipher.getAsInt()) & 255); b.writeLong(value); f.send(b);
        decodedAs(Native950Actions.CountDialogueAction.class, a -> a.count() == value, "typed amount " + value); pump(); return this; }
    /** Typed text (opcode 17, CP1252 + NUL in a var-byte frame) answering an open text prompt. */
    Native950QuestAcceptanceKit text(String value) {
        step(); byte[] s = value.getBytes(CP1252); ByteBuf b = Unpooled.buffer(s.length + 3);
        b.writeByte((STRING_DIALOGUE + f.clientCipher.getAsInt()) & 255); b.writeByte(s.length + 1); b.writeBytes(s); b.writeByte(0); f.send(b);
        decodedAs(Native950Actions.StringDialogueAction.class, a -> !a.isNameDialogue() && value.equals(a.text()), "typed text '" + value + "'"); pump(); return this;
    }
    Native950QuestAcceptanceKit closeModal() {
        input(); f.closeModal();
        decodedAs(Native950Actions.CloseModalAction.class, a -> true, "close-modal (opcode 5)"); pump(); return this;
    }
    /**
     * Encrypted Attack (by label) and the native combat owner ticked until the NPC dies; the player is healed every
     * tick, so this proves kill routing and credit, not survival. Kill credit reaches quests through the real death
     * path ({@code Native950MeleeCombat} rewards).
     *
     * <p>The NPC must already be registered with the combat owner by whatever placed it (a populator, the live world,
     * {@link #spawn}, a quest's private NPC): the kit never registers it, so an NPC the live world refuses to fight
     * ("Combat is not available for that creature yet") fails here. Each tick runs in {@code Native950World.worldTick}'s
     * phase order: input, the combat owner's beforeMovement, the player moves, every world-owned NPC moves, the combat
     * owner's afterMovement, frame end, NPC masks reset.
     */
    Native950QuestAcceptanceKit kill(NPC n) {
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        check(combat.supports(n), "NPC " + n.getId() + " (" + npcName(n.getId()) + ") at " + n + " is registered with the native combat owner by what placed it");
        if (!fighting) { combat.attach(p()); fighting = true; }
        f.approachNpc(n); f.sync(); pump(); int op = npcOption(n, "Attack");
        step(); f.npcClick(n, op);
        decodedAs(Native950Actions.NpcAction.class, a -> a.option() == op && a.index() == n.getIndex(), "Attack (option " + op + ") on index " + n.getIndex());
        for (int i = 0; i < 900 && !n.isDead(); i++) {
            p().setHitpoints(p().getMaxHitpoints());
            List<NPC> roster = worldNpcs();
            f.worldTick(combat::beforeMovement, () -> { for (NPC m : roster) m.processNative950Movement(); combat.afterMovement(); });
            for (NPC m : roster) m.resetMasks();
        }
        pump(); return check(n.isDead(), "encrypted Attack killed NPC " + n.getId() + " (hp " + n.getHitpoints() + ")");
    }
    /** {@code Native950World}'s own NPC roster (the NPCs its world tick moves), copied. */
    @SuppressWarnings("unchecked")
    private static List<NPC> worldNpcs() {
        try { Field roster = Native950World.class.getDeclaredField("npcs"); roster.setAccessible(true); return new ArrayList<>((List<NPC>) roster.get(Native950World.getInstance())); }
        catch (ReflectiveOperationException e) { throw new AssertionError("Native950World.npcs: " + e, e); }
    }
    /**
     * An XP lamp from the 950 lamp table (interface 1263): Rub, then confirm {@code skill} with the lamp's actor slot.
     * Quest-specific lamps that are not in that table are driven with {@link #item} and {@link #dialogue}.
     */
    Native950QuestAcceptanceKit lamp(int lampId, int skill) throws Exception {
        item(lampId, "Rub");
        check(Native950XpLamps.isOpen(p()), "Rub mounts the XP lamp interface 1263 for " + lampId);
        Field codes = Native950XpLamps.class.getDeclaredField("CODES"); codes.setAccessible(true);
        return respond(Native950XpLamps.INTERFACE, 74, ((int[]) codes.get(null))[skill]).tick(1);
    }

    // ================================================================================================ stale / replayed / vetoed input
    /** Re-sends the last dialogue answer verbatim (a fresh encrypted frame); the page is already consumed. */
    Native950QuestAcceptanceKit replay() {
        check(lastFace > 0, "a dialogue answer to replay"); input(); f.response(lastFace, lastComponent);
        decodedDialogue(lastFace, lastComponent); pump(); return this;
    }
    /** Option row {@code row} unchecked: an unarmed row, or an answer to a menu that is no longer open. */
    Native950QuestAcceptanceKit rawChoose(int row) { input(); f.response(1188, 8 + 5 * (row - 1)); decodedDialogue(1188, 8 + 5 * (row - 1)); pump(); return this; }
    /** A real ground click to a reachable tile 1-4 tiles away: what walking off does to an open conversation. */
    Native950QuestAcceptanceKit walkAway() { WorldTile t = reachableTile(1, 4); return walkTo(t.getX(), t.getY()); }
    Native950QuestAcceptanceKit withController(Controller c, Runnable during) { p().getControlerManager().startControler(c); try { during.run(); } finally { p().getControlerManager().forceStop(); } return this; }
    /** Runs {@code during} with a controller that refuses every backpack addition. */
    Native950QuestAcceptanceKit vetoAdds(Runnable during) { return withController(new Controller() { public void start() { } public boolean canAddInventoryItem(int id, int n) { return false; } }, during); }
    /** Runs {@code during} with a controller that refuses every backpack removal. */
    Native950QuestAcceptanceKit vetoDeletes(Runnable during) { return withController(new Controller() { public void start() { } public boolean canDeleteInventoryItem(int id, int n) { return false; } }, during); }

    // ================================================================================================ expectations
    Native950QuestAcceptanceKit check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); return this; }
    /** Negative control: {@code body} must fail an expectation (an AssertionError). */
    Native950QuestAcceptanceKit expectFails(String what, Failing body) {
        boolean failed = false;
        try { body.run(); } catch (AssertionError expected) { failed = true; } catch (Exception e) { throw new AssertionError(what + ": unexpected " + e, e); }
        negatives++; return check(failed, "negative control: " + what + " was not detected");
    }
    int stage() { return Native950QuestProgress.stage(p(), key); }
    int flags() { return Native950QuestProgress.flags(p(), key); }
    int status() { return Native950QuestRegistry.status(p(), key); }
    /**
     * Saved stage and what the client holds: for a single-variable quest the quest variable on the wire equals the
     * stage; for a multi-variable quest every cache quest variable on the wire equals the server's value.
     */
    Native950QuestAcceptanceKit expectStage(int stage) {
        check(stage() == stage, "quest " + key + " at stage " + stage + ", got " + stage());
        if (singleVariable()) return check(questVar() == stage, "quest variable on the wire = " + stage + ", got " + questVar());
        return expectQuestVars();
    }
    Native950QuestAcceptanceKit expectStage(int stage, int flags) { expectStage(stage); return check(flags() == flags, "quest flags " + flags + ", got " + flags()); }
    Native950QuestAcceptanceKit expectStatus(int status) { return check(status() == status, "status " + status + ", got " + status()); }
    boolean singleVariable() { return def.varps.size() + def.varbits.size() == 1; }
    /** The quest's first cache variable as the client holds it (never sent reads 0, as in the client). */
    int questVar() { Integer v = !def.varps.isEmpty() ? wireVarp(def.varps.get(0)[0]) : wireVarbit(def.varbits.get(0)[0]); return v == null ? 0 : v; }
    /** Every quest variable the cache definition names equals the server's value in the client's model. */
    Native950QuestAcceptanceKit expectQuestVars() {
        for (int[] v : def.varps) { Integer w = wireVarp(v[0]); int s = p().getVarsManager().getValue(v[0]); check(w != null ? w == s : s == 0, "varp " + v[0] + " on the wire " + w + " = server " + s); }
        for (int[] v : def.varbits) { Integer w = wireVarbit(v[0]); int s = p().getVarsManager().getBitValue(v[0]); check(w != null ? w == s : s == 0, "varbit " + v[0] + " on the wire " + w + " = server " + s); }
        return this;
    }
    Native950QuestAcceptanceKit expectVar(int varp, int value) { Integer w = wireVarp(varp); return check(w != null && w == value, "varp " + varp + " = " + value + " on the wire, got " + w); }
    Native950QuestAcceptanceKit expectVarbit(int varbit, int value) { Integer w = wireVarbit(varbit); return check(w != null && w == value, "varbit " + varbit + " = " + value + " on the wire, got " + w); }

    /** Backpack holds exactly {@code amount} of {@code id}. */
    Native950QuestAcceptanceKit expectItem(int id, int amount) { return check(f.amount(id) == amount, "backpack holds " + amount + " x " + id + " (" + itemName(id) + "), got " + f.amount(id)); }
    /** Bank holds exactly {@code amount} of {@code id}. */
    Native950QuestAcceptanceKit expectBanked(int id, int amount) { return check(banked(id) == amount, "bank holds " + amount + " x " + id + ", got " + banked(id)); }
    Native950QuestAcceptanceKit expectWorn(int id) { return check(wornSlot(id) >= 0, "item " + id + " (" + itemName(id) + ") is worn"); }
    Native950QuestAcceptanceKit expectNotWorn(int id) { return check(wornSlot(id) < 0, "item " + id + " is not worn"); }
    /** Backpack + worn + bank together hold exactly {@code amount} (the "never duplicated while owned" check). */
    Native950QuestAcceptanceKit expectOwned(int id, long amount) { long n = ownedItems().getOrDefault(id, 0L); return check(n == amount, "backpack+worn+bank hold " + amount + " x " + id + ", got " + n); }
    long banked(int id) {
        long n = 0; if (p().getBank() == null || p().getBank().bankTabs == null) return 0;
        for (Item[] tab : p().getBank().bankTabs) if (tab != null) for (Item i : tab) if (i != null && i.getId() == id) n += i.getAmount();
        return n;
    }
    private int[] wornIds() {
        int[] worn = new int[p().getEquipment().getItems().getSize()];
        for (int i = 0; i < worn.length; i++) { Item it = p().getEquipment().getItems().get(i); worn[i] = it == null ? -1 : it.getId(); }
        return worn;
    }
    /** Skills whose XP differs from {@code base}, as name=delta. */
    private Map<String, Double> xpChanges(double[] base) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (int s = 0; s < base.length; s++) if (Math.abs(f.xp(s) - base[s]) >= 0.001) out.put(Skills.SKILL_NAME[s], f.xp(s) - base[s]);
        return out;
    }
    private Map<Integer, Long> ownedItems() {
        Map<Integer, Long> out = new TreeMap<>();
        for (Item i : p().getInventory().items.getItems()) if (i != null) out.merge(i.getId(), (long) i.getAmount(), Long::sum);
        for (Item i : p().getEquipment().getItems().getItems()) if (i != null) out.merge(i.getId(), (long) i.getAmount(), Long::sum);
        if (p().getBank() != null && p().getBank().bankTabs != null)
            for (Item[] tab : p().getBank().bankTabs) if (tab != null) for (Item i : tab) if (i != null) out.merge(i.getId(), (long) i.getAmount(), Long::sum);
        return out;
    }
    /** XP gained in {@code skill} since {@link #mark}. */
    Native950QuestAcceptanceKit expectXp(int skill, double gained) { double d = f.xp(skill) - xpMark[skill]; return check(Math.abs(d - gained) < 0.001, Skills.SKILL_NAME[skill] + " gained " + gained + " XP, got " + d); }
    /**
     * Nothing was rewarded or consumed since {@link #mark}: same XP in every skill, same items owned anywhere, no new
     * ground item this player can see or take ({@link #groundGainsSinceMark}), same money pouch, quest points and
     * status, and no completion screen was opened. (The quest row may move - e.g. a pending-reward flag - so check it
     * with {@link #expectStage}.)
     */
    Native950QuestAcceptanceKit expectNoReward() {
        pump();
        check(xpChanges(xpMark).isEmpty(), "no XP since the mark, got " + xpChanges(xpMark));
        check(ownedItems().equals(itemsMark), "items owned anywhere unchanged since the mark: " + itemsMark + " -> " + ownedItems());
        List<String> dropped = groundGainsSinceMark();
        check(dropped.isEmpty(), "no ground item for this player since the mark, got " + dropped);
        check(p().getMoneyPouchValue() == pouchMark, "money pouch unchanged since the mark");
        check(questPoints() == qpMark && status() == statusMark, "quest points " + qpMark + " and status " + statusMark + " unchanged, got " + questPoints() + "/" + status());
        return check(completionScreens(0) == completionsMark, "no completion screen opened since the mark");
    }

    /** A MESSAGE_GAME line containing {@code text} arrived since the step began. */
    Native950QuestAcceptanceKit expectMessage(String text) { pump(); for (int i = chatMark; i < chat.size(); i++) if (chat.get(i).contains(text)) return check(true, ""); return check(false, "chat line '" + text + "' since the step, got " + chat.subList(chatMark, chat.size())); }
    /** These chat lines arrived since the step began, in this order (others may come between). */
    Native950QuestAcceptanceKit expectChat(String... inOrder) { return inOrder(chat, chatMark, "chat", inOrder); }
    /** No chat line containing {@code text} arrived since the step began. */
    Native950QuestAcceptanceKit expectNoChat(String text) { pump(); for (int i = chatMark; i < chat.size(); i++) check(!chat.get(i).contains(text), "unexpected chat line '" + chat.get(i) + "'"); return this; }
    /** Every chat line since the step began. */
    List<String> chatSinceStep() { pump(); return new ArrayList<>(chat.subList(chatMark, chat.size())); }
    List<String> chat() { pump(); return Collections.unmodifiableList(chat); }
    /** A dialogue page (NPC, player, box or menu) since the step began contains {@code text}. */
    Native950QuestAcceptanceKit expectLine(String text) { pump(); for (int i = transcriptMark; i < transcript.size(); i++) if (transcript.get(i).contains(text)) return check(true, ""); return check(false, "dialogue line '" + text + "' not in " + transcript.subList(transcriptMark, transcript.size())); }
    /** These dialogue lines appear in this order since the step began (other lines may come between). */
    Native950QuestAcceptanceKit expectTranscript(String... lines) { return inOrder(transcript, transcriptMark, "transcript", lines); }
    /** No dialogue page since the step began contains {@code text}. */
    Native950QuestAcceptanceKit expectNoLine(String text) { pump(); for (int i = transcriptMark; i < transcript.size(); i++) check(!transcript.get(i).contains(text), "unexpected dialogue line '" + transcript.get(i) + "'"); return this; }
    List<String> transcript() { pump(); return Collections.unmodifiableList(transcript); }
    private Native950QuestAcceptanceKit inOrder(List<String> log, int from, String what, String... lines) {
        pump(); int at = from;
        for (String line : lines) { while (at < log.size() && !log.get(at).contains(line)) at++; check(at < log.size(), what + " line '" + line + "' in order since the step, got " + log.subList(from, log.size())); at++; }
        return this;
    }
    /** Latest IF_SETTEXT of iface:component equals {@code text}. */
    Native950QuestAcceptanceKit expectText(int iface, int component, String text) { return check(text.equals(f.text(iface, component)), iface + ":" + component + " = '" + text + "', got '" + f.text(iface, component) + "'"); }
    Native950QuestAcceptanceKit expectFace(int face) { return check(f.dialogue() == face, "dialogue interface " + face + ", got " + f.dialogue()); }
    Native950QuestAcceptanceKit expectMenu(String... labels) { pump();
        if (skillScreenOpen()) { List<String> rows = skillScreenRows(); for (String l : labels) if (!pageTurner(l)) check(rows.contains(l), "the lamp skill screen offers '" + l + "': " + rows); return this; }
        if (offerOpen()) return check(labels.length == 2 && OFFER[0].equalsIgnoreCase(labels[0]) && OFFER[1].equalsIgnoreCase(labels[1]), "menu " + Arrays.toString(labels) + ", got the quest accept screen"); return check(f.dialogue() == 1188 && Arrays.equals(menu, labels), "menu " + Arrays.toString(labels) + ", got " + Arrays.toString(menu) + " on " + f.dialogue()); }
    /**
     * An option menu is open and offers every one of {@code labels} once, in this order, other rows possibly between: a shared
     * NPC's chooser (foundation: one entry per quest that claims the NPC, then "Talk about something else."), where another
     * implemented quest may add its own topic. Keep one {@link #expectMenu} where only this quest claims the NPC.
     */
    Native950QuestAcceptanceKit expectMenuIncludes(String... labels) {
        pump(); check(f.dialogue() == 1188, "an option menu is open for " + Arrays.toString(labels) + ", got " + f.dialogue());
        int at = 0;
        for (String label : labels) {
            int count = 0; for (String row : menu) if (row.equals(label)) count++;
            check(count == 1, "menu " + Arrays.toString(menu) + " offers '" + label + "' exactly once, got " + count);
            while (at < menu.length && !menu[at].equals(label)) at++;
            check(at < menu.length, "menu " + Arrays.toString(menu) + " offers " + Arrays.toString(labels) + " in this order");
            at++;
        }
        return this;
    }
    /**
     * The router refused the last input (its counted rejection: a stale slot, an answer to a closed or consumed page, an
     * unarmed option row, an unported option ...).
     */
    Native950QuestAcceptanceKit expectRejected() { return check(rejections() > inputMark, "the router refused the last input (" + inputMark + " -> " + rejections() + "), chat " + chatSinceStep()); }
    /**
     * {@link #expectRejected()} plus the refusal the player was shown: a chat line containing {@code refusal} since the
     * step began. A counted refusal alone does not say why the input was refused; name the reason whenever it is specific.
     */
    Native950QuestAcceptanceKit expectRejected(String refusal) { expectRejected(); return expectMessage(refusal); }
    /** The router refused nothing in this step. */
    Native950QuestAcceptanceKit expectAccepted() { return check(rejections() == rejectMark, "the router refused nothing in this step, chat " + chatSinceStep()); }
    Native950QuestAcceptanceKit expectNoDialogue() { return check(!conversing(), "the conversation has ended (interface " + f.dialogue() + ")"); }
    /** IF_OPENSUB mounted {@code iface} into root:host since the step began. */
    Native950QuestAcceptanceKit expectOpened(int root, int host, int iface) {
        pump(); for (int i = mountMark; i < mounts.size(); i++) if (mounts.get(i)[0] == ((root << 16) | host) && mounts.get(i)[1] == iface) return check(true, "");
        return check(false, "interface " + iface + " mounted in " + root + ":" + host + " since the step");
    }
    /** An index-40 archive (MUSIC or MUSIC_JINGLE) was sent since the step began. */
    Native950QuestAcceptanceKit expectAudio(int archive) { pump(); return check(audio.subList(audioMark, audio.size()).contains(archive), "audio " + archive + " since the step, got " + audio.subList(audioMark, audio.size())); }

    /** Whether the main player's client is sent {@code n} in NPC_INFO (and may click it). */
    Native950QuestAcceptanceKit expectVisible(NPC n, boolean drawn) { return expectNpcVisible(f, n, drawn); }
    /**
     * Per-viewer visibility: {@code viewer}'s own NPC_INFO (its own viewport) holds {@code n} iff {@code drawn}, and
     * the router lets that viewer click it iff {@code drawn}. Use with {@link #viewer} for private or stage-gated NPCs.
     */
    Native950QuestAcceptanceKit expectNpcVisible(Native950QuestTestFixture viewer, NPC n, boolean drawn) {
        viewer.sync(); if (viewer == f) pump();
        boolean published = false; for (int held : viewer.view.viewport().snapshot().indices) if (held == n.getIndex()) published = true;
        check(published == drawn, "NPC " + n.getId() + " at " + n.getX() + "," + n.getY() + " sent to " + viewer.player.getUsername() + "'s client = " + drawn + ", got " + published);
        return check(viewer.view.canInteract(viewer.player, n.getIndex()) == drawn, "NPC " + n.getId() + " clickable by " + viewer.player.getUsername() + " = " + drawn);
    }
    Native950QuestAcceptanceKit expectForm(WorldObject o, int form) { return check(clientForm(o) == form, "object " + o.getId() + " drawn as " + form + ", got " + clientForm(o)); }
    Native950QuestAcceptanceKit expectNpcForm(NPC n, int form) { return check(clientNpcForm(n) == form, "NPC " + n.getId() + " drawn as " + form + ", got " + clientNpcForm(n)); }

    /**
     * Obligation I on the wire, for a completion that happened in the current step: status 2; quest points and varp
     * 1297 = {@code qpBefore} + cache points; every quest variable at or above its completed value on the wire; screen
     * 859 mounted in 1477:736 exactly once in this step with the cache title (859:11) and exactly {@code rewardLines}
     * (859:20); Quest Complete 3 iff the quest is Novice; the achievement line exactly once; then 859:44 Continue
     * closes the screen.
     */
    Native950QuestAcceptanceKit expectCompleted(int qpBefore, String rewardLines) {
        pump(); expectStatus(2);
        check(questPoints() == qpBefore + def.points, "quest points " + qpBefore + " + " + def.points + ", got " + questPoints());
        expectVar(QUEST_POINTS_VARP, qpBefore + def.points);
        for (int[] v : def.varps) { Integer w = wireVarp(v[0]); check(w != null && w >= v[2], "varp " + v[0] + " at its completed value " + v[2] + " on the wire, got " + w); }
        for (int[] v : def.varbits) { Integer w = wireVarbit(v[0]); check(w != null && w >= v[2], "varbit " + v[0] + " at its completed value " + v[2] + " on the wire, got " + w); }
        check(completionScreens(mountMark) == 1, "completion screen 859 mounted in 1477:736 once in this step, got " + completionScreens(mountMark));
        check(Native950QuestCompletion.isOpen(p()), "the completion screen is open");
        check(def.name.equals(f.text(Native950QuestCompletion.INTERFACE, Native950QuestCompletion.TITLE)), "completion title '" + def.name + "', got " + f.text(859, 11));
        check(rewardLines != null && rewardLines.equals(f.text(Native950QuestCompletion.INTERFACE, Native950QuestCompletion.REWARDS)), "reward lines '" + rewardLines + "', got '" + f.text(859, 20) + "'");
        boolean jingle = audio.subList(audioMark, audio.size()).contains(Native950QuestR6Pins.QUEST_COMPLETE_3);
        check(jingle == (def.difficulty == Native950QuestR6Pins.NOVICE), "Quest Complete 3 plays iff Novice (difficulty " + def.difficulty + "): " + audio.subList(audioMark, audio.size()));
        String line = Native950QuestRegistry.completionMessage(def); int said = 0;
        for (int i = chatMark; i < chat.size(); i++) if (chat.get(i).equals(line)) said++;
        check(said == 1, "the achievement line '" + line + "' once in this step, got " + said);
        f.button(Native950QuestCompletion.INTERFACE, Native950QuestCompletion.CONTINUE, 1, -1, -1);
        decodedButton(Native950QuestCompletion.INTERFACE, Native950QuestCompletion.CONTINUE, 1, -1, -1); pump();
        return check(!Native950QuestCompletion.isOpen(p()), "Continue closes the completion screen");
    }
    private int completionScreens(int from) {
        pump(); int n = 0; int host = (Native950QuestCompletion.ROOT << 16) | Native950QuestCompletion.HOST;
        for (int i = from; i < mounts.size(); i++) if (mounts.get(i)[0] == host && mounts.get(i)[1] == Native950QuestCompletion.INTERFACE) n++;
        return n;
    }
    /**
     * Obligation D refusal: after an Accept with unmet requirements the quest is not started, and the shared gate's
     * exact refusal (the unmet cache requirements) arrived as a chat line in this step.
     */
    Native950QuestAcceptanceKit expectRequirementRefusal() {
        String refusal = Native950QuestRequirements.refusalFor(p(), key);
        check(refusal != null, "a requirement of " + def.name + " is unmet");
        expectStatus(0).expectStage(0);
        return expectMessage(refusal);
    }
    /**
     * Obligation K: each {stage, flags} row is never complete, cannot be (re)started, reports in progress, is published
     * as the cache started value (single-variable quests; below the completed value otherwise), survives a relog
     * unchanged; then the current row is restored.
     */
    Native950QuestAcceptanceKit expectMalformedRows(int[]... rows) throws Exception {
        int s0 = stage(), f0 = flags();
        for (int[] row : rows) {
            stage(row[0], row[1]); String label = "malformed row " + row[0] + "/" + row[1];
            for (int pass = 0; pass < 2; pass++) {
                String when = pass == 0 ? "" : " after a relog";
                check(stage() == row[0] && flags() == row[1], label + " is preserved unchanged" + when + ", got " + stage() + "/" + flags());
                check(status() == (row[0] > 0 ? 1 : 0), label + " reports " + (row[0] > 0 ? "in progress" : "not started") + when + ", got " + status());
                check(!Native950QuestRegistry.start(p(), key), label + " cannot be (re)started" + when);
                if (singleVariable() && row[0] > 0) check(questVar() == startedValue(def), label + " is published as the started value " + startedValue(def) + when + ", got " + questVar());
                else check(questVar() < completedValue(def), label + " is published below the completed value" + when + ", got " + questVar());
                if (pass == 0) relog();
            }
        }
        return stage(s0, f0);
    }

    /**
     * The real save codec in memory, a fresh player, channel and router: stage, flags, backpack, worn items, bank, XP,
     * money pouch and quest points survive, and every quest variable is republished on the new session.
     */
    Native950QuestAcceptanceKit relog() throws Exception {
        pump();
        int s = stage(), fl = flags(), qp = questPoints(); long pouch = p().getMoneyPouchValue();
        Map<Integer, Long> owned = ownedItems(); double[] xp = new double[xpMark.length]; for (int i = 0; i < xp.length; i++) xp[i] = f.xp(i);
        int[] worn = wornIds();
        Map<Integer, Integer> bag = new HashMap<>();
        for (int i = 0; i < 28; i++) { Item it = p().getInventory().getItem(i); if (it != null) bag.merge(it.getId(), it.getAmount(), Integer::sum); }
        if (fighting) { Native950World.getInstance().nativeCombat().detach(p()); fighting = false; }
        Native950QuestNpcs.onLogout(p());
        inputsBefore += f.inputs; f = f.relog(name); relogs++;
        clientVarps.clear(); seen = 0; seenFixture = f; step();
        check(stage() == s && flags() == fl, "relog keeps stage " + s + "/" + fl + ", got " + stage() + "/" + flags());
        for (Map.Entry<Integer, Integer> e : bag.entrySet()) check(f.amount(e.getKey()) == e.getValue(), "relog keeps " + e.getValue() + " x " + e.getKey() + " in the backpack");
        check(ownedItems().equals(owned), "relog keeps every item owned anywhere: " + owned + " -> " + ownedItems());
        check(Arrays.equals(wornIds(), worn), "relog keeps every worn item: " + Arrays.toString(worn) + " -> " + Arrays.toString(wornIds()));
        check(xpChanges(xp).isEmpty(), "relog keeps every skill's XP, changed: " + xpChanges(xp));
        check(p().getMoneyPouchValue() == pouch, "relog keeps the money pouch");
        check(questPoints() == qp, "relog keeps " + qp + " quest points, got " + questPoints());
        expectVar(QUEST_POINTS_VARP, qp);
        return expectQuestVars();
    }

    // ================================================================================================ client model (decrypted frames, in order)
    Integer wireVarp(int id) { pump(); return clientVarps.get(id); }
    Integer wireVarbit(int id) {
        pump(); VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id); Integer base = clientVarps.get(d.baseVar);
        if (base == null) return null; int width = d.endBit - d.startBit + 1;
        return (int) ((base >>> d.startBit) & (width >= 32 ? 0xffffffffL : (1L << width) - 1));
    }
    private void pump() {
        if (seenFixture != f || f.frames.size() < seen) { seenFixture = f; seen = 0; }
        for (; seen < f.frames.size(); seen++) {
            Native950QuestTestFixture.Frame fr = f.frames.get(seen); byte[] b = fr.body;
            if (fr.kind == ServerPacket.VARP_LARGE && b.length == 6) clientVarps.put(((u(b[0]) - 128) & 255) | (u(b[1]) << 8), (u(b[2]) << 8) | u(b[3]) | (u(b[4]) << 24) | (u(b[5]) << 16));
            else if (fr.kind == ServerPacket.VARP_SMALL && b.length == 3) clientVarps.put(((u(b[2]) - 128) & 255) | (u(b[1]) << 8), (int) b[0]);
            else if (fr.kind == ServerPacket.VARBIT_SMALL && b.length == 3) setBits(u(b[1]) | (u(b[2]) << 8), (u(b[0]) - 128) & 255);
            else if (fr.kind == ServerPacket.VARBIT_LARGE && b.length == 6) setBits(u(b[4]) | (u(b[5]) << 8), (u(b[0]) << 24) | (u(b[1]) << 16) | (u(b[2]) << 8) | u(b[3]));
            else if (fr.kind == ServerPacket.IF_SETTEXT && b.length >= 5) {
                int hash = Native950QuestTestFixture.be(b, 0); String text = new String(b, 4, b.length - 5, CP1252);
                if (hash == (1184 << 16 | 10)) transcript.add("npc: " + text); else if (hash == (1191 << 16 | 10)) transcript.add("me: " + text); else if (hash == (1186 << 16 | 3)) transcript.add("box: " + text);
            } else if (fr.kind == ServerPacket.RUNCLIENTSCRIPT && b.length >= 5 && Native950QuestTestFixture.be(b, b.length - 4) == 5589) {
                Object[] args = scriptArgs(b); int count = (Integer) args[0]; menu = new String[count];
                for (int i = 0; i < count; i++) menu[i] = (String) args[2 + i];
                transcript.add("menu: " + args[1] + " | " + String.join(" | ", menu));
            } else if (fr.kind == ServerPacket.IF_SETHIDE && b.length == 5 && ((u(b[2]) << 24) | (u(b[3]) << 16) | (u(b[0]) << 8) | u(b[1])) == (1500 << 16 | 400) && b[4] == 0) {
                // DIALOGUE-UI: the Quest Overview's accept bar shown = the quest offer the conversation asked for.
                menu = OFFER.clone();
                transcript.add("menu: " + Native950QuestOffer.title(p()) + " | " + String.join(" | ", menu));
            } else if (fr.kind == ServerPacket.MESSAGE_GAME && b.length >= 6) chat.add(gameMessage(b));
            else if (fr.kind == ServerPacket.MUSIC && b.length == 5) audio.add((u(b[0]) << 24) | (u(b[1]) << 16) | (u(b[2]) << 8) | u(b[3]));
            else if (fr.kind == ServerPacket.MUSIC_JINGLE && b.length == 5) audio.add((u(b[0]) << 8) | u(b[1]) | (u(b[2]) << 24) | (u(b[3]) << 16));
            else if (fr.kind == ServerPacket.IF_OPENSUB && b.length >= 19) mounts.add(new int[]{Native950QuestTestFixture.be(b, 0), ((u(b[16]) - 128) & 255) | (u(b[17]) << 8)});
        }
    }
    private void setBits(int varbit, int value) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(varbit); int width = d.endBit - d.startBit + 1;
        long mask = (width >= 32 ? 0xffffffffL : (1L << width) - 1) << d.startBit; int base = clientVarps.getOrDefault(d.baseVar, 0);
        clientVarps.put(d.baseVar, (int) ((base & ~mask) | (((long) value << d.startBit) & mask)));
    }
    /** MESSAGE_GAME body: smart type, 4-byte flags word, name fields per flag bits, then the NUL-terminated text. */
    private static String gameMessage(byte[] b) {
        int at = u(b[0]) < 128 ? 1 : 2; at += 4; int flags = u(b[at++]);
        if ((flags & 1) != 0) { while (b[at] != 0) at++; at++; }
        if ((flags & 2) != 0) { while (b[at] != 0) at++; at++; }
        int end = at; while (end < b.length && b[end] != 0) end++;
        return new String(b, at, end - at, CP1252);
    }
    /** RUNCLIENTSCRIPT body: type chars, NUL, arguments last-to-first, BE script id. */
    private static Object[] scriptArgs(byte[] b) {
        int n = 0; while (b[n] != 0) n++; Object[] args = new Object[n]; int at = n + 1;
        for (int i = n - 1; i >= 0; i--) {
            if (b[i] == 's') { int e = at; while (b[e] != 0) e++; args[i] = new String(b, at, e - at, CP1252); at = e + 1; }
            else if (b[i] == 'l') at += 8; else { args[i] = Native950QuestTestFixture.be(b, at); at += 4; }
        }
        return args;
    }
    private static String itemName(int id) { try { return ItemDefinitions.getItemDefinitions(id).getName(); } catch (RuntimeException e) { return "?"; } }
    private static int u(byte b) { return b & 255; }
}

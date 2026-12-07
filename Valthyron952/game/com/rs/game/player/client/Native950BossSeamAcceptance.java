package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.actions.HomeTeleport;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES C0-3 (FOUNDATION 3.1 "Proofs"): the boss seam acceptance. Two test modules are registered through
 * {@link Native950BossRegistry#registerTestModule} - {@code Thrower}, first in dispatch order, whose every hook throws, and
 * {@code Seam}, which records what reaches it - and two real {@link Native950Session}s are admitted through
 * {@link Native950World#admitForTest} and driven by ENCRYPTED client input and real production ticks
 * ({@link Native950World#tickForTest}, 600 ms of virtual clock each). Every router hook is reached through the transport:
 *
 * <ol>
 *   <li>login (H18) and the world/player ticks (H23);</li>
 *   <li>object options 1-5 claimed and dispatched (H3/H4), a module approach tile (H9), object examine (H8), a multiloc
 *       form clicked by its drawn id (H17), item-on-object in mode 61 (H13/H14);</li>
 *   <li>NPC Talk-to (H5/H7), NPC examine (H10), item-on-NPC (H6/H15), per-viewer visibility (H25);</li>
 *   <li>backpack option (H16), item-on-item (H12), an interface button (H11) also during a quest scene (H42), string input
 *       (H1), area movement (H2);</li>
 *   <li>a teleport refusal at the lodestone gate (H31), an attack refusal (H33), a walk-refusing test status that stops
 *       an Attack-click approach and refuses a walk (H41/H19);</li>
 *   <li>graveTile/respawnTile/safeDeath answers honoured on BOTH lethal paths (the melee owner and applyHit -&gt;
 *       Player.sendDeath), onPlayerDeath once per death (H27-H30);</li>
 *   <li>SUPPRESS on a legacy spawns.json row and on a Native950Cities table row with the live spawn flags, ADOPT rows handed
 *       to {@code adopt} after placement, the module's own populateRegion (H21/H22/H24), and the Slayer placement index
 *       skipping the suppressed rows (H43);</li>
 *   <li>the Exit UI logout button refused and then allowed by logoutRequest (H40), onLogout before
 *       {@code Native950Instances.onLogout} (H20), worldCleared on every module when the LAST session is released (H39),
 *       and a relog whose onLogin sees the restored tile;</li>
 *   <li>the throwing module is isolated and counted at every hook it overrides while both sessions stay healthy (R2/R6),
 *       and preflight's verifyModules names it (H37);</li>
 *   <li>a child JVM whose {@code Native950BossStanding} and {@code Native950BossPresentation} class initialisers throw
 *       (the real class bytes with a throwing {@code <clinit>}, defined by {@link FaultingLoader}): its session stays open
 *       and region population and the Slayer placement index stay complete (R6).</li>
 * </ol>
 *
 * <p>Boots the read-only cache on embedded channels; never authenticates, opens a listener or touches an account file (the
 * save store is a fresh temporary directory). Cache ids are name-checked and SHA-256 pinned
 * ({@value #PINS}).
 */
public final class Native950BossSeamAcceptance {
    private static int checks, inputs, ticks;
    private static final Charset CP1252 = Charset.forName("windows-1252");

    static final String KEY = "test:boss-seam", THROWER_KEY = "test:boss-thrower";
    static final String PINS = "/native950/boss-seam-acceptance-950.properties";
    static final int DORIC = 284, GOBLIN = 12353, BANKER = 494, SCORPION = 108, MOSS_GIANT = 1587;
    static final int STATUE = 36749, MULTILOC = 133867, MULTILOC_FORM = 45283;
    static final int BEER = 1917, BONES = 526;
    /** The shared death-path acceptance's wiki-verified rune loadout must risk a stack and create a grave. */
    static final int[] CARRIED = {1127, 1079, 1163, 1185, 1201, 1303};
    static final int TEST_IFACE = 64010;
    static final WorldTile STATUE_TILE = new WorldTile(3231, 3220, 0), MULTILOC_TILE = new WorldTile(3225, 3210, 0);
    static final WorldTile START_A = new WorldTile(3226, 3218, 0), START_B = new WorldTile(3222, 3245, 0);
    /** The free tiles nearest START_A/START_B the sessions are admitted on. */
    static WorldTile startA, startB;
    static final int POPULATION_REGION = 10802;
    static final WorldTile CITY_SUPPRESS = new WorldTile(2715, 3218, 0), CITY_ADOPT = new WorldTile(2719, 3223, 0);
    static final WorldTile LEGACY_SUPPRESS = new WorldTile(2692, 3204, 0), LEGACY_ADOPT = new WorldTile(2695, 3216, 0);
    static final String OBJECT_EXAMINE = "The seam module examines this statue.", NPC_EXAMINE = "The seam module examines Doric.";
    static final String ATTACK_REFUSAL = "The seam module refuses this attack.", TELEPORT_REFUSAL = "The seam module holds you here.";
    static final String LOGOUT_REFUSAL = "The seam module defers your logout.", SAFE_DEATH = "The seam module keeps your items.";
    static final String SCENE_REFUSAL = "You cannot do that during this scene";
    /** The live launcher's overlay flags (Start-950Server.ps1); spawns are switched on for the population section. */
    static final String[] OVERLAYS = {Native950Cities.OVERLAY_PROPERTY, Native950Lumbridge.OVERLAY_PROPERTY, Native950Ardougne.OVERLAY_PROPERTY,
            Native950Falador.OVERLAY_PROPERTY, Native950Varrock.OVERLAY_PROPERTY, Native950Havenhythe.OVERLAY_PROPERTY,
            Native950Rellekka.OVERLAY_PROPERTY, Native950Yanille.OVERLAY_PROPERTY, Native950Taverley.OVERLAY_PROPERTY,
            Native950AlKharid.OVERLAY_PROPERTY, Native950Edgeville.OVERLAY_PROPERTY};

    private Native950BossSeamAcceptance() { }

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    static void pass(String what) { System.out.println("PASS: " + what); }

    // ================================================================= the test modules

    /** Records everything that reaches it; its answers are switched by the acceptance. */
    static final class Seam implements Native950BossModule {
        boolean claimObjects = true, matchMultiloc = true, claimNpc = true, promptPending;
        WorldTile approachTile, graveTile, respawnTile, populateTile;
        NPC talkNpc, hidden, refuseAttackOn, populated;
        String logoutRefusal, safeDeath, teleportRefusal;
        int populateRegion = -1;
        final List<Native950BossStanding.Row> rows = new ArrayList<Native950BossStanding.Row>();
        final List<String> log = new ArrayList<String>();
        final List<int[]> objectUses = new ArrayList<int[]>(), objectItemUses = new ArrayList<int[]>();
        final List<Integer> buttons = new ArrayList<Integer>(), regions = new ArrayList<Integer>();
        final List<String> texts = new ArrayList<String>(), adoptedEvidence = new ArrayList<String>();
        final List<NPC> adopted = new ArrayList<NPC>();
        int talks, npcItemUses, npcItemSlot, npcItemId, inventoryUses, inventorySlot, pairs, logoutRequests, deaths,
                worldTicks, playerTicks, cleared, moves;
        String inventoryOption;
        WorldTile talkedFrom, npcItemFrom;

        public String key() { return KEY; }
        public void verifyCacheBindings() {
            Native950QuestPinFile.verify(PINS);
            npc(DORIC, "Doric"); npc(GOBLIN, "Goblin"); npc(BANKER, "Banker"); npc(SCORPION, "Poison Scorpion"); npc(MOSS_GIANT, "Moss giant");
            object(STATUE, "Statue"); object(MULTILOC_FORM, "Barrel");
            int[] forms = ObjectDefinitions.getObjectDefinitions(MULTILOC).transforms;
            if (!contains(forms, MULTILOC_FORM)) throw new IllegalStateException("object " + MULTILOC + " no longer has the form " + MULTILOC_FORM + ": " + Arrays.toString(forms));
            item(BEER, "Beer"); item(BONES, "Bones"); item(1351, "Bronze hatchet"); item(1265, "Bronze pickaxe"); item(1205, "Bronze dagger");
            item(1277, "Bronze sword"); item(1203, "Iron dagger"); item(1127, "Rune platebody"); item(1079, "Rune platelegs");
            item(1163, "Rune full helm"); item(1185, "Rune sq shield"); item(1201, "Rune kiteshield"); item(1303, "Rune longsword");
        }
        private static void npc(int id, String name) { if (!name.equals(NPCDefinitions.getNPCDefinitions(id).name)) throw new IllegalStateException("NPC " + id + " is not " + name); }
        private static void object(int id, String name) { if (!name.equals(ObjectDefinitions.getObjectDefinitions(id).name)) throw new IllegalStateException("object " + id + " is not " + name); }
        private static void item(int id, String name) { if (!name.equals(ItemDefinitions.getItemDefinitions(id).getName())) throw new IllegalStateException("item " + id + " is not " + name); }

        public int[] npcIds() { return new int[]{DORIC, GOBLIN}; }
        public int[] objectIds() { return new int[]{STATUE, MULTILOC}; }
        public int[] itemIds() { return new int[]{BEER, BONES}; }

        public boolean handlesNpc(Player p, NPC n, int option) { return claimNpc && option == 1 && n == talkNpc; }
        public void interactNpc(Player p, NPC n, int option) { talks++; talkedFrom = new WorldTile(p); }
        public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return n == talkNpc && itemId == BEER; }
        public void useItemOnNpc(Player p, NPC n, int slot, int itemId) { npcItemUses++; npcItemSlot = slot; npcItemId = itemId; npcItemFrom = new WorldTile(p); }
        public boolean visible(Player viewer, NPC n) { return n != hidden; }
        public String examineNpc(Player p, NPC n) { return n == talkNpc ? NPC_EXAMINE : null; }
        public String attackRefusal(Player p, NPC n) { return n == refuseAttackOn ? ATTACK_REFUSAL : null; }

        public boolean acceptsObject(Player p, WorldObject o, int option) {
            if (!claimObjects) return false;
            if (o.getId() == STATUE) return option >= 1 && option <= 5;
            return o.getId() == MULTILOC && option == 1;
        }
        public void useObject(Player p, WorldObject o, int option) { objectUses.add(new int[]{o.getId(), option, p.getX(), p.getY(), o.getX(), o.getY()}); }
        public WorldTile approach(Player p, WorldObject o, int option) { return o.getId() == STATUE && option == 5 ? approachTile : null; }
        public boolean matches(WorldObject o, int clickedId, Player p) { return matchMultiloc && o.getId() == MULTILOC && contains(o.getDefinitions().transforms, clickedId); }
        public String examineObject(Player p, WorldObject o) { return o.getId() == STATUE ? OBJECT_EXAMINE : null; }
        public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return o.getId() == STATUE && itemId == BEER; }
        public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { objectItemUses.add(new int[]{o.getId(), slot, itemId, p.getX(), p.getY()}); }

        public boolean handlesItem(Player p, int id, String option) { return id == BEER && "Drink".equals(option); }
        public void useInventory(Player p, int slot, int id, String option) { inventoryUses++; inventorySlot = slot; inventoryOption = option; }
        public boolean handlesPair(Player p, int a, int b) { return a == BEER && b == BONES || a == BONES && b == BEER; }
        public boolean combine(Player p, int slotA, int idA, int slotB, int idB) { pairs++; return true; }
        public boolean handleButton(Player p, Native950Actions.InterfaceAction a) { if (a.interfaceId() != TEST_IFACE) return false; buttons.add(a.componentId()); return true; }
        public boolean text(Player p, Native950Actions.StringDialogueAction a) { if (!promptPending) return false; promptPending = false; texts.add(a.text()); return true; }

        public void afterMovement(Player p, int fromX, int fromY, int fromPlane) { moves++; }
        public void onLogin(Player p) { log.add("login " + p.getUsername() + " @" + p.getX() + "," + p.getY() + "," + p.getPlane()); }
        public String logoutRequest(Player p) { logoutRequests++; return logoutRefusal; }
        public void onLogout(Player p) {
            Native950Instances.Instance instance = Native950Instances.of(p);
            log.add("logout " + p.getUsername() + " instance=" + (instance != null && !instance.released()) + " inside=" + Native950Instances.inside(p)
                    + " @" + p.getX() + "," + p.getY() + "," + p.getPlane());
        }
        public void onPlayerDeath(Player p) { deaths++; log.add("death " + p.getUsername() + " @" + p.getX() + "," + p.getY()); }
        public void playerTick(Player p) { playerTicks++; }
        public WorldTile graveTile(Player p) { return graveTile; }
        public WorldTile respawnTile(Player p) { return respawnTile; }
        public String safeDeath(Player p) { return safeDeath; }
        public String teleportRefusal(Player p, WorldTile destination) { return teleportRefusal; }

        public List<Native950BossStanding.Row> standing() { return rows; }
        public void adopt(NPC npc) {
            Native950World world = Native950World.getInstance();
            WorldTile home = npc.getRespawnTile();
            adopted.add(npc);
            adoptedEvidence.add(npc.getId() + "@" + home.getX() + "," + home.getY() + " inWorld=" + (World.getNPCs().get(npc.getIndex()) == npc)
                    + " roster=" + world.nativeNpcs().contains(npc) + " cities=" + Native950Cities.placed().contains(npc) + " authored=" + world.isAuthoredNpc(npc));
        }
        public int populateRegion(int region) {
            regions.add(region);
            if (region != populateRegion) return 0;
            populateTile = nearestFree(new WorldTile(2705, 3210, 0));
            populated = NPC.createNative950Diagnostic(DORIC, populateTile);
            Native950World.getInstance().addAuthoredNpc(populated, null, 0);
            return 1;
        }
        public void worldTick() { worldTicks++; }
        public void worldCleared() { cleared++; talkNpc = null; hidden = null; refuseAttackOn = null; populated = null; }
    }

    /** First in dispatch order; every hook it overrides throws. Nothing it does may reach a session. */
    static final class Thrower implements Native950BossModule {
        private static RuntimeException boom(String hook) { return new IllegalStateException("seam thrower: " + hook); }
        public String key() { return THROWER_KEY; }
        public int[] npcIds() { return new int[]{DORIC, GOBLIN}; }
        public int[] objectIds() { return new int[]{STATUE, MULTILOC}; }
        public int[] itemIds() { return new int[]{BEER, BONES}; }
        public boolean handlesNpc(Player p, NPC n, int option) { throw boom("handlesNpc"); }
        public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { throw boom("acceptsItemOnNpc"); }
        public boolean visible(Player viewer, NPC n) { throw boom("visible"); }
        public String examineNpc(Player p, NPC n) { throw boom("examineNpc"); }
        public String attackRefusal(Player p, NPC n) { throw boom("attackRefusal"); }
        public boolean acceptsObject(Player p, WorldObject o, int option) { throw boom("acceptsObject"); }
        public boolean matches(WorldObject o, int clickedId, Player p) { throw boom("matches"); }
        public String examineObject(Player p, WorldObject o) { throw boom("examineObject"); }
        public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { throw boom("acceptsItemOnObject"); }
        public boolean handlesItem(Player p, int id, String option) { throw boom("handlesItem"); }
        public boolean handlesPair(Player p, int a, int b) { throw boom("handlesPair"); }
        public boolean handleButton(Player p, Native950Actions.InterfaceAction a) { throw boom("handleButton"); }
        public boolean text(Player p, Native950Actions.StringDialogueAction a) { throw boom("text"); }
        public void afterMovement(Player p, int fromX, int fromY, int fromPlane) { throw boom("afterMovement"); }
        public void onLogin(Player p) { throw boom("onLogin"); }
        public String logoutRequest(Player p) { throw boom("logoutRequest"); }
        public void onLogout(Player p) { throw boom("onLogout"); }
        public void onPlayerDeath(Player p) { throw boom("onPlayerDeath"); }
        public void playerTick(Player p) { throw boom("playerTick"); }
        public WorldTile graveTile(Player p) { throw boom("graveTile"); }
        public WorldTile respawnTile(Player p) { throw boom("respawnTile"); }
        public String safeDeath(Player p) { throw boom("safeDeath"); }
        public String teleportRefusal(Player p, WorldTile destination) { throw boom("teleportRefusal"); }
        public List<Native950BossStanding.Row> standing() { throw boom("standing"); }
        public int populateRegion(int region) { throw boom("populateRegion"); }
        public void worldTick() { throw boom("worldTick"); }
        public void worldCleared() { throw boom("worldCleared"); }
    }

    /** The hooks the throwing module must have been isolated at (each "Thrower#test:boss-thrower.&lt;hook&gt;"). */
    static final String[] THROWER_HOOKS = {"handlesNpc", "acceptsItemOnNpc", "visible", "examineNpc", "attackRefusal", "acceptsObject", "matches",
            "examineObject", "acceptsItemOnObject", "handlesItem", "handlesPair", "handleButton", "text", "afterMovement", "onLogin",
            "logoutRequest", "onLogout", "onPlayerDeath", "playerTick", "graveTile", "respawnTile", "safeDeath", "teleportRefusal",
            "standing", "populateRegion", "worldTick", "worldCleared"};

    // ================================================================= main

    public static void main(String[] args) throws Exception {
        if (args.length < 1) { System.out.println("FAIL usage: Native950BossSeamAcceptance <950-flat-cache-directory>"); System.exit(2); }
        try {
            for (String property : OVERLAYS) System.setProperty(property, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            System.clearProperty(Native950SpawnScope.PROPERTY);
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            final Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            final Path profiles = Files.createTempDirectory("950-boss-seam-");
            final int[] population = world.execute(() -> run(world, new Native950SaveStore(profiles))).get(900, TimeUnit.SECONDS);
            faultedChild(args[0], population);
            System.out.println("PASS Native950BossSeamAcceptance: " + checks + " checks, " + inputs + " encrypted inputs, " + ticks + " production ticks."
                    + " Two test modules (one throwing at every hook) reached through encrypted input at every router hook: object options 1-5"
                    + " claimed and dispatched, a module approach tile, object examine, a multiloc form, item-on-object mode 61, NPC Talk-to, NPC"
                    + " examine, item-on-NPC, per-viewer visibility, backpack option, item-on-item, interface buttons incl. during a quest scene,"
                    + " string input, a lodestone teleport refused, an attack refused, a walk-refusing status holding an Attack approach and a walk;"
                    + " grave/respawn/safe-death answers honoured on both lethal paths with onPlayerDeath once per death; SUPPRESS of a legacy and a"
                    + " Cities table row with live spawn flags, ADOPT rows adopted after placement, the module's own population, the Slayer placement"
                    + " index skipping the suppressed rows; the Exit UI logout refused then allowed, onLogout before the instance evacuation,"
                    + " worldCleared on every module at the last session's release, a relog whose onLogin sees the restored tile; the throwing module"
                    + " isolated and counted with both sessions healthy; and in a child JVM whose Native950BossStanding and Native950BossPresentation"
                    + " throw at class initialisation, the session stays open and population and the Slayer index stay complete.");
            System.out.println("Disposable profile directory: " + profiles);
            System.exit(0);
        } catch (Throwable failure) {
            System.out.println("FAIL Native950BossSeamAcceptance after " + checks + " checks: " + failure);
            failure.printStackTrace(System.out);
            System.exit(1);
        }
    }

    // ================================================================= the world-thread body

    static final List<Client> CLIENTS = new ArrayList<Client>();

    private static int[] run(Native950World world, Native950SaveStore store) throws Exception {
        check(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "a fresh isolated JVM");
        NPCSpawnsDataParser.init();
        check(NPCSpawnsDataParser.native947SpawnRegions() > 0, "the staged 910 spawn rows are loaded");
        Native950Bindings table = Native950Bindings.tryLoad();
        check(table != null, "the actual 950 UI bindings load");
        Native950Content content = Native950InstanceAcceptance.content(table);

        Thrower thrower = new Thrower();
        Seam seam = new Seam();
        seam.verifyCacheBindings();
        seam.rows.add(new Native950BossStanding.Row(SCORPION, CITY_SUPPRESS.getX(), CITY_SUPPRESS.getY(), 0, Native950BossStanding.Action.SUPPRESS, KEY, "seam: a Cities table row"));
        seam.rows.add(new Native950BossStanding.Row(SCORPION, CITY_ADOPT.getX(), CITY_ADOPT.getY(), 0, Native950BossStanding.Action.ADOPT, KEY, "seam: a Cities table row"));
        seam.rows.add(new Native950BossStanding.Row(MOSS_GIANT, LEGACY_SUPPRESS.getX(), LEGACY_SUPPRESS.getY(), 0, Native950BossStanding.Action.SUPPRESS, KEY, "seam: a legacy spawns.json row"));
        seam.rows.add(new Native950BossStanding.Row(MOSS_GIANT, LEGACY_ADOPT.getX(), LEGACY_ADOPT.getY(), 0, Native950BossStanding.Action.ADOPT, KEY, "seam: a legacy spawns.json row"));
        seam.populateRegion = POPULATION_REGION;
        check(Native950BossRegistry.module(KEY) == null && Native950BossRegistry.module(THROWER_KEY) == null, "no module answers the test keys before registration");
        Native950BossRegistry.registerTestModule(thrower);
        Native950BossRegistry.registerTestModule(seam);
        List<Native950BossModule> order = Native950BossHooks.modules();
        check(order.size() >= 2 && order.get(order.size() - 2) == thrower && order.get(order.size() - 1) == seam,
                "both test modules are registered after the table modules, the thrower first: " + order);
        Native950BossHooks.preload(); // H44: the bootstrap task never throws, even with a module whose standing() throws
        check(Native950BossRegistry.moduleId(KEY) == Native950BossModuleTable.TEST_MODULE_ID && Native950BossRegistry.budget(KEY) == 0, "a test module has id 0xFFFF and no save budget");
        pass("seam module ids verified by name and SHA-256 pins (" + PINS + "); Thrower then Seam registered; bootstrap preload ok");

        try {
            placementIndex(seam);
            NPC banker = NPC.createNative950Diagnostic(BANKER, new WorldTile(3217, 3257, 0));
            world.addAuthoredNpc(banker, null, 0);
            startA = nearestFree(START_A); startB = nearestFree(START_B);
            Client a = new Client(world, "seama", 1, new int[]{21, 5, 9, 3}, startA, content, store, banker);
            Client b = new Client(world, "seamb", 2, new int[]{23, 7, 11, 5}, startB, content, store, banker);
            login(seam, a, b);
            tick(3);
            worldTicks(seam);
            objects(seam, a);
            npcs(world, seam, a);
            items(seam, a);
            buttons(seam, a);
            teleport(seam, a);
            NPC goblin = attack(world, seam, a);
            deaths(world, seam, a, goblin);
            int[] population = population(world, seam);
            a.healthy("before logout"); b.healthy("before logout");
            logout(world, seam, a, b);
            relog(world, seam, content, store, banker);
            isolation(seam);
            return population;
        } finally {
            Native950BossStatus.walkRefusalForTests(null);
            Native950BossRegistry.unregisterTestModule(seam);
            Native950BossRegistry.unregisterTestModule(thrower);
        }
    }

    // ================================================================= H43: the Slayer placement index

    private static void placementIndex(Seam seam) {
        check(Native950BossHooks.suppressesStanding(SCORPION, CITY_SUPPRESS.getX(), CITY_SUPPRESS.getY(), 0)
                && Native950BossHooks.suppressesStanding(MOSS_GIANT, LEGACY_SUPPRESS.getX(), LEGACY_SUPPRESS.getY(), 0)
                && !Native950BossHooks.suppressesStanding(SCORPION, CITY_ADOPT.getX(), CITY_ADOPT.getY(), 0)
                && !Native950BossHooks.suppressesStanding(MOSS_GIANT, LEGACY_ADOPT.getX(), LEGACY_ADOPT.getY(), 0)
                && !Native950BossHooks.suppressesStanding(MOSS_GIANT, LEGACY_SUPPRESS.getX() + 1, LEGACY_SUPPRESS.getY(), 0),
                "SUPPRESS answers exactly the seam's (id, tile) rows and nothing else");
        boolean citySource = false, cityAdoptSource = false;
        for (Native950PlacedIdentities.Row row : Native950PlacedIdentities.rows()) {
            if (row.npcId == SCORPION && row.x == CITY_SUPPRESS.getX() && row.y == CITY_SUPPRESS.getY() && row.plane == 0) citySource = true;
            if (row.npcId == SCORPION && row.x == CITY_ADOPT.getX() && row.y == CITY_ADOPT.getY() && row.plane == 0) cityAdoptSource = true;
        }
        boolean legacySource = false, legacyCityTwinSource = false, legacyAdoptSource = false;
        for (NPCSpawnsDataParser.Native950Spawn row : NPCSpawnsDataParser.native947Spawns(POPULATION_REGION)) {
            if (row.npcId == MOSS_GIANT && row.x == LEGACY_SUPPRESS.getX() && row.y == LEGACY_SUPPRESS.getY() && row.plane == 0) legacySource = true;
            if (row.npcId == SCORPION && row.x == CITY_SUPPRESS.getX() && row.y == CITY_SUPPRESS.getY() && row.plane == 0) legacyCityTwinSource = true;
            if (row.npcId == MOSS_GIANT && row.x == LEGACY_ADOPT.getX() && row.y == LEGACY_ADOPT.getY() && row.plane == 0) legacyAdoptSource = true;
        }
        check(citySource && cityAdoptSource && legacySource && legacyCityTwinSource && legacyAdoptSource,
                "the Cities rows and their legacy twin, plus the independent legacy rows, exist in their tables (region " + POPULATION_REGION + ")");
        List<Native950PlacedCreatureIndex.Placement> placements = Native950PlacedCreatureIndex.placements();
        check(!placed(placements, SCORPION, CITY_SUPPRESS) && !placed(placements, MOSS_GIANT, LEGACY_SUPPRESS),
                "H43: the Slayer placement index lists neither suppressed row");
        check(placed(placements, SCORPION, CITY_ADOPT) && placed(placements, MOSS_GIANT, LEGACY_ADOPT),
                "H43: the ADOPT rows (same identities, other tiles) stay in the Slayer placement index");
        seamPlacements = placements.size();
        placementSnapshot.clear();
        for(Native950PlacedCreatureIndex.Placement row:placements)
            placementSnapshot.add("P\t"+placementKey(row.npcId,row.x,row.y,row.plane));
        for(Native950BossStanding.Row row:Native950BossStanding.rows())
            if(row.action==Native950BossStanding.Action.SUPPRESS)
                placementSnapshot.add("S\t"+placementKey(row.npcId,row.x,row.y,row.plane));
        pass("H43: the Slayer placement index (" + placements.size() + " placements) skips the SUPPRESS rows of a Cities table row and a legacy row, keeps their ADOPT twins");
    }
    private static int seamPlacements;
    private static final List<String> placementSnapshot=new ArrayList<String>();
    private static String placementKey(int id,int x,int y,int plane){return id+":"+x+":"+y+":"+plane;}
    private static boolean placed(List<Native950PlacedCreatureIndex.Placement> placements, int id, WorldTile tile) {
        for (Native950PlacedCreatureIndex.Placement p : placements)
            if (p.npcId == id && p.x == tile.getX() && p.y == tile.getY() && p.plane == tile.getPlane()) return true;
        return false;
    }

    // ================================================================= H18, H23

    private static void login(Seam seam, Client a, Client b) {
        check(seam.log.size() == 2 && seam.log.get(0).equals("login seama @" + startA.getX() + "," + startA.getY() + ",0")
                && seam.log.get(1).equals("login seamb @" + startB.getX() + "," + startB.getY() + ",0"),
                "H18: onLogin runs once per admitted session, in admission order: " + seam.log);
        check(Native950BossHooks.failures().containsKey("Thrower#" + THROWER_KEY + ".onLogin"), "the thrower's onLogin threw and was isolated");
        a.healthy("after login"); b.healthy("after login");
        pass("H18: session.ready calls onLogin for each of two admitted sessions (the thrower's onLogin isolated): " + seam.log);
    }

    private static void worldTicks(Seam seam) {
        int world = seam.worldTicks, players = seam.playerTicks;
        long time = World.currentTime;
        tick(5);
        check(World.currentTime == time + 5 && seam.worldTicks == world + 5 && seam.playerTicks == players + 10,
                "H23: five production ticks run the module's worldTick 5 times and playerTick 10 times (two players): " + (seam.worldTicks - world) + "/" + (seam.playerTicks - players));
        pass("H23: each production tick runs worldTick once and playerTick once per native player; the thrower's worldTick/playerTick isolated");
    }

    // ================================================================= H3/H4, H8, H9, H13/H14, H17

    private static void objects(Seam seam, Client a) {
        WorldObject statue = objectAt(STATUE, STATUE_TILE), multiloc = objectAt(MULTILOC, MULTILOC_TILE);
        check(statue != null && multiloc != null, "statue " + STATUE + " stands at " + STATUE_TILE + " and multiloc " + MULTILOC + " at " + MULTILOC_TILE);
        check(noOptions(statue.getDefinitions().options), "the statue has no cache options: " + Arrays.toString(statue.getDefinitions().options));

        // control: without the module's claim the router has no owner for the statue
        seam.claimObjects = false;
        int uses = seam.objectUses.size();
        a.object(statue, 1, STATUE); tick(4);
        check(seam.objectUses.size() == uses && a.said("That object action is not available yet"), "control: an unclaimed statue option is refused by the router");
        seam.claimObjects = true;

        // options 1-4: claim + dispatch from the ordinary reach
        for (int option = 1; option <= 4; option++) {
            uses = seam.objectUses.size();
            a.object(statue, option, STATUE);
            for (int i = 0; i < 15 && seam.objectUses.size() == uses; i++) tick(1);
            check(seam.objectUses.size() == uses + 1, "H3/H4: object option " + option + " is claimed and dispatched to the module");
            int[] use = seam.objectUses.get(uses);
            check(use[0] == STATUE && use[1] == option && Math.max(Math.abs(use[2] - STATUE_TILE.getX()), Math.abs(use[3] - STATUE_TILE.getY())) == 1,
                    "option " + option + " dispatched once, after the walk, from a tile beside the statue (" + use[2] + "," + use[3] + ")");
        }
        // option 5 with a module approach tile two tiles off
        seam.approachTile = null;
        for (WorldTile candidate : new WorldTile[]{new WorldTile(3233, 3218, 0), new WorldTile(3233, 3222, 0), new WorldTile(3229, 3218, 0), new WorldTile(3229, 3222, 0)})
            if (seam.approachTile == null && World.isFloorFree(0, candidate.getX(), candidate.getY(), 1)) seam.approachTile = candidate;
        check(seam.approachTile != null, "a free approach tile two tiles from the statue");
        uses = seam.objectUses.size();
        a.object(statue, 5, STATUE);
        for (int i = 0; i < 15 && seam.objectUses.size() == uses; i++) tick(1);
        check(seam.objectUses.size() == uses + 1 && seam.objectUses.get(uses)[1] == 5 && seam.objectUses.get(uses)[2] == seam.approachTile.getX()
                && seam.objectUses.get(uses)[3] == seam.approachTile.getY(),
                "H9: option 5 walks to the module's approach tile " + seam.approachTile + " (not the ordinary reach) and dispatches there");
        seam.approachTile = null;
        pass("H3/H4/H9: object options 1-5 on statue " + STATUE + " (no cache options) claimed and dispatched once each after the walk; option 5 at the module's approach tile; unclaimed it is refused");

        // H8: examine
        a.object(statue, 6, STATUE); tick(1);
        check(a.said(OBJECT_EXAMINE), "H8: object examine answers the module's text on the wire");
        pass("H8: encrypted object examine answers the module's text (MESSAGE_GAME)");

        // H17: the drawn multiloc form
        seam.matchMultiloc = false;
        uses = seam.objectUses.size();
        int refusals = a.count("That object action is not available yet");
        a.object(multiloc, 1, MULTILOC_FORM); tick(3);
        check(seam.objectUses.size() == uses && a.count("That object action is not available yet") == refusals + 1,
                "control: a click naming the form id " + MULTILOC_FORM + " resolves no object without the module's matches");
        seam.matchMultiloc = true;
        a.object(multiloc, 1, MULTILOC_FORM);
        for (int i = 0; i < 15 && seam.objectUses.size() == uses; i++) tick(1);
        check(seam.objectUses.size() == uses + 1 && seam.objectUses.get(uses)[0] == MULTILOC && seam.objectUses.get(uses)[4] == MULTILOC_TILE.getX(),
                "H17: the click naming form " + MULTILOC_FORM + " resolves base object " + MULTILOC + " through the module's matches and dispatches");
        pass("H17: a click on multiloc " + MULTILOC + " by its drawn form " + MULTILOC_FORM + " resolves through the module's matches (refused without it)");

        // H13/H14: item on object, mode 61
        a.give(BEER, 1); a.give(BONES, 1); tick(2);
        int itemUses = seam.objectItemUses.size();
        a.itemOnObject(BEER, statue);
        for (int i = 0; i < 15 && seam.objectItemUses.size() == itemUses; i++) tick(1);
        check(seam.objectItemUses.size() == itemUses + 1 && seam.objectItemUses.get(itemUses)[1] == a.slot(BEER) && seam.objectItemUses.get(itemUses)[2] == BEER,
                "H13/H14: Beer on the statue claims mode " + Native950BossHooks.ITEM_ON_OBJECT_MODE + " and reaches useItemOnObject with its slot and id");
        check(Math.max(Math.abs(seam.objectItemUses.get(itemUses)[3] - STATUE_TILE.getX()), Math.abs(seam.objectItemUses.get(itemUses)[4] - STATUE_TILE.getY())) == 1,
                "item-on-object dispatched from beside the statue");
        pass("H13/H14: encrypted Beer-on-statue walked and dispatched in mode 61 with the backpack slot and item id");
        a.healthy("objects");
    }

    // ================================================================= H5/H7, H10, H6/H15, H25

    private static void npcs(Native950World world, Seam seam, Client a) {
        WorldTile home = nearestFree(new WorldTile(3226, 3223, 0));
        NPC doric = NPC.createNative950Diagnostic(DORIC, home);
        world.addAuthoredNpc(doric, null, 0);
        seam.talkNpc = doric;
        tick(2);
        int talks = seam.talks;
        a.npc(doric, 1);
        for (int i = 0; i < 15 && seam.talks == talks; i++) tick(1);
        check(seam.talks == talks + 1 && seam.talkedFrom != null && seam.talkedFrom.withinDistance(doric, 1), "H5/H7: Talk-to Doric walks and reaches the module's interactNpc beside him");
        pass("H5/H7: encrypted Talk-to on Doric claimed by the module and dispatched after the walk (" + seam.talkedFrom + ")");

        a.npc(doric, 6); tick(1);
        check(a.said(NPC_EXAMINE), "H10: NPC examine answers the module's text");
        pass("H10: encrypted NPC examine answers the module's text");

        int uses = seam.npcItemUses;
        a.itemOnNpc(BEER, doric);
        for (int i = 0; i < 15 && seam.npcItemUses == uses; i++) tick(1);
        check(seam.npcItemUses == uses + 1 && seam.npcItemId == BEER && seam.npcItemSlot == a.slot(BEER), "H6/H15: Beer on Doric reaches useItemOnNpc with slot and id");
        pass("H6/H15: encrypted Beer-on-Doric claimed and dispatched with the backpack slot and id");

        // H25: the module hides Doric from its viewers; the router refuses a click on an NPC the client was not shown
        seam.hidden = doric; tick(2);
        talks = seam.talks;
        int refused = a.count("That NPC is not visible or in range");
        a.npc(doric, 1); tick(3);
        check(seam.talks == talks && a.count("That NPC is not visible or in range") == refused + 1,
                "H25: with visible() false the NPC leaves the viewer's published list and a Talk-to on it is refused");
        seam.hidden = null; tick(2);
        a.npc(doric, 1);
        for (int i = 0; i < 15 && seam.talks == talks; i++) tick(1);
        check(seam.talks == talks + 1, "visible again: the same Talk-to reaches the module");
        pass("H25: visible() false unpublishes Doric (a Talk-to is refused as not visible); visible again, the Talk-to reaches the module");
        a.healthy("npcs");
    }

    // ================================================================= H16, H12, H2

    private static void items(Seam seam, Client a) {
        int uses = seam.inventoryUses;
        a.itemOption(a.slot(BEER), 1); tick(1);
        check(seam.inventoryUses == uses + 1 && "Drink".equals(seam.inventoryOption) && seam.inventorySlot == a.slot(BEER) && a.amount(BEER) == 1,
                "H16: the Beer's Drink option reaches the module's useInventory (the beer is not drunk)");
        pass("H16: encrypted backpack option 1 (Drink) on Beer reaches the module with its slot and option name");
        int pairs = seam.pairs;
        a.itemOnItem(BEER, BONES); tick(1);
        check(seam.pairs == pairs + 1, "H12: Beer on Bones reaches the module's combine");
        pass("H12: encrypted item-on-item Beer->Bones reaches the module's combine");
        check(seam.moves > 0, "H2: the walks so far reached afterMovement (" + seam.moves + ")");
        pass("H2: every tile change reached afterMovement (" + seam.moves + " calls)");
    }

    // ================================================================= H11, H42, H1

    private static void buttons(Seam seam, Client a) {
        int buttons = seam.buttons.size();
        a.button(TEST_IFACE, 7, 1, -1, -1); tick(1);
        check(seam.buttons.size() == buttons + 1 && seam.buttons.get(buttons) == 7, "H11: a button of the module's interface reaches handleButton");
        Native950QuestScene.begin(a.player, 30);
        int refusals = a.count(SCENE_REFUSAL);
        a.button(TEST_IFACE, 8, 1, -1, -1); tick(1);
        check(seam.buttons.size() == buttons + 2 && seam.buttons.get(buttons + 1) == 8 && a.count(SCENE_REFUSAL) == refusals,
                "H42: during a quest scene the module's own button still reaches handleButton");
        a.button(1465, 34, 1, -1, -1); tick(1);
        check(a.count(SCENE_REFUSAL) == refusals + 1, "during the same scene the home-teleport button is refused");
        Native950QuestScene.end(a.player);
        pass("H11/H42: IF_BUTTON on the module's interface reaches handleButton, also during a quest scene where the home-teleport button is refused");

        seam.promptPending = true;
        a.text("seam join name"); tick(1);
        check(seam.texts.equals(Collections.singletonList("seam join name")) && !seam.promptPending, "H1: typed text answers the module's pending prompt");
        pass("H1: encrypted string input (opcode 17) answers the module's pending prompt: " + seam.texts);
        a.healthy("buttons");
    }

    // ================================================================= H31

    private static void teleport(Seam seam, Client a) {
        Native950Lodestones.Destination lumbridge = null;
        for (Native950Lodestones.Destination d : Native950Lodestones.destinations()) if ("Lumbridge".equals(d.name)) lumbridge = d;
        check(lumbridge != null, "the Lumbridge lodestone destination");
        seam.teleportRefusal = TELEPORT_REFUSAL;
        a.button(1465, 34, 1, -1, -1); tick(1);
        a.button(1092, lumbridge.component, 1, -1, -1); tick(1);
        check(a.said(TELEPORT_REFUSAL) && !(a.player.getActionManager().getAction() instanceof HomeTeleport),
                "H31: the lodestone gate answers the module's teleport refusal and starts no HomeTeleport");
        seam.teleportRefusal = null;
        a.button(1465, 34, 1, -1, -1); tick(1);
        a.button(1092, lumbridge.component, 1, -1, -1); tick(1);
        check(a.player.getActionManager().getAction() instanceof HomeTeleport, "control: with no refusal the same lodestone click starts HomeTeleport");
        a.player.getActionManager().forceStop(); tick(2);
        pass("H31: encrypted 1465:34 then 1092:" + lumbridge.component + " (Lumbridge) is refused with the module's text; without it HomeTeleport starts");
        a.healthy("teleport");
    }

    // ================================================================= H33, H41/H19

    private static NPC attack(Native950World world, Seam seam, Client a) {
        Native950MeleeCombat combat = world.nativeCombat();
        combat.rollsForTest(HARMLESS);
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(GOBLIN);
        check(profile != null, "the goblin's combat profile");
        WorldTile home = null, start = null;
        for (int dy = 0; dy <= 12 && home == null; dy++) for (int dx = -12; dx <= 12 && home == null; dx++) {
            WorldTile h = new WorldTile(3226 + dx, 3232 - dy, 0);
            if (!Native950MeleeReach.clearFootprint(h, profile.size)) continue;
            boolean clear = true;
            for (int s = 1; s <= 6; s++) {
                WorldTile t = new WorldTile(h.getX() + profile.size - 1 + s, h.getY(), 0);
                clear &= World.isFloorFree(0, t.getX(), t.getY(), 1) && !t.matches(startB) && Math.max(Math.abs(t.getX() - STATUE_TILE.getX()), Math.abs(t.getY() - STATUE_TILE.getY())) > 2;
            }
            if (clear) { home = h; start = new WorldTile(h.getX() + profile.size - 1 + 6, h.getY(), 0); }
        }
        check(home != null, "a goblin home with a clear six-tile line east of it");
        NPC goblin = NPC.createNative950Diagnostic(GOBLIN, home);
        world.addAuthoredNpc(goblin, profile, 0);
        check(combat.supports(goblin), "the world combat owner admits the goblin");
        a.move(start);
        check(a.player.matches(start), "the player stands six tiles east of the goblin at " + start);

        // H33
        seam.refuseAttackOn = goblin;
        a.npc(goblin, 2); tick(3);
        check(a.said(ATTACK_REFUSAL) && combat.engagedTarget(a.player) == null && a.player.matches(start), "H33: the encrypted Attack is refused with the module's text; no engagement, no walk");
        seam.refuseAttackOn = null;
        pass("H33: an encrypted Attack on the goblin is refused with the module's attackRefusal text");

        // H41/H19: a walk-refusing test status
        final Player held = a.player;
        Native950BossStatus.walkRefusalForTests(p -> p == held ? "seam bind" : null);
        a.npc(goblin, 2);
        for (int i = 0; i < 6; i++) tick(1);
        check(a.player.matches(start) && combat.engagedTarget(a.player) == goblin,
                "H41: the Attack engaged the goblin but the walk-refusing status holds the approach for six ticks (at " + a.player.getX() + "," + a.player.getY() + ")");
        long rejected = a.session.snapshot().rejectedWalks;
        a.walk(start.getX() - 2, start.getY()); tick(2);
        check(a.player.matches(start) && a.session.snapshot().rejectedWalks == rejected + 1, "H19: an encrypted walk under the status is rejected and counted");
        Native950BossStatus.walkRefusalForTests(null);
        a.npc(goblin, 2);
        for (int i = 0; i < 12 && !touching(a.player, goblin); i++) tick(1);
        check(!a.player.matches(start) && combat.engagedTarget(a.player) == goblin && touching(a.player, goblin),
                "without the status the same Attack walks the player to the goblin (" + a.player.getX() + "," + a.player.getY() + ")");
        pass("H41/H19: a walk-refusing test status held an encrypted Attack approach for six ticks and rejected an encrypted walk; cleared, the Attack walked to the goblin");
        combat.stop(a.player); tick(1);
        a.healthy("attack");
        return goblin;
    }

    // ================================================================= H27-H30 on both lethal paths

    private static void deaths(Native950World world, Seam seam, Client a, NPC goblin) {
        Player p = a.player;
        Native950MeleeCombat combat = world.nativeCombat();
        p.getCombatDefinitions().setAutoRetaliate(false);
        WorldTile home = goblin.getRespawnTile();
        for (int i = 0; i < 20 && !goblin.matches(home); i++) tick(1);
        check(goblin.matches(home), "the goblin is back at its home " + home);
        WorldTile fall = null;
        for (WorldTile t : Native950MeleeReach.contactTiles(home, goblin.getSize())) if (fall == null && World.isFloorFree(0, t.getX(), t.getY(), 1)) fall = t;
        check(fall != null, "a free contact tile beside the goblin's home");
        WorldTile respawn1 = nearestFree(new WorldTile(3225, 3214, 0)), respawn2 = nearestFree(new WorldTile(3232, 3225, 0));
        WorldTile grave1 = nearestFree(new WorldTile(3227, 3225, 0)), grave2 = nearestFree(new WorldTile(3224, 3226, 0));
        check(!respawn1.matches(Native950Death.RESPAWN) && !respawn2.matches(Native950Death.RESPAWN) && !grave1.matches(fall) && !grave2.matches(fall)
                && !respawn1.matches(fall) && !respawn2.matches(fall), "module tiles differ from the hub and the fall tile " + fall);
        check(!Native950DeathLedger.warned(p), "the character has not had the first-death introduction");

        // melee path, safe death (not warned yet: without the module this would be the first death with Death's office)
        seam.safeDeath = SAFE_DEATH; seam.respawnTile = respawn1; seam.graveTile = grave1;
        meleeDeath(a, combat, goblin, fall, seam, respawn1, "melee safe");
        check(a.said(SAFE_DEATH) && !Native950Gravestones.active(p) && Native950DeathLedger.rows(p).isEmpty() && Native950DeathsOffice.officeOf(p) == null,
                "H29: the module's safe death is the outcome on the wire; no gravestone, nothing escrowed, and no first-death office (owesFirstDeathWarning)");
        pass("H29/H28/H27 melee path: the module's safe death kept everything (no first-death office), the character stood up at the module's respawn tile " + respawn1);

        // melee path, unsafe death with a grave: an established character (past the wiki's new-character free deaths) who has heard Death
        Native950DeathLedger.acknowledge(p);
        long establishedNow = Utils.currentTimeMillis();
        p.setCreationDate(establishedNow - 200L * 60 * 60 * 1000);
        seam.safeDeath = null; seam.respawnTile = respawn2; seam.graveTile = grave1;
        check(Native950DeathLedger.warned(p), "the fixture has acknowledged Death before an unsafe death");
        check(Native950DeathPolicy.safeDeathReason(p, establishedNow) == null,
                "the fixture is outside the 72-hour free-death window before the unsafe death (created=" + p.getCreationDate() + ", now=" + establishedNow + ")");
        carry(a);
        meleeDeath(a, combat, goblin, fall, seam, respawn2, "melee unsafe");
        NPC marker = Native950Gravestones.marker(p);
        check(marker != null && marker.matches(grave1) && !Native950DeathLedger.rows(p).isEmpty(), "H30: the gravestone stands at the module's grave tile " + grave1 + " (fell at " + fall + ")");
        leaveOffice(a);
        pass("H30/H28/H27 melee path: an unsafe death escrowed " + Native950DeathLedger.rows(p).size() + " stacks, the gravestone stands at the module's grave tile " + grave1
                + ", the character stood up at the module's respawn tile " + respawn2);

        // applyHit -> Player.sendDeath path, safe then unsafe
        combat.rollsForTest(HARMLESS);
        seam.safeDeath = SAFE_DEATH; seam.respawnTile = respawn1; seam.graveTile = grave2;
        int rows = Native950DeathLedger.rows(p).size();
        a.clearSaid();
        hitDeath(a, seam, respawn1, "sendDeath safe");
        check(a.said(SAFE_DEATH) && Native950DeathLedger.rows(p).size() == rows && Native950DeathsOffice.officeOf(p) == null, "H29: the module's safe death on the applyHit path");
        pass("H29/H28/H27 sendDeath path: the module's safe death kept everything, the character stood up at " + respawn1);

        seam.safeDeath = null; seam.respawnTile = respawn2; seam.graveTile = grave2;
        carry(a);
        hitDeath(a, seam, respawn2, "sendDeath unsafe");
        marker = Native950Gravestones.marker(p);
        check(marker != null && marker.matches(grave2), "H30: the applyHit death's gravestone stands at the module's grave tile " + grave2);
        leaveOffice(a);
        pass("H30/H28/H27 sendDeath path: an unsafe death's gravestone stands at the module's grave tile " + grave2 + ", the character stood up at " + respawn2);
        seam.safeDeath = null; seam.respawnTile = null; seam.graveTile = null;
        combat.rollsForTest(null);
        p.setHitpoints(p.getMaxHitpoints());
        a.healthy("deaths");
    }

    private static void meleeDeath(Client a, Native950MeleeCombat combat, NPC goblin, WorldTile fall, Seam seam, WorldTile respawn, String what) {
        Player p = a.player;
        int deaths = seam.deaths;
        a.move(fall);
        tick(2);
        String provoked = combat.provoke(p, goblin);
        for (int i = 0; i < 10 && provoked != null; i++) { tick(1); provoked = combat.provoke(p, goblin); }
        check(provoked == null, what + ": the goblin is provoked (" + provoked + ")");
        if ("melee unsafe".equals(what))
            check(Native950DeathPolicy.safeDeathReason(p, Utils.currentTimeMillis()) == null,
                    "the established fixture stayed outside the free-death window through combat approach (created=" + p.getCreationDate() + ")");
        combat.rollsForTest(LETHAL);
        p.setHitpoints(1);
        for (int i = 0; i < 20 && !p.isDead(); i++) { tick(1); if (!p.isDead()) p.setHitpoints(1); }
        check(p.isDead() && seam.deaths == deaths + 1, what + ": the goblin's lethal swing killed the character; onPlayerDeath ran once");
        combat.rollsForTest(HARMLESS);
        WorldTile stood = null;
        for (int i = 0; i < 20 && stood == null; i++) { tick(1); if (!p.isDead() && !p.isLocked()) stood = new WorldTile(p); }
        check(stood != null && stood.matches(respawn), what + ": H28 (melee recovery): the character stood up at the module's respawn tile " + respawn + ", got " + stood);
        tick(3);
        check(seam.deaths == deaths + 1, what + ": onPlayerDeath once per death");
    }

    private static void hitDeath(Client a, Seam seam, WorldTile respawn, String what) {
        Player p = a.player;
        int deaths = seam.deaths;
        a.move(nearestFree(new WorldTile(3226, 3216, 0)));
        p.applyHit(new Hit(p, p.getHitpoints(), Hit.HitLook.REGULAR_DAMAGE));
        for (int i = 0; i < 10 && seam.deaths == deaths; i++) tick(1);
        check(seam.deaths == deaths + 1, what + ": applyHit -> Player.sendDeath -> Native950Death.commit ran onPlayerDeath once");
        WorldTile stood = null;
        for (int i = 0; i < 12 && stood == null; i++) { tick(1); if (!p.isDead() && !p.isLocked() && p.matches(respawn)) stood = new WorldTile(p); }
        check(stood != null, what + ": H28 (Native950Death.respawnTile): the character stood up at the module's respawn tile " + respawn + ", now " + new WorldTile(p));
        tick(3);
        check(seam.deaths == deaths + 1, what + ": onPlayerDeath once per death");
    }

    private static void carry(Client a) {
        a.clearInventory();
        for (int id : CARRIED) a.give(id, 1);
        a.give(BEER, 1);
        tick(1);
    }

    private static void leaveOffice(Client a) {
        Native950Instances.Instance office = null;
        for (int i = 0; i < 8 && office == null; i++) { tick(1); office = Native950DeathsOffice.officeOf(a.player); }
        check(office != null, "an escrowed death opens Death's office");
        Native950DeathsOffice.leaveIfInside(a.player);
        for (int i = 0; i < 30 && !office.released(); i++) tick(1);
        check(office.released() && Native950DeathsOffice.officeOf(a.player) == null, "the office is left and released");
        tick(2);
    }

    // ================================================================= H21, H22, H24 (+ adopt)

    private static int[] population(Native950World world, Seam seam) {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
        world.setDataSpawnsEnabled(true);
        check(world.isDataSpawnsEnabled() && Native950Cities.enabled(), "the live spawn flags are on (npcSpawns, cities and the curated overlays)");
        Native950World.SpawnCounters before = world.spawnCounters();
        int adopted = seam.adopted.size();
        int legacySuppressRows = 0;
        for (NPCSpawnsDataParser.Native950Spawn row : NPCSpawnsDataParser.native947Spawns(POPULATION_REGION))
            if (row.npcId == SCORPION && row.x == CITY_SUPPRESS.getX() && row.y == CITY_SUPPRESS.getY() && row.plane == 0
                    || row.npcId == MOSS_GIANT && row.x == LEGACY_SUPPRESS.getX() && row.y == LEGACY_SUPPRESS.getY() && row.plane == 0)
                legacySuppressRows++;
        check(legacySuppressRows == 2, "the two SUPPRESS placements each have one legacy spawn row: " + legacySuppressRows);
        World.getRegion(POPULATION_REGION, true);
        tick(1);
        check(seam.regions.contains(POPULATION_REGION), "H21: the region load ran the module's populateRegion(" + POPULATION_REGION + ")");
        tick(1);
        Native950World.SpawnCounters after = world.spawnCounters();
        int takeovers = count(after.refusedByVerdict.get("bossTakeover")) - count(before.refusedByVerdict.get("bossTakeover"));
        check(takeovers == legacySuppressRows, "H22: each legacy twin of a SUPPRESS placement was refused as bossTakeover (" + takeovers + "/" + legacySuppressRows + ")");
        check(standing(SCORPION, CITY_SUPPRESS) == null && standing(MOSS_GIANT, LEGACY_SUPPRESS) == null, "the SUPPRESS rows placed no NPC (H24 Cities row, H22 legacy row)");
        NPC cityAdopt = standing(SCORPION, CITY_ADOPT), legacyAdopt = standing(MOSS_GIANT, LEGACY_ADOPT);
        check(cityAdopt != null && legacyAdopt != null, "the ADOPT rows were placed normally");
        check(seam.adopted.size() == adopted + 2 && seam.adopted.contains(cityAdopt) && seam.adopted.contains(legacyAdopt), "H22/H24 placed(): both ADOPT NPCs were handed to adopt()");
        for (String evidence : seam.adoptedEvidence)
            check(evidence.contains("inWorld=true") && evidence.contains("roster=true"), "adopt() ran after placement: " + evidence);
        check(Native950Cities.placed().contains(cityAdopt) && world.isAuthoredNpc(cityAdopt) && !world.isAuthoredNpc(legacyAdopt),
                "the Cities NPC is an authored table placement, the legacy NPC a data spawn");
        int otherScorpions = 0, cityScorpionRows = 0;
        for (Native950Cities.Spawn row : Native950Cities.rows(POPULATION_REGION)) if (row.npcId == SCORPION) cityScorpionRows++;
        for (NPC n : Native950Cities.placed()) if (n.getId() == SCORPION && n.getRespawnTile().getRegionId() == POPULATION_REGION) otherScorpions++;
        check(otherScorpions == cityScorpionRows - 1, "every other Poison Scorpion row of the table was placed (" + otherScorpions + " of " + cityScorpionRows + ")");
        check(seam.populated != null && World.getNPCs().get(seam.populated.getIndex()) == seam.populated && "bossModules".equals(world.authoredSource(seam.populated)),
                "H21: the module's own NPC stands at " + seam.populateTile + ", placed by the bossModules populator");
        int[] counts = regionCounts(world, POPULATION_REGION);
        pass("H21/H22/H24 with live spawn flags: region " + POPULATION_REGION + " populated (cities " + counts[0] + ", legacy " + counts[1] + ", module " + counts[2] + ", other " + counts[3]
                + "); the SUPPRESS Cities row " + SCORPION + "@" + CITY_SUPPRESS + " and both matching legacy rows (including the city duplicate) placed nothing; the ADOPT rows were adopted after placement: " + seam.adoptedEvidence);
        return new int[]{POPULATION_REGION, counts[0], counts[1], counts[2], counts[3], seamPlacements};
    }

    private static int count(Integer value) { return value == null ? 0 : value.intValue(); }

    static NPC standing(int id, WorldTile home) {
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getRespawnTile() != null && n.getRespawnTile().matches(home)) return n;
        return null;
    }

    /** {cities, legacy data spawns, boss-module placements, other authored} whose home tile is in {@code region}. */
    static int[] regionCounts(Native950World world, int region) {
        int[] out = new int[4];
        for (NPC n : new ArrayList<NPC>(world.nativeNpcs())) {
            if (n == null || n.hasFinished()) continue;
            WorldTile home = n.getRespawnTile() != null ? n.getRespawnTile() : n;
            if (home.getRegionId() != region) continue;
            String source = world.authoredSource(n);
            if ("cityPopulations".equals(source)) out[0]++;
            else if ("bossModules".equals(source)) out[2]++;
            else if (!world.isAuthoredNpc(n)) out[1]++;
            else out[3]++;
        }
        return out;
    }

    // ================================================================= H40, H20, H39

    private static void logout(Native950World world, Seam seam, Client a, Client b) {
        Utils.advanceClockForTests(15000); tick(2);
        Native950Instances.Template template = new Native950Instances.Template("boss-seam-room", new WorldTile(3207, 3216, 0),
                new Native950Instances.Copy(400, 401, 3, 3, 0, 2, 2, 0, 0));
        Native950Instances.Instance instance = Native950Instances.enter(a.player, template);
        tick(1);
        check(a.player.getRegionId() == instance.regionId() && Native950Instances.inside(a.player), "A stands inside a native instance before logging out");

        // H40: refused
        seam.logoutRefusal = LOGOUT_REFUSAL;
        int requests = seam.logoutRequests;
        exitLogout(a); tick(1);
        check(seam.logoutRequests == requests + 1 && a.said(LOGOUT_REFUSAL) && a.player.isActive() && a.count(ServerPacket.LOGOUT_FULL) == 0,
                "H40: the Exit UI logout button asks logoutRequest once; its text is shown, no logout is sent, the character stays active");
        // The refusal leaves the already-open confirmation owned by ExitUi. Confirm it again;
        // sending the root entry a second time would correctly toggle the menu closed.
        seam.logoutRefusal = null;
        a.button(1433, 86, 1, -1, -1); tick(1);
        check(seam.logoutRequests == requests + 2 && a.count(ServerPacket.LOGOUT_FULL) == 1 && !a.player.isActive(), "H40: allowed, the logout packet is sent");
        pass("H40: the encrypted Exit UI logout (1477:100, 1433:72, 1433:86) is refused with the module's text, then allowed: LOGOUT_FULL on the wire");

        // the client disconnects; the next tick closes the session (H20 before the instance evacuation)
        int cleared = seam.cleared;
        a.channel.close(); a.released = true;
        tick(1);
        String logout = last(seam.log, "logout seama");
        check(logout != null && logout.contains("instance=true") && logout.contains("inside=true"),
                "H20: onLogout saw the character still inside its instance (before Native950Instances.onLogout): " + logout);
        check(instance.released() && Native950Instances.of(a.player) == null, "then Native950Instances.onLogout released the instance");
        check(seam.cleared == cleared, "H39: with B still online the world is not cleared");
        b.healthy("after A logged out");
        pass("H20: the disconnected session's close ran onLogout while the character was still inside its instance, then the instance was released; B stays online and nothing is cleared");

        // the LAST session's release tears the world down
        world.releaseForTest(b.session); b.released = true;
        check(seam.cleared == cleared + 1 && Native950BossHooks.failures().containsKey("Thrower#" + THROWER_KEY + ".worldCleared"),
                "H39: releaseForTest of the last session called worldCleared on every module (the thrower's isolated, the seam's ran)");
        check(world.nativeNpcs().isEmpty() && World.getPlayers().isEmpty(), "the world tear-down removed every native NPC and player");
        pass("H39: releaseForTest of the last session ran clearNativeNpcs -> worldCleared on both modules (thrower isolated); every NPC removed");
    }

    private static void exitLogout(Client a) {
        a.button(1477, 100, 1, 1, -1); tick(1);
        a.button(1433, 72, 1, -1, -1); tick(1);
        a.button(1433, 86, 1, -1, -1);
    }

    private static void relog(Native950World world, Seam seam, Native950Content content, Native950SaveStore store, NPC banker) throws Exception {
        Native950Save saved = store.load("seama");
        check(saved != null, "A's profile was checkpointed at logout");
        WorldTile restored = new WorldTile(saved.x(), saved.y(), saved.plane());
        check(Native950Instances.byRegion(restored.getRegionId()) == null && restored.getRegionId() != 0, "the saved tile is outside every instance: " + restored);
        NPC freshBanker = NPC.createNative950Diagnostic(BANKER, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(freshBanker, null, 0);
        int logins = count(seam.log, "login seama");
        Client again = new Client(world, "seama", 1, new int[]{25, 9, 13, 7}, startA, content, store, freshBanker);
        check(count(seam.log, "login seama") == logins + 1 && last(seam.log, "login seama").equals("login seama @" + restored.getX() + "," + restored.getY() + "," + restored.getPlane()),
                "H18: the relog's onLogin sees the restored tile " + restored + ": " + last(seam.log, "login seama"));
        tick(2);
        again.healthy("relog");
        int cleared = seam.cleared;
        world.releaseForTest(again.session); again.released = true;
        check(seam.cleared == cleared + 1, "the relogged last session's release clears the world again");
        pass("H18 relog: the saved profile restored A outside the instance and onLogin saw that tile; its release cleared the world again");
        pass("login/logout order: " + seam.log);
    }

    private static int count(List<String> log, String prefix) { int n = 0; for (String line : log) if (line.startsWith(prefix)) n++; return n; }
    private static String last(List<String> log, String prefix) { String found = null; for (String line : log) if (line.startsWith(prefix)) found = line; return found; }

    // ================================================================= R2/R6: the thrower, H37

    private static void isolation(Seam seam) {
        Map<String, Integer> failures = Native950BossHooks.failures();
        long total = 0;
        for (Map.Entry<String, Integer> entry : failures.entrySet()) {
            check(entry.getKey().startsWith("Thrower#" + THROWER_KEY + "."), "every isolated failure is the thrower's: " + entry.getKey());
            total += entry.getValue();
        }
        check(total == Native950BossHooks.failureCount(), "failureCount() counts every isolated call (" + total + ")");
        List<String> missing = new ArrayList<String>();
        for (String hook : THROWER_HOOKS) if (!failures.containsKey("Thrower#" + THROWER_KEY + "." + hook)) missing.add(hook);
        check(missing.isEmpty(), "the thrower was isolated at every hook it overrides; missing " + missing + " in " + failures.keySet());
        try {
            Native950BossRegistry.verifyModules();
            check(false, "H37: verifyModules must refuse a registered module whose standing() throws");
        } catch (IllegalStateException expected) {
            check(expected.getMessage().contains(THROWER_KEY + ".standing() threw"), "H37: verifyModules names the thrower: " + expected.getMessage());
        }
        pass("R2/R6: the thrower was isolated and counted at " + failures.size() + " hooks (" + total + " calls) - " + failures.keySet()
                + " - while both sessions stayed healthy and the seam module behind it answered every one; H37 verifyModules names it");
    }

    // ================================================================= R6: the class-initialisation failures, in a child JVM

    private static void faultedChild(String cache, int[] population) throws Exception {
        List<String> command = new ArrayList<String>();
        command.add(Paths.get(System.getProperty("java.home"), "bin", "java").toString());
        command.add("-Xmx2g");
        for (String property : new String[]{"valthyron.native.verifyCache", "valthyron952.data"})
            if (System.getProperty(property) != null) command.add("-D" + property + "=" + System.getProperty(property));
        command.add("-cp"); command.add(System.getProperty("java.class.path"));
        command.add(FaultLauncher.class.getName());
        command.add(cache);
        for (int value : population) command.add(String.valueOf(value));
        Path snapshot=Files.createTempFile("950-boss-placement-parent-",".txt");
        Files.write(snapshot,placementSnapshot,java.nio.charset.StandardCharsets.UTF_8);
        command.add(snapshot.toString());
        Process child = new ProcessBuilder(command).redirectErrorStream(true).start();
        List<String> lines = new ArrayList<String>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(child.getInputStream(), CP1252))) {
            for (String line; (line = reader.readLine()) != null; ) { lines.add(line); System.out.println("  [faulted] " + line); }
        }
        check(child.waitFor(600, TimeUnit.SECONDS), "the faulted child JVM finished");
        Files.deleteIfExists(snapshot);
        check(child.exitValue() == 0, "the faulted child JVM passed (exit " + child.exitValue() + ")");
        boolean passed = false, standingInit = false, presentationInit = false;
        for (String line : lines) {
            if (line.startsWith("PASS faulted:")) passed = true;
            if (line.contains("failed and was isolated: java.lang.ExceptionInInitializerError")) {
                if (line.contains("Native950BossHooks.suppressesStanding") || line.contains("Native950BossHooks.placed")) standingInit = true;
                if (line.contains("Native950BossHooks.extraNpcMasks") || line.contains("Native950BossHooks.extraPlayerMasks")
                        || line.contains("Native950BossHooks.allowsGraphic") || line.contains("Native950BossHooks.allowsTransform")) presentationInit = true;
            }
        }
        check(passed && standingInit && presentationInit, "the child reported PASS and the first touch of each class failed with ExceptionInInitializerError, isolated");
        pass("R6 (child JVM): Native950BossStanding and Native950BossPresentation made to throw at class initialisation - the ExceptionInInitializerError and every later"
                + " NoClassDefFoundError isolated at the hooks, the session open, region " + population[0] + " population and the Slayer index complete");
    }

    /** Child JVM entry: loads the whole engine through {@link FaultingLoader} and runs {@code faulted}. */
    public static final class FaultLauncher {
        public static void main(String[] args) throws Throwable {
            List<URL> urls = new ArrayList<URL>();
            for (String entry : System.getProperty("java.class.path").split(File.pathSeparator))
                if (!entry.isEmpty()) urls.add(new File(entry).toURI().toURL());
            FaultingLoader loader = new FaultingLoader(urls.toArray(new URL[0]));
            Thread.currentThread().setContextClassLoader(loader);
            Class<?> type = Class.forName("com.rs.game.player.client.Native950BossSeamAcceptance", true, loader);
            if (type.getClassLoader() != loader) throw new IllegalStateException("the acceptance was not defined by the faulting loader");
            java.lang.reflect.Method faulted = type.getDeclaredMethod("faulted", String[].class);
            faulted.setAccessible(true);
            try { faulted.invoke(null, (Object) args); }
            catch (java.lang.reflect.InvocationTargetException failure) { throw failure.getCause(); }
        }
    }

    /**
     * Defines every class of the class path itself (the parent is the extension loader), and defines
     * {@code Native950BossStanding} and {@code Native950BossPresentation} from their real class bytes with a
     * {@code <clinit>} that throws (the original initialiser is kept, renamed, never called).
     */
    static final class FaultingLoader extends URLClassLoader {
        static final Set<String> TARGETS = new LinkedHashSet<String>(Arrays.asList(
                "com.rs.game.player.client.Native950BossStanding", "com.rs.game.player.client.Native950BossPresentation"));
        FaultingLoader(URL[] urls) { super(urls, ClassLoader.getSystemClassLoader().getParent()); }
        @Override protected Class<?> findClass(String name) throws ClassNotFoundException {
            if (!TARGETS.contains(name)) return super.findClass(name);
            try (InputStream in = getResourceAsStream(name.replace('.', '/') + ".class")) {
                if (in == null) throw new ClassNotFoundException(name);
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) > 0; ) bytes.write(buffer, 0, n);
                byte[] faulted = throwingClinit(bytes.toByteArray(), name.substring(name.lastIndexOf('.') + 1) + " made to throw at class initialisation (C0 seam acceptance)");
                return defineClass(name, faulted, 0, faulted.length);
            } catch (IOException unreadable) { throw new ClassNotFoundException(name, unreadable); }
        }
    }

    /**
     * Rewrites a class file so its static initialiser throws {@code IllegalStateException(message)}: appends the constant
     * pool entries it needs, renames an existing {@code <clinit>} to a plain static method and adds a new
     * {@code <clinit>} = {@code new ISE; dup; ldc message; invokespecial <init>; athrow} (no branches, so no stack map).
     */
    static byte[] throwingClinit(byte[] original, String message) throws IOException {
        DataInputStream in = new DataInputStream(new java.io.ByteArrayInputStream(original));
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(result);
        out.writeInt(in.readInt()); out.writeShort(in.readUnsignedShort()); out.writeShort(in.readUnsignedShort());
        int count = in.readUnsignedShort();
        ByteArrayOutputStream poolBytes = new ByteArrayOutputStream();
        DataOutputStream pool = new DataOutputStream(poolBytes);
        Map<Integer, String> utf8 = new HashMap<Integer, String>();
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte(); pool.writeByte(tag);
            switch (tag) {
                case 1: { String s = in.readUTF(); utf8.put(i, s); pool.writeUTF(s); break; }
                case 3: case 4: pool.writeInt(in.readInt()); break;
                case 5: case 6: pool.writeLong(in.readLong()); i++; break;
                case 7: case 8: case 16: case 19: case 20: pool.writeShort(in.readUnsignedShort()); break;
                case 9: case 10: case 11: case 12: case 17: case 18: pool.writeShort(in.readUnsignedShort()); pool.writeShort(in.readUnsignedShort()); break;
                case 15: pool.writeByte(in.readUnsignedByte()); pool.writeShort(in.readUnsignedShort()); break;
                default: throw new IOException("unknown constant pool tag " + tag);
            }
        }
        int next = count;
        int ise = next++, iseClass = next++, init = next++, initDesc = next++, nat = next++, ctor = next++, msg = next++, msgString = next++,
                code = next++, clinit = next++, voidDesc = next++, renamed = next++;
        pool.writeByte(1); pool.writeUTF("java/lang/IllegalStateException");
        pool.writeByte(7); pool.writeShort(ise);
        pool.writeByte(1); pool.writeUTF("<init>");
        pool.writeByte(1); pool.writeUTF("(Ljava/lang/String;)V");
        pool.writeByte(12); pool.writeShort(init); pool.writeShort(initDesc);
        pool.writeByte(10); pool.writeShort(iseClass); pool.writeShort(nat);
        pool.writeByte(1); pool.writeUTF(message);
        pool.writeByte(8); pool.writeShort(msg);
        pool.writeByte(1); pool.writeUTF("Code");
        pool.writeByte(1); pool.writeUTF("<clinit>");
        pool.writeByte(1); pool.writeUTF("()V");
        pool.writeByte(1); pool.writeUTF("clinit$c0SeamOriginal");
        out.writeShort(next); out.write(poolBytes.toByteArray());
        out.writeShort(in.readUnsignedShort()); out.writeShort(in.readUnsignedShort()); out.writeShort(in.readUnsignedShort());
        int interfaces = in.readUnsignedShort(); out.writeShort(interfaces);
        for (int i = 0; i < interfaces; i++) out.writeShort(in.readUnsignedShort());
        int fields = in.readUnsignedShort(); out.writeShort(fields);
        for (int i = 0; i < fields; i++) copyMember(in, out, utf8, -1);
        int methods = in.readUnsignedShort(); out.writeShort(methods + 1);
        for (int i = 0; i < methods; i++) copyMember(in, out, utf8, renamed);
        out.writeShort(0x0008); out.writeShort(clinit); out.writeShort(voidDesc); out.writeShort(1);
        byte[] body = {(byte) 0xbb, (byte) (iseClass >>> 8), (byte) iseClass, 0x59, 0x13, (byte) (msgString >>> 8), (byte) msgString,
                (byte) 0xb7, (byte) (ctor >>> 8), (byte) ctor, (byte) 0xbf};
        out.writeShort(code); out.writeInt(2 + 2 + 4 + body.length + 2 + 2);
        out.writeShort(3); out.writeShort(0); out.writeInt(body.length); out.write(body); out.writeShort(0); out.writeShort(0);
        int attributes = in.readUnsignedShort(); out.writeShort(attributes);
        for (int i = 0; i < attributes; i++) copyAttribute(in, out);
        if (in.read() != -1) throw new IOException("trailing bytes after the class attributes");
        return result.toByteArray();
    }
    private static void copyMember(DataInputStream in, DataOutputStream out, Map<Integer, String> utf8, int renameClinitTo) throws IOException {
        out.writeShort(in.readUnsignedShort());
        int name = in.readUnsignedShort();
        out.writeShort(renameClinitTo > 0 && "<clinit>".equals(utf8.get(name)) ? renameClinitTo : name);
        out.writeShort(in.readUnsignedShort());
        int attributes = in.readUnsignedShort(); out.writeShort(attributes);
        for (int i = 0; i < attributes; i++) copyAttribute(in, out);
    }
    private static void copyAttribute(DataInputStream in, DataOutputStream out) throws IOException {
        out.writeShort(in.readUnsignedShort());
        int length = in.readInt(); out.writeInt(length);
        byte[] bytes = new byte[length]; in.readFully(bytes); out.write(bytes);
    }

    /** The child JVM's body (defined by {@link FaultingLoader}): args = cache, region, parent's cities, legacy, module, other, placements. */
    static void faulted(String[] args) {
        final StringBuilder errors = new StringBuilder();
        final PrintStream originalErr = System.err;
        System.setErr(new PrintStream(new OutputStream() {
            @Override public void write(int b) { originalErr.write(b); synchronized (errors) { errors.append((char) (b & 255)); } }
        }, true));
        try {
            String loaderName = Native950BossSeamAcceptance.class.getClassLoader().getClass().getName();
            check(loaderName.endsWith("$FaultingLoader"), "the engine runs in the faulting loader (" + loaderName + ")");
            for (String property : OVERLAYS) System.setProperty(property, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.clearProperty(Native950SpawnScope.PROPERTY);
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            final Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            final Path profiles = Files.createTempDirectory("950-boss-seam-faulted-");
            world.execute(() -> { faultedRun(world, new Native950SaveStore(profiles), args, errors); return null; }).get(600, TimeUnit.SECONDS);
            System.out.println("PASS faulted: " + checks + " checks - with Native950BossStanding and Native950BossPresentation throwing at class initialisation the"
                    + " session stayed open, region " + args[1] + " and the Slayer placement index were populated completely, every failure isolated");
            System.out.flush();
            System.exit(0);
        } catch (Throwable failure) {
            System.out.println("FAIL faulted after " + checks + " checks: " + failure);
            failure.printStackTrace(System.out);
            System.out.flush();
            System.exit(1);
        }
    }

    private static void faultedRun(Native950World world, Native950SaveStore store, String[] args, StringBuilder errors) throws Exception {
        int region = Integer.parseInt(args[1]);
        int[] parent = {Integer.parseInt(args[2]), Integer.parseInt(args[3]), Integer.parseInt(args[4]), Integer.parseInt(args[5])};
        int parentPlacements = Integer.parseInt(args[6]);
        NPCSpawnsDataParser.init();
        Native950Bindings table = Native950Bindings.tryLoad();
        check(table != null, "the actual 950 UI bindings load");
        Native950Content content = Native950InstanceAcceptance.content(table);
        NPC banker = NPC.createNative950Diagnostic(BANKER, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(banker, null, 0);
        Client f = new Client(world, "seamfault", 1, new int[]{27, 11, 15, 9}, new WorldTile(3222, 3218, 0), content, store, banker);
        tick(4);
        f.healthy("the first frames with Presentation failing");
        Map<String, Integer> failures = Native950BossHooks.failures();
        check(count(failures.get("Native950BossHooks.extraNpcMasks")) + count(failures.get("Native950BossHooks.extraPlayerMasks")) > 0,
                "the frame hooks reached the broken Native950BossPresentation and were isolated: " + failures);
        check(count(failures.get("Native950BossHooks.suppressesStanding")) > 0, "the Lumbridge population reached the broken Native950BossStanding and was isolated: " + failures);
        pass("faulted: " + Native950World.getInstance().nativeNpcs().size() + " NPCs populated around Lumbridge and published every tick while both classes fail: " + failures);

        Seam seam = new Seam();
        seam.rows.add(new Native950BossStanding.Row(SCORPION, CITY_SUPPRESS.getX(), CITY_SUPPRESS.getY(), 0, Native950BossStanding.Action.SUPPRESS, KEY, "seam: a Cities table row"));
        seam.rows.add(new Native950BossStanding.Row(SCORPION, CITY_ADOPT.getX(), CITY_ADOPT.getY(), 0, Native950BossStanding.Action.ADOPT, KEY, "seam: a Cities table row"));
        seam.rows.add(new Native950BossStanding.Row(MOSS_GIANT, LEGACY_SUPPRESS.getX(), LEGACY_SUPPRESS.getY(), 0, Native950BossStanding.Action.SUPPRESS, KEY, "seam: a legacy spawns.json row"));
        seam.rows.add(new Native950BossStanding.Row(MOSS_GIANT, LEGACY_ADOPT.getX(), LEGACY_ADOPT.getY(), 0, Native950BossStanding.Action.ADOPT, KEY, "seam: a legacy spawns.json row"));
        seam.populateRegion = region;
        Native950BossRegistry.registerTestModule(seam);
        check(Native950BossRegistry.dataProblems().containsKey(KEY + " presentation"), "registering a module records the broken presentation as a data problem: " + Native950BossRegistry.dataProblems());

        World.getRegion(region, true);
        tick(2);
        int[] counts = regionCounts(world, region);
        check(counts[0] == parent[0] + 1 && counts[1] == parent[1] + 1 && counts[2] == parent[2] && counts[3] == parent[3],
                "region " + region + " populated completely: cities " + counts[0] + " (parent " + parent[0] + " + the row SUPPRESS could not reach), legacy " + counts[1]
                        + " (parent " + parent[1] + " + the eligible non-duplicate legacy row; the city twin remains covered by wikiOverlay), module " + counts[2] + " (" + parent[2] + "), other " + counts[3] + " (" + parent[3] + ")");
        check(standing(SCORPION, CITY_SUPPRESS) != null && standing(MOSS_GIANT, LEGACY_SUPPRESS) != null && seam.adopted.isEmpty(),
                "with Standing broken the fail-safes apply: nothing suppressed (false), nothing adopted (no-op)");
        check(seam.regions.contains(region) && seam.populated != null, "the module's own populateRegion still ran");
        check(count(Native950BossHooks.failures().get("Native950BossHooks.placed")) > 0, "placed() reached the broken Standing and was isolated");
        List<Native950PlacedCreatureIndex.Placement> placements = Native950PlacedCreatureIndex.placements();
        Map<String,Integer> healthy=new HashMap<String,Integer>();Set<String> suppressed=new HashSet<String>();
        for(String row:Files.readAllLines(Paths.get(args[7]),java.nio.charset.StandardCharsets.UTF_8)) {
            String key=row.substring(2);
            if(row.startsWith("P\t"))healthy.put(key,count(healthy.get(key))+1);
            else if(row.startsWith("S\t"))suppressed.add(key);
            else throw new AssertionError("Unknown parent placement row: "+row);
        }
        int healthyCount=0;for(int amount:healthy.values())healthyCount+=amount;
        check(healthyCount==parentPlacements,"parent snapshot contains the complete healthy placement multiset");
        int restored=0;
        for(Native950PlacedCreatureIndex.Placement row:placements) {
            String key=placementKey(row.npcId,row.x,row.y,row.plane);int remaining=count(healthy.get(key));
            if(remaining>0)healthy.put(key,remaining-1);
            else {if(!suppressed.contains(key))throw new AssertionError("Faulted index added undeclared placement: "+key);restored++;}
        }
        for(Map.Entry<String,Integer> row:healthy.entrySet())if(row.getValue()!=0)
            throw new AssertionError("Faulted index lost healthy placement: "+row);
        check(restored>=2&&placements.size()==parentPlacements+restored&&placed(placements,SCORPION,CITY_SUPPRESS)&&placed(placements,MOSS_GIANT,LEGACY_SUPPRESS),
                "the full healthy placement multiset survives and only declared SUPPRESS rows return when Standing cannot answer: "+restored+" restored");
        try { Native950BossStanding.rows(); check(false, "Native950BossStanding must be unusable"); }
        catch (NoClassDefFoundError expected) { check(true, "Native950BossStanding failed its initialisation: " + expected); }
        try { Native950BossPresentation.registered(); check(false, "Native950BossPresentation must be unusable"); }
        catch (NoClassDefFoundError expected) { check(true, "Native950BossPresentation failed its initialisation: " + expected); }
        String log;
        synchronized (errors) { log = errors.toString(); }
        check(log.contains("Native950BossHooks.suppressesStanding failed and was isolated: java.lang.ExceptionInInitializerError")
                || log.contains("Native950BossHooks.placed failed and was isolated: java.lang.ExceptionInInitializerError"),
                "the first touch of Native950BossStanding failed with ExceptionInInitializerError and was isolated");
        tick(3);
        f.healthy("after the faulted population");
        world.releaseForTest(f.session); f.released = true;
        check(seam.cleared == 1, "the last session's release still reaches worldCleared");
        Native950BossRegistry.unregisterTestModule(seam);
        pass("faulted: region " + region + " cities " + counts[0] + ", legacy " + counts[1] + ", module " + counts[2] + ", other " + counts[3] + "; Slayer index " + placements.size()
                + " placements; the session stayed healthy; failures " + Native950BossHooks.failures());
    }

    // ================================================================= fixture

    static final Native950MeleeCombat.Rolls HARMLESS = new Native950MeleeCombat.Rolls() {
        public boolean accurate(long attack, long defence) { return false; }
        public int damage(int maximum) { return 0; }
    };
    static final Native950MeleeCombat.Rolls LETHAL = new Native950MeleeCombat.Rolls() {
        public boolean accurate(long attack, long defence) { return true; }
        public int damage(int maximum) { return maximum; }
        public double round() { return 0.0; }
    };

    static void tick(int n) {
        Native950World world = Native950World.getInstance();
        for (int i = 0; i < n; i++) {
            Utils.advanceClockForTests(600);
            world.tickForTest();
            ticks++;
            for (Client c : new ArrayList<Client>(CLIENTS)) if (!c.released) c.drain();
        }
    }

    static WorldObject objectAt(int id, WorldTile tile) {
        World.getRegion(tile.getRegionId(), true);
        for (int type = 0; type <= 22; type++) {
            WorldObject object = World.getObjectWithType(tile, type);
            if (object != null && object.getId() == id) return object;
        }
        return null;
    }

    static WorldTile nearestFree(WorldTile around) {
        World.getRegion(around.getRegionId(), true);
        for (int r = 0; r <= 6; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            int x = around.getX() + dx, y = around.getY() + dy;
            if (World.isFloorFree(around.getPlane(), x, y, 1)) return new WorldTile(x, y, around.getPlane());
        }
        throw new AssertionError("no free tile near " + around);
    }

    /** Chebyshev distance 1 from the NPC's footprint (a melee contact tile). */
    static boolean touching(Player p, NPC n) {
        int size = Math.max(1, n.getSize());
        return p.getPlane() == n.getPlane() && p.getX() >= n.getX() - 1 && p.getX() <= n.getX() + size && p.getY() >= n.getY() - 1 && p.getY() <= n.getY() + size
                && !(p.getX() >= n.getX() && p.getX() < n.getX() + size && p.getY() >= n.getY() && p.getY() < n.getY() + size);
    }

    static boolean contains(int[] values, int value) { if (values != null) for (int v : values) if (v == value) return true; return false; }
    static boolean noOptions(String[] options) { if (options != null) for (String o : options) if (o != null) return false; return true; }

    static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }

    /** One real session admitted through {@link Native950World#admitForTest}; every input encrypted, every frame decrypted. */
    static final class Client {
        final String name; final int index;
        final Native950Isaac clientCipher, serverCipher;
        final Native950GameTransport transport; final EmbeddedChannel channel;
        final Player player; final Native950Session session;
        final List<Frame> frames = new ArrayList<Frame>();
        boolean released;
        private int saidFrom;

        Client(Native950World world, String name, int index, int[] seed, WorldTile start, Native950Content content, Native950SaveStore store, NPC banker) throws IOException {
            this.name = name; this.index = index;
            int[] out = {seed[0] + 50, seed[1] + 50, seed[2] + 50, seed[3] + 50};
            clientCipher = new Native950Isaac(seed); serverCipher = new Native950Isaac(out);
            transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(out), Thread.currentThread());
            channel = new EmbeddedChannel(transport);
            Native950Save saved = store.load(name);
            WorldTile tile = saved == null ? start : new WorldTile(saved.x(), saved.y(), saved.plane());
            player = Player.createNative950(name, tile, channel);
            Native950World.installVarpSink(player);
            player.loadMapRegions();
            player.consumeNative950MapRefresh();
            World.addNative950Player(player, index);
            World.updateEntityRegion(player);
            Native950World.SceneConfig scene = new Native950World.SceneConfig(tile.getX(), tile.getY(), tile.getPlane(), index, 7,
                    Native950MapAreas.areaTypeFor(tile.getX(), tile.getY(), Native950MapAreas.defaultAreaType()), 0, 0);
            session = new Native950Session(player, channel, transport, scene, content, store, saved, banker);
            world.nativeCombat().attach(player);
            session.initialAppearance(null);
            for (Native950Packets.Packet packet : world.admitForTest(session, index, name)) channel.write(packet);
            List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477),
                    Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 95, 1465, true));
            Native950World.mirrorBootstrapInterfaces(player, bootstrap);
            for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
            session.ready(world.frames());
            CLIENTS.add(this);
            drain();
            check(session.snapshot().active, name + " is admitted and ready");
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - serverCipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((b.readUnsignedByte() - serverCipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    if (kind == null) throw new AssertionError(name + ": unknown 950 opcode or cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = b.readUnsignedByte(); else if (length == -2) length = b.readUnsignedShort();
                    if (length < 0 || length > b.readableBytes()) throw new AssertionError(name + ": bad 950 frame length for " + kind);
                    byte[] body = new byte[length]; b.readBytes(body);
                    frames.add(new Frame(kind, body));
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
        }

        void healthy(String when) {
            channel.checkException();
            Native950Session.Snapshot s = session.snapshot();
            check(channel.isActive() && transport.terminalFailure() == null && !session.isClosed() && s.active,
                    name + " " + when + ": the session is open and the transport synchronized (" + transport.terminalFailure() + ")");
            check(s.tickFailures == 0 && s.facadeStrictHits == 0 && s.interactions.handlerFailures == 0 && s.unhandledFrames == 0,
                    name + " " + when + ": no tick, facade, handler or decode failure: " + s.tickFailures + "/" + s.facadeStrictHits + "/" + s.interactions.handlerFailures + "/" + s.unhandledFrames);
        }

        // ---- encrypted inputs (each must decode to exactly one queued action)
        void send(int opcode, ByteBuf body) {
            ByteBuf b = Unpooled.buffer(body.readableBytes() + 1);
            b.writeByte((opcode + clientCipher.getAsInt()) & 255); b.writeBytes(body); body.release();
            int before = transport.pendingActions(); long unhandled = transport.unhandledFrameCount();
            channel.writeInbound(b); channel.runPendingTasks();
            check(transport.terminalFailure() == null && transport.unhandledFrameCount() == unhandled && transport.pendingActions() == before + 1,
                    name + ": opcode " + opcode + " decoded to exactly one queued client action");
            inputs++;
        }
        void npc(NPC n, int option) {
            int[] codes = {60, 92, 27, 107, 13, 36};
            ByteBuf b = Unpooled.buffer(3); b.writeByte(0); b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex() + 128);
            send(codes[option - 1], b);
        }
        void object(WorldObject o, int option, int clickedId) {
            int[] codes = {34, 48, 24, 41, 73, 79};
            ByteBuf b = Unpooled.buffer(9); b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeInt(clickedId);
            b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0);
            send(codes[option - 1], b);
        }
        void button(int face, int component, int option, int slot, int item) {
            int[] codes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59}; int h = (face << 16) | component;
            ByteBuf b = Unpooled.buffer(9); b.writeMedium(item); b.writeByte(h >>> 16); b.writeByte(h >>> 24); b.writeByte(h); b.writeByte(h >>> 8); b.writeShort(slot);
            send(codes[option - 1], b);
        }
        void itemOption(int slot, int option) { button(1473, 5, option, slot, player.getInventory().getItem(slot).getId()); }
        void itemOnObject(int item, WorldObject o) {
            int slot = slot(item), hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(18);
            b.writeByte(0); b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeShort(slot);
            b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeMediumLE(item); b.writeIntLE(o.getId());
            b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16);
            send(90, b);
        }
        void itemOnNpc(int item, NPC n) {
            int slot = slot(item), hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(12);
            b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex()); b.writeByte(item); b.writeByte(item >>> 8); b.writeByte(item >>> 16); b.writeByte(0);
            b.writeByte(slot); b.writeByte(slot >>> 8); b.writeInt(hash);
            send(19, b);
        }
        void itemOnItem(int source, int target) {
            int src = slot(source), dst = slot(target), hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(18);
            b.writeByte(src >>> 8); b.writeByte(src + 128); b.writeByte(source >>> 16); b.writeByte(source); b.writeByte(source >>> 8);
            b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); b.writeShort(dst);
            b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); b.writeMediumLE(target);
            send(69, b);
        }
        void text(String value) {
            byte[] s = value.getBytes(CP1252); ByteBuf b = Unpooled.buffer(s.length + 2);
            b.writeByte(s.length + 1); b.writeBytes(s); b.writeByte(0);
            send(17, b);
        }
        void walk(int x, int y) {
            ByteBuf b = Unpooled.buffer(5); b.writeByte(y >>> 8); b.writeByte(y); b.writeByte(128); b.writeByte(x + 128); b.writeByte(x >>> 8);
            send(88, b);
        }

        // ---- server-side setup (never the thing under test)
        void move(WorldTile tile) {
            player.resetWalkSteps(); player.setNextWorldTile(new WorldTile(tile));
            for (int i = 0; i < 3 && !player.matches(tile); i++) tick(1);
            check(player.matches(tile), name + " moved to " + tile);
        }
        void give(int id, int amount) { check(Native950Skilling.giveItem(player, id, amount), name + " receives item " + id); }
        int slot(int id) { int s = player.getInventory().items.lookupSlot(id); check(s >= 0, name + " holds item " + id); return s; }
        int amount(int id) { return player.getInventory().items.getNumberOf(id); }
        void clearInventory() { for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null); player.getInventory().refresh(); }

        // ---- decoded output
        List<String> messages() {
            List<String> out = new ArrayList<String>();
            for (int f = saidFrom; f < frames.size(); f++) {
                Frame frame = frames.get(f);
                if (frame.kind != ServerPacket.MESSAGE_GAME) continue;
                int at = (frame.body[0] & 255) < 128 ? 1 : 2; at += 4; int flags = frame.body[at++] & 255;
                if ((flags & 1) != 0) { while (frame.body[at] != 0) at++; at++; }
                if ((flags & 2) != 0) { while (frame.body[at] != 0) at++; at++; }
                int end = at; while (end < frame.body.length && frame.body[end] != 0) end++;
                out.add(new String(frame.body, at, end - at, CP1252));
            }
            return out;
        }
        boolean said(String text) { for (String m : messages()) if (m.contains(text)) return true; return false; }
        int count(String text) { int n = 0; for (String m : messages()) if (m.contains(text)) n++; return n; }
        int count(ServerPacket kind) { int n = 0; for (Frame f : frames) if (f.kind == kind) n++; return n; }
        void clearSaid() { saidFrom = frames.size(); }
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * QUESTS100 foundation: every quest-module hook reached through its PRODUCTION call site, driven by real
 * ISAAC-encrypted client inputs through {@link Native950Interactions} and real engine ticks, with test-only
 * modules registered through {@link Native950QuestRegistry#registerTestModule}:
 * <ul>
 *   <li>{@code Probe} (key 100, "A Soul's Bane", extends {@link Native950QuestBase}) records every hook and runs a
 *       real quest line: accept menu, varbit-only publish, a mid stage, give-or-pend completion, claim, relog;</li>
 *   <li>{@code Second} (key 64001) shares Donie with the probe, so Talk-to opens the shared chooser;</li>
 *   <li>{@code Broken} (key 64002, registered FIRST) lists the same ids and throws from every hook: isolation.</li>
 * </ul>
 * Plus the pre-foundation arbitration (an object and an NPC Witch's Potion owns), the standard quest lamp,
 * the scene mode, the development command and a real {@link Native950Session} for login/logout.
 */
public final class Native950QuestModulesAcceptance {
    private static int checks, inputs;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private static final Charset CP1252 = Charset.forName("windows-1252");

    static final int KEY = 100, DEFINITION = 36, SECOND_KEY = 64001, BROKEN_KEY = 64002;
    static final int DONIE = 2238, RAT = 47, HETTY = 307;
    static final int SPADE = 952, DAGGER = 1205, SWORD = 1277, BONES = 526, BUCKET = 1925, POT = 1931, LAMP = 41356, COINS = 995, LOGS = 1511, ONION_ITEM = 1957;
    static final int FOUNTAIN = 36781, STATUE_MULTI = 36755, STATUE = 36751, PLINTH = 36754, ONION = 3366, TEST_IFACE = 64000;
    static final String PINS = "/native950/quest-modules-acceptance-950.properties";
    static final WorldTile HOME = new WorldTile(3222, 3218, 0), DONIE_TILE = new WorldTile(3225, 3219, 0), SAFE = new WorldTile(3222, 3215, 0),
            RAT_PROTECTED = new WorldTile(3218, 3222, 0), RAT_KILL = new WorldTile(3220, 3223, 0), RAT_DEATH = new WorldTile(3222, 3224, 0),
            RAT_HIDDEN = new WorldTile(3226, 3223, 0), BLOCKED = new WorldTile(3221, 3210, 0), MERCHANT_TILE = new WorldTile(3228, 3219, 0),
            FOUNTAIN_STAND = new WorldTile(3223, 3210, 0), STATUE_TILE = new WorldTile(3231, 3217, 0);

    // ================================================================= the probe module

    /** Records every hook; a real (small) quest on the A Soul's Bane catalogue row. Stages 0, 1 (started), 5, 13 (completed). */
    static final class Probe extends Native950QuestBase {
        final Map<String, Integer> calls = new TreeMap<>();
        final List<int[]> moves = new ArrayList<>();
        final List<String> worn = new ArrayList<>(), inventory = new ArrayList<>(), logins = new ArrayList<>(), logouts = new ArrayList<>();
        final List<Integer> taken = new ArrayList<>();
        WorldTile fountainAt, itemOnNpcFrom;
        boolean claimDonie, claimHetty, claimOnion, showRat, showBucket, allowSword, immune, claimOption5;
        String topic;
        int merchant = -1, lastDamageRequest, kills;
        final List<Native950QuestSpawns.Spawn> rows;
        static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(COINS, 250), new Item(BONES, 1)).xp(Skills.ATTACK, 100);

        Probe() {
            super(KEY, DEFINITION, "A Soul's Bane");
            rows = new ArrayList<>();
        }
        void place(int merchantId) {
            merchant = merchantId;
            rows.clear();
            rows.add(Native950QuestSpawns.at(DONIE, DONIE_TILE.getX(), DONIE_TILE.getY(), 0));
            rows.add(Native950QuestSpawns.at(RAT, RAT_PROTECTED.getX(), RAT_PROTECTED.getY(), 0));
            rows.add(Native950QuestSpawns.at(RAT, RAT_KILL.getX(), RAT_KILL.getY(), 0, 0, 0, null));
            rows.add(Native950QuestSpawns.at(RAT, RAT_DEATH.getX(), RAT_DEATH.getY(), 0, 0, 0, null));
            rows.add(Native950QuestSpawns.at(RAT, RAT_HIDDEN.getX(), RAT_HIDDEN.getY(), 0, 0, 0, null).shownTo((viewer, n) -> showRat));
            rows.add(Native950QuestSpawns.at(RAT, BLOCKED.getX(), BLOCKED.getY(), 0, 0, 0, null)); // stands in the fountain: must be logged, never thrown
            rows.add(Native950QuestSpawns.at(merchantId, MERCHANT_TILE.getX(), MERCHANT_TILE.getY(), 0));
        }
        void hit(String hook) { calls.merge(hook, 1, Integer::sum); }
        int count(String hook) { return calls.getOrDefault(hook, 0); }

        @Override protected boolean legal(int stage, int flags) { return stage == 0 ? flags == 0 : (stage == 1 || stage == 5 || stage == 13) && flags >= 0 && flags <= 0xffff; }
        @Override protected List<String> journal(Player p, int stage, int flags) {
            switch (stage) {
                case 0: return Arrays.asList("Talk to Donie to start.");
                case 1: return Arrays.asList("Donie asked for proof.");
                case 5: return Arrays.asList("Take the proof back to Donie.");
                default: return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", Native950QuestRewards.owed(p, this) ? "Donie is holding your reward." : "Rewards received.");
            }
        }
        @Override protected String owedLine(Player p) { return "Collect your reward from Donie after making room."; }
        @Override public synchronized void verifyCacheBindings() {
            Native950QuestPinFile.verify(PINS);
            Native950QuestCatalog.Quest q = definition();
            if (q.id != DEFINITION || !"A Soul's Bane".equals(q.name) || !varbit() || variable() != 12392 || started() != 1 || completed() != 13) throw new IllegalStateException("A Soul's Bane row changed");
        }
        @Override public int[] npcIds() { return merchant < 0 ? new int[]{DONIE, RAT, HETTY} : new int[]{DONIE, RAT, HETTY, merchant}; }
        @Override public int[] objectIds() { return new int[]{FOUNTAIN, STATUE_MULTI, ONION}; }
        @Override public int[] itemIds() { return new int[]{SPADE, BONES, DAGGER, SWORD, BUCKET, POT}; }
        @Override public List<Native950QuestSpawns.Spawn> spawns() { return rows; }

        boolean donie(NPC n) { return n != null && n.getId() == DONIE && n.getPlane() == 0 && n.withinDistance(DONIE_TILE, 4); }
        boolean ratAt(NPC n, WorldTile home) { return n != null && n.getId() == RAT && home.matches(n.getRespawnTile()); }

        @Override public boolean handlesNpc(Player p, NPC n, int option) {
            hit("handlesNpc");
            if (donie(n)) return claimDonie && option == 1 || claimOption5 && option == 5;
            return n != null && n.getId() == HETTY && claimHetty && option == 1;
        }
        @Override public String topic(Player p, NPC n) { return topic; }
        @Override public void interactNpc(Player p, NPC n, int option) {
            hit("interactNpc"); hit("interactNpc." + option);
            if (option != 1 || !donie(n)) return;
            BooleanSupplierImpl guard = new BooleanSupplierImpl(p, n);
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script(p, n), guard));
        }
        private List<Step> script(Player p, NPC n) {
            if (!valid(p)) return steps(say(DONIE, "Your saved quest progress is not supported."));
            switch (stage(p)) {
                case 0: return steps(say(DONIE, "Could you look into the rift for me?"),
                        accept(p, KEY, "A Soul's Bane", steps(say(DONIE, "Thank you. Bring me proof.")), steps(say(DONIE, "Perhaps another time."))));
                case 1: return steps(say(DONIE, "Have you found proof yet?"), act(() -> { if (at(p, 1)) set(p, 5, 0); return null; }), me("Here it is."));
                case 5: return steps(say(DONIE, "Then take your reward."), act(() -> { Native950QuestRewards.complete(p, this, 5, 0, REWARD, () -> Native950QuestReach.nearNpc(p, n, 3)); return steps(END); }));
                default:
                    if (Native950QuestRewards.owed(p, this))
                        return steps(act(() -> Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestReach.nearNpc(p, n, 3)) ? steps(say(DONIE, "Here is what I owed you.")) : steps(say(DONIE, "Make some room first."))));
                    return steps(say(DONIE, "Thank you again."));
            }
        }
        @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { hit("acceptsItemOnNpc"); return donie(n) && itemId == BONES; }
        @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
            hit("useItemOnNpc"); itemOnNpcFrom = new WorldTile(p);
            Item held = p.getInventory().getItem(slot);
            if (held != null && held.getId() == itemId) p.sendMessage("Donie looks at the bones.");
        }
        @Override public boolean visible(Player viewer, NPC n) { hit("visible"); return super.visible(viewer, n); }
        @Override public String examineNpc(Player p, NPC n) { hit("examineNpc"); return donie(n) ? "Quest examine: Donie." : null; }
        @Override public String attackRefusal(Player p, NPC n) { hit("attackRefusal"); return ratAt(n, RAT_PROTECTED) ? "This rat is protected by a quest." : null; }
        @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) {
            hit("damage"); if (requested > 0) lastDamageRequest = requested;
            return immune && (ratAt(n, RAT_KILL) || ratAt(n, RAT_DEATH)) ? 0 : requested;
        }
        @Override public void onNpcDeath(Player killer, NPC n) { hit("onNpcDeath"); if (Native950QuestKills.creditOnce(this, killer, n, RAT)) kills++; }
        @Override public String shopRefusal(Player p, NPC merchantNpc) { hit("shopRefusal"); return merchantNpc.getId() == merchant ? "The shop is shut until the rift is sealed." : null; }

        @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
            hit("acceptsObject");
            if (o.getId() == FOUNTAIN && option == 1) return true;
            if (o.getId() == STATUE_MULTI && option == 1 && STATUE_TILE.matches(o)) return true;
            return o.getId() == ONION && option == 2 && claimOnion;
        }
        @Override public void useObject(Player p, WorldObject o, int option) {
            hit("useObject"); hit("useObject." + o.getId());
            if (o.getId() == FOUNTAIN) fountainAt = new WorldTile(p);
        }
        @Override public WorldTile approach(Player p, WorldObject o, int option) { hit("approach"); return o.getId() == FOUNTAIN ? FOUNTAIN_STAND : null; }
        @Override public boolean matches(WorldObject o, int clickedId, Player p) { hit("matches"); return o.getId() == STATUE_MULTI && clickedId == STATUE; }
        @Override public String examineObject(Player p, WorldObject o) { hit("examineObject"); return o.getId() == FOUNTAIN ? "Quest examine: fountain." : null; }
        @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { hit("acceptsItemOnObject"); return o.getId() == FOUNTAIN && itemId == BONES; }
        @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { hit("useItemOnObject"); }

        @Override public boolean handlesPair(Player p, int a, int b) { hit("handlesPair"); return a == SPADE && b == BONES || a == BONES && b == SPADE; }
        @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) { hit("combine"); p.sendMessage("You poke the bones with the spade."); return true; }
        @Override public boolean handlesItem(Player p, int id, String option) { hit("handlesItem"); return id == SPADE && "Dig".equals(option); }
        @Override public void useInventory(Player p, int slot, int id, String option) { hit("useInventory"); inventory.add(option); }
        @Override public boolean handlesWorn(Player p, int slot, int id, String option) { hit("handlesWorn"); return id == DAGGER && "Remove".equals(option); }
        @Override public void useWorn(Player p, int slot, int id, String option) { hit("useWorn"); worn.add(option); p.sendMessage("The dagger will not come off!"); }
        @Override public String equipRefusal(Player p, int itemId) { hit("equipRefusal"); return itemId == SWORD && !allowSword ? "You are not ready to wield that sword." : null; }
        @Override public boolean groundVisible(Player viewer, FloorItem item) { hit("groundVisible"); return item.getId() != BUCKET || showBucket; }
        @Override public boolean canTake(Player p, FloorItem item) { hit("canTake"); if (item.getId() == POT) { p.sendMessage("The pot is stuck fast."); return false; } return true; }
        @Override public void taken(Player p, FloorItem item) { hit("taken"); taken.add(item.getId()); }

        @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) { hit("afterMovement"); moves.add(new int[]{fromX, fromY, fromPlane, p.getX(), p.getY(), p.getPlane()}); }
        @Override public void onLogin(Player p) { hit("onLogin"); logins.add(p.getUsername()); }
        @Override public void onLogout(Player p) {
            hit("onLogout"); logouts.add(p.getUsername());
            if (p.getUsername().startsWith("qmod_session")) { p.resetWalkSteps(); p.setLocation(new WorldTile(SAFE)); }
        }
        @Override public void onPlayerDeath(Player p) { hit("onPlayerDeath"); }
        @Override public boolean handleButton(Player p, Native950Actions.InterfaceAction a) { hit("handleButton"); if (a.interfaceId() != TEST_IFACE) return false; hit("handleButton.claimed"); return true; }
        @Override public int populateRegion(int region) { hit("populateRegion"); return 0; }
        @Override public void worldTick() { hit("worldTick"); }
        @Override public void playerTick(Player p) { hit("playerTick"); }
        @Override public WorldTile devTile() { return new WorldTile(DONIE_TILE.getX() - 1, DONIE_TILE.getY(), 0); }
    }

    /** The probe's conversation guard: reach to Donie. */
    static final class BooleanSupplierImpl implements java.util.function.BooleanSupplier {
        final Player p; final NPC n;
        BooleanSupplierImpl(Player p, NPC n) { this.p = p; this.n = n; }
        public boolean getAsBoolean() { return Native950QuestReach.nearNpc(p, n, 3); }
    }

    /** A second quest sharing Donie. Not a catalogue key (never started): claims and talks only. */
    static final class Second implements Native950QuestModule {
        boolean claim; int talks;
        public int key() { return SECOND_KEY; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] npcIds() { return new int[]{DONIE}; }
        public boolean handlesNpc(Player p, NPC n, int option) { return claim && option == 1 && n.getId() == DONIE; }
        public String topic(Player p, NPC n) { return "Module B topic."; }
        public void interactNpc(Player p, NPC n, int option) {
            talks++;
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(DONIE, "This is the second quest's line.")), () -> Native950QuestReach.nearNpc(p, n, 3)));
        }
    }

    /** Throws from every hook it can: nothing it does may break routing, population, ticks or the other modules. */
    static final class Broken implements Native950QuestModule {
        static RuntimeException boom(String hook) { return new IllegalStateException("broken module " + hook); }
        public int key() { return BROKEN_KEY; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] npcIds() { return new int[]{DONIE, RAT}; }
        public int[] objectIds() { return new int[]{FOUNTAIN, STATUE_MULTI}; }
        public int[] itemIds() { return new int[]{SPADE, BONES, SWORD, DAGGER, BUCKET, POT}; }
        public void publish(Player p) { throw boom("publish"); }
        public List<String> journal(Player p) { throw boom("journal"); }
        public boolean handlesNpc(Player p, NPC n, int option) { throw boom("handlesNpc"); }
        public boolean visible(Player viewer, NPC n) { throw boom("visible"); }
        public String examineNpc(Player p, NPC n) { throw boom("examineNpc"); }
        public String attackRefusal(Player p, NPC n) { throw boom("attackRefusal"); }
        public int damage(Player p, NPC n, int requested, Hit.HitLook look) { throw boom("damage"); }
        public void onNpcDeath(Player killer, NPC n) { throw boom("onNpcDeath"); }
        public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { throw boom("acceptsItemOnNpc"); }
        public boolean acceptsObject(Player p, WorldObject o, int option) { throw boom("acceptsObject"); }
        public boolean matches(WorldObject o, int clickedId, Player p) { throw boom("matches"); }
        public String examineObject(Player p, WorldObject o) { throw boom("examineObject"); }
        public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { throw boom("acceptsItemOnObject"); }
        public boolean handlesPair(Player p, int a, int b) { throw boom("handlesPair"); }
        public boolean handlesItem(Player p, int id, String option) { throw boom("handlesItem"); }
        public boolean handlesWorn(Player p, int slot, int id, String option) { throw boom("handlesWorn"); }
        public String equipRefusal(Player p, int itemId) { throw boom("equipRefusal"); }
        public boolean groundVisible(Player viewer, FloorItem item) { throw boom("groundVisible"); }
        public boolean canTake(Player p, FloorItem item) { throw boom("canTake"); }
        public void afterMovement(Player p, int fromX, int fromY, int fromPlane) { throw boom("afterMovement"); }
        public void onLogin(Player p) { throw boom("onLogin"); }
        public void onLogout(Player p) { throw boom("onLogout"); }
        public void onPlayerDeath(Player p) { throw boom("onPlayerDeath"); }
        public boolean handleButton(Player p, Native950Actions.InterfaceAction a) { throw boom("handleButton"); }
        public List<Native950QuestSpawns.Spawn> spawns() { throw boom("spawns"); }
        public int populateRegion(int region) { throw boom("populateRegion"); }
        public void worldTick() { throw boom("worldTick"); }
        public void playerTick(Player p) { throw boom("playerTick"); }
    }

    // ================================================================= program

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS quest modules: " + checks + " checks, " + inputs + " encrypted inputs; every Native950QuestModule hook reached through its production call site"
                + " (NPC claim + shared chooser + option 5 + controller gate, walked item-on-NPC, object with approach tile + multiloc form, item-on-object,"
                + " item-on-item, backpack option, standard quest lamp, equip gate, worn option, ground filter/take refusal/taken, attack refusal, damage hook,"
                + " kill credit, player death, afterMovement, button, NPC/object examine, shop gate, per-viewer NPC, spawns + audit, world/player ticks,"
                + " session login/logout before the checkpoint), pre-foundation arbitration, QuestBase varbit publish + give-or-pend rewards + relog,"
                + " scene mode, dev command, and isolation of a module that throws from every hook (" + Native950QuestHooks.failures().size() + " hook failures isolated)");
        System.exit(0);
    }

    private static final List<NPC> PLACED = new ArrayList<>();

    private static void run() throws Exception {
        // ---- 0: the registry as production builds it ----------------------------------------------------------------
        check(Native950QuestModuleTable.ROWS.length == 125, "the pre-assigned module table has its 125 rows");
        check(Native950QuestRegistry.moduleFailures().isEmpty(), "no table module failed to load: " + Native950QuestRegistry.moduleFailures());
        int landed = 0; for (Object[] row : Native950QuestModuleTable.ROWS) if (Native950QuestRegistry.implemented((Integer) row[0])) landed++;
        check(landed + Native950QuestRegistry.absentModules().size() == Native950QuestModuleTable.ROWS.length,
                "every table row is landed or absent (" + landed + "+" + Native950QuestRegistry.absentModules().size() + ")");
        for (int key : new int[]{1, 33, 263, 264, 11, 6, 16, 5, 52, 370})
            check(Native950QuestRegistry.implementation(key) instanceof Native950QuestModule, "pre-foundation quest " + key + " is registered as a module");
        Native950QuestRegistry.verifyModules();
        check(true, "preflight verifyModules passes for every production module (and pins the standard quest lamps)");

        // Prerequisites without classes: a saved row alone answers status for a key with no implementation (key 10, Fate of the Gods).
        try (Native950QuestTestFixture probe = new Native950QuestTestFixture("qmod-rows", HOME)) {
            Player p = probe.player; Native950QuestCatalog.Quest fate = Native950QuestCatalog.get(10);
            check(!Native950QuestRegistry.implemented(10) && Native950QuestRegistry.status(p, 10) == 0, "an unimplemented quest without a row is not started");
            int qp = Native950QuestRegistry.questPoints(p);
            Native950QuestProgress.set(p, 10, 5, 0); check(Native950QuestRegistry.status(p, 10) == 1, "a started row reads 1");
            Native950QuestProgress.set(p, 10, fate.varbits.get(0)[2], 0);
            check(Native950QuestRegistry.status(p, 10) == 2 && Native950QuestRegistry.questPoints(p) == qp + fate.points, "a row at the cache's completed value reads 2 and counts its quest points");
            Native950QuestProgress.clear(p, 10);
        }

        // ---- 1: the test modules ---------------------------------------------------------------------------------------
        int merchant = merchant();
        Broken broken = new Broken(); Probe probe = new Probe(); Second second = new Second();
        probe.place(merchant);
        Native950QuestRegistry.registerTestModule(broken); // FIRST: every lookup meets the throwing module before the probe
        Native950QuestRegistry.registerTestModule(probe);
        Native950QuestRegistry.registerTestModule(second);
        try {
            Native950QuestRegistry.verifyModules();
            check(false, "verifyModules must refuse modules whose keys are not catalogue quests");
        } catch (IllegalStateException refused) {
            check(refused.getMessage().contains("key " + SECOND_KEY) && refused.getMessage().contains("key " + BROKEN_KEY) && !refused.getMessage().contains("Native950ErnestTheChicken"),
                    "verifyModules names exactly the bad modules: " + refused.getMessage());
        }
        probe.verifyCacheBindings();

        Native950QuestTestFixture f = null;
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        try {
            // ---- 2: population (spawns + audit), isolated per module ---------------------------------------------
            int region = HOME.getRegionId();
            World.getRegion(region, true);
            int placed = Native950QuestHooks.populateRegion(region);
            check(placed == 6, "spawns(): Donie, four rats and the merchant placed; the blocked row skipped; the broken module isolated (placed " + placed + ")");
            check(Native950QuestHooks.populateRegion(region) == 0, "population is idempotent (same-id dedupe radius)");
            check(Native950QuestSpawns.blocked().keySet().stream().anyMatch(k -> k.contains("#" + KEY) && k.contains(BLOCKED.getX() + "," + BLOCKED.getY())), "the blocked row is logged and counted, never thrown: " + Native950QuestSpawns.blocked());
            check(probe.count("populateRegion") == 2, "the module's own populateRegion runs per region pass");
            check(Native950AuthoredSources.isAuthoredRow(DONIE, DONIE_TILE.getX(), DONIE_TILE.getY(), 0) && !Native950AuthoredSources.isAuthoredRow(DONIE, DONIE_TILE.getX() + 1, DONIE_TILE.getY(), 0),
                    "the authored-source audit answers the module's spawn rows");
            NPC donie = find(DONIE, DONIE_TILE), ratProtected = find(RAT, RAT_PROTECTED), ratKill = find(RAT, RAT_KILL), ratDeath = find(RAT, RAT_DEATH), ratHidden = find(RAT, RAT_HIDDEN), shopkeeper = find(merchant, MERCHANT_TILE);

            f = new Native950QuestTestFixture("qmod-probe", HOME);
            Player p = f.player;
            f.move(HOME.getX(), HOME.getY(), 0);

            // ---- 3: per-viewer NPC publication ----------------------------------------------------------------------
            f.sync(); check(!f.view.canInteract(p, ratHidden.getIndex()) && f.view.canInteract(p, donie.getIndex()), "spawns(): the hidden row is not drawn for this viewer, Donie is");
            probe.showRat = true; f.sync(); check(f.view.canInteract(p, ratHidden.getIndex()), "visible(): the row is drawn once the quest allows it");
            check(probe.count("visible") > 0, "visible() ran from the NPC publication path");

            // ---- 4: NPC claim, the controller gate, the accept menu and the varbit-only publish -----------------------
            f.talk(donie);
            check(probe.count("interactNpc") == 0, "an NPC the module does not claim is not dispatched to it");
            f.input.walking();
            probe.claimDonie = true;
            p.getControlerManager().startControler(new Controller() { public void start() { } public boolean processNPCClick1(NPC n) { return false; } });
            f.talk(donie); check(probe.count("interactNpc") == 0, "the controller gate (processNPCClick1) runs before the quest branch");
            p.getControlerManager().forceStop();
            f.frames.clear(); f.varbits.clear(); f.varps.clear();
            f.talk(donie); inputs++;
            check(probe.count("interactNpc.1") == 1 && f.dialogue() == 1184, "single claimant, no topic: Talk-to runs the module directly");
            through(f, 10); check(f.dialogue() == 1188 && Arrays.asList(menu(f)).equals(Arrays.asList("Accept Quest", "Not Right Now")), "Native950QuestScript.accept: the Accept Quest / Not Right Now menu, got " + Arrays.toString(menu(f)));
            f.choose(2); inputs++; finish(f);
            check(probe.stage(p) == 0, "Not Right Now keeps the quest not started");
            f.talk(donie); inputs++; through(f, 10); f.choose(1); inputs++;
            check(probe.stage(p) == 1 && probe.status(p) == 1, "Accept Quest: Native950QuestRegistry.start -> QuestBase.start writes the cache's started value");
            int base = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(12392).baseVar;
            check(Integer.valueOf(1).equals(f.varbits.get(12392)) && p.getVarsManager().getBitValue(12392) == 1 && !f.varps.containsKey(base),
                    "QuestBase publishes a varbit quest with a VARBIT packet only (never the shared base varp " + base + "): varbits " + f.varbits + " varps " + f.varps);
            finish(f);

            // ---- 5: the shared-NPC chooser ----------------------------------------------------------------------------
            probe.topic = "Ask about the rift."; second.claim = true;
            f.talk(donie); inputs++;
            check(f.dialogue() == 1188 && Arrays.asList(menu(f)).equals(Arrays.asList("Ask about the rift.", "Module B topic.", Native950QuestHooks.ORDINARY_TOPIC)),
                    "two claimants and an ordinary transcript: one chooser, quest topics first, got " + Arrays.toString(menu(f)));
            f.choose(2); inputs++;
            check(second.talks == 1 && f.dialogue() == 1184, "the second quest's entry runs its own conversation");
            finish(f);
            long transcripts = Native950Transcripts.started();
            f.talk(donie); inputs++; f.choose(3); inputs++;
            check(Native950Transcripts.started() == transcripts + 1 && p.getDialogueManager().hasDialogue(), "the ordinary entry runs Donie's own transcript through Native950Transcripts");
            f.input.walking();
            f.talk(donie); inputs++; f.choose(1); inputs++;
            check(probe.count("interactNpc.1") == 3 && f.dialogue() == 1184, "the probe's own entry runs its conversation");
            through(f, 10); check(probe.stage(p) == 5 && Integer.valueOf(5).equals(f.varbits.get(12392)), "a mid stage (5) is committed and published as a varbit");
            finish(f);
            second.claim = false; probe.topic = null;

            // ---- 6: option 5 reaches the quest branch through the controller gate --------------------------------------
            probe.claimOption5 = true; f.approachNpc(donie); f.npcClick(donie, 5); inputs++; f.run(3);
            check(probe.count("interactNpc.5") == 1, "option 5 is claimed, walked to, gated (processNPCClick5) and dispatched");
            probe.claimOption5 = false;

            // ---- 7: item on NPC, walked to --------------------------------------------------------------------------------
            f.move(DONIE_TILE.getX() - 4, DONIE_TILE.getY(), 0); f.give(BONES, 1); f.run(2);
            f.useItemOnNpc(BONES, donie); inputs++;
            check(p.hasWalkSteps() && probe.count("useItemOnNpc") == 0, "item-on-NPC from four tiles away walks first");
            for (int i = 0; i < 12 && probe.count("useItemOnNpc") == 0; i++) f.run(1);
            check(probe.count("useItemOnNpc") == 1 && probe.itemOnNpcFrom.withinDistance(DONIE_TILE, 1) && f.said("Donie looks at the bones."), "on arrival the module's useItemOnNpc runs next to the NPC");
            p.getControlerManager().startControler(new Controller() { public void start() { } public boolean processItemOnNPC(NPC n, Item item) { return false; } });
            f.useItemOnNpc(BONES, donie); inputs++; f.run(3);
            check(probe.count("useItemOnNpc") == 1, "the controller processItemOnNPC gate applies to quest item-on-NPC");
            p.getControlerManager().forceStop();

            // ---- 8: examine --------------------------------------------------------------------------------------------------
            npcExamine(f, donie); check(f.said("Quest examine: Donie."), "NPC option 6 shows the module's examine text");
            WorldObject fountain = object(FOUNTAIN, 3221, 3210, 2);
            objectExamine(f, fountain); check(f.said("Quest examine: fountain."), "object option 6 shows the module's examine text");

            // ---- 9: object with an approach tile, a multiloc form, item on object ----------------------------------------
            f.move(3218, 3214, 0);
            f.objectClick(fountain, 1, FOUNTAIN); inputs++;
            for (int i = 0; i < 15 && probe.count("useObject." + FOUNTAIN) == 0; i++) f.run(1);
            check(probe.count("useObject." + FOUNTAIN) == 1 && FOUNTAIN_STAND.matches(probe.fountainAt), "the router walks to the module's approach tile, then useObject runs there: " + probe.fountainAt);
            boolean walked = false; for (int[] m : probe.moves) if (m[3] == FOUNTAIN_STAND.getX() && m[4] == FOUNTAIN_STAND.getY() && Math.max(Math.abs(m[0] - m[3]), Math.abs(m[1] - m[4])) <= 2) walked = true;
            check(walked, "afterMovement fired for the walk onto the approach tile, with the tile before it");
            WorldObject statue = object(STATUE_MULTI, STATUE_TILE.getX(), STATUE_TILE.getY(), 2);
            f.approach(statue);
            f.objectClick(statue, 1, PLINTH); inputs++; f.run(3);
            check(probe.count("useObject." + STATUE_MULTI) == 0 && f.said("That object action is not available yet"), "a multiloc form this player's client does not draw is refused");
            f.objectClick(statue, 1, STATUE); inputs++; f.run(3);
            check(probe.count("useObject." + STATUE_MULTI) == 1 && probe.count("matches") > 0, "matches(): the drawn child form resolves to the map object");
            f.give(BONES, 1); f.run(2); f.move(3218, 3214, 0);
            f.useItemOnObject(BONES, fountain); inputs++;
            for (int i = 0; i < 15 && probe.count("useItemOnObject") == 0; i++) f.run(1);
            check(probe.count("useItemOnObject") == 1, "item-on-object walks there and dispatches to the module");

            // ---- 10: backpack, lamp, equip gate, worn option ----------------------------------------------------------------
            f.clearInventory(); f.give(SPADE, 1); f.give(BONES, 1); f.run(2);
            f.useItemOnItem(SPADE, BONES); inputs++;
            check(probe.count("combine") == 1 && f.said("You poke the bones with the spade."), "item-on-item dispatches to the module");
            f.itemOption(f.slot(SPADE), 1); inputs++; f.run(1);
            check(probe.inventory.equals(Collections.singletonList("Dig")), "a backpack option reaches useInventory with its cache label: " + probe.inventory);
            f.give(LAMP, 1); f.run(2); double attack = f.xp(Skills.ATTACK);
            f.itemOption(f.slot(LAMP), 1); inputs++; f.run(1);
            check(f.amount(LAMP) == 0 && f.xp(Skills.ATTACK) == attack + 2000 && f.said("The lamp grants you 2,000 Attack XP."), "Rub on a standard quest lamp (41356) routes through Native950QuestLamps");
            f.give(SWORD, 1); f.run(2);
            f.itemOption(f.slot(SWORD), 2); inputs++; f.run(1);
            check(f.amount(SWORD) == 1 && f.said("You are not ready to wield that sword."), "equipRefusal gates Wield");
            probe.allowSword = true; f.itemOption(f.slot(SWORD), 2); inputs++; f.run(1);
            check(f.amount(SWORD) == 0 && p.getEquipment().getItems().get(3) != null && p.getEquipment().getItems().get(3).getId() == SWORD, "the same Wield succeeds once the quest allows it");
            f.give(DAGGER, 1); f.run(2); f.itemOption(f.slot(DAGGER), 2); inputs++; f.run(2);
            check(p.getEquipment().getItems().get(3) != null && p.getEquipment().getItems().get(3).getId() == DAGGER, "the dagger is worn");
            f.button(1462, 31, 1, 3, DAGGER); inputs++; f.run(1);
            check(probe.worn.equals(Collections.singletonList("Remove")) && f.said("The dagger will not come off!") && p.getEquipment().getItems().get(3).getId() == DAGGER,
                    "a worn option reaches useWorn with its label before the Remove-only restriction");

            // ---- 11: ground items: per-viewer filter, take refusal, taken ----------------------------------------------------
            f.clearInventory(); f.move(HOME.getX(), HOME.getY(), 0);
            WorldTile ground = new WorldTile(HOME.getX() + 1, HOME.getY(), 0);
            FloorItem bucket = World.addGroundItem(new Item(BUCKET), ground); bucket.markNative950();
            f.pickup(bucket); inputs++;
            check(f.amount(BUCKET) == 0 && f.said("That ground item is not available"), "groundVisible(): a pile the quest hides is never published, so it cannot be taken");
            probe.showBucket = true; f.pickup(bucket); inputs++;
            check(f.amount(BUCKET) == 1 && probe.taken.contains(BUCKET), "the pile is published once allowed; Take commits and taken() runs");
            FloorItem pot = World.addGroundItem(new Item(POT), ground); pot.markNative950();
            f.pickup(pot); inputs++;
            check(f.amount(POT) == 0 && f.said("The pot is stuck fast.") && World.getRegion(ground.getRegionId()).getGroundItemsSafe().contains(pot), "canTake() refuses the Take and the pile stays");
            FloorItem own = Native950QuestGroundItems.spawnPrivate(p, BONES, 1, ground);
            check(own != null && Native950GroundItemsView.visibleTo(p, own) && !Native950GroundItemsView.visibleTo(own, "someone else"), "a private quest item is its owner's alone");
            f.pickup(own); inputs++; check(f.amount(BONES) == 1, "the owner takes the private quest item");
            World.removeGroundItem(pot);

            // ---- 12: combat: attack refusal, damage hook, kill credit, player death ----------------------------------------
            combat.attach(p); f.level(Skills.ATTACK, 99); f.level(Skills.STRENGTH, 99); f.level(Skills.DEFENCE, 1);
            f.move(RAT_PROTECTED.getX() + 1, RAT_PROTECTED.getY(), 0);
            f.npcClick(ratProtected, 2); inputs++; f.run(1);
            check(f.said("This rat is protected by a quest.") && combat.engagedTarget(p) == null, "attackRefusal() refuses the encrypted Attack");
            probe.immune = true;
            f.move(RAT_KILL.getX() + 1, RAT_KILL.getY(), 0);
            f.npcClick(ratKill, 2); inputs++;
            int ratHp = ratKill.getHitpoints();
            for (int i = 0; i < 25; i++) { p.setHitpoints(p.getMaxHitpoints()); combat.beforeMovement(); f.run(1); combat.afterMovement(); f.drain(); }
            check(ratKill.getHitpoints() == ratHp && !ratKill.isDead() && probe.lastDamageRequest > 0, "damage(): hits land as 0 while the quest makes the rat immune (requested " + probe.lastDamageRequest + ")");
            probe.immune = false;
            for (int i = 0; i < 300 && !ratKill.isDead(); i++) { p.setHitpoints(p.getMaxHitpoints()); combat.beforeMovement(); f.run(1); combat.afterMovement(); f.drain(); }
            check(ratKill.isDead() && probe.kills == 1 && probe.count("onNpcDeath") >= 1, "the kill reaches onNpcDeath through the combat death reward path, credited once");
            Native950QuestHooks.onNpcDeath(p, ratKill);
            check(probe.kills == 1, "Native950QuestKills.creditOnce credits a corpse once per quest");
            probe.immune = true;
            f.move(RAT_DEATH.getX() + 1, RAT_DEATH.getY(), 0);
            f.npcClick(ratDeath, 2); inputs++;
            p.setHitpoints(1);
            for (int i = 0; i < 900 && probe.count("onPlayerDeath") == 0; i++) { combat.beforeMovement(); ratDeath.processNative950Movement(); f.run(1); combat.afterMovement(); f.drain(); ratDeath.resetMasks(); }
            check(probe.count("onPlayerDeath") == 1 && !ratDeath.isDead(), "the player's death reaches onPlayerDeath from the native death policy");
            for (int i = 0; i < 12 && p.isDead(); i++) { combat.beforeMovement(); f.run(1); combat.afterMovement(); f.drain(); }
            combat.detach(p); p.unlock(); p.setHitpoints(p.getMaxHitpoints()); probe.immune = false;

            // ---- 13: shop gate, interface button, legacy arbitration -------------------------------------------------------
            f.move(MERCHANT_TILE.getX() - 1, MERCHANT_TILE.getY(), 0);
            int trade = Native950Shops.option(merchant);
            f.npcClick(shopkeeper, trade); inputs++; f.run(3);
            check(f.said("The shop is shut until the rift is sealed.") && Native950ShopUi.viewing(p) == null, "shopRefusal() keeps the merchant's shop shut");
            f.button(TEST_IFACE, 7, 1, -1, -1); inputs++;
            check(probe.count("handleButton.claimed") == 1, "handleButton() receives a quest-owned interface's button");
            f.button(TEST_IFACE + 1, 7, 1, -1, -1); inputs++;
            check(probe.count("handleButton.claimed") == 1, "a button on another interface is not claimed");

            // ---- 14: scene mode -----------------------------------------------------------------------------------------------
            f.move(HOME.getX(), HOME.getY(), 0);
            probe.claimDonie = false; second.claim = true; // the second quest's topic + Donie's transcript: a chooser menu stays open
            f.talk(donie); inputs++; check(f.dialogue() == 1188, "a conversation is open (the chooser)");
            Native950QuestScene.begin(p, 20); f.run(3);
            check(f.dialogue() == 1188 && p.getDialogueManager().hasDialogue() && Native950QuestScene.active(p), "a scene keeps the conversation alive across ticks (a lock would cancel it)");
            f.objectClick(fountain, 1, FOUNTAIN); inputs++; f.run(1);
            check(f.said("You cannot move to that interaction right now") && probe.count("useObject." + FOUNTAIN) == 1, "a scene refuses world clicks");
            f.itemOption(f.slot(BONES), 1); inputs++;
            check(f.said("You cannot do that during this scene"), "a scene refuses backpack options");
            Native950QuestScene.end(p); f.input.walking();
            check(!Native950QuestScene.active(p), "the scene ends");
            probe.claimDonie = true; second.claim = false;

            // ---- 15: give-or-pend completion, relog, claim exactly once ------------------------------------------------------
            check(probe.stage(p) == 5, "back at stage 5 for the completion");
            int qp = Native950QuestRegistry.questPoints(p);
            f.clearInventory(); for (int i = 0; i < 28; i++) f.give(LOGS, 1); f.run(2);
            f.move(DONIE_TILE.getX() - 1, DONIE_TILE.getY(), 0);
            f.frames.clear();
            f.talk(donie); inputs++; through(f, 10);
            check(probe.stage(p) == 13 && probe.flags(p) == 0 && probe.status(p) == 2 && Native950QuestRewards.owed(p, probe), "a full backpack: the completed stage is committed, the reward owed");
            check(Native950QuestCompletion.isOpen(p) && f.said("Congratulations! You have completed: 'A Soul's Bane' - Complete this quest.") && f.said("it will wait until you make room"),
                    "the completion pipeline ran once, and the owed reward is explained");
            check(Native950QuestRegistry.questPoints(p) == qp + 1 && f.text(859, 20) != null && f.text(859, 20).contains("Collect your reward from Donie after making room."), "quest points and the owed line on the scroll: " + f.text(859, 20));
            f.button(859, 44, 1, -1, -1); inputs++;
            check(probe.journal(p).contains("Donie is holding your reward."), "the journal says what is owed");
            f = f.relog("qmod-probe"); p = f.player;
            check(probe.stage(p) == 13 && probe.flags(p) == 0 && Integer.valueOf(13).equals(f.varbits.get(12392)), "the owed row and the varbit survive the relog");
            double xpBefore = f.xp(Skills.ATTACK);
            f.talk(donie); inputs++; through(f, 10);
            check(Native950QuestRewards.owed(p, probe) && f.amount(COINS) == 0 && f.xp(Skills.ATTACK) == xpBefore && f.said("free backpack spaces to collect your reward"),
                    "still full: the claim refuses and pays nothing");
            finish(f);
            f.clearInventory(); f.run(2);
            f.talk(donie); inputs++; through(f, 10);
            check(f.amount(COINS) == 250 && f.amount(BONES) == 1 && f.xp(Skills.ATTACK) == xpBefore + 100 && Native950QuestRewards.delivered(p, probe), "the claim delivers items and XP and sets DELIVERED");
            finish(f);
            f.talk(donie); inputs++; through(f, 10); finish(f);
            check(f.amount(COINS) == 250 && f.xp(Skills.ATTACK) == xpBefore + 100, "a second talk pays nothing");

            // ---- 16: malformed rows and the development command -------------------------------------------------------------
            Native950QuestProgress.set(p, KEY, 7, 0); probe.publish(p); f.drain();
            check(probe.status(p) == 1 && probe.journal(p).get(0).startsWith("This saved quest state is not supported") && Integer.valueOf(1).equals(f.varbits.get(12392)),
                    "a malformed row: in progress, never complete, published as the started value");
            check(Native950QuestDevCommand.run(p, new String[]{"100", "status"}).contains("MALFORMED"), "dev status reports the malformed row");
            check(Native950QuestDevCommand.run(p, new String[]{"soul's", "reset"}).contains("reset") && probe.stage(p) == 0, "dev reset by name");
            check(Native950QuestDevCommand.run(p, new String[]{"100", "set", "5", "3"}).contains("5/3") && probe.stage(p) == 5 && probe.flags(p) == 3, "dev set");
            check(Native950QuestDevCommand.run(p, new String[]{"a", "soul's", "bane", "complete"}).contains("staged complete") && probe.status(p) == 2, "dev complete stages completedState and runs the pipeline");
            f.button(859, 44, 1, -1, -1); inputs++;
            check(Native950QuestDevCommand.run(p, new String[]{"100", "tp"}).startsWith("Moving") && p.getNextWorldTile() != null, "dev tp moves to devTile");
            f.run(2);

            // ---- 17: ticks and isolation ---------------------------------------------------------------------------------------
            int world = probe.count("worldTick"), player = probe.count("playerTick");
            f.run(5);
            check(probe.count("worldTick") >= world + 5 && probe.count("playerTick") >= player + 5, "worldTick and playerTick run every tick");
            Map<String, Integer> failures = Native950QuestHooks.failures();
            for (String hook : new String[]{"handlesNpc", "visible", "examineNpc", "attackRefusal", "damage", "onNpcDeath", "acceptsItemOnNpc", "acceptsObject", "matches",
                    "examineObject", "acceptsItemOnObject", "handlesPair", "handlesItem", "handlesWorn", "equipRefusal", "groundVisible", "canTake", "afterMovement",
                    "onPlayerDeath", "handleButton", "spawns", "populateRegion", "worldTick", "playerTick", "publish"})
                check(failures.containsKey("Broken#" + BROKEN_KEY + "." + hook), "the broken module's " + hook + " was isolated: " + failures.keySet());
            check(Native950QuestRegistry.journal(p, BROKEN_KEY).equals(Collections.singletonList("This quest's journal is unavailable right now.")) && Native950QuestHooks.failures().containsKey("Broken#" + BROKEN_KEY + ".journal"),
                    "a throwing journal is isolated in the quest UI path");
            check(f.channel.isActive(), "no module failure closed the session (the relog's login publish included)");
            f.close(); f = null;

            // ---- 18: a real session: login, and logout BEFORE the checkpoint ---------------------------------------------------
            session(probe);
        } finally {
            if (f != null) { try { combat.detach(f.player); } catch (RuntimeException ignored) { } f.close(); }
            combat.clear();
            for (NPC n : new ArrayList<>(World.getNPCs())) if (n != null && probe.spawns().stream().anyMatch(s -> s.placed(n))) { Native950World.getInstance().removeAuthoredNpc(n); if (World.containsNPC(n)) World.removeNative950Npc(n); }
            for (NPC n : PLACED) { Native950World.getInstance().removeAuthoredNpc(n); if (World.containsNPC(n)) World.removeNative950Npc(n); }
            Native950QuestRegistry.unregisterTestModule(second); Native950QuestRegistry.unregisterTestModule(probe); Native950QuestRegistry.unregisterTestModule(broken);
        }
        legacy();
    }

    /** Pre-foundation arbitration at Rimmington: an object and an NPC Witch's Potion owns are never taken by a module. */
    private static void legacy() throws Exception {
        Probe probe = new Probe(); probe.place(merchant());
        Native950QuestRegistry.registerTestModule(probe);
        Native950QuestTestFixture f = null;
        try {
            WorldTile hettyTile = new WorldTile(2968, 3206, 0);
            World.getRegion(hettyTile.getRegionId(), true);
            Native950WitchsPotion.populateRegion(hettyTile.getRegionId());
            NPC hetty = null; for (NPC n : World.getNPCs()) if (n != null && n.getId() == HETTY) { hetty = n; PLACED.add(n); break; }
            check(hetty != null, "Hetty is placed by Witch's Potion");
            f = new Native950QuestTestFixture("qmod-legacy", new WorldTile(2946, 3250, 0));
            Player p = f.player;
            WorldObject onion = object(ONION, 2946, 3251, 2);
            probe.claimOnion = true;
            f.approach(onion); f.objectClick(onion, 2, ONION); inputs++; f.run(4);
            check(f.amount(ONION_ITEM) == 1 && probe.count("useObject") == 0, "an object option Witch's Potion owns stays with its own router line (the onion is picked)");
            probe.claimHetty = true; probe.topic = "Ask about the rift.";
            f.talk(hetty); inputs++;
            List<String> labels = Arrays.asList(menu(f));
            check(f.dialogue() == 1188 && labels.get(0).equals("Ask about the rift.") && labels.get(1).equals("Witch's Potion"), "a shared pre-foundation NPC: the chooser offers the old quest by name, got " + labels);
            f.choose(2); inputs++;
            check(p.getDialogueManager().getDialogue() instanceof Native950WitchsPotionDialogue, "choosing it runs Witch's Potion's own conversation");
            f.input.walking();
        } finally {
            if (f != null) f.close();
            for (NPC n : PLACED) { Native950World.getInstance().removeAuthoredNpc(n); if (World.containsNPC(n)) World.removeNative950Npc(n); }
            Native950QuestRegistry.unregisterTestModule(probe);
        }
    }

    /** Login through Native950Session.ready and logout through Native950Session.close with a real save store. */
    private static void session(Probe probe) throws Exception {
        Path directory = Files.createTempDirectory("950-quest-modules-");
        Native950SaveStore store = new Native950SaveStore(directory);
        String name = "qmod_session";
        final int[] seed = {41, 29, 17, 3};
        Native950Isaac outCipher = new Native950Isaac(seed);
        Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        EmbeddedChannel channel = new EmbeddedChannel(transport);
        Native950EntityFrames encoder = new Native950EntityFrames();
        Player player = Player.createNative950(name, new WorldTile(HOME), channel);
        World.addNative950Player(player, 1); Native950World.installVarpSink(player);
        Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
        Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
        Native950World.SceneConfig scene = new Native950World.SceneConfig(player.getX(), player.getY(), 0, 1, 5, 0, 0, 0);
        Native950Session session = new Native950Session(player, channel, transport, scene, new Native950Content(catalog, bank), store, store.load(name), null);
        session.initialAppearance(null);
        for (Native950Packets.Packet packet : encoder.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
        List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477), Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
        Native950World.mirrorBootstrapInterfaces(player, bootstrap); for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
        session.ready(encoder); drain(channel, outCipher);
        check(probe.logins.contains(name), "Native950Session.ready runs the quest modules' onLogin");
        check(!SAFE.matches(player), "the session starts away from the quest's safe tile");
        session.close(); encoder.release(player); channel.finishAndReleaseAll();
        check(probe.logouts.contains(name), "Native950Session.close runs the quest modules' onLogout");
        Native950Save saved = store.load(name);
        check(saved != null && saved.x() == SAFE.getX() && saved.y() == SAFE.getY() && saved.plane() == SAFE.getPlane(),
                "onLogout runs BEFORE the final checkpoint: the saved tile is the one the quest moved the player to (" + (saved == null ? "no save" : saved.x() + "," + saved.y()) + ")");
    }

    // ================================================================= helpers

    /** A routed merchant with a store and a Trade slot. */
    private static int merchant() {
        for (int id : Native950Shops.merchantIds()) if (Native950Shops.shopId(id) != -1 && Native950Shops.option(id) >= 1 && id != DONIE) return id;
        throw new AssertionError("no routed merchant");
    }
    private static NPC find(int id, WorldTile home) {
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && home.matches(n.getRespawnTile())) return n;
        throw new AssertionError("placed NPC " + id + " at " + home);
    }
    private static WorldObject object(int id, int x, int y, int slot) {
        WorldTile t = new WorldTile(x, y, 0); World.getRegion(t.getRegionId(), true);
        WorldObject o = World.getObjectWithSlot(t, slot); check(o != null && o.getId() == id, "map object " + id + " at " + t); return o;
    }
    private static int through(Native950QuestTestFixture f, int max) {
        int pages = 0;
        while (f.player.getDialogueManager().hasDialogue() && f.dialogue() != 1188 && pages < max) { f.cont(); inputs++; pages++; }
        return pages;
    }
    private static void finish(Native950QuestTestFixture f) {
        through(f, 40);
        if (f.player.getDialogueManager().hasDialogue() && f.dialogue() == 1188) { f.input.walking(); }
        check(!f.player.getDialogueManager().hasDialogue(), "conversation ends");
    }
    /** NPC option 6 (examine), client opcode 36. */
    private static void npcExamine(Native950QuestTestFixture f, NPC n) {
        f.approachNpc(n); f.npcClick(n, 6); inputs++;
    }
    /** Object option 6 (examine), client opcode 79. */
    private static void objectExamine(Native950QuestTestFixture f, WorldObject o) {
        f.objectClick(o, 6, o.getId()); inputs++;
    }
    /** The latest option menu's labels (RUNCLIENTSCRIPT 5589 {count, title, labels...}). */
    private static String[] menu(Native950QuestTestFixture f) {
        String[] out = new String[0];
        for (Native950QuestTestFixture.Frame fr : f.frames) {
            byte[] b = fr.body;
            if (fr.kind == ServerPacket.RUNCLIENTSCRIPT && b.length >= 5 && Native950QuestTestFixture.be(b, b.length - 4) == 5589) {
                Object[] args = scriptArgs(b); int count = (Integer) args[0]; out = new String[count];
                for (int i = 0; i < count; i++) out[i] = (String) args[2 + i];
            }
        }
        return out;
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
    private static void drain(EmbeddedChannel channel, Native950Isaac cipher) {
        channel.flush(); channel.runPendingTasks(); Object message;
        while ((message = channel.readOutbound()) != null) ReferenceCountUtil.release(message);
    }
}

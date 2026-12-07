package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/**
 * Round 7 stream {@code reach}: the live defects of 22 September, replayed through the production input
 * path. A real {@link Native950Session} decodes ISAAC-encrypted client packets - NPC options (opcodes
 * 60/92/27/107/13 by menu slot), object options (34/48/24/41/73), interface buttons (IF_BUTTON1..10) and
 * CLOSE_MODAL (5) - into {@link Native950Interactions}; world ticks run input then movement, and the
 * NPC_INFO / MESSAGE_GAME / IF_OPENSUB frames are taken off the encrypted channel and decoded.
 *
 * <p>Each NPC stands on the tile the live world gives it (the Varrock table's bankers at 3180,y behind
 * the booths at 3181,y; the Grand Exchange banker and clerk inside the Exchange desk; Hans where the
 * clue-step population puts him) and is created as the tables create theirs
 * ({@code NPC.createNative950Diagnostic}).</p>
 *
 * <ol>
 * <li>{@code bank}: from the Varrock West bank floor, "Bank" on banker 553 behind booth 782 - the player
 *     walks to the booth's front and the bank opens (IF_OPENSUB 517 at 1477:694).</li>
 * <li>{@code booth}: booth 782 "Bank" opens the bank; "Collect" answers with the collection box
 *     refusal; a preset saved and loaded through the real preset screen is then withdrawn again by
 *     "Load Last Preset from".</li>
 * <li>{@code banker}: the banker's "Talk to", "Collect" and "Load Last Preset from" across the booth.</li>
 * <li>{@code exchange}: the live index 727 - Grand Exchange clerk 24854 "Talk to" and "History" across the
 *     Exchange desk; Grand Exchange banker 3418 (live index 716) "Bank".</li>
 * <li>{@code legacy}: an NPC whose option only the legacy 910 handler serves (Rimmington's shop assistant 531,
 *     Talk to), behind its counter - the legacy RouteEvent now completes at the counter front.</li>
 * <li>{@code hans}: the live index 235 - Hans option 3 "Buy veteran capes" answers from Transcript:Hans.</li>
 * <li>{@code signpost}: object 69787 "South-west:" (Lumbridge Castle arm of the crossroads signpost).</li>
 * <li>{@code logs}: one NPC line with id, cache name and option label; one object line with the label.</li>
 * <li>{@code pins}: {@code Native950Bankers.verifyCacheBindings()} (reached by reflection).</li>
 * </ol>
 *
 * <p>The source uses only APIs that also exist at the baseline 1d5f4a1 (the new pins are reached by
 * reflection and the expected sentences are literals), so it compiles against the baseline classes and
 * FAILS there, phase by phase - see {@code reports/r7-reach-2026-09-22.md}. No listeners, no
 * authentication, no account files (the save store is a temporary directory).</p>
 */
public final class Native950ReachAcceptance {
    private static int checks, inputs, frames, ticks;
    private static final List<String> passes = new ArrayList<String>();
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    private static final int[] NPC_OPCODES = {60, 92, 27, 107, 13, 36};
    private static final int[] OBJECT_OPCODES = {34, 48, 24, 41, 73, 79};
    private static final int[] BUTTON_OPCODES = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};

    static final int BOOTH = 782, SIGNPOST_ARM = 69787, BANKER_VARROCK = 553, BANKER_GE = 3418, CLERK_GE = 24854, HANS = 0;
    static final String COLLECTION = "The Grand Exchange is not available yet, so there is nothing in your collection box";
    static final String WITHDRAWING = "Your preset is being withdrawn. Please see below for any issues whilst trying to load it...";
    static final int AXE = 1351;

    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "Usage: Native950ReachAcceptance <950-flat-cache-directory> [phases]");
        check(NativeCacheVerification.isEnforced(), "Cache pin enforcement must be ON");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final Path directory = Files.createTempDirectory("native950-r7-reach-");
        final List<String> phases = args.length > 1 ? Arrays.asList(args[1].split(","))
                : Arrays.asList("bank", "booth", "banker", "exchange", "legacy", "hans", "signpost", "logs", "pins");
        Native950World world = Native950World.getInstance();
        world.execute(() -> { run(directory, phases); return null; }).get(600, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        for (String line : passes) System.out.println(line);
        System.out.println("PASS reach: " + checks + " checks, " + inputs + " encrypted client inputs, " + frames
                + " decoded encrypted frames, " + ticks + " world ticks.");
        System.out.println("LIMIT: frames, routes and state are real; that the client draws the bank, the chatbox"
                + " page and the walk is only proven by a live client (LIVE TEST STEPS in the report).");
    }

    private static void run(Path directory, List<String> phases) throws Exception {
        check(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Acceptance needs a fresh isolated JVM");
        for (int region : new int[]{12597, 12598, 12850, 12341, 12342, 12853, 12854, 11826}) World.getRegion(region, true);
        if (phases.contains("bank")) varrockWestBank(directory);
        if (phases.contains("booth")) varrockWestBooth(directory);
        if (phases.contains("banker")) varrockWestBankerOptions(directory);
        if (phases.contains("exchange")) grandExchange(directory);
        if (phases.contains("legacy")) legacyCounter(directory);
        if (phases.contains("hans")) hansVeteranCapes(directory);
        if (phases.contains("signpost")) signpost(directory);
        if (phases.contains("logs")) logLines(directory);
        if (phases.contains("pins")) pins();
    }

    // ------------------------------------------------------------------ 1. banker across the booth

    static void varrockWestBank(Path directory) throws Exception {
        try (Fixture f = new Fixture("r7bank", new WorldTile(3185, 3440, 0), directory,
                new int[]{BANKER_VARROCK, 3180, 3444})) {
            NPC banker = f.npcs.get(0);
            check(f.boothAt(3181, 3444) != null, "Booth 782 must stand at 3181,3444 in the 950 map");
            f.clickNpc(banker, 1);
            check(f.waitFor(() -> f.input().snapshot().bankOpen, 20), "Bank on the Varrock West banker did not open the bank: "
                    + f.messages + " at " + f.player.getX() + "," + f.player.getY());
            check(f.player.getX() == 3182 && f.player.getY() == 3444, "The player must stand at the booth's front 3182,3444, not "
                    + f.player.getX() + "," + f.player.getY());
            check(f.opened517, "The client was not sent the bank mount (IF_OPENSUB 517 at 1477:694)");
            check(f.message("Bank opened") != null, "No 'Bank opened.' game message: " + f.messages);
            check(f.message("cannot reach") == null && f.message("not available") == null, "A refusal was sent: " + f.messages);
            // The open bank stays usable across the booth: a bank-screen action (save preset 1 on 517:119) passes the
            // "open bank in reach" gate, which now asks the counter rule for this banker.
            f.player.getInventory().items.set(0, new Item(AXE, 1));
            f.button(517, 119, 1, 2);
            check(f.message("Preset saved") != null && f.message("requires an open bank") == null,
                    "A bank action across the booth was refused: " + f.messages);
            passes.add("PASS bank: encrypted Bank (opcode 60) on banker 553 at 3180,3444 from the bank floor 3185,3440 -> walked to"
                    + " 3182,3444 (across booth 782), bank open, IF_OPENSUB 517 at 1477:694 on the wire; a bank-screen action"
                    + " (517:119 save) is accepted across the booth.");
        }
    }

    // ------------------------------------------------------------------ 2. the booth's own options

    static void varrockWestBooth(Path directory) throws Exception {
        try (Fixture f = new Fixture("r7booth", new WorldTile(3185, 3440, 0), directory,
                new int[]{BANKER_VARROCK, 3180, 3444})) {
            WorldObject booth = f.boothAt(3181, 3444);
            check(booth != null, "Booth 782 must stand at 3181,3444");
            f.player.getInventory().items.set(0, new Item(AXE, 1));
            f.player.getBank().bankTabs = new Item[][]{new Item[0]};
            f.player.getBank().setCurrentTab(0);
            f.clickObject(booth, 2);
            check(f.waitFor(() -> f.input().snapshot().bankOpen, 20), "Bank on booth 782 did not open the bank: " + f.messages);
            check(f.opened517, "The client was not sent the bank mount for the booth");
            check(f.message("not available yet") == null, "The booth answered 'not available yet': " + f.messages);
            // Save preset 1 through the real preset screen (517:119 slot 1, option 2), move the axe into the
            // bank, then load preset 1 through the same screen (option 1) - the "last preset" record.
            f.button(517, 119, 1, 2);
            check(f.message("Preset saved") != null, "The preset screen did not save preset 1: " + f.messages);
            f.player.getInventory().items.set(0, null);
            f.player.getBank().bankTabs = new Item[][]{new Item[]{new Item(AXE, 1)}};
            f.tick();
            f.button(517, 119, 1, 1);
            check(f.message("Preset 1 loaded") != null && f.player.getInventory().items.getNumberOf(AXE) == 1,
                    "The preset screen did not load preset 1: " + f.messages);
            f.closeModal();
            check(!f.input().snapshot().bankOpen, "CLOSE_MODAL did not close the bank");
            f.player.getInventory().items.set(0, null);
            f.player.getBank().bankTabs = new Item[][]{new Item[]{new Item(AXE, 1)}};
            f.tick();
            f.clickObject(booth, 3);
            f.tick();
            check(f.message(COLLECTION) != null, "Collect on the booth did not give the collection-box answer: " + f.messages);
            f.clickObject(booth, 4);
            f.waitFor(() -> f.player.getInventory().items.getNumberOf(AXE) == 1, 10);
            check(f.message(WITHDRAWING) != null, "Load Last Preset from did not say the RS3 line: " + f.messages);
            check(f.player.getInventory().items.getNumberOf(AXE) == 1, "Load Last Preset from did not withdraw the preset's axe: "
                    + f.messages);
            check(!f.input().snapshot().bankOpen, "Load Last Preset from must not open the bank");
            passes.add("PASS booth: booth 782 op2 Bank -> bank open (IF_OPENSUB 517); op3 Collect -> \"" + COLLECTION + ".\";"
                    + " a preset saved/loaded on 517:119 is withdrawn again by op4 \"Load Last Preset from\" (axe back in the backpack).");
        }
    }

    static void varrockWestBankerOptions(Path directory) throws Exception {
        try (Fixture f = new Fixture("r7banker", new WorldTile(3185, 3440, 0), directory,
                new int[]{BANKER_VARROCK, 3180, 3444})) {
            NPC banker = f.npcs.get(0);
            f.clickNpc(banker, 3);
            check(f.waitFor(() -> f.player.getDialogueManager().hasDialogue(), 20), "Talk to on the banker opened no dialogue: " + f.messages);
            check(f.wire("How may I help you"), "The banker's first page was not sent to the client");
            f.continueDialogue();
            check(f.wire("access my bank account"), "The banker's options were not sent to the client");
            f.response(1188, 8); // "I'd like to access my bank account, please."
            check(f.waitFor(() -> f.input().snapshot().bankOpen, 5), "The banker's 'access my bank account' answer did not open the bank: "
                    + f.messages);
            f.player.getInventory().items.set(0, new Item(AXE, 1));
            f.button(517, 119, 1, 2);
            check(f.message("Preset saved") != null && f.message("requires an open bank") == null,
                    "The bank the banker's dialogue opened was not bound to that banker: " + f.messages);
            f.closeModal();
            f.clickNpc(banker, 4);
            f.waitFor(() -> f.message(COLLECTION) != null, 20);
            check(f.message(COLLECTION) != null, "Collect on the banker did not give the collection-box answer: " + f.messages);
            f.clickNpc(banker, 5);
            f.waitFor(() -> f.message("no last preset") != null, 20);
            check(f.message("no last preset") != null, "Load Last Preset from with none loaded must say so: " + f.messages);
            passes.add("PASS banker: across booth 782, op3 Talk to opens the banker's dialogue (\"Good day, How may I help you?\" on the"
                    + " wire) whose \"access my bank account\" answer (1188:8) opens a bank bound to that banker; op4 Collect and op5"
                    + " Load Last Preset from answer instead of 'You cannot reach that NPC'.");
        }
    }

    // ------------------------------------------------------------------ 4. the Grand Exchange desk

    static void grandExchange(Path directory) throws Exception {
        try (Fixture f = new Fixture("r7exchange", new WorldTile(3165, 3481, 0), directory,
                new int[]{CLERK_GE, 3166, 3486, BANKER_GE, 3163, 3486})) {
            NPC clerk = f.npcs.get(0), banker = f.npcs.get(1);
            f.clickNpc(clerk, 3);
            f.waitFor(() -> f.player.getDialogueManager().hasDialogue(), 20);
            check(f.message("cannot reach") == null, "The Grand Exchange clerk was refused: " + f.messages);
            check(f.player.getX() == 3166 && f.player.getY() == 3484, "The player must stand at the desk's front 3166,3484, not "
                    + f.player.getX() + "," + f.player.getY());
            check(f.player.getDialogueManager().hasDialogue(), "Talk to on the clerk opened no dialogue: " + f.messages);
            f.closeModal();
            f.clickNpc(clerk, 4);
            f.waitFor(() -> f.message("offer history") != null, 20);
            check(f.message("offer history") != null, "History on the clerk gave no answer: " + f.messages);
            f.clickNpc(banker, 1);
            check(f.waitFor(() -> f.input().snapshot().bankOpen, 20), "Bank on the Grand Exchange banker did not open the bank: "
                    + f.messages + " at " + f.player.getX() + "," + f.player.getY());
            check(f.player.getX() == 3163 && f.player.getY() == 3484, "The player must stand at 3163,3484 for the GE banker, not "
                    + f.player.getX() + "," + f.player.getY());
            passes.add("PASS exchange: live index 727 (clerk 24854) Talk to from 3166,3484 across the desk opens the conversation, History"
                    + " answers; live index 716 (banker 3418) Bank from 3163,3484 opens the bank.");
        }
    }

    // ------------------------------------------------------------------ 4b. legacy handler behind a counter

    static void legacyCounter(Path directory) throws Exception {
        try (Fixture f = new Fixture("r7legacy", new WorldTile(2948, 3224, 0), directory, new int[]{531, 2948, 3219})) {
            NPC assistant = f.npcs.get(0);
            check("Talk to".equals(assistant.getNative950MenuOption(1)), "Shop assistant 531's option 1 is no longer Talk to");
            f.clickNpc(assistant, 1);
            f.waitFor(() -> f.player.getRouteEvent() == null && !f.player.hasWalkSteps(), 20);
            check(f.message("reach") == null, "The legacy handler refused the counter: " + f.messages + " at " + f.player.getX() + "," + f.player.getY());
            check(f.player.getX() == 2948 && f.player.getY() == 3221, "The player must stand at the counter front 2948,3221, not "
                    + f.player.getX() + "," + f.player.getY());
            check(f.player.getRouteEvent() == null, "The legacy RouteEvent never completed");
            passes.add("PASS legacy: Rimmington shop assistant 531 Talk to (a 910-handled option) from across its counter: the legacy"
                    + " RouteEvent completes at 2948,3221 with no \"You can't reach that.\"" + (f.player.getDialogueManager().hasDialogue()
                    ? " and its dialogue opens." : "."));
        }
    }

    // ------------------------------------------------------------------ 5. Hans

    static void hansVeteranCapes(Path directory) throws Exception {
        try (Fixture f = new Fixture("r7hans", new WorldTile(3223, 3222, 0), directory, new int[]{HANS, 3223, 3225})) {
            NPC hans = f.npcs.get(0);
            check("Buy veteran capes".equals(hans.getNative950MenuOption(3)), "Hans's option 3 is no longer Buy veteran capes");
            f.clickNpc(hans, 3);
            f.waitFor(() -> f.player.getDialogueManager().hasDialogue(), 20);
            check(f.message("not been ported") == null && f.message("not available") == null,
                    "Hans's Buy veteran capes still hits the diagnostic gate: " + f.messages);
            check(f.player.getDialogueManager().hasDialogue(), "Buy veteran capes opened no dialogue: " + f.messages);
            check(f.wire("Sadly you are not eligible for the five-year veteran cape"), "Hans's first line was not sent");
            f.continueDialogue();
            check(f.wire("It'll be longer than a year for you yet I'm afraid") || f.wire("within a year") || f.wire("Not long until"),
                    "Hans's second line was not sent");
            passes.add("PASS hans: live index 235 (Hans, clue-step placement) option 3 \"Buy veteran capes\" -> Transcript:Hans"
                    + " not-yet-eligible lines on the wire, no diagnostic-gate refusal.");
        }
    }

    // ------------------------------------------------------------------ 6. signpost

    static void signpost(Path directory) throws Exception {
        try (Fixture f = new Fixture("r7sign", new WorldTile(3234, 3220, 0), directory, new int[0])) {
            WorldObject arm = f.objectAt(SIGNPOST_ARM, 3236, 3223);
            check(arm != null, "Signpost arm 69787 must stand at 3236,3223");
            check("South-west:".equals(arm.getDefinitions().options[0]), "69787's option 1 is no longer South-west:");
            Tee tee = Tee.install();
            try {
                f.clickObject(arm, 1);
                f.waitFor(() -> tee.text().contains("Signpost read"), 20);
            } finally { tee.remove(); }
            check(f.message("not available") == null, "The signpost answered 'not available yet': " + f.messages);
            check(tee.text().contains("Signpost read") && tee.text().contains("South-west: Lumbridge Castle"),
                    "The signpost arm was not read: " + tee.text());
            passes.add("PASS signpost: object 69787 op1 \"South-west:\" at 3236,3223 -> walked to the sign and read (no refusal).");
        }
    }

    // ------------------------------------------------------------------ 7. log lines

    static void logLines(Path directory) throws Exception {
        try (Fixture f = new Fixture("r7logs", new WorldTile(3185, 3440, 0), directory, new int[]{BANKER_VARROCK, 3180, 3444})) {
            NPC banker = f.npcs.get(0);
            WorldObject booth = f.boothAt(3181, 3444);
            Tee tee = Tee.install();
            try {
                f.clickNpc(banker, 1);
                f.clickObject(booth, 2);
            } finally { tee.remove(); }
            String npcLine = "NPC action index=" + banker.getIndex() + " id=553 name=Banker option=1 (Bank)";
            String objectLine = "Object action id=782 option=2 (Bank) tile=3181,3444";
            check(tee.text().contains(npcLine), "Missing log line \"" + npcLine + "\" in:\n" + tee.text());
            check(tee.text().contains(objectLine), "Missing log line \"" + objectLine + "\" in:\n" + tee.text());
            int npcLines = 0; for (String line : tee.text().split("\n")) if (line.contains("NPC action index=")) npcLines++;
            check(npcLines == 1, "One NPC click must print exactly one NPC action line, got " + npcLines);
            passes.add("PASS logs: \"" + npcLine + "\" and \"" + objectLine + "\", one line per click.");
        }
    }

    static void pins() throws Exception {
        Class<?> owner;
        try { owner = Class.forName("com.rs.game.player.client.Native950Bankers"); }
        catch (ClassNotFoundException missing) { throw new AssertionError("Native950Bankers is missing"); }
        owner.getMethod("verifyCacheBindings").invoke(null);
        passes.add("PASS pins: resources/native950/reach-950.properties (booth 782, signpost arm 69787, bankers 553/2759/3418,"
                + " clerk 24854, Hans 0) match the 950 cache.");
    }

    // ------------------------------------------------------------------ fixture

    private static final class Frame { final ServerPacket kind; final byte[] body; Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; } }

    /** Captures System.out while still printing it. */
    private static final class Tee extends OutputStream {
        private final PrintStream original = System.out;
        private final ByteArrayOutputStream copy = new ByteArrayOutputStream();
        static Tee install() { Tee tee = new Tee(); System.setOut(new PrintStream(tee, true)); return tee; }
        void remove() { System.out.flush(); System.setOut(original); }
        @Override public void write(int b) { copy.write(b); original.write(b); }
        String text() { return new String(copy.toByteArray(), StandardCharsets.ISO_8859_1); }
    }

    static final class Fixture implements AutoCloseable {
        final int[] seed = {17, 3, 29, 5};
        final Native950Isaac clientCipher = new Native950Isaac(seed), cipher = new Native950Isaac(seed);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames entityFrames = new Native950EntityFrames();
        final List<Frame> output = new ArrayList<Frame>();
        final List<String> messages = new ArrayList<String>();
        final List<NPC> npcs = new ArrayList<NPC>();
        final Player player; final Native950Session session;
        boolean opened517;

        /** {@code placements}: id, x, y triples, each placed as the tables place theirs. */
        Fixture(String name, WorldTile start, Path directory, int[] placements) throws Exception {
            for (int i = 0; i + 2 < placements.length; i += 3) {
                WorldTile tile = new WorldTile(placements[i + 1], placements[i + 2], 0);
                World.getRegion(tile.getRegionId(), true);
                NPC npc = NPC.createNative950Diagnostic(placements[i], tile);
                World.addNative950Npc(npc); World.updateEntityRegion(npc);
                npcs.add(npc);
            }
            player = Player.createNative950(name, start, channel);
            player.setActive(true); player.setRunning(true);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950World.installVarpSink(player);
            Native950World.SceneConfig scene = new Native950World.SceneConfig(start.getX(), start.getY(), start.getPlane(), 1, 7, 0, 0, 0);
            Native950SaveStore store = new Native950SaveStore(directory);
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            session = new Native950Session(player, channel, transport, scene, new Native950Content(catalog, bankUi()), store, store.load(name), null);
            Native950NpcView view = new Native950NpcView(null, null);
            java.lang.reflect.Field sessionView = Native950Session.class.getDeclaredField("npcView");
            sessionView.setAccessible(true); sessionView.set(session, view);
            java.lang.reflect.Field sessionInput = Native950Session.class.getDeclaredField("interactions");
            sessionInput.setAccessible(true); interactions = (Native950Interactions) sessionInput.get(session);
            java.lang.reflect.Field inputView = Native950Interactions.class.getDeclaredField("npcView");
            inputView.setAccessible(true); inputView.set(interactions, view);
            session.initialAppearance(null);
            for (Native950Packets.Packet packet : entityFrames.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477),
                    Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
            Native950World.mirrorBootstrapInterfaces(player, bootstrap);
            for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
            session.ready(entityFrames); drain();
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            player.getCombatDefinitions().setAutoRetaliate(false);
            publish(); publish();
            output.clear(); messages.clear(); opened517 = false;
        }

        /** The real bank open/close recipe (Native950BankAcceptance.bankUi, verified live). */
        private static Native950Content.BankUi bankUi() {
            int[] deposits = new int[11], withdrawals = new int[11];
            for (int[] amounts : new int[][]{deposits, withdrawals}) {
                amounts[1] = 1; amounts[2] = 1; amounts[3] = 5; amounts[4] = 10; amounts[7] = Integer.MAX_VALUE;
            }
            List<Native950Packets.Packet> open = new ArrayList<Native950Packets.Packet>(Arrays.asList(
                    Native950Packets.varbitSmall(45141, 1), Native950Packets.varbitSmall(45158, 1),
                    Native950Packets.openSub(1477, 694, 517, false), Native950Packets.hideInterface(1477, 694, false)));
            open.addAll(Native950BankUi.openControls());
            return new Native950Content.BankUi(517, 201, 15, 317, 39, deposits, withdrawals, open,
                    Arrays.asList(Native950Packets.closeSub(1477, 694), Native950Packets.hideInterface(1477, 694, true)), 6);
        }

        private Native950Interactions interactions;
        Native950Interactions input() { return interactions; }

        WorldObject objectAt(int id, int x, int y) {
            for (int type = 0; type <= 22; type++) {
                WorldObject object = World.getObjectWithType(new WorldTile(x, y, 0), type);
                if (object != null && object.getId() == id) return object;
            }
            return null;
        }
        WorldObject boothAt(int x, int y) { return objectAt(BOOTH, x, y); }

        void clickNpc(NPC npc, int slot) {
            ByteBuf b = Unpooled.buffer(4);
            b.writeByte((NPC_OPCODES[slot - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(0); b.writeByte(npc.getIndex() >>> 8); b.writeByte(npc.getIndex() + 128);
            send(b);
        }
        void clickObject(WorldObject object, int option) {
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((OBJECT_OPCODES[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(object.getY() + 128); b.writeByte(object.getY() >>> 8); b.writeInt(object.getId());
            b.writeByte(object.getX() >>> 8); b.writeByte(object.getX() + 128); b.writeByte(0);
            send(b);
        }
        void button(int face, int component, int slot, int option) {
            int hash = (face << 16) | component;
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((BUTTON_OPCODES[option - 1] + clientCipher.getAsInt()) & 255); b.writeMedium(0xffffff);
            b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(slot);
            send(b);
        }
        void closeModal() {
            ByteBuf b = Unpooled.buffer(1); b.writeByte((5 + clientCipher.getAsInt()) & 255);
            send(b);
        }
        /** A chatbox response (opcode 101): 1184:15 is Continue on an NPC page, 1188:8/13/18/23/28 options 1-5. */
        void response(int face, int component) {
            ByteBuf b = Unpooled.buffer(7);
            b.writeByte((101 + clientCipher.getAsInt()) & 255); b.writeInt((face << 16) | component); b.writeByte(255); b.writeByte(127);
            send(b);
        }
        /** The chatbox's Continue on the NPC page (1184:15), the encrypted resume packet the client sends (opcode 101). */
        void continueDialogue() {
            check(player.getNative950Dialogues().interfaceId() == 1184, "Expected an NPC chat page, got "
                    + player.getNative950Dialogues().interfaceId());
            ByteBuf b = Unpooled.buffer(7);
            b.writeByte((101 + clientCipher.getAsInt()) & 255); b.writeInt((1184 << 16) | 15); b.writeByte(255); b.writeByte(127);
            send(b);
        }
        private void send(ByteBuf bytes) {
            channel.writeInbound(bytes); channel.runPendingTasks();
            long before = session.snapshot().actionsDrained;
            tick();
            check(session.snapshot().actionsDrained == before + 1, "The session did not decode exactly one encrypted input");
            inputs++;
        }
        void tick() {
            player.resetMasks(); for (NPC npc : npcs) npc.resetMasks();
            session.tickInput();
            session.tickMove();
            ticks++;
            publish();
        }
        boolean waitFor(BooleanSupplier condition, int maxTicks) {
            for (int t = 0; t < maxTicks && !condition.getAsBoolean(); t++) tick();
            return condition.getAsBoolean();
        }
        void publish() {
            List<Player> players = Collections.singletonList(player);
            entityFrames.beginFrames(players);
            session.tickFrame(entityFrames, npcs, players);
            session.tickEnd();
            drain();
        }
        String message(String needle) {
            for (String text : messages) if (text.contains(needle)) return text;
            return null;
        }
        /** True when any frame sent since the fixture began carried this text. */
        boolean wire(String text) {
            byte[] needle = text.getBytes(StandardCharsets.ISO_8859_1);
            for (Frame frame : output) outer: for (int i = 0; i + needle.length <= frame.body.length; i++) {
                for (int j = 0; j < needle.length; j++) if (frame.body[i + j] != needle[j]) continue outer;
                return true;
            }
            return false;
        }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "950 transport did not produce bytes"); ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    check(kind != null, "Unknown 950 opcode or cipher mismatch " + opcode);
                    int length = kind.size(); if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                    check(length >= 0 && length <= bytes.readableBytes(), "Invalid 950 frame length for " + kind);
                    byte[] body = new byte[length]; bytes.readBytes(body); output.add(new Frame(kind, body)); frames++;
                    if (kind == ServerPacket.MESSAGE_GAME) messages.add(gameMessageText(body));
                    if (kind == ServerPacket.IF_OPENSUB && body.length == 23) {
                        int interfaceId = ((body[16] - 128) & 255) | ((body[17] & 255) << 8);
                        int parent = ((body[0] & 255) << 24) | ((body[1] & 255) << 16) | ((body[2] & 255) << 8) | (body[3] & 255);
                        if (interfaceId == 517 && parent == ((1477 << 16) | 694)) opened517 = true;
                    }
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException(); check(channel.isActive() && transport.terminalFailure() == null, "950 transport disconnected or failed");
        }
        /** MESSAGE_GAME body (Native950Packets.gameMessage): type smart, int, flags byte, then the string. */
        static String gameMessageText(byte[] body) {
            int at = (body[0] & 0x80) != 0 ? 2 : 1;
            at += 4;
            int flags = body[at++] & 255;
            int end = at; while (end < body.length && body[end] != 0) end++;
            if ((flags & 1) != 0) { at = end + 1; end = at; while (end < body.length && body[end] != 0) end++; }
            return new String(body, at, Math.max(0, end - at), StandardCharsets.ISO_8859_1);
        }
        public void close() {
            session.close();
            entityFrames.release(player);
            if (World.getPlayers().get(player.getIndex()) == player) World.removeNative950Player(player);
            for (NPC npc : npcs) World.removeNative950Npc(npc);
            channel.finishAndReleaseAll();
        }
    }
}

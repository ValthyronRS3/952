package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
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
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Drives the whole backpack Destroy flow over the encrypted 950 wire against the real cache:
 * the click, the confirmation the client is sent, declining, confirming, destroying a whole
 * stack, and every way the request can go stale. Creates no listener, no account and no save.
 */
public final class Native950DestroyAcceptance {
    private static int frames;
    private Native950DestroyAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950DestroyAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must stay enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950DestroyPrompt.verify();
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty(), "Fresh isolated world required");
            cacheFixtures();
            try (Fixture owner = new Fixture("destroy-owner", 1)) {
                confirmationAppears(owner);
                decliningDestroysNothing(owner);
                onlyTheDialogueTransportAnswers(owner);
                confirmingRemovesExactlyTheClickedItem(owner);
                staleAndForgedRequestsDestroyNothing(owner);
                walkingAwayCancels(owner);
                closingTheChatboxCancels(owner);
                destroyAllRemovesEveryCopy(owner);
                destroyIsNotDrop(owner);
            }
            require(World.getPlayers().isEmpty(), "Ephemeral player was not cleaned up");
            return null;
        }).get(120, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        System.out.println("PASS: " + frames + " parsed encrypted 950 frames; backpack Destroy opens cache group 1183, "
                + "No destroys nothing, Yes removes exactly the clicked item, All removes every copy, and no path creates a floor item");
        System.out.println("LIMIT: validates the cache bindings, the authoritative container transaction, the emitted "
                + "arming frames and the wire composition. The answer is driven with the real client opcode 101 that "
                + "1183:6/7/8's native optionMask 1 / pauseText makes them submit; which of the two caption width "
                + "variants the client actually paints still needs the running client. No login, save, network "
                + "listener or authenticated account was used.");
    }

    /** The cache facts the flow rests on, asserted before any of it is exercised. */
    private static void cacheFixtures() {
        Native950ItemCatalog.Entry clue = Native950CacheItems.entry(2677);
        require(clue != null && "Destroy".equalsIgnoreCase(clue.option(5)) && !clue.stackable,
                "Actual 950 easy clue scroll Destroy fixture changed");
        require("This item cannot be reclaimed if destroyed.".equals(Native950InventoryDestroy.warning(2677)),
                "Item param 5417 for the easy clue scroll changed");
        require(Native950InventoryDestroy.warning(526) == null, "Ordinary bones must carry no destroy warning");
        Native950ItemCatalog.Entry bones = Native950CacheItems.entry(526);
        require(bones != null && "Drop".equalsIgnoreCase(bones.option(5)), "Actual 950 bones no longer have ordinary Drop");
        System.out.println("PASS: cache fixtures - 2677 \"" + clue.name + "\" Destroy at option 5, warning param 5417 present;"
                + " 526 keeps ordinary Drop");
    }

    private static void confirmationAppears(Fixture owner) {
        owner.giveClue(6, 1);
        owner.prepareInventoryTick();
        owner.buttonAt(6, 2677, 8);
        require(owner.player.getInventory().items.get(6) != null, "The click itself destroyed the item");
        require(owner.groundCount() == 0, "The click created a floor item");
        require(owner.openedSub(Native950DestroyPrompt.INTERFACE), "Confirm-destroy group 1183 was not attached to 1477:751");
        require(owner.player.getInterfaceManager().getInterfaceParentId(Native950DestroyPrompt.INTERFACE)
                == ((Native950DestroyPrompt.ROOT << 16) | Native950DestroyPrompt.HOST),
                "1183 was not registered on the dialogue-box host");
        String message = owner.text(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.MESSAGE);
        require(("Are you sure you want to destroy this item? This item cannot be reclaimed if destroyed.").equals(message),
                "Confirmation message was not composed from the fixed question and item param 5417: " + message);
        // Components 4 and 5 are the same origin at two widths: exactly one may carry the name or
        // the client paints it twice, overlapping. With All hidden the wide variant is the one.
        require("Clue scroll (easy)".equals(owner.text(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.CAPTION_WIDE)),
                "The wide caption must carry the item name while All is hidden");
        require("".equals(owner.text(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.CAPTION_NARROW)),
                "The unused caption width variant must be blanked, not drawn over the other one");
        require(!owner.hidden(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.CAPTION_WIDE)
                && owner.hidden(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.CAPTION_NARROW),
                "Exactly the unused caption width variant must be hidden");
        require(owner.hidden(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.ALL),
                "All was offered for a single item");
        require(!owner.hidden(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES)
                && !owner.hidden(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.NO),
                "Yes and No must be visible");
        // The frame the real client obeys. 1183:6/7/8 carry native optionMask 1 and a pauseText
        // and no menu op at all, so anything but bit 0 leaves them unclickable in the NXT client.
        int yes = owner.eventMask(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES);
        int no = owner.eventMask(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.NO);
        int all = owner.eventMask(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.ALL);
        require(yes == Native950DestroyPrompt.PAUSE_EVENTS && no == Native950DestroyPrompt.PAUSE_EVENTS,
                "Yes/No must be armed with the cache pause mask 1, not IF_BUTTON op1; got " + yes + "/" + no);
        require(all == Native950DestroyPrompt.NO_EVENTS,
                "A hidden All button must be disarmed, not left clickable; got " + all);
        System.out.println("PASS: Destroy on clue scroll 2677 opened 1183 with the composed warning, one caption, "
                + "Yes/No armed with pause mask 1 and All hidden and disarmed");
    }

    private static void decliningDestroysNothing(Fixture owner) {
        Item clue = owner.player.getInventory().items.get(6);
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.NO);
        require(owner.player.getInventory().items.get(6) == clue, "No destroyed the item");
        require(owner.groundCount() == 0, "No created a floor item");
        require(owner.closedSub(), "No did not close the confirmation");
        // A second answer to a box that is gone must do nothing at all.
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES);
        require(owner.player.getInventory().items.get(6) == clue, "A Yes after the box closed destroyed the item");
        System.out.println("PASS: No closed the confirmation and destroyed nothing; a later Yes was inert");
    }

    /**
     * The transport gap the first acceptance had: it clicked with an IF_BUTTON the real client can
     * never send for these components. An ordinary interface action on 1183 is stale or forged and
     * must cancel, and an old chatbox page must not be able to answer this box either.
     */
    private static void onlyTheDialogueTransportAnswers(Fixture owner) {
        owner.clearInventory();
        Item clue = owner.giveClue(11, 1);
        owner.prepareInventoryTick();
        owner.buttonAt(11, 2677, 8);
        require(owner.openedSub(Native950DestroyPrompt.INTERFACE), "Confirmation did not open for the transport check");
        owner.staticButton(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES);
        require(owner.player.getInventory().items.get(11) == clue, "A forged IF_BUTTON Yes destroyed the item");
        require(owner.closedSub(), "A forged IF_BUTTON left the confirmation open");
        require(owner.groundCount() == 0, "A forged IF_BUTTON created a floor item");

        // A dialogue click naming another chatbox group cancels and never answers this one.
        owner.prepareInventoryTick();
        owner.buttonAt(11, 2677, 8);
        owner.dialogueAnswer(1186, 8);
        require(owner.player.getInventory().items.get(11) == clue, "A stale 1186 continue answered the destroy box");
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES);
        require(owner.player.getInventory().items.get(11) == clue, "A Yes after the stale page destroyed the item");
        System.out.println("PASS: only the armed dialogue transport answers 1183; a forged IF_BUTTON and a stale "
                + "chatbox page each cancel and destroy nothing");
    }

    private static void confirmingRemovesExactlyTheClickedItem(Fixture owner) {
        owner.clearInventory();
        Item kept = owner.giveClue(2, 1), selected = owner.giveClue(17, 1);
        owner.prepareInventoryTick();
        owner.buttonAt(17, 2677, 8);
        require(owner.hidden(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.ALL) == false,
                "Two copies must offer All");
        // With All shown it is the narrow caption that carries the name; the wide one is blanked.
        require("Clue scroll (easy)".equals(owner.text(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.CAPTION_NARROW))
                && "".equals(owner.text(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.CAPTION_WIDE)),
                "While All is shown the narrow caption alone must carry the item name");
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES);
        require(owner.player.getInventory().items.get(2) == kept, "Yes destroyed the wrong slot");
        require(owner.player.getInventory().items.get(17) == null, "Yes did not destroy the clicked slot");
        require(selected != kept, "Fixture needs two distinct items");
        require(owner.groundCount() == 0, "Yes created a floor item");
        require(owner.count(ServerPacket.UPDATE_INV_FULL) > 0, "Yes did not republish the authoritative backpack");
        require(owner.closedSub(), "Yes did not close the confirmation");
        System.out.println("PASS: Yes removed exactly the clicked duplicate slot, republished the backpack and left no ground item");
    }

    private static void staleAndForgedRequestsDestroyNothing(Fixture owner) {
        owner.clearInventory();
        Item clue = owner.giveClue(4, 1);
        owner.prepareInventoryTick();
        owner.buttonAt(4, 2677, 8);
        require(owner.openedSub(Native950DestroyPrompt.INTERFACE), "Confirmation did not open for the stale case");
        // The slot is refilled with an equal but different item while the box is open.
        Item replacement = new Item(2677, 1);
        owner.player.getInventory().items.set(4, replacement);
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES);
        require(owner.player.getInventory().items.get(4) == replacement, "A replaced slot was destroyed anyway");
        require(clue != replacement, "Fixture needs two distinct items");

        // A forged answer naming a component that is not part of this box destroys nothing.
        owner.prepareInventoryTick();
        owner.buttonAt(4, 2677, 8);
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, 13);
        require(owner.player.getInventory().items.get(4) == replacement, "A forged component id destroyed the item");
        require(owner.closedSub(), "A forged component id left the confirmation open");

        // A forged All on a box that never offered it destroys nothing.
        owner.prepareInventoryTick();
        owner.buttonAt(4, 2677, 8);
        require(owner.hidden(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.ALL), "All must be hidden for one item");
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.ALL);
        require(owner.player.getInventory().items.get(4) == replacement, "A forged All destroyed the item");

        // A forged backpack slot that never held the claimed item never opens a box at all.
        owner.prepareInventoryTick();
        owner.buttonAt(9, 2677, 8);
        require(!owner.openedSub(Native950DestroyPrompt.INTERFACE), "An empty slot opened a confirmation");
        require(owner.player.getInventory().items.get(4) == replacement, "An empty-slot click destroyed another slot");
        require(owner.groundCount() == 0, "A refused Destroy created a floor item");
        System.out.println("PASS: replaced slot, forged component, forged All and forged slot each destroyed nothing");
    }

    private static void walkingAwayCancels(Fixture owner) {
        owner.clearInventory();
        Item clue = owner.giveClue(0, 1);
        owner.prepareInventoryTick();
        owner.buttonAt(0, 2677, 8);
        require(owner.openedSub(Native950DestroyPrompt.INTERFACE), "Confirmation did not open before walking");
        owner.player.addWalkSteps(owner.player.getX() + 2, owner.player.getY(), 5, true);
        owner.tickMovement(3);
        require(owner.closedSub(), "Walking away did not close the confirmation");
        require(owner.player.getInventory().items.get(0) == clue, "Walking away destroyed the item");
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES);
        require(owner.player.getInventory().items.get(0) == clue, "A Yes after walking away destroyed the item");
        require(owner.groundCount() == 0, "Cancelling created a floor item");
        System.out.println("PASS: walking away cancelled the confirmation and a later Yes was inert");
    }

    /** The client's own chatbox close reaches the session as a close-modal action. */
    private static void closingTheChatboxCancels(Fixture owner) {
        owner.clearInventory();
        Item clue = owner.giveClue(3, 1);
        owner.prepareInventoryTick();
        owner.buttonAt(3, 2677, 8);
        require(owner.openedSub(Native950DestroyPrompt.INTERFACE), "Confirmation did not open before the close");
        owner.closeModal();
        require(owner.player.getInventory().items.get(3) == clue, "Closing the interface destroyed the item");
        require(owner.player.getInterfaceManager().getInterfaceParentId(Native950DestroyPrompt.INTERFACE) == -1,
                "Closing the interface left 1183 registered");
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES);
        require(owner.player.getInventory().items.get(3) == clue, "A Yes after the close destroyed the item");
        require(owner.groundCount() == 0, "Closing the interface created a floor item");
        System.out.println("PASS: the client's chatbox close cancelled the confirmation and a later Yes was inert");
    }

    private static void destroyAllRemovesEveryCopy(Fixture owner) {
        owner.clearInventory();
        owner.giveClue(1, 1); owner.giveClue(5, 1); owner.giveClue(23, 1);
        Item bones = new Item(526, 1);
        owner.player.getInventory().items.set(24, bones);
        owner.prepareInventoryTick();
        owner.buttonAt(5, 2677, 8);
        require(!owner.hidden(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.ALL),
                "All was not offered for three copies");
        require(owner.eventMask(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.ALL)
                        == Native950DestroyPrompt.PAUSE_EVENTS,
                "An offered All must be armed with the cache pause mask 1");
        owner.dialogueAnswer(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.ALL);
        for (int slot : new int[] {1, 5, 23})
            require(owner.player.getInventory().items.get(slot) == null, "All left a copy in slot " + slot);
        require(owner.player.getInventory().items.get(24) == bones, "All destroyed an unrelated item");
        require(owner.groundCount() == 0, "All created a floor item");
        System.out.println("PASS: All removed every copy carried and nothing else, with no ground item");
    }

    /** The guarantee the port has always held: Destroy and Drop never share a transaction. */
    private static void destroyIsNotDrop(Fixture owner) {
        owner.clearInventory();
        Item clue = owner.giveClue(6, 1);
        owner.prepareInventoryTick();
        Native950InventoryDrop.Result refused = Native950InventoryDrop.drop(owner.player, owner.containers(), 6, 2677);
        require(refused.moved == 0 && refused.groundItem == null, "The Drop transaction accepted a Destroy item");
        require(owner.player.getInventory().items.get(6) == clue, "The refused Drop consumed the item");
        require(owner.groundCount() == 0, "The refused Drop created a floor item");
        // And an ordinary Drop item still drops, so the Destroy branch did not capture it.
        owner.player.getInventory().items.set(7, new Item(526, 1));
        owner.prepareInventoryTick();
        owner.buttonAt(7, 526, 8);
        require(owner.player.getInventory().items.get(7) == null, "Ordinary Drop stopped working");
        require(owner.groundCount() == 1, "Ordinary Drop did not create exactly one floor item");
        require(!owner.openedSub(Native950DestroyPrompt.INTERFACE), "Ordinary Drop opened the confirm-destroy box");
        System.out.println("PASS: Drop still refuses a Destroy item, and ordinary Drop is untouched by the new branch");
    }

    // -------------------------------------------------------------------------------------

    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport =
                new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950GroundItemsView view = new Native950GroundItemsView(Thread.currentThread(), packet -> channel.write(packet));
        final List<Frame> output = new ArrayList<Frame>();
        final Player player;
        final Native950Interactions input;

        Fixture(String name, int index) {
            player = Player.createNative950(name, new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(false); Native950World.installVarpSink(player);
            World.addNative950Player(player, index); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog =
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39,
                    new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            input.attachGroundItems(view);
            clearInventory();
            // A real session publishes the authoritative backpack once before the player can click;
            // without it the session has nothing to compare a change against and never republishes.
            input.bootstrap();
            drain(); output.clear();
        }

        Native950Containers containers() { return Native950Skilling.containers(player); }

        Item giveClue(int slot, int amount) {
            Item clue = new Item(2677, amount);
            player.getInventory().items.set(slot, clue);
            return clue;
        }
        void clearInventory() { for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null); }
        void prepareInventoryTick() { input.beginTick(); drain(); input.beginTick(); drain(); output.clear(); }

        /** A backpack operation, exactly as Native950RewardsAcceptance composes it. */
        void buttonAt(int slot, int id, int operation) {
            send(operation, (1473 << 16) | 5, slot, id);
        }
        /** An ordinary IF_BUTTON op1 on a static component - the transport 1183 does NOT use. */
        void staticButton(int interfaceId, int component) {
            send(1, (interfaceId << 16) | component, 0xffff, 0xffffff);
        }

        /**
         * The real transport: a cache pause button (native optionMask 1, pauseText) submits client
         * opcode 101 carrying the component hash big-endian and the 65535 slot sentinel, exactly
         * as {@code Native950ProductionUiAcceptance} drives 1370:30. Nothing here is simulated at
         * the action level; the bytes go through the encrypted transport and the real decoder.
         */
        void dialogueAnswer(int interfaceId, int component) {
            output.clear();
            ByteBuf bytes = Unpooled.buffer(7);
            bytes.writeByte((101 + clientCipher.getAsInt()) & 255);
            bytes.writeInt((interfaceId << 16) | component);
            bytes.writeByte(255); bytes.writeByte(127);
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(action -> {
                require(action instanceof Native950Actions.DialogueClickAction,
                        "Wire did not decode opcode 101 to a DialogueClickAction");
                Native950Actions.DialogueClickAction click = (Native950Actions.DialogueClickAction) action;
                require(click.interfaceId() == interfaceId && click.componentId() == component && click.slot() == -1,
                        "Decoded dialogue click did not name the clicked static component");
                input.handle(action);
            }) == 1, "Encrypted 950 dialogue click did not reach the interaction router");
            drain();
        }
        private void send(int operation, int hash, int slot, int id) {
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
            require(operation >= 1 && operation <= opcodes.length, "Invalid interface operation fixture");
            output.clear();
            ByteBuf bytes = Unpooled.buffer(10);
            bytes.writeByte((opcodes[operation - 1] + clientCipher.getAsInt()) & 255);
            bytes.writeMedium(id);
            bytes.writeByte(hash >>> 16); bytes.writeByte(hash >>> 24); bytes.writeByte(hash); bytes.writeByte(hash >>> 8);
            bytes.writeShort(slot);
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(action -> {
                require(action instanceof Native950Actions.InterfaceAction, "Wire did not decode to InterfaceAction");
                input.handle(action);
            }) == 1, "Encrypted 950 interface operation did not reach the interaction router");
            drain();
        }

        /** Client opcode 5: the player closed the modal chatbox themselves. */
        void closeModal() {
            output.clear();
            ByteBuf bytes = Unpooled.buffer(1);
            bytes.writeByte((5 + clientCipher.getAsInt()) & 255);
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "Encrypted 950 close-modal did not reach the router");
            drain();
        }

        void tickMovement(int ticks) {
            for (int i = 0; i < ticks; i++) { player.processMovement(); input.afterMovement(); player.resetMasks(); }
            drain();
        }

        /** IF_OPENSUB carrying (parent<<16|component) then the opened group id. */
        boolean openedSub(int interfaceId) {
            for (Frame frame : output) {
                if (frame.kind != ServerPacket.IF_OPENSUB || frame.body.length < 23) continue;
                if (((frame.body[17] & 255) << 8 | ((frame.body[16] - 128) & 255)) == interfaceId) return true;
            }
            return false;
        }
        boolean closedSub() {
            for (Frame frame : output) if (frame.kind == ServerPacket.IF_CLOSESUB) return true;
            return false;
        }
        /** IF_SETTEXT: a plain big-endian hash then a terminated CP1252 string. */
        String text(int interfaceId, int component) {
            int hash = (interfaceId << 16) | component;
            for (int i = output.size() - 1; i >= 0; i--) {
                Frame frame = output.get(i);
                if (frame.kind != ServerPacket.IF_SETTEXT || frame.body.length < 5) continue;
                byte[] b = frame.body;
                int written = ((b[0] & 255) << 24) | ((b[1] & 255) << 16) | ((b[2] & 255) << 8) | (b[3] & 255);
                if (written != hash) continue;
                int end = 4;
                while (end < b.length && b[end] != 0) end++;
                return new String(b, 4, end - 4, Charset.forName("windows-1252"));
            }
            return null;
        }
        /** IF_SETHIDE: the hash under the intv1 permutation, then the plain flag. */
        boolean hidden(int interfaceId, int component) {
            int hash = (interfaceId << 16) | component;
            for (int i = output.size() - 1; i >= 0; i--) {
                Frame frame = output.get(i);
                if (frame.kind != ServerPacket.IF_SETHIDE || frame.body.length != 5) continue;
                byte[] b = frame.body;
                int written = ((b[2] & 255) << 24) | ((b[3] & 255) << 16) | ((b[0] & 255) << 8) | (b[1] & 255);
                if (written == hash) return b[4] != 0;
            }
            throw new AssertionError("No IF_SETHIDE was sent for " + interfaceId + ":" + component);
        }
        /**
         * The event mask the client was actually handed for one component, decoded out of the
         * emitted IF_SETEVENTS frame: the mask under the intv1 permutation first, the parent hash
         * (intle) last. -1 means the component was never armed at all. This is the frame the real
         * client obeys, so asserting on it is what the earlier simulated-click acceptance missed.
         */
        int eventMask(int interfaceId, int component) {
            int hash = (interfaceId << 16) | component;
            for (int i = output.size() - 1; i >= 0; i--) {
                Frame frame = output.get(i);
                if (frame.kind != ServerPacket.IF_SETEVENTS || frame.body.length != 12) continue;
                byte[] b = frame.body;
                int written = (b[8] & 255) | ((b[9] & 255) << 8) | ((b[10] & 255) << 16) | ((b[11] & 255) << 24);
                if (written != hash) continue;
                return ((b[0] & 255) << 8) | (b[1] & 255) | ((b[2] & 255) << 24) | ((b[3] & 255) << 16);
            }
            return -1;
        }
        int groundCount() {
            int count = 0;
            for (FloorItem item : World.getRegion(player.getRegionId()).getGroundItemsSafe())
                if (item.isNative950() && player.getUsername().equals(item.getOwner())) count++;
            return count;
        }
        int count(ServerPacket kind) { int n = 0; for (Frame frame : output) if (frame.kind == kind) n++; return n; }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "950 transport did not produce bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unknown 950 opcode/cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(), "Invalid 950 frame length for " + kind);
                    byte[] body = new byte[length];
                    bytes.readBytes(body); output.add(new Frame(kind, body)); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null, "950 transport disconnected");
        }

        public void close() {
            World.getRegion(player.getRegionId()).getGroundItemsSafe()
                    .removeIf(item -> item.isNative950() && player.getUsername().equals(item.getOwner()));
            input.close(); World.removeNative950Player(player); channel.finishAndReleaseAll();
        }
    }

    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * The reported live bug: "when I trade a shop keeper and then click away my character faces the
 * shop keeper the whole time they are walking away."
 *
 * <p>A real encrypted Trade click on a real routed merchant, then a real encrypted ground click,
 * with the player update block decoded off the wire on every tick. The face-entity mask is read
 * back from the encrypted {@code PLAYER_INFO} frame against bytes this program builds itself from
 * the documented 950 contract (block 0x80, medium little-endian, {@code 0x01<<16 | npcIndex} for an
 * NPC and {@code 0xFFFFFF} to clear), not from the encoder that produced it.
 *
 * <p>Before the fix this program fails on its first walking tick: the shop locked the face entity
 * and nothing ever cleared it, so no clear mask is ever emitted and
 * {@code Entity.processMovement} keeps re-aiming the model at the merchant for the whole walk.
 */
public final class Native950ShopFacingAcceptance {

    /** Lumbridge's general-store shopkeeper: a routed batch-2 merchant with a real Trade slot. */
    static final int SHOPKEEPER = 520;

    static int checks, inputs, frames, ticks;

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        check(args.length == 1, "Usage: Native950ShopFacingAcceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        System.setProperty(Native950SpawnScope.PROPERTY, "0");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Shops.verifyCacheBindings();
        final Native950World world = Native950World.getInstance();
        world.execute(() -> {
            ShopsDataParser.init();
            try (Fixture f = new Fixture(world)) { f.tradeThenWalkAway(); }
            try (Fixture f = new Fixture(world)) { f.closingTheWindowKeepsFacingUntilTheNextStep(); }
            try (Fixture f = new Fixture(world)) { f.merchantDespawnEndsTheLock(); }
            try (Fixture f = new Fixture(world)) { f.logoutReleasesTheLock(); }
            return null;
        }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS native shop facing: " + checks + " checks, " + inputs
                + " real ISAAC inputs, " + frames + " decoded frames over " + ticks + " ticks;"
                + " the Trade click locks the merchant's face-entity mask, the first walking tick emits the clear"
                + " mask and no later frame re-locks it, the window's X leaves the facing until the next step,"
                + " a despawned merchant and a logout both end the lock.");
    }

    /** The 950 face-entity block as this program derives it: mask 0x80 then medium little-endian. */
    static byte[] faceBlock(int encoded) {
        return new byte[]{(byte) Native950PlayerMasks.FACE_ENTITY, (byte) encoded,
                (byte) (encoded >>> 8), (byte) (encoded >>> 16)};
    }

    static byte[] facesNpc(int npcIndex) { return faceBlock(0x010000 | npcIndex); }

    static byte[] facesNothing() { return faceBlock(0xFFFFFF); }

    static boolean contains(byte[] body, byte[] want) {
        if (body == null || want.length > body.length) return false;
        for (int at = 0; at + want.length <= body.length; at++) {
            boolean hit = true;
            for (int i = 0; i < want.length && hit; i++) if (body[at + i] != want[i]) hit = false;
            if (hit) return true;
        }
        return false;
    }

    static final class Fixture implements AutoCloseable {
        final Native950World world;
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), serverCipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport =
                new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames entities = new Native950EntityFrames();
        final Native950NpcView npcs = new Native950NpcView(null, null);
        final Player player = Player.createNative950("shopfacing", new WorldTile(3217, 3258, 0), channel);
        final Native950Interactions input;
        /** Every PLAYER_INFO body decoded during the most recent tick. */
        final List<byte[]> playerInfo = new ArrayList<byte[]>();
        NPC merchant;

        Fixture(Native950World world) {
            this.world = world;
            player.setActive(true);
            player.setRun(false);
            Native950World.installVarpSink(player);
            World.addNative950Player(player, 1);
            World.updateEntityRegion(player);
            player.loadMapRegions();
            player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog =
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39,
                    new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, npcs);
            input.bootstrap();
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            player.setHitpoints(player.getMaxHitpoints());
            player.getAppearence().generateAppearenceData();
            merchant = NPC.createNative950Diagnostic(SHOPKEEPER, new WorldTile(3218, 3258, 0));
            world.addDiagnosticNpc(merchant);
            Native950World.SceneConfig scene =
                    new Native950World.SceneConfig(player.getX(), player.getY(), 0, 1, 7, 0, 0, 0);
            for (Native950Packets.Packet packet : entities.admit(player, scene, Collections.singletonList(player)))
                channel.write(packet);
            drain();
            tick();
            tick();
            check(npcs.canInteract(player, merchant.getIndex()), "merchant published into the native viewport");
        }

        // ------------------------------------------------------------------ the reported bug

        void tradeThenWalkAway() {
            ShopViewer shop = trade();
            check(player.getLastFaceEntity() == merchant.getClientIndex(), "Trade locks the player's face entity");
            check(Native950FaceLock.held(player), "the shop's face-entity lock is recorded");
            check(Native950ShopTransactions.bound(player), "the merchant is bound to the open shop");
            check(facedNpcThisTick(), "the Trade tick's PLAYER_INFO carries the merchant face-entity mask");

            // Standing at the counter: the lock stays, and the mask is not resent every tick.
            for (int i = 0; i < 3; i++) {
                tick();
                check(!facedNpcThisTick() && !clearedThisTick(), "a standing tick re-sends no face-entity mask");
                check(player.getLastFaceEntity() == merchant.getClientIndex(), "standing still keeps the facing");
            }

            // The player clicks away. This is the live report.
            WorldTile away = walkTarget(6);
            walk(away);
            check(player.hasWalkSteps(), "the encrypted ground click queued real walk steps");
            tick();
            check(player.getX() != 3217 || player.getY() != 3258, "the first walking tick actually moved the player");
            check(clearedThisTick(), "the first walking tick emits the face-entity CLEAR mask");
            check(player.getLastFaceEntity() == -1, "the engine stops re-aiming at the merchant");
            check(!Native950FaceLock.held(player), "the lock is forgotten once it is released");
            check(shop == Native950ShopUi.viewing(player), "walking away did not have to close the shop to fix the facing");

            int steps = 0;
            while (player.hasWalkSteps() && steps++ < 30) {
                tick();
                check(!facedNpcThisTick(), "a later walking tick re-locked the merchant's face entity");
                check(player.getLastFaceEntity() == -1, "a stale callback re-aimed the model during the walk");
            }
            check(steps > 1, "the walk covered more than one tick");
            check(player.getX() == away.getX() && player.getY() == away.getY(), "the walk reached its destination");
            System.out.println("PASS: Trade -> face-entity locked on the wire -> ground click -> clear mask on the first"
                    + " moving tick -> " + steps + " further walking ticks with no re-lock");
        }

        // ------------------------------------------------- the X, and the merchant-unbind counterpart

        void closingTheWindowKeepsFacingUntilTheNextStep() {
            ShopViewer shop = trade();
            check(Native950ShopTransactions.available(player, shop), "the trade context is live while the shop is open");
            player.closeInterfaces();
            tick();
            check(Native950ShopUi.viewing(player) == null, "the shop screen closed");
            check(!Native950ShopTransactions.available(player, shop) && !Native950ShopTransactions.bound(player),
                    "the close event unbound the merchant and dropped the trade context");
            // Retail keeps the player looking at the NPC after the window goes away; the lock ends
            // when they move, not when the screen does.
            check(player.getLastFaceEntity() == merchant.getClientIndex() && Native950FaceLock.held(player),
                    "closing the window while standing still keeps the facing");
            check(!clearedThisTick(), "closing the window does not snap the model round");
            walk(walkTarget(4));
            tick();
            check(clearedThisTick() && player.getLastFaceEntity() == -1,
                    "the first step after the window closed clears the facing");
            System.out.println("PASS: the X unbinds the merchant and drops the trade context; the facing outlives the"
                    + " window and ends on the next step");
        }

        // ------------------------------------------------------------------ the merchant goes away

        void merchantDespawnEndsTheLock() {
            trade();
            check(player.getLastFaceEntity() == merchant.getClientIndex(), "Trade locks the face entity");
            world.clearNativeNpcs();
            tick();
            check(clearedThisTick() && player.getLastFaceEntity() == -1 && !Native950FaceLock.held(player),
                    "a despawned merchant ends the lock without the player moving");
            System.out.println("PASS: a merchant that leaves the world ends the face-entity lock");
        }

        // ------------------------------------------------------------------ logout

        void logoutReleasesTheLock() {
            trade();
            check(player.getLastFaceEntity() == merchant.getClientIndex(), "Trade locks the face entity");
            input.close();
            check(player.getLastFaceEntity() == -1 && !Native950FaceLock.held(player),
                    "the session teardown released the face-entity lock");
            System.out.println("PASS: logout releases the face-entity lock");
        }

        // ------------------------------------------------------------------ helpers

        /** A real encrypted click on the merchant's real shop menu slot; returns the opened store. */
        ShopViewer trade() {
            int option = Native950Shops.option(SHOPKEEPER);
            check(option >= 1, "the cached shopkeeper still carries a shop option");
            int[] codes = {60, 92, 27, 107, 13};
            ByteBuf b = Unpooled.buffer(4);
            b.writeByte((codes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(0);
            b.writeByte(merchant.getIndex() >>> 8);
            b.writeByte(merchant.getIndex() + 128);
            send(b);
            tick();
            ShopViewer shop = Native950ShopUi.viewing(player);
            check(shop != null, "the encrypted Trade click opened the merchant's store");
            return shop;
        }

        /**
         * A real encrypted ground click (opcode 88), decoded by the transport and applied through
         * the steps {@code Native950Session.route(WalkRequest)} runs; the fixture has no session,
         * so those steps are performed here against the decoded request rather than re-derived.
         */
        void walk(WorldTile destination) {
            ByteBuf b = Unpooled.buffer(5);
            b.writeByte((88 + clientCipher.getAsInt()) & 255);
            b.writeShort(destination.getY());
            b.writeByte(128);
            b.writeByte((destination.getX() & 255) + 128);
            b.writeByte(destination.getX() >>> 8);
            channel.writeInbound(b);
            channel.runPendingTasks();
            check(transport.drainActions(action -> {
                check(action instanceof Native950Actions.WalkRequest, "the ground click decoded as a walk request");
                Native950Actions.WalkRequest request = (Native950Actions.WalkRequest) action;
                check(request.x() == destination.getX() && request.y() == destination.getY(),
                        "the decoded walk names the clicked tile");
                input.walking();
                player.resetWalkSteps();
                int count = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(),
                        player.getPlane(), player.getSize(), new FixedTileStrategy(request.x(), request.y()), true);
                check(count > 0, "the clicked tile is walkable from the counter");
                int[] pathX = RouteFinder.getLastPathBufferX(), pathY = RouteFinder.getLastPathBufferY();
                int remaining = 128;
                for (int step = count - 1; step >= 0 && remaining > 0; step--) {
                    if (!player.addWalkSteps(pathX[step], pathY[step], remaining, true)) break;
                    remaining = 128 - player.getWalkSteps().size();
                }
            }) == 1, "one walk action crossed the encrypted transport");
            inputs++;
            drain();
        }

        /** A reachable tile roughly {@code distance} tiles from the counter. */
        WorldTile walkTarget(int distance) {
            for (int dx = -distance; dx <= distance; dx++) for (int dy = -distance; dy <= distance; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != distance) continue;
                int x = player.getX() + dx, y = player.getY() + dy;
                if (!World.isFloorFree(player.getPlane(), x, y)) continue;
                int count = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(),
                        player.getPlane(), player.getSize(), new FixedTileStrategy(x, y), true);
                if (count > 1 && !RouteFinder.lastIsAlternative()) return new WorldTile(x, y, player.getPlane());
            }
            throw new AssertionError("No reachable walk-away tile at distance " + distance);
        }

        boolean facedNpcThisTick() {
            byte[] want = facesNpc(merchant.getIndex());
            for (byte[] body : playerInfo) if (contains(body, want)) return true;
            return false;
        }

        boolean clearedThisTick() {
            byte[] want = facesNothing();
            for (byte[] body : playerInfo) if (contains(body, want)) return true;
            return false;
        }

        void send(ByteBuf bytes) {
            channel.writeInbound(bytes);
            channel.runPendingTasks();
            check(transport.drainActions(input::handle) == 1, "one action crossed the encrypted transport");
            inputs++;
            drain();
        }

        void tick() {
            ticks++;
            int x = player.getX(), y = player.getY(), plane = player.getPlane();
            WorldTasksManager.processTasks();
            input.beginTick();
            player.processEntity();
            player.processEntityUpdate();
            input.afterMovement();
            playerInfo.clear();
            entities.beginFrames(Collections.singletonList(player));
            entities.encode(new Native950Frames.Frame(player, channel, Collections.singletonList(player),
                    new ArrayList<NPC>(world.nativeNpcs()), npcs, false, 7, x, y, plane));
            channel.write(Native950Packets.tickEnd());
            drain();
            player.resetMasks();
            for (NPC npc : world.nativeNpcs()) npc.resetMasks();
        }

        void drain() {
            channel.flush();
            channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "the transport emitted bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - serverCipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - serverCipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    check(kind != null, "known 950 opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    check(length >= 0 && length <= bytes.readableBytes(), "valid 950 frame length for " + kind);
                    if (kind == ServerPacket.PLAYER_INFO) {
                        byte[] body = new byte[length];
                        bytes.getBytes(bytes.readerIndex(), body);
                        playerInfo.add(body);
                    }
                    bytes.skipBytes(length);
                    frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            check(channel.isActive() && transport.terminalFailure() == null, "the 950 transport stayed up");
        }

        public void close() {
            input.close();
            entities.release(player);
            npcs.close();
            player.closeInterfaces();
            World.removeNative950Player(player);
            world.clearNativeNpcs();
            channel.finishAndReleaseAll();
        }
    }
}

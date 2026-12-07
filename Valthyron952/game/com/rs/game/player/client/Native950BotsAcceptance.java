package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Actions;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Isolated real-cache acceptance: no listening sockets, player saves or legacy launcher. */
public final class Native950BotsAcceptance {
    private static int checks;
    private static Native950BotApi escapedApi;
    private static void check(boolean condition, String message) {
        checks++; if (!condition) throw new AssertionError(message);
    }
    private static void refuses(Runnable action, String message) {
        boolean refused = false;
        try { action.run(); } catch (IllegalArgumentException | IllegalStateException expected) { refused = true; }
        check(refused, message);
    }
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950BotsAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> { world.manualTicksForTest(true); return null; }).get(30, TimeUnit.SECONDS);
        world.execute(() -> { run(world); return null; }).get(180, TimeUnit.SECONDS);
        refuses(() -> world.bots().snapshots(), "off-thread registry access is refused");
        refuses(() -> escapedApi.player(), "off-thread Player access is refused");
        System.out.println("PASS Native950BotsAcceptance: " + checks + " checks; native lifecycle, scripts, movement, containers, visibility, chat, slots and cleanup");
    }
    private static void run(Native950World world) {
        Native950Bots bots = world.bots();
        check(World.getPlayers().isEmpty(), "fresh isolated world");
        check(world.reserve("BOT-test") == 0, "human admission cannot take bot namespace");
        refuses(() -> Native950Bots.username("toolongkey"), "name length is bounded for 950 appearance");
        refuses(() -> Native950Bots.username("a b"), "bot keys are unambiguous");
        for (String command : new String[]{"spawnbot", "spawnidlebot", "spawnironbot", "clearlumbridgebots",
                "gebots", "scfill", "swfill", "scfillbots", "swfillbots", "spawnscbot", "spawnswbot"})
            check(Native950BotCommands.isLegacyCommand(";; " + command.toUpperCase() + " 5"), "legacy route blocked: " + command);
        check(!Native950BotCommands.isLegacyCommand(";;bots spawn test"), "native command remains available");
        check(Native950DevelopmentCommands.isCommand(";;bots count"), "native controls use development gate");
        WorldTile tile = clearTile(3222, 3222);
        int[] starts = {0}, pulses = {0}, stops = {0}, moves = {0};
        Native950BotScript script = new Native950BotScript() {
            @Override protected void onStart() { starts[0]++; escapedApi = api(); }
            @Override protected void onTick() { pulses[0]++; delay(2); }
            @Override protected void afterMovement() { moves[0]++; }
            @Override protected void onStop(Native950Bots.StopReason reason) { check(api().player().isNative950(), "stop callback can release actor resources"); stops[0]++; }
        };
        long first = bots.spawn("first", tile, script);
        long second = bots.spawn("second", tile, Native950BotScript.idle());
        Player p = escapedApi.player();
        int firstSlot = p.getIndex();
        check(starts[0] == 1 && bots.count() == 2 && world.reservedSlots() == 2, "spawn registers exactly once");
        check(p.isBot() && p.isNative950() && p.isRunning(), "bot is a visible native actor");
        check(world.frames().viewport(p) == null, "bot owns no viewer viewport");
        check(world.isOnline("BOT-FIRST"), "bot participates in shared identity admission");
        world.release(firstSlot); world.release(firstSlot, p.getUsername());
        check(world.reservedSlots() == 2, "login failure releases cannot free bot-owned slots");
        refuses(() -> bots.spawn("first", tile, Native950BotScript.idle()), "duplicate bot name refused");
        refuses(() -> bots.spawn("reuse", tile, script), "one script instance cannot control two bots");
        check(bots.count() == 2 && world.reservedSlots() == 2 && stops[0] == 0, "reuse rejection preserves original and rolls back new slot");
        int[] failedStops = {0};
        refuses(() -> bots.spawn("badstart", tile, new Native950BotScript() {
            protected void onStart() { throw new IllegalStateException("expected start failure"); }
            protected void onTick() { }
            protected void onStop(Native950Bots.StopReason reason) { failedStops[0]++; throw new IllegalStateException("expected stop failure"); }
        }), "start failure propagates");
        check(failedStops[0] == 1 && bots.count() == 2 && world.reservedSlots() == 2, "start/stop failures cannot leak a slot");
        refuses(() -> bots.spawn("badinit", tile, Native950BotScript.idle(), actor -> { throw new IllegalStateException("expected initializer failure"); }), "initializer failure propagates");
        check(bots.count() == 2 && world.reservedSlots() == 2, "initializer failure rolls back registration");
        EmbeddedChannel discard = (EmbeddedChannel) p.getRealChannel();
        ByteBuf buffer = Unpooled.buffer().writeInt(42);
        discard.writeAndFlush(buffer);
        check(buffer.refCnt() == 0, "discard channel releases reference-counted writes");
        for (int i = 0; i < 2000; i++) discard.writeAndFlush(Native950Packets.gameMessage(0, "discard"));
        check(discard.outboundMessages().isEmpty(), "bot output never accumulates");
        Native950PacketDispatcher packets = (Native950PacketDispatcher) p.getPackets();
        long dropped = packets.counters().dropped("sendGameMessage");
        p.getPackets().sendGameMessage("Discard a native facade write");
        check(Native950PacketDispatcher.isTransportAttached(discard)
                && packets.counters().dropped("sendGameMessage") == dropped && discard.outboundMessages().isEmpty(),
                "native facade recognizes headless egress without transport errors or queued output");
        check(Native950Skilling.giveItem(p, 1511, 1), "native skilling container boundary is attached");
        check(p.getInventory().containsItem(1511, 1), "native inventory mutations use actual bot storage");
        for (int i = 0; i < 4; i++) world.tickForTest();
        check(pulses[0] == 2 && moves[0] == 4, "scripts delay independently of movement ticks without human sessions");
        check(p.getNativeTickFailures() == 0, "native bot processEntity completes without swallowed tick failures");
        bots.pause(first, true);
        world.tickForTest();
        check(pulses[0] == 2 && moves[0] == 4, "paused scripts do not pulse or invoke movement callback");
        bots.pause(first, false);
        boolean walked = false;
        for (int dx = -2; dx <= 2 && !walked; dx++) for (int dy = -2; dy <= 2 && !walked; dy++) {
            if (dx == 0 && dy == 0) continue;
            WorldTile target = new WorldTile(tile.getX() + dx, tile.getY() + dy, tile.getPlane());
            if (!World.isFloorFree(target.getPlane(), target.getX(), target.getY())) continue;
            if (!escapedApi.walkTo(target)) continue;
            for (int tick = 0; tick < 8 && p.hasWalkSteps(); tick++) world.tickForTest();
            walked = !p.matches(tile);
        }
        check(walked, "bot follows real cached collision through authoritative movement");
        check(!escapedApi.walkTo(new WorldTile(p.getX() + 100, p.getY(), p.getPlane())), "long route refused");
        check(!escapedApi.walkTo(new WorldTile(p.getX(), p.getY(), 1)), "cross-plane route refused");
        try (Viewer viewer = new Viewer(world, new WorldTile(p))) {
            world.tickForTest();
            check(world.frames().viewport(viewer.player).trackedPlayers == 3, "human login after bot spawns publishes both same-tile bot identities");
            check(world.frames().canInteract(viewer.player, p), "viewer tracks native bot identity");
            check(viewer.drain("PLAYER_INFO") > 0, "real frame encoder emits player info for viewer");
            check(escapedApi.say("Native bot framework ready"), "bot public chat enters native social queue");
            world.tickForTest();
            check(viewer.drain("MESSAGE_PUBLIC") == 1, "visible viewer receives one native bot public message");
            escapedApi.overhead("Overhead test");
            check(Native950EntityMasks.playerSource(p) != null, "bot overhead produces native update mask");
            world.tickForTest();
            check(p.getNextForceTalk() == null, "bot masks reset after frame phase");
            check(viewer.option(p.getIndex(), Native950PlayerOptions.FOLLOW), "native Follow click is handled for a bot");
            Object following = viewer.player.getActionManager().getAction();
            check(following != null, "Follow installs a persistent native movement action");
            com.rs.game.player.client.ui.Native950Bindings inspectBindings=com.rs.game.player.client.ui.Native950Bindings.tryLoad();
            com.rs.game.player.client.ui.Native950Bindings.Resolver inspectResolver=inspectBindings.resolver(com.rs.game.player.client.ui.Native950Bindings.Policy.ALLOW_LIST);
            Native950IdMap.install(new Native950ActionRouter.IdMapAdapter(inspectResolver));
            check(viewer.option(p.getIndex(), Native950PlayerOptions.EXAMINE), "native Examine click is handled for a bot");
            check(viewer.player.getActionManager().getAction() == following, "Examine does not cancel following");
            check(viewer.drain("IF_SETPLAYERMODEL_OTHER")==1,"Examine publishes the selected player model");
            check(viewer.player.getInterfaceManager().containsPlayerInspectInterface(),"Native inspect window is mounted");
            check(viewer.player.getInterfaceManager().getInterfaceParentId(1892)==((1560<<16)|22),"Current achievements mount uses child22");
            check(viewer.player.getVarsManager().getBitValue(26074)==p.getSkills().getLevelForXp(3),"Inspect skills belong to the target");
            check(inspectResolver.unmatched()==0,"Inspect emits no rejected UI bindings under the live resolver");
            p.getPlayerExamineManager().privacy=2;
            viewer.options.refreshExamine();
            check(viewer.player.getVarsManager().getBitValue(26074)==0,"Private target clears previously published skills");
            p.getPlayerExamineManager().privacy=0;
            viewer.options.refreshExamine();
            check(inspectResolver.unmatched()==0,"Inspect privacy refresh also uses bound packets");
            Native950IdMap.reset();
            viewer.option(viewer.player.getIndex(), Native950PlayerOptions.FOLLOW);
            check(viewer.player.getActionManager().getAction() == following, "self-follow is refused without cancelling current action");
            viewer.option(2047, Native950PlayerOptions.FOLLOW);
            check(viewer.player.getActionManager().getAction() == following, "unpublished player index cannot replace follow target");
            WorldTile beforeFollow = new WorldTile(viewer.player);
            boolean movedTarget = false;
            for (int dx = 5; dx >= -5 && !movedTarget; dx--) {
                if (Math.abs(dx) < 3) continue;
                WorldTile destination = new WorldTile(p.getX() + dx, p.getY(), p.getPlane());
                if (World.isFloorFree(destination.getPlane(), destination.getX(), destination.getY()))
                    movedTarget = escapedApi.walkTo(destination);
            }
            check(movedTarget, "moving bot has a real-cache route for the Follow test");
            for (int tick = 0; tick < 16; tick++) world.tickForTest();
            check(!beforeFollow.matches(viewer.player) && viewer.player.withinDistance(p, 1), "Follow keeps up with a moving bot through native collision");
            viewer.player.getActionManager().forceStop();
            check(!viewer.player.hasWalkSteps(), "cancelling Follow clears its movement queue");
            viewer.option(p.getIndex(), Native950PlayerOptions.FOLLOW);
            long removes = world.frames().viewport(viewer.player).removes;
            check(bots.despawn(first) && !bots.despawn(first), "despawn is idempotent by stable identity");
            check(stops[0] == 1 && !discard.isActive() && discard.outboundMessages().isEmpty(), "despawn stops script and closes empty channel");
            refuses(() -> escapedApi.player(), "retired API cannot access replacement player");
            long replacement = bots.spawn("replace", tile, Native950BotScript.idle());
            Native950Bots.Snapshot replacementState = bots.snapshots().get(1);
            check(replacementState.id == replacement && replacement > first && replacementState.slot == firstSlot, "slot reuse gets fresh bot identity");
            check(!world.frames().canInteract(viewer.player, p), "old bot identity loses interaction permission immediately");
            world.tickForTest(); world.tickForTest();
            viewer.options.refreshExamine(); // This packet-recording fixture owns options without a content router.
            check(viewer.player.getActionManager().getAction() == null, "despawn and slot reuse cannot retarget an existing Follow action");
            check(!viewer.player.getInterfaceManager().containsPlayerInspectInterface(),"Despawn closes inspect instead of showing replacement slot identity");
            check(world.frames().viewport(viewer.player).removes > removes && world.frames().viewport(viewer.player).trackedPlayers == 3,
                    "same-tick slot reuse removes old actor and adds new actor");
            int[] ticks = {0};
            bots.registerScript("counter", () -> new Native950BotScript() { protected void onTick() { ticks[0]++; } });
            check(bots.scripts().contains("counter"), "applications register script factories");
            check(bots.replaceScript(replacement, bots.createScript("counter")), "live script replacement succeeds");
            world.tickForTest(); check(ticks[0] == 1, "replacement ticks once per world tick");
            long bad = bots.spawn("badtick", tile, new Native950BotScript() {
                protected void onTick() { throw new IllegalStateException("expected tick failure"); }
            });
            world.tickForTest();
            check(!bots.despawn(bad) && bots.count() == 2 && ticks[0] == 2, "script failure despawns only its own bot");
            for (Player actor : World.getPlayers()) check(actor.isNative950(), "no legacy player enters World.players");
            check(world.frames().viewport(viewer.player).trackedPlayers == 3, "viewer survives another bot's failure");
        }
        check(bots.count() == 2 && world.reservedSlots() == 2, "last human leaving preserves bot ownership");
        world.tickForTest();
        check(bots.clear() == 2 && bots.clear() == 0, "clear is complete and repeatable");
        check(world.reservedSlots() == 0 && World.getPlayers().isEmpty(), "all actor and slot resources released");
        // Exercise population ceiling and clean release under a crowd, without client rendering claims.
        for (int i = 0; i < Native950Bots.MAX_BOTS; i++) bots.spawn("load" + i, tile, Native950BotScript.idle());
        refuses(() -> bots.spawn("overflow", tile, Native950BotScript.idle()), "bounded population ceiling");
        int humanSlot = world.reserve("capacity");
        check(humanSlot > 0, "bot ceiling leaves human admission capacity");
        world.release(humanSlot, "capacity");
        world.tickForTest();
        check(bots.clear() == Native950Bots.MAX_BOTS && world.reservedSlots() == 0, "crowd tick and teardown release every slot");
    }
    private static WorldTile clearTile(int x, int y) {
        for (int dx = -6; dx <= 6; dx++) for (int dy = -6; dy <= 6; dy++) {
            WorldTile tile = new WorldTile(x + dx, y + dy, 0);
            World.getRegion(tile.getRegionId(), true);
            if (World.isFloorFree(0, tile.getX(), tile.getY())) return tile;
        }
        throw new AssertionError("No clear real-cache spawn tile");
    }
    private static final class Viewer implements AutoCloseable {
        final Native950World world;
        final Player player;
        final EmbeddedChannel channel = new EmbeddedChannel();
        final Native950Session session;
        final Native950PlayerOptions options;
        Viewer(Native950World world, WorldTile tile) {
            this.world = world;
            int slot = world.reserve("botviewer");
            player = Player.createNative950("botviewer", tile, channel);
            Native950World.installVarpSink(player);
            World.addNative950Player(player, slot);
            World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            player.getAppearence().generateAppearenceData();
            Native950World.SceneConfig scene = new Native950World.SceneConfig(tile.getX(), tile.getY(), tile.getPlane(), slot, 7,
                    Native950MapAreas.defaultAreaType(), 0, 0);
            Native950GameTransport transport = new Native950GameTransport(() -> 0, () -> 0, Thread.currentThread());
            channel.pipeline().addLast("native-transport",transport);
            // Record the facade's native packets before encoding while retaining its real transport admission gate.
            channel.pipeline().addLast("packet-capture",new io.netty.channel.ChannelOutboundHandlerAdapter(){
                @Override public void write(io.netty.channel.ChannelHandlerContext ctx,Object message,io.netty.channel.ChannelPromise promise){
                    ctx.pipeline().context("native-transport").write(message,promise);
                }
            });
            session = new Native950Session(player, channel, transport, scene, null, null, null, null);
            session.attachSocial(world.bots().social());
            world.nativeCombat().attach(player);
            world.admitForTest(session, slot, "botviewer");
            session.ready(world.frames());
            options = new Native950PlayerOptions(player, channel, world.frames(), () -> {
                world.nativeCombat().walkAway(player);
                player.getActionManager().forceStop();
            });
            check(drain("PLAYER_OPTION") == 2, "login advertises Follow and Examine independently of trade or bot population");
            drain("");
        }
        boolean option(int index, int option) {
            int opcode = option == Native950PlayerOptions.FOLLOW ? 46 : 37;
            Native950Actions.PlayerAction action = (Native950Actions.PlayerAction) Native950Actions.decode(opcode,
                    new byte[]{(byte) index, (byte) (index >>> 8), (byte) 128});
            check(action != null && action.option() == option, "real player-option bytes decode to expected operation");
            return options.handle(action);
        }
        int drainText(String expected) {
            channel.flush(); int count = 0; Object message;
            while ((message = channel.readOutbound()) != null) {
                if (message instanceof Native950Packets.Packet) {
                    Native950Packets.Packet packet = (Native950Packets.Packet) message;
                    if (new String(packet.payload(), java.nio.charset.StandardCharsets.ISO_8859_1).contains(expected)) count++;
                }
                ReferenceCountUtil.release(message);
            }
            return count;
        }
        int drain(String type) {
            channel.flush(); int count = 0;
            Object message;
            while ((message = channel.readOutbound()) != null) {
                if (message instanceof Native950Packets.Packet && ((Native950Packets.Packet) message).type().name().equals(type)) count++;
                ReferenceCountUtil.release(message);
            }
            return count;
        }
        public void close() { world.releaseForTest(session); channel.finishAndReleaseAll(); }
    }
}


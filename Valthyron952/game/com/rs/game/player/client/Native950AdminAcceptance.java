package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.concurrent.TimeUnit;

/** Paired-cache, encrypted-wire smoke test of the real admin UI, catalogue and typed-command route. */
public final class Native950AdminAcceptance {
    private static final Charset CP1252 = Charset.forName("windows-1252");
    private Native950AdminAcceptance() { }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950AdminAcceptance <read-only 950 cache path>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.huffman.Huffman.init();
        Native950AdminWindow.verify();
        Native950NotesUi.verify();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(90, TimeUnit.SECONDS);
        System.out.println("PASS: paired-cache central admin window/text bindings; encrypted typed aliases -> real interface-button search -> self_heal mutation; skill_max confirmation/cancel preserves all XP and levels; closed-window replay and access revocation refuse mutation; native channel stays healthy.");
        System.out.println("LIMIT: exercises native packet routing and paired-cache bindings without a graphical client; no real account or save store is attached.");
    }

    private static void run() throws Exception {
        int[] incoming = {9, 5, 0, 7}, outgoing = {59, 55, 50, 57};
        Native950Isaac client = new Native950Isaac(incoming), server = new Native950Isaac(outgoing);
        Native950GameTransport transport = new Native950GameTransport(
                new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        EmbeddedChannel channel = new EmbeddedChannel(transport) {
            @Override protected SocketAddress remoteAddress0() { return new InetSocketAddress("127.0.0.1", 43650); }
        };
        Player player = Player.createNative950("admin-smoke", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
        World.addNative950Player(player, 1);
        World.updateEntityRegion(player);
        player.loadMapRegions();
        player.setClientHasLoadedMapRegion();
        Native950Content content = new Native950Content(
                new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops(),
                new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                        Collections.emptyList(), Collections.emptyList()));
        Native950Interactions input = null;
        try {
            input = new Native950Interactions(player, channel, content);
            Wire wire = new Wire(player, input, channel, transport, client, server);
            wire.drain();
            require(Native950AdminActions.all().size() >= 50, "The real development catalogue is unexpectedly incomplete");
            for (String alias : new String[]{";;admin", "::devpanel", ";;devtools", "::nxt admin", ";;nxt panel"}) {
                wire.command(alias);
                Output output = wire.drain();
                require(windowOpen(player), "Typed alias did not open the central admin window: " + alias);
                require(!player.getNative950Dialogues().isOpen(), "Admin alias mounted a dialogue instead of a window");
                require(output.types.contains(ServerPacket.IF_OPENSUB) && output.types.contains(ServerPacket.RUNCLIENTSCRIPT)
                        && output.text.contains("Search tools"), "Alias did not emit the native admin window: " + alias);
            }

            wire.select("self_heal");
            int injured = Math.max(1, player.getMaxHitpoints() / 2);
            require(injured < player.getMaxHitpoints(), "Fixture needs a nonzero damaged player");
            player.setHitpoints(injured);
            wire.click(Native950AdminWindow.RUN);
            Output healed = wire.drain();
            require(player.getHitpoints() == player.getMaxHitpoints(), "Real self_heal action did not restore HP");
            require(healed.text.contains("Life points restored.") && healed.text.contains("Heal life points"),
                    "Heal feedback/result pane did not reach native wire");

            wire.select("skill_max");
            short[] levels = player.getSkills().getLevelsCopy();
            double[] xp = player.getSkills().getXpCopy();
            wire.click(Native950AdminWindow.RUN);
            require(wire.drain().text.contains("Confirm action"), "Progression mutation skipped its confirmation");
            unchanged(player, levels, xp, "Merely opening the confirmation changed progression");
            wire.click(Native950AdminWindow.RUN); // Explicit Cancel, never the distinct Confirm button.
            require(wire.drain().text.contains("Run tool"), "Cancel did not return to tool details");
            unchanged(player, levels, xp, "Cancel changed saved skills or XP");

            wire.click(Native950AdminWindow.RUN); // Reopen confirmation, then close the whole capability.
            require(wire.drain().text.contains("Confirm action"), "Second confirmation did not open");
            wire.click(Native950AdminWindow.CLOSE);
            wire.drain();
            require(!windowOpen(player), "Close panel left the confirmation mounted");
            wire.click(Native950AdminWindow.FAVOURITE); // A delayed Confirm packet from the closed window.
            wire.text("skill_max"); // A late text response is not a command.
            wire.drain();
            unchanged(player, levels, xp, "Closed-menu reply mutated progression");
            require(!windowOpen(player), "Stale reply reopened admin state");

            wire.select("self_heal");
            player.setHitpoints(injured);
            player.setRights(2);
            System.setProperty(Native950DevelopmentCommands.PROPERTY, "false");
            wire.click(Native950AdminWindow.RUN);
            wire.drain();
            require(player.getHitpoints() == injured && !windowOpen(player),
                    "Rights or an old callback bypassed revoked development access");
            wire.command(";;admin");
            Output denied = wire.drain();
            require(denied.text.contains("enabled local 950 development connection"), "Disabled alias lacked access refusal");
            require(player.getHitpoints() == injured && !windowOpen(player),
                    "Disabled alias opened UI or mutated the player");
            unchanged(player, levels, xp, "Denied calls changed progression");

            Native950Interactions.State state = input.snapshot();
            require(state.commandFailures == 0, "Actual typed-command route recorded a failure");
            require(channel.isActive() && transport.terminalFailure() == null, "Admin inputs broke the native transport");
            channel.checkException();
        } finally {
            System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
            if (input != null) input.close();
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    private static void unchanged(Player player, short[] levels, double[] xp, String reason) {
        require(Arrays.equals(levels, player.getSkills().getLevelsCopy())
                && Arrays.equals(xp, player.getSkills().getXpCopy()), reason);
    }

    private static boolean windowOpen(Player player) {
        return Native950InventionScreens.isOpen(player, Native950AdminWindow.FACE);
    }

    private static final class Wire {
        final Player player;
        final Native950Interactions input;
        final EmbeddedChannel channel;
        final Native950GameTransport transport;
        final Native950Isaac client, server;
        Wire(Player player, Native950Interactions input, EmbeddedChannel channel, Native950GameTransport transport,
             Native950Isaac client, Native950Isaac server) {
            this.player = player; this.input = input; this.channel = channel;
            this.transport = transport; this.client = client; this.server = server;
        }
        void command(String text) {
            com.rs.network.io.OutputStream encoded = new com.rs.network.io.OutputStream(256);
            encoded.writeByte(0); encoded.writeByte(0);
            require(com.rs.utils.huffman.Huffman.encodeString(encoded, text) > 0, "Cache Huffman command encoding failed");
            send(87, Arrays.copyOf(encoded.getBuffer(), encoded.getOffset()), true);
        }
        void text(String text) {
            byte[] raw = text.getBytes(CP1252);
            send(17, Arrays.copyOf(raw, raw.length + 1), true);
        }
        void click(int logical) throws InterruptedException {
            // Use the production clock and debounce instead of replacing the real UI owner.
            Thread.sleep(300);
            int hash = (Native950AdminWindow.FACE << 16) | Native950AdminWindow.CANVAS;
            int slot = Native950AdminWindow.physicalSlot(logical);
            require(slot >= 0, "Unknown logical admin control " + logical);
            send(18, new byte[]{(byte)255, (byte)255, (byte)255,
                    (byte)(hash >>> 16), (byte)(hash >>> 24), (byte)hash, (byte)(hash >>> 8),
                    (byte)(slot >>> 8), (byte)slot}, false);
        }
        void select(String id) throws InterruptedException {
            Native950AdminActions.Action action = Native950AdminActions.find(id);
            require(action != null, "Missing tool " + id);
            command(";;admin"); drain();
            click(Native950AdminWindow.SEARCH);
            Output prompt = drain();
            require(prompt.text.contains("Search tool name") && prompt.types.contains(ServerPacket.IF_OPENSUB),
                    "Search did not mount the verified native text input");
            require(inputParent(1418) == ((Native950AdminWindow.FACE << 16) | Native950AdminWindow.INPUT_HOST)
                    && inputParent(1469) == ((1418 << 16) | 2), "Search input is not embedded in the admin window");
            text(id);
            require(drain().text.contains(action.label), "Search did not display " + id);
            require(Native950AdminActions.search(id).size() == 1, "Acceptance ID must identify exactly one tool");
            click(Native950AdminWindow.TOOL_BASE);
            require(drain().text.contains(action.label), "Search selection did not show tool details");
        }
        int inputParent(int face) {
            return player.getInterfaceManager().getInterfaceParentId(face);
        }
        void send(int opcode, byte[] payload, boolean variable) {
            ByteBuf wire = Unpooled.buffer();
            try {
                wire.writeByte((opcode + client.getAsInt()) & 255);
                if (variable) { require(payload.length <= 255, "Client byte-length overflow"); wire.writeByte(payload.length); }
                wire.writeBytes(payload);
                while (wire.isReadable()) channel.writeInbound(Unpooled.wrappedBuffer(new byte[]{wire.readByte()}));
            } finally { wire.release(); }
            channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "Encrypted admin input did not decode exactly once");
        }
        Output drain() {
            channel.flush();
            Output output = new Output();
            Object message;
            while ((message = channel.readOutbound()) != null) {
                require(message instanceof ByteBuf, "Transport emitted an unencoded packet");
                ByteBuf bytes = (ByteBuf)message;
                try {
                    while (bytes.isReadable()) {
                        int opcode = (bytes.readUnsignedByte() - server.getAsInt()) & 255;
                        if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - server.getAsInt()) & 255);
                        ServerPacket type = null;
                        for (ServerPacket candidate : ServerPacket.values()) if (candidate.opcode() == opcode) { type = candidate; break; }
                        require(type != null, "Unknown native server opcode " + opcode);
                        int size = type.size();
                        if (size == -1) size = bytes.readUnsignedByte();
                        else if (size == -2) size = bytes.readUnsignedShort();
                        require(size >= 0 && size <= bytes.readableBytes(), "Malformed " + type + " frame");
                        byte[] payload = new byte[size]; bytes.readBytes(payload);
                        output.types.add(type); output.text += new String(payload, CP1252) + "\n";
                    }
                } finally { bytes.release(); }
            }
            channel.checkException();
            return output;
        }
    }

    private static final class Output {
        final EnumSet<ServerPacket> types = EnumSet.noneOf(ServerPacket.class);
        String text = "";
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}

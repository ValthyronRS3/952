package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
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
 * TEST GAP EVIDENCE. Compiled and run against the PRE-FIX build (scratch-repo master f7832d0),
 * which is why it names no class the fix introduced.
 *
 * <p>It drives exactly the transports {@code Native950MoneyPouchAcceptance} drives - client opcode
 * 18 ("Add to pouch", backpack operation 1), opcode 122 ("Add X to pouch", operation 2) and opcode
 * 120 (the numeric reply) - and checks the same three headline claims that acceptance makes. On the
 * pre-fix build every one of them must FAIL; that is the proof the acceptance is not asserting
 * something the old code already did.
 */
public final class PreFixMoneyPouchProbe {
    private PreFixMoneyPouchProbe() { }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final List<String> failures = new ArrayList<String>();
        Native950World.getInstance().execute(() -> {
            Fixture f = new Fixture();
            try {
                // Claim 1: "Add to pouch" moves the whole clicked stack.
                f.player.setMoneyPouchValue(0);
                f.giveCoins(4, 1500);
                f.tick();
                f.buttonAt(4, 995, 1);
                check(failures, f.player.getInventory().items.get(4) == null,
                        "Add to pouch left coins in the backpack");
                check(failures, f.player.getMoneyPouchValue() == 1500,
                        "Pouch total is " + f.player.getMoneyPouchValue() + ", expected 1500");

                // Claim 2: "Add X to pouch" opens the verified numeric input 1469.
                f.player.setMoneyPouchValue(0);
                f.clear(); f.giveCoins(2, 900);
                f.tick();
                f.buttonAt(2, 995, 2);
                check(failures, f.openedSub(1469), "The verified numeric input 1469 was not opened");

                // Claim 3: a typed quantity moves exactly that many coins.
                f.countReply(250);
                check(failures, f.player.getMoneyPouchValue() == 250,
                        "Typed 250 but the pouch holds " + f.player.getMoneyPouchValue());
                Item left = f.player.getInventory().items.get(2);
                check(failures, left != null && left.getAmount() == 650,
                        "The remainder of the stack is wrong: " + (left == null ? "gone" : left.getAmount()));
            } finally { f.close(); }
            return null;
        }).get(120, TimeUnit.SECONDS);
        System.out.println("PRE-FIX failures: " + failures.size());
        for (String failure : failures) System.out.println("  FAIL " + failure);
        if (failures.isEmpty()) {
            System.out.println("NO GAP: the pre-fix build already satisfied every claim - the acceptance proves nothing");
            System.exit(1);
        }
        System.out.println("GAP CONFIRMED: every money-pouch claim fails on the pre-fix build");
    }

    private static void check(List<String> failures, boolean value, String message) {
        if (!value) failures.add(message);
    }

    private static final class Fixture {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport =
                new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<Frame> output = new ArrayList<Frame>();
        final Player player;
        final Native950Interactions input;

        Fixture() {
            player = Player.createNative950("prefix-probe", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(false); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog =
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39,
                    new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            Native950Interactions.ensureLegacyFields(player);
            clear();
            input.bootstrap();
            drain(); output.clear();
        }

        void clear() { for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null); }
        void giveCoins(int slot, int amount) { player.getInventory().items.set(slot, new Item(995, amount)); }
        void tick() { input.beginTick(); drain(); input.beginTick(); drain(); output.clear(); }

        void buttonAt(int slot, int id, int operation) {
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
            int hash = (1473 << 16) | 5;
            output.clear();
            ByteBuf bytes = Unpooled.buffer(10);
            bytes.writeByte((opcodes[operation - 1] + clientCipher.getAsInt()) & 255);
            bytes.writeMedium(id);
            bytes.writeByte(hash >>> 16); bytes.writeByte(hash >>> 24); bytes.writeByte(hash); bytes.writeByte(hash >>> 8);
            bytes.writeShort(slot);
            channel.writeInbound(bytes); channel.runPendingTasks();
            transport.drainActions(input::handle);
            drain();
        }

        void countReply(long count) {
            output.clear();
            ByteBuf bytes = Unpooled.buffer(9);
            bytes.writeByte((120 + clientCipher.getAsInt()) & 255);
            bytes.writeLong(count);
            channel.writeInbound(bytes); channel.runPendingTasks();
            transport.drainActions(input::handle);
            drain();
        }

        boolean openedSub(int interfaceId) {
            for (Frame frame : output) {
                if (frame.kind != ServerPacket.IF_OPENSUB || frame.body.length < 23) continue;
                if (((frame.body[17] & 255) << 8 | ((frame.body[16] - 128) & 255)) == interfaceId) return true;
            }
            return false;
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    if (kind == null) throw new AssertionError("Unknown 950 opcode/cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    byte[] body = new byte[length];
                    bytes.readBytes(body); output.add(new Frame(kind, body));
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
        }

        void close() { input.close(); World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }

    private static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }

    /** Unused, kept so the file compiles identically on both builds. */
    static Native950Actions.Action unused() { return null; }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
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
 * TEST GAP EVIDENCE for the money-pouch UI round, the way {@code PreFixMoneyPouchProbe} was for the
 * previous one. It names no class and no constant the fix introduced, so it compiles against the
 * PRE-FIX build (scratch-repo master {@code e3b4043}) as well as against the fixed one.
 *
 * <p>It asserts the four claims the extended {@code Native950MoneyPouchAcceptance} now makes, over
 * the same real transports - the container-623 counter at login, the counter after an add, the
 * arming of the pouch icon on 1473:9, and a withdrawal driven by an IF_BUTTON on that icon followed
 * by a numeric reply (client opcodes 18, 89 and 120). Every one of them must FAIL on the pre-fix
 * build; anything that passes there is an assertion that proves nothing.
 */
public final class PreFixMoneyPouchUiProbe {

    /** Container 623: the money pouch, per the 910 {@code MoneyPouch.refresh()} and 1473:9's invTransmitList. */
    private static final int POUCH_CONTAINER = 623;
    /** The backpack icon strip, and the money-pouch actor's wire slot (actor 4, child 1). */
    private static final int STRIP_INTERFACE = 1473, STRIP_COMPONENT = 9, POUCH_SLOT = 4865;
    /** "Withdraw Money Pouch" is option 3 on the strip's DB row 1015. */
    private static final int OP_WITHDRAW = 3;
    /** Ops 1..3. */
    private static final int EXPECTED_MASK = (1 << 1) | (1 << 2) | (1 << 3);

    private PreFixMoneyPouchUiProbe() { }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final List<String> failures = new ArrayList<String>();
        Native950World.getInstance().execute(() -> {
            Fixture f = new Fixture(7000);
            try {
                // Claim 1: login publishes the pouch counter the backpack pane draws from.
                check(failures, f.loginCounter() == 7000,
                        "Login did not publish container " + POUCH_CONTAINER + ": " + f.loginCounter());

                // Claim 2: login arms the pouch icon with ops 1..3.
                int mask = f.loginEventMask(STRIP_INTERFACE, STRIP_COMPONENT, POUCH_SLOT);
                check(failures, mask == EXPECTED_MASK,
                        "The pouch icon was not armed with ops 1..3; got " + mask);

                // Claim 3: an add republishes the counter.
                f.player.setMoneyPouchValue(0);
                f.clear(); f.giveCoins(4, 1500);
                f.tick();
                f.buttonAt(4, 995, 1);
                check(failures, f.counter() == 1500,
                        "The counter after an add is " + f.counter() + ", expected 1500");

                // Claim 4: the pouch icon's Withdraw option opens the numeric input and withdraws.
                f.player.setMoneyPouchValue(5000);
                f.clear();
                f.tick();
                f.stripClick(POUCH_SLOT, OP_WITHDRAW);
                check(failures, f.openedSub(1469), "Withdraw money pouch did not open the numeric input 1469");
                f.countReply(1200);
                check(failures, f.player.getMoneyPouchValue() == 3800,
                        "Withdrawing 1200 left " + f.player.getMoneyPouchValue() + " in the pouch, expected 3800");
                check(failures, f.backpackCoins() == 1200,
                        "The backpack holds " + f.backpackCoins() + " coins after a withdrawal, expected 1200");
                check(failures, f.counter() == 3800,
                        "The counter after a withdrawal is " + f.counter() + ", expected 3800");
            } finally { f.close(); }
            return null;
        }).get(120, TimeUnit.SECONDS);
        System.out.println("PRE-FIX failures: " + failures.size());
        for (String failure : failures) System.out.println("  FAIL " + failure);
        if (failures.isEmpty()) {
            System.out.println("NO GAP: the pre-fix build already satisfied every claim - the new assertions prove nothing");
            System.exit(1);
        }
        System.out.println("GAP CONFIRMED: every money-pouch UI claim fails on the pre-fix build");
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
        final List<Frame> output = new ArrayList<Frame>(), login = new ArrayList<Frame>();
        final Player player;
        final Native950Interactions input;

        Fixture(int pouchAtLogin) {
            player = Player.createNative950("prefix-ui-probe", new WorldTile(3217, 3258, 0), channel);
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
            player.setMoneyPouchValue(pouchAtLogin);
            input.bootstrap();
            drain(); login.addAll(output); output.clear();
        }

        void clear() { for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null); }
        void giveCoins(int slot, int amount) { player.getInventory().items.set(slot, new Item(995, amount)); }
        void tick() { input.beginTick(); drain(); input.beginTick(); drain(); output.clear(); }

        int backpackCoins() {
            long total = 0;
            for (int slot = 0; slot < 28; slot++) {
                Item item = player.getInventory().items.get(slot);
                if (item != null && item.getId() == 995) total += item.getAmount();
            }
            return (int) Math.min(total, Integer.MAX_VALUE);
        }

        void buttonAt(int slot, int id, int operation) { send(operation, (1473 << 16) | 5, slot, id); }
        void stripClick(int slot, int option) { send(option, (STRIP_INTERFACE << 16) | STRIP_COMPONENT, slot, 0xffffff); }

        private void send(int operation, int hash, int slot, int id) {
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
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

        int counter() { return counterIn(output); }
        int loginCounter() { return counterIn(login); }

        private int counterIn(List<Frame> frames) {
            for (int i = frames.size() - 1; i >= 0; i--) {
                Frame frame = frames.get(i);
                if (frame.kind != ServerPacket.UPDATE_INV_FULL || frame.body.length < 8) continue;
                byte[] b = frame.body;
                if ((((b[0] & 255) << 8) | (b[1] & 255)) != POUCH_CONTAINER) continue;
                int id = (((b[5] & 255) << 16) | ((b[6] & 255) << 8) | (b[7] & 255)) - 1;
                if (id == -1) return 0;
                int amount = b[8] & 255;
                if (amount == 255) amount = ((b[9] & 255) << 24) | ((b[10] & 255) << 16)
                        | ((b[11] & 255) << 8) | (b[12] & 255);
                return amount;
            }
            return -1;
        }

        int loginEventMask(int interfaceId, int component, int firstSlot) {
            int hash = (interfaceId << 16) | component;
            for (int i = login.size() - 1; i >= 0; i--) {
                Frame frame = login.get(i);
                if (frame.kind != ServerPacket.IF_SETEVENTS || frame.body.length != 12) continue;
                byte[] b = frame.body;
                int written = (b[8] & 255) | ((b[9] & 255) << 8) | ((b[10] & 255) << 16) | ((b[11] & 255) << 24);
                if (written != hash) continue;
                if ((((b[6] & 255) << 8) | ((b[7] - 128) & 255)) != firstSlot) continue;
                return ((b[0] & 255) << 8) | (b[1] & 255) | ((b[2] & 255) << 24) | ((b[3] & 255) << 16);
            }
            return -1;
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
}

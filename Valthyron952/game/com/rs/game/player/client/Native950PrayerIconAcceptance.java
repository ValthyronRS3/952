package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Actual-cache acceptance for the overhead prayer icon: the derived 950 head-icon block, mask
 * 0x800.
 *
 * <p>Every assertion here is made against a PLAYER_INFO frame taken off a real ISAAC-ciphered
 * transport and decoded by {@link #decodeIcons} - a decoder written from the client's own reader,
 * not from the encoder. The prayers themselves are switched on by raw IF_BUTTON bytes put through
 * {@code Native950Actions.decode}, so the whole path from an encrypted click to the emitted icon
 * is exercised.
 *
 * <p>Derivation: {@code reports/r2-prayers2-head-icon-derivation.md}. The block is a length byte read with {@code neg cl} at 0x14012D879 followed by a body copied by
 * 0x14010DDF0 under transform-script byte 0x03 at .rdata 0x140B5FEC1 (reversed, +0x80 per byte).
 * The decoded body is an eight-bit presence mask and then, per present slot, a file byte, a
 * big-endian sprite group (0xFFFF = -1) and four big-smarts, as the sink at 0x14012BDD0 reads it.
 */
public final class Native950PrayerIconAcceptance {

    private static int checks, frames, decodedIcons;

    /** The prayer window's list: clicking row R activates the catalogue's prayer R. */
    private static final int FACE = Native950PrayerBook.BOOK_FACE, LIST = Native950PrayerBook.BOOK_SLOTS;
    private static final int[] BUTTON_OPCODES = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950PrayerIconAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty(), "Fresh isolated JVM required");
            bindings();
            encoder();
            try (Fixture f = new Fixture()) { live(f); }
            return null;
        }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " head-icon checks, " + frames + " parsed encrypted 950 frames, "
                + decodedIcons + " independently decoded head-icon blocks; the 950 head-icon block (mask 0x800,"
                + " negated length, body reversed and biased by 0x80, eight slots behind a presence mask) is"
                + " emitted for a native player, carries sprite group 440 with the file the 910 index table"
                + " gives the active prayer, is suppressed while nothing changes and clears when the prayers go off.");
        System.out.println("LIMIT: not seen rendered by the real client. Sprite group 440 is confirmed as this"
                + " cache's head-icon sheet by 428 NPC definitions' opcode-102 records, and files 0/1/2 are"
                + " corroborated as Protect from Melee/Ranged/Magic by two creatures that exist as"
                + " consecutive melee/ranged/magic variants (Sigmund 1733/1734/1735 and H.A.M. agent Walton"
                + " 2469/2470/2471); the remaining file ids are the retained 910 table,"
                + " supported only by the fact that every id it never emits is also used by no creature."
                + " No icon is claimed for Protect from Necromancy or Deflect Necromancy. The four big-smarts"
                + " after each (file, group) pair are written as zero, which is the client's no-fade path;"
                + " no non-zero value for them is derived.");
    }

    /** The two sprite groups and the pins, from the cache. */
    private static void bindings() {
        require(Native950PrayerPins.verify(), "Round-2 prayer pins failed: " + Native950PrayerPins.problem());
        require(Native950PrayerIcons.verifyCacheBindings(),
                "Head-icon bindings failed: " + Native950PrayerIcons.problem());
        check("sprite groups 440 (prayer overheads) and 439 (skull) hash to their pins in this cache");

        // The only direct cache corroboration that files 0/1/2 are Protect from Melee/Ranged/Magic:
        // two creatures that exist as consecutive melee/ranged/magic variants and take them in that
        // order. A third candidate, Sigmund 3717/3718/3719, takes 0/1/1 and corroborates nothing;
        // it is asserted here so the claim cannot quietly grow back.
        for (int[] triple : new int[][] {{1733, 1734, 1735}, {2469, 2470, 2471}})
            for (int offset = 0; offset < 3; offset++)
                require(headIconFile(triple[offset], Native950PrayerIcons.PRAYER_SPRITES) == offset,
                        "NPC " + triple[offset] + " no longer takes group 440 file " + offset);
        require(headIconFile(3719, Native950PrayerIcons.PRAYER_SPRITES) == 1,
                "Sigmund 3719 is claimed as file 1, not a third corroboration of file 2");
        check("files 0/1/2 are corroborated by exactly two melee/ranged/magic creature triples, not three");
    }

    /** The opcode-102 file this definition carries for {@code group}, or -1. */
    private static int headIconFile(int npcId, int group) {
        com.rs.cache.loaders.NPCDefinitions definition = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npcId);
        if (definition == null || definition.headIconsArchiveIds == null) return -1;
        for (int slot = 0; slot < definition.headIconsArchiveIds.length; slot++)
            if (definition.headIconsArchiveIds[slot] == group) return definition.headIconsFileIds[slot];
        return -1;
    }

    /** The encoder against bytes derived by hand from the client's reader, before any player exists. */
    private static void encoder() {
        Native950PlayerMasks.HeadIcons one = Native950PlayerMasks.HeadIcons.empty()
                .with(0, Native950PrayerIcons.PRAYER_SPRITES, 0);
        // body: mask 01, file 00, group 01 b8, then four big-smart zeros (00 00 each).
        require(Arrays.equals(hex("01 00 01 b8 00 00 00 00 00 00 00 00"), one.body()),
                "The decoded body is not the eight-slot record the sink reads: " + hex(one.body()));
        // wire: header 0x800 with the byte-2 marker (10 08), length (-12)&0xFF = f4, then the body
        // backwards with every byte biased by 0x80.
        require(Arrays.equals(hex("10 08 f4 80 80 80 80 80 80 80 80 38 81 80 81"),
                Native950PlayerMasks.encode(Native950PlayerMasks.builder().headIcons(one).build())),
                "The head-icon block is not the derived wire form");
        check("one icon (group 440 file 0) encodes to the derived 15-byte block 10 08 f4 80..81");

        Native950PlayerMasks.HeadIcons empty = Native950PlayerMasks.HeadIcons.empty();
        require(empty.isEmpty() && Arrays.equals(hex("00"), empty.body()), "An empty set is not one zero byte");
        require(Arrays.equals(hex("10 08 ff 80"),
                Native950PlayerMasks.encode(Native950PlayerMasks.builder().headIcons(empty).build())),
                "The clearing block is not 10 08 ff 80");
        check("an empty set clears every slot with the four-byte block 10 08 ff 80");

        Native950PlayerMasks.HeadIcons two = Native950PlayerMasks.HeadIcons.empty()
                .with(0, Native950PrayerIcons.SKULL_SPRITES, 1).with(1, Native950PrayerIcons.PRAYER_SPRITES, 13);
        require(Arrays.equals(hex("03 01 01 b7 00 00 00 00 00 00 00 00 0d 01 b8 00 00 00 00 00 00 00 00"), two.body()),
                "Two icons do not occupy slots 0 and 1 behind presence mask 0x03: " + hex(two.body()));
        Decoded decoded = decodeIcons(Native950PlayerMasks.encode(
                Native950PlayerMasks.builder().headIcons(two).build()), 0);
        require(decoded != null && decoded.groups[0] == 439 && decoded.files[0] == 1
                        && decoded.groups[1] == 440 && decoded.files[1] == 13,
                "The independent decoder did not read back the two icons");
        check("a skull and a deflect icon round-trip through the independent decoder as slots 0 and 1");

        // The 947 candidate mask stays refused, and now says why.
        boolean refused = false;
        try { Native950PlayerMasks.headIcons(new byte[] {1}); }
        catch (UnsupportedOperationException expected) { refused = expected.getMessage().contains("1000"); }
        require(refused, "The 947 head-icon candidate 0x1000 is no longer refused");
        check("the 947 candidate mask 0x1000 is still refused: 950 bit 12 reads a u16 and an i32 and drops both");
    }

    /** The whole path: an encrypted prayer click, then the icon on a decoded PLAYER_INFO frame. */
    private static void live(Fixture f) {
        Prayer prayer = f.player.getPrayer();

        // The first frame a viewer receives carries the empty set, because the viewer holds nothing.
        // The scene frame a viewer is admitted with already carries the icon set, in the same
        // mask block as the appearance: header 30 08 (0x800 head icons | 0x20 appearance | the
        // 0x10 byte-2 marker), then ff 80 - length (-1)&0xFF and one body byte 0x80^0x80 = 0x00,
        // the empty presence mask - and then the appearance block.
        require(f.admitted.length > 9 && (f.admitted[5] & 255) == 0x30 && (f.admitted[6] & 255) == 0x08
                        && (f.admitted[7] & 255) == 0xff && (f.admitted[8] & 255) == 0x80,
                "The scene frame did not carry the empty icon set before the appearance: " + hex(f.admitted));
        Decoded first = decodeIcons(f.admitted, 5);
        require(first != null && first.presence == 0, "The scene frame did not clear the icon slots");
        check("the scene frame a viewer is admitted with carries the empty icon set (30 08 ff 80)");

        Decoded unchanged = f.publishAndDecode();
        require(unchanged == null, "An unchanged icon set was re-sent");
        check("nothing changed: no head-icon block is emitted at all");

        // Protect from Melee is catalogue row 15 and engine prayer 13; the 910 index table puts it
        // at file 0 of sprite group 440.
        f.click(15);
        require(prayer.usingPrayer(0, 13), "The encrypted click did not activate Protect from Melee");
        Decoded melee = f.publishAndDecode();
        require(melee != null && melee.presence == 1 && melee.groups[0] == 440 && melee.files[0] == 0,
                "Protect from Melee did not emit group 440 file 0: " + melee);
        check("an encrypted click on row 15 puts Protect from Melee overhead as group 440 file 0");

        require(f.publishAndDecode() == null, "The same icon was re-sent on the next tick");
        check("a held prayer does not re-send its icon every tick");

        // Protect from Magic is row 13 and engine 11: file 2. Switching closes the melee prayer.
        f.click(13);
        require(prayer.usingPrayer(0, 11) && !prayer.usingPrayer(0, 13), "Row 13 did not replace the melee protection");
        Decoded magic = f.publishAndDecode();
        require(magic != null && magic.presence == 1 && magic.groups[0] == 440 && magic.files[0] == 2,
                "Protect from Magic did not emit group 440 file 2: " + magic);
        check("switching to Protect from Magic re-sends the block with file 2");

        // Protect from Summoning stacks with it: the 910 table adds 8, giving file 7+3 = 10.
        f.click(12);
        require(prayer.usingPrayer(0, 10) && prayer.usingPrayer(0, 11), "Row 12 did not add Protect from Summoning");
        Decoded both = f.publishAndDecode();
        require(both != null && both.presence == 1 && both.groups[0] == 440 && both.files[0] == 10,
                "Summoning plus Magic did not emit the combined file 10: " + both);
        check("Protect from Summoning stacked with Protect from Magic emits the combined file 10");

        // Off again: the set goes back to empty.
        f.click(12); f.click(13);
        require(!prayer.hasPrayersOn(), "The prayers did not all go off");
        Decoded off = f.publishAndDecode();
        require(off != null && off.presence == 0, "Turning the prayers off did not clear the icon");
        check("turning every prayer off clears the overhead icon");

        // The curse book: Deflect Melee is row 15 there, engine curse 13, file 12.
        prayer.setPrayerBook(Prayer.ANCIENT_CURSES);
        f.ticks(2); f.publishAndDecode();
        f.click(15);
        require(prayer.usingPrayer(1, 13), "The encrypted click did not activate Deflect Melee");
        Decoded deflect = f.publishAndDecode();
        require(deflect != null && deflect.presence == 1 && deflect.groups[0] == 440 && deflect.files[0] == 12,
                "Deflect Melee did not emit group 440 file 12: " + deflect);
        check("on the curse book, Deflect Melee emits group 440 file 12");

        // Protect from Necromancy has no entry in the 910 index table, so NO icon is claimed.
        f.click(15);
        prayer.setPrayerBook(Prayer.NORMAL_PRAYERS);
        f.ticks(2); f.publishAndDecode();
        f.click(16);
        require(prayer.usingPrayer(0, Prayer.PROTECT_FROM_NECROMANCY), "Row 16 did not activate Protect from Necromancy");
        require(prayer.getPrayerHeadIcon() == -1, "An icon file was invented for Protect from Necromancy");
        Decoded necromancy = f.publishAndDecode();
        require(necromancy == null || necromancy.presence == 0,
                "Protect from Necromancy emitted an icon the cache does not identify: " + necromancy);
        check("Protect from Necromancy sends no icon rather than a guessed file");
    }

    // ------------------------------------------------------------------ independent decoding

    /** One decoded head-icon block. */
    private static final class Decoded {
        final int presence;
        final int[] groups = new int[Native950PlayerMasks.HeadIcons.SLOTS];
        final int[] files = new int[Native950PlayerMasks.HeadIcons.SLOTS];
        Decoded(int presence) { this.presence = presence; Arrays.fill(groups, -1); }
        @Override public String toString() {
            StringBuilder text = new StringBuilder("presence=" + presence);
            for (int slot = 0; slot < groups.length; slot++)
                if (groups[slot] >= 0) text.append(' ').append(slot).append("->").append(groups[slot]).append(':').append(files[slot]);
            return text.toString();
        }
    }

    /**
     * Reads the head-icon block out of a PLAYER_INFO payload with the client's own rules, from
     * {@code offset}: the mask header and its extension markers, the negated length, the reversed
     * and 0x80-biased body, the presence mask and each slot's file, big-endian group and four
     * big-smarts. Returns null when the frame carries no head-icon block.
     *
     * <p>Only the two blocks this fixture can produce are understood; anything else in the same
     * frame is refused instead of skipped by guesswork.
     */
    private static Decoded decodeIcons(byte[] payload, int offset) {
        int position = offset;
        int mask = payload[position++] & 255;
        if ((mask & 0x10) != 0) mask |= (payload[position++] & 255) << 8;
        if ((mask & 0x8000) != 0) mask |= (payload[position++] & 255) << 16;
        if ((mask & 0x40000) != 0) mask |= (payload[position++] & 255) << 24;
        int content = mask & ~(0x10 | 0x8000 | 0x40000);
        require((content & ~(Native950PlayerMasks.HEAD_ICONS | Native950PlayerMasks.APPEARANCE)) == 0,
                "This fixture must emit only head icons and appearance; saw mask 0x" + Integer.toHexString(content));
        if ((content & Native950PlayerMasks.HEAD_ICONS) == 0) return null;
        // Consumption order puts head icons before appearance, so the block starts here.
        int length = (-(payload[position++] & 255)) & 255;
        require(length > 0 && position + length <= payload.length, "Head-icon length " + length + " does not fit the frame");
        byte[] body = new byte[length];
        for (int i = 0; i < length; i++) body[length - 1 - i] = (byte) ((payload[position + i] & 255) ^ 0x80);
        position += length;
        int cursor = 0;
        int presence = body[cursor++] & 255;
        Decoded decoded = new Decoded(presence);
        for (int slot = 0; slot < Native950PlayerMasks.HeadIcons.SLOTS; slot++) {
            if ((presence >> slot & 1) == 0) continue;
            decoded.files[slot] = body[cursor++] & 255;
            int group = ((body[cursor] & 255) << 8) | (body[cursor + 1] & 255);
            cursor += 2;
            decoded.groups[slot] = group == 0xFFFF ? -1 : group;
            for (int i = 0; i < 4; i++) {
                int head = body[cursor] & 255;
                int value;
                if (head <= 0x7F) { value = ((body[cursor] & 255) << 8) | (body[cursor + 1] & 255); cursor += 2; }
                else { value = (((body[cursor] & 255) << 24) | ((body[cursor + 1] & 255) << 16)
                        | ((body[cursor + 2] & 255) << 8) | (body[cursor + 3] & 255)) & 0x7FFFFFFF; cursor += 4; }
                require(value == 0, "This encoder writes the four trailing big-smarts as zero; read " + value);
            }
        }
        require(cursor == body.length, "The head-icon body has " + (body.length - cursor) + " unread bytes");
        decodedIcons++;
        return decoded;
    }

    // ------------------------------------------------------------------ fixture

    private static final class Fixture implements AutoCloseable {
        final Native950Isaac cipher = new Native950Isaac(new int[]{59, 55, 50, 53});
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[]{9, 5, 0, 3}),
                new Native950Isaac(new int[]{59, 55, 50, 53}), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames entityFrames = new Native950EntityFrames();
        final List<byte[]> playerInfo = new ArrayList<byte[]>();
        final Player player;
        final Native950PrayerBook book;
        byte[] admitted;
        int preX, preY, prePlane;

        Fixture() {
            player = Player.createNative950("icon-probe", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            player.getSkills().setXp(Skills.PRAYER, Skills.getXPForLevel(Skills.PRAYER, 99));
            player.getSkills().set(Skills.PRAYER, 99);
            player.getPrayer().setPrayerpoints(990);
            player.getAppearence().generateAppearenceData();
            player.getAppearence().generateIconsData();
            book = new Native950PrayerBook(player, channel);
            book.bootstrap();
            Native950World.SceneConfig scene = new Native950World.SceneConfig(player.getX(), player.getY(),
                    player.getPlane(), 1, 7, 0, 0, 0);
            for (Native950Packets.Packet packet : entityFrames.admit(player, scene, Collections.singletonList(player)))
                channel.write(packet);
            drain();
            require(playerInfo.size() == 1, "The scene build did not produce exactly one PLAYER_INFO frame");
            admitted = playerInfo.get(0);
            playerInfo.clear();
            preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
        }

        /** A raw IF_BUTTON on the prayer window's list, decoded by the production action decoder. */
        void click(int row) {
            int hash = FACE << 16 | LIST, item = -1;
            InterfaceAction action = (InterfaceAction) com.rs.network.protocol.modern950.Native950Actions.decode(
                    BUTTON_OPCODES[0], new byte[]{(byte) (item >> 16), (byte) (item >> 8), (byte) item,
                            (byte) (hash >> 16), (byte) (hash >> 24), (byte) hash, (byte) (hash >> 8),
                            (byte) (row >> 8), (byte) row});
            require(book.handle(action), "The prayer window did not claim a click on row " + row);
            ticks(3);
        }

        void ticks(int n) {
            for (int i = 0; i < n; i++) {
                player.processEntity(); WorldTasksManager.processTasks(); player.resetMasks(); drain();
            }
        }

        /** One PLAYER_INFO frame, decoded back into its head-icon block (null when it carries none). */
        Decoded publishAndDecode() {
            playerInfo.clear();
            List<Player> players = Collections.singletonList(player);
            entityFrames.beginFrames(players);
            entityFrames.encode(new com.rs.game.player.client.Native950Frames.Frame(player, channel, players,
                    Collections.<com.rs.game.npc.NPC>emptyList(), null, false, 7, preX, preY, prePlane));
            channel.write(Native950Packets.tickEnd());
            drain();
            player.resetMasks();
            preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
            require(playerInfo.size() == 1, "Expected exactly one PLAYER_INFO frame, got " + playerInfo.size());
            byte[] payload = playerInfo.get(0);
            // A single local player that has not moved: the three-byte bit stream, then the two
            // bytes the 950 dispatcher skips before each pending player's mask block.
            if (payload.length <= 3) return null;
            require((payload[0] & 255) == 0xc0 && (payload[1] & 255) == 0x7f && (payload[2] & 255) == 0xf4,
                    "Unexpected PLAYER_INFO bit stream: " + hex(Arrays.copyOf(payload, Math.min(8, payload.length))));
            require((payload[3] & 255) == 0 && (payload[4] & 255) == 0, "The two skipped bytes are not zero");
            return decodeIcons(payload, 5);
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Transport did not encode bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unknown encrypted opcode " + opcode);
                    int size = kind.size();
                    if (size == -1) size = bytes.readUnsignedByte(); else if (size == -2) size = bytes.readUnsignedShort();
                    require(size >= 0 && size <= bytes.readableBytes(), "Truncated native frame " + kind);
                    byte[] body = new byte[size];
                    bytes.readBytes(body);
                    frames++;
                    if (kind == ServerPacket.PLAYER_INFO) playerInfo.add(body);
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null, "Transport failed");
        }

        public void close() { World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }

    // ------------------------------------------------------------------ helpers

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static byte[] hex(String value) {
        String compact = value.replace(" ", "");
        byte[] bytes = new byte[compact.length() / 2];
        for (int i = 0; i < bytes.length; i++)
            bytes[i] = (byte) Integer.parseInt(compact.substring(i * 2, i * 2 + 2), 16);
        return bytes;
    }

    private static String hex(byte[] value) {
        StringBuilder text = new StringBuilder();
        for (byte b : value) text.append(String.format("%02x ", b & 255));
        return text.toString().trim();
    }
}

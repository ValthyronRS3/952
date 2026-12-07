package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * The overhead prayer icon under a CROWDED region, which the single-player fixture of
 * {@link Native950PrayerIconAcceptance} cannot reach.
 *
 * <p>Round 2 proved the head-icon block on a world holding exactly one character. The world now
 * carries far more, so the question this program answers is the per-viewer suppression cache's
 * behaviour at scale: does a character who walks into a region full of praying players receive
 * every icon, once each, in slot order, and does a slot that changes hands not inherit the previous
 * occupant's icons?
 *
 * <p>Two defects were found by comparing the port with 910 {@code LocalPlayerUpdate} and are fixed
 * in {@code Native950PlayerInfo}; the unit regressions that fail without the fix are
 * {@code tests/modern947/Native950PrayerIconScaleTest.java}. This program is the end-to-end half:
 * real native characters, real ISAAC-ciphered frames off an embedded channel, and the icon bodies
 * read back out of the wire.
 *
 * <p>How a block is recognised: {@link Native950PlayerMasks#encode} composes the mask header and
 * then, in the client's consumption order, the head-icon block BEFORE the appearance block. The
 * needle this program searches for is therefore that block alone - the negated length byte and the
 * reversed, 0x80-biased body - which appears unchanged whether the character is being added (mask
 * 0x820, appearance and icons together) or is only changing an icon (mask 0x800). The needle
 * carries the sprite file, so two characters wearing different overheads have different needles.
 */
public final class Native950PrayerIconCrowdAcceptance {

    private static int checks, frames;

    /**
     * Eight characters, each with the prayers that make {@code Prayer.getPrayerHeadIcon()} return a
     * DIFFERENT file of sprite group 440, so every needle below is distinct: Protect from
     * Melee/Ranged/Magic (files 0/1/2), Retribution (3), Smite (4), Redemption (5), Protect from
     * Summoning alone (7) and Summoning stacked with Magic (10). The prayer numbers are the 910
     * engine's, as {@code Native950PrayerSlots} maps the catalogue onto them.
     */
    private static final int[][] CROWD_PRAYERS = {{13}, {12}, {11}, {14}, {16}, {15}, {10}, {10, 11}};
    private static final int[] CROWD_FILES = {0, 1, 2, 3, 4, 5, 7, 10};
    private static final int FIRST_CROWD_INDEX = 2, VIEWER_INDEX = 1;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950PrayerIconCrowdAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty(), "Fresh isolated JVM required");
            require(Native950PrayerIcons.verifyCacheBindings(),
                    "Head-icon bindings failed: " + Native950PrayerIcons.problem());
            try (Fixture f = new Fixture()) { live(f); }
            return null;
        }).get(240, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " crowded head-icon checks over " + frames
                + " parsed encrypted 950 frames; a character admitted into a region holding eight praying"
                + " players receives all eight overhead icons on the frame that adds them, once each and in"
                + " ascending slot order; an icon-only change on a standing neighbour still arrives when every"
                + " slot before it is idle; a settled crowd re-sends nothing; turning a neighbour's prayers off"
                + " clears exactly that neighbour; and a slot that changes hands carries the new occupant's"
                + " icons instead of the previous one's.");
        System.out.println("LIMIT: not seen rendered by the real client, and the crowd's prayers are switched"
                + " with the engine's own delayUsePrayer rather than encrypted clicks - the encrypted click"
                + " path for the viewer's own prayers is what Native950PrayerIconAcceptance proves. The render"
                + " budget's effect on a block is proved in the unit regression rather than here, because"
                + " spending it needs more distinct appearance bodies than eight characters produce.");
    }

    private static void live(Fixture f) {
        // (1) A character admitted into a crowded region. The crowd is already praying before the
        // viewer is admitted, so the PLAYER_INFO frame that ends the login burst is the one that
        // adds all eight, each carrying its appearance and its icons in one mask block.
        byte[] arrival = f.admitted;
        int[] positions = new int[CROWD_FILES.length];
        for (int i = 0; i < CROWD_FILES.length; i++) {
            positions[i] = indexOf(arrival, needle(CROWD_FILES[i]), 0);
            require(positions[i] >= 0, "The arrival frame carried no icon for slot " + (FIRST_CROWD_INDEX + i)
                    + " (group 440 file " + CROWD_FILES[i] + "): " + hex(arrival));
            require(count(arrival, needle(CROWD_FILES[i])) == 1,
                    "File " + CROWD_FILES[i] + " was sent more than once in one frame");
        }
        check("a viewer entering a region with eight praying players receives all eight icons on the adding frame");

        for (int i = 1; i < positions.length; i++)
            require(positions[i] > positions[i - 1],
                    "The icon blocks are not in ascending slot order: slot " + (FIRST_CROWD_INDEX + i)
                            + " at " + positions[i] + " follows " + positions[i - 1]);
        check("the eight icon blocks arrive in ascending player-slot order, matching the movement records");

        // (2) Settled: nothing changed, so nothing is re-sent.
        byte[] settled = f.frame();
        for (int file : CROWD_FILES)
            require(indexOf(settled, needle(file), 0) < 0, "A settled crowd re-sent the icon for file " + file);
        check("a settled crowd re-sends no icon block at all");

        // (3) The D2 case at real scale: the LAST slot changes only its overhead while every slot
        // before it stands still. Before the fix this was swallowed by the leading slots' skip run
        // and never arrived, on this frame or any later one.
        Player last = f.crowd[CROWD_PRAYERS.length - 1];
        // Protect from Melee closes Protect from Magic and keeps Protect from Summoning, so the
        // combined file goes 10 -> 8 - a file no other crowd member wears, so the needle is its own.
        last.getPrayer().delayUsePrayer(13, false);
        f.ticks(2);
        byte[] changed = null;
        for (int attempt = 0; attempt < 4 && changed == null; attempt++) {
            byte[] body = f.frame();
            if (indexOf(body, needle(8), 0) >= 0) changed = body;
        }
        require(changed != null, "An icon-only change on the last slot never reached the viewer");
        check("an icon-only change on the last slot arrives although every slot before it is idle");

        // (4) Only that neighbour changed, so only that neighbour's block is sent.
        for (int i = 0; i < CROWD_FILES.length - 1; i++)
            require(indexOf(changed, needle(CROWD_FILES[i]), 0) < 0,
                    "Changing one neighbour re-sent the icon of slot " + (FIRST_CROWD_INDEX + i));
        check("one neighbour's change re-sends exactly one block, not the whole crowd");

        // (5) A neighbour turning every prayer off sends the empty set, which is how the client
        // clears the overhead it holds.
        Player first = f.crowd[0];
        first.getPrayer().delayUsePrayer(13, false);
        f.ticks(2);
        byte[] cleared = null;
        for (int attempt = 0; attempt < 4 && cleared == null; attempt++) {
            byte[] body = f.frame();
            if (indexOf(body, emptyNeedle(), 0) >= 0) cleared = body;
        }
        require(cleared != null, "Turning a neighbour's prayers off never cleared their overhead");
        require(indexOf(cleared, needle(0), 0) < 0, "The cleared neighbour still sent file 0");
        check("a neighbour turning every prayer off sends the empty icon set that clears the overhead");

        // (6) Index reuse. The slot the first crowd member held is handed to a new character who
        // prays differently; the viewer must be told, not left with a suppressed cache entry.
        int reused = first.getIndex();
        f.leave(0);
        f.frame();                          // the removal record goes out
        Player replacement = f.join(reused, new int[] {15});   // Redemption: file 5
        require(replacement.getIndex() == reused, "The replacement did not take the freed slot");
        byte[] rejoined = null;
        for (int attempt = 0; attempt < 4 && rejoined == null; attempt++) {
            byte[] body = f.frame();
            if (count(body, needle(5)) > 0) rejoined = body;
        }
        require(rejoined != null, "A new occupant of a reused slot inherited the suppression of the old one");
        check("a slot that changes hands carries the new occupant's icons, not the previous occupant's");
    }

    // ------------------------------------------------------------------ needles

    /** The head-icon block for one overhead: sprite group 440, {@code file}, in slot 0. */
    private static byte[] needle(int file) {
        return block(Native950PlayerMasks.HeadIcons.empty().with(0, Native950PrayerIcons.PRAYER_SPRITES, file));
    }

    /** The head-icon block that clears every slot. */
    private static byte[] emptyNeedle() {
        return block(Native950PlayerMasks.HeadIcons.empty());
    }

    /**
     * {@code encode} of an icons-only update is the mask header (0x10 then 0x08, because 0x800
     * needs the byte-2 extension marker) followed by the block itself. The two header bytes are
     * dropped so the needle also matches inside an add, whose header is 0x30 0x08.
     */
    private static byte[] block(Native950PlayerMasks.HeadIcons icons) {
        byte[] encoded = Native950PlayerMasks.encode(Native950PlayerMasks.builder().headIcons(icons).build());
        require(encoded.length > 2 && (encoded[0] & 255) == 0x10 && (encoded[1] & 255) == 0x08,
                "An icons-only mask update is no longer 0x10 0x08 + block: " + hex(encoded));
        return Arrays.copyOfRange(encoded, 2, encoded.length);
    }

    private static int indexOf(byte[] haystack, byte[] needle, int from) {
        outer:
        for (int start = Math.max(0, from); start + needle.length <= haystack.length; start++) {
            for (int i = 0; i < needle.length; i++) if (haystack[start + i] != needle[i]) continue outer;
            return start;
        }
        return -1;
    }

    private static int count(byte[] haystack, byte[] needle) {
        int found = 0;
        for (int at = indexOf(haystack, needle, 0); at >= 0; at = indexOf(haystack, needle, at + 1)) found++;
        return found;
    }

    // ------------------------------------------------------------------ fixture

    private static final class Fixture implements AutoCloseable {
        final Native950Isaac cipher = new Native950Isaac(new int[]{59, 55, 50, 53});
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[]{9, 5, 0, 3}),
                new Native950Isaac(new int[]{59, 55, 50, 53}), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames entityFrames = new Native950EntityFrames();
        final List<byte[]> playerInfo = new ArrayList<byte[]>();
        final Player[] crowd = new Player[CROWD_PRAYERS.length];
        final List<Player> extras = new ArrayList<Player>();
        final Player viewer;
        byte[] admitted;
        int preX, preY, prePlane;

        Fixture() {
            // The crowd first, and praying, so the viewer's very first update frame is the one that
            // adds a whole busy region at once.
            for (int i = 0; i < CROWD_PRAYERS.length; i++) {
                crowd[i] = spawn("crowd-" + i, FIRST_CROWD_INDEX + i, 3215 + i % 4, 3256 + i / 4);
                for (int prayer : CROWD_PRAYERS[i]) crowd[i].getPrayer().delayUsePrayer(prayer, false);
            }
            for (int tick = 0; tick < 3; tick++) { WorldTasksManager.processTasks(); processCrowd(); }
            for (int i = 0; i < crowd.length; i++)
                require(crowd[i].getPrayer().getPrayerHeadIcon() == CROWD_FILES[i],
                        "Crowd member " + i + " wears file " + crowd[i].getPrayer().getPrayerHeadIcon()
                                + ", not the expected " + CROWD_FILES[i]);

            viewer = spawn("icon-crowd", VIEWER_INDEX, 3217, 3258);
            for (Native950Packets.Packet packet : entityFrames.admit(viewer,
                    new Native950World.SceneConfig(viewer.getX(), viewer.getY(), viewer.getPlane(), VIEWER_INDEX, 7, 0, 0, 0),
                    world()))
                channel.write(packet);
            drain();
            require(playerInfo.size() == 1, "The scene build did not produce exactly one PLAYER_INFO frame");
            admitted = playerInfo.get(0);
            playerInfo.clear();
            preX = viewer.getX(); preY = viewer.getY(); prePlane = viewer.getPlane();
        }

        private Player spawn(String name, int index, int x, int y) {
            Player player = Player.createNative950(name, new WorldTile(x, y, 0), new EmbeddedChannel());
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, index); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            player.getSkills().setXp(Skills.PRAYER, Skills.getXPForLevel(Skills.PRAYER, 99));
            player.getSkills().set(Skills.PRAYER, 99);
            player.getPrayer().setPrayerpoints(990);
            player.getAppearence().generateAppearenceData();
            player.getAppearence().generateIconsData();
            return player;
        }

        /** A character joining a slot that has just been freed, already praying when it joins. */
        Player join(int index, int[] prayers) {
            Player player = spawn("rejoin-" + index, index, 3215, 3257);
            extras.add(player);
            for (int prayer : prayers) player.getPrayer().delayUsePrayer(prayer, false);
            for (int tick = 0; tick < 3; tick++) { WorldTasksManager.processTasks(); processCrowd(); }
            return player;
        }

        void leave(int slot) {
            Player leaving = crowd[slot];
            crowd[slot] = null;
            World.removeNative950Player(leaving);
        }

        List<Player> world() {
            List<Player> players = new ArrayList<Player>();
            players.add(viewer);
            for (Player member : crowd) if (member != null) players.add(member);
            players.addAll(extras);
            return players;
        }

        /** Every character but the viewer takes its tick; the viewer's is taken by {@link #ticks}. */
        private void processCrowd() {
            for (Player member : crowd) if (member != null) { member.processEntity(); member.resetMasks(); }
            for (Player member : extras) { member.processEntity(); member.resetMasks(); }
        }

        void ticks(int n) {
            for (int i = 0; i < n; i++) {
                viewer.processEntity(); processCrowd(); WorldTasksManager.processTasks();
                viewer.resetMasks(); drain();
            }
        }

        /** One PLAYER_INFO frame as the viewer receives it. */
        byte[] frame() {
            playerInfo.clear();
            List<Player> players = world();
            entityFrames.beginFrames(players);
            entityFrames.encode(new Native950Frames.Frame(viewer, channel, players,
                    java.util.Collections.<com.rs.game.npc.NPC>emptyList(), null, false, 7, preX, preY, prePlane));
            channel.write(Native950Packets.tickEnd());
            drain();
            viewer.resetMasks();
            for (Player member : players) if (member != viewer) member.resetMasks();
            preX = viewer.getX(); preY = viewer.getY(); prePlane = viewer.getPlane();
            require(playerInfo.size() == 1, "Expected exactly one PLAYER_INFO frame, got " + playerInfo.size());
            return playerInfo.get(0);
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

        public void close() {
            for (Player member : crowd) if (member != null) World.removeNative950Player(member);
            for (Player member : extras) World.removeNative950Player(member);
            World.removeNative950Player(viewer);
            channel.finishAndReleaseAll();
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static String hex(byte[] value) {
        StringBuilder text = new StringBuilder();
        for (byte b : value) text.append(String.format("%02x ", b & 255));
        return text.toString().trim();
    }
}

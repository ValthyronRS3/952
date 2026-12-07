import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950Content;
import com.rs.game.player.client.Native950ItemCatalog;
import com.rs.game.player.client.Native950SaveStore;
import com.rs.game.player.client.Native950Session;
import com.rs.game.player.client.Native950World;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Characterises what actually leaves the socket during a native 950 world admission,
 * for a FRESH profile and for a RESTORED one, without changing any engine code.
 *
 * <p>The probe installs one outbound recorder at the HEAD end of the pipeline before
 * calling {@code Native950World.attach}. Netty runs outbound handlers from tail to head,
 * and {@code attachOnWorld} installs {@code Native950GameTransport} with {@code addLast},
 * so the transport always sits between the writer and this recorder once it exists.
 * The discriminator is therefore exact and needs no clock:
 *
 * <ul>
 *   <li>a message that reaches the recorder as a {@code Native950Packets.Packet} was
 *       written while NO transport was in the pipeline - it would leave the socket
 *       unframed and un-ciphered (on a real socket Netty would fail the write with
 *       "unsupported message type"), and</li>
 *   <li>a message that reaches it as a {@code ByteBuf} was framed and ISAAC-ciphered
 *       by the transport exactly as the client expects.</li>
 * </ul>
 *
 * <p>Each unframed write is recorded with its packet type, its payload and the engine
 * stack that produced it, so the caller is named rather than guessed at. The framed
 * byte stream of each phase is hashed so the fresh-profile wire can be compared
 * byte-for-byte before and after a fix.
 *
 * <pre>java ... SessionAdmissionProbe950 &lt;cachePath&gt; [outputDirectory]</pre>
 */
public final class SessionAdmissionProbe950 {
    private static final int NPC_X = 3217, NPC_Y = 3257, NPC_ID = 494;
    private static final String USERNAME = "sess_probe";

    public static void main(String[] args) throws Exception {
        if (args.length < 1) throw new IllegalArgumentException("Usage: SessionAdmissionProbe950 <flat-cache-directory> [outDir]");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Files.createDirectories(Paths.get("build"));
        Path directory = Files.createTempDirectory(Paths.get("build"), "session-admission-");
        Native950SaveStore saves = new Native950SaveStore(directory.resolve("profiles"));
        Native950World world = Native950World.getInstance();
        WorldTile start = new WorldTile(3222, 3222, 0);

        Phase fresh = run(world, saves, start, "FRESH");
        Phase restored = run(world, saves, start, "RESTORED");

        System.out.println();
        report(fresh);
        report(restored);

        if (args.length > 1) {
            Path out = Paths.get(args[1]);
            Files.createDirectories(out);
            Files.write(out.resolve("admission-fresh.hex"), hexDump(fresh.burst).getBytes(Charset.forName("US-ASCII")));
            Files.write(out.resolve("admission-restored.hex"), hexDump(restored.burst).getBytes(Charset.forName("US-ASCII")));
            Files.write(out.resolve("admission-fresh.frames"), String.valueOf(fresh.burstFrames).getBytes(Charset.forName("US-ASCII")));
            Files.write(out.resolve("admission-restored.frames"), String.valueOf(restored.burstFrames).getBytes(Charset.forName("US-ASCII")));
            System.out.println("Admission-burst wire dumps written to " + out.toAbsolutePath());
        }
        System.out.println();
        System.out.println("SUMMARY fresh.unframed=" + fresh.unframed.size()
                + " restored.unframed=" + restored.unframed.size()
                + " fresh.burstSha=" + sha256(fresh.burst)
                + " restored.burstSha=" + sha256(restored.burst));
        System.exit(0);
    }

    private static void report(Phase phase) {
        System.out.println("=== " + phase.name + " profile admission ===");
        System.out.println("  framed bytes      : " + phase.framed.length + " over " + phase.framedWrites + " writes"
                + " (the tail past the burst grows with wall-clock ticks and is NOT comparable)");
        System.out.println("  admission burst   : " + phase.burst.length + " bytes, " + phase.burstFrames.size()
                + " frames (sha256 " + sha256(phase.burst) + ")");
        System.out.println("  burst frames      : " + phase.burstFrames);
        System.out.println("  UNFRAMED writes   : " + phase.unframed.size());
        System.out.println("  facade drops      : " + phase.facadeDropped + " " + phase.droppedByMethod);
        System.out.println("  discarded ids     : " + phase.discardedIds);
        for (Unframed write : phase.unframed) {
            System.out.println("    [" + write.sequence + "] " + write.type + " payload=" + hex(write.payload));
            for (String frame : write.stack) System.out.println("        at " + frame);
        }
    }

    /**
     * Splits the recorded framed stream at the end of the admission burst: everything the
     * single {@code attachOnWorld} event-loop task wrote, up to and including the TICK_END
     * it finishes with. That prefix is produced by one ordered task and is therefore the
     * deterministic part of the wire; whatever the world tick writes afterwards depends on
     * how many ticks elapsed while the probe waited, so it is reported but never compared.
     */
    private static void splitBurst(Phase phase) {
        Native950Isaac cipher = new Native950Isaac(new int[] {997, 53, 2076, 544});
        byte[] bytes = phase.framed;
        int offset = 0;
        while (offset < bytes.length) {
            int start = offset;
            int opcode = ((bytes[offset++] & 255) - cipher.getAsInt()) & 255;
            if (opcode >= 128) opcode = ((opcode - 128) << 8) | (((bytes[offset++] & 255) - cipher.getAsInt()) & 255);
            ServerPacket packet = null;
            for (ServerPacket candidate : ServerPacket.values()) if (candidate.opcode() == opcode) packet = candidate;
            if (packet == null) { phase.burstFrames.add("UNKNOWN:" + opcode); break; }
            int size = packet.size();
            if (size == -1) size = bytes[offset++] & 255;
            else if (size == -2) { size = ((bytes[offset] & 255) << 8) | (bytes[offset + 1] & 255); offset += 2; }
            if (offset + size > bytes.length) { phase.burstFrames.add("TRUNCATED:" + packet); break; }
            offset += size;
            phase.burstFrames.add(packet.name());
            if (packet == ServerPacket.SERVER_TICK_END) {
                phase.burst = java.util.Arrays.copyOfRange(bytes, 0, offset);
                return;
            }
            if (start == offset) break;
        }
        phase.burst = bytes.clone();
    }

    private static Phase run(Native950World world, Native950SaveStore saves, WorldTile start, String name) throws Exception {
        Phase phase = new Phase(name);
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.pipeline().addLast("probe-recorder", new Recorder(phase));
        Native950Isaac incoming = new Native950Isaac(new int[] {947, 3, 2026, 494});
        Native950Isaac outgoing = new Native950Isaac(new int[] {997, 53, 2076, 544});
        CompletableFuture<Native950Session> future = world.attach(channel, USERNAME, incoming, outgoing,
                new byte[] {0}, new Native950World.SceneConfig(start.getX(), start.getY(), 0, 1, 7, 0, 0, 0),
                Collections.<Native950Packets.Packet>emptyList(), content(), saves);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (!future.isDone() && System.nanoTime() < deadline) { channel.runPendingTasks(); Thread.sleep(20); }
        future.get(5, TimeUnit.SECONDS);
        Native950Session.Snapshot snapshot = world.snapshot().get(5, TimeUnit.SECONDS);
        phase.facadeDropped = snapshot.facadeDropped;
        phase.droppedByMethod = String.valueOf(snapshot.droppedByMethod);
        phase.discardedIds = String.valueOf(snapshot.noopIdsByMethod);
        // Let a few real world ticks run so the post-login steady state is included too.
        long ticks = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (System.nanoTime() < ticks) { channel.runPendingTasks(); drain(channel); Thread.sleep(20); }
        channel.close();
        deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (world.reservedSlots() > 0 && System.nanoTime() < deadline) { channel.runPendingTasks(); drain(channel); Thread.sleep(20); }
        channel.runPendingTasks();
        drain(channel);
        channel.finishAndReleaseAll();
        if (world.reservedSlots() != 0) throw new AssertionError("World reservation not released after " + name);
        if (!World.getPlayers().isEmpty()) throw new AssertionError("Player not removed after " + name);
        splitBurst(phase);
        return phase;
    }

    private static void drain(EmbeddedChannel channel) {
        Object item;
        while ((item = channel.readOutbound()) != null) io.netty.util.ReferenceCountUtil.release(item);
    }

    private static final class Phase {
        final String name;
        final List<Unframed> unframed = new ArrayList<Unframed>();
        final ByteArrayOutputStream framedStream = new ByteArrayOutputStream();
        int framedWrites, sequence;
        long facadeDropped;
        String droppedByMethod = "", discardedIds = "";
        byte[] framed = new byte[0], burst = new byte[0];
        final List<String> burstFrames = new ArrayList<String>();
        Phase(String name) { this.name = name; }
    }

    private static final class Unframed {
        final int sequence; final String type; final byte[] payload; final List<String> stack;
        Unframed(int sequence, String type, byte[] payload, List<String> stack) {
            this.sequence = sequence; this.type = type; this.payload = payload; this.stack = stack;
        }
    }

    private static final class Recorder extends ChannelOutboundHandlerAdapter {
        private final Phase phase;
        Recorder(Phase phase) { this.phase = phase; }
        @Override public void write(ChannelHandlerContext ctx, Object message, ChannelPromise promise) throws Exception {
            phase.sequence++;
            if (message instanceof Native950Packets.Packet) {
                Native950Packets.Packet packet = (Native950Packets.Packet) message;
                phase.unframed.add(new Unframed(phase.sequence, String.valueOf(packet.type()), packet.payload(), stack()));
            } else if (message instanceof ByteBuf) {
                ByteBuf buffer = (ByteBuf) message;
                byte[] bytes = new byte[buffer.readableBytes()];
                buffer.getBytes(buffer.readerIndex(), bytes);
                phase.framedStream.write(bytes, 0, bytes.length);
                phase.framed = phase.framedStream.toByteArray();
                phase.framedWrites++;
            }
            ctx.write(message, promise);
        }
    }

    private static List<String> stack() {
        List<String> frames = new ArrayList<String>();
        for (StackTraceElement element : new Throwable().getStackTrace()) {
            String line = element.toString();
            if (line.startsWith("io.netty.") || line.startsWith("SessionAdmissionProbe950")) continue;
            frames.add(line);
            if (frames.size() >= 14) break;
        }
        return frames;
    }

    private static Native950Content content() {
        Native950ItemCatalog items = new Native950ItemCatalog(Arrays.asList(
                new Native950ItemCatalog.Entry(995, "Coins", true, new String[] {"Add to pouch"}),
                new Native950ItemCatalog.Entry(1511, "Logs", false, new String[] {"Craft"}),
                new Native950ItemCatalog.Entry(315, "Shrimps", false, new String[] {"Eat"})));
        int[] amounts = new int[11];
        amounts[1] = amounts[2] = 1; amounts[3] = 5; amounts[4] = 10; amounts[7] = Integer.MAX_VALUE;
        return new Native950Content(items, new Native950Content.BankUi(517, 201, 15, 317, 39,
                amounts, amounts, Collections.<Native950Packets.Packet>emptyList(),
                Collections.<Native950Packets.Packet>emptyList()),
                new Native950Content.BankerNpc(NPC_ID, "Banker", NPC_X, NPC_Y, 0, 1, 1, 3));
    }

    private static String hex(byte[] bytes) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < bytes.length && i < 64; i++) text.append(String.format("%02x", bytes[i] & 255));
        if (bytes.length > 64) text.append("...(").append(bytes.length).append(" bytes)");
        return text.length() == 0 ? "<empty>" : text.toString();
    }

    private static String hexDump(byte[] bytes) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            text.append(String.format("%02x", bytes[i] & 255));
            if ((i & 31) == 31) text.append('\n');
        }
        text.append('\n');
        return text.toString();
    }

    private static String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            StringBuilder text = new StringBuilder();
            for (byte value : hash) text.append(String.format("%02x", value & 255));
            return text.toString();
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private SessionAdmissionProbe950() { }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950AdmissionBuffer;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * The admission window: what a native 950 world admission actually puts on the wire, for a fresh
 * profile and for a restored one, at frame level.
 *
 * <p>A recorder is installed at the HEAD end of the pipeline before {@code Native950World.attach}
 * is called. Netty runs outbound handlers from tail to head and the transport is inserted between
 * the admission buffer and the head, so once the transport exists everything reaching the recorder
 * is a framed, ISAAC-ciphered {@code ByteBuf}. A {@code Native950Packets.Packet} arriving there
 * instead is a packet that was written with NO transport to frame it - the exact defect this
 * program is the regression for. On the round-3 baseline `6761b31` phase 2 below fails with eleven
 * such packets, every one of them a quest varp or varbit published from inside the
 * {@code Native950Session} constructor by {@code Native950PlayerBinder.restore}.
 *
 * <p>Five phases:
 * <ol>
 *   <li>A brand new profile. Nothing unframed, and its admission burst is exactly the login frames
 *       plus the two melee recast defaults, with their exact values and replay order asserted.</li>
 *   <li>The same profile reconnecting with real saved quest progress. Nothing unframed, and the
 *       restored value is on the wire, framed, AFTER the login frames and BEFORE the tick end.</li>
 *   <li>A brand new profile with the same name against an empty store: its admission burst must be
 *       byte-identical to phase 1's, which is what "the fresh-profile path is unchanged" means.</li>
 *   <li>A profile with every registered quest complete - the worst case the admission window can
 *       actually see - measured against the buffer's bound, and against phase 2: the load must
 *       come from the registered publishers, not from what the save carries.</li>
 *   <li>The hard-error guard: with {@code Native950AdmissionBuffer.setUnattachedFatal(true)} a
 *       facade write on a live channel that has neither a transport nor a holding buffer throws
 *       instead of being counted and forgotten.</li>
 * </ol>
 *
 * <p>Opens no listener, authenticates nothing and writes only into a temporary directory under
 * {@code build/}.
 */
public final class Native950SessionAdmissionAcceptance {
    private static final int NPC_X = 3217, NPC_Y = 3257, NPC_ID = 494;
    private static final String NAME = "sess_adm", RICH_NAME = "sess_rich";
    /** Sheep Shearer: the restored value this program follows all the way to the wire. */
    private static final int QUEST_KEY = Native950SheepShearer.QUEST_KEY;
    private static final int QUEST_VARP = Native950SheepShearer.QUEST_VARP;
    private static final int QUEST_COMPLETE = Native950SheepShearer.COMPLETE;

    /**
     * Every quest this port registers, at its own completed stage: the richest profile this tree
     * can save in the only dimension that reaches the admission window. The key set is asserted
     * against {@link Native950QuestRegistry#implementedKeys()}, so registering a new quest fails
     * this program until the admission load has been re-measured with it.
     */
    private static final int[][] COMPLETED_QUESTS = {
            {Native950CooksAssistant.QUEST_KEY, Native950CooksAssistant.COMPLETE},
            {Native950DruidicRitual.QUEST_KEY, Native950DruidicRitual.COMPLETE},
            {Native950SheepShearer.QUEST_KEY, Native950SheepShearer.COMPLETE},
            {Native950WitchsPotion.QUEST_KEY, Native950WitchsPotion.COMPLETE},
            {Native950RestlessGhost.QUEST_KEY, Native950RestlessGhost.COMPLETE},
            {Native950GoblinDiplomacy.QUEST_KEY, Native950GoblinDiplomacy.COMPLETE},
            {Native950VampyreSlayer.QUEST_KEY, Native950VampyreSlayer.COMPLETE},
            {Native950ErnestTheChicken.QUEST_KEY, Native950ErnestTheChicken.COMPLETE},
            {Native950GertrudesCat.QUEST_KEY, Native950GertrudesCat.COMPLETE},
    };

    public static void main(String[] args) throws Exception {
        if (args.length < 1) throw new IllegalArgumentException("Usage: Native950SessionAdmissionAcceptance <flat-cache-directory>");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        boolean fatalBefore = Native950AdmissionBuffer.isUnattachedFatal();
        Native950AdmissionBuffer.setUnattachedFatal(true);
        try {
            Files.createDirectories(Paths.get("build"));
            Path directory = Files.createTempDirectory(Paths.get("build"), "session-admission-");
            Native950World world = Native950World.getInstance();
            WorldTile start = new WorldTile(3222, 3222, 0);

            // ---------------------------------------------------------- 1: a new profile
            Native950SaveStore saves = new Native950SaveStore(directory.resolve("profiles"));
            Attach fresh = new Attach(world, saves, NAME, start);
            requireNothingUnframed(fresh, "fresh profile");
            require(fresh.burstFrames.equals(Arrays.asList("REBUILD_NORMAL", "PLAYER_INFO", "VARP_LARGE", "VARP_LARGE", "SERVER_TICK_END")),
                    "A new profile's admission burst must contain only the login frames and two melee recast defaults, saw " + fresh.burstFrames);
            require(Arrays.equals(fresh.burstPayloads.get(2), Native950Packets.varp(12643, 0).payload())
                            && Arrays.equals(fresh.burstPayloads.get(3), Native950Packets.varp(12646, 0).payload()),
                    "Fresh admission must clear Slaughter then Massacre recasts after PLAYER_INFO and before SERVER_TICK_END");
            requireWithinAdmissionBounds(fresh.replayedFrames(), fresh.replayedPayloadBytes(), "a fresh profile");
            // Real saved progress, so the reconnect below restores a value and not a default.
            setQuestStage(world, QUEST_COMPLETE);
            fresh.awaitCheckpoint();
            require(questStage(world) == QUEST_COMPLETE, "The staged quest row must be live before the save");
            fresh.close();
            System.out.println("PASS: a new profile's admission burst is the login frames plus two exact melee recast defaults ("
                    + fresh.burst.length + " bytes, " + fresh.burstFrames + ")");

            // ---------------------------------------------------------- 2: the same profile returning
            Attach back = new Attach(world, saves, NAME, start);
            requireNothingUnframed(back, "restored profile");
            require(questStage(world) == QUEST_COMPLETE,
                    "The restored profile must carry the saved quest stage, saw " + questStage(world));
            byte[] expected = Native950Packets.varp(QUEST_VARP, QUEST_COMPLETE).payload();
            int at = back.indexOfFrame(ServerPacket.VARP_LARGE, expected);
            require(at >= 0, "The restored quest varp never reached the wire; burst was " + back.burstFrames);
            int login = back.burstFrames.indexOf("PLAYER_INFO");
            int end = back.burstFrames.indexOf("SERVER_TICK_END");
            require(login >= 0 && end > login, "The admission burst must still carry the login frames");
            require(at > login && at < end,
                    "Restored state must be replayed AFTER the login frames and BEFORE the tick end, saw index "
                            + at + " of " + back.burstFrames);
            require(back.burstFrames.size() > fresh.burstFrames.size(),
                    "A restored profile must carry more than a fresh one; saw " + back.burstFrames);
            int replayed = back.replayedFrames();
            int replayedBytes = back.replayedPayloadBytes();
            requireWithinAdmissionBounds(replayed, replayedBytes, "a restored profile");
            back.close();
            System.out.println("PASS: a returning profile replays " + replayed + " framed packets / " + replayedBytes
                    + " payload bytes behind the login burst, including varp " + QUEST_VARP + "=" + QUEST_COMPLETE);

            // ---------------------------------------------------------- 3: the fresh path is unchanged
            Native950SaveStore second = new Native950SaveStore(directory.resolve("profiles2"));
            Attach again = new Attach(world, second, NAME, start);
            requireNothingUnframed(again, "second new profile");
            require(again.burstFrames.equals(fresh.burstFrames),
                    "The fresh admission burst changed shape: " + fresh.burstFrames + " -> " + again.burstFrames);
            require(Arrays.equals(again.burst, fresh.burst),
                    "The fresh admission burst is not byte-stable: " + fresh.burst.length + " vs " + again.burst.length + " bytes");
            again.close();
            System.out.println("PASS: two new profiles produce a byte-identical admission burst ("
                    + again.burst.length + " bytes)");

            // -------------------------------------- 4: the richest profile this tree can save
            // The buffer's bound is only meaningful against a worst case. The admission window is
            // reached by the quest publishers and the fixed melee recast defaults, and each
            // publisher writes a fixed number of absolute varp/varbit sets whatever the value, so
            // the worst case is "every registered quest carries progress" - not "a big save".
            // This phase saves exactly that and measures the load again: it must be the same.
            requireEveryRegisteredQuestIsCovered();
            Native950SaveStore richStore = new Native950SaveStore(directory.resolve("profiles3"));
            Attach rich = new Attach(world, richStore, RICH_NAME, start);
            requireNothingUnframed(rich, "rich fresh profile");
            completeEveryQuest(world);
            rich.awaitCheckpoint();
            rich.close();
            Attach richBack = new Attach(world, richStore, RICH_NAME, start);
            requireNothingUnframed(richBack, "rich restored profile");
            int richReplayed = richBack.replayedFrames();
            int richBytes = richBack.replayedPayloadBytes();
            requireWithinAdmissionBounds(richReplayed, richBytes, "a profile with every quest complete");
            require(richReplayed == replayed && richBytes == replayedBytes,
                    "The admission load must depend on the registered publishers, not on what the save carries: "
                            + replayed + " writes / " + replayedBytes + " bytes for one completed quest against "
                            + richReplayed + " / " + richBytes + " for all " + COMPLETED_QUESTS.length);
            richBack.close();
            System.out.println("PASS: every quest complete still replays " + richReplayed + " packets / " + richBytes
                    + " payload bytes - " + (Native950AdmissionBuffer.DEFAULT_MAX_PACKETS / Math.max(1, richReplayed))
                    + "x inside the " + Native950AdmissionBuffer.DEFAULT_MAX_PACKETS + " packet / "
                    + Native950AdmissionBuffer.DEFAULT_MAX_BYTES + " byte bound");

            // ---------------------------------------------------------- 5: the hard-error guard
            EmbeddedChannel bare = new EmbeddedChannel();
            Player orphan = Player.createNative950("sess_bare", start, bare);
            boolean threw = false;
            try {
                orphan.getPackets().sendRunEnergy();
            } catch (IllegalStateException refused) {
                threw = refused.getMessage() != null && refused.getMessage().contains("transport not attached");
            }
            bare.finishAndReleaseAll();
            require(threw, "A facade write with no transport and no admission buffer must be a hard error in tests");
            System.out.println("PASS: an unattached facade write is a hard error while unattachedFatal is on");

            require(world.reservedSlots() == 0 && World.getPlayers().isEmpty(),
                    "Every admission must release its slot");
            System.out.println("PASS: native 950 admission never writes an unframed packet, for a new or a restored profile");
        } finally {
            Native950AdmissionBuffer.setUnattachedFatal(fatalBefore);
        }
        System.exit(0);
    }

    private static void requireNothingUnframed(Attach attach, String phase) {
        require(attach.unframed.isEmpty(), "A " + phase + " admission wrote " + attach.unframed.size()
                + " packet(s) with no transport to frame them: " + attach.unframed);
    }

    /** What is replayed has to fit what the buffer will hold, with the margin printed, not assumed. */
    private static void requireWithinAdmissionBounds(int packets, int bytes, String phase) {
        require(packets > 0, "Nothing was replayed for " + phase + ", so this phase measures nothing");
        require(packets <= Native950AdmissionBuffer.DEFAULT_MAX_PACKETS && bytes <= Native950AdmissionBuffer.DEFAULT_MAX_BYTES,
                "The admission of " + phase + " holds " + packets + " writes / " + bytes
                        + " payload bytes, past the buffer's " + Native950AdmissionBuffer.DEFAULT_MAX_PACKETS + " / "
                        + Native950AdmissionBuffer.DEFAULT_MAX_BYTES + " bound: raise the bound or publish less");
    }

    /** A quest registered after this program was written must re-measure the admission load. */
    private static void requireEveryRegisteredQuestIsCovered() {
        java.util.Set<Integer> covered = new java.util.HashSet<Integer>();
        for (int[] row : COMPLETED_QUESTS) covered.add(Integer.valueOf(row[0]));
        // QUESTS100: every other registered quest module (the housing tutorial, every landed table module) is staged by
        // its own completedState in completeEveryQuest, so a landed quest never edits this program.
        for (Native950QuestModule m : Native950QuestRegistry.modules()) covered.add(Integer.valueOf(m.key()));
        java.util.Set<Integer> registered = new java.util.HashSet<Integer>(Native950QuestRegistry.implementedKeys());
        require(covered.equals(registered), "The worst-case profile must carry every registered quest; covered "
                + covered + " against registered " + registered);
    }

    /** Sets every registered quest to its completed stage on the live session's player. */
    private static void completeEveryQuest(Native950World world) throws Exception {
        world.execute(() -> {
            Player player = nativePlayer();
            java.util.Set<Integer> listed = new java.util.HashSet<Integer>();
            for (int[] row : COMPLETED_QUESTS) { Native950QuestProgress.set(player, row[0], row[1], 0); listed.add(row[0]); }
            for (Native950QuestModule m : Native950QuestRegistry.modules()) if (!listed.contains(m.key())) m.devComplete(player); // QUESTS100
            return null;
        }).get(10, TimeUnit.SECONDS);
    }

    /** Sets the quest row on the live session's player, on the world thread. */
    private static void setQuestStage(Native950World world, int stage) throws Exception {
        world.execute(() -> {
            Player player = nativePlayer();
            Native950QuestProgress.set(player, QUEST_KEY, stage, 0);
            return null;
        }).get(10, TimeUnit.SECONDS);
    }

    private static int questStage(Native950World world) throws Exception {
        return world.execute(() -> Integer.valueOf(Native950QuestProgress.stage(nativePlayer(), QUEST_KEY)))
                .get(10, TimeUnit.SECONDS).intValue();
    }

    /**
     * The one attached native character. A persistent profile is stored under
     * {@code Native950Save.canonicalUsername}, so the Player's username is the canonical form of
     * {@link #NAME} rather than {@code NAME} itself; this program admits exactly one session at a
     * time, so identity is asserted by count rather than by string.
     */
    private static Player nativePlayer() {
        Player found = null;
        for (Player player : World.getPlayers()) {
            if (player == null || !player.isNative950()) continue;
            if (found != null) throw new AssertionError("More than one native 950 character is attached");
            found = player;
        }
        if (found == null) throw new AssertionError("No attached native 950 character");
        return found;
    }

    /** One admission on its own embedded channel, with the head-end recorder installed first. */
    private static final class Attach implements AutoCloseable {
        private final Native950World world;
        private final EmbeddedChannel channel = new EmbeddedChannel();
        private final ByteArrayOutputStream framedStream = new ByteArrayOutputStream();
        final List<String> unframed = new ArrayList<String>();
        final List<String> burstFrames = new ArrayList<String>();
        final List<byte[]> burstPayloads = new ArrayList<byte[]>();
        byte[] burst = new byte[0];

        Attach(Native950World world, Native950SaveStore saves, String username, WorldTile start) throws Exception {
            this.world = world;
            channel.pipeline().addLast("admission-recorder", new ChannelOutboundHandlerAdapter() {
                @Override public void write(ChannelHandlerContext ctx, Object message, ChannelPromise promise) throws Exception {
                    if (message instanceof Native950Packets.Packet) {
                        unframed.add(String.valueOf(((Native950Packets.Packet) message).type()));
                    } else if (message instanceof ByteBuf) {
                        ByteBuf buffer = (ByteBuf) message;
                        byte[] bytes = new byte[buffer.readableBytes()];
                        buffer.getBytes(buffer.readerIndex(), bytes);
                        framedStream.write(bytes, 0, bytes.length);
                    }
                    ctx.write(message, promise);
                }
            });
            CompletableFuture<Native950Session> future = world.attach(channel, username,
                    new Native950Isaac(new int[] {947, 3, 2026, 494}), new Native950Isaac(new int[] {997, 53, 2076, 544}),
                    new byte[] {0}, new Native950World.SceneConfig(start.getX(), start.getY(), 0, 1, 7, 0, 0, 0),
                    Collections.<Native950Packets.Packet>emptyList(), content(), saves);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            while (!future.isDone() && System.nanoTime() < deadline) { pump(); Thread.sleep(20); }
            future.get(5, TimeUnit.SECONDS);
            pump();
            splitBurst();
        }

        /** Waits for the session to commit a checkpoint, so the staged quest row is on disk. */
        void awaitCheckpoint() throws Exception {
            long before = world.snapshot().get(5, TimeUnit.SECONDS).checkpoints;
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (System.nanoTime() < deadline) {
                pump();
                if (world.snapshot().get(5, TimeUnit.SECONDS).checkpoints > before) return;
                Thread.sleep(20);
            }
            throw new AssertionError("The session never committed a checkpoint for the staged quest row");
        }

        /**
         * Frames between the last login frame and the tick end: exactly what the admission buffer
         * replayed. Measured from the wire, so it needs nothing from the buffer itself.
         */
        int replayedFrames() {
            return replayEnd() - replayStart();
        }

        /** Payload bytes of those frames, counted the way the buffer's byte bound counts them. */
        int replayedPayloadBytes() {
            int bytes = 0;
            for (int i = replayStart(); i < replayEnd(); i++) bytes += burstPayloads.get(i).length;
            return bytes;
        }

        private int replayStart() {
            int login = burstFrames.indexOf("PLAYER_INFO");
            require(login >= 0, "The admission burst carries no login frames: " + burstFrames);
            return login + 1;
        }

        private int replayEnd() {
            int end = burstFrames.indexOf("SERVER_TICK_END");
            require(end > 0, "The admission burst never reached its tick end: " + burstFrames);
            return end;
        }

        /** The first frame of this type whose payload equals {@code payload}, or -1. */
        int indexOfFrame(ServerPacket type, byte[] payload) {
            for (int i = 0; i < burstFrames.size(); i++)
                if (burstFrames.get(i).equals(type.name()) && Arrays.equals(burstPayloads.get(i), payload)) return i;
            return -1;
        }

        /**
         * Everything the single {@code attachOnWorld} event-loop task wrote, up to and including the
         * TICK_END it ends with. That prefix is one ordered task and is deterministic; what the
         * world tick writes afterwards depends on how many ticks elapsed and is not compared.
         */
        private void splitBurst() {
            Native950Isaac cipher = new Native950Isaac(new int[] {997, 53, 2076, 544});
            byte[] bytes = framedStream.toByteArray();
            int offset = 0;
            while (offset < bytes.length) {
                int opcode = ((bytes[offset++] & 255) - cipher.getAsInt()) & 255;
                if (opcode >= 128) opcode = ((opcode - 128) << 8) | (((bytes[offset++] & 255) - cipher.getAsInt()) & 255);
                ServerPacket packet = null;
                for (ServerPacket candidate : ServerPacket.values()) if (candidate.opcode() == opcode) packet = candidate;
                require(packet != null, "Unknown or cipher-misaligned admission opcode " + opcode);
                int size = packet.size();
                if (size == -1) size = bytes[offset++] & 255;
                else if (size == -2) { size = ((bytes[offset] & 255) << 8) | (bytes[offset + 1] & 255); offset += 2; }
                require(offset + size <= bytes.length, "Truncated admission frame " + packet);
                burstFrames.add(packet.name());
                burstPayloads.add(Arrays.copyOfRange(bytes, offset, offset + size));
                offset += size;
                if (packet == ServerPacket.SERVER_TICK_END) { burst = Arrays.copyOfRange(bytes, 0, offset); return; }
            }
            burst = bytes;
            throw new AssertionError("The admission burst never reached its tick end: " + burstFrames);
        }

        void pump() {
            channel.runPendingTasks();
            Object item;
            while ((item = channel.readOutbound()) != null) ReferenceCountUtil.release(item);
        }

        @Override public void close() throws Exception {
            channel.close();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (world.reservedSlots() > 0 && System.nanoTime() < deadline) { pump(); Thread.sleep(20); }
            pump();
            channel.finishAndReleaseAll();
            require(world.reservedSlots() == 0, "World reservation must be released after the admission closes");
        }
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

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    private Native950SessionAdmissionAcceptance() { }
}

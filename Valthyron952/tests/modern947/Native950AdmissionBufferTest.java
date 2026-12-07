package modern947;

import com.rs.network.modern.Native950AdmissionBuffer;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelFuture;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * The admission buffer's ordering and bounds, with no world, cache or session involved.
 *
 * <p>What the class has to guarantee is small and exact: nothing a session writes before its
 * transport exists is lost, nothing it wrote then overtakes the login frames, the queue cannot
 * grow without limit, and an overflow or a dead channel is a reported failure rather than a silent
 * drop. Each of those is one test below.
 */
public class Native950AdmissionBufferTest {

    private final boolean fatalBefore = Native950AdmissionBuffer.isUnattachedFatal();

    @After public void restoreFlag() { Native950AdmissionBuffer.setUnattachedFatal(fatalBefore); }

    private static EmbeddedChannel channelWith(Native950AdmissionBuffer buffer) {
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.pipeline().addLast(Native950AdmissionBuffer.HANDLER_NAME, buffer);
        return channel;
    }

    private static Native950Packets.Packet varbit(int id, int value) {
        return Native950Packets.varbitSmall(id, value);
    }

    private static List<Object> drain(EmbeddedChannel channel) {
        List<Object> out = new ArrayList<Object>();
        Object item;
        while ((item = channel.readOutbound()) != null) out.add(item);
        return out;
    }

    @Test public void holdsEveryWriteUntilTheTransportExists() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer();
        EmbeddedChannel channel = channelWith(buffer);
        channel.write(varbit(13366, 1));
        channel.write(varbit(13372, 2));
        channel.flush();
        assertEquals("nothing may leave while the buffer is holding", 0, drain(channel).size());
        assertEquals(2, buffer.heldWrites());
        assertEquals(0, buffer.flushedWrites());
        assertNotNull("a holding buffer must be discoverable from the channel",
                Native950AdmissionBuffer.holding(channel));
        channel.finishAndReleaseAll();
    }

    @Test public void replaysHeldWritesInArrivalOrderBehindTheLoginFrames() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer();
        EmbeddedChannel channel = channelWith(buffer);
        Native950Packets.Packet first = varbit(13366, 1), second = varbit(13372, 2);
        channel.write(first);
        channel.write(second);
        // The transport is now installed and the admission task writes the login burst itself.
        buffer.admitLoginFrames();
        Native950Packets.Packet login = varbit(1893, 1);
        buffer.writeLoginFrame(login);
        buffer.flush();
        channel.flush();
        List<Object> out = drain(channel);
        assertEquals(3, out.size());
        assertSame("the login frame must go first", login, out.get(0));
        assertSame("held writes replay in arrival order", first, out.get(1));
        assertSame(second, out.get(2));
        assertEquals(2, buffer.flushedWrites());
        assertEquals("no ordinary write raced this burst", 0, buffer.racedWrites());
        assertNull("a flushed buffer is no longer holding", Native950AdmissionBuffer.holding(channel));
        channel.finishAndReleaseAll();
    }

    /**
     * The window the round-2 verify pass left open: between the transport going in and the flush,
     * a write from another thread used to pass straight through and land AHEAD of packets queued
     * before it. It is now held like any other, so arrival order survives.
     */
    @Test public void aWriteRacingTheLoginBurstIsHeldAndReplayedInArrivalOrder() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer();
        EmbeddedChannel channel = channelWith(buffer);
        Native950Packets.Packet early = varbit(13366, 1);
        channel.write(early);
        buffer.admitLoginFrames();
        Native950Packets.Packet login = varbit(1893, 1);
        buffer.writeLoginFrame(login);
        // A world-thread write arriving in the middle of the login burst.
        Native950Packets.Packet racer = varbit(13372, 2);
        channel.write(racer);
        Native950Packets.Packet secondLogin = varbit(1894, 1);
        buffer.writeLoginFrame(secondLogin);
        buffer.flush();
        channel.flush();
        List<Object> out = drain(channel);
        assertEquals(4, out.size());
        assertSame("login frames stay contiguous", login, out.get(0));
        assertSame(secondLogin, out.get(1));
        assertSame("a packet queued before the burst still goes first of the replay", early, out.get(2));
        assertSame("the racing write goes last, where it arrived", racer, out.get(3));
        assertEquals(1, buffer.racedWrites());
        assertEquals(2, buffer.flushedWrites());
        channel.finishAndReleaseAll();
    }

    @Test public void loginFramesAreRefusedOutsideTheAdmissionWindow() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer();
        EmbeddedChannel channel = channelWith(buffer);
        try {
            buffer.writeLoginFrame(varbit(1893, 1));
            fail("a login frame written before the transport exists could not be framed");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("admission window"));
        }
        buffer.admitLoginFrames();
        buffer.flush();
        try {
            buffer.writeLoginFrame(varbit(1893, 1));
            fail("a packet written after the flush is not a login frame");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("admission window"));
        }
        channel.finishAndReleaseAll();
    }

    /**
     * After the flush the handler stays in the pipeline as the watchdog, but it must not pay for a
     * pipeline scan per packet: it follows the transport's own context. With the transport in
     * place a write is framed and counts as nothing; once the transport is gone the very next
     * packet is counted as unframed.
     */
    @Test public void theWatchdogFollowsTheTransportContext() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer();
        EmbeddedChannel channel = channelWith(buffer);
        Native950GameTransport transport =
                Native950GameTransport.afterAuthentication(new int[] {947, 3, 2026, 494}, Thread.currentThread());
        channel.pipeline().addBefore(Native950AdmissionBuffer.HANDLER_NAME, "transport", transport);
        buffer.admitLoginFrames();
        buffer.flush();
        channel.writeAndFlush(varbit(13366, 1));
        assertEquals("a framed write is not an unframed one", 0, buffer.unframedAfterFlush());
        Object framed = channel.readOutbound();
        assertTrue("the transport must have turned the packet into bytes, saw " + framed, framed instanceof ByteBuf);
        ((ByteBuf) framed).release();
        channel.pipeline().remove(transport);
        channel.writeAndFlush(varbit(13372, 1));
        assertEquals("a packet written once the transport is gone must be counted", 1, buffer.unframedAfterFlush());
        channel.finishAndReleaseAll();
    }

    @Test public void writesAfterTheFlushPassStraightThrough() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer();
        EmbeddedChannel channel = channelWith(buffer);
        buffer.admitLoginFrames();
        buffer.flush();
        Native950Packets.Packet later = varbit(13366, 3);
        channel.writeAndFlush(later);
        List<Object> out = drain(channel);
        assertEquals(1, out.size());
        assertSame(later, out.get(0));
        assertEquals(0, buffer.heldWrites());
        channel.finishAndReleaseAll();
    }

    @Test public void aSecondFlushIsANoOp() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer();
        EmbeddedChannel channel = channelWith(buffer);
        channel.write(varbit(13366, 1));
        buffer.admitLoginFrames();
        buffer.flush();
        buffer.flush();
        channel.flush();
        assertEquals(1, drain(channel).size());
        assertEquals(1, buffer.flushedWrites());
        channel.finishAndReleaseAll();
    }

    @Test public void tooManyPacketsFailTheWriteAndThenTheFlush() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer(2, 4096);
        EmbeddedChannel channel = channelWith(buffer);
        channel.write(varbit(13366, 1));
        channel.write(varbit(13367, 1));
        ChannelFuture refused = channel.write(varbit(13368, 1));
        assertFalse("an overflowing write must not be reported as accepted", refused.isSuccess());
        assertNotNull(refused.cause());
        assertTrue(refused.cause().getMessage().contains("overflowed"));
        assertEquals(2, buffer.heldWrites());
        buffer.admitLoginFrames();
        try {
            buffer.flush();
            fail("an overflowed admission must fail rather than log in with a hole in its state");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("overflowed"));
        }
        channel.finishAndReleaseAll();
    }

    @Test public void tooManyBytesFailTheWriteToo() {
        // varbitSmall is a three-byte payload, so seven bytes admits exactly two of them.
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer(512, 7);
        EmbeddedChannel channel = channelWith(buffer);
        assertTrue(channel.write(varbit(13366, 1)).isSuccess() || buffer.heldWrites() == 1);
        channel.write(varbit(13367, 1));
        ChannelFuture refused = channel.write(varbit(13368, 1));
        assertFalse(refused.isSuccess());
        assertEquals(2, buffer.heldWrites());
        channel.finishAndReleaseAll();
    }

    @Test public void aDeadChannelFailsEveryHeldWriteInsteadOfDroppingIt() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer();
        EmbeddedChannel channel = channelWith(buffer);
        ChannelFuture held = channel.write(varbit(13366, 1));
        assertFalse(held.isDone());
        channel.close();
        channel.runPendingTasks();
        assertTrue("a held write must complete once the channel dies", held.isDone());
        assertFalse(held.isSuccess());
        assertEquals(1, buffer.discardedWrites());
        assertEquals(0, buffer.flushedWrites());
        channel.finishAndReleaseAll();
    }

    @Test public void flushingADiscardedBufferIsAnError() {
        Native950AdmissionBuffer buffer = new Native950AdmissionBuffer();
        EmbeddedChannel channel = channelWith(buffer);
        channel.write(varbit(13366, 1));
        channel.close();
        channel.runPendingTasks();
        try {
            buffer.flush();
            fail("a discarded buffer cannot be flushed");
        } catch (IllegalStateException expected) {
            assertNotNull(expected.getMessage());
        }
        channel.finishAndReleaseAll();
    }

    @Test public void boundsMustBePositive() {
        try { new Native950AdmissionBuffer(0, 16); fail("zero packets"); } catch (IllegalArgumentException expected) { }
        try { new Native950AdmissionBuffer(16, 0); fail("zero bytes"); } catch (IllegalArgumentException expected) { }
    }

    @Test public void theFatalFlagIsOffByDefaultAndToggles() {
        // "Off by default" is the property, not the mutable field the other tests move about:
        // the static initialiser parses FATAL_PROPERTY with a default of false, so an ordinary
        // run - a live server included - only gets the hard error if something sets it.
        assertNull("the fatal guard must stay opt-in: nothing may set " + Native950AdmissionBuffer.FATAL_PROPERTY,
                System.getProperty(Native950AdmissionBuffer.FATAL_PROPERTY));
        Native950AdmissionBuffer.setUnattachedFatal(false);
        assertFalse(Native950AdmissionBuffer.isUnattachedFatal());
        Native950AdmissionBuffer.setUnattachedFatal(true);
        assertTrue(Native950AdmissionBuffer.isUnattachedFatal());
    }
}

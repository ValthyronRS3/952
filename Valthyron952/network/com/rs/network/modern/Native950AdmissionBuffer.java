package com.rs.network.modern;

import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelPromise;
import io.netty.util.ReferenceCountUtil;

import java.nio.channels.ClosedChannelException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Holds whatever a session emits BEFORE its {@link Native950GameTransport} joins the pipeline,
 * and replays it, in order, once the login frames have gone out.
 *
 * <h3>Why it exists</h3>
 * {@code Native950World.attachOnWorld} has to construct {@code Native950Session} before the
 * transport is installed: the session's own login frames are built from the restored Player, and
 * the transport must not be able to carry anything until those frames are on the wire. But a
 * restoring session does write during construction - the save's quest state is published straight
 * to the channel from {@code Native950PlayerBinder.restore} - and with no transport in the
 * pipeline those packets reached the socket unframed, unsized and un-ciphered (in practice the
 * write simply fails on a real {@code NioSocketChannel}). A new profile never hit it, so only a
 * returning player lost state.
 *
 * <p>Reordering the transport ahead of the session is NOT a fix: it would put those varbits on the
 * wire in front of the login frames, which the client cannot accept. Buffering is.
 *
 * <h3>Pipeline position</h3>
 * Netty runs outbound handlers from tail to head. This handler is installed with {@code addLast}
 * at the top of admission, and the transport is then inserted with
 * {@code addBefore(HANDLER_NAME, ...)}, which puts it between this handler and the head - exactly
 * where {@code addLast} would have put it had this handler not existed. Every write therefore
 * reaches this handler FIRST and, when it is released, continues into the transport, so replayed
 * traffic is framed and ciphered by the same code as everything else and consumes the outgoing
 * ISAAC stream in wire order.
 *
 * <h3>States</h3>
 * <ol>
 *   <li>{@code HOLDING} - from installation until the transport is in the pipeline. Every write is
 *       held, in order, bounded.</li>
 *   <li>{@code ADMITTING} - {@link #admitLoginFrames()}: the transport is in the pipeline and the
 *       login and interface-bootstrap burst is being written, with {@link #writeLoginFrame(Object)}
 *       rather than through the channel. Ordinary writes are still HELD, so a world-thread write
 *       racing the admission task cannot land between two login frames or ahead of a packet queued
 *       before it.</li>
 *   <li>{@code OPEN} - {@link #flush()}: the held writes are replayed in arrival order, after the
 *       login frames, and everything afterwards passes through.</li>
 *   <li>{@code DISCARDED} - the channel went inactive or the handler was removed before the flush;
 *       held writes are released and their promises failed.</li>
 * </ol>
 *
 * <p>So the ordering rule is one sentence: <b>nothing reaches the transport before the flush except
 * the login frames the admission task writes itself</b>, and everything else leaves in the order it
 * was written.
 *
 * <h3>Cost after admission</h3>
 * The handler stays in the pipeline for the session's life, because it is also the watchdog that
 * makes a packet written with no transport to frame it visible (and fatal under
 * {@link #isUnattachedFatal()}) instead of silent. Its post-flush path is therefore a volatile read
 * and a pass-through: no monitor, and no pipeline scan - {@link #flush()} captures the transport's
 * own {@code ChannelHandlerContext} and the check is {@code isRemoved()} on it.
 *
 * <h3>Bounds</h3>
 * At most {@link #DEFAULT_MAX_PACKETS} packets and {@link #DEFAULT_MAX_BYTES} payload bytes. An
 * overflow is NOT a silent drop: the overflowing write fails, the condition is remembered, and
 * {@link #flush()} rethrows it so the admission fails and the client reconnects rather than
 * logging in with a hole in its state.
 *
 * <h3>Thread safety</h3>
 * A real socket channel funnels every write onto its event loop, but an {@code EmbeddedChannel}
 * (the acceptance and smoke fixtures) executes writes inline on whichever thread called
 * {@code channel.write}, which for admission is the world thread. Every mutation is therefore
 * guarded, and the replay runs inside the same guard so a concurrent write cannot overtake it.
 */
public final class Native950AdmissionBuffer extends ChannelDuplexHandler {
    public static final String HANDLER_NAME = "valthyron-native950-admission";
    public static final int DEFAULT_MAX_PACKETS = 512;
    public static final int DEFAULT_MAX_BYTES = 65536;

    /**
     * {@code -Dvalthyron952.unattachedFatal=true}: a write that finds no transport and no holding
     * buffer becomes a hard error instead of a counted drop. Off in production (a live server must
     * not die because one panel wrote a tick early), on in the acceptance programs and JUnit tests
     * so this class of bug cannot come back unnoticed.
     */
    public static final String FATAL_PROPERTY = "valthyron952.unattachedFatal";
    private static volatile boolean unattachedFatal =
            Boolean.parseBoolean(System.getProperty(FATAL_PROPERTY, "false"));

    public static boolean isUnattachedFatal() { return unattachedFatal; }
    public static void setUnattachedFatal(boolean value) { unattachedFatal = value; }

    private enum State { HOLDING, ADMITTING, OPEN, DISCARDED }

    private final Object lock = new Object();
    private final List<Held> held = new ArrayList<Held>();
    private final int maxPackets, maxBytes;
    /** Written only under {@link #lock}; read without it by the post-flush fast path. */
    private volatile State state = State.HOLDING;
    private int heldBytes;
    private long heldWrites, heldPayloadBytes, racedWrites, flushedWrites, discardedWrites;
    private final AtomicLong unframedAfterFlush = new AtomicLong();
    private IllegalStateException overflow;
    private volatile ChannelHandlerContext context;
    /** The transport's own context, captured by {@link #flush()}; null when there was none. */
    private volatile ChannelHandlerContext transportContext;

    public Native950AdmissionBuffer() { this(DEFAULT_MAX_PACKETS, DEFAULT_MAX_BYTES); }

    public Native950AdmissionBuffer(int maxPackets, int maxBytes) {
        if (maxPackets < 1 || maxBytes < 1) throw new IllegalArgumentException("Admission bounds must be positive");
        this.maxPackets = maxPackets;
        this.maxBytes = maxBytes;
    }

    /** The buffer on this channel while it is still holding writes, or null. */
    public static Native950AdmissionBuffer holding(Channel channel) {
        if (channel == null) return null;
        Native950AdmissionBuffer buffer = channel.pipeline().get(Native950AdmissionBuffer.class);
        return buffer != null && buffer.isHolding() ? buffer : null;
    }

    /** True while a write would be held for later replay rather than lost. */
    public boolean isHolding() {
        State current = state;
        return current == State.HOLDING || current == State.ADMITTING;
    }

    @Override public void handlerAdded(ChannelHandlerContext ctx) { context = ctx; }

    @Override
    public void write(ChannelHandlerContext ctx, Object message, ChannelPromise promise) {
        // The post-admission fast path: every packet of the session's life passes through here once
        // the flush is done, so it costs one volatile read and a pass-through. No monitor, and no
        // pipeline scan - flush() captured the transport's own context and all this has to ask is
        // whether it is still in the pipeline.
        if (state == State.OPEN) {
            ChannelHandlerContext transport = transportContext;
            // This handler sits at the tail end, so an ordinary post-admission packet reaches it
            // BEFORE the transport frames it - that is normal and says nothing. What is not normal
            // is a live channel, past admission, with no transport left to frame what is being
            // written: the regression this handler exists to prevent.
            if ((transport == null || transport.isRemoved()) && message instanceof Native950Packets.Packet
                    && ctx.channel().isActive()) {
                unframedAfterFlush.incrementAndGet();
                if (unattachedFatal) {
                    IllegalStateException failure = new IllegalStateException(
                            "Native 950 " + ((Native950Packets.Packet) message).type()
                                    + " reached the channel with no game transport to frame it");
                    promise.tryFailure(failure);
                    ReferenceCountUtil.release(message);
                    ctx.fireExceptionCaught(failure);
                    return;
                }
            }
            ctx.write(message, promise);
            return;
        }
        synchronized (lock) {
            // HOLDING and ADMITTING both hold: the login burst is written with writeLoginFrame and
            // bypasses this method entirely, so anything arriving here before the flush is ordinary
            // traffic that must stay behind it.
            if (state == State.HOLDING || state == State.ADMITTING) {
                int size = sizeOf(message);
                if (held.size() >= maxPackets || heldBytes + size > maxBytes) {
                    if (overflow == null)
                        overflow = new IllegalStateException("Native 950 admission buffer overflowed at "
                                + held.size() + " writes / " + heldBytes + " bytes (limits " + maxPackets
                                + " / " + maxBytes + "); the session emitted more before its transport than admission allows");
                    ReferenceCountUtil.release(message);
                    promise.tryFailure(overflow);
                    return;
                }
                held.add(new Held(message, promise));
                heldBytes += size;
                heldPayloadBytes += size;
                heldWrites++;
                if (state == State.ADMITTING) racedWrites++;
                return;
            }
        }
        // DISCARDED, or OPEN as of a moment ago: pass it on and let the channel report the failure.
        ctx.write(message, promise);
    }

    /**
     * The transport is now in the pipeline and the login and interface-bootstrap burst follows.
     * Writes taken during session construction stay held; so does anything a world thread writes
     * while the burst is going out. The caller writes the burst itself with
     * {@link #writeLoginFrame(Object)}.
     */
    public void admitLoginFrames() {
        synchronized (lock) {
            if (state == State.HOLDING) state = State.ADMITTING;
        }
    }

    /**
     * Writes one login-sequence packet straight into the transport, ahead of everything held.
     *
     * <p>It goes out from this handler's own context, which is the next outbound hop towards the
     * head - exactly where a {@code channel.write} would continue after passing this handler - so
     * the packet is framed and ciphered by the same transport as everything else, while ordinary
     * writes stay held. Legal only between {@link #admitLoginFrames()} and {@link #flush()}: a
     * login frame written before the transport exists could not be framed, and one written after
     * the flush is not a login frame.
     */
    public ChannelFuture writeLoginFrame(Object message) {
        ChannelHandlerContext ctx = context;
        if (ctx == null) throw new IllegalStateException("The native 950 admission buffer is not installed");
        synchronized (lock) {
            if (state != State.ADMITTING)
                throw new IllegalStateException("A native 950 login frame may only be written inside the admission"
                        + " window (between admitLoginFrames and flush), not in state " + state);
            return ctx.write(message);
        }
    }

    /**
     * Replays every held write, in arrival order, into the transport. Call it on the channel's
     * event loop after the login frames and the interface bootstrap have been written.
     *
     * @throws IllegalStateException when the buffer overflowed, so the caller fails the admission
     */
    public void flush() {
        ChannelHandlerContext ctx = context;
        if (ctx == null) throw new IllegalStateException("The native 950 admission buffer is not installed");
        List<Held> replay;
        synchronized (lock) {
            if (state == State.DISCARDED) throw new IllegalStateException("The native 950 admission buffer was discarded");
            if (overflow != null) throw overflow;
            if (state == State.OPEN) return;
            // Captured before the state flips, so a thread that sees OPEN sees this too.
            transportContext = ctx.pipeline().context(Native950GameTransport.class);
            state = State.OPEN;
            replay = new ArrayList<Held>(held);
            held.clear();
            heldBytes = 0;
            // Inside the guard on purpose: a concurrent world-thread write on an EmbeddedChannel
            // must not pass through and overtake the replay it was queued behind.
            for (Held write : replay) {
                flushedWrites++;
                ctx.write(write.message, write.promise);
            }
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        discard();
        super.channelInactive(ctx);
    }

    @Override public void handlerRemoved(ChannelHandlerContext ctx) {
        discard();
        context = null;
    }

    private void discard() {
        List<Held> dropped;
        synchronized (lock) {
            if (held.isEmpty()) {
                if (state != State.OPEN) state = State.DISCARDED;
                return;
            }
            dropped = new ArrayList<Held>(held);
            held.clear();
            heldBytes = 0;
            discardedWrites += dropped.size();
            state = State.DISCARDED;
        }
        ClosedChannelException closed = new ClosedChannelException();
        for (Held write : dropped) {
            write.promise.tryFailure(closed);
            ReferenceCountUtil.release(write.message);
        }
    }

    private static int sizeOf(Object message) {
        if (message instanceof Native950Packets.Packet) return ((Native950Packets.Packet) message).payload().length;
        if (message instanceof io.netty.buffer.ByteBuf) return ((io.netty.buffer.ByteBuf) message).readableBytes();
        return 0;
    }

    /** Writes taken while no transport existed. */
    public long heldWrites() { synchronized (lock) { return heldWrites; } }
    /** Payload bytes taken, counted the way the {@link #DEFAULT_MAX_BYTES} bound counts them. */
    public long heldPayloadBytes() { synchronized (lock) { return heldPayloadBytes; } }
    /**
     * Writes held after the transport was installed, i.e. traffic that raced the login burst. Zero
     * for every admission measured so far; it is not an error, only the narrow window the ordering
     * rule exists for.
     */
    public long racedWrites() { synchronized (lock) { return racedWrites; } }
    /** Held writes replayed into the transport after the login frames. */
    public long flushedWrites() { synchronized (lock) { return flushedWrites; } }
    /** Held writes abandoned because the channel died during admission. */
    public long discardedWrites() { synchronized (lock) { return discardedWrites; } }
    /** Unframed packets seen on a live channel after the flush; a healthy session reports zero. */
    public long unframedAfterFlush() { return unframedAfterFlush.get(); }

    private static final class Held {
        final Object message; final ChannelPromise promise;
        Held(Object message, ChannelPromise promise) { this.message = message; this.promise = promise; }
    }
}

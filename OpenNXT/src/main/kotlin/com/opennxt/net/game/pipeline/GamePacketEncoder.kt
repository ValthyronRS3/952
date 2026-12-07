package com.opennxt.net.game.pipeline

import com.opennxt.OpenNXT
import com.opennxt.ext.writeOpcode
import com.opennxt.net.RSChannelAttributes
import com.opennxt.net.Side
import com.opennxt.util.ISAACCipher
import com.rs.network.protocol.modern950.Wire952
import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import io.netty.channel.Channel
import io.netty.channel.ChannelHandlerContext
import io.netty.handler.codec.MessageToByteEncoder
import it.unimi.dsi.fastutil.ints.Int2IntMap
import mu.KotlinLogging

class GamePacketEncoder : MessageToByteEncoder<OpcodeWithBuffer>() {

    private val logger = KotlinLogging.logger { }

    private val protocol = OpenNXT.protocol

    private var inited = false

    private lateinit var isaac: ISAACCipher
    private lateinit var mapping: Int2IntMap
    private lateinit var side: Side

    private fun lobbyCompatServerSizeOverride(channel: Channel, opcode: Int): Int? {
        if (OpenNXT.config.build != 947 || side != Side.CLIENT || bootstrapStage(channel) != "social-state") {
            return null
        }

        return when (opcode) {
            // Build 947 is missing the packet-name mapping for these two social-state packets, so we
            // currently reuse the 919 opcodes. The active 947 size map still claims those opcodes are
            // 10-byte packets, but the actual compatibility payloads are the older 1-byte / 0-byte
            // forms emitted by these packet classes. Without this narrow override the encoder closes
            // the contained lobby session immediately after successful login bootstrap.
            4 -> 1
            41 -> 0
            else -> null
        }
    }

    /** Lobby writers still emit 950 opcodes. The 952 client sees them only after this rewrite. */
    private fun wire952(): Boolean =
        System.getProperty("valthyron.wire952")?.equals("true", ignoreCase = true) == true

    private fun bootstrapStage(channel: Channel): String {
        val client = channel.attr(RSChannelAttributes.CONNECTED_CLIENT).get()
        return client?.currentBootstrapStage ?: client?.lastCompletedBootstrapStage ?: "none"
    }

    private fun init(channel: Channel) {
        inited = true

        isaac = channel.attr(RSChannelAttributes.OUTGOING_ISAAC).get()
        side = channel.attr(RSChannelAttributes.SIDE).get()
        mapping = if (side == Side.CLIENT) protocol.serverProtSizes.values else protocol.clientProtSizes.values
    }

    override fun encode(ctx: ChannelHandlerContext, msg: OpcodeWithBuffer, out: ByteBuf) {
        try {
            if (!inited) init(ctx.channel())

            if (!mapping.containsKey(msg.opcode)) {
                logger.error { "No opcode->size mapping for opcode ${msg.opcode} (side=$side)" }
                ctx.channel().attr(RSChannelAttributes.CONNECTED_CLIENT).get()?.traceBootstrap(
                    "world-encoder-close remote=${ctx.channel().remoteAddress()} stage=${bootstrapStage(ctx.channel())} " +
                        "reason=missing-opcode-mapping opcode=${msg.opcode} side=$side"
                )
                ctx.channel().close()
                return
            }

            val buffer = msg.buf
            var opcode = msg.opcode
            var size = lobbyCompatServerSizeOverride(ctx.channel(), opcode) ?: mapping[opcode]
            if (size == -1 && buffer.writerIndex() >= 255)
                throw IllegalStateException("Var byte packet exceeds 255 bytes: $opcode is ${buffer.writerIndex()} bytes")
            else if (size == -2 && buffer.writerIndex() >= 65535)
                throw IllegalStateException("Var short packet exceeds 65535 bytes: $opcode is ${buffer.writerIndex()} bytes")
            else if (size >= 0 && size != buffer.writerIndex())
                throw IllegalStateException("Encoded buffer size does not match expected size (expected: $size, got ${buffer.writerIndex()}) opcode $opcode")

            var payload = buffer
            if (wire952() && side == Side.CLIENT) {
                val raw = ByteArray(buffer.readableBytes())
                buffer.getBytes(buffer.readerIndex(), raw)
                val rewritten = rewrite952(opcode, raw)
                if (rewritten == null) {
                    logger.info { "Suppressed 950 server packet $opcode; its 952 layout is not verified" }
                    buffer.release()
                    return
                }
                opcode = rewritten.first
                size = Wire952.serverSize(opcode)
                payload = Unpooled.wrappedBuffer(rewritten.second)
                if (size >= 0 && payload.writerIndex() != size)
                    throw IllegalStateException("952 packet $opcode needs $size bytes, got ${payload.writerIndex()}")
            }

            synchronized(isaac) {
                out.writeOpcode(isaac, opcode)
                if (size == -1) out.writeByte(payload.writerIndex())
                else if (size == -2) out.writeShort(payload.writerIndex())
                out.writeBytes(payload)

                buffer.release()
                if (payload !== buffer) payload.release()
            }
        } catch (e: Exception) {
            logger.error(e) { "on side $side" }
            ctx.channel().attr(RSChannelAttributes.CONNECTED_CLIENT).get()?.traceBootstrap(
                "world-encoder-close remote=${ctx.channel().remoteAddress()} stage=${bootstrapStage(ctx.channel())} " +
                    "reason=encode-exception opcode=${msg.opcode} side=$side " +
                    "type=${e::class.qualifiedName ?: e::class.simpleName ?: "unknown"} " +
                    "message=${e.message ?: "<none>"}"
            )
            ctx.channel().close()
        }
    }

    /** 950 opcode and body become the 952 frame, or null when that packet must not be sent. */
    private fun rewrite952(opcode950: Int, payload: ByteArray): Pair<Int, ByteArray>? {
        val body = Wire952.toWire952(opcode950, payload) ?: return null
        val opcode952 = try {
            Wire952.serverOpcode(opcode950)
        } catch (unknown: IllegalArgumentException) {
            logger.info { "No 952 opcode for 950 server packet $opcode950" }
            return null
        }
        return opcode952 to body
    }
}

package com.opennxt.net.login

import com.opennxt.OpenNXT
import com.opennxt.login.LoginThread
import com.rs.game.player.client.Native950Passwords
import com.opennxt.model.lobby.TODORefactorThisClass
import com.opennxt.model.lobby.LobbyPlayer
import com.opennxt.model.entity.PlayerEntity
import com.opennxt.model.world.TileLocation
import com.opennxt.model.world.WorldPlayer
import com.opennxt.net.GenericResponse
import com.opennxt.net.RSChannelAttributes
import com.opennxt.net.game.pipeline.DynamicPacketHandler
import com.opennxt.net.game.pipeline.GamePacketEncoder
import com.opennxt.net.game.pipeline.GamePacketFraming
import com.opennxt.util.ISAACCipher
import io.netty.buffer.Unpooled
import io.netty.channel.ChannelFutureListener
import io.netty.channel.ChannelHandlerContext
import io.netty.channel.SimpleChannelInboundHandler
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap
import mu.KotlinLogging
import java.io.IOException
import java.net.SocketException

class LoginServerHandler : SimpleChannelInboundHandler<LoginPacket>() {
    private val logger = KotlinLogging.logger { }

    /**
     * The native client often accepts the 9-byte handshake and then resets the socket (a second
     * connection, a closed login attempt). That is a peer abort, not a server fault. Leaving it
     * unhandled is what makes Netty print the pipeline-tail stack trace.
     */
    override fun exceptionCaught(ctx: ChannelHandlerContext, cause: Throwable) {
        if (clientClosed(cause)) {
            logger.debug { "Login client closed ${ctx.channel().remoteAddress()} (${cause.message})" }
            ctx.close()
            return
        }
        logger.error(cause) { "Login handler exception for ${ctx.channel().remoteAddress()}" }
        ctx.close()
    }

    override fun channelRead0(ctx: ChannelHandlerContext, msg: LoginPacket) {
        if (msg is LoginPacket.LobbyLoginRequest || msg is LoginPacket.GameLoginRequest) {
            val header = if (msg is LoginPacket.LobbyLoginRequest) msg.header
            else (msg as LoginPacket.GameLoginRequest).header

            ctx.channel().attr(RSChannelAttributes.INCOMING_ISAAC).set(ISAACCipher(header.seeds))
            ctx.channel().attr(RSChannelAttributes.OUTGOING_ISAAC)
                .set(ISAACCipher(header.seeds.map { it + 50 }.toIntArray()))

            LoginThread.login(msg, ctx.channel()) {
                if (it.result.code == GenericResponse.SUCCESSFUL &&
                    ctx.channel().attr(RSChannelAttributes.PASSTHROUGH_CHANNEL).get() == null &&
                    Valthyron952Handoff.enabled
                ) {
                    val rejection = passwordRejection(it.username, it.password)
                        ?: if (msg is LoginPacket.GameLoginRequest)
                            Valthyron952Handoff.authorize(ctx.channel(), msg.build, it.username)
                        else null
                    if (rejection != null) {
                        ctx.channel().writeAndFlush(Unpooled.buffer(1).writeByte(rejection.id))
                            .addListener(ChannelFutureListener.CLOSE)
                        return@login
                    }
                }
                val future = ctx.channel().writeAndFlush(Unpooled.buffer(1).writeByte(it.result.code.id))
                if (it.result.code != GenericResponse.SUCCESSFUL) {
                    future.addListener(ChannelFutureListener.CLOSE)
                    return@login
                }

                if (ctx.channel().attr(RSChannelAttributes.PASSTHROUGH_CHANNEL).get() != null) {
                    logger.info { "Login was OK for proxy connection [client->open nxt], leaving channel management to proxy..." }
                } else {
                    if (msg is LoginPacket.LobbyLoginRequest) {
                        LoginHandoffStore.remember(ctx.channel().remoteAddress(), msg)
                    }

                    if (ctx.channel().attr(RSChannelAttributes.LOGIN_TYPE).get() in setOf(LoginType.GAME, LoginType.GAME_ALT)){

                        val map = Int2IntOpenHashMap()
                        TODORefactorThisClass.populateServerpermVarcs(map)
                        if (Valthyron952Handoff.enabled) {
                            Valthyron952Handoff.overlayLayoutVariables(ctx.channel(), map)
                        }
                        val response = LoginPacket.ServerpermVarcChunk(true, map)
                        ctx.channel().writeAndFlush(response)

                        logger.info { "Sending serverperm varcs (count=${map.size})" }

                        return@login
                    }

                    val response = LoginPacket.LobbyLoginResponse(
                        byte0 = 0,
                        rights = OpenNXT.config.lobbyLoginResponse.rights,
                        byte2 = 0,
                        byte3 = 0,
                        medium4 = 0,
                        byte5 = 0,
                        byte6 = 0,
                        byte7 = 0,
                        long8 = 0,
                        int9 = 0,
                        byte10 = 0,
                        byte11 = 0,
                        int12 = 0,
                        int13 = 0,
                        short14 = 0,
                        short15 = 0,
                        short16 = 0,
                        ip = OpenNXT.config.lobbyLoginResponse.ip,
                        byte17 = 0,
                        short18 = 0,
                        short19 = 0,
                        byte20 = 0,
                        username = it.username,
                        byte22 = 0,
                        int23 = 0,
                        short24 = 1,
                        defaultWorld = OpenNXT.config.gameHostname,
                        defaultWorldPort1 = OpenNXT.config.ports.game,
                        defaultWorldPort2 = OpenNXT.config.lobbyLoginResponse.defaultWorldPort2,
                    )

                    logger.info {
                        "Sending lobby login response to ${ctx.channel().remoteAddress()}: " +
                            "defaultWorld=${response.defaultWorld}, " +
                            "ports=${response.defaultWorldPort1}/${response.defaultWorldPort2}, " +
                            "rights=${response.rights}, ip=${response.ip}"
                    }

                    ctx.channel().writeAndFlush(response).addListener { future ->
                        if (!future.isSuccess) {
                            logger.error(future.cause()) { "Failed to write login response" }
                            ctx.channel().close()
                            return@addListener
                        }

                        ctx.channel().pipeline().replace("login-decoder", "game-decoder", GamePacketFraming())
                        ctx.channel().pipeline().replace("login-encoder", "game-encoder", GamePacketEncoder())
                        ctx.channel().pipeline().replace("login-handler", "game-handler", DynamicPacketHandler())

                        val player = LobbyPlayer(
                            ctx.channel().attr(RSChannelAttributes.CONNECTED_CLIENT).get(),
                            it.username
                        )

                        logger.info {
                            "Registering successful lobby login for ${it.username} " +
                            "on ${ctx.channel().remoteAddress()}"
                        }
                        OpenNXT.lobby.addPlayer(player)
                    }

                    logger.info { "Login on [SERVER] is completed. Should add this to a map somewhere to handle" }
                }
            }
        } else throw IllegalStateException("idk how to handle $msg!")
    }

    internal companion object {
        /** The first accepted password is kept. A wrong or empty one never replaces it. */
        fun passwordRejection(username: String, password: String): GenericResponse? {
            return try {
                val directory = Valthyron952Handoff.playerSavePath(System.getenv("OPENNXT_PLAYER_SAVE_PATH"))
                if (Native950Passwords.accept(directory, username, password)) null
                else GenericResponse.INVALID_USERNAME_OR_PASSWORD
            } catch (failure: Exception) {
                KotlinLogging.logger { }.error(failure) { "Password check failed for $username" }
                GenericResponse.SERVICE_UNAVAILABLE
            }
        }

        fun clientClosed(cause: Throwable?): Boolean {
            var current = cause
            while (current != null) {
                val message = current.message?.lowercase() ?: ""
                if (current is SocketException || current is IOException) {
                    if (message.contains("connection reset")
                        || message.contains("forcibly closed")
                        || message.contains("broken pipe")
                        || message.contains("connection abort")
                        || message.contains("aborted by the software")
                    ) return true
                }
                current = current.cause
            }
            return false
        }
    }
}

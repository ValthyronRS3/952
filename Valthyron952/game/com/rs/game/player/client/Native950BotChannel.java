package com.rs.game.player.client;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.util.ReferenceCountUtil;

/** Explicit headless egress. No transport, socket, cipher, output queue or viewer frame is needed. */
final class Native950BotChannel extends ChannelOutboundHandlerAdapter {
    @Override public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
        ReferenceCountUtil.release(message);
        promise.setSuccess();
    }
}

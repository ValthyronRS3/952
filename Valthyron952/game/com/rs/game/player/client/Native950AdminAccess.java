package com.rs.game.player.client;

import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.net.SocketAddress;

/** The in-game console has exactly the local, opt-in authority of the existing dev commands. */
public final class Native950AdminAccess {
    private Native950AdminAccess() { }

    /**
     * No display crown or legacy rights value grants native development access. The account that does
     * is harry. That check lives here, and the fallback calls
     * the original three-argument gate, so an older DevelopmentCommands class still loaded from
     * patches\classes cannot throw NoSuchMethodError when the admin window opens.
     */
    public static boolean allowed(boolean enabled, ClientProfile profile, SocketAddress remote) {
        return Native950DevelopmentCommands.allowed(enabled, profile, remote);
    }

    /** Re-evaluate for every callback; an old menu must never retain a revoked grant or new connection. */
    public static boolean allowed(Player player, Channel channel) {
        if (player == null || channel == null || !channel.isActive() || player.getRealChannel() != channel)
            return false;
        if (developer(player)) return true;
        return allowed(Boolean.getBoolean(Native950DevelopmentCommands.PROPERTY),
                player.getClientProfile(), channel.remoteAddress());
    }

    private static boolean developer(Player player) {
        if (player.isBot() || player.getClientProfile() != ClientProfile.NATIVE_950) return false;
        String name = player.getUsername();
        return name != null && name.trim().equalsIgnoreCase("harry");
    }

    /** Authorization and ordinary gameplay readiness are separate so the UI can explain refusals. */
    public static boolean ready(Player player, Channel channel) {
        return allowed(player, channel) && player.isActive() && !player.hasFinished()
                && !player.isDead() && !player.isLocked() && !player.closeInterfaceLocked;
    }
}

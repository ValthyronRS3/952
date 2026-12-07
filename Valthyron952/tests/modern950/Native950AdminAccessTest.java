package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950AdminAccessTest {
    private String previous;
    private EmbeddedChannel channel;
    private Player player;

    @Before public void setup() {
        previous = System.getProperty(Native950DevelopmentCommands.PROPERTY);
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
        channel = localChannel();
        player = Player.createNative950("admin-access-test", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
    }

    @After public void cleanup() {
        if (previous == null) System.clearProperty(Native950DevelopmentCommands.PROPERTY);
        else System.setProperty(Native950DevelopmentCommands.PROPERTY, previous);
        channel.finishAndReleaseAll();
    }

    private static EmbeddedChannel localChannel() {
        return new EmbeddedChannel() {
            @Override protected SocketAddress remoteAddress0() {
                return new InetSocketAddress("127.0.0.2", 43650);
            }
        };
    }

    @Test public void gateRequiresOptInNative950AndResolvedLoopback() {
        InetSocketAddress local = new InetSocketAddress("127.0.0.2", 43650);
        assertTrue(Native950AdminAccess.allowed(true, ClientProfile.NATIVE_950, local));
        assertTrue(Native950AdminAccess.allowed(true, ClientProfile.NATIVE_950, new InetSocketAddress("::1", 43650)));
        assertFalse(Native950AdminAccess.allowed(false, ClientProfile.NATIVE_950, local));
        assertFalse(Native950AdminAccess.allowed(true, ClientProfile.NATIVE_947, local));
        assertFalse(Native950AdminAccess.allowed(true, ClientProfile.LEGACY_910, local));
        assertFalse(Native950AdminAccess.allowed(true, ClientProfile.NATIVE_950, new InetSocketAddress("192.0.2.10", 43650)));
        assertFalse(Native950AdminAccess.allowed(true, ClientProfile.NATIVE_950, InetSocketAddress.createUnresolved("localhost", 43650)));
        assertFalse(Native950AdminAccess.allowed(true, ClientProfile.NATIVE_950, null));
        assertFalse(Native950AdminAccess.allowed(true, null, local));
    }

    @Test public void rightsNeverBypassTheOptIn() {
        player.setRights(2);
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "false");
        assertFalse(Native950AdminAccess.allowed(player, channel));
        assertFalse(Native950AdminAccess.ready(player, channel));
    }

    @Test public void directMutationEntryPointsRecheckTheGate() {
        player.setRights(2);
        player.setHitpoints(1);
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "false");
        assertTrue(Native950AdminActions.execute(player, channel, "self_heal", "").contains("not authorized"));
        assertEquals(1, player.getHitpoints());
        assertTrue(Native950AdminOperations.execute(player, channel, "broadcast", "Test").contains("access is required"));
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
        EmbeddedChannel remote = new EmbeddedChannel() {
            @Override protected SocketAddress remoteAddress0() {
                return new InetSocketAddress("192.0.2.10", 43650);
            }
        };
        try {
            player.setRealChannel(remote);
            assertFalse(Native950AdminAccess.allowed(player, remote));
            assertTrue(Native950AdminActions.execute(player, remote, "self_heal", "").contains("not authorized"));
            assertTrue(Native950AdminOperations.execute(player, remote, "kick", "someone").contains("access is required"));
            assertEquals(1, player.getHitpoints());
        } finally { player.setRealChannel(channel); remote.finishAndReleaseAll(); }
    }

    @Test public void oldCallbacksCannotBorrowAnotherSessionsChannel() {
        EmbeddedChannel another = localChannel();
        try {
            assertTrue(Native950AdminAccess.ready(player, channel));
            assertFalse(Native950AdminAccess.allowed(player, another));
            player.setRealChannel(another);
            assertFalse(Native950AdminAccess.allowed(player, channel));
            assertTrue(Native950AdminAccess.allowed(player, another));
            another.close();
            assertFalse(Native950AdminAccess.allowed(player, another));
        } finally { another.finishAndReleaseAll(); }
        assertFalse(Native950AdminAccess.allowed(null, channel));
        assertFalse(Native950AdminAccess.allowed(player, null));
    }

    @Test public void callbacksObserveRevocationAndReadinessChanges() {
        assertTrue(Native950AdminAccess.ready(player, channel));
        player.setActive(false);
        assertTrue(Native950AdminAccess.allowed(player, channel));
        assertFalse(Native950AdminAccess.ready(player, channel));
        player.setActive(true);
        player.setFinished(true);
        assertFalse(Native950AdminAccess.ready(player, channel));
        player.setFinished(false);
        player.setHitpoints(0);
        assertFalse(Native950AdminAccess.ready(player, channel));
        player.setHitpoints(player.getMaxHitpoints());
        player.closeInterfaceLocked = true;
        assertFalse(Native950AdminAccess.ready(player, channel));
        player.closeInterfaceLocked = false;
        assertTrue(Native950AdminAccess.ready(player, channel));
        player.lock();
        assertFalse(Native950AdminAccess.ready(player, channel));
        System.clearProperty(Native950DevelopmentCommands.PROPERTY);
        assertFalse(Native950AdminAccess.allowed(player, channel));
    }
}

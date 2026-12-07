package com.rs.game.player.client;

import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Clears the OpenNXT lobby->game credential handoff for this client IP.
 *
 * <p>Without this, logout closes the game socket and the client often retries a reconnect-style
 * game login. That path used to replay the last lobby snapshot for the IP - which can be a
 * <em>different</em> account still held in the other world's JVM memory, or an older disk file -
 * so logging out of Harry on world 2 could drop the player into world 1 as Xilou.
 */
public final class Native950LoginHandoff {
    private Native950LoginHandoff() { }

    public static void invalidate(SocketAddress remote) {
        if (remote == null) return;
        try {
            Class<?> store = Class.forName("com.opennxt.net.login.LoginHandoffStore");
            Object instance = store.getField("INSTANCE").get(null);
            Method forget = store.getMethod("forget", SocketAddress.class);
            forget.invoke(instance, remote);
            return;
        } catch (Throwable ignored) {
            // OpenNXT may be absent in isolated unit fixtures; still scrub the shared disk file.
        }
        deleteDiskSnapshot(remote);
    }

    private static void deleteDiskSnapshot(SocketAddress remote) {
        String key = hostKey(remote);
        if (key == null) return;
        try {
            Files.deleteIfExists(snapshotFile(key));
        } catch (Exception ignored) { }
    }

    private static Path snapshotFile(String key) {
        String configured = System.getProperty("opennxt.worldPopulationDir");
        Path directory = configured != null && !configured.trim().isEmpty()
                ? Paths.get(configured.trim()) : Paths.get("..", "logs");
        String safe = key.replaceAll("[^A-Za-z0-9._-]", "_");
        return directory.resolve("login-handoff-" + safe + ".dat");
    }

    private static String hostKey(SocketAddress remote) {
        if (remote instanceof InetSocketAddress) {
            InetSocketAddress inet = (InetSocketAddress) remote;
            if (inet.getAddress() != null) return inet.getAddress().getHostAddress();
            return inet.getHostString();
        }
        return remote == null ? null : remote.toString();
    }
}

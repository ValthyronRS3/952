package com.rs.game.player.client;

import com.rs.Settings;
import com.rs.game.World;
import com.rs.game.player.Player;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * World 1 and world 2 are separate processes. They already share {@code opennxt.worldPopulationDir}.
 * Harry's yell is written there, and the other process copies it onto its own players on the next tick.
 */
public final class Native950WorldYell {
    private static boolean primed;
    private static long seen;

    private Native950WorldYell() { }

    /** Publish a yell that this process has already shown to its own players. */
    public static void offer(Player player, String formatted) {
        if (player == null || formatted == null || formatted.isEmpty()) return;
        String name = player.getUsername();
        if (name == null || !name.trim().equalsIgnoreCase("harry")) return;
        Path dir = directory();
        if (dir == null) return;
        int world = Native950Leagues.enabled() ? 2 : 1;
        String text = formatted.replace('\r', ' ').replace('\n', ' ');
        byte[] body = (System.currentTimeMillis() + "\n" + text + "\n").getBytes(StandardCharsets.UTF_8);
        Path target = dir.resolve("yell-" + world + ".txt");
        Path temp = dir.resolve("yell-" + world + ".tmp");
        try {
            Files.createDirectories(dir);
            Files.write(temp, body);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException unsupported) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) { }
    }

    /** Show the other world's newest yell. A yell already in the file at startup is not repeated. */
    public static void deliver() {
        Path dir = directory();
        if (dir == null) return;
        int other = Native950Leagues.enabled() ? 1 : 2;
        Path file = dir.resolve("yell-" + other + ".txt");
        try {
            if (!Files.isRegularFile(file)) {
                primed = true;
                return;
            }
            long modified = Files.getLastModifiedTime(file).toMillis();
            if (primed && modified <= seen) return;
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            long stamped = lines.isEmpty() ? modified : stamp(lines.get(0), modified);
            String message = lines.size() > 1 ? lines.get(1).trim() : "";
            seen = Math.max(modified, stamped);
            if (!primed) {
                primed = true;
                return;
            }
            if (message.isEmpty() || !Settings.yellEnabled()) return;
            for (Player player : World.getPlayers()) {
                if (player == null || !player.isRunning()) continue;
                player.getPackets().sendGameMessage(message);
            }
        } catch (Exception ignored) { }
    }

    private static long stamp(String line, long fallback) {
        try {
            return Long.parseLong(line.trim());
        } catch (NumberFormatException bad) {
            return fallback;
        }
    }

    private static Path directory() {
        String configured = System.getProperty("opennxt.worldPopulationDir");
        if (configured == null || configured.trim().isEmpty()) return null;
        return Paths.get(configured.trim());
    }
}

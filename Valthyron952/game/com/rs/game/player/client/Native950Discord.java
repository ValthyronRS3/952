package com.rs.game.player.client;

import com.rs.Settings;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/** Discord announcements for the live server. No address means every call does nothing. */
public final class Native950Discord {
    private static final int GREEN = 3066993;
    private static final int GREY = 9807270;
    private static final int GOLD = 15844367;
    private static final int PURPLE = 10181046;
    private static final int STAR = 16766720; // warm gold for crashed-star announcements
    private static final int TREE = 5763719; // forest green for evil-tree announcements
    private static final int PRESTIGE = 3447003; // celebratory blue for account prestige
    private static final ExecutorService POSTS = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override public Thread newThread(Runnable job) {
            Thread thread = new Thread(job, "discord-webhook");
            thread.setDaemon(true);
            return thread;
        }
    });
    private static volatile boolean announcedOnline;

    private Native950Discord() {}

    /** Waits until the game port accepts connections, then announces that the server is online. */
    public static void watchUntilOnline(final String host, final int port) {
        if (Native950ServerSettings.discordWebhook().isEmpty()) return;
        Thread watcher = new Thread(new Runnable() {
            @Override public void run() {
                for (int attempt = 0; attempt < 120 && !announcedOnline; attempt++) {
                    if (listening(host, port)) {
                        announcedOnline = true;
                        post("Server online", "The server is online. Come and play.", GREEN);
                        return;
                    }
                    try { Thread.sleep(500L); }
                    catch (InterruptedException stopped) { Thread.currentThread().interrupt(); return; }
                }
            }
        }, "discord-online");
        watcher.setDaemon(true);
        watcher.start();
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override public void run() { serverOffline(); }
        }, "discord-offline"));
    }

    /** Called from the process shutdown hook. Skipped when the port never came up. */
    static void serverOffline() {
        if (!announcedOnline) return;
        announcedOnline = false;
        String address = Native950ServerSettings.discordWebhook();
        if (address.isEmpty()) return;
        deliver(address, "Server offline", "The server is shutting down.", GREY);
    }

    public static void levels(Player player, int skill, int oldLevel, int newLevel) {
        if (player == null || player.isBot() || skill < 0 || skill >= Skills.SKILL_COUNT) return;
        boolean max = Native950LevelUp.maxTotalLevel(player.getSkills());
        for (String line : levelLines(name(player), Skills.SKILL_NAME[skill], Skills.getLevelCap(skill),
                oldLevel, newLevel, max)) {
            int color = line.contains("total level") || line.contains("level 99") ? GOLD : PURPLE;
            String title = line.contains("total level") ? "Max total" : "Level up";
            post(title, line, color);
        }
    }

    /**
     * Display world number for Discord / news: 2 on the Leagues process, otherwise {@link Settings#WORLD_ID}
     * (main game is 1). Native launch sets WORLD_ID from the leagues property; this still prefers leagues.
     */
    static int worldNumber() {
        if (Native950Leagues.enabled()) return 2;
        return Math.max(1, Settings.WORLD_ID);
    }

    /** Short label: "World 1" or "World 2 (Leagues)". */
    static String worldLabel() {
        int world = worldNumber();
        return world == 2 ? "World 2 (Leagues)" : "World " + world;
    }

    /**
     * Crashed star from the Shooting Star Distraction and Diversion.
     * {@code region} is the wiki site phrase (e.g. "in Misthalin"); coordinates are the landing tile.
     */
    public static void shootingStar(int size, String region, int x, int y) {
        if (size < 1 || size > 10 || region == null || region.isEmpty()) return;
        String where = place(region);
        String world = worldLabel();
        post("Shooting Star - " + world,
                world + ": a size " + size + " crashed star has landed " + where + ".\n"
                        + "Location: " + where + " - (" + x + ", " + y + ")\n"
                        + "The previous star (if any) is gone. Next fall in 2 hours.",
                STAR);
    }

    /**
     * Strange sapling / evil tree from the Evil Tree Distraction and Diversion.
     * {@code hint} is the spirit-tree location phrase; {@code type} is the wiki tree name.
     */
    public static void evilTree(String type, String hint, int x, int y) {
        if (type == null || type.isEmpty() || hint == null || hint.isEmpty()) return;
        String what = place(type);
        String where = place(hint);
        String world = worldLabel();
        post("Evil Tree - " + world,
                world + ": a strange sapling (" + what + ") has sprouted " + where + ".\n"
                        + "Location: " + where + " - (" + x + ", " + y + ")\n"
                        + "Nurture it to grow, then chop the roots and tree. Next sprout in 2 hours.",
                TREE);
    }

    /**
     * Account prestige celebration. {@code level} is the player's new prestige count (1 = first prestige).
     */
    public static void prestige(String playerName, int level, int pointsAwarded) {
        if (playerName == null || playerName.isEmpty() || level < 1 || pointsAwarded < 0) return;
        String who = place(playerName);
        String world = worldLabel();
        String ordinal = prestigeOrdinal(level);
        post("Prestige - " + world,
                world + ": " + who + " has reached Prestige " + level + "!\n"
                        + "Congratulations on their " + ordinal + " prestige"
                        + (pointsAwarded > 0 ? " (+" + pointsAwarded + " prestige points)" : "") + ".",
                PRESTIGE);
    }

    static String prestigeOrdinal(int level) {
        int n = Math.abs(level);
        int mod100 = n % 100;
        if (mod100 >= 11 && mod100 <= 13) return n + "th";
        switch (n % 10) {
            case 1: return n + "st";
            case 2: return n + "nd";
            case 3: return n + "rd";
            default: return n + "th";
        }
    }

    /** Region / place text for Discord: strip controls, keep full length (unlike player {@link #plain}). */
    static String place(String value) {
        if (value == null) return "somewhere in Gielinor";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length() && out.length() < 120; i++) {
            char c = value.charAt(i);
            if (c == '@' || c < 32 || c == 127) continue;
            out.append(c);
        }
        String text = out.toString().trim();
        return text.isEmpty() ? "somewhere in Gielinor" : text;
    }

    /** The lines a level gain should announce. Empty when nothing notable was crossed. */
    static List<String> levelLines(String name, String skill, int cap, int oldLevel, int newLevel, boolean maxTotal) {
        if (newLevel <= oldLevel) return Collections.emptyList();
        List<String> lines = new ArrayList<String>();
        if (Native950LevelUp.crossed(oldLevel, newLevel, Native950LevelUp.MASTERY_LEVEL))
            lines.add(name + " has reached level 99 " + skill + ".");
        if (cap > Native950LevelUp.MASTERY_LEVEL && Native950LevelUp.crossed(oldLevel, newLevel, cap))
            lines.add(name + " has reached level " + cap + " " + skill + ".");
        if (maxTotal) lines.add(name + " has reached the highest possible total level.");
        return lines;
    }

    private static boolean listening(String host, int port) {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(host, port), 300);
            return true;
        } catch (Exception closed) {
            return false;
        } finally {
            try { socket.close(); } catch (Exception ignored) { }
        }
    }

    private static String name(Player player) {
        String value = player.getDisplayName();
        if (value == null || value.trim().isEmpty()) value = player.getUsername();
        return plain(value);
    }

    static String plain(String value) {
        if (value == null) return "A player";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length() && out.length() < 32; i++) {
            char c = value.charAt(i);
            if (c == '@' || c < 32 || c == 127) continue;
            out.append(c);
        }
        String text = out.toString().trim();
        return text.isEmpty() ? "A player" : text;
    }

    private static void post(final String title, final String description, final int color) {
        final String address = Native950ServerSettings.discordWebhook();
        if (address.isEmpty()) return;
        POSTS.execute(new Runnable() {
            @Override public void run() { deliver(address, title, description, color); }
        });
    }

    private static void deliver(String address, String title, String description, int color) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("User-Agent", "Valthyron");
            byte[] body = ("{\"embeds\":[{\"title\":\"" + escape(title) + "\",\"description\":\""
                    + escape(description) + "\",\"color\":" + color + "}]}").getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            OutputStream out = connection.getOutputStream();
            try { out.write(body); } finally { out.close(); }
            connection.getResponseCode();
        } catch (Exception failure) {
            System.out.println("[Valthyron952] Discord announcement failed.");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static String escape(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' || c == '"') out.append('\\').append(c);
            else if (c == '\n' || c == '\r' || c < 32) out.append(' ');
            else out.append(c);
        }
        return out.toString();
    }
}

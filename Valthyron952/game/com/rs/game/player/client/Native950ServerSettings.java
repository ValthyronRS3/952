package com.rs.game.player.client;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

/** Operator settings loaded once at startup, never from client input or character saves. */
public final class Native950ServerSettings {
    public static final String PATH_PROPERTY = "valthyron952.serverSettings";
    public static final String AUTO_FILL_KEY = "grandExchange.autoFill";
    public static final String HISCORES_ENABLED = "hiscores.enabled";
    public static final String HISCORES_HOST = "hiscores.host";
    public static final String HISCORES_PORT = "hiscores.port";
    public static final String HISCORES_DATABASE = "hiscores.database";
    public static final String HISCORES_USER = "hiscores.user";
    public static final String HISCORES_PASSWORD = "hiscores.password";
    public static final String DISCORD_WEBHOOK = "discord.webhook";
    private static final Set<String> KEYS = new HashSet<String>(Arrays.asList(
            AUTO_FILL_KEY, HISCORES_ENABLED, HISCORES_HOST, HISCORES_PORT,
            HISCORES_DATABASE, HISCORES_USER, HISCORES_PASSWORD, DISCORD_WEBHOOK));
    private final boolean grandExchangeAutoFill;
    private final Database hiscores;
    private final String discordWebhook;

    private Native950ServerSettings(boolean autoFill, Database hiscores, String discordWebhook) {
        grandExchangeAutoFill = autoFill;
        this.hiscores = hiscores;
        this.discordWebhook = discordWebhook;
    }

    private static final class Configured {
        static final Native950ServerSettings INSTANCE = configured(System.getProperty(PATH_PROPERTY));
    }

    /** No configured file means player-only trading, including isolated fixtures. */
    public static boolean grandExchangeAutoFill() { return Configured.INSTANCE.grandExchangeAutoFill; }

    /** Logout hiscores writes. Absent settings stay off so tests never open a database. */
    public static boolean hiscoresEnabled() { return Configured.INSTANCE.hiscores.enabled; }

    /** Discord announcement address. Blank when the operator has not set one. Never logged. */
    public static String discordWebhook() { return Configured.INSTANCE.discordWebhook; }

    static Database hiscoresDatabase() { return Configured.INSTANCE.hiscores; }

    static Native950ServerSettings configured(String file) {
        if (file == null || file.trim().isEmpty()) return defaults();
        Path path = Paths.get(file);
        if (!path.isAbsolute()) throw new IllegalArgumentException(PATH_PROPERTY + " must be an absolute path");
        try { return read(path); }
        catch (IOException failure) { throw new IllegalStateException("Could not read server settings: " + path, failure); }
    }

    static Native950ServerSettings read(Path path) throws IOException {
        Properties values = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) { values.load(reader); }
        for (String key : values.stringPropertyNames()) {
            if (!KEYS.contains(key)) throw new IllegalArgumentException("Unknown server setting: " + key);
        }
        return new Native950ServerSettings(flag(values, AUTO_FILL_KEY, false), database(values), webhook(values));
    }

    private static Native950ServerSettings defaults() {
        return new Native950ServerSettings(false, new Database(false, "127.0.0.1", 3306, "highscores", "root", ""), "");
    }

    private static String webhook(Properties values) {
        String value = values.getProperty(DISCORD_WEBHOOK);
        if (value == null) return "";
        value = value.trim();
        if (value.isEmpty()) return "";
        if (!value.matches("https://(?:discord\\.com|discordapp\\.com)/api/webhooks/[0-9]{17,20}/[A-Za-z0-9_-]{20,128}"))
            throw new IllegalArgumentException(DISCORD_WEBHOOK + " must be a Discord webhook address");
        return value;
    }

    private static boolean flag(Properties values, String key, boolean fallback) {
        String value = values.getProperty(key);
        if (value == null) return fallback;
        value = value.trim();
        if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value))
            throw new IllegalArgumentException(key + " must be true or false");
        return Boolean.parseBoolean(value);
    }

    private static Database database(Properties values) {
        boolean enabled = flag(values, HISCORES_ENABLED, false);
        String host = token(values, HISCORES_HOST, "127.0.0.1", "[A-Za-z0-9._-]{1,253}");
        int port = port(values);
        String name = token(values, HISCORES_DATABASE, "highscores", "[A-Za-z0-9_]{1,64}");
        String user = token(values, HISCORES_USER, "root", "[A-Za-z0-9._-]{1,64}");
        String password = values.getProperty(HISCORES_PASSWORD, "");
        if (password.indexOf('\r') >= 0 || password.indexOf('\n') >= 0)
            throw new IllegalArgumentException(HISCORES_PASSWORD + " must be a single line");
        return new Database(enabled, host, port, name, user, password);
    }

    private static int port(Properties values) {
        String value = values.getProperty(HISCORES_PORT);
        if (value == null || value.trim().isEmpty()) return 3306;
        try {
            int port = Integer.parseInt(value.trim());
            if (port < 1 || port > 65535) throw new NumberFormatException("range");
            return port;
        } catch (NumberFormatException bad) {
            throw new IllegalArgumentException(HISCORES_PORT + " must be a port from 1 to 65535");
        }
    }

    private static String token(Properties values, String key, String fallback, String pattern) {
        String value = values.getProperty(key);
        if (value == null) return fallback;
        value = value.trim();
        if (!value.matches(pattern)) throw new IllegalArgumentException(key + " is not a usable name");
        return value;
    }

    boolean autoFill() { return grandExchangeAutoFill; }

    String discordWebhookValue() { return discordWebhook; }

    Database hiscores() { return hiscores; }

    /** Local MySQL hiscores. The password is never printed. */
    static final class Database {
        final boolean enabled;
        final String host;
        final int port;
        final String name;
        final String user;
        final String password;

        Database(boolean enabled, String host, int port, String name, String user, String password) {
            this.enabled = enabled;
            this.host = host;
            this.port = port;
            this.name = name;
            this.user = user;
            this.password = password;
        }
    }
}

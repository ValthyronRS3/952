package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Locale;

/**
 * Writes one real player's skills into the local hiscores database when they log out.
 * World 1 and Leagues II are separate boards, so the same name can appear on both.
 * Bots are skipped. A database that is down is logged and does not block logout.
 */
public final class Native950Hiscores {
    private static final Object LOCK = new Object();
    private static volatile boolean ready;
    private static volatile long pausedUntil;

    private Native950Hiscores() { }

    /** Called once from the world thread. A missing database is reported and does not stop the game. */
    public static void start() {
        Native950ServerSettings.Database database = Native950ServerSettings.hiscoresDatabase();
        if (!database.enabled) {
            System.out.println("[Valthyron952] Hiscores=false");
            return;
        }
        System.out.println("[Valthyron952] Hiscores=true (" + database.host + ":" + database.port + "/" + database.name + ")");
        Thread worker = new Thread(new Runnable() {
            @Override public void run() {
                try { ensure(database); }
                catch (RuntimeException | SQLException failure) {
                    System.out.println("[Valthyron952] Hiscores database is not ready: " + failure.getMessage());
                }
            }
        }, "Valthyron-952-hiscores-start");
        worker.setDaemon(true);
        worker.start();
    }

    /** Snapshot the player on the caller thread, then write without holding logout. */
    public static void publish(Player player) {
        if (player == null || player.isBot() || !Native950ServerSettings.hiscoresEnabled()) return;
        if (System.currentTimeMillis() < pausedUntil) return;
        final Row row;
        try { row = capture(player); }
        catch (RuntimeException failure) {
            System.out.println("[Valthyron952] Hiscores update failed: " + failure.getMessage());
            return;
        }
        if (row == null) return;
        Thread worker = new Thread(new Runnable() {
            @Override public void run() { write(row); }
        }, "Valthyron-952-hiscores");
        worker.setDaemon(true);
        worker.start();
    }

    static int placeholderCount() {
        int marks = 0;
        for (int i = 0; i < Sql.UPSERT.length(); i++) if (Sql.UPSERT.charAt(i) == '?') marks++;
        return marks;
    }

    private static void write(Row row) {
        Native950ServerSettings.Database database = Native950ServerSettings.hiscoresDatabase();
        try {
            ensure(database);
            try (Connection connection = connect(database, true);
                 PreparedStatement statement = connection.prepareStatement(Sql.UPSERT)) {
                int index = 1;
                statement.setString(index++, row.board);
                statement.setString(index++, row.username);
                statement.setString(index++, row.displayName);
                statement.setInt(index++, row.totalLevel);
                statement.setLong(index++, row.totalXp);
                statement.setInt(index++, row.combatLevel);
                for (int skill = 0; skill < Skills.SKILL_COUNT; skill++) {
                    statement.setInt(index++, row.level[skill]);
                    statement.setLong(index++, row.xp[skill]);
                }
                statement.setTimestamp(index, new Timestamp(row.updatedAt));
                statement.executeUpdate();
            }
        } catch (RuntimeException | SQLException failure) {
            pausedUntil = System.currentTimeMillis() + 60_000L;
            System.out.println("[Valthyron952] Hiscores update failed: " + failure.getMessage());
        }
    }

    private static void ensure(Native950ServerSettings.Database database) throws SQLException {
        synchronized (LOCK) {
            if (ready) return;
            driver();
            try (Connection server = connect(database, false);
                 Statement statement = server.createStatement()) {
                statement.execute("CREATE DATABASE IF NOT EXISTS `" + database.name
                        + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            }
            try (Connection scores = connect(database, true);
                 Statement statement = scores.createStatement()) {
                statement.execute(Sql.CREATE);
                separateBoards(scores, database.name);
            }
            ready = true;
        }
    }

    private static void driver() {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException missing) {
            throw new IllegalStateException("mysql-connector-java is not on the server classpath");
        }
    }

    private static Connection connect(Native950ServerSettings.Database database, boolean useDatabase) throws SQLException {
        String url = "jdbc:mysql://" + database.host + ":" + database.port + "/"
                + (useDatabase ? database.name : "")
                + "?useSSL=false&allowPublicKeyRetrieval=true&connectTimeout=2000&socketTimeout=5000&serverTimezone=UTC&characterEncoding=utf8";
        return DriverManager.getConnection(url, database.user, database.password);
    }

    private static Row capture(Player player) {
        String raw = player.getUsername();
        if (raw == null) return null;
        String username = raw.trim().toLowerCase(Locale.ROOT);
        if (!username.matches("[a-z0-9_ ]{1,32}")) return null;
        String display = player.getDisplayName();
        if (display == null || display.trim().isEmpty()) display = username;
        display = display.trim();
        if (display.length() > 32) display = display.substring(0, 32);
        int[] level = new int[Skills.SKILL_COUNT];
        long[] xp = new long[Skills.SKILL_COUNT];
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++) {
            level[skill] = player.getSkills().getLevelForXp(skill);
            double experience = player.getSkills().getXp(skill);
            long rounded = Double.isFinite(experience) ? Math.round(experience) : 0L;
            xp[skill] = rounded < 0 ? 0 : rounded;
        }
        return new Row(board(), username, display, player.getSkills().getTotalLevel(), player.getSkills().getTotalXp(),
                player.getSkills().getCombatLevelWithSummoning(), level, xp, System.currentTimeMillis());
    }

    /** World 1 is {@code main}. The league world is {@code leagues}. */
    static String board() { return Native950Leagues.enabled() ? "leagues" : "main"; }

    /**
     * Tables created before the split have one row per name. Existing rows stay on World 1.
     * The primary key becomes the board plus the name, so a league character no longer replaces World 1.
     */
    private static void separateBoards(Connection scores, String schema) throws SQLException {
        if (!column(scores, schema, "board")) {
            try (Statement statement = scores.createStatement()) {
                statement.execute("ALTER TABLE players ADD COLUMN board VARCHAR(16) NOT NULL DEFAULT 'main'");
            } catch (SQLException failure) {
                if (!column(scores, schema, "board")) throw failure;
            }
        }
        if (!primaryColumn(scores, schema, "board")) {
            try (Statement statement = scores.createStatement()) {
                statement.execute("ALTER TABLE players DROP PRIMARY KEY, ADD PRIMARY KEY (board, username)");
            } catch (SQLException failure) {
                if (!primaryColumn(scores, schema, "board")) throw failure;
            }
        }
    }

    private static boolean column(Connection scores, String schema, String name) throws SQLException {
        try (PreparedStatement statement = scores.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=? AND TABLE_NAME='players' AND COLUMN_NAME=?")) {
            statement.setString(1, schema);
            statement.setString(2, name);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getInt(1) > 0;
            }
        }
    }

    private static boolean primaryColumn(Connection scores, String schema, String name) throws SQLException {
        try (PreparedStatement statement = scores.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.KEY_COLUMN_USAGE WHERE TABLE_SCHEMA=? AND TABLE_NAME='players' AND CONSTRAINT_NAME='PRIMARY' AND COLUMN_NAME=?")) {
            statement.setString(1, schema);
            statement.setString(2, name);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getInt(1) > 0;
            }
        }
    }

    private static String column(int skill) {
        String name = Skills.SKILL_NAME[skill].toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z]+")) throw new IllegalStateException("Skill name is not a column: " + name);
        return name;
    }

    private static final class Row {
        final String board;
        final String username;
        final String displayName;
        final int totalLevel;
        final long totalXp;
        final int combatLevel;
        final int[] level;
        final long[] xp;
        final long updatedAt;

        Row(String board, String username, String displayName, int totalLevel, long totalXp, int combatLevel,
            int[] level, long[] xp, long updatedAt) {
            this.board = board;
            this.username = username;
            this.displayName = displayName;
            this.totalLevel = totalLevel;
            this.totalXp = totalXp;
            this.combatLevel = combatLevel;
            this.level = level;
            this.xp = xp;
            this.updatedAt = updatedAt;
        }
    }

    private static final class Sql {
        static final String CREATE;
        static final String UPSERT;

        static {
            StringBuilder create = new StringBuilder();
            create.append("CREATE TABLE IF NOT EXISTS players (");
            create.append("board VARCHAR(16) NOT NULL DEFAULT 'main',");
            create.append("username VARCHAR(32) NOT NULL,");
            create.append("display_name VARCHAR(32) NOT NULL,");
            create.append("total_level INT NOT NULL,");
            create.append("total_xp BIGINT NOT NULL,");
            create.append("combat_level INT NOT NULL,");
            StringBuilder names = new StringBuilder("board,username,display_name,total_level,total_xp,combat_level");
            StringBuilder marks = new StringBuilder("?,?,?,?,?,?");
            StringBuilder update = new StringBuilder(
                    "display_name=VALUES(display_name),total_level=VALUES(total_level),total_xp=VALUES(total_xp),combat_level=VALUES(combat_level)");
            for (int skill = 0; skill < Skills.SKILL_COUNT; skill++) {
                String name = column(skill);
                create.append(name).append("_level SMALLINT NOT NULL,");
                create.append(name).append("_xp BIGINT NOT NULL,");
                names.append(',').append(name).append("_level,").append(name).append("_xp");
                marks.append(",?,?");
                update.append(',').append(name).append("_level=VALUES(").append(name).append("_level),");
                update.append(name).append("_xp=VALUES(").append(name).append("_xp)");
            }
            create.append("updated_at DATETIME NOT NULL,");
            create.append("PRIMARY KEY (board, username),");
            create.append("KEY total_xp (total_xp)");
            create.append(") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            names.append(",updated_at");
            marks.append(",?");
            update.append(",updated_at=VALUES(updated_at)");
            CREATE = create.toString();
            UPSERT = "INSERT INTO players (" + names + ") VALUES (" + marks + ") ON DUPLICATE KEY UPDATE " + update;
        }
    }
}

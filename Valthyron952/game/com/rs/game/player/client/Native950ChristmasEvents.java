package com.rs.game.player.client;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Properties;

/**
 * Shared Christmas Village / Christmas seasonal content gate.
 * <p>
 * Config: {@code data/seasonal_events/christmas.properties}
 * <ul>
 *   <li>{@code mode=auto|on|off} - auto uses the from/to date window</li>
 *   <li>{@code from=MM-dd} / {@code to=MM-dd} - inclusive window (cross-year OK)</li>
 * </ul>
 * Runtime: {@code ::christmas on|off|auto|status|reload|from MM-dd|to MM-dd|tele}
 */
public final class Native950ChristmasEvents {

    private static final Path CONFIG = Paths.get("data", "seasonal_events", "christmas.properties");
    private static final DateTimeFormatter MD = DateTimeFormatter.ofPattern("MM-dd", Locale.ROOT);

    private static volatile String mode = "auto";
    private static volatile MonthDay from = MonthDay.of(11, 1);
    private static volatile MonthDay to = MonthDay.of(12, 31);
    private static volatile boolean loaded;

    private Native950ChristmasEvents() { }

    public static synchronized void ensureLoaded() {
        if (!loaded) reload();
    }

    public static synchronized void reload() {
        Properties p = new Properties();
        if (Files.isRegularFile(CONFIG)) {
            try (BufferedReader r = Files.newBufferedReader(CONFIG, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException e) {
                System.err.println("[christmas] failed to read " + CONFIG + ": " + e.getMessage());
            }
        }
        mode = normalizeMode(p.getProperty("mode", "auto"));
        from = parseMonthDay(p.getProperty("from", "11-01"), MonthDay.of(11, 1));
        to = parseMonthDay(p.getProperty("to", "12-31"), MonthDay.of(12, 31));
        loaded = true;
        System.out.println("[christmas] loaded mode=" + mode + " from=" + from.format(MD) + " to=" + to.format(MD)
                + " active=" + isActive());
    }

    public static synchronized void save() {
        try {
            Path parent = CONFIG.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (BufferedWriter w = Files.newBufferedWriter(CONFIG, StandardCharsets.UTF_8)) {
                w.write("# Christmas Village / Christmas seasonal content toggle.");
                w.newLine();
                w.write("# mode: auto | on | off");
                w.newLine();
                w.write("# from/to: MM-dd inclusive (cross-year OK)");
                w.newLine();
                w.write("mode=" + mode);
                w.newLine();
                w.write("from=" + from.format(MD));
                w.newLine();
                w.write("to=" + to.format(MD));
                w.newLine();
            }
        } catch (IOException e) {
            System.err.println("[christmas] failed to write " + CONFIG + ": " + e.getMessage());
        }
    }

    /** True when Christmas Village content should be live for players. */
    public static boolean isActive() {
        ensureLoaded();
        String m = mode;
        if ("on".equals(m)) return true;
        if ("off".equals(m)) return false;
        return inWindow(LocalDate.now());
    }

    public static boolean inWindow(LocalDate day) {
        ensureLoaded();
        MonthDay md = MonthDay.from(day);
        MonthDay a = from;
        MonthDay b = to;
        if (a.compareTo(b) <= 0) {
            return !md.isBefore(a) && !md.isAfter(b);
        }
        // Cross-year window (e.g. Dec 1 -> Jan 19)
        return !md.isBefore(a) || !md.isAfter(b);
    }

    public static String mode() {
        ensureLoaded();
        return mode;
    }

    public static String fromLabel() {
        ensureLoaded();
        return from.format(MD);
    }

    public static String toLabel() {
        ensureLoaded();
        return to.format(MD);
    }

    public static String statusLine() {
        ensureLoaded();
        return "Christmas events: " + (isActive() ? "ON" : "OFF")
                + " (mode=" + mode + ", window " + from.format(MD) + " -> " + to.format(MD) + ")";
    }

    public static synchronized void setMode(String next) {
        mode = normalizeMode(next);
        save();
    }

    public static synchronized void setFrom(String mmdd) {
        from = parseMonthDay(mmdd, from);
        save();
    }

    public static synchronized void setTo(String mmdd) {
        to = parseMonthDay(mmdd, to);
        save();
    }

    private static String normalizeMode(String raw) {
        if (raw == null) return "auto";
        String m = raw.trim().toLowerCase(Locale.ROOT);
        if ("on".equals(m) || "off".equals(m) || "auto".equals(m)) return m;
        return "auto";
    }

    private static MonthDay parseMonthDay(String raw, MonthDay fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            String s = raw.trim();
            if (s.length() == 5 && s.charAt(2) == '-') {
                return MonthDay.parse(s, MD);
            }
            // Also accept M-d
            String[] parts = s.split("-");
            if (parts.length == 2) {
                return MonthDay.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
            }
        } catch (Exception ignored) { }
        return fallback;
    }
}

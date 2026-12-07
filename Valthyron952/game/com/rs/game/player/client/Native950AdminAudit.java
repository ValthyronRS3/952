package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.regex.Pattern;

/** Bounded recent console activity, mirrored into the server's ordinary captured log. */
public final class Native950AdminAudit {
    public static final int MAX_ENTRIES = 100;
    private static final Deque<String> ENTRIES = new ArrayDeque<>();
    private static final Pattern SENSITIVE = Pattern.compile(
            "(?i)\\b(?:password|passwd|pwd|token|secret|api[ _-]?key|authorization|credential|cookie|bearer)\\b");

    private Native950AdminAudit() { }

    /**
     * Record an action identifier, validated argument summary and result, never a raw command,
     * chat message, credential, connection address or exception dump. Strings are plain text
     * so neither server-log line injection nor client interface markup can be introduced.
     */
    public static synchronized void record(Player player, String action, String detail, String outcome) {
        String actor = player == null ? "unknown" : clean(player.getUsername(), 48)
                + " #" + player.getIndex();
        String entry = Instant.now().toString() + " | actor=" + actor
                + " | action=" + clean(action, 48) + " | detail=" + clean(detail, 160)
                + " | outcome=" + clean(outcome, 96);
        if (ENTRIES.size() == MAX_ENTRIES) ENTRIES.removeLast();
        ENTRIES.addFirst(entry);
        System.out.println("[Valthyron952 Admin] " + entry);
    }

    /** Most recent first. Callers cannot modify the shared ledger or observe later changes. */
    public static synchronized List<String> recent() {
        return Collections.unmodifiableList(new ArrayList<>(ENTRIES));
    }

    private static String clean(String value, int maximum) {
        if (value == null || value.isEmpty()) return "-";
        if (SENSITIVE.matcher(value).find()) return "[sensitive input redacted]";
        StringBuilder text = new StringBuilder(Math.min(value.length(), maximum));
        boolean gap = false;
        for (int i = 0; i < value.length() && text.length() < maximum; i++) {
            char c = value.charAt(i);
            if (c < 32 || c > 126 || c == '<' || c == '>' || c == '|') {
                if (!gap && text.length() > 0) text.append(' ');
                gap = true;
            } else {
                text.append(c);
                gap = c == ' ';
            }
        }
        return text.length() == 0 ? "-" : text.toString().trim();
    }
}

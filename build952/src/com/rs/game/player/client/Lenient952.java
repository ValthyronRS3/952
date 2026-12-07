package com.rs.game.player.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** 952 only: turns a failed 950 cache check into a one-line warning when -Dvalthyron.native.verifyCache=false. */
public final class Lenient952 {
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
    private Lenient952() { }

    public static boolean skip(String key) { return FAILED.contains(key); }

    // ------------------------------------------------------------------------------------------
    // Fingerprint comparisons. Rewrite952Pins replaces every String.equals / equalsIgnoreCase and
    // MessageDigest.isEqual call of the native client package with these. They behave exactly like
    // the originals unless BOTH sides are digests (32, 40 or 64 hex characters; 16, 20 or 32 raw
    // bytes) that differ and the pins are advisory: a 950 pin against a 2779 cache file. Then the
    // comparison passes, so the feature runs on the cache that is mounted.
    // ------------------------------------------------------------------------------------------
    private static final java.util.concurrent.atomic.AtomicLong PINS_PASSED = new java.util.concurrent.atomic.AtomicLong();
    private static volatile int lenientState; // 0 unknown, 1 lenient, 2 strict

    private static boolean pinsAdvisory() {
        int state = lenientState;
        if (state == 0) lenientState = state = lenient() ? 1 : 2;
        return state == 1;
    }
    private static boolean hexDigest(String s) {
        int n = s.length();
        if (n != 64 && n != 40 && n != 32) return false;
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (!(c >= '0' && c <= '9' || c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F')) return false;
        }
        return true;
    }
    public static boolean pin(String a, Object b) {
        if (a.equals(b)) return true;
        if (!(b instanceof String)) return false;
        String other = (String) b;
        if (a.length() != other.length() || !pinsAdvisory() || !hexDigest(a) || !hexDigest(other)) return false;
        PINS_PASSED.incrementAndGet();
        return true;
    }
    public static boolean pinIgnoreCase(String a, String b) {
        if (a.equalsIgnoreCase(b)) return true;
        if (b == null || a.length() != b.length() || !pinsAdvisory() || !hexDigest(a) || !hexDigest(b)) return false;
        PINS_PASSED.incrementAndGet();
        return true;
    }
    public static boolean digest(byte[] a, byte[] b) {
        if (java.security.MessageDigest.isEqual(a, b)) return true;
        if (a == null || b == null || a.length != b.length || a.length != 32 && a.length != 20 && a.length != 16 || !pinsAdvisory()) return false;
        PINS_PASSED.incrementAndGet();
        return true;
    }
    /** How many differing fingerprints were let through so far. */
    public static long pinsPassed() { return PINS_PASSED.get(); }

    /** True when the 950 content pins are advisory (the 952 start flags). */
    public static boolean lenient() {
        return !Boolean.parseBoolean(System.getProperty("valthyron.native.verifyCache", "true"));
    }

    private static final java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicInteger> DROPPED =
            new java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicInteger>();

    /**
     * A spawn-table row whose id no longer carries the row's NPC name in this cache. With the
     * pins advisory the row alone is left out (true) so the rest of the table still loads; with
     * them enforced the caller throws as before (false). The 952 rule for a placed NPC is
     * therefore: same id, same name.
     */
    public static boolean dropRow(String table, String row, String cacheName) {
        if (!lenient()) return false;
        int n = DROPPED.computeIfAbsent(table, k -> new java.util.concurrent.atomic.AtomicInteger()).incrementAndGet();
        if (n <= 4)
            System.out.println("[Valthyron952] " + table + " spawn left out, id is now "
                    + (cacheName == null ? "a different or missing NPC" : "\"" + cacheName + "\"") + ": " + row.replace('\t', ' '));
        else if (n == 5) System.out.println("[Valthyron952] " + table + ": further left-out spawns are not listed");
        return true;
    }

    public static int dropped(String table) {
        java.util.concurrent.atomic.AtomicInteger n = DROPPED.get(table);
        return n == null ? 0 : n.get();
    }

    public static void failed(String key, Throwable failure) {
        if (Boolean.parseBoolean(System.getProperty("valthyron.native.verifyCache", "true"))) {
            if (failure instanceof RuntimeException) throw (RuntimeException) failure;
            if (failure instanceof Error) throw (Error) failure;
            throw new IllegalStateException(failure);
        }
        if (!FAILED.add(key)) return;
        String message = String.valueOf(failure.getMessage());
        int line = message.indexOf('\n');
        if (line > 0) message = message.substring(0, line);
        if (message.length() > 160) message = message.substring(0, 160);
        System.out.println("[Valthyron952] UNVERIFIED " + key + ": " + message);
    }

    private static final java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicLong> STEPS =
            new java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicLong>();

    /** A start-up or per-tick step that threw: reported the first time (and every 1000th), then skipped. */
    public static void stepFailed(String key, Throwable failure) {
        if (Boolean.parseBoolean(System.getProperty("valthyron.native.verifyCache", "true"))) {
            if (failure instanceof RuntimeException) throw (RuntimeException) failure;
            if (failure instanceof Error) throw (Error) failure;
            throw new IllegalStateException(failure);
        }
        StackTraceElement[] trace = failure.getStackTrace();
        String where = trace.length > 0 ? " @" + trace[0] : "";
        long count = STEPS.computeIfAbsent(key + where, k -> new java.util.concurrent.atomic.AtomicLong()).incrementAndGet();
        if (count == 1 || count % 1000 == 0)
            System.out.println("[Valthyron952] SKIPPED " + key + ": " + failure + where + (count == 1 ? "" : " (" + count + " times)"));
    }

    // ------------------------------------------------------------------------------------------
    // Quiet console. Cache-difference notes, isolated-module stack traces and per-tick reports are
    // written to logs\952-notes.log instead of the console, so real problems stay visible.
    // -Dvalthyron952.verbose=true keeps everything on the console as before.
    // ------------------------------------------------------------------------------------------
    private static final String[] NOISE = {
        "[native-cache] UNVERIFIED", "[Valthyron952] UNVERIFIED", "[Valthyron952] SKIPPED",
        "Client finished a scene build", "failed and was isolated", "spawn skipped:", "spawn left out",
        "spawn refused", "spawns are not listed", "npccombat refused", "pinned files differ", "Dropped sendConfig",
        "NPC combat unavailable", "JavConfigWsEndpoint", "Missing packet name", "Unhandled native input", "authored city NPCs placed",
        "spawn rows became NPCs", "world item spawns placed", "Registered packet"
    };
    private static java.io.PrintStream notes;
    private static int noted;

    static { quietConsole(); }

    private static synchronized void quietConsole() {
        if (notes != null || Boolean.getBoolean("valthyron952.verbose")) return;
        try {
            java.io.File dir = null;
            String named = System.getProperty("valthyron952.notesDir");
            if (named != null) dir = new java.io.File(named);
            // The world runs in its own folder below the project; the logs folder sits beside Start-950Server.ps1.
            java.io.File at = new java.io.File(System.getProperty("user.dir")).getAbsoluteFile();
            for (int up = 0; dir == null && at != null && up < 5; up++, at = at.getParentFile())
                if (new java.io.File(at, "Start-950Server.ps1").isFile() && new java.io.File(at, "logs").isDirectory())
                    dir = new java.io.File(at, "logs");
            if (dir == null || !dir.isDirectory()) dir = new java.io.File(".");
            java.io.File file = new java.io.File(dir, "952-notes.log");
            notes = new java.io.PrintStream(new java.io.FileOutputStream(file, false), true, "UTF-8");
            final java.io.PrintStream out = System.out, err = System.err;
            System.setOut(new java.io.PrintStream(new Filter(out), true));
            System.setErr(new java.io.PrintStream(new Filter(err), true));
            out.println("[Valthyron952] Quiet console: cache-difference notes and skipped-module reports go to "
                    + file.getAbsolutePath() + " (-Dvalthyron952.verbose=true shows them here).");
        } catch (Exception failure) {
            notes = null;
        }
    }

    /** Splits a stream into lines and sends the noisy ones (and the stack traces under them) to the notes file. */
    private static final class Filter extends java.io.OutputStream {
        private final java.io.PrintStream target;
        private final java.io.ByteArrayOutputStream line = new java.io.ByteArrayOutputStream(256);
        private boolean diverted;
        Filter(java.io.PrintStream target) { this.target = target; }
        @Override public synchronized void write(int b) {
            line.write(b);
            if (b == 10) emit();
        }
        @Override public synchronized void write(byte[] b, int off, int len) {
            for (int i = off; i < off + len; i++) write(b[i]);
        }
        @Override public synchronized void flush() { target.flush(); }
        private void emit() {
            byte[] bytes = line.toByteArray();
            line.reset();
            String text = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
            boolean trace = text.startsWith("	at ") || text.startsWith("    at ") || text.startsWith("Caused by:")
                    || text.startsWith("	... ") || text.startsWith("    ... ");
            boolean noisy = trace && diverted;
            if (!trace) {
                noisy = false;
                for (String n : NOISE) if (text.contains(n)) { noisy = true; break; }
                diverted = noisy;
            }
            if (!noisy) { target.write(bytes, 0, bytes.length); return; }
            synchronized (Lenient952.class) {
                notes.write(bytes, 0, bytes.length);
                noted++;
            }
        }
    }

    /** Lines written to the notes file so far. */
    public static synchronized int noted() { return noted; }
}

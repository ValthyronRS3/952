package com.rs.game.player.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * BOSSES foundation (C0, complete): the identity of one roster key (FOUNDATION 2.2), read from
 * {@code resources/native950/bosses/<key>/identity.properties}:
 * <pre>
 * key=king-black-dragon          name=King Black Dragon
 * killIds=50                     hardModeKillIds=
 * forms=50                       (every encounter NPC id incl. transform children; concrete ids)
 * beastsStruct=28652             log=2730        (-1 when none: Bork, Exiled KQ, Demon Flash Mob)
 * credit.&lt;npcId&gt;=&lt;otherKey&gt;     hardMode.&lt;normalId&gt;=&lt;hmId&gt;
 * instanceStruct=30558           instanceStructHard=-1      maxPlayers=200      timerMaxPlayers=1
 * </pre>
 * Rules: {@code key=} equals the directory; kill ids are never the size-1 cache copies 30968-31019 / 20998-21077
 * (DECISIONS #7); kill ids are disjoint across landed keys (the reverse index {@link #forNpc} reports an overlap
 * through {@link #problems()}, which {@code Native950BossRegistry.verifyModules} includes). {@link #of} caches per key
 * and answers null when no identity file exists; a malformed file throws {@link IllegalStateException}.
 */
final class Native950BossKey {
    final String key, name;
    /** killIds disjoint across keys; size-1 cache copies are NEVER kill ids (DECISIONS #7). */
    final int[] killIds, hardModeKillIds, forms;
    /** -1 when none (Bork, Exiled KQ, Demon Flash Mob). */
    final int beastsStruct, log;
    /** npcId -> other key (TokHaar-Jad 15208 -> tztok-jad). */
    final Map<Integer, String> alsoCredits;
    /** normal npcId -> hard-mode npcId ({@code hardMode.<id>=<hmId>}). */
    final Map<Integer, Integer> hardModeForms;
    /** 1591 structs (ENCOUNTERS.md 9.1); -1 when none. */
    final int instanceStruct, instanceStructHard;
    /** Instance limits; -1 when the identity does not say. */
    final int maxPlayers, timerMaxPlayers;

    private static final Object ABSENT = new Object();
    private static final Map<String, Object> CACHE = new HashMap<String, Object>();
    private static final Map<String, Native950BossKey> TEST_KEYS = new LinkedHashMap<String, Native950BossKey>();
    private static volatile ReverseIndex reverse;

    private Native950BossKey(String key, String name, int[] killIds, int[] hardModeKillIds, int[] forms, int beastsStruct, int log,
                             Map<Integer, String> alsoCredits, Map<Integer, Integer> hardModeForms, int instanceStruct,
                             int instanceStructHard, int maxPlayers, int timerMaxPlayers) {
        this.key = key; this.name = name; this.killIds = killIds; this.hardModeKillIds = hardModeKillIds; this.forms = forms;
        this.beastsStruct = beastsStruct; this.log = log;
        this.alsoCredits = Collections.unmodifiableMap(alsoCredits); this.hardModeForms = Collections.unmodifiableMap(hardModeForms);
        this.instanceStruct = instanceStruct; this.instanceStructHard = instanceStructHard;
        this.maxPlayers = maxPlayers; this.timerMaxPlayers = timerMaxPlayers;
    }

    /** The identity resource of a key. */
    static String resource(String key) { return "/native950/bosses/" + key + "/identity.properties"; }

    /** Reads (once) the identity of {@code key}; null when absent (system keys, unported keys). */
    static Native950BossKey of(String key) {
        if (key == null || key.isEmpty()) return null;
        synchronized (CACHE) {
            Native950BossKey test = TEST_KEYS.get(key);
            if (test != null) return test;
            Object cached = CACHE.get(key);
            if (cached == ABSENT) return null;
            if (cached != null) return (Native950BossKey) cached;
            Native950BossKey loaded = load(key);
            CACHE.put(key, loaded == null ? ABSENT : loaded);
            return loaded;
        }
    }

    private static Native950BossKey load(String key) {
        if (Native950BossModuleTable.isSystemKey(key)) return null;
        Properties p = new Properties();
        try (InputStream in = Native950BossKey.class.getResourceAsStream(resource(key))) {
            if (in == null) return null;
            p.load(in);
        } catch (IOException unreadable) {
            throw new IllegalStateException("Unreadable boss identity " + resource(key), unreadable);
        }
        return parse(key, p);
    }

    /** Parses and validates an identity (also the JUnit seam). */
    static Native950BossKey parse(String key, Properties p) {
        List<String> problems = new ArrayList<String>();
        String declared = trim(p.getProperty("key"));
        if (!key.equals(declared)) problems.add("key=" + declared + " does not match " + key);
        String name = trim(p.getProperty("name"));
        if (name == null || name.isEmpty()) problems.add("name= is required");
        int[] kills = ids(p, "killIds", problems), hard = ids(p, "hardModeKillIds", problems), forms = ids(p, "forms", problems);
        if (kills.length == 0) problems.add("killIds= needs at least one id");
        for (int id : concat(kills, hard)) {
            if ((id >= 30968 && id <= 31019) || (id >= 20998 && id <= 21077))
                problems.add("kill id " + id + " is a size-1 cache copy (DECISIONS #7)");
            if (!contains(forms, id)) problems.add("kill id " + id + " is not listed in forms=");
        }
        int beasts = number(p, "beastsStruct", -1, problems), log = number(p, "log", -1, problems);
        Map<Integer, String> credits = new LinkedHashMap<Integer, String>();
        Map<Integer, Integer> hardForms = new LinkedHashMap<Integer, Integer>();
        for (String property : new java.util.TreeSet<String>(p.stringPropertyNames())) {
            try {
                if (property.startsWith("credit.")) {
                    String other = trim(p.getProperty(property));
                    if (other == null || other.isEmpty() || other.equals(key)) problems.add(property + " must name another key");
                    else credits.put(Integer.parseInt(property.substring(7).trim()), other);
                } else if (property.startsWith("hardMode.")) {
                    int normal = Integer.parseInt(property.substring(9).trim()), hm = Integer.parseInt(trim(p.getProperty(property)));
                    if (!contains(forms, normal) || !contains(forms, hm)) problems.add(property + ": both ids must be forms");
                    hardForms.put(normal, hm);
                }
            } catch (NumberFormatException bad) { problems.add(property + " is not numeric"); }
        }
        int struct = number(p, "instanceStruct", -1, problems), structHard = number(p, "instanceStructHard", -1, problems);
        int max = number(p, "maxPlayers", -1, problems), timerMax = number(p, "timerMaxPlayers", -1, problems);
        if (max == 0 || max < -1) problems.add("maxPlayers must be positive or absent: " + max);
        if (timerMax < -1 || (max > 0 && timerMax > max)) problems.add("timerMaxPlayers must be within 0..maxPlayers: " + timerMax);
        if (!problems.isEmpty()) throw new IllegalStateException("Invalid boss identity " + resource(key) + ": " + problems);
        return new Native950BossKey(key, name, kills, hard, forms, beasts, log, credits, hardForms, struct, structHard, max, timerMax);
    }

    /**
     * The key whose identity lists {@code npcId} as a kill id, hard-mode kill id or form, over LANDED modules only
     * (registered in {@link Native950BossRegistry}, including test modules); null otherwise.
     */
    static Native950BossKey forNpc(int npcId) {
        ReverseIndex index = reverseIndex();
        return index.byNpc.get(npcId);
    }

    /** Identity problems found while indexing the landed keys (kill ids claimed by two keys, unreadable identities). */
    static List<String> problems() { return reverseIndex().problems; }

    private static ReverseIndex reverseIndex() {
        int generation = Native950BossRegistry.generation();
        ReverseIndex current = reverse;
        if (current != null && current.generation == generation) return current;
        current = new ReverseIndex(generation);
        reverse = current;
        return current;
    }

    private static final class ReverseIndex {
        final int generation;
        final Map<Integer, Native950BossKey> byNpc = new HashMap<Integer, Native950BossKey>();
        final List<String> problems;
        ReverseIndex(int generation) {
            this.generation = generation;
            List<String> found = new ArrayList<String>();
            Map<Integer, String> killOwner = new HashMap<Integer, String>();
            for (Native950BossModule m : Native950BossRegistry.modules()) {
                Native950BossKey k;
                try { k = m.bossKey(); }
                catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { found.add(m.key() + " identity: " + broken); continue; }
                if (k == null) continue;
                for (int id : concat(k.killIds, k.hardModeKillIds)) {
                    String other = killOwner.put(id, k.key);
                    if (other != null && !other.equals(k.key)) found.add("kill id " + id + " is claimed by " + other + " and " + k.key);
                }
                for (int id : concat(concat(k.killIds, k.hardModeKillIds), k.forms)) if (!byNpc.containsKey(id)) byNpc.put(id, k);
            }
            problems = Collections.unmodifiableList(found);
        }
    }

    /** JUnit/kit seam: answers {@code key} with this identity until {@link #unregisterTestKey} (never read from disk). */
    static void registerTestKey(Native950BossKey identity) {
        if (identity == null) throw new IllegalArgumentException("null identity");
        synchronized (CACHE) { TEST_KEYS.put(identity.key, identity); }
        Native950BossRegistry.invalidate();
    }

    static void unregisterTestKey(String key) {
        synchronized (CACHE) { TEST_KEYS.remove(key); }
        Native950BossRegistry.invalidate();
    }

    /** True when {@code npcId} is a (normal or hard-mode) kill id of this key. */
    boolean kills(int npcId) { return contains(killIds, npcId) || contains(hardModeKillIds, npcId); }

    /** True when {@code npcId} is a hard-mode kill id. */
    boolean hardMode(int npcId) { return contains(hardModeKillIds, npcId); }

    /** True when {@code npcId} is one of the encounter forms. */
    boolean form(int npcId) { return contains(forms, npcId); }

    /** The hard-mode form of {@code normalId}, or -1. */
    int hardModeForm(int normalId) { Integer hm = hardModeForms.get(normalId); return hm == null ? -1 : hm; }

    /** Every NPC id the hook index covers for this key: kill ids, hard-mode kill ids and forms. */
    int[] indexedNpcIds() { return concat(concat(killIds, hardModeKillIds), forms); }

    // ---- parsing helpers
    private static String trim(String s) { return s == null ? null : s.trim(); }
    private static int number(Properties p, String name, int absent, List<String> problems) {
        String v = trim(p.getProperty(name));
        if (v == null || v.isEmpty()) return absent;
        try { return Integer.parseInt(v); } catch (NumberFormatException bad) { problems.add(name + "=" + v + " is not numeric"); return absent; }
    }
    private static int[] ids(Properties p, String name, List<String> problems) {
        String v = trim(p.getProperty(name));
        if (v == null || v.isEmpty()) return new int[0];
        List<Integer> out = new ArrayList<Integer>();
        for (String part : v.split(",")) {
            String s = part.trim();
            if (s.isEmpty()) continue;
            try {
                int id = Integer.parseInt(s);
                if (id < 0) problems.add(name + " lists a negative id " + id);
                else if (out.contains(id)) problems.add(name + " lists " + id + " twice");
                else out.add(id);
            } catch (NumberFormatException bad) { problems.add(name + " lists a non-numeric id " + s); }
        }
        int[] result = new int[out.size()];
        for (int i = 0; i < result.length; i++) result[i] = out.get(i);
        return result;
    }
    static boolean contains(int[] ids, int id) { if (ids != null) for (int v : ids) if (v == id) return true; return false; }
    static int[] concat(int[] a, int[] b) {
        int[] out = new int[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length); System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    @Override public String toString() { return "Native950BossKey[" + key + " \"" + name + "\" kills " + java.util.Arrays.toString(killIds) + "]"; }
}

package com.rs.game.player.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * BOSSES foundation (C0, complete): the reflective module registry (FOUNDATION 2.1, 3.6); mirrors
 * {@code Native950QuestRegistry.loadModule} (C/Native950QuestRegistry.java:113-133).
 *
 * <p><b>Loading.</b> Each {@link Native950BossModuleTable} row is loaded with
 * {@code Class.forName("com.rs.game.player.client." + simpleName)}: a missing class is "absent" (not landed yet); a
 * class that fails to link or construct, that is not a {@link Native950BossModule}, or whose {@code key()} differs from
 * its row is a recorded {@link #failures() failure} that never escapes the registry. Registering a module registers its
 * data: {@code Native950BossKey.of(key)} (boss keys), {@code Native950BossPresentation.register(key)} and its standing
 * rows (read by {@code Native950BossStanding}); a data failure is recorded against the key and reported by
 * {@link #verifyModules()}. The table is loaded lazily on first use and eagerly by {@link #preload()} (bootstrap task
 * H44), so no reflection or TSV parsing happens mid-tick in production.
 *
 * <p><b>Test modules</b> ({@link #registerTestModule}) come after the table modules, answer
 * {@link Native950BossModuleTable#TEST_MODULE_ID} as their id and are never saved. Every registration change bumps
 * {@link #generation()}, which invalidates the dispatcher index ({@code Native950BossHooks}), the standing index and
 * the identity reverse index.
 */
public final class Native950BossRegistry {
    private static final Object LOCK = new Object();
    private static final AtomicInteger GENERATION = new AtomicInteger();
    /** Set (under LOCK) before the table loads, so a module that asks the registry while it loads does not recurse; read lock-free on the hot paths. */
    private static volatile boolean loaded;
    private static final List<Native950BossModule> TABLE_MODULES = new ArrayList<Native950BossModule>();
    private static final List<Native950BossModule> TEST_MODULES = new ArrayList<Native950BossModule>();
    private static final Map<String, String> FAILURES = new LinkedHashMap<String, String>();
    private static final Map<String, String> DATA_PROBLEMS = new LinkedHashMap<String, String>();
    private static final Set<String> ABSENT = new LinkedHashSet<String>();

    private Native950BossRegistry() { }

    /**
     * Loads the table once. Lock-free after the first call ({@link #generation()} is on the per-viewer hot paths); a
     * reader that races the first load sees the pre-load generation and the lists only under LOCK (complete), and
     * rebuilds its index when the generation moves.
     */
    private static void ensureLoaded() {
        if (loaded) return;
        synchronized (LOCK) {
            if (loaded) return;
            loaded = true;
            for (Object[] row : Native950BossModuleTable.ROWS) load((String) row[1], (String) row[2]);
            GENERATION.incrementAndGet();
        }
    }

    /** Loads one table row reflectively (lock held). */
    private static void load(String key, String simpleName) {
        Native950BossModule module;
        try { module = instantiate(key, simpleName); }
        catch (LoadFailure broken) { failed(key, simpleName, broken.getCause()); return; }
        if (module == null) { ABSENT.add(key); return; }
        TABLE_MODULES.add(module);
        registerData(module);
    }

    /** Why a row's class exists but cannot be a module; the cause is the original failure. */
    static final class LoadFailure extends RuntimeException {
        LoadFailure(Throwable cause) { super(String.valueOf(cause), cause); }
    }

    /**
     * Instantiates the class of one row: null when the class does not exist (not landed); the module when it links,
     * constructs, is a {@link Native950BossModule} and answers {@code key}; otherwise throws {@link LoadFailure}. Registers
     * nothing (the loader and JUnit share it).
     */
    static Native950BossModule instantiate(String key, String simpleName) {
        Class<?> type;
        try { type = Class.forName("com.rs.game.player.client." + simpleName); }
        catch (ClassNotFoundException notLandedYet) { return null; }
        catch (LinkageError broken) { throw new LoadFailure(broken); }
        try {
            if (!Native950BossModule.class.isAssignableFrom(type)) throw new IllegalStateException(simpleName + " is not a Native950BossModule");
            java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            Native950BossModule module = (Native950BossModule) constructor.newInstance();
            if (!key.equals(module.key())) throw new IllegalStateException("key " + module.key() + " != table key " + key);
            return module;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError | AssertionError | StackOverflowError broken) {
            throw new LoadFailure(broken instanceof java.lang.reflect.InvocationTargetException && broken.getCause() != null ? broken.getCause() : broken);
        }
    }

    private static void failed(String key, String simpleName, Throwable broken) {
        FAILURES.put(key, simpleName + ": " + broken);
        System.err.println("[Valthyron952] boss module " + simpleName + " (" + key + ") failed to load: " + broken);
    }

    /** A module's data: identity (boss keys), presentation rows. Failures are recorded, never thrown. */
    private static void registerData(Native950BossModule module) {
        String key = module.key();
        try {
            if (!Native950BossModuleTable.isSystemKey(key)) Native950BossKey.of(key);
        } catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { DATA_PROBLEMS.put(key + " identity", String.valueOf(broken)); }
        try { Native950BossPresentation.register(key); }
        catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { DATA_PROBLEMS.put(key + " presentation", String.valueOf(broken)); }
    }

    /** The registration generation (bumped by every change); indexes rebuild when it moves. */
    static int generation() { ensureLoaded(); return GENERATION.get(); }

    /** Bumps the generation (identity test keys, reindexing). */
    static void invalidate() { GENERATION.incrementAndGet(); }

    /** Every registered module: table order (landed rows only), then test modules in registration order. */
    static List<Native950BossModule> modules() {
        ensureLoaded();
        synchronized (LOCK) {
            List<Native950BossModule> all = new ArrayList<Native950BossModule>(TABLE_MODULES.size() + TEST_MODULES.size());
            all.addAll(TABLE_MODULES); all.addAll(TEST_MODULES);
            return Collections.unmodifiableList(all);
        }
    }

    /** The registered module of {@code key}, or null when not landed (or not registered as a test module). */
    static Native950BossModule module(String key) {
        if (key == null) return null;
        for (Native950BossModule m : modules()) if (key.equals(m.key())) return m;
        return null;
    }

    /** The table id of {@code key}; {@link Native950BossModuleTable#TEST_MODULE_ID} for a registered test module; -1 when unknown. */
    static int moduleId(String key) {
        if (key == null) return -1;
        ensureLoaded();
        synchronized (LOCK) { for (Native950BossModule m : TEST_MODULES) if (key.equals(m.key())) return Native950BossModuleTable.TEST_MODULE_ID; }
        Object[] row = Native950BossModuleTable.row(key);
        return row == null ? -1 : (Integer) row[0];
    }

    /** The tag-40 byte budget of {@code key} (its table row); 0 for test modules and unknown keys (never saved). */
    static int budget(String key) {
        if (key == null) return 0;
        ensureLoaded();
        synchronized (LOCK) { for (Native950BossModule m : TEST_MODULES) if (key.equals(m.key())) return 0; }
        Object[] row = Native950BossModuleTable.row(key);
        return row == null ? 0 : (Integer) row[3];
    }

    /** key -> load failure (class exists but broke). */
    static Map<String, String> failures() {
        ensureLoaded();
        synchronized (LOCK) { return Collections.unmodifiableMap(new LinkedHashMap<String, String>(FAILURES)); }
    }

    /** Keys whose class has not landed yet. */
    static Set<String> absent() {
        ensureLoaded();
        synchronized (LOCK) { return Collections.unmodifiableSet(new LinkedHashSet<String>(ABSENT)); }
    }

    /** Acceptance/JUnit seam: registers a test module (any key no registered module uses). */
    static synchronized void registerTestModule(Native950BossModule m) {
        if (m == null || m.key() == null || m.key().isEmpty()) throw new IllegalArgumentException("A test module needs a key");
        ensureLoaded();
        synchronized (LOCK) {
            for (Native950BossModule other : TABLE_MODULES) if (other.key().equals(m.key())) throw new IllegalStateException("Boss module " + m.key() + " is already registered");
            for (Native950BossModule other : TEST_MODULES) if (other == m || other.key().equals(m.key())) throw new IllegalStateException("Boss test module " + m.key() + " is already registered");
            TEST_MODULES.add(m);
        }
        try { Native950BossPresentation.register(m.key()); }
        catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { synchronized (LOCK) { DATA_PROBLEMS.put(m.key() + " presentation", String.valueOf(broken)); } }
        GENERATION.incrementAndGet();
    }

    /** Acceptance/JUnit seam: removes a module registered by {@link #registerTestModule}. */
    static synchronized void unregisterTestModule(Native950BossModule m) {
        if (m == null) return;
        boolean removed;
        synchronized (LOCK) { removed = TEST_MODULES.remove(m); if (removed) DATA_PROBLEMS.remove(m.key() + " presentation"); }
        if (removed) GENERATION.incrementAndGet();
    }

    /**
     * H44 bootstrap task: load the table, then each landed module's identity, standing rows, presentation and profile
     * rows once, so nothing is parsed mid-tick. Never throws; every problem is kept for {@link #verifyModules()}.
     */
    static void preload() {
        ensureLoaded();
        for (Native950BossModule m : modules()) {
            String key = m.key();
            try { if (!Native950BossModuleTable.isSystemKey(key)) Native950BossKey.of(key); }
            catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { dataProblem(key + " identity", broken); }
            try { Native950BossStanding.index(); }
            catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { dataProblem(key + " standing", broken); }
            Native950BossKey identity = null;
            try { identity = Native950BossModuleTable.isSystemKey(key) ? null : Native950BossKey.of(key); }
            catch (RuntimeException | LinkageError | AssertionError | StackOverflowError ignored) { /* recorded above */ }
            if (identity != null && Native950BossProfiles.hasData(key)) {
                try { preloadProfiles(identity); }
                catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { dataProblem(key + " profiles", broken); }
            }
        }
        try { Native950BossKey.problems(); } catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { dataProblem("identity index", broken); }
        try { Native950BossHooks.audit(); } catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { dataProblem("hook index", broken); }
    }

    /** Forms include passive placed actors; every authored combat row and every kill-credit form must load. */
    static void preloadProfiles(Native950BossKey identity) {
        for (Native950BossProfiles.Row row : Native950BossProfiles.rows(identity.key).values())
            Native950BossProfiles.profile(identity.key, row.npcId);
        for (int id : identity.killIds) Native950BossProfiles.profile(identity.key, id);
        for (int id : identity.hardModeKillIds) Native950BossProfiles.profile(identity.key, id);
    }

    private static void dataProblem(String what, Throwable broken) {
        synchronized (LOCK) { DATA_PROBLEMS.put(what, String.valueOf(broken)); }
    }

    /** Data problems recorded at registration and preload (tests, the dev command). */
    static Map<String, String> dataProblems() {
        ensureLoaded();
        synchronized (LOCK) { return Collections.unmodifiableMap(new LinkedHashMap<String, String>(DATA_PROBLEMS)); }
    }

    /**
     * Preflight (H37, the one boss call that MAY throw): load failures, recorded data problems, every module's
     * {@code verifyCacheBindings}, {@code Native950BossHooks.audit()}, the identity index, and each landed boss's data -
     * identity (must exist for a boss key), profiles, attacks, drops, presentation and pins, each verified when its
     * resource exists. Throws once with every problem.
     */
    public static void verifyModules() {
        List<String> problems = new ArrayList<String>();
        for (Map.Entry<String, String> failure : failures().entrySet()) problems.add("load " + failure.getKey() + ": " + failure.getValue());
        for (Map.Entry<String, String> data : dataProblems().entrySet()) problems.add("data " + data.getKey() + ": " + data.getValue());
        for (Native950BossModule module : modules()) {
            String name = module.getClass().getName();
            String key = module.key();
            try {
                module.verifyCacheBindings();
                if (!Native950BossModuleTable.isSystemKey(key) && Native950BossModuleTable.row(key) != null) verifyData(key, problems);
            } catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) {
                problems.add(name + " (" + key + "): " + broken);
            }
        }
        try { problems.addAll(Native950BossKey.problems()); } catch (RuntimeException | LinkageError broken) { problems.add("identity index: " + broken); }
        try { problems.addAll(Native950BossHooks.audit()); } catch (RuntimeException | LinkageError broken) { problems.add("hook audit: " + broken); }
        if (!problems.isEmpty()) throw new IllegalStateException("Boss modules failed verification: " + problems);
    }

    /** Per-boss data of a landed roster key; each check runs when its resource exists. */
    private static void verifyData(String key, List<String> problems) {
        Native950BossKey identity = Native950BossKey.of(key);
        if (identity == null) { problems.add(key + ": missing " + Native950BossKey.resource(key)); return; }
        String dir = "/native950/bosses/" + key + "/";
        check(problems, key + " profiles", () -> {
            preloadProfiles(identity);
            Native950BossProfiles.verify(key);
        });
        if (exists(dir + "attacks.tsv")) check(problems, key + " attacks", () -> Native950BossAttacks.load(key));
        if (exists(dir + "drops.tsv")) check(problems, key + " drops", () -> Native950BossDropTables.verify(key));
        if (exists(dir + "presentation.tsv")) check(problems, key + " presentation", () -> Native950BossPresentation.verify(key));
        if (exists(dir + "pins.properties")) check(problems, key + " pins", () -> Native950QuestPinFile.verify(dir + "pins.properties"));
        else problems.add(key + ": missing " + dir + "pins.properties");
    }

    private static boolean exists(String resource) { return Native950BossRegistry.class.getResource(resource) != null; }

    private static void check(List<String> problems, String what, Runnable verification) {
        try { verification.run(); }
        catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { problems.add(what + ": " + broken); }
    }
}

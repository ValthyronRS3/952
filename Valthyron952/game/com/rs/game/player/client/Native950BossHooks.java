package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import com.rs.network.protocol.modern950.Native950PlayerMasks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * BOSSES foundation (C0, complete): the ONE dispatcher every shared-file call site (H1-H47, FOUNDATION 1.2) reaches;
 * mirrors {@code Native950QuestHooks}. No boss is named here: every method dispatches over the modules
 * {@link Native950BossRegistry} registered, or delegates to the foundation class that owns the answer.
 *
 * <p><b>Totality (R6).</b> Every entry's WHOLE body - including the static initialisation of any foundation class it
 * touches - is isolated: a RuntimeException, LinkageError (e.g. ExceptionInInitializerError), AssertionError or
 * StackOverflowError is logged once per (owner, hook), counted in {@link #failures()}/{@link #failureCount()} and answered
 * with the entry's fail-safe default (FOUNDATION 1.2 table: false / null / no-op / 0, and TRUE for {@link #visible}); so no
 * boss or foundation failure can close a session or leave the world tick. Each module call is isolated on its own as
 * well, so one broken module never stops another. Other throwables (OutOfMemoryError, ThreadDeath) propagate.
 *
 * <p><b>Index.</b> Id-scoped hooks consult only the modules that list that NPC, object or item id, through primitive
 * open-addressing tables ({@link IdTable}, as C/Native950QuestHooks.java:59-76). The NPC index covers each module's
 * {@code npcIds()} plus every {@code forms=}/{@code killIds=}/{@code hardModeKillIds=} id of its identity (a transform
 * changes {@code npc.getId()} and must not lose the hooks). Player-scoped hooks run only on modules that override them
 * (reflection check as C/Native950QuestHooks.java:161-164). The index is rebuilt when the registry generation moves.
 *
 * <p><b>Precedence (X20).</b> Claims: the first module in table order that accepts wins (test modules last). Death policy
 * ({@link #graveTile}, {@link #respawnTile}, {@link #safeDeath}, {@link #teleportRefusal}, {@link #logoutRequest}): the module
 * owning the player's context first (the owner of their boss instance session, else the owner of a public battle whose
 * arena contains them), then the other modules in table order, then the {@code Native950BossDeath} defaults. A module's
 * respawn tile inside its own instance without a safe death is refused (the audit reports it, FOUNDATION 2.16 / E25).
 */
final class Native950BossHooks {
    /** Item-on-object dispatch number in {@code Native950Interactions.itemOnObjectMode} (1-24 and 60 are taken). */
    static final int ITEM_ON_OBJECT_MODE = 61;
    private static final String SELF = "Native950BossHooks";
    /** Bound of the runtime audit problems kept (respawn-rule refusals). */
    private static final int RUNTIME_PROBLEM_BOUND = 64;

    private Native950BossHooks() { }

    // ================================================================= index

    /** Minimal int -> module[] open-addressing table (no boxing on the hot paths). */
    static final class IdTable {
        private final int[] keys; private final Native950BossModule[][] values; private final int mask; final int size;
        IdTable(Map<Integer, List<Native950BossModule>> source) {
            int capacity = 16; while (capacity < source.size() * 2 + 2) capacity <<= 1;
            keys = new int[capacity]; values = new Native950BossModule[capacity][]; mask = capacity - 1; size = source.size();
            java.util.Arrays.fill(keys, Integer.MIN_VALUE);
            for (Map.Entry<Integer, List<Native950BossModule>> e : source.entrySet()) {
                if (e.getKey() == Integer.MIN_VALUE) throw new IllegalArgumentException("Integer.MIN_VALUE is the empty-slot marker");
                int at = mix(e.getKey()) & mask;
                while (keys[at] != Integer.MIN_VALUE) at = (at + 1) & mask;
                keys[at] = e.getKey(); values[at] = e.getValue().toArray(new Native950BossModule[0]);
            }
        }
        Native950BossModule[] get(int id) {
            if (id == Integer.MIN_VALUE) return null;
            int at = mix(id) & mask;
            while (true) { int k = keys[at]; if (k == id) return values[at]; if (k == Integer.MIN_VALUE) return null; at = (at + 1) & mask; }
        }
        private static int mix(int h) { h *= 0x9E3779B9; return h ^ (h >>> 16); }
    }

    private static final class Index {
        final int generation;
        final Native950BossModule[] modules;
        final IdTable byNpc, byObject, byItem;
        final Native950BossModule[] afterMovement, login, logout, logoutRequest, death, buttons, text, worldTick, playerTick,
                worldCleared, populate, authored, graveTile, respawnTile, safeDeath, teleportRefusal;
        final List<String> problems;
        Index(int generation, Native950BossModule[] modules, IdTable byNpc, IdTable byObject, IdTable byItem, Map<String, List<Native950BossModule>> scoped, List<String> problems) {
            this.generation = generation; this.modules = modules; this.byNpc = byNpc; this.byObject = byObject; this.byItem = byItem;
            afterMovement = array(scoped, "afterMovement"); login = array(scoped, "onLogin"); logout = array(scoped, "onLogout");
            logoutRequest = array(scoped, "logoutRequest"); death = array(scoped, "onPlayerDeath"); buttons = array(scoped, "handleButton");
            text = array(scoped, "text"); worldTick = array(scoped, "worldTick"); playerTick = array(scoped, "playerTick");
            worldCleared = array(scoped, "worldCleared"); populate = array(scoped, "populateRegion"); authored = array(scoped, "isAuthoredRow");
            graveTile = array(scoped, "graveTile"); respawnTile = array(scoped, "respawnTile"); safeDeath = array(scoped, "safeDeath");
            teleportRefusal = array(scoped, "teleportRefusal");
            this.problems = Collections.unmodifiableList(problems);
        }
        private static Native950BossModule[] array(Map<String, List<Native950BossModule>> scoped, String hook) {
            List<Native950BossModule> list = scoped.get(hook);
            return list == null ? NO_MODULES : list.toArray(NO_MODULES);
        }
    }
    private static final Native950BossModule[] NO_MODULES = new Native950BossModule[0];
    private static volatile Index index;

    /** Player-scoped hooks and the reflection signature used to find the modules that override them. */
    private static final Object[][] SCOPED = {
        {"afterMovement", new Class<?>[]{Player.class, int.class, int.class, int.class}},
        {"onLogin", new Class<?>[]{Player.class}}, {"onLogout", new Class<?>[]{Player.class}},
        {"logoutRequest", new Class<?>[]{Player.class}}, {"onPlayerDeath", new Class<?>[]{Player.class}},
        {"handleButton", new Class<?>[]{Player.class, Native950Actions.InterfaceAction.class}},
        {"text", new Class<?>[]{Player.class, Native950Actions.StringDialogueAction.class}},
        {"worldTick", new Class<?>[0]}, {"playerTick", new Class<?>[]{Player.class}}, {"worldCleared", new Class<?>[0]},
        {"populateRegion", new Class<?>[]{int.class}}, {"isAuthoredRow", new Class<?>[]{int.class, int.class, int.class, int.class}},
        {"graveTile", new Class<?>[]{Player.class}}, {"respawnTile", new Class<?>[]{Player.class}},
        {"safeDeath", new Class<?>[]{Player.class}}, {"teleportRefusal", new Class<?>[]{Player.class, WorldTile.class}},
    };

    private static Index index() {
        int generation = Native950BossRegistry.generation();
        Index current = index;
        if (current == null || current.generation != generation) { current = build(generation); index = current; }
        return current;
    }

    private static Index build(int generation) {
        List<String> problems = new ArrayList<String>();
        List<Native950BossModule> modules = new ArrayList<Native950BossModule>(Native950BossRegistry.modules());
        Map<Integer, List<Native950BossModule>> npcs = new TreeMap<Integer, List<Native950BossModule>>(), objects = new TreeMap<Integer, List<Native950BossModule>>(),
                items = new TreeMap<Integer, List<Native950BossModule>>();
        Map<String, List<Native950BossModule>> scoped = new LinkedHashMap<String, List<Native950BossModule>>();
        for (Native950BossModule m : modules) {
            put(npcs, m, "npcIds", problems); put(objects, m, "objectIds", problems); put(items, m, "itemIds", problems);
            try { // the identity's forms, kill ids and hard-mode kill ids keep the NPC hooks across transforms
                Native950BossKey identity = Native950BossModuleTable.isSystemKey(m.key()) ? null : m.bossKey();
                if (identity != null) for (int id : identity.indexedNpcIds()) add(npcs, id, m);
            } catch (Throwable broken) { if (!isolated(broken)) throw broken; failed(m, "bossKey", broken); problems.add(name(m) + ".bossKey() threw " + broken); }
            for (Object[] hook : SCOPED) {
                String method = (String) hook[0];
                if (overrides(m, method, (Class<?>[]) hook[1])) {
                    List<Native950BossModule> list = scoped.get(method);
                    if (list == null) scoped.put(method, list = new ArrayList<Native950BossModule>());
                    list.add(m);
                }
            }
        }
        return new Index(generation, modules.toArray(NO_MODULES), new IdTable(npcs), new IdTable(objects), new IdTable(items), scoped, problems);
    }

    private static void put(Map<Integer, List<Native950BossModule>> table, Native950BossModule m, String which, List<String> problems) {
        int[] ids;
        try { ids = "npcIds".equals(which) ? m.npcIds() : "objectIds".equals(which) ? m.objectIds() : m.itemIds(); }
        catch (Throwable broken) { if (!isolated(broken)) throw broken; failed(m, which, broken); problems.add(name(m) + "." + which + "() threw " + broken); return; }
        if (ids == null) return;
        for (int id : ids) {
            if (id < 0) { problems.add(name(m) + "." + which + "() lists a negative id " + id); continue; }
            add(table, id, m);
        }
    }

    private static void add(Map<Integer, List<Native950BossModule>> table, int id, Native950BossModule m) {
        List<Native950BossModule> row = table.get(id);
        if (row == null) table.put(id, row = new ArrayList<Native950BossModule>());
        if (!row.contains(m)) row.add(m);
    }

    private static boolean overrides(Native950BossModule m, String method, Class<?>... parameters) {
        try { return m.getClass().getMethod(method, parameters).getDeclaringClass() != Native950BossModule.class; }
        catch (NoSuchMethodException | SecurityException impossible) { return false; }
    }

    /**
     * Index problems (ids that threw or were negative), standing-row problems (duplicates, foreign owners), identity index
     * problems (a kill id claimed by two keys) and runtime refusals (a respawn tile inside the module's own instance without
     * a safe death). Used by {@code Native950BossRegistry.verifyModules}.
     */
    static List<String> audit() {
        List<String> all = new ArrayList<String>(index().problems);
        all.addAll(Native950BossStanding.problems());
        all.addAll(Native950BossKey.problems());
        synchronized (RUNTIME_PROBLEMS) { all.addAll(RUNTIME_PROBLEMS); }
        return all;
    }

    private static final List<String> RUNTIME_PROBLEMS = new ArrayList<String>();
    private static void runtimeProblem(String problem) {
        synchronized (RUNTIME_PROBLEMS) { if (!RUNTIME_PROBLEMS.contains(problem) && RUNTIME_PROBLEMS.size() < RUNTIME_PROBLEM_BOUND) RUNTIME_PROBLEMS.add(problem); }
    }

    // ================================================================= isolation

    private static final Map<String, Integer> FAILURES = new LinkedHashMap<String, Integer>();
    private static long failureCount;

    /** "Class#key" for modules, the simple name otherwise. */
    static String name(Object owner) {
        if (owner == null) return "null";
        if (owner instanceof String) return (String) owner;
        if (owner instanceof Class) return ((Class<?>) owner).getSimpleName();
        Class<?> type = owner.getClass();
        String simple = type.getSimpleName().isEmpty() ? type.getName() : type.getSimpleName();
        if (owner instanceof Native950BossModule) {
            String key;
            try { key = ((Native950BossModule) owner).key(); } catch (RuntimeException | LinkageError broken) { key = "?"; }
            return simple + "#" + key;
        }
        return simple;
    }

    /** Logs the first failure of each (owner, hook) with its stack; counts every one. Also used by combat for encounter/script callbacks. */
    static synchronized void failed(Object owner, String hook, Throwable t) {
        failureCount++;
        String key = name(owner) + "." + hook;
        Integer seen = FAILURES.get(key);
        FAILURES.put(key, seen == null ? 1 : seen + 1);
        if (seen == null) {
            System.err.println("[Valthyron952] boss " + key + " failed and was isolated: " + t);
            StackTraceElement[] trace = t == null ? new StackTraceElement[0] : t.getStackTrace();
            for (int i = 0; i < Math.min(6, trace.length); i++) System.err.println("    at " + trace[i]);
        }
    }

    /** "Owner.hook" -> failures isolated so far (acceptance evidence). */
    static synchronized Map<String, Integer> failures() { return Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(FAILURES)); }
    static synchronized long failureCount() { return failureCount; }

    static boolean isolated(Throwable t) {
        return t instanceof RuntimeException || t instanceof LinkageError || t instanceof AssertionError || t instanceof StackOverflowError;
    }
    private static boolean test(Native950BossModule m, String hook, BooleanSupplier call) {
        try { return call.getAsBoolean(); } catch (Throwable t) { if (!isolated(t)) throw t; failed(m, hook, t); return false; }
    }
    static void run(Object owner, String hook, Runnable call) {
        try { call.run(); } catch (Throwable t) { if (!isolated(t)) throw t; failed(owner, hook, t); }
    }
    private static <T> T get(Native950BossModule m, String hook, Supplier<T> call) {
        try { return call.get(); } catch (Throwable t) { if (!isolated(t)) throw t; failed(m, hook, t); return null; }
    }

    // ================================================================= NPCs (H5-H7, H10, H15, H25, H33, I7)

    private static Native950BossModule npcOwner(Player p, NPC n, int option) {
        if (p == null || n == null) return null;
        Native950BossModule[] candidates = index().byNpc.get(n.getId());
        if (candidates == null) return null;
        for (Native950BossModule m : candidates) if (test(m, "handlesNpc", () -> m.handlesNpc(p, n, option))) return m;
        return null;
    }

    /** H5/H7: a module claims this NPC option (never Attack, which combat routes to the encounter). Fail-safe false. */
    static boolean handlesNpc(Player p, NPC n, int option) {
        try { return npcOwner(p, n, option) != null; }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "handlesNpc", t); return false; }
    }

    /** H7: after the walk and the controller gate. */
    static void interactNpc(Player p, NPC n, int option) {
        try { Native950BossModule m = npcOwner(p, n, option); if (m != null) run(m, "interactNpc", () -> m.interactNpc(p, n, option)); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "interactNpc", t); }
    }

    private static Native950BossModule itemOnNpcOwner(Player p, NPC n, int itemId) {
        if (p == null || n == null) return null;
        Native950BossModule[] candidates = index().byNpc.get(n.getId());
        if (candidates == null) return null;
        for (Native950BossModule m : candidates) if (test(m, "acceptsItemOnNpc", () -> m.acceptsItemOnNpc(p, n, itemId))) return m;
        return null;
    }

    /** H6/H15. Fail-safe false. */
    static boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        try { return itemOnNpcOwner(p, n, itemId) != null; }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "acceptsItemOnNpc", t); return false; }
    }

    /** H15. */
    static void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        try { Native950BossModule m = itemOnNpcOwner(p, n, itemId); if (m != null) run(m, "useItemOnNpc", () -> m.useItemOnNpc(p, n, slot, itemId)); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "useItemOnNpc", t); }
    }

    /** H25: per-viewer visibility (both NPC publication paths + combat {@code available}). Hot path. Fail-safe TRUE. */
    static boolean visible(Player viewer, NPC n) {
        try {
            if (n == null) return true;
            Native950BossModule[] candidates = index().byNpc.get(n.getId());
            if (candidates == null) return true;
            for (Native950BossModule m : candidates) {
                try { if (!m.visible(viewer, n)) return false; }
                catch (Throwable t) { if (!isolated(t)) throw t; failed(m, "visible", t); }
            }
            return true;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "visible", t); return true; }
    }

    /** H10: after the quest text. Fail-safe null. */
    static String examineNpc(Player p, NPC n) {
        try {
            Native950BossModule[] candidates = n == null ? null : index().byNpc.get(n.getId());
            if (candidates == null) return null;
            for (Native950BossModule m : candidates) { String text = get(m, "examineNpc", () -> m.examineNpc(p, n)); if (text != null) return text; }
            return null;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "examineNpc", t); return null; }
    }

    /** H33: attack, provoke, abilities, familiars, aggression. Fail-safe null. */
    static String attackRefusal(Player p, NPC n) {
        try {
            if (p == null || n == null) return null;
            String status=Native950BossStatus.attackRefusal(p);if(status!=null)return status;
            Native950BossModule[] candidates = index().byNpc.get(n.getId());
            if (candidates == null) return null;
            for (Native950BossModule m : candidates) { String refusal = get(m, "attackRefusal", () -> m.attackRefusal(p, n)); if (refusal != null) return refusal; }
            return null;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "attackRefusal", t); return null; }
    }

    /** I7: an ORDINARY module-listed NPC's aggression radius; -1 = engine rule (also the fail-safe). */
    static int aggressionRadius(NPC n) {
        try {
            Native950BossModule[] candidates = n == null ? null : index().byNpc.get(n.getId());
            if (candidates == null) return -1;
            for (Native950BossModule m : candidates) { Integer r = get(m, "aggressionRadius", () -> m.aggressionRadius(n)); if (r != null && r >= 0) return r; }
            return -1;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "aggressionRadius", t); return -1; }
    }

    /** I7: null = engine rule (also the fail-safe); FALSE = never tolerant. */
    static Boolean tolerant(Player p, NPC n) {
        try {
            Native950BossModule[] candidates = n == null ? null : index().byNpc.get(n.getId());
            if (candidates == null) return null;
            for (Native950BossModule m : candidates) { Boolean answer = get(m, "tolerant", () -> m.tolerant(p, n)); if (answer != null) return answer; }
            return null;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "tolerant", t); return null; }
    }

    /** I7: GWD god-item protection. Fail-safe false. */
    static boolean aggressionSuppressed(Player p, NPC n) {
        try {
            Native950BossModule[] candidates = n == null ? null : index().byNpc.get(n.getId());
            if (candidates == null) return false;
            for (Native950BossModule m : candidates) if (test(m, "aggressionSuppressed", () -> m.aggressionSuppressed(p, n))) return true;
            return false;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "aggressionSuppressed", t); return false; }
    }

    /** H32 last statement: any native death of an indexed NPC, after rewards. */
    static void onNpcDeath(Player credited, NPC n) {
        try {
            Native950BossModule[] candidates = n == null ? null : index().byNpc.get(n.getId());
            if (candidates != null) for (Native950BossModule m : candidates) run(m, "onNpcDeath", () -> m.onNpcDeath(credited, n));
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "onNpcDeath", t); }
    }

    /**
     * H32 first statement: true when the boss rewards took this death over ({@code Native950BossRewards.handles}: a kill id
     * of the battle's key or a manual-credit battle), after running them isolated; false (the ordinary chain runs) when
     * they did not claim it or the claim itself failed. Once claimed, a failing reward still answers true (the ordinary
     * chain must not pay a boss kill as an ordinary drop).
     */
    static boolean rewardsDeath(NPC npc, Player credited) {
        try { if (npc == null || !Native950BossRewards.handles(npc)) return false; }
        catch (Throwable t) { if (!isolated(t)) throw t; failed("Native950BossRewards", "handles", t); return false; }
        try { Native950BossRewards.death(npc, credited); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed("Native950BossRewards", "death", t); }
        return true;
    }

    // ================================================================= objects (H3, H4, H8, H9, H13, H14, H17)

    private static Native950BossModule objectOwner(Player p, WorldObject o, int option) {
        if (p == null || o == null) return null;
        Native950BossModule[] candidates = index().byObject.get(o.getId());
        if (candidates == null) return null;
        for (Native950BossModule m : candidates) if (test(m, "acceptsObject", () -> m.acceptsObject(p, o, option))) return m;
        return null;
    }

    /** H3/H4. Fail-safe false. */
    static boolean acceptsObject(Player p, WorldObject o, int option) {
        try { return objectOwner(p, o, option) != null; }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "acceptsObject", t); return false; }
    }

    /** H4: after the walk and the controller gate; the same owner the claim chose. */
    static void useObject(Player p, WorldObject o, int option) {
        try { Native950BossModule m = objectOwner(p, o, option); if (m != null) run(m, "useObject", () -> m.useObject(p, o, option)); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "useObject", t); }
    }

    /** H9: the tile the router walks to before the option, or null for the ordinary object route. */
    static WorldTile approach(Player p, WorldObject o, int option) {
        try { Native950BossModule m = objectOwner(p, o, option); return m == null ? null : get(m, "approach", () -> m.approach(p, o, option)); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "approach", t); return null; }
    }

    /** H17: multiloc forms; per slot per click. Fail-safe false. */
    static boolean matches(WorldObject o, int clickedId, Player p) {
        try {
            if (o == null) return false;
            Native950BossModule[] candidates = index().byObject.get(o.getId());
            if (candidates == null) return false;
            for (Native950BossModule m : candidates) {
                try { if (m.matches(o, clickedId, p)) return true; }
                catch (Throwable t) { if (!isolated(t)) throw t; failed(m, "matches", t); }
            }
            return false;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "matches", t); return false; }
    }

    /** H8: after the quest text. Fail-safe null. */
    static String examineObject(Player p, WorldObject o) {
        try {
            Native950BossModule[] candidates = o == null ? null : index().byObject.get(o.getId());
            if (candidates == null) return null;
            for (Native950BossModule m : candidates) { String text = get(m, "examineObject", () -> m.examineObject(p, o)); if (text != null) return text; }
            return null;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "examineObject", t); return null; }
    }

    private static Native950BossModule itemOnObjectOwner(Player p, WorldObject o, int itemId) {
        if (p == null || o == null) return null;
        Native950BossModule[] candidates = index().byObject.get(o.getId());
        if (candidates == null) return null;
        for (Native950BossModule m : candidates) if (test(m, "acceptsItemOnObject", () -> m.acceptsItemOnObject(p, o, itemId))) return m;
        return null;
    }

    /** H13 (mode {@link #ITEM_ON_OBJECT_MODE}). Fail-safe false. */
    static boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        try { return itemOnObjectOwner(p, o, itemId) != null; }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "acceptsItemOnObject", t); return false; }
    }

    /** H14. */
    static void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        try { Native950BossModule m = itemOnObjectOwner(p, o, itemId); if (m != null) run(m, "useItemOnObject", () -> m.useItemOnObject(p, o, slot, itemId)); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "useItemOnObject", t); }
    }

    // ================================================================= items and interfaces (H1, H11, H12, H16, H42)

    private static Native950BossModule pairOwner(Player p, int a, int b) {
        if (p == null) return null;
        for (int id : new int[]{a, b}) {
            Native950BossModule[] candidates = index().byItem.get(id);
            if (candidates == null) continue;
            for (Native950BossModule m : candidates) if (test(m, "handlesPair", () -> m.handlesPair(p, a, b))) return m;
        }
        return null;
    }

    /** H12. Fail-safe false. */
    static boolean handlesPair(Player p, int a, int b) {
        try { return pairOwner(p, a, b) != null; }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "handlesPair", t); return false; }
    }

    /** H12. Fail-safe false. */
    static boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        try { Native950BossModule m = pairOwner(p, idA, idB); return m != null && test(m, "combine", () -> m.combine(p, slotA, idA, slotB, idB)); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "combine", t); return false; }
    }

    private static Native950BossModule itemOwner(Player p, int id, String option) {
        if (p == null) return null;
        Native950BossModule[] candidates = index().byItem.get(id);
        if (candidates == null) return null;
        for (Native950BossModule m : candidates) if (test(m, "handlesItem", () -> m.handlesItem(p, id, option))) return m;
        return null;
    }

    /** H16. Fail-safe false. */
    static boolean handlesItem(Player p, int id, String option) {
        try { return itemOwner(p, id, option) != null; }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "handlesItem", t); return false; }
    }

    /** H16. */
    static void useInventory(Player p, int slot, int id, String option) {
        try { Native950BossModule m = itemOwner(p, id, option); if (m != null) run(m, "useInventory", () -> m.useInventory(p, slot, id, option)); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "useInventory", t); }
    }

    /** H11/H42: the first overriding module (table order) that handles the button. Fail-safe false. */
    static boolean handleButton(Player p, Native950Actions.InterfaceAction action) {
        try {
            if (p == null || action == null) return false;
            for (Native950BossModule m : index().buttons) if (test(m, "handleButton", () -> m.handleButton(p, action))) return true;
            return false;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "handleButton", t); return false; }
    }

    /** H1: string input (join by name, prompts). Fail-safe false. */
    static boolean text(Player p, Native950Actions.StringDialogueAction action) {
        try {
            if (p == null || action == null) return false;
            for (Native950BossModule m : index().text) if (test(m, "text", () -> m.text(p, action))) return true;
            return false;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "text", t); return false; }
    }

    // ================================================================= player lifecycle (H2, H18-H20, H27, H40, H41)

    /** H2. */
    static void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        Native950AchievementGwd1.moved(p);
        Native950AchievementHeart.moved(p);
        Native950AchievementCombat.moved(p);
        try {
            if (p == null) return;
            for (Native950BossModule m : index().afterMovement) run(m, "afterMovement", () -> m.afterMovement(p, fromX, fromY, fromPlane));
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "afterMovement", t); }
    }

    /** H18. */
    static void onLogin(Player p) {
        try {
            if (p == null) return;
            for (Native950BossModule m : index().login) run(m, "onLogin", () -> m.onLogin(p));
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "onLogin", t); }
    }

    /** Explicit input only: combat/movement ticks never count as escape attempts. */
    static boolean escapeClick(Player p, NPC clicked) {
        try {
            if (p == null || !p.isActive() || p.isDead() || p.hasFinished()) return false;
            Native950BossBattle b = Native950BossBattle.ofMember(p);
            if (b == null || b.closed() || !b.arena().contains(p)) return false;
            for (NPC n : b.npcs()) {
                Native950BossFight f = b.fight(n);
                if (f != null && Boolean.TRUE.equals(get(b.owner(), "escapeClick", () -> f.encounter().escapeClick(f, p, clicked)))) return true;
            }
            return false;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "escapeClick", t); return false; }
    }

    /** H19/H41: a bound, stunned or frozen player cannot walk by any route. Fail-safe false. */
    static boolean walkRefused(Player p) {
        try { return p != null && Native950BossStatus.walkRefusal(p) != null; }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "walkRefused", t); return false; }
    }

    /**
     * H20, before {@code Native950Instances.onLogout} and the final checkpoint: battles see {@code left(LOGOUT)} first,
     * then the modules' {@code onLogout}, then the reward containers' logout rule and the boss statuses are cleared.
     */
    static void onLogout(Player p) {
        try {
            if (p == null) return;
            run("Native950BossCombat", "playerLogout", () -> Native950BossCombat.playerLogout(p));
            for (Native950BossModule m : index().logout) run(m, "onLogout", () -> m.onLogout(p));
            run("Native950BossRewardContainers", "onLogout", () -> Native950BossRewardContainers.onLogout(p));
            run("Native950BossStatus", "clearAll", () -> Native950BossStatus.clearAll(p));
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "onLogout", t); }
    }

    /**
     * H27 (both lethal paths, {@code Native950Death.commit}): every battle the player is engaged or rostered in sees
     * {@code encounter.playerDied}, their pending hits, DoTs and effects are cancelled, then the modules' onPlayerDeath.
     */
    static void onPlayerDeath(Player p) {
        try {
            if (p == null) return;
            run("Native950BossCombat", "playerDied", () -> Native950BossCombat.playerDied(p));
            run("Native950BossStatus", "clearAll", () -> Native950BossStatus.clearAll(p));
            for (Native950BossModule m : index().death) run(m, "onPlayerDeath", () -> m.onPlayerDeath(p));
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "onPlayerDeath", t); }
    }

    /** H40: null = allow; text = refuse/defer (owner-first). Fail-safe null. */
    static String logoutRequest(Player p) {
        try {
            if (p == null) return null;
            for (Native950BossModule m : ordered(p, index().logoutRequest)) { String answer = get(m, "logoutRequest", () -> m.logoutRequest(p)); if (answer != null) return answer; }
            return null;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "logoutRequest", t); return null; }
    }

    // ================================================================= death policy (H28-H31)

    /** The module that owns the player's context: their boss instance session's owner, else a public battle's whose arena contains them. */
    private static Native950BossModule contextOwner(Player p) {
        try {
            Native950BossInstances.Session session = Native950BossInstances.of(p);
            if (session != null) { Native950BossModule m = Native950BossRegistry.module(session.key()); if (m != null) return m; }
            for (Native950BossBattle b : Native950BossBattle.live())
                if (b.session() == null && b.arena() != null && b.arena().contains(p)) return b.owner();
            return null;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "contextOwner", t); return null; }
    }

    /** The overriding modules with the context owner first (when it overrides), then table order. */
    private static Native950BossModule[] ordered(Player p, Native950BossModule[] overriders) {
        if (overriders.length == 0) return overriders;
        Native950BossModule first = contextOwner(p);
        if (first == null) return overriders;
        int at = -1;
        for (int i = 0; i < overriders.length; i++) if (overriders[i] == first) { at = i; break; }
        if (at <= 0) return overriders;
        Native950BossModule[] out = new Native950BossModule[overriders.length];
        out[0] = first;
        for (int i = 0, j = 1; i < overriders.length; i++) if (i != at) out[j++] = overriders[i];
        return out;
    }

    /** H30: the grave tile (owner-first, then the defaults). Fail-safe null. */
    static WorldTile graveTile(Player p) {
        try {
            if (p == null) return null;
            for (Native950BossModule m : ordered(p, index().graveTile)) { WorldTile tile = get(m, "graveTile", () -> m.graveTile(p)); if (tile != null) return tile; }
            return Native950BossDeath.graveTile(p);
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "graveTile", t); return null; }
    }

    /**
     * H28 (and the melee recovery tile): the respawn tile (owner-first, then the defaults). A tile inside the answering
     * module's own instance needs that module's safe death, else it is refused and audited (E25). Fail-safe null.
     */
    static WorldTile respawnTile(Player p) {
        try {
            if (p == null) return null;
            for (Native950BossModule m : ordered(p, index().respawnTile)) {
                WorldTile tile = get(m, "respawnTile", () -> m.respawnTile(p));
                if (tile == null) continue;
                Native950BossInstances.Session session = Native950BossInstances.of(p);
                if (session != null && Native950BossRegistry.module(session.key()) == m && session.instance().containsTile(tile)
                        && get(m, "safeDeath", () -> m.safeDeath(p)) == null) {
                    runtimeProblem(name(m) + ".respawnTile answered a tile inside its own instance without a safeDeath (FOUNDATION 2.16)");
                    continue;
                }
                return tile;
            }
            return Native950BossDeath.respawnTile(p);
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "respawnTile", t); return null; }
    }

    /** H29: non-null = a safe death with the ledger's message. Fail-safe null. */
    static String safeDeath(Player p) {
        try {
            if (p == null) return null;
            for (Native950BossModule m : ordered(p, index().safeDeath)) { String answer = get(m, "safeDeath", () -> m.safeDeath(p)); if (answer != null) return answer; }
            return Native950BossDeath.safeDeath(p);
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "safeDeath", t); return null; }
    }

    /** H31: a refusal text for a teleport to {@code destination} (may be null). Fail-safe null. */
    static String teleportRefusal(Player p, WorldTile destination) {
        try {
            if (p == null) return null;
            String status=Native950BossStatus.teleportRefusal(p);if(status!=null)return status;
            for (Native950BossModule m : ordered(p, index().teleportRefusal)) { String answer = get(m, "teleportRefusal", () -> m.teleportRefusal(p, destination)); if (answer != null) return answer; }
            return Native950BossDeath.teleportRefusal(p);
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "teleportRefusal", t); return null; }
    }

    // ================================================================= world (H21-H24, H26, H39, H43, H44)

    /** H21: one region's boss NPCs, every module's populateRegion, isolated per module. Fail-safe 0. */
    static int populateRegion(int region) {
        try {
            int count = 0;
            for (Native950BossModule m : index().populate) { Integer own = get(m, "populateRegion", () -> m.populateRegion(region)); count += own == null ? 0 : Math.max(0, own); }
            return count;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "populateRegion", t); return 0; }
    }

    /** H22/H24/H43: a SUPPRESS row of a LANDED module (or of sys:standing) names exactly this (id, tile). Fail-safe false. */
    static boolean suppressesStanding(int npcId, int x, int y, int plane) {
        try {
            Native950BossStanding.Row row = Native950BossStanding.row(npcId, x, y, plane);
            return row != null && row.action == Native950BossStanding.Action.SUPPRESS;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "suppressesStanding", t); return false; }
    }

    /** H22/H24 after placement: an ADOPT row hands the placed NPC to its owner's {@code adopt}. Never a spawn failure. */
    static void placed(NPC npc) {
        try {
            if (npc == null) return;
            WorldTile home = npc.getRespawnTile() != null ? npc.getRespawnTile() : npc;
            Native950BossStanding.Row row = Native950BossStanding.row(npc.getId(), home.getX(), home.getY(), home.getPlane());
            if (row == null || row.action != Native950BossStanding.Action.ADOPT) return;
            Native950BossModule owner = Native950BossRegistry.module(row.owner);
            if (owner != null) run(owner, "adopt", () -> owner.adopt(npc));
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "placed", t); }
    }

    /** H26: true when a boss module authors exactly this (id, tile). Fail-safe false. */
    static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        try {
            for (Native950BossModule m : index().authored) if (test(m, "isAuthoredRow", () -> m.isAuthoredRow(npcId, x, y, plane))) return true;
            return false;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "isAuthoredRow", t); return false; }
    }

    /**
     * H23 (step 0, bookkeeping only - R3): clear last tick's boss hit-display marks; every module's worldTick; playerTick for
     * every native player; instance expiry; battle bookkeeping. Each part isolated.
     */
    static void worldTick() {
        try {
            run("Native950BossHitDisplay", "clear", Native950BossHitDisplay::clear);
            run("Native950BossStatus", "tick", Native950BossStatus::tick);
            Index current = index();
            for (Native950BossModule m : current.worldTick) run(m, "worldTick", m::worldTick);
            if (current.playerTick.length > 0)
                for (Player p : World.getPlayers()) if (p != null && p.isNative950() && !p.hasFinished())
                    for (Native950BossModule m : current.playerTick) run(m, "playerTick", () -> m.playerTick(p));
            run("Native950BossInstances", "tick", Native950BossInstances::tick);
            run("Native950BossBattle", "tickAll", Native950BossBattle::tickAll);
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "worldTick", t); }
    }

    /**
     * H39, in {@code clearNativeNpcs} before the NPCs are removed: close every live battle and clear the battle maps, every
     * module's worldCleared, every instance session marked "contents lost", the encounter table and hit marks cleared.
     */
    static void worldCleared() {
        try {
            run("Native950BossBattle", "worldCleared", Native950BossBattle::worldCleared);
            for (Native950BossModule m : index().worldCleared) run(m, "worldCleared", m::worldCleared);
            run("Native950BossInstances", "worldCleared", Native950BossInstances::worldCleared);
            run("Native950BossCombat", "worldCleared", Native950BossCombat::worldCleared);
            run("Native950BossHitDisplay", "clear", Native950BossHitDisplay::clear);
            run("Native950BossStatus", "worldCleared", Native950BossStatus::worldCleared);
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "worldCleared", t); }
    }

    /** H44 bootstrap task: registry, identities, standing, presentation, profiles - so nothing is parsed mid-tick. */
    static void preload() {
        try { Native950BossRegistry.preload(); index(); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "preload", t); }
    }

    /** Boss portals: the module's portal destination, or null (fail-safe). */
    static WorldTile portalDestination(String key) {
        try { Native950BossModule m = Native950BossRegistry.module(key); return m == null ? null : get(m, "portalDestination", m::portalDestination); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "portalDestination", t); return null; }
    }

    // ================================================================= frames and combat units (H34-H36, H45-H47)

    /** H34: a Graphics queued through Native950BossPresentation this tick for a battle entity, id allow-listed for its key. Fail-safe false. */
    static boolean allowsGraphic(com.rs.game.Graphics g) {
        try { return g != null && Native950BossPresentation.allowsGraphic(g); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "allowsGraphic", t); return false; }
    }

    /** H35: a transform queued on that NPC to an allow-listed encounter form. Fail-safe false. */
    static boolean allowsTransform(NPC npc, int type) {
        try { return npc != null && Native950BossPresentation.allowsTransform(npc, type); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "allowsTransform", t); return false; }
    }

    /** H36: presentation blocks (force movement, tint, name) then protocol blocks (head icons). Fail-safe false. */
    static boolean extraNpcMasks(NPC npc, Native950NpcMasks.Update u, Player viewer) {
        try {
            if (npc == null || u == null) return false;
            boolean any = Native950BossPresentation.extraNpcMasks(npc, u, viewer);
            any |= Native950BossProtocol.extraNpcMasks(npc, u, viewer);
            return any;
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "extraNpcMasks", t); return false; }
    }

    /** H47: player tint (and player transform/name where derived). Fail-safe false. */
    static boolean extraPlayerMasks(Player p, Native950PlayerMasks.Builder b, int viewerIndex) {
        try { return p != null && b != null && Native950BossPresentation.extraPlayerMasks(p, b, viewerIndex); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "extraPlayerMasks", t); return false; }
    }

    /** H46: a Native950EntityMasks refusal of an entity; attributed to its live battle (per reason), if any. No-op fail-safe. */
    static void refused(Entity e, String reason, int n) {
        try {
            if (e == null || n <= 0 || Native950BossBattle.liveCount() == 0) return;
            Native950BossBattle b = e instanceof NPC ? Native950BossBattle.of((NPC) e) : e instanceof Player ? Native950BossBattle.ofMember((Player) e) : null;
            if (b != null) b.recordRefusal(reason, n);
        } catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "refused", t); }
    }

    /** H45: the wiki accuracy of a boss profile's damage type; -1 for every other profile (and the fail-safe). */
    static int profileAccuracy(Native950NpcCombatProfile profile) {
        try { return profile == null ? -1 : Native950BossProfiles.accuracy(profile, profile.damageType); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "profileAccuracy", t); return -1; }
    }

    // ================================================================= tooling (H38)

    /** H38: {@code ;;nxt boss ...} (the caller applies the local-connection gate). Fail-safe: an error text. */
    static String devCommand(Player p, String[] args) {
        try { return Native950BossDevCommand.run(p, args == null ? new String[0] : args); }
        catch (Throwable t) { if (!isolated(t)) throw t; failed(SELF, "devCommand", t); return "The boss command failed: " + t; }
    }

    /** Every registered module (tooling), in dispatch order. */
    static List<Native950BossModule> modules() { return java.util.Arrays.asList(index().modules); }
}


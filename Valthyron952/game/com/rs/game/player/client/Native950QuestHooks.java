package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The quest modules' single seam into the shared router ({@code Native950Interactions}), the world
 * ({@code Native950World} population and tick), combat ({@code Native950MeleeCombat}), the session
 * (login, logout, movement) and NPC/ground-item publication. QUESTS100 foundation: every method is a
 * dispatcher over the modules {@link Native950QuestRegistry} registered; no quest is named here.
 *
 * <p><b>Index.</b> Id-scoped hooks consult only the modules that list that NPC, object or item id
 * ({@link Native950QuestModule#npcIds()} etc.), through primitive open-addressing tables: the per-viewer
 * NPC visibility, the per-hit damage hook and the per-slot multiloc match are hot paths. Player-scoped hooks
 * run only on modules that override them.
 *
 * <p><b>Isolation.</b> Every module call is wrapped: a throw (RuntimeException, LinkageError,
 * AssertionError, StackOverflowError) is logged once per (module, hook), counted in {@link #failures()},
 * and read as "not claimed" / "no change". One broken quest can never break routing, population, ticks or
 * another quest.
 *
 * <p><b>Pre-foundation owners.</b> The seven stream quests, the housing tutorial and the dye makers are still
 * dispatched by their own router lines. Their adapters ({@link Native950QuestLegacyModules}) are consulted
 * here for arbitration only: an object, item or item-on-X they claim is never taken by a module, and an NPC
 * they share with a module opens the shared Talk-to chooser (their entry runs their own conversation).
 */
final class Native950QuestHooks {
    /** Item-on-object dispatch number in {@code Native950Interactions.itemOnObjectMode}; far from the stream-numbered 1-21 block. */
    static final int ITEM_ON_OBJECT_MODE = 60;
    /**
     * The label of the NPC's ordinary conversation in the shared chooser: the wiki transcripts' own wording for it
     * (e.g. Transcript:Hans, "Talk about something else."). APPROXIMATED: retail folds quest topics into each NPC's
     * own first menu; here the topics come first in one shared menu.
     */
    static final String ORDINARY_TOPIC = "Talk about something else.";
    static final String CHOOSER_TITLE = "Select an option.";
    private Native950QuestHooks() { }

    // ================================================================= index

    /** Minimal int -> module[] open-addressing table (no boxing on the hot paths). */
    static final class IdTable {
        private final int[] keys; private final Native950QuestModule[][] values; private final int mask; final int size;
        IdTable(Map<Integer, List<Native950QuestModule>> source) {
            int capacity = 16; while (capacity < source.size() * 2 + 2) capacity <<= 1;
            keys = new int[capacity]; values = new Native950QuestModule[capacity][]; mask = capacity - 1; size = source.size();
            java.util.Arrays.fill(keys, Integer.MIN_VALUE);
            for (Map.Entry<Integer, List<Native950QuestModule>> e : source.entrySet()) {
                int at = mix(e.getKey()) & mask;
                while (keys[at] != Integer.MIN_VALUE) at = (at + 1) & mask;
                keys[at] = e.getKey(); values[at] = e.getValue().toArray(new Native950QuestModule[0]);
            }
        }
        Native950QuestModule[] get(int id) {
            int at = mix(id) & mask;
            while (true) { int k = keys[at]; if (k == id) return values[at]; if (k == Integer.MIN_VALUE) return null; at = (at + 1) & mask; }
        }
        private static int mix(int h) { h *= 0x9E3779B9; return h ^ (h >>> 16); }
    }

    private static final class Index {
        final Native950QuestModule[] modules;
        final Native950QuestLegacyModules.Adapter[] legacy;
        final IdTable byNpc, byObject, byItem;
        final Native950QuestModule[] afterMovement, login, logout, death, buttons, worldTick, playerTick;
        final List<String> problems;
        /** Per module: its spawns() rows that restrict viewers, by NPC id (read once here; the per-viewer check is one probe). */
        final Map<Native950QuestModule, Native950QuestSpawns.RowTable> shownRows;
        /** The registration generation this index was built at (set before it is published). */
        int generation;
        Index(Native950QuestModule[] modules, Native950QuestLegacyModules.Adapter[] legacy, IdTable byNpc, IdTable byObject, IdTable byItem,
              Native950QuestModule[] afterMovement, Native950QuestModule[] login, Native950QuestModule[] logout, Native950QuestModule[] death,
              Native950QuestModule[] buttons, Native950QuestModule[] worldTick, Native950QuestModule[] playerTick, List<String> problems,
              Map<Native950QuestModule, Native950QuestSpawns.RowTable> shownRows) {
            this.modules = modules; this.legacy = legacy; this.byNpc = byNpc; this.byObject = byObject; this.byItem = byItem;
            this.afterMovement = afterMovement; this.login = login; this.logout = logout; this.death = death; this.buttons = buttons;
            this.worldTick = worldTick; this.playerTick = playerTick; this.problems = problems; this.shownRows = shownRows;
        }
    }
    private static volatile Index index;
    /**
     * Bumped by every registration change. The world thread can build an index while a module registers (tests register
     * modules while an earlier suite's world is ticking); an index built at an older generation is rebuilt, never served.
     */
    private static final java.util.concurrent.atomic.AtomicInteger GENERATION = new java.util.concurrent.atomic.AtomicInteger();
    private static final Native950QuestLegacyModules.Adapter DYE_MAKERS = Native950QuestLegacyModules.dyeMakers();
    /** SKILLS15 coordinator: King Roald III's "Ask about the beacons." topic (All Fired Up rewards), a chooser entry indexed on NPC 648 only. */
    private static final Native950QuestLegacyModules.Adapter BEACONS_ROALD = Native950FiremakingBeaconsRoald.adapter();

    /** Rebuilds the index on next use (a module was registered or removed). */
    static void invalidate() { GENERATION.incrementAndGet(); index = null; }

    private static Index index() {
        Index current = index;
        int generation = GENERATION.get(); // read before build() copies the module list
        if (current == null || current.generation != generation) { current = build(); current.generation = generation; index = current; }
        return current;
    }

    private static Index build() {
        List<String> problems = new ArrayList<>();
        List<Native950QuestModule> modules = new ArrayList<>(), afterMovement = new ArrayList<>(), login = new ArrayList<>(), logout = new ArrayList<>(),
                death = new ArrayList<>(), buttons = new ArrayList<>(), worldTick = new ArrayList<>(), playerTick = new ArrayList<>();
        List<Native950QuestLegacyModules.Adapter> legacy = new ArrayList<>();
        Map<Integer, List<Native950QuestModule>> npcs = new TreeMap<>(), objects = new TreeMap<>(), items = new TreeMap<>();
        Map<Native950QuestModule, Native950QuestSpawns.RowTable> shownRows = new java.util.IdentityHashMap<>();
        for (Native950QuestModule m : Native950QuestRegistry.modules()) {
            if (m instanceof Native950QuestLegacyModules.Adapter) { legacy.add((Native950QuestLegacyModules.Adapter) m); continue; }
            modules.add(m);
            put(npcs, m, "npcIds", problems); put(objects, m, "objectIds", problems); put(items, m, "itemIds", problems);
            try { // spawned NPCs are indexed too, so visible()/examine/death reach the module for its own rows
                List<Native950QuestSpawns.Spawn> rows = m.spawns();
                if (rows != null) for (Native950QuestSpawns.Spawn s : rows) if (s != null) {
                    List<Native950QuestModule> row = npcs.computeIfAbsent(s.npcId, k -> new ArrayList<Native950QuestModule>());
                    if (!row.contains(m)) row.add(m);
                }
                shownRows.put(m, Native950QuestSpawns.RowTable.of(rows));
            } catch (Throwable broken) { if (!isolated(broken)) throw broken; failed(m, "spawns", broken); problems.add(name(m) + ".spawns() threw " + broken); }
            if (overrides(m, "afterMovement", Player.class, int.class, int.class, int.class)) afterMovement.add(m);
            if (overrides(m, "onLogin", Player.class)) login.add(m);
            if (overrides(m, "onLogout", Player.class)) logout.add(m);
            if (overrides(m, "onPlayerDeath", Player.class)) death.add(m);
            if (overrides(m, "handleButton", Player.class, Native950Actions.InterfaceAction.class)) buttons.add(m);
            if (overrides(m, "worldTick")) worldTick.add(m);
            if (overrides(m, "playerTick", Player.class)) playerTick.add(m);
        }
        legacy.add(DYE_MAKERS);
        for (int id : BEACONS_ROALD.npcIds()) npcs.computeIfAbsent(id, k -> new ArrayList<Native950QuestModule>()).add(BEACONS_ROALD); // SKILLS15 coordinator: a chooser entry with its own NPC row
        shownRows.put(BEACONS_ROALD, Native950QuestSpawns.RowTable.of(null)); // SKILLS15 coordinator
        Native950QuestModule[] none = new Native950QuestModule[0];
        return new Index(modules.toArray(none), legacy.toArray(new Native950QuestLegacyModules.Adapter[0]), new IdTable(npcs), new IdTable(objects), new IdTable(items),
                afterMovement.toArray(none), login.toArray(none), logout.toArray(none), death.toArray(none), buttons.toArray(none),
                worldTick.toArray(none), playerTick.toArray(none), Collections.unmodifiableList(problems), shownRows);
    }

    private static void put(Map<Integer, List<Native950QuestModule>> table, Native950QuestModule m, String which, List<String> problems) {
        int[] ids;
        try { ids = "npcIds".equals(which) ? m.npcIds() : "objectIds".equals(which) ? m.objectIds() : m.itemIds(); }
        catch (Throwable broken) { if (!isolated(broken)) throw broken; failed(m, which, broken); problems.add(name(m) + "." + which + "() threw " + broken); return; }
        if (ids == null) return;
        for (int id : ids) {
            if (id < 0) { problems.add(name(m) + "." + which + "() lists a negative id " + id); continue; }
            List<Native950QuestModule> row = table.computeIfAbsent(id, k -> new ArrayList<Native950QuestModule>());
            if (!row.contains(m)) row.add(m);
        }
    }

    private static boolean overrides(Native950QuestModule m, String method, Class<?>... parameters) {
        try { return m.getClass().getMethod(method, parameters).getDeclaringClass() != Native950QuestModule.class; }
        catch (NoSuchMethodException | SecurityException impossible) { return false; }
    }

    /** Problems found while indexing (ids that threw or were negative) plus shared-NPC notes; used by verifyModules. */
    static List<String> audit() { return new ArrayList<>(index().problems); }

    // ================================================================= isolation

    private static final Map<String, Integer> FAILURES = new LinkedHashMap<>();
    private static long failureCount;

    static String name(Native950QuestModule m) {
        if (m == null) return "null";
        Class<?> type = m.getClass();
        String simple = type.getSimpleName();
        return (simple.isEmpty() ? type.getName() : simple) + "#" + m.key();
    }

    /** Logs the first failure of each (module, hook) with its stack; counts every one. */
    static synchronized void failed(Native950QuestModule m, String hook, Throwable t) {
        failureCount++;
        String key = name(m) + "." + hook;
        Integer seen = FAILURES.get(key);
        FAILURES.put(key, seen == null ? 1 : seen + 1);
        if (seen == null) {
            System.err.println("[Valthyron952] quest module " + key + " failed and was isolated: " + t);
            StackTraceElement[] trace = t.getStackTrace();
            for (int i = 0; i < Math.min(6, trace.length); i++) System.err.println("    at " + trace[i]);
        }
    }

    /** "Module#key.hook" -> failures isolated so far (acceptance evidence). */
    static synchronized Map<String, Integer> failures() { return Collections.unmodifiableMap(new LinkedHashMap<>(FAILURES)); }
    static synchronized long failureCount() { return failureCount; }

    private static boolean isolated(Throwable t) {
        return t instanceof RuntimeException || t instanceof LinkageError || t instanceof AssertionError || t instanceof StackOverflowError;
    }
    private static boolean test(Native950QuestModule m, String hook, BooleanSupplier call) {
        try { return call.getAsBoolean(); } catch (Throwable t) { if (!isolated(t)) throw t; failed(m, hook, t); return false; }
    }
    private static void run(Native950QuestModule m, String hook, Runnable call) {
        try { call.run(); } catch (Throwable t) { if (!isolated(t)) throw t; failed(m, hook, t); }
    }
    private static <T> T get(Native950QuestModule m, String hook, Supplier<T> call) {
        try { return call.get(); } catch (Throwable t) { if (!isolated(t)) throw t; failed(m, hook, t); return null; }
    }

    // ================================================================= NPCs

    /** Who answers an NPC option: one module directly, or the shared Talk-to chooser. */
    static final class NpcClaim {
        final Native950QuestModule single;
        final List<Native950QuestModule> entries;
        final boolean ordinary;
        /** The ordinary entry's action: the router's own owner the quest branch shadows, or null for the NPC's transcript. */
        final Runnable shadowed;
        NpcClaim(Native950QuestModule single, List<Native950QuestModule> entries, boolean ordinary, Runnable shadowed) {
            this.single = single; this.entries = entries; this.ordinary = ordinary; this.shadowed = shadowed;
        }
    }

    static NpcClaim npcClaim(Player p, NPC n, int option) { return npcClaim(p, n, option, null); }

    /**
     * @param shadowed the router's own owner of this NPC option that the quest branch runs ahead of (an active clue
     *                 step, the Necromancy NPCs... re-dispatched past the quest modules; never a transcript owner), or
     *                 null. On a Talk-to option it becomes the chooser's "Talk about something else." and the chooser is
     *                 always shown, so a module (even one with no topic) never makes that owner unreachable.
     */
    static NpcClaim npcClaim(Player p, NPC n, int option, Runnable shadowed) {
        if (p == null || n == null) return null;
        Native950QuestModule[] candidates = index().byNpc.get(n.getId());
        if (candidates == null) return null;
        List<Native950QuestModule> claimants = null;
        for (Native950QuestModule m : candidates) {
            if (test(m, "handlesNpc", () -> m.handlesNpc(p, n, option))) { if (claimants == null) claimants = new ArrayList<>(2); claimants.add(m); }
        }
        if (claimants == null) return null;
        // Pre-foundation owners of the same NPC and option share the chooser; they are never silently replaced.
        boolean legacyClaims = false;
        for (Native950QuestLegacyModules.Adapter legacy : index().legacy)
            if (test(legacy, "handlesNpc", () -> legacy.handlesNpc(p, n, option))) { claimants.add(legacy); legacyClaims = true; }
        // A pre-foundation quest's router line is itself the shadowed owner: its own chooser entry already runs it,
        // so the ordinary entry keeps playing the NPC's transcript.
        Runnable other = legacyClaims ? null : shadowed;
        boolean ordinary = Native950Transcripts.isTalkOption(safeLabel(n, option)) && (other != null || Native950Transcripts.has(n));
        for (Native950QuestModule claimant : claimants) if (claimant.key() < 0) ordinary = false; // a non-quest owner (the dye makers) IS the ordinary conversation
        if (!ordinary) other = null;
        if (claimants.size() == 1) {
            Native950QuestModule only = claimants.get(0);
            if (!ordinary) return new NpcClaim(only, null, false, null);
            if (other == null) {
                String topic = get(only, "topic", () -> only.topic(p, n));
                if (topic == null) return new NpcClaim(only, null, false, null);
            }
        }
        return new NpcClaim(null, claimants, ordinary, other);
    }

    private static String safeLabel(NPC n, int option) {
        try { return n.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return null; }
    }

    static boolean handlesNpc(Player p, NPC n, int option) { return npcClaim(p, n, option) != null; }

    /** Runs after the walk and the controller gate ({@code Native950Interactions.permittedNpcOption}). */
    static void interactNpc(Player p, NPC n, int option) { interactNpc(p, n, option, null); }

    /** As {@link #interactNpc(Player, NPC, int)}, with the router's owner of this option that the quest branch shadows. */
    static void interactNpc(Player p, NPC n, int option, Runnable shadowed) {
        NpcClaim claim = npcClaim(p, n, option, shadowed);
        if (claim == null) return;
        if (claim.single != null) { Native950QuestModule m = claim.single; run(m, "interactNpc", () -> m.interactNpc(p, n, option)); return; }
        Native950FaceLock.lock(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> chooser(p, n, option, claim, 0), () -> Native950Transcripts.near(p, n)));
    }

    /** One chooser page: up to five entries, the fifth "More..." when more remain. */
    private static List<Step> chooser(Player p, NPC n, int option, NpcClaim claim, int from) {
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        int total = claim.entries.size() + (claim.ordinary ? 1 : 0);
        int room = total - from > 5 ? 4 : 5;
        for (int i = from; i < total && labels.size() < room; i++) {
            if (i < claim.entries.size()) {
                Native950QuestModule m = claim.entries.get(i);
                labels.add(topicLabel(p, n, m));
                branches.add(steps(act(() -> { chosen(p, n, option, m); return null; })));
            } else {
                labels.add(ORDINARY_TOPIC);
                branches.add(steps(act(() -> { if (claim.shadowed != null) claim.shadowed.run(); else Native950Transcripts.talk(p, n); return null; })));
            }
        }
        if (from + labels.size() < total) {
            final int next = from + labels.size();
            labels.add("More...");
            branches.add(steps(act(() -> chooser(p, n, option, claim, next))));
        }
        @SuppressWarnings("unchecked") List<Step>[] array = branches.toArray(new List[0]);
        return steps(menu(CHOOSER_TITLE, labels.toArray(new String[0]), array));
    }

    private static String topicLabel(Player p, NPC n, Native950QuestModule m) {
        if (m instanceof Native950QuestLegacyModules.Adapter) return ((Native950QuestLegacyModules.Adapter) m).label();
        String topic = get(m, "topic", () -> m.topic(p, n));
        if (topic != null && !topic.isEmpty()) return topic;
        Native950QuestCatalog.Quest definition = com.rs.cache.Cache.STORE == null ? null : Native950QuestCatalog.get(m.key());
        return definition == null ? "Quest " + m.key() : definition.name;
    }

    /** A chooser entry: the module re-checks its own claim, then runs its conversation (replacing the chooser). */
    private static void chosen(Player p, NPC n, int option, Native950QuestModule m) {
        if (!test(m, "handlesNpc", () -> m.handlesNpc(p, n, option))) return;
        run(m, "interactNpc", () -> m.interactNpc(p, n, option));
    }

    private static Native950QuestModule itemOnNpcOwner(Player p, NPC n, int itemId) {
        if (p == null || n == null) return null;
        Native950QuestModule[] candidates = index().byNpc.get(n.getId());
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) {
            if (!test(m, "acceptsItemOnNpc", () -> m.acceptsItemOnNpc(p, n, itemId))) continue;
            for (Native950QuestLegacyModules.Adapter legacy : index().legacy)
                if (test(legacy, "acceptsItemOnNpc", () -> legacy.acceptsItemOnNpc(p, n, itemId))) return null;
            return m;
        }
        return null;
    }
    static boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return itemOnNpcOwner(p, n, itemId) != null; }
    /** After the walk and the controller processItemOnNPC gate. */
    static void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        Native950QuestModule m = itemOnNpcOwner(p, n, itemId);
        if (m != null) run(m, "useItemOnNpc", () -> m.useItemOnNpc(p, n, slot, itemId));
    }

    /**
     * The module's {@code spawns()} rows for this NPC id that restrict viewers ({@link Native950QuestSpawns.Spawn#shownTo}),
     * read once when the index was built: one table probe per call. Null when the module is not indexed (not
     * registered, or its {@code spawns()} threw), and the caller then reads {@code spawns()} itself.
     */
    static Native950QuestSpawns.Spawn[] shownRows(Native950QuestModule m, int npcId) {
        Native950QuestSpawns.RowTable table = index().shownRows.get(m);
        return table == null ? null : table.get(npcId);
    }

    /** Per-viewer visibility (both NPC publication paths, through {@link Native950QuestNpcs#visible}). Hot path. */
    static boolean visible(Player viewer, NPC n) {
        if (n == null) return true;
        Native950QuestModule[] candidates = index().byNpc.get(n.getId());
        if (candidates == null) return true;
        for (Native950QuestModule m : candidates) {
            try { if (!m.visible(viewer, n)) return false; }
            catch (Throwable t) { if (!isolated(t)) throw t; failed(m, "visible", t); }
        }
        return true;
    }

    static String examineNpc(Player p, NPC n) {
        Native950QuestModule[] candidates = n == null ? null : index().byNpc.get(n.getId());
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) { String text = get(m, "examineNpc", () -> m.examineNpc(p, n)); if (text != null) return text; }
        return null;
    }

    /** Quest combat refusal: attack, quest aggression (provoke), abilities, familiars and NPC target acquisition. */
    static String attackRefusal(Player p, NPC n) {
        if (p == null || n == null) return null;
        Native950QuestModule[] candidates = index().byNpc.get(n.getId());
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) { String refusal = get(m, "attackRefusal", () -> m.attackRefusal(p, n)); if (refusal != null) return refusal; }
        return null;
    }

    /** Attack click that a quest owns instead of native combat. True once one module consumed it. */
    static boolean consumeAttack(Player p, NPC n) {
        if (p == null || n == null) return false;
        Native950QuestModule[] candidates = index().byNpc.get(n.getId());
        if (candidates == null) return false;
        for (Native950QuestModule m : candidates) {
            try { if (m.consumeAttack(p, n)) return true; }
            catch (Throwable t) { if (!isolated(t)) throw t; failed(m, "consumeAttack", t); }
        }
        return false;
    }

    /** Player-to-NPC damage (every style) about to be applied. Hot path: one table probe when no module lists the NPC. */
    static int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        if (p == null || n == null) return requested;
        Native950QuestModule[] candidates = index().byNpc.get(n.getId());
        if (candidates == null) return requested;
        int damage = requested;
        for (Native950QuestModule m : candidates) {
            try { damage = Math.max(0, m.damage(p, n, damage, look)); }
            catch (Throwable t) { if (!isolated(t)) throw t; failed(m, "damage", t); }
        }
        return damage;
    }

    /** Kill credit from the combat death path ({@code Native950MeleeCombat} Rewards.death), then quest instances. */
    static void onNpcDeath(Player killer, NPC n) {
        if (n == null) return;
        Native950QuestModule[] candidates = index().byNpc.get(n.getId());
        if (candidates != null) for (Native950QuestModule m : candidates) run(m, "onNpcDeath", () -> m.onNpcDeath(killer, n));
        Native950QuestInstances.onNpcDeath(killer, n);
    }

    /** QUESTS10 waterfall-quest: a module's approach range for an NPC ({@link Native950QuestModule#reachesNpc}). One table probe when no module lists it. */
    static boolean reachesNpc(Player p, NPC n, int option) {
        if (p == null || n == null) return false;
        Native950QuestModule[] candidates = index().byNpc.get(n.getId());
        if (candidates == null) return false;
        for (Native950QuestModule m : candidates) if (test(m, "reachesNpc", () -> m.reachesNpc(p, n, option))) return true;
        return false;
    }

    static String shopRefusal(Player p, NPC merchant) {
        Native950QuestModule[] candidates = merchant == null ? null : index().byNpc.get(merchant.getId());
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) { String refusal = get(m, "shopRefusal", () -> m.shopRefusal(p, merchant)); if (refusal != null) return refusal; }
        return null;
    }

    // ================================================================= objects

    private static Native950QuestModule objectOwner(Player p, WorldObject o, int option) {
        if (p == null || o == null) return null;
        Native950QuestModule[] candidates = index().byObject.get(o.getId());
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) {
            if (!test(m, "acceptsObject", () -> m.acceptsObject(p, o, option))) continue;
            for (Native950QuestLegacyModules.Adapter legacy : index().legacy)
                if (test(legacy, "acceptsObject", () -> legacy.acceptsObject(p, o, option))) return null;
            return m;
        }
        return null;
    }
    static boolean acceptsObject(Player p, WorldObject o, int option) { return objectOwner(p, o, option) != null; }
    /** After the walk and the controller processObjectClickN gate; the same owner the claim chose. */
    static void useObject(Player p, WorldObject o, int option) {
        Native950QuestModule m = objectOwner(p, o, option);
        if (m != null) run(m, "useObject", () -> m.useObject(p, o, option));
    }
    /** The tile the router walks to before the option, or null for the ordinary object route. */
    static WorldTile approach(Player p, WorldObject o, int option) {
        Native950QuestModule m = objectOwner(p, o, option);
        return m == null ? null : get(m, "approach", () -> m.approach(p, o, option));
    }
    /** Multiloc forms: true when a module says {@code clickedId} is what this player's client draws for {@code o}. Per slot per click. */
    static boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null) return false;
        Native950QuestModule[] candidates = index().byObject.get(o.getId());
        if (candidates == null) return false;
        for (Native950QuestModule m : candidates) {
            try { if (m.matches(o, clickedId, p)) return true; }
            catch (Throwable t) { if (!isolated(t)) throw t; failed(m, "matches", t); }
        }
        return false;
    }
    static String examineObject(Player p, WorldObject o) {
        Native950QuestModule[] candidates = o == null ? null : index().byObject.get(o.getId());
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) { String text = get(m, "examineObject", () -> m.examineObject(p, o)); if (text != null) return text; }
        return null;
    }
    private static Native950QuestModule itemOnObjectOwner(Player p, WorldObject o, int itemId) {
        if (p == null || o == null) return null;
        Native950QuestModule[] candidates = index().byObject.get(o.getId());
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) {
            if (!test(m, "acceptsItemOnObject", () -> m.acceptsItemOnObject(p, o, itemId))) continue;
            for (Native950QuestLegacyModules.Adapter legacy : index().legacy)
                if (test(legacy, "acceptsItemOnObject", () -> legacy.acceptsItemOnObject(p, o, itemId))) return null;
            return m;
        }
        return null;
    }
    static boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return itemOnObjectOwner(p, o, itemId) != null; }
    static void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        Native950QuestModule m = itemOnObjectOwner(p, o, itemId);
        if (m != null) run(m, "useItemOnObject", () -> m.useItemOnObject(p, o, slot, itemId));
    }
    /** QUESTS10 waterfall-quest: the claiming module's stand tile for an item use, or null for the object route. */
    static WorldTile approachItem(Player p, WorldObject o, int itemId) {
        Native950QuestModule m = itemOnObjectOwner(p, o, itemId);
        return m == null ? null : get(m, "approachItem", () -> m.approachItem(p, o, itemId));
    }

    // ================================================================= backpack, worn, ground

    private static Native950QuestModule pairOwner(Player p, int a, int b) {
        if (p == null) return null;
        for (int id : new int[]{a, b}) {
            Native950QuestModule[] candidates = index().byItem.get(id);
            if (candidates == null) continue;
            for (Native950QuestModule m : candidates) if (test(m, "handlesPair", () -> m.handlesPair(p, a, b))) return m;
        }
        return null;
    }
    static boolean handlesPair(Player p, int a, int b) { return pairOwner(p, a, b) != null; }
    static boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        Native950QuestModule m = pairOwner(p, idA, idB);
        return m != null && test(m, "combine", () -> m.combine(p, slotA, idA, slotB, idB));
    }

    private static Native950QuestModule itemOwner(Player p, int id, String option) {
        if (p == null) return null;
        Native950QuestModule[] candidates = index().byItem.get(id);
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) {
            if (!test(m, "handlesItem", () -> m.handlesItem(p, id, option))) continue;
            for (Native950QuestLegacyModules.Adapter legacy : index().legacy)
                if (test(legacy, "handlesItem", () -> legacy.handlesItem(p, id, option))) return null;
            return m;
        }
        return null;
    }
    /**
     * A module's backpack option, else Rub on a quest lamp: the standard range (41350-41396) for everyone, and any other
     * reward lamp a registered module lists in {@code itemIds()} (Imp Catcher's 39841...).
     */
    static boolean handlesItem(Player p, int id, String option) { return itemOwner(p, id, option) != null || lamp(id, option); }
    static void useInventory(Player p, int slot, int id, String option) {
        Native950QuestModule m = itemOwner(p, id, option);
        if (m != null) { run(m, "useInventory", () -> m.useInventory(p, slot, id, option)); return; }
        if (lamp(id, option)) Native950QuestLamps.use(p, slot, id);
    }
    private static boolean lamp(int id, String option) {
        return Native950QuestLamps.handles(id, option) || index().byItem.get(id) != null && Native950QuestLamps.handlesDeclared(id, option);
    }

    private static Native950QuestModule wornOwner(Player p, int slot, int id, String option) {
        Native950QuestModule[] candidates = p == null ? null : index().byItem.get(id);
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) if (test(m, "handlesWorn", () -> m.handlesWorn(p, slot, id, option))) return m;
        return null;
    }
    static boolean handlesWorn(Player p, int slot, int id, String option) { return wornOwner(p, slot, id, option) != null; }
    static void useWorn(Player p, int slot, int id, String option) {
        Native950QuestModule m = wornOwner(p, slot, id, option);
        if (m != null) run(m, "useWorn", () -> m.useWorn(p, slot, id, option));
    }

    static String equipRefusal(Player p, int itemId) {
        Native950QuestModule[] candidates = p == null ? null : index().byItem.get(itemId);
        if (candidates == null) return null;
        for (Native950QuestModule m : candidates) { String refusal = get(m, "equipRefusal", () -> m.equipRefusal(p, itemId)); if (refusal != null) return refusal; }
        return null;
    }

    /** Per-viewer ground-item filter: publication ({@code Native950GroundItemsView}) and pickup use the same answer. */
    static boolean groundVisible(Player viewer, FloorItem item) {
        if (viewer == null || item == null) return true;
        Native950QuestModule[] candidates = index().byItem.get(item.getId());
        if (candidates == null) return true;
        for (Native950QuestModule m : candidates) {
            try { if (!m.groundVisible(viewer, item)) return false; }
            catch (Throwable t) { if (!isolated(t)) throw t; failed(m, "groundVisible", t); }
        }
        return true;
    }
    static boolean canTake(Player p, FloorItem item) {
        Native950QuestModule[] candidates = p == null || item == null ? null : index().byItem.get(item.getId());
        if (candidates == null) return true;
        for (Native950QuestModule m : candidates) {
            try { if (!m.canTake(p, item)) return false; }
            catch (Throwable t) { if (!isolated(t)) throw t; failed(m, "canTake", t); }
        }
        return true;
    }
    static void taken(Player p, FloorItem item) {
        Native950QuestModule[] candidates = p == null || item == null ? null : index().byItem.get(item.getId());
        if (candidates != null) for (Native950QuestModule m : candidates) run(m, "taken", () -> m.taken(p, item));
    }

    // ================================================================= player lifecycle

    static void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (p == null) return;
        for (Native950QuestModule m : index().afterMovement) run(m, "afterMovement", () -> m.afterMovement(p, fromX, fromY, fromPlane));
    }
    // QUESTS10 biohazard: the teleport signal (Native950QuestModule.afterTeleport), every module, isolated; teleports are rare.
    static void afterTeleport(Player p, int type) {
        if (p == null) return;
        for (Native950QuestModule m : index().modules) run(m, "afterTeleport", () -> m.afterTeleport(p, type));
    }
    static void onLogin(Player p) {
        if (p == null) return;
        for (Native950QuestModule m : index().login) run(m, "onLogin", () -> m.onLogin(p));
    }
    /** Before the logout checkpoint ({@code Native950Session.close}). */
    static void onLogout(Player p) {
        if (p == null) return;
        for (Native950QuestModule m : index().logout) run(m, "onLogout", () -> m.onLogout(p));
        Native950QuestScene.end(p);
        Native950QuestInstances.onLogout(p);
    }
    static void onPlayerDeath(Player p) {
        if (p == null) return;
        for (Native950QuestModule m : index().death) run(m, "onPlayerDeath", () -> m.onPlayerDeath(p));
        Native950QuestScene.end(p);
    }
    static boolean handleButton(Player p, Native950Actions.InterfaceAction action) {
        if (p == null || action == null) return false;
        for (Native950QuestModule m : index().buttons) if (test(m, "handleButton", () -> m.handleButton(p, action))) return true;
        return false;
    }

    // ================================================================= world

    /** True when this exact (id, tile) is a row a quest module authors ({@code Native950AuthoredSources}). */
    static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        for (Native950QuestModule m : index().modules)
            if (test(m, "spawns", () -> Native950QuestSpawns.isRow(m, npcId, x, y, plane)) || test(m, "isAuthoredRow", () -> m.isAuthoredRow(npcId, x, y, plane))) return true;
        return false;
    }
    /** One region's quest NPCs: every module's {@code spawns()} rows, then its own populateRegion; isolated per module. */
    static int populateRegion(int region) {
        int count = 0;
        for (Native950QuestModule m : index().modules) {
            Integer spawned = get(m, "spawns", () -> Native950QuestSpawns.ensure(m, region));
            Integer own = get(m, "populateRegion", () -> m.populateRegion(region));
            count += (spawned == null ? 0 : spawned) + (own == null ? 0 : own);
        }
        return count;
    }
    /** Once per world tick ({@link Native950QuestNpcs#worldTick}): module ticks, then per-player ticks for every native player. */
    static void worldTick() {
        Index current = index();
        for (Native950QuestModule m : current.worldTick) run(m, "worldTick", m::worldTick);
        if (current.playerTick.length > 0)
            for (Player p : World.getPlayers()) if (p != null && p.isNative950() && !p.hasFinished())
                for (Native950QuestModule m : current.playerTick) run(m, "playerTick", () -> m.playerTick(p));
        Native950QuestKills.worldTick();
        Native950QuestInstances.worldTick();
    }

    /** Every registered non-legacy module (tooling). */
    static List<Native950QuestModule> modules() { return java.util.Arrays.asList(index().modules); }
}

package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/**
 * Declarative quest NPC placement (FRAMEWORK 9.1 as data). A module returns its rows from
 * {@link Native950QuestModule#spawns()}; {@link Native950QuestHooks#populateRegion} places them for each
 * region as it loads, {@link Native950QuestHooks#isAuthoredRow} answers the authored-source audit for them,
 * and {@link Native950QuestHooks} indexes their NPC ids so {@link Native950QuestModule#visible} and the other
 * NPC hooks are consulted for them.
 *
 * <p>Rules (every one was a real defect in rounds 1-6):
 * <ul>
 *   <li><b>Never duplicate a standing NPC.</b> Check {@code understand/npc-spawn-index.tsv} first; a row is skipped
 *       when an NPC with the same id already stands within its dedupe radius on the same plane (a city table or
 *       an earlier pass placed it). Rely on that NPC instead of authoring a second one.</li>
 *   <li><b>A blocked tile is logged and counted, never thrown</b> ({@link #blocked()}); one bad row cannot skip
 *       another quest's NPCs (FRAMEWORK P9).</li>
 *   <li>The authored roster ceiling is absorbed by {@code Native950AuthoredSources.placeAuthored}.</li>
 * </ul>
 */
final class Native950QuestSpawns {
    private Native950QuestSpawns() { }

    /** One authored row: a cache NPC id on its wiki tile. */
    static final class Spawn {
        final int npcId; final WorldTile tile; final int wander, dedupeRadius; final Native950NpcCombatProfile profile;
        /** Per-viewer publication for this row (null = everyone): a quest-only NPC, a stage-bearing child id. */
        final BiPredicate<Player, NPC> shownTo;
        Spawn(int npcId, WorldTile tile, int wander, int dedupeRadius, Native950NpcCombatProfile profile, BiPredicate<Player, NPC> shownTo) {
            if (npcId < 0 || tile == null || tile.getPlane() < 0 || tile.getPlane() > 3 || wander < 0 || dedupeRadius < 0)
                throw new IllegalArgumentException("Invalid quest spawn " + npcId + " at " + tile);
            this.npcId = npcId; this.tile = new WorldTile(tile); this.wander = wander; this.dedupeRadius = dedupeRadius; this.profile = profile; this.shownTo = shownTo;
        }
        /** The same row drawn only for viewers the predicate admits (checked per viewer per tick: keep it O(1)). */
        Spawn shownTo(BiPredicate<Player, NPC> predicate) { return new Spawn(npcId, tile, wander, dedupeRadius, profile, predicate); }
        /** True when this NPC is the one this row placed (same id, placed on this home tile). */
        boolean placed(NPC n) {
            if (n == null || n.getId() != npcId) return false;
            WorldTile home = n.getRespawnTile();
            return home != null && home.getX() == tile.getX() && home.getY() == tile.getY() && home.getPlane() == tile.getPlane();
        }
        @Override public String toString() { return "npc " + npcId + " at " + tile.getX() + "," + tile.getY() + "," + tile.getPlane(); }
    }

    /** A standing NPC: no wander, dedupe radius 8, no combat profile. */
    static Spawn at(int npcId, int x, int y, int plane) { return new Spawn(npcId, new WorldTile(x, y, plane), 0, 8, null, null); }
    static Spawn at(int npcId, int x, int y, int plane, int wander, int dedupeRadius, Native950NpcCombatProfile profile) {
        return new Spawn(npcId, new WorldTile(x, y, plane), wander, dedupeRadius, profile, null);
    }

    private static final Map<String, Integer> BLOCKED = new LinkedHashMap<>();

    /** "Module#key npc id at x,y,plane" -> times a row could not be placed on a blocked tile. */
    static synchronized Map<String, Integer> blocked() { return Collections.unmodifiableMap(new LinkedHashMap<>(BLOCKED)); }

    /** Places this module's rows that fall in {@code region}; returns how many NPCs were placed now. */
    static int ensure(Native950QuestModule m, int region) {
        List<Spawn> rows = m.spawns();
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (Spawn s : rows) {
            if (s == null || s.tile.getRegionId() != region) continue;
            m.verifyCacheBindings();
            if (standing(s) != null) continue;
            if (!World.isFloorFree(s.tile.getPlane(), s.tile.getX(), s.tile.getY(), 1)) { refuse(m, s); continue; }
            NPC npc = NPC.createNative950Diagnostic(s.npcId, s.tile);
            if (Native950AuthoredSources.placeAuthored(npc, s.profile, s.wander, "quest " + m.key())) count++;
        }
        return count;
    }

    /** The NPC of this row's id already standing within its dedupe radius on its plane, or null. */
    static NPC standing(Spawn s) {
        for (NPC n : World.getNPCs())
            if (n != null && !n.hasFinished() && n.getId() == s.npcId && n.getPlane() == s.tile.getPlane() && n.withinDistance(s.tile, Math.max(s.dedupeRadius, 0))) return n;
        return null;
    }

    private static synchronized void refuse(Native950QuestModule m, Spawn s) {
        String key = Native950QuestHooks.name(m) + " " + s;
        Integer seen = BLOCKED.put(key, BLOCKED.containsKey(key) ? BLOCKED.get(key) + 1 : 1);
        if (seen == null) System.err.println("[Valthyron952] quest spawn skipped, tile blocked: " + key);
    }

    /** True when this exact (id, tile) is one of the module's rows. */
    static boolean isRow(Native950QuestModule m, int npcId, int x, int y, int plane) {
        List<Spawn> rows = m.spawns();
        if (rows == null) return false;
        for (Spawn s : rows) if (s != null && s.npcId == npcId && s.tile.getX() == x && s.tile.getY() == y && s.tile.getPlane() == plane) return true;
        return false;
    }

    /**
     * The per-viewer rule of the row that placed {@code n} (true when no row restricts it). For {@link Native950QuestModule#visible}.
     * Per NPC per viewer per tick: a registered module's restricting rows come from the hook index (one table probe, then
     * only the rows of this NPC id); an unregistered module's {@code spawns()} is scanned.
     */
    static boolean visible(Native950QuestModule m, Player viewer, NPC n) {
        if (viewer == null || n == null) return true;
        Spawn[] indexed = Native950QuestHooks.shownRows(m, n.getId());
        if (indexed != null) {
            for (Spawn s : indexed) if (s.placed(n)) return s.shownTo.test(viewer, n);
            return true;
        }
        List<Spawn> rows = m.spawns();
        if (rows == null) return true;
        for (Spawn s : rows) if (s != null && s.shownTo != null && s.placed(n)) return s.shownTo.test(viewer, n);
        return true;
    }

    /** One module's viewer-restricted rows by NPC id (int keys, no boxing), built once per hook index. */
    static final class RowTable {
        static final Spawn[] NONE = new Spawn[0];
        private final int[] keys; private final Spawn[][] values; private final int mask;
        private RowTable(Map<Integer, List<Spawn>> source) {
            int capacity = 4; while (capacity < source.size() * 2 + 2) capacity <<= 1;
            keys = new int[capacity]; values = new Spawn[capacity][]; mask = capacity - 1;
            java.util.Arrays.fill(keys, Integer.MIN_VALUE);
            for (Map.Entry<Integer, List<Spawn>> e : source.entrySet()) {
                int at = e.getKey() & mask;
                while (keys[at] != Integer.MIN_VALUE) at = (at + 1) & mask;
                keys[at] = e.getKey(); values[at] = e.getValue().toArray(NONE);
            }
        }
        /** Never null: the rows of this module that restrict viewers (possibly none). */
        static RowTable of(List<Spawn> rows) {
            Map<Integer, List<Spawn>> shown = new java.util.TreeMap<>();
            if (rows != null) for (Spawn s : rows) if (s != null && s.shownTo != null) shown.computeIfAbsent(s.npcId, k -> new java.util.ArrayList<Spawn>()).add(s);
            return new RowTable(shown);
        }
        Spawn[] get(int npcId) {
            int at = npcId & mask;
            while (true) { int k = keys[at]; if (k == npcId) return values[at]; if (k == Integer.MIN_VALUE) return NONE; at = (at + 1) & mask; }
        }
    }
}

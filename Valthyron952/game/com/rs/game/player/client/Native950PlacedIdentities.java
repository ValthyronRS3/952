package com.rs.game.player.client;

import com.rs.cache.Cache;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * Stream {@code npccombat} (round 6): the identity question for a creature a <b>pinned wiki table</b>
 * places, answered by that table instead of by the 910 comparison.
 *
 * <p>{@link Native950IdValidity} compares the 910 definition dump with the 950 cache. It is the right
 * gate for anything keyed by a 910 id - {@code data/npcs/*.json}, the legacy spawns, the legacy drop
 * tables - and it is silent about an id the 910 data never had: 20500 (Giant rat), 27733 (Swamp
 * frog) and 27734 (Jacquelyn) are {@code UNVERIFIABLE} or {@code REPURPOSED} there although the 950
 * cache names them exactly what the RuneScape Wiki does. The combat catalogue and Slayer asked that
 * table anyway (the survey's defect D5: 713 placed ids, 1,547 placements inert).</p>
 *
 * <p>The eleven overlay tables ({@link Native950CityPopulations}) and {@link Native950ModernAreas}
 * already establish each identity they place on their own terms: every row carries the cache name,
 * every id is SHA-256 pinned, and {@code spawns()} refuses the whole table when a pinned definition
 * no longer hashes to its pin or a row's cache name drifted. An id one of those validated tables
 * places is therefore a verified <b>950</b> identity, and this class admits it.</p>
 *
 * <p><b>What admission does NOT grant.</b> A 910 JSON row keyed by an id the validity table refuses
 * describes whatever the 910 cache called that number (combatDefs.json 2310 is not the 950 Calf),
 * so an id admitted here but refused there may use native, wiki-authored data only
 * ({@link Native950NativeCombatRows}) - never the inherited 910 rows. The catalogue enforces that.</p>
 *
 * <p>Deliberately independent of the overlay {@code -D} flags: the question is whether a shipped,
 * pinned table names this identity, not whether this JVM happens to populate it.</p>
 */
public final class Native950PlacedIdentities {

    private Native950PlacedIdentities() { }

    /** One validated table row: the area it belongs to, the identity and its tile. */
    public static final class Row {
        public final String table;
        public final int npcId, x, y, plane;
        Row(String table, int npcId, int x, int y, int plane) {
            this.table = table; this.npcId = npcId; this.x = x; this.y = y; this.plane = plane;
        }
        /** The 64x64 map region this row stands in. */
        public int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    private static Object store;
    private static List<Row> rows;
    private static Map<Integer, String> tables;
    private static Map<String, String> unreadable;

    /** True when the 910 table calls the id safe, or a pinned wiki table places it. */
    public static boolean admitted(int npcId) {
        return Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, npcId) || tablePlaced(npcId);
    }

    /** True when a validated, pinned overlay table places this 950 identity somewhere. */
    public static boolean tablePlaced(int npcId) {
        return table(npcId) != null;
    }

    /** The first table (in placement order) that places this identity, or null. */
    public static synchronized String table(int npcId) {
        load();
        return tables.get(Integer.valueOf(npcId));
    }

    /** Every validated row of every table, in placement order. */
    public static synchronized List<Row> rows() {
        load();
        return rows;
    }

    /** Tables that could not be read (a drifted pin, a missing file) and why; empty when all loaded. */
    public static synchronized Map<String, String> unreadableTables() {
        load();
        return unreadable;
    }

    private static void load() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) {
            rows = Collections.emptyList();
            tables = Collections.emptyMap();
            unreadable = Collections.emptyMap();
            store = null;
            return;
        }
        if (store == Cache.STORE && rows != null) return;
        List<Row> all = new ArrayList<Row>();
        Map<Integer, String> first = new LinkedHashMap<Integer, String>();
        Map<String, String> failed = new TreeMap<String, String>();
        // Same order Native950CityPopulations places them: the curated single-area tables first,
        // then the bulk loader, then the shipped modern-area table.
        read("lumbridge", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950Lumbridge.Spawn r : Native950Lumbridge.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("lumbridge", out); });
        read("varrock", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950Varrock.Spawn r : Native950Varrock.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("varrock", out); });
        read("falador", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950Falador.Spawn r : Native950Falador.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("falador", out); });
        read("ardougne", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950Ardougne.Spawn r : Native950Ardougne.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("ardougne", out); });
        read("alkharid", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950AlKharid.Spawn r : Native950AlKharid.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("alkharid", out); });
        read("edgeville", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950Edgeville.Spawn r : Native950Edgeville.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("edgeville", out); });
        read("taverley", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950Taverley.Spawn r : Native950Taverley.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("taverley", out); });
        read("yanille", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950Yanille.Spawn r : Native950Yanille.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("yanille", out); });
        read("rellekka", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950Rellekka.Spawn r : Native950Rellekka.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("rellekka", out); });
        read("havenhythe", failed, all, () -> { List<int[]> out = new ArrayList<int[]>();
            for (Native950Havenhythe.Spawn r : Native950Havenhythe.spawns()) out.add(new int[] { r.npcId, r.x, r.y, r.plane });
            return tagged("havenhythe", out); });
        read("cities", failed, all, () -> { List<Row> out = new ArrayList<Row>();
            for (Native950Cities.Spawn r : Native950Cities.spawns()) out.add(new Row(r.area, r.npcId, r.x, r.y, r.plane));
            return out; });
        read("modernAreas", failed, all, () -> { List<Row> out = new ArrayList<Row>();
            for (Native950ModernAreas.Spawn r : Native950ModernAreas.spawns()) out.add(new Row("modern:" + r.area, r.npcId, r.x, r.y, r.plane));
            return out; });
        read("slayerSpawns", failed, all, () -> { List<Row> out = new ArrayList<Row>(); // SKILLS11 slayer: Slayer family placements
            for (Native950SlayerSpawns.Spawn r : Native950SlayerSpawns.spawns()) out.add(new Row("modern:slayer", r.npcId, r.x, r.y, r.plane));
            return out; });
        for (Row row : all)
            if (!first.containsKey(Integer.valueOf(row.npcId))) first.put(Integer.valueOf(row.npcId), row.table);
        rows = Collections.unmodifiableList(all);
        tables = Collections.unmodifiableMap(first);
        unreadable = Collections.unmodifiableMap(failed);
        store = Cache.STORE;
        if (!failed.isEmpty())
            System.err.println("[Valthyron952] placed-identity index skipped unreadable tables: " + failed);
    }

    private static List<Row> tagged(String table, List<int[]> keys) {
        List<Row> out = new ArrayList<Row>(keys.size());
        for (int[] k : keys) out.add(new Row(table, k[0], k[1], k[2], k[3]));
        return out;
    }

    /** A table that throws (a drifted pin refuses the whole table) admits nothing and is named. */
    private static void read(String name, Map<String, String> failed, List<Row> into, Supplier<List<Row>> table) {
        try { into.addAll(table.get()); }
        catch (RuntimeException unreadableTable) { failed.put(name, String.valueOf(unreadableTable.getMessage())); }
    }
}

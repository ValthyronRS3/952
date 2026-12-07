package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

/**
 * The Havenhythe wiki-overlay NPC population: a vertical-slice test of rebuilding a single
 * area's spawns from the RuneScape Wiki for the installed 950 cache.
 *
 * <p>The 910-era {@code npcs/spawns.json} still owns the rest of the world. Those rows are
 * served through {@link Native950World#spawnRegion(int)} and the 910-identity gate, which
 * refuses a modern id the 910 data never wrote. Havenhythe's wiki rows are therefore placed
 * through the authored-population channel ({@link Native950World#addAuthoredNpc}) exactly as
 * {@link Native950ModernAreas} does, and this class also tells the data channel which rows to
 * stand down in the regions it covers - the hybrid overlay: where the wiki places a creature,
 * the wiki wins; everywhere else the old row stays.</p>
 *
 * <p>Coordinates come from RS Wiki {@code {{LocLine}}} / {@code {{NPC map}}} pins under a
 * Havenhythe location, harvested and name-resolved in
 * {@code temp/skills4/npcpass/probes/lumbridge/}. The wiki is current RS3 and this cache is
 * ~2024, so every wiki id was resolved by name against the cache, never trusted.</p>
 */
public final class Native950Havenhythe {

    private static final String TABLE = "/native950/havenhythe-npcs-950.tsv";
    private static final String PINS = "/native950/havenhythe-npcs-950.properties";

    /**
     * System property that turns the Havenhythe wiki overlay on. Off by default, exactly like the
     * {@code spawns.json} channel: the many real-cache smokes and acceptances reason about the
     * exact NPC set of a scoped world, and a repopulated Havenhythe changes every one of their
     * counts. The live server opts in from {@code Start-950Server.ps1}.
     */
    public static final String OVERLAY_PROPERTY = "valthyron952.havenhythe";

    /** True when the overlay is enabled for this JVM. Read live so a harness can opt in. */
    public static boolean enabled() { return Boolean.getBoolean(OVERLAY_PROPERTY); }

    private static Object store;
    private static List<Spawn> spawns;
    private static Map<Integer, List<Spawn>> byRegion;
    private static Properties pins;
    private static Set<String> coveredNames;
    private static Set<Integer> coveredIds;
    private static Set<Integer> suppressedIds;
    private static final Map<String, Boolean> verified = new HashMap<String, Boolean>();
    private static final List<NPC> population = new ArrayList<NPC>();

    private Native950Havenhythe() { }

    /** One overlay row: a 950 NPC identity and the tile the wiki draws it on. */
    public static final class Spawn {
        public final int npcId, x, y, plane, wander;
        public final String name;
        Spawn(int npcId, int x, int y, int plane, int wander, String name) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane;
            this.wander = wander; this.name = name;
        }
        /** The 64x64 map region this row stands in. */
        public int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    // ------------------------------------------------------------------ pins

    /** True when NPC {@code id}'s raw index-18 file still hashes to the value the pin file records. */
    public static synchronized boolean npc(int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 0 || id > 65534) return false;
        if (pins == null) loadPins();
        if (store != Cache.STORE) { store = Cache.STORE; verified.clear(); spawns = null; byRegion = null; }
        String key = "npc." + id;
        Boolean cached = verified.get(key);
        if (cached != null) return cached.booleanValue();
        boolean valid = false;
        String expected = pins.getProperty(key);
        if (expected != null) try {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw != null) {
                StringBuilder hex = new StringBuilder();
                for (byte value : MessageDigest.getInstance("SHA-256").digest(raw))
                    hex.append(String.format("%02x", value & 255));
                valid = expected.equals(hex.toString());
            }
        } catch (Exception absent) { valid = false; }
        verified.put(key, Boolean.valueOf(valid));
        return valid;
    }

    private static void loadPins() {
        pins = new Properties();
        try (InputStream in = Native950Havenhythe.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 Havenhythe NPC bindings");
            pins.load(in);
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        if (!"950".equals(pins.getProperty("revision")))
            throw new IllegalStateException("Havenhythe NPC bindings are not revision 950");
        coveredNames = new LinkedHashSet<String>();
        coveredIds = new LinkedHashSet<Integer>();
        suppressedIds = new LinkedHashSet<Integer>();
        String suppressed = pins.getProperty("suppressedIds", "");
        for (String token : suppressed.split(",")) {
            token = token.trim();
            if (!token.isEmpty()) suppressedIds.add(Integer.valueOf(token));
        }
    }

    /** Every pinned identity must still hash to its recorded value and the table must still load. */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        List<Spawn> rows = spawns();
        for (Spawn row : rows)
            if (!npc(row.npcId))
                throw new IllegalStateException("Changed 950 Havenhythe NPC definition: " + row.npcId);
        Set<Integer> ids = new LinkedHashSet<Integer>();
        for (Spawn row : rows) ids.add(Integer.valueOf(row.npcId));
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key) || "suppressedIds".equals(key)) continue;
            if (!key.startsWith("npc."))
                throw new IllegalStateException("Unexpected Havenhythe binding key: " + key);
            if (!ids.contains(Integer.valueOf(key.substring(4))))
                throw new IllegalStateException("Havenhythe pin names an id no row places: " + key);
        }
    }

    // ------------------------------------------------------------------ table

    /** The overlay rows, validated against the live 950 cache. Empty with no read-only cache. */
    public static synchronized List<Spawn> spawns() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && spawns != null) return spawns;
        if (pins == null) loadPins();
        List<Spawn> list = new ArrayList<Spawn>();
        Set<String> tiles = new LinkedHashSet<String>();
        try (InputStream in = Native950Havenhythe.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing 950 Havenhythe NPC table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                if (cell.length != 7) throw new IllegalStateException("Malformed Havenhythe row: " + line);
                int npcId = Integer.parseInt(cell[0]), x = Integer.parseInt(cell[1]),
                        y = Integer.parseInt(cell[2]), plane = Integer.parseInt(cell[3]),
                        wander = Integer.parseInt(cell[4]);
                String name = cell[5], area = cell[6];
                if (plane < 0 || plane > 3 || wander < 0 || wander > 8
                        || x < 1 || y < 1 || x > 16383 || y > 16383)
                    throw new IllegalStateException("Invalid Havenhythe row: " + line);
                if (!"havenhythe".equals(area)) throw new IllegalStateException("Unknown Havenhythe area: " + line);
                if (!npc(npcId) && !Lenient952.lenient()) throw new IllegalStateException("Unpinned Havenhythe NPC: " + line);
                NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(npcId);
                if (definition == null || !name.equals(definition.name)) {
                    if (Lenient952.dropRow("Havenhythe", line, definition == null ? null : definition.name)) continue;
                    throw new IllegalStateException("Havenhythe spawn name drifted: " + line);
                }
                if (!tiles.add(npcId + ":" + x + ":" + y + ":" + plane))
                    throw new IllegalStateException("Duplicate Havenhythe row: " + line);
                list.add(new Spawn(npcId, x, y, plane, wander, name));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        if (list.size() > Native950World.MAX_AUTHORED_NPCS)
            throw new IllegalStateException("The Havenhythe table exceeds MAX_AUTHORED_NPCS: " + list.size());
        for (Spawn row : list) {
            coveredIds.add(Integer.valueOf(row.npcId));
            coveredNames.add(row.name.toLowerCase());
        }
        Map<Integer, List<Spawn>> regions = new TreeMap<Integer, List<Spawn>>();
        for (Spawn row : list) {
            Integer key = Integer.valueOf(row.regionId());
            List<Spawn> bucket = regions.get(key);
            if (bucket == null) regions.put(key, bucket = new ArrayList<Spawn>());
            bucket.add(row);
        }
        for (Map.Entry<Integer, List<Spawn>> entry : regions.entrySet())
            entry.setValue(Collections.unmodifiableList(entry.getValue()));
        store = Cache.STORE;
        byRegion = Collections.unmodifiableMap(regions);
        spawns = Collections.unmodifiableList(list);
        return spawns;
    }

    /** Every region the overlay places a row in, ascending. */
    public static synchronized Set<Integer> regions() {
        spawns();
        return byRegion == null ? Collections.<Integer>emptySet() : byRegion.keySet();
    }

    /** The rows this region carries, in table order; empty when it carries none. */
    public static synchronized List<Spawn> rows(int regionId) {
        spawns();
        if (byRegion == null) return Collections.emptyList();
        List<Spawn> rows = byRegion.get(Integer.valueOf(regionId));
        return rows == null ? Collections.<Spawn>emptyList() : rows;
    }

    // ------------------------------------------------------------------ hybrid overlay

    /** True when this region is covered by the overlay's rows. */
    public static boolean coversRegion(int regionId) {
        return regions().contains(Integer.valueOf(regionId));
    }

    /**
     * True when this exact (id, tile) is a row of the overlay. The roster audit asks it of every
     * authored NPC it finds, so an NPC that merely claims to be authored content cannot pass.
     */
    public static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        for (Spawn row : rows(((x >> 6) << 8) + (y >> 6)))
            if (row.npcId == npcId && row.x == x && row.y == y && row.plane == plane) return true;
        return false;
    }

    /**
     * True when a 910 {@code spawns.json} row must stand down because the wiki overlay now owns
     * that creature in this region. Region-scoped on purpose: a Havenhythe cow must not suppress a
     * cow in Falador. A row is suppressed when the overlay places the same cache name, or when its
     * id is one of the wiki ids the overlay's pins were harvested from (the drift case, e.g. the
     * cow ids now reading Odd Jackrabbit / Loitering Hare / Count Rivance).
     */
    public static synchronized boolean suppresses(int regionId, int npcId, String cacheName) {
        if (!enabled()) return false;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (!coversRegion(regionId)) return false;
        if (coveredIds.contains(Integer.valueOf(npcId))) return true;
        if (suppressedIds.contains(Integer.valueOf(npcId))) return true;
        return cacheName != null && coveredNames.contains(cacheName.toLowerCase());
    }

    // ------------------------------------------------------------------ placement

    /** The live hook: called once per region whose map has just finished loading. World thread only. */
    public static int populateRegion(int regionId) {
        if (!enabled()) return 0;
        if (regionId < 0 || regionId > 65535 || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        List<Spawn> rows = rows(regionId);
        if (rows.isEmpty()) return 0;
        int placed = 0;
        for (Spawn row : rows) if (place(row)) placed++;
        if (placed > 0)
            System.out.println("[Valthyron952] region " + regionId + ": " + placed
                    + " authored Havenhythe NPCs placed");
        return placed;
    }

    /** Places the whole table regardless of loaded regions; for the acceptance harness. World thread only. */
    public static int spawnPopulation() {
        int placed = 0;
        for (Spawn row : spawns()) if (place(row)) placed++;
        return placed;
    }

    /** Forgets and removes every NPC this class placed. World thread only. */
    public static void clearPopulation() {
        for (NPC npc : new ArrayList<NPC>(population)) {
            Native950World.getInstance().removeAuthoredNpc(npc);
            com.rs.game.World.removeNative950Npc(npc);
        }
        population.clear();
    }

    /** The NPCs this class currently holds; the acceptance reads it. */
    public static List<NPC> placed() {
        forget();
        return Collections.unmodifiableList(new ArrayList<NPC>(population));
    }

    private static boolean place(Spawn row) {
        forget();
        if (find(row) != null) return false;
        try {
            NPC npc = NPC.createNative950Diagnostic(row.npcId, new WorldTile(row.x, row.y, row.plane));
            Native950World.getInstance().addAuthoredNpc(npc, null, row.wander);
            population.add(npc);
            return true;
        } catch (RuntimeException unavailable) {
            System.out.println("[Valthyron952] Havenhythe spawn refused " + row.npcId + " at "
                    + row.x + "," + row.y + "," + row.plane + ": " + unavailable.getMessage());
            return false;
        }
    }

    private static NPC find(Spawn row) {
        for (NPC npc : population)
            if (npc.getId() == row.npcId && npc.getRespawnTile().getX() == row.x
                    && npc.getRespawnTile().getY() == row.y && npc.getRespawnTile().getPlane() == row.plane)
                return npc;
        return null;
    }

    /** Drops creatures the world has already removed, so the tracking list cannot grow forever. */
    private static void forget() {
        for (Iterator<NPC> each = population.iterator(); each.hasNext(); )
            if (each.next().hasFinished()) each.remove();
    }
}

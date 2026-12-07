package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

/**
 * SKILLS11 slayer: authored placements for Slayer task families that no shipped table placed, so a master's
 * assignment of that family can be completed (Beastmaster's hounds on Mazcab, skeletal wyverns in the Asgarnian Ice
 * Dungeon, brine rats, killerwatts, warped tortoises/terrorbirds, Cres's creations).
 *
 * <p>Same evidence contract as {@link Native950ModernAreas}: every tile is a RuneScape Wiki {@code {{LocLine}}} pin of
 * the creature's own page, every id is SHA-256 pinned ({@code slayer-spawns-950.properties}) and its cache name is
 * re-checked, and a drifted row is refused rather than spawned as whatever the id means now. Combat comes from the
 * shared catalogue (a native row in {@code npccombat-rows-950.tsv}); nothing is waived here.</p>
 */
public final class Native950SlayerSpawns {
    private Native950SlayerSpawns() { }

    static final String TABLE = "/native950/slayer-spawns-950.tsv";
    static final String PINS = "/native950/slayer-spawns-950.properties";

    /** One placement row. */
    public static final class Spawn {
        public final int npcId, x, y, plane, wander;
        public final String name, wikiPage;
        Spawn(int npcId, int x, int y, int plane, int wander, String name, String wikiPage) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane; this.wander = wander;
            this.name = name; this.wikiPage = wikiPage;
        }
        public int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    private static Object store;
    private static List<Spawn> spawns;
    private static Map<Integer, List<Spawn>> byRegion;
    private static Properties pins;
    private static final List<NPC> population = new ArrayList<NPC>();

    private static synchronized Properties pins() {
        if (pins == null) {
            Properties loaded = new Properties();
            try (InputStream in = Native950SlayerSpawns.class.getResourceAsStream(PINS)) {
                if (in == null) throw new IllegalStateException("Missing 950 Slayer spawn pins");
                loaded.load(in);
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            if (!"950".equals(loaded.getProperty("revision")))
                throw new IllegalStateException("Slayer spawn pins are not revision 950");
            pins = loaded;
        }
        return pins;
    }

    /** True when the id's raw index-18 definition still hashes to its pin. */
    static boolean pinned(int id) {
        String expected = pins().getProperty("npc." + id);
        if (expected == null || Cache.STORE == null) return false;
        byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
        return raw != null && expected.equals(Native950NativeCombatRows.hash(raw));
    }

    /** The validated rows; empty without a read-only cache. A drifted table throws (preflight) / places nothing. */
    public static synchronized List<Spawn> spawns() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && spawns != null) return spawns;
        List<Spawn> list = new ArrayList<Spawn>();
        Set<String> tiles = new LinkedHashSet<String>();
        Map<Integer, Boolean> checked = new TreeMap<Integer, Boolean>();
        try (InputStream in = Native950SlayerSpawns.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing 950 Slayer spawn table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t", -1);
                if (c.length != 7) throw new IllegalStateException("Malformed Slayer spawn row: " + line);
                int id = Integer.parseInt(c[0]), x = Integer.parseInt(c[1]), y = Integer.parseInt(c[2]),
                        plane = Integer.parseInt(c[3]), wander = Integer.parseInt(c[4]);
                if (plane < 0 || plane > 3 || wander < 0 || wander > 8 || x < 1 || y < 1 || x > 16383 || y > 16383)
                    throw new IllegalStateException("Invalid Slayer spawn row: " + line);
                Boolean ok = checked.get(id);
                if (ok == null) {
                    NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
                    ok = (pinned(id) || Lenient952.lenient()) && definition != null && c[5].equals(definition.name);
                    checked.put(id, ok);
                }
                if (!ok) {
                    if (Lenient952.dropRow("Slayer", line, null)) continue;
                    throw new IllegalStateException("Unpinned or renamed Slayer spawn: " + line);
                }
                if (!tiles.add(id + ":" + x + ":" + y + ":" + plane))
                    throw new IllegalStateException("Duplicate Slayer spawn row: " + line);
                list.add(new Spawn(id, x, y, plane, wander, c[5], c[6]));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        Map<Integer, List<Spawn>> regions = new TreeMap<Integer, List<Spawn>>();
        for (Spawn row : list) regions.computeIfAbsent(row.regionId(), k -> new ArrayList<Spawn>()).add(row);
        store = Cache.STORE;
        byRegion = regions;
        spawns = Collections.unmodifiableList(list);
        return spawns;
    }

    /** Preflight: every row still pinned and named. */
    public static void verifyCacheBindings() { spawns(); }

    /** True when this exact (id, tile) is one of this table's rows (Native950AuthoredSources). */
    public static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        List<Spawn> rows;
        try { spawns(); rows = byRegion == null ? null : byRegion.get(((x >> 6) << 8) + (y >> 6)); }
        catch (RuntimeException drifted) { return false; }
        if (rows != null) for (Spawn row : rows)
            if (row.npcId == npcId && row.x == x && row.y == y && row.plane == plane) return true;
        return false;
    }

    /** Native950World.drainSpawnRegions hook: places this region's rows once. World thread only. */
    public static int populateRegion(int regionId) {
        if (regionId < 0 || regionId > 65535 || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        List<Spawn> rows;
        try { spawns(); rows = byRegion.get(regionId); }
        catch (RuntimeException drifted) {
            System.out.println("[Valthyron952] Slayer spawn table refused: " + drifted.getMessage());
            return 0;
        }
        if (rows == null) return 0;
        int placed = 0;
        for (Spawn row : rows) if (place(row)) placed++;
        if (placed > 0) System.out.println("[Valthyron952] region " + regionId + ": " + placed + " Slayer creatures placed");
        return placed;
    }

    /** The whole table at once (acceptance harness, which has no region loading to drive it). World thread only. */
    public static int spawnPopulation() {
        int placed = 0;
        for (Spawn row : spawns()) if (place(row)) placed++;
        return placed;
    }

    /** NPCs this class placed and the world still holds. */
    public static List<NPC> placed() {
        forget();
        return Collections.unmodifiableList(new ArrayList<NPC>(population));
    }

    private static boolean place(Spawn row) {
        forget();
        for (NPC npc : population)
            if (npc.getId() == row.npcId && npc.getRespawnTile().getX() == row.x
                    && npc.getRespawnTile().getY() == row.y && npc.getRespawnTile().getPlane() == row.plane) return false;
        try {
            NPC npc = NPC.createNative950Diagnostic(row.npcId, new WorldTile(row.x, row.y, row.plane));
            if (!Native950AuthoredSources.placeAuthored(npc, null, row.wander, "slayerSpawns")) return false;
            population.add(npc);
            return true;
        } catch (RuntimeException unavailable) {
            System.out.println("[Valthyron952] Slayer spawn refused " + row.npcId + " at " + row.x + "," + row.y + ","
                    + row.plane + ": " + unavailable.getMessage());
            return false;
        }
    }

    private static void forget() {
        for (Iterator<NPC> each = population.iterator(); each.hasNext(); )
            if (each.next().hasFinished()) each.remove();
    }
}

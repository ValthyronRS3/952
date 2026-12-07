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
 * Tool-leprechaun placements the wiki overlay harvest missed (Harmony Island), so every farming
 * patch that the RS3 wiki pins a leprechaun beside still gets Exchange / Note produce / Compost.
 *
 * <p>Same evidence contract as {@link Native950SlayerSpawns}: wiki pin tile, SHA-256 pinned id,
 * cache name re-check. Classic tool-leprechaun ids must also appear in
 * {@code farming-leprechaun-950.properties} so {@link Native950Leprechaun} admits them.</p>
 */
public final class Native950LeprechaunSpawns {
    private Native950LeprechaunSpawns() { }

    static final String TABLE = "/native950/farming-leprechaun-spawns-950.tsv";
    static final String PINS = "/native950/farming-leprechaun-spawns-950.properties";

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
            try (InputStream in = Native950LeprechaunSpawns.class.getResourceAsStream(PINS)) {
                if (in == null) throw new IllegalStateException("Missing farming leprechaun spawn pins");
                loaded.load(in);
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            if (!"950".equals(loaded.getProperty("revision")))
                throw new IllegalStateException("Farming leprechaun spawn pins are not revision 950");
            pins = loaded;
        }
        return pins;
    }

    static boolean pinned(int id) {
        String expected = pins().getProperty("npc." + id);
        if (expected == null || Cache.STORE == null) return false;
        byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
        return raw != null && expected.equals(Native950NativeCombatRows.hash(raw));
    }

    public static synchronized List<Spawn> spawns() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && spawns != null) return spawns;
        List<Spawn> list = new ArrayList<Spawn>();
        Set<String> tiles = new LinkedHashSet<String>();
        Map<Integer, Boolean> checked = new TreeMap<Integer, Boolean>();
        try (InputStream in = Native950LeprechaunSpawns.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing farming leprechaun spawn table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t", -1);
                if (c.length != 7) throw new IllegalStateException("Malformed leprechaun spawn row: " + line);
                int id = Integer.parseInt(c[0]), x = Integer.parseInt(c[1]), y = Integer.parseInt(c[2]),
                        plane = Integer.parseInt(c[3]), wander = Integer.parseInt(c[4]);
                if (plane < 0 || plane > 3 || wander < 0 || wander > 8 || x < 1 || y < 1 || x > 16383 || y > 16383)
                    throw new IllegalStateException("Invalid leprechaun spawn row: " + line);
                Boolean ok = checked.get(id);
                if (ok == null) {
                    NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
                    ok = (pinned(id) || Lenient952.lenient()) && definition != null && c[5].equals(definition.name);
                    checked.put(id, ok);
                }
                if (!ok) {
                    if (Lenient952.dropRow("leprechaun", line, null)) continue;
                    throw new IllegalStateException("Unpinned or renamed leprechaun spawn: " + line);
                }
                if (!tiles.add(id + ":" + x + ":" + y + ":" + plane))
                    throw new IllegalStateException("Duplicate leprechaun spawn row: " + line);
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

    public static void verifyCacheBindings() { spawns(); }

    public static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        List<Spawn> rows;
        try { spawns(); rows = byRegion == null ? null : byRegion.get(((x >> 6) << 8) + (y >> 6)); }
        catch (RuntimeException drifted) { return false; }
        if (rows != null) for (Spawn row : rows)
            if (row.npcId == npcId && row.x == x && row.y == y && row.plane == plane) return true;
        return false;
    }

    public static int populateRegion(int regionId) {
        if (regionId < 0 || regionId > 65535 || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        List<Spawn> rows;
        try { spawns(); rows = byRegion.get(regionId); }
        catch (RuntimeException drifted) {
            System.out.println("[Valthyron952] Farming leprechaun spawn table refused: " + drifted.getMessage());
            return 0;
        }
        if (rows == null) return 0;
        int placed = 0;
        for (Spawn row : rows) if (place(row)) placed++;
        if (placed > 0) System.out.println("[Valthyron952] region " + regionId + ": " + placed + " tool leprechaun(s) placed");
        return placed;
    }

    public static int spawnPopulation() {
        int placed = 0;
        for (Spawn row : spawns()) if (place(row)) placed++;
        return placed;
    }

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
            if (!Native950AuthoredSources.placeAuthored(npc, null, row.wander, "leprechaunSpawns")) return false;
            population.add(npc);
            return true;
        } catch (RuntimeException unavailable) {
            System.out.println("[Valthyron952] Leprechaun spawn refused " + row.npcId + " at " + row.x + "," + row.y + ","
                    + row.plane + ": " + unavailable.getMessage());
            return false;
        }
    }

    private static void forget() {
        for (Iterator<NPC> each = population.iterator(); each.hasNext(); )
            if (each.next().hasFinished()) each.remove();
    }
}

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
import java.util.TreeSet;

/**
 * The modern-area authored NPC population: Menaphos, Anachronia, the City of Um (around the rows
 * Necromancy already placed) and the six Archaeology dig sites plus the Archaeology Campus.
 *
 * <p>Most of this content is 950-only, and the shared 910-era {@link Native950IdValidity} table
 * cannot vouch for it: the table answers one question, "does this id still mean what the 910 data
 * meant?", and for content the 910 data never knew there is nothing to compare against. Measured
 * over the 362 identities this table places ({@code tools/npcplace/ModernAreaValidityProbe.java}):
 * 248 {@code SAME}, 99 {@code UNVERIFIABLE}, 11 {@code REPURPOSED} and 4 {@code RENAMED}. The
 * repurposed ones are exactly why this channel exists rather than the data-spawn gate - 5151 and
 * 5152 were Sheep in the 910 data and are Ben and Bill, two Anachronia zygomites, in 950, and 22345
 * was a Rogue Outfit and is now the collector Artiefax. It is the 950 meaning that is wanted, so it
 * goes through {@link Native950World}'s authored-population channel, exactly as
 * {@link Native950Necromancy} does, and carries stronger evidence instead:</p>
 *
 * <ul>
 *   <li>every row is created with {@link NPC#createNative950Diagnostic}, which decodes the exact
 *       installed 950 file and refuses a missing, transformed, nameless, model-less or badly sized
 *       definition;</li>
 *   <li>every id is SHA-256 pinned in {@code resources/native950/modern-area-npcs-950.properties}
 *       and the row's {@code cacheName} is re-checked against the live definition, so a changed
 *       cache refuses the row instead of spawning a different creature;</li>
 *   <li>the table is checked in, enumerable and bounded by {@code MAX_AUTHORED_NPCS}.</li>
 * </ul>
 *
 * <p><b>Coordinates.</b> Every tile comes verbatim from a RuneScape Wiki {@code {{NPC map}}},
 * {@code {{LocLine}}}, {@code {{Map}}} or {@code {{Maplink}}} pin harvested and validated against
 * the real 950 collision map in phase 1 ({@code temp/skills4/npcpass/}). Anachronia's pins carry
 * the frame transform {@code real = wiki + (1536,-1920)}, applied once during the harvest.</p>
 *
 * <p><b>Varbit shells.</b> Twenty Anachronia ids the wiki pins are varbit transform bases that do
 * not show the pinned character until the base camp is built - nineteen render as nothing at all
 * and 26400 renders as a Leafy bush. They cannot be placed on this channel at any varbit value: a
 * transform base is refused by {@code createNative950Diagnostic} outright, and nothing else can
 * satisfy {@code isNative950DiagnosticDefinition}. The table therefore names the transform child
 * the shell's own wiki entry identifies, which is a concrete definition that renders whatever the
 * varbit says. See {@code PHASE2-RESULT.md} section 4.</p>
 */
public final class Native950ModernAreas {

    /** The table and its pin file; both are owned by this pass and by nothing else. */
    private static final String TABLE = "/native950/modern-area-npcs-950.tsv";
    private static final String PINS = "/native950/modern-area-npcs-950.properties";

    private static Object store;
    private static List<Spawn> spawns;
    private static Map<Integer, List<Spawn>> byRegion;
    private static Properties pins;
    private static final Map<String, Boolean> verified = new HashMap<String, Boolean>();
    private static final List<NPC> population = new ArrayList<NPC>();

    private Native950ModernAreas() { }

    /** One authored spawn row: an NPC identity, the tile it stands on, and the area it belongs to. */
    public static final class Spawn {
        public final int npcId, x, y, plane, wander;
        public final String name, area;
        Spawn(int npcId, int x, int y, int plane, int wander, String name, String area) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane;
            this.wander = wander; this.name = name; this.area = area;
        }
        /** The 64x64 map region this row stands in. */
        public int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    // ------------------------------------------------------------------ pins

    /**
     * True when NPC {@code id}'s raw index-18 file still hashes to the value the pin file records.
     * A row whose identity has drifted is refused rather than spawned as whatever the id means now.
     */
    public static synchronized boolean npc(int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 0 || id > 65534) return false;
        if (pins == null) {
            pins = new Properties();
            try (InputStream in = Native950ModernAreas.class.getResourceAsStream(PINS)) {
                if (in == null) throw new IllegalStateException("Missing 950 modern-area NPC bindings");
                pins.load(in);
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            if (!"950".equals(pins.getProperty("revision")))
                throw new IllegalStateException("Modern-area NPC bindings are not revision 950");
        }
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

    /**
     * Every pinned identity must still hash to its recorded value and the table must still load.
     * Called from {@link com.rs.tools.modern.Native950CachePreflight} beside the other skills'
     * binding checks, so a cache swap is reported at startup rather than as a wrong NPC in a city.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        List<Spawn> rows = spawns();
        for (Spawn row : rows)
            if (!npc(row.npcId))
                throw new IllegalStateException("Changed 950 modern-area NPC definition: " + row.npcId);
        Set<Integer> ids = new TreeSet<Integer>();
        for (Spawn row : rows) ids.add(Integer.valueOf(row.npcId));
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            if (!key.startsWith("npc."))
                throw new IllegalStateException("Unexpected modern-area binding key: " + key);
            if (!ids.contains(Integer.valueOf(key.substring(4))))
                throw new IllegalStateException("Modern-area pin names an id no row places: " + key);
        }
        if (ids.size() != pins.stringPropertyNames().size() - 1)
            throw new IllegalStateException("Modern-area pin file does not cover every placed id");
    }

    // ------------------------------------------------------------------ table

    /** The placement rows, validated against the live 950 cache. Empty when no read-only cache is installed. */
    public static synchronized List<Spawn> spawns() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && spawns != null) return spawns;
        List<Spawn> list = new ArrayList<Spawn>();
        Set<String> tiles = new LinkedHashSet<String>();
        try (InputStream in = Native950ModernAreas.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing 950 modern-area NPC table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                if (cell.length != 7) throw new IllegalStateException("Malformed modern-area row: " + line);
                int npcId = Integer.parseInt(cell[0]), x = Integer.parseInt(cell[1]),
                        y = Integer.parseInt(cell[2]), plane = Integer.parseInt(cell[3]),
                        wander = Integer.parseInt(cell[4]);
                String name = cell[5], area = cell[6];
                if (plane < 0 || plane > 3 || wander < 0 || wander > 8
                        || x < 1 || y < 1 || x > 16383 || y > 16383)
                    throw new IllegalStateException("Invalid modern-area row: " + line);
                if (!AREAS.contains(area)) throw new IllegalStateException("Unknown modern area: " + line);
                if (!npc(npcId) && !Lenient952.lenient()) throw new IllegalStateException("Unpinned modern-area NPC: " + line);
                NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(npcId);
                if (definition == null || !name.equals(definition.name)) {
                    if (Lenient952.dropRow("Modern-area", line, definition == null ? null : definition.name)) continue;
                    throw new IllegalStateException("Modern-area spawn name drifted: " + line);
                }
                // The dedupe this pass exists to perform is also an invariant of the shipped table:
                // a second row on one (id,tile) would put two identical NPCs on one square.
                if (!tiles.add(npcId + ":" + x + ":" + y + ":" + plane))
                    throw new IllegalStateException("Duplicate modern-area row: " + line);
                list.add(new Spawn(npcId, x, y, plane, wander, name, area));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        if (list.size() > Native950World.MAX_AUTHORED_NPCS)
            throw new IllegalStateException("The modern-area table exceeds MAX_AUTHORED_NPCS: " + list.size());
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

    /** The four areas the table covers; anything else in the area column is a table error. */
    private static final Set<String> AREAS = Collections.unmodifiableSet(
            new LinkedHashSet<String>(java.util.Arrays.asList("um", "anachronia", "menaphos", "digsites")));

    /** Every map region the table places a row in, ascending. */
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

    /** How many rows the table holds for one area. */
    public static int count(String area) {
        int total = 0;
        for (Spawn row : spawns()) if (row.area.equals(area)) total++;
        return total;
    }

    /**
     * True when this exact (id, tile) is a row of the table. The roster audit asks it of every
     * authored NPC it finds, so an NPC that merely claims to be authored content cannot pass.
     */
    public static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        for (Spawn row : rows(((x >> 6) << 8) + (y >> 6)))
            if (row.npcId == npcId && row.x == x && row.y == y && row.plane == plane) return true;
        return false;
    }

    // ------------------------------------------------------------------ placement

    /**
     * The live hook: {@code Native950World.drainSpawnRegions} calls this once per region whose map
     * has just finished loading, beside the Archaeology, Invention, Divination, Agility and
     * Necromancy placements, so a city fills in when a character actually reaches it and fills in
     * again after the roster is torn down and the regions are re-announced. World thread only.
     */
    public static int populateRegion(int regionId) {
        if (regionId < 0 || regionId > 65535 || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        List<Spawn> rows = rows(regionId);
        if (rows.isEmpty()) return 0;
        int placed = 0;
        for (Spawn row : rows) if (place(row)) placed++;
        if (placed > 0)
            System.out.println("[Valthyron952] region " + regionId + ": " + placed
                    + " authored modern-area NPCs placed");
        return placed;
    }

    /**
     * Places the whole table at once regardless of which regions are loaded. The live server uses
     * {@link #populateRegion(int)}; this form exists for the acceptance harness, which has no
     * loaded regions to drive it. World thread only.
     */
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

    /**
     * Places one row through the authored-population channel. Already-present rows are skipped, so
     * a second call over the same region is a no-op. A refusal is logged and costs that row only:
     * one unusable definition must not stop a city from populating.
     */
    private static boolean place(Spawn row) {
        forget();
        if (find(row) != null) return false;
        try {
            NPC npc = NPC.createNative950Diagnostic(row.npcId, new WorldTile(row.x, row.y, row.plane));
            // A null profile makes addAuthoredNpc use the world's own combat.register(npc), i.e.
            // the shared catalogue with its identity gate intact. See combatProfile below for why
            // no branch-owned profile is needed here.
            Native950World.getInstance().addAuthoredNpc(npc, null, row.wander);
            population.add(npc);
            return true;
        } catch (RuntimeException unavailable) {
            System.out.println("[Valthyron952] modern-area spawn refused " + row.npcId + " at "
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

    // ------------------------------------------------------------------ combat

    /**
     * A melee profile for an authored creature, or null when the creature is not a melee attacker
     * this engine can express. This is the shared catalogue's own answer with its own
     * {@link Native950IdValidity} identity gate intact - nothing is waived here.
     *
     * <p>That is worth stating because the reverse would have been easy to justify and is not
     * needed. The authored channel exists for ids the 910-era validity table calls
     * {@code UNVERIFIABLE}, and {@link Native950Necromancy} does supply its own profiles for
     * exactly that reason. But of the 363 identities this table places, the table's verdicts
     * measure 249 {@code SAME}, 99 {@code UNVERIFIABLE}, 11 {@code REPURPOSED} and 4
     * {@code RENAMED} (tools/npcplace/ModernAreaValidityProbe.java), and <b>every one of the ten
     * that carries an {@code Attack} option is {@code SAME}</b>: the five melee dinosaurs
     * 26559-26562 and 26565, the three ranged/magic ones 26563/26566/26567, and the Menaphos
     * Jackal 1994 and Vulture 3675. So the identity gate costs this pass nothing, and leaving it
     * in place keeps a creature that a future cache repurposes from being armed on the strength of
     * a placement table. The five melee dinosaurs became fightable purely by gaining a row in
     * {@code data/npcs/combatDefs.json}; the three ranged/magic ones deliberately did not.</p>
     */
    static Native950NpcCombatProfile combatProfile(int npcId) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return null;
        return Native950NpcCombatCatalog.inspectRunningCache(npcId).profile;
    }

    /** Why this creature has no combat profile, for the acceptance report and the probes. */
    static String combatRefusal(int npcId) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return "no read-only cache";
        return Native950NpcCombatCatalog.inspectRunningCache(npcId).reason;
    }
}

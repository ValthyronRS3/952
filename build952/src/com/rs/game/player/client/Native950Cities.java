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
 * The bulk wiki-overlay NPC population: one generic loader for every remaining town/city rebuilt
 * from the RuneScape Wiki for the installed 950 cache. Adding an area is a name in {@link #AREAS}
 * plus its {@code resources/native950/<area>-npcs-950.tsv} + {@code .properties} pair.
 *
 * <p>Each area is a <b>full takeover</b>: in the regions its rows cover, the wiki rows are the only
 * NPCs and every leftover 910 {@code spawns.json} row there is refused as {@code wikiOverlay}.
 * Coordinates come from RS wiki {@code {{LocLine}}}/{@code {{NPC map}}} pins, name-resolved to the
 * cache. The overlay is off unless {@code -Dvalthyron952.cities=true}, like the other overlays.</p>
 */
public final class Native950Cities {

    /** System property that turns the bulk city overlays on. Off by default, as the smokes need a bare world. */
    public static final String OVERLAY_PROPERTY = "valthyron952.cities";

    /** Every area this loader owns. One table + pin file each, under resources/native950/. */
    private static final String[] AREAS = {
            "draynor", "portsarim", "catherby", "seers", "camelot", "burthorpe", "canifis",
            "brimhaven", "musapoint", "shilo", "nardah", "pollnivneach", "barbarian", "rimmington",
            "witchaven", "lletya", "mosleharmless", "taibwowannai", "etceteria", "neitiznot",
            "jatizso", "lunarisle", "apeatoll", "gutanoth", "prifddinas",
            // NPCSPAWNS menaphos-sophanem: Sophanem surface (was doubled: world-6-5 pins + 910 rows).
            "sophanem",
            // NPCSPAWNS2 keldagrim-barbarian: Keldagrim (had no owner: 12 stacked Traders + 1 world-5-19 pin).
            "keldagrim",
            // World-frame dungeons (mapID 28 at high/offset Y): same loader, real tiles.
            "taverleydungeon", "gwd1", "gwd2", "edgevilledungeon", "lumbridgeswampcaves",
            "mosleharmlesscaves", "kalphitehive", "senntisten", "brimhavendungeon",
    };

    /**
     * The countryside between the named places: the roads, the jungles, the desert, Morytania,
     * the wilderness, the Arc islands and the caves, harvested from the wiki's NPC map pins in
     * round 2 and named after the 512x512-tile block each row stands in.
     *
     * <p>These are <b>supplements, not takeovers</b>. A city table owns its regions outright
     * because it rebuilds every street of them; a countryside block holds the pins the wiki
     * happens to publish for open ground the legacy {@code spawns.json} also populates, so
     * {@link #suppresses} deliberately ignores them - three wiki pins must never delete forty
     * legacy rows standing in the same region.</p>
     *
     * <p>The blocks the wiki draws in its own Anachronia frame - world-7-7, world-7-8 and
     * world-8-8 - are NOT here: verification proved their tiles were the wiki's coordinates for
     * Anachronia and the Herblore Habitat rather than this cache's, which
     * {@code Native950ModernAreas} already covers. See {@code WorldTableGenerator}'s
     * {@code WIKI_FRAME_ANACHRONIA}.</p>
     */
    private static final String[] SUPPLEMENT_AREAS = {
            "world-1-0", "world-2-10", "world-2-3", "world-2-9", "world-3-10", "world-3-2",
            "world-3-3", "world-3-6", "world-3-8", "world-3-9", "world-4-18", "world-4-20",
            "world-4-5", "world-4-6", "world-4-7", "world-4-8", "world-4-9", "world-5-10",
            "world-5-18", "world-5-19", "world-5-20", "world-5-5", "world-5-6", "world-5-7",
            "world-5-8", "world-5-9", "world-6-14", "world-6-18", "world-6-19", "world-6-5",
            "world-6-6", "world-6-7", "world-7-17", "world-7-19", "world-7-3", "world-7-4",
            "world-7-5", "world-7-6", "world-7-9", "world-scattered",
    };

    /** Every area this loader reads, takeover tables first. */
    private static final String[] ALL_AREAS = all();

    private static String[] all() {
        String[] merged = new String[AREAS.length + SUPPLEMENT_AREAS.length];
        System.arraycopy(AREAS, 0, merged, 0, AREAS.length);
        System.arraycopy(SUPPLEMENT_AREAS, 0, merged, AREAS.length, SUPPLEMENT_AREAS.length);
        return merged;
    }

    private static boolean takeover(String area) {
        for (String name : AREAS) if (name.equals(area)) return true;
        return false;
    }

    private static final String table(String area) { return "/native950/" + area + "-npcs-950.tsv"; }
    private static final String pinsPath(String area) { return "/native950/" + area + "-npcs-950.properties"; }

    public static boolean enabled() { return Boolean.getBoolean(OVERLAY_PROPERTY); }

    private static Object store;
    private static List<Spawn> spawns;
    private static Map<Integer, List<Spawn>> byRegion;
    /** Regions owned outright by a takeover area; {@link #suppresses} answers from this set only. */
    private static Set<Integer> takeoverRegions;
    private static Properties pins;
    private static final Map<String, Boolean> verified = new HashMap<String, Boolean>();
    private static final List<NPC> population = new ArrayList<NPC>();

    private Native950Cities() { }

    /** One overlay row: a 950 NPC identity and the tile the wiki draws it on. */
    public static final class Spawn {
        public final int npcId, x, y, plane, wander;
        public final String name, area;
        Spawn(int npcId, int x, int y, int plane, int wander, String name, String area) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane;
            this.wander = wander; this.name = name; this.area = area;
        }
        public int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    // ------------------------------------------------------------------ pins

    /** True when NPC {@code id}'s raw index-18 file still hashes to the pinned value. */
    public static synchronized boolean npc(int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 0 || id > 65534) return false;
        // r2/npcworld: the pins are read once, and a cache swap resets the derived state - the
        // shape every other overlay table already uses. Before this, loadPins() never recorded the
        // store it had just read for, so the guard below stayed true and EVERY npc() call re-read
        // all 34 area .properties files and cleared the digest cache it was about to consult.
        // spawns() calls npc() once per row, so the table's first load was quadratic in its own
        // size: measured 32,716 ms for the 2,739 rows against 9 - 71 ms for each of the ten
        // curated tables, and 300 ms once this line is in (tools/npcplace/WarmCostProbe.java).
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
        Properties merged = new Properties();
        for (String area : ALL_AREAS) {
            Properties areaPins = new Properties();
            try (InputStream in = Native950Cities.class.getResourceAsStream(pinsPath(area))) {
                if (in == null) throw new IllegalStateException("Missing 950 " + area + " NPC bindings");
                areaPins.load(in);
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            if (!"950".equals(areaPins.getProperty("revision")))
                throw new IllegalStateException(area + " NPC bindings are not revision 950");
            for (String key : areaPins.stringPropertyNames()) {
                if ("revision".equals(key) || "suppressedIds".equals(key)) continue;
                String previous = merged.getProperty(key);
                if (previous != null && !previous.equals(areaPins.getProperty(key)))
                    throw new IllegalStateException("Conflicting pin for " + key + " between areas");
                merged.setProperty(key, areaPins.getProperty(key));
            }
        }
        pins = merged;
        verified.clear();
        spawns = null;
        byRegion = null;
        takeoverRegions = null;
    }

    /** Every pinned identity must still hash to its recorded value and every table must still load. */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        List<Spawn> rows = spawns();
        for (Spawn row : rows)
            if (!npc(row.npcId))
                throw new IllegalStateException("Changed 950 city NPC definition: " + row.npcId + " (" + row.area + ")");
        Set<Integer> ids = new LinkedHashSet<Integer>();
        for (Spawn row : rows) ids.add(Integer.valueOf(row.npcId));
        for (String key : pins.stringPropertyNames()) {
            if (!key.startsWith("npc.")) throw new IllegalStateException("Unexpected city binding key: " + key);
            if (!ids.contains(Integer.valueOf(key.substring(4))))
                throw new IllegalStateException("City pin names an id no row places: " + key);
        }
    }

    // ------------------------------------------------------------------ table

    /** The combined rows of every area, validated against the live 950 cache. */
    public static synchronized List<Spawn> spawns() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && spawns != null) return spawns;
        if (pins == null) loadPins();
        List<Spawn> list = new ArrayList<Spawn>();
        Set<String> tiles = new LinkedHashSet<String>();
        Set<Integer> owned = new LinkedHashSet<Integer>();
        for (String area : ALL_AREAS) {
            try (InputStream in = Native950Cities.class.getResourceAsStream(table(area))) {
                if (in == null) throw new IllegalStateException("Missing 950 " + area + " NPC table");
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                for (String line; (line = reader.readLine()) != null; ) {
                    line = line.trim();
                    if (line.isEmpty() || line.charAt(0) == '#') continue;
                    String[] cell = line.split("\t");
                    if (cell.length != 7) throw new IllegalStateException("Malformed " + area + " row: " + line);
                    int npcId = Integer.parseInt(cell[0]), x = Integer.parseInt(cell[1]),
                            y = Integer.parseInt(cell[2]), plane = Integer.parseInt(cell[3]),
                            wander = Integer.parseInt(cell[4]);
                    String name = cell[5];
                    if (plane < 0 || plane > 3 || wander < 0 || wander > 8
                            || x < 1 || y < 1 || x > 16383 || y > 16383)
                        throw new IllegalStateException("Invalid " + area + " row: " + line);
                    if (!area.equals(cell[6])) throw new IllegalStateException("Area column mismatch: " + line);
                    if (!npc(npcId) && !Lenient952.lenient()) throw new IllegalStateException("Unpinned city NPC: " + line);
                    NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(npcId);
                    if (definition == null || !name.equals(definition.name)) {
                    if (Lenient952.dropRow("City", line, definition == null ? null : definition.name)) continue;
                    throw new IllegalStateException("City spawn name drifted: " + line);
                }
                    // Global dedupe: a boundary NPC pinned by two adjacent areas is placed once.
                    if (!tiles.add(npcId + ":" + x + ":" + y + ":" + plane)) continue;
                    Spawn row = new Spawn(npcId, x, y, plane, wander, name, area);
                    if (takeover(area)) owned.add(Integer.valueOf(row.regionId()));
                    list.add(row);
                }
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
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
        takeoverRegions = Collections.unmodifiableSet(owned);
        spawns = Collections.unmodifiableList(list);
        return spawns;
    }

    /**
     * The regions this loader <b>owns</b> - the takeover cities and dungeons - and deliberately
     * not every region one of its rows stands in. Use {@link #rowRegions()} for that.
     *
     * <p>This is the set a caller means by "does the city overlay cover this region", and it has
     * to agree with {@link #suppresses}, because the production caller reads the two together: an
     * owner that covers a region and then declines to suppress a row is understood to be
     * <em>exempting</em> that row (the Lumbridge Cook), and its answer overrides every other
     * owner's. The round-2 countryside blocks decline to suppress for a quite different reason -
     * they do not own the ground they stand on - so if they were reported as covering, sixteen
     * countryside rows inside Lumbridge's own region 12850 would veto Lumbridge's takeover and
     * leave all 93 legacy rows standing on top of its 260 authored ones. Measured: with the
     * sibling branch r2/npcworld merged, {@code Native950CityPopulationAcceptance.takeover}
     * failed exactly that way before this method was narrowed.
     */
    public static synchronized Set<Integer> regions() {
        return takeoverRegions();
    }

    /** Every region any row of any area - takeover or countryside - stands in. */
    public static synchronized Set<Integer> rowRegions() {
        spawns();
        return byRegion == null ? Collections.<Integer>emptySet() : byRegion.keySet();
    }

    public static synchronized List<Spawn> rows(int regionId) {
        spawns();
        if (byRegion == null) return Collections.emptyList();
        List<Spawn> rows = byRegion.get(Integer.valueOf(regionId));
        return rows == null ? Collections.<Spawn>emptyList() : rows;
    }

    /** True when this exact (id, tile) is a row of any city table. */
    public static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        for (Spawn row : rows(((x >> 6) << 8) + (y >> 6)))
            if (row.npcId == npcId && row.x == x && row.y == y && row.plane == plane) return true;
        return false;
    }

    /**
     * Full takeover: any region a <b>city or dungeon</b> table covers refuses every 910 data row
     * there. The round-2 countryside blocks in {@link #SUPPLEMENT_AREAS} are excluded on purpose -
     * they add wiki pins to open ground the legacy file also populates, and suppressing a whole
     * region for three pins would empty it instead of filling it.
     */
    public static synchronized boolean suppresses(int regionId, int npcId, String cacheName) {
        if (!enabled()) return false;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        spawns();
        return takeoverRegions != null && takeoverRegions.contains(Integer.valueOf(regionId));
    }

    /** True when a takeover city or dungeon table owns this region outright. */
    public static synchronized Set<Integer> takeoverRegions() {
        spawns();
        return takeoverRegions == null ? Collections.<Integer>emptySet() : takeoverRegions;
    }

    /** The countryside blocks this loader adds without taking their regions over. */
    public static String[] supplementAreas() { return SUPPLEMENT_AREAS.clone(); }

    // ------------------------------------------------------------------ placement

    public static int populateRegion(int regionId) {
        if (!enabled()) return 0;
        if (regionId < 0 || regionId > 65535 || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        List<Spawn> rows = rows(regionId);
        if (rows.isEmpty()) return 0;
        int placed = 0;
        for (Spawn row : rows) if (place(row)) placed++;
        if (placed > 0)
            System.out.println("[Valthyron952] region " + regionId + ": " + placed
                    + " authored city NPCs placed");
        return placed;
    }

    public static int spawnPopulation() {
        int placed = 0;
        for (Spawn row : spawns()) if (place(row)) placed++;
        return placed;
    }

    public static void clearPopulation() {
        for (NPC npc : new ArrayList<NPC>(population)) {
            Native950World.getInstance().removeAuthoredNpc(npc);
            com.rs.game.World.removeNative950Npc(npc);
        }
        population.clear();
    }

    public static List<NPC> placed() {
        forget();
        return Collections.unmodifiableList(new ArrayList<NPC>(population));
    }

    private static boolean place(Spawn row) {
        if (Native950BossHooks.suppressesStanding(row.npcId, row.x, row.y, row.plane)) return false; // BOSSES C0 H24: a landed boss module's SUPPRESS row
        forget();
        if (find(row) != null) return false;
        try {
            NPC npc = NPC.createNative950Diagnostic(row.npcId, new WorldTile(row.x, row.y, row.plane));
            Native950World.getInstance().addAuthoredNpc(npc, null, row.wander);
            population.add(npc);
            Native950BossHooks.placed(npc); // BOSSES C0 H24: an ADOPT row's owner takes it over (total: never a spawn failure)
            return true;
        } catch (RuntimeException unavailable) {
            System.out.println("[Valthyron952] city spawn refused " + row.npcId + " (" + row.area + ") at "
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

    private static void forget() {
        for (Iterator<NPC> each = population.iterator(); each.hasNext(); )
            if (each.next().hasFinished()) each.remove();
    }
}

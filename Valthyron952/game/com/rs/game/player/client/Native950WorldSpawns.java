package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.external.api.json.JsonParser;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.utils.DataPaths;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

/**
 * Static world item spawns (roadmap #14), from the RS3 wiki's {@code {{ItemSpawnLine}}} blocks.
 *
 * <p>{@code data/items/worldSpawns.json} (harvested and 950-name-resolved under
 * {@code temp/skills4/npcpass/probes/items/}) is read once, validated row by row (a bad row is
 * excluded and counted, never thrown at boot), and bucketed by region. When the native world drains
 * a freshly announced region ({@code Native950World.drainSpawnRegions}, world thread) every row of
 * that region becomes one public native floor item through the existing Region/FloorItem storage:
 * {@link World#permanentlyAddGroundItem} plus the two stamps the native projection needs
 * ({@link FloorItem#markNative950()} so {@code Native950GroundItemsView} publishes it and
 * {@code Native950GroundPickup} admits it; public transfer because a world spawn has no owner).
 * No packet is sent from here - each session's ground view republishes Region storage once per
 * tick, exactly as it does for drops and loot.</p>
 *
 * <p>Respawn: the wiki ("Item spawns") only says an item "appears at regular intervals" at a rate
 * that "is dependent on the item"; this engine's one respawning kind ({@code World.addGroundItemForever},
 * type 2) re-adds a taken item after {@code WorldTasksManager.schedule(..., 100)} ticks. That
 * timer, {@link #RESPAWN_TICKS} = 100 ticks = 60 s, is the default; the handful of spawns whose own
 * wiki page publishes a rate use it instead ({@link #respawnTicks(Row)},
 * {@code resources/native950/world-spawn-respawns-950.tsv}). {@link #worldTick()}
 * polls the Region pile by identity, starts the countdown on the first tick the item is gone (a
 * native Take, a legacy removal - the cause does not matter) and places a fresh item through the
 * same path when it elapses. The pile is never mutated by the poll itself.</p>
 *
 * <p>Idempotency: a region is seeded once per JVM. {@code World.regions} is never cleared and
 * {@code Region.unloadMap} keeps {@code groundItems}, while {@code Native950World.clearNativeNpcs}
 * re-arms every region's announcement for the next login, so re-announcement must be a no-op or the
 * pile would double. Thread confinement: the first caller of {@link #populateRegion} or
 * {@link #worldTick()} binds the owning thread (the native world thread in production); any other
 * thread is refused, like {@code Native950GroundItemsView}.</p>
 */
public final class Native950WorldSpawns {

    private static final String FILE = "items/worldSpawns.json";
    private static final String PINS = "/native950/world-spawns-950.properties";
    private static final String FRAME_PINS = "/native950/world-spawn-frames-950.properties";
    private static final String RESPAWNS = "/native950/world-spawn-respawns-950.tsv";
    /** Ticks a taken spawn stays gone before it is placed again: the engine's forever-item re-add delay (60 s). */
    public static final int RESPAWN_TICKS = 100;
    /** Largest tile coordinate the 950 wire carries (14 bits). */
    public static final int MAX_COORDINATE = 16383;

    /**
     * The RS3 wiki draws Havenhythe on its own 512x512 canvas whose coordinates are not this game's:
     * the whole canvas x 4096..4607 / y 3072..3583 holds exactly one map square in this cache, and the
     * 296 {@code Object ID} scenery pins the wiki draws inside it hit the decoded landscape 0.0% of the
     * time as written and <b>93.9%</b> shifted by {@link #FRAME_DX},{@link #FRAME_DY} - above the
     * ordinary surface map's own 73.0% and far above the 0-2% a wrong frame scores. Independently, 106
     * of the 107 NPC pins on that canvas name an id the already-shipped {@code havenhythe-npcs-950.tsv}
     * places, and all 106 differ by exactly the same constant. Both measurements are
     * {@code tools/spawns3/HavenhytheFrameProbe.java}; the offset is map-square aligned
     * (-11 x 64, -28 x 64), like the Anachronia frame {@code Native950ModernAreas} already carries.
     * The correction is verified against the installed cache at boot by {@link #verifyCacheBindings()}.
     */
    static final int FRAME_X0 = 4096, FRAME_X1 = 4607, FRAME_Y0 = 3072, FRAME_Y1 = 3583;
    static final int FRAME_DX = -704, FRAME_DY = -1792;
    /** Name of the wiki map surface {@link #FRAME_X0}..{@link #FRAME_Y1} belongs to, for the pin keys and the log. */
    static final String FRAME_NAME = "havenhythe";

    private static final Object LOCK = new Object();
    private static Loaded loaded;
    private static Map<Integer, List<Row>> byRegion;
    private static boolean verified;
    /** Ids the pin file does not cover, or whose definition has no name; their rows are excluded at seed time. */
    private static final Set<Integer> unusableIds = new HashSet<Integer>();

    // ---- world-thread state (guarded by the owner thread, see confine()) ----
    private static Thread owner;
    private static final Set<Integer> seeded = new LinkedHashSet<Integer>();
    private static final Map<Row, Live> live = new LinkedHashMap<Row, Live>();
    private static final Map<String, Integer> seedExclusions = new TreeMap<String, Integer>();
    private static long tick;
    private static int respawns;

    private Native950WorldSpawns() { }

    /** One spawn row of the file; Gson fills the public fields directly. */
    public static final class Row {
        public int itemId, x, y, plane;
        public Row() { }
        public Row(int itemId, int x, int y, int plane) { this.itemId = itemId; this.x = x; this.y = y; this.plane = plane; }
        public int regionId() { return ((x >> 6) << 8) + (y >> 6); }
        public WorldTile tile() { return new WorldTile(x, y, plane); }
        @Override public String toString() { return "item " + itemId + " @ " + x + "," + y + "," + plane; }
    }

    /** The validated table: kept rows in file order plus every exclusion with its reason. */
    public static final class Loaded {
        public final List<Row> rows;
        /** reason -> count. */
        public final Map<String, Integer> excluded;
        /** "reason: row" lines, in file order, for the log and the report. */
        public final List<String> excludedRows;
        /** How many rows the declared wiki-frame correction moved (see {@link #FRAME_X0}). */
        public final int framed;
        Loaded(List<Row> rows, Map<String, Integer> excluded, List<String> excludedRows, int framed) {
            this.rows = Collections.unmodifiableList(rows);
            this.excluded = Collections.unmodifiableMap(excluded);
            this.excludedRows = Collections.unmodifiableList(excludedRows);
            this.framed = framed;
        }
        public int excludedCount() { return excludedRows.size(); }
    }

    /** One seeded row's current floor item, or the tick it is due back. World thread only. */
    private static final class Live {
        final Row row;
        FloorItem item;
        long respawnAt = -1;
        Live(Row row) { this.row = row; }
    }

    // ------------------------------------------------------------------ loading and validation

    /** True for a harvested tile drawn on the wiki's Havenhythe canvas rather than in this game's frame. */
    static boolean inWikiFrame(int x, int y) {
        return x >= FRAME_X0 && x <= FRAME_X1 && y >= FRAME_Y0 && y <= FRAME_Y1;
    }

    /**
     * Structural validation, cacheless: the declared wiki-frame correction, then item id inside the
     * native wire range, plane 0-3, tile inside the 14-bit coordinate range, and no duplicate
     * (item, tile) row. Order is preserved, and a row outside the frame is kept as the same object.
     */
    static Loaded validate(List<Row> raw) {
        List<Row> kept = new ArrayList<Row>();
        Map<String, Integer> excluded = new TreeMap<String, Integer>();
        List<String> excludedRows = new ArrayList<String>();
        Set<String> seen = new HashSet<String>();
        int framed = 0;
        if (raw != null) for (Row row : raw) {
            if (row != null && inWikiFrame(row.x, row.y)) { row = new Row(row.itemId, row.x + FRAME_DX, row.y + FRAME_DY, row.plane); framed++; }
            String reason = null;
            if (row == null) reason = "missing row";
            else if (row.itemId < 0 || row.itemId > Native950ItemCatalog.MAX_ITEM_ID) reason = "item id outside the wire range";
            else if (row.plane < 0 || row.plane > 3) reason = "plane outside 0-3";
            else if (row.x < 0 || row.x > MAX_COORDINATE || row.y < 0 || row.y > MAX_COORDINATE) reason = "tile outside the map";
            else if (!seen.add(row.itemId + "@" + row.x + "," + row.y + "," + row.plane)) reason = "duplicate row";
            if (reason == null) { kept.add(row); continue; }
            Integer count = excluded.get(reason);
            excluded.put(reason, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
            excludedRows.add(reason + ": " + row);
        }
        return new Loaded(kept, excluded, excludedRows, framed);
    }

    /** Groups rows by region id, keeping file order inside each bucket. */
    static Map<Integer, List<Row>> bucket(List<Row> rows) {
        Map<Integer, List<Row>> regions = new TreeMap<Integer, List<Row>>();
        for (Row row : rows) {
            Integer key = Integer.valueOf(row.regionId());
            List<Row> list = regions.get(key);
            if (list == null) regions.put(key, list = new ArrayList<Row>());
            list.add(row);
        }
        return regions;
    }

    /** The validated table (loaded once). Never null; a missing or unreadable file is an empty table. */
    public static Loaded loaded() {
        synchronized (LOCK) {
            if (loaded != null) return loaded;
            Row[] raw = null;
            try {
                JsonParser parser = new JsonParser(DataPaths.resolve(FILE), Row[].class);
                raw = parser.getFileLoaded();
            } catch (RuntimeException failure) {
                System.out.println("[Valthyron952] world item spawns: " + FILE + " unreadable (" + failure + "); no spawns");
            }
            Loaded result = validate(raw == null ? Collections.<Row>emptyList() : Arrays.asList(raw));
            if (result.framed > 0)
                System.out.println("[Valthyron952] world item spawns: " + result.framed + " row(s) moved from the wiki's "
                        + FRAME_NAME + " frame by (" + FRAME_DX + "," + FRAME_DY + ")");
            if (result.excludedCount() > 0) {
                System.out.println("[Valthyron952] world item spawns: " + result.excludedCount() + " row(s) excluded " + result.excluded);
                for (String line : result.excludedRows) System.out.println("[Valthyron952] world item spawn excluded: " + line);
            }
            byRegion = bucket(result.rows);
            loaded = result;
            return result;
        }
    }

    /** Every kept row, in file order. Never null. */
    public static List<Row> spawns() { return loaded().rows; }

    // ------------------------------------------------------------------ per-spawn respawn rates

    /** "item@x,y,plane" -> ticks, for the few spawns the wiki publishes a rate for. */
    private static Map<String, Integer> respawnRates;

    private static String key(int itemId, int x, int y, int plane) { return itemId + "@" + x + "," + y + "," + plane; }

    /**
     * The wiki's per-spawn respawn rates, read once from
     * {@code resources/native950/world-spawn-respawns-950.tsv} (item, tile, seconds, ticks, page, quote).
     * {@code Item spawns} says only that "the rate at which an item reappears is dependent on the item"
     * and {@code ItemSpawnLine} has no respawn parameter, so every row here is a sentence quoted from
     * the item's own page and cites a spawn line this table holds. A row that does not name a spawn
     * this table places, or whose tick count is not the seconds rounded to whole 600 ms ticks, is
     * refused and counted - never applied, never thrown.
     */
    static Map<String, Integer> respawnRates() {
        synchronized (LOCK) {
            if (respawnRates != null) return respawnRates;
            Map<String, Integer> rates = new LinkedHashMap<String, Integer>();
            Set<String> tiles = new HashSet<String>();
            for (Row row : loaded().rows) tiles.add(key(row.itemId, row.x, row.y, row.plane));
            int refused = 0;
            try (InputStream in = Native950WorldSpawns.class.getResourceAsStream(RESPAWNS)) {
                if (in != null) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
                    for (String line; (line = reader.readLine()) != null; ) {
                        line = line.trim();
                        if (line.isEmpty() || line.charAt(0) == '#') continue;
                        String[] cells = line.split("\t");
                        String reason = null;
                        int itemId = 0, x = 0, y = 0, plane = 0, ticks = 0;
                        double seconds = 0;
                        if (cells.length < 6) reason = "fewer than six columns";
                        else try {
                            itemId = Integer.parseInt(cells[0].trim()); x = Integer.parseInt(cells[1].trim());
                            y = Integer.parseInt(cells[2].trim()); plane = Integer.parseInt(cells[3].trim());
                            seconds = Double.parseDouble(cells[4].trim()); ticks = Integer.parseInt(cells[5].trim());
                        } catch (NumberFormatException bad) { reason = "unparseable row"; }
                        if (reason == null && !tiles.contains(key(itemId, x, y, plane))) reason = "no spawn row at that tile";
                        if (reason == null && (ticks < 1 || ticks > 6000)) reason = "tick count outside 1-6000";
                        if (reason == null && ticks != (int) Math.round(seconds / 0.6)) reason = "ticks are not the wiki seconds at 600 ms";
                        if (reason == null && rates.containsKey(key(itemId, x, y, plane))) reason = "duplicate row";
                        if (reason == null) rates.put(key(itemId, x, y, plane), Integer.valueOf(ticks));
                        if (reason != null) {
                            refused++;
                            System.out.println("[Valthyron952] world item spawn respawn rate refused (" + reason + "): " + line);
                        }
                    }
                }
            } catch (Exception failure) {
                System.out.println("[Valthyron952] world item spawn respawn rates unreadable (" + failure + "); the engine timer is used everywhere");
                rates.clear();
            }
            if (!rates.isEmpty() || refused > 0)
                System.out.println("[Valthyron952] world item spawns: " + rates.size() + " wiki respawn rate(s) loaded"
                        + (refused == 0 ? "" : ", " + refused + " refused"));
            respawnRates = Collections.unmodifiableMap(rates);
            return respawnRates;
        }
    }

    /**
     * Ticks this spawn stays gone once taken: the wiki's published rate for this exact spawn where
     * there is one, otherwise {@link #RESPAWN_TICKS}, the engine's forever-item re-add delay.
     */
    public static int respawnTicks(Row row) {
        if (row == null) return RESPAWN_TICKS;
        Integer ticks = respawnRates().get(key(row.itemId, row.x, row.y, row.plane));
        return ticks == null ? RESPAWN_TICKS : ticks.intValue();
    }

    /** The wiki rate for this spawn in ticks, or -1 when the wiki publishes none (tests and reports). */
    public static int publishedRespawnTicks(int itemId, WorldTile tile) {
        Integer ticks = respawnRates().get(key(itemId, tile.getX(), tile.getY(), tile.getPlane()));
        return ticks == null ? -1 : ticks.intValue();
    }

    /** How many regions the table seeds. */
    public static int regionCount() { loaded(); return byRegion.size(); }

    /** The kept rows of one region, in file order; empty for a region the table does not seed. */
    public static List<Row> rowsFor(int regionId) {
        loaded();
        List<Row> rows = byRegion.get(Integer.valueOf(regionId));
        return rows == null ? Collections.<Row>emptyList() : Collections.unmodifiableList(rows);
    }

    // ------------------------------------------------------------------ cache identity

    /**
     * Verifies every item id the table places against {@code resources/native950/world-spawns-950.properties}
     * (SHA-256 of the raw index-19 definition, generated by {@code tools/WorldSpawnsPinProbe.java}). A pin whose
     * hash no longer matches is cache drift and fails closed, like every other feature's pins. An id the file
     * does not pin, or whose definition decodes without a name, is not fatal: its rows are excluded at seed
     * time with a logged reason, because one bad data row must never stop the world from booting.
     */
    public static void verifyCacheBindings() {
        synchronized (LOCK) {
            if (verified) return;
            if (!Cache.isFlatReadOnly()) throw new IllegalStateException("World item spawns require the paired read-only cache");
            Properties pins = new Properties();
            try (InputStream in = Native950WorldSpawns.class.getResourceAsStream(PINS)) {
                if (in == null) throw new IllegalStateException("Missing world item spawn identity pins " + PINS);
                pins.load(in);
                for (String key : pins.stringPropertyNames()) {
                    if (!key.startsWith("item.")) continue;
                    int id = Integer.parseInt(key.substring(5));
                    byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
                    if (raw == null) throw new IllegalStateException("Missing world item spawn identity " + key);
                    if (!pins.getProperty(key).equalsIgnoreCase(sha256(raw))) throw new IllegalStateException("World item spawn cache drift: " + key);
                }
            } catch (IllegalStateException failure) {
                throw failure;
            } catch (Exception failure) {
                throw new IllegalStateException("World item spawn cache verification failed", failure);
            }
            Set<Integer> ids = new LinkedHashSet<Integer>();
            for (Row row : spawns()) ids.add(Integer.valueOf(row.itemId));
            for (Integer id : ids) {
                if (pins.getProperty("item." + id) == null) { unusableIds.add(id); System.out.println("[Valthyron952] world item spawn id " + id + " is not pinned; its rows are excluded"); }
                else if (Native950CacheItems.entry(id.intValue()) == null) { unusableIds.add(id); System.out.println("[Valthyron952] world item spawn id " + id + " has no 950 name; its rows are excluded"); }
            }
            verifyFrame();
            verified = true;
        }
    }

    /**
     * The declared wiki-frame correction, re-derived from the installed cache so a cache change can
     * never leave rows silently standing somewhere else. Fail-closed, three ways: the pin file's box
     * and offset must be the ones this class applies; every corrected row's <b>raw</b> tile must have
     * no map square at all (a square there would make the correction ambiguous) while its corrected
     * tile must have one; and every corrected map square's raw terrain group must still hash to the
     * pin taken when the frame was measured by {@code tools/spawns3/HavenhytheFrameProbe.java}.
     */
    private static void verifyFrame() {
        Properties pins = new Properties();
        try (InputStream in = Native950WorldSpawns.class.getResourceAsStream(FRAME_PINS)) {
            if (in == null) throw new IllegalStateException("Missing world item spawn frame pins " + FRAME_PINS);
            pins.load(in);
        } catch (IllegalStateException failure) {
            throw failure;
        } catch (Exception failure) {
            throw new IllegalStateException("World item spawn frame verification failed", failure);
        }
        String box = FRAME_X0 + "," + FRAME_X1 + "," + FRAME_Y0 + "," + FRAME_Y1;
        if (!box.equals(pins.getProperty("frame." + FRAME_NAME + ".box")))
            throw new IllegalStateException("World item spawn frame box disagrees with " + FRAME_PINS);
        if (!(FRAME_DX + "," + FRAME_DY).equals(pins.getProperty("frame." + FRAME_NAME + ".offset")))
            throw new IllegalStateException("World item spawn frame offset disagrees with " + FRAME_PINS);
        Set<String> squares = new LinkedHashSet<String>();
        int corrected = 0;
        for (Row row : spawns()) {
            int rawX = row.x - FRAME_DX, rawY = row.y - FRAME_DY;
            if (!inWikiFrame(rawX, rawY)) continue;
            corrected++;
            if (mapSquareExists(rawX >> 6, rawY >> 6))
                throw new IllegalStateException("World item spawn frame is ambiguous: this cache holds map square "
                        + (rawX >> 6) + "," + (rawY >> 6) + " at the raw wiki tile " + rawX + "," + rawY);
            if (!mapSquareExists(row.x >> 6, row.y >> 6))
                throw new IllegalStateException("World item spawn frame drift: no map square " + (row.x >> 6) + "," + (row.y >> 6)
                        + " for corrected tile " + row.x + "," + row.y);
            squares.add((row.x >> 6) + "_" + (row.y >> 6));
        }
        if (corrected != Integer.parseInt(pins.getProperty("frame." + FRAME_NAME + ".rows", "-1")))
            throw new IllegalStateException("World item spawn frame row count disagrees with " + FRAME_PINS + " (" + corrected + ")");
        try {
            for (String square : squares) {
                String key = "frame." + FRAME_NAME + ".map." + square;
                String pin = pins.getProperty(key);
                if (pin == null) throw new IllegalStateException("Missing world item spawn frame pin " + key);
                int sx = Integer.parseInt(square.substring(0, square.indexOf('_'))), sy = Integer.parseInt(square.substring(square.indexOf('_') + 1));
                byte[] terrain = Cache.STORE.getIndexes()[5].getFile(com.rs.utils.Utils.getMapArchiveId(sx, sy), 3);
                if (terrain == null) throw new IllegalStateException("Missing world item spawn frame terrain group " + key);
                if (!pin.equalsIgnoreCase(sha256(terrain))) throw new IllegalStateException("World item spawn frame cache drift: " + key);
            }
        } catch (IllegalStateException failure) {
            throw failure;
        } catch (Exception failure) {
            throw new IllegalStateException("World item spawn frame verification failed", failure);
        }
        if (corrected > 0)
            System.out.println("[Valthyron952] world item spawns: wiki " + FRAME_NAME + " frame verified against "
                    + squares.size() + " map square(s) for " + corrected + " row(s)");
    }

    /** True when this cache's reference table holds the map square's terrain or locations group. */
    static boolean mapSquareExists(int squareX, int squareY) {
        int archive = com.rs.utils.Utils.getMapArchiveId(squareX, squareY);
        return archive >= 0 && (Cache.STORE.getIndexes()[5].fileExists(archive, 3) || Cache.STORE.getIndexes()[5].fileExists(archive, 0));
    }

    static String sha256(byte[] data) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte value : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", value & 255));
        return hex.toString();
    }

    // ------------------------------------------------------------------ seeding (world thread)

    /**
     * Places this region's spawns once, on the world thread, from the region drain beside the NPC
     * populations. A region the table does not seed, or one already seeded this JVM, is a no-op,
     * so re-announcement after {@code Native950World.clearNativeNpcs} cannot duplicate a pile.
     *
     * @return the number of floor items added
     */
    public static int populateRegion(int regionId) {
        confine();
        if (regionId < 0 || regionId > 65535) return 0;
        List<Row> rows = rowsFor(regionId);
        if (rows.isEmpty()) return 0;
        if (!seeded.add(Integer.valueOf(regionId))) return 0;
        verifyCacheBindings();
        int added = 0, excluded = 0;
        for (Row row : rows) {
            String reason = seedReason(row);
            if (reason != null) {
                excluded++;
                Integer count = seedExclusions.get(reason);
                seedExclusions.put(reason, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
                System.out.println("[Valthyron952] world item spawn excluded (" + reason + "): " + row);
                continue;
            }
            Live entry = new Live(row);
            entry.item = place(row);
            live.put(row, entry);
            added++;
        }
        System.out.println("[Valthyron952] region " + regionId + ": " + added + " world item spawns placed"
                + (excluded == 0 ? "" : ", " + excluded + " excluded"));
        return added;
    }

    /** Why a validated row still cannot be seeded now that the cache and the region's collision are loaded. */
    private static String seedReason(Row row) {
        if (unusableIds.contains(Integer.valueOf(row.itemId))) return "unpinned or unnamed item";
        // -1 means the region has no decoded collision map (e.g. the Anachronia squares): nothing can walk
        // or route there, so an item would be visible but forever unreachable.
        if (World.getMask(row.plane, row.x, row.y) == -1) return "collision unavailable";
        return null;
    }

    /** The one placement path, used for the first seed and every respawn. */
    private static FloorItem place(Row row) {
        FloorItem item = World.permanentlyAddGroundItem(new Item(row.itemId), row.tile());
        item.markNative950();             // published by Native950GroundItemsView, admitted by Native950GroundPickup
        item.setPublicTransferAllowed(true); // no owner: "free for any player to take" (wiki, Item spawns)
        return item;
    }

    /**
     * Once per world tick, before any session input: every seeded row whose item left its Region
     * pile starts a {@link #RESPAWN_TICKS} countdown, and every elapsed countdown places the item
     * again. Identity, never equality: two equal spawns on one tile are two rows.
     */
    public static void worldTick() {
        confine();
        tick++;
        if (live.isEmpty()) return;
        Set<FloorItem> present = Collections.newSetFromMap(new IdentityHashMap<FloorItem, Boolean>());
        for (Integer regionId : seeded) {
            Region region = World.getRegions().get(regionId);
            List<FloorItem> pile = region == null ? null : region.getGroundItems();
            if (pile != null) present.addAll(pile);
        }
        for (Live entry : live.values()) {
            if (entry.item != null) {
                if (present.contains(entry.item)) continue;
                entry.item = null;
                entry.respawnAt = tick + respawnTicks(entry.row);
            } else if (entry.respawnAt >= 0 && tick >= entry.respawnAt) {
                entry.item = place(entry.row);
                entry.respawnAt = -1;
                respawns++;
            }
        }
    }

    /** Mutators bind the owning thread on first use (the native world thread in production) and refuse any other. */
    private static void confine() {
        Thread current = Thread.currentThread();
        synchronized (LOCK) {
            if (owner == null) owner = current;
            else if (owner != current)
                throw new IllegalStateException("World item spawns are confined to " + owner.getName() + ", not " + current.getName());
        }
    }

    /** Readers never bind: before the first seed any thread may look, afterwards only the owner may. */
    private static void observe() {
        synchronized (LOCK) {
            if (owner != null && owner != Thread.currentThread())
                throw new IllegalStateException("World item spawns are confined to " + owner.getName() + ", not " + Thread.currentThread().getName());
        }
    }

    // ------------------------------------------------------------------ observation (tests, probes, reports)

    /**
     * The floor item currently on the ground for the row at this tile, or null while it is taken (whether or
     * not {@link #worldTick()} has noticed yet) and pending respawn. Reads the Region pile, never a cached flag.
     */
    public static FloorItem liveAt(int itemId, WorldTile tile) {
        observe();
        for (Live entry : live.values())
            if (entry.row.itemId == itemId && entry.row.x == tile.getX() && entry.row.y == tile.getY() && entry.row.plane == tile.getPlane()) {
                if (entry.item == null) return null;
                Region region = World.getRegions().get(Integer.valueOf(entry.row.regionId()));
                List<FloorItem> pile = region == null ? null : region.getGroundItems();
                if (pile != null) for (FloorItem candidate : pile) if (candidate == entry.item) return entry.item;
                return null;
            }
        return null;
    }

    /** The tick the taken row at this tile is due back, or -1 when it is present or unknown. */
    public static long respawnDue(int itemId, WorldTile tile) {
        observe();
        for (Live entry : live.values())
            if (entry.row.itemId == itemId && entry.row.x == tile.getX() && entry.row.y == tile.getY() && entry.row.plane == tile.getPlane())
                return entry.item == null ? entry.respawnAt : -1;
        return -1;
    }

    /** True when this floor item is one placed by a spawn row (identity). */
    public static boolean isSpawn(FloorItem item) {
        observe();
        if (item == null) return false;
        for (Live entry : live.values()) if (entry.item == item) return true;
        return false;
    }

    public static long ticks() { observe(); return tick; }
    public static int liveCount() { observe(); int count = 0; for (Live entry : live.values()) if (entry.item != null) count++; return count; }
    public static int pendingCount() { observe(); int count = 0; for (Live entry : live.values()) if (entry.item == null) count++; return count; }
    public static int respawnCount() { observe(); return respawns; }
    public static Set<Integer> seededRegions() { observe(); return Collections.unmodifiableSet(new LinkedHashSet<Integer>(seeded)); }
    /** Seed-time exclusions so far: reason -> count. */
    public static Map<String, Integer> seedExclusions() { observe(); return Collections.unmodifiableMap(new TreeMap<String, Integer>(seedExclusions)); }
}

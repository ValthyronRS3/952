package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.NPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

/**
 * The one production caller of the eleven wiki-derived NPC overlay populations.
 *
 * <p><b>Why this class exists.</b> {@link Native950Cities}, {@link Native950Lumbridge},
 * {@link Native950Ardougne}, {@link Native950Falador}, {@link Native950Varrock},
 * {@link Native950Havenhythe}, {@link Native950Rellekka}, {@link Native950Yanille},
 * {@link Native950Taverley}, {@link Native950AlKharid} and {@link Native950Edgeville} each
 * carry a checked, pinned table of RuneScape Wiki NPC placements and each exposes
 * {@code populateRegion(int)} and {@code suppresses(int,int,String)}. Until this class,
 * <b>neither method had a single production caller</b>: only the probes under
 * {@code tools/npcplace/} ever ran them, so 4,523 authored wiki placements were loaded into
 * the build and never reached the world while {@code Native950ModernAreas} - the twelfth
 * table, which <em>is</em> wired - populated Menaphos, Anachronia, Um and the dig sites.
 * The overlay {@code -D} flags were all set by {@code Start-950Server.ps1} the whole time,
 * so the population was enabled and unreachable at once.
 *
 * <p><b>Order.</b> {@code Native950World.drainSpawnRegions} runs
 * {@link Native950ModernAreas#populateRegion(int)} first (it is the population that already
 * shipped, so a contested tile keeps the behaviour it already had), then this class's eleven
 * areas in {@link #AREAS} order, and only then the legacy {@code spawns.json} channel
 * {@code Native950World.spawnRegion}. Overlays therefore always own a contested tile before
 * a 910 data row can take it, which is what the tables' "full takeover" contract means.
 * Inside {@link #AREAS} the hand-authored single-area tables run before the bulk
 * {@link Native950Cities} loader, so a boundary tile two tables both pin is placed by the
 * curated table.
 *
 * <p><b>Suppression (the hybrid takeover).</b> {@link #suppresses(int, int)} is consulted by
 * the legacy spawn path for every {@code spawns.json} row in a region an overlay covers.
 * Without it the two channels would both place their rows and stack two copies of every
 * townsperson. It suppresses a row only when a table <em>re-places that identity in that
 * region</em> ({@link #replaces(int, int)}): the wiki tables map named NPCs and carry almost
 * no wandering creatures, so the whole-region rule they document deleted 985 placements -
 * fishing spots, Divination wisps, the Warriors' Guild cyclopes, Black Knights, giants and the
 * Hunter creatures - that no table ever put back. An area that covers the region but
 * deliberately exempts a row (only {@link Native950Lumbridge} does: the Cook, 278, is required
 * by the implemented Cook's Assistant quest) keeps that row alive even when a second area
 * covering the same region would have suppressed it.
 *
 * <p><b>Dedupe.</b> Twelve independently generated tables claim 15 {@code (id,tile)} pairs
 * twice (measured by {@code tools/npcplace/CityCorpusProbe.java}). Each table only dedupes
 * against itself, so without a cross-table rule those tiles would carry two identical NPCs.
 * {@link #claimAuthoredRow(NPC)} is called by {@code Native950World.addAuthoredNpc} and
 * refuses the second claim on a tile that is <em>named by a table</em>; an authored NPC that
 * no table names (a gravestone marker, a quest NPC, a Necromancy conjure) is never deduped,
 * so nothing outside this population changes behaviour. The claim set is empty unless at
 * least one overlay is enabled, which keeps every existing acceptance and smoke byte-exact.
 */
public final class Native950CityPopulations {

    /** A table's "does this region's 910 row stand down" rule. */
    private interface Suppressor { boolean test(int regionId, int npcId, String cacheName); }

    /** A table's "is this exact identity and tile one of my rows" rule. */
    private interface RowTest { boolean test(int npcId, int x, int y, int plane); }

    /** One wired overlay: its flag, its region cover, its placement, suppression and pins. */
    private static final class Area {
        final String name;
        final BooleanSupplier enabled;
        final IntPredicate covers;
        final IntUnaryOperator populate;
        final Suppressor suppresses;
        final Runnable verify;
        final Runnable clear;
        final Supplier<int[][]> rows;
        final RowTest owns;
        Area(String name, BooleanSupplier enabled, IntPredicate covers, IntUnaryOperator populate,
             Suppressor suppresses, Runnable verify, Runnable clear, Supplier<int[][]> rows, RowTest owns) {
            this.name = name; this.enabled = enabled; this.covers = covers; this.populate = populate;
            this.suppresses = suppresses; this.verify = verify; this.clear = clear; this.rows = rows;
            this.owns = owns;
        }
    }

    /**
     * The eleven areas in placement order: the hand-authored single-area tables first, the
     * 34-area bulk loader last, so a tile two tables pin is placed by the curated one.
     */
    private static final Area[] AREAS = {
        new Area("lumbridge", Native950Lumbridge::enabled, Native950Lumbridge::coversRegion,
                Native950Lumbridge::populateRegion, Native950Lumbridge::suppresses,
                Native950Lumbridge::verifyCacheBindings, Native950Lumbridge::clearPopulation,
                () -> { List<Native950Lumbridge.Spawn> rows = Native950Lumbridge.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Lumbridge.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Lumbridge::isAuthoredRow),
        new Area("varrock", Native950Varrock::enabled, Native950Varrock::coversRegion,
                Native950Varrock::populateRegion, Native950Varrock::suppresses,
                Native950Varrock::verifyCacheBindings, Native950Varrock::clearPopulation,
                () -> { List<Native950Varrock.Spawn> rows = Native950Varrock.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Varrock.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Varrock::isAuthoredRow),
        new Area("falador", Native950Falador::enabled, Native950Falador::coversRegion,
                Native950Falador::populateRegion, Native950Falador::suppresses,
                Native950Falador::verifyCacheBindings, Native950Falador::clearPopulation,
                () -> { List<Native950Falador.Spawn> rows = Native950Falador.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Falador.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Falador::isAuthoredRow),
        new Area("ardougne", Native950Ardougne::enabled, Native950Ardougne::coversRegion,
                Native950Ardougne::populateRegion, Native950Ardougne::suppresses,
                Native950Ardougne::verifyCacheBindings, Native950Ardougne::clearPopulation,
                () -> { List<Native950Ardougne.Spawn> rows = Native950Ardougne.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Ardougne.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Ardougne::isAuthoredRow),
        new Area("alkharid", Native950AlKharid::enabled, Native950AlKharid::coversRegion,
                Native950AlKharid::populateRegion, Native950AlKharid::suppresses,
                Native950AlKharid::verifyCacheBindings, Native950AlKharid::clearPopulation,
                () -> { List<Native950AlKharid.Spawn> rows = Native950AlKharid.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950AlKharid.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950AlKharid::isAuthoredRow),
        new Area("edgeville", Native950Edgeville::enabled, Native950Edgeville::coversRegion,
                Native950Edgeville::populateRegion, Native950Edgeville::suppresses,
                Native950Edgeville::verifyCacheBindings, Native950Edgeville::clearPopulation,
                () -> { List<Native950Edgeville.Spawn> rows = Native950Edgeville.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Edgeville.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Edgeville::isAuthoredRow),
        new Area("taverley", Native950Taverley::enabled, Native950Taverley::coversRegion,
                Native950Taverley::populateRegion, Native950Taverley::suppresses,
                Native950Taverley::verifyCacheBindings, Native950Taverley::clearPopulation,
                () -> { List<Native950Taverley.Spawn> rows = Native950Taverley.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Taverley.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Taverley::isAuthoredRow),
        new Area("yanille", Native950Yanille::enabled, Native950Yanille::coversRegion,
                Native950Yanille::populateRegion, Native950Yanille::suppresses,
                Native950Yanille::verifyCacheBindings, Native950Yanille::clearPopulation,
                () -> { List<Native950Yanille.Spawn> rows = Native950Yanille.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Yanille.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Yanille::isAuthoredRow),
        new Area("rellekka", Native950Rellekka::enabled, Native950Rellekka::coversRegion,
                Native950Rellekka::populateRegion, Native950Rellekka::suppresses,
                Native950Rellekka::verifyCacheBindings, Native950Rellekka::clearPopulation,
                () -> { List<Native950Rellekka.Spawn> rows = Native950Rellekka.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Rellekka.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Rellekka::isAuthoredRow),
        new Area("havenhythe", Native950Havenhythe::enabled, Native950Havenhythe::coversRegion,
                Native950Havenhythe::populateRegion, Native950Havenhythe::suppresses,
                Native950Havenhythe::verifyCacheBindings, Native950Havenhythe::clearPopulation,
                () -> { List<Native950Havenhythe.Spawn> rows = Native950Havenhythe.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Havenhythe.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Havenhythe::isAuthoredRow),
        new Area("cities", Native950Cities::enabled,
                regionId -> Native950Cities.regions().contains(Integer.valueOf(regionId)),
                Native950Cities::populateRegion, Native950Cities::suppresses,
                Native950Cities::verifyCacheBindings, Native950Cities::clearPopulation,
                () -> { List<Native950Cities.Spawn> rows = Native950Cities.spawns();
                        int[][] keys = new int[rows.size()][];
                        for (int i = 0; i < keys.length; i++) { Native950Cities.Spawn r = rows.get(i);
                            keys[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                        return keys; },
                Native950Cities::isAuthoredRow),
    };

    /** NPCs placed per area since the last {@link #resetCounters()}; world thread only. */
    private static final Map<String, Integer> PLACED = new TreeMap<String, Integer>();
    /** Why a row did not become an NPC, and how many times; world thread only. */
    private static final Map<String, Integer> REFUSED = new TreeMap<String, Integer>();
    /** Regions this class has already run every area over; world thread only. */
    private static final Set<Integer> POPULATED = new HashSet<Integer>();
    /** Live (id,tile) claims of rows a table names, so two tables cannot stack one tile. */
    private static final Map<Long, NPC> CLAIMS = new HashMap<Long, NPC>();
    /** Every (id,tile) any enabled table names; null until built, empty when no overlay is on. */
    private static Set<Long> tableRows;
    private static Object tableStore;
    private static Set<Integer> coveredRegions;
    private static Object coveredStore;
    /** Which identities each enabled table re-places in each region; the hybrid takeover rule. */
    private static Map<Integer, Set<Integer>> replacedIdentities;
    private static Object replacedStore;
    private static boolean warnedTableLoad;

    private Native950CityPopulations() { }

    // ------------------------------------------------------------------ placement

    /**
     * Places every enabled overlay's rows for one region. Called once per region whose map has
     * just finished loading, from {@code Native950World.drainSpawnRegions}, on the world thread.
     *
     * <p>A single area that throws - a drifted pin, a blocked anchor, a full authored roster -
     * is counted and logged and the remaining ten still run. A region's population is never
     * abandoned because one table is unhappy, and a full world tour can never throw out of the
     * tick.
     *
     * @return how many NPCs were actually placed
     */
    public static synchronized int populateRegion(int regionId) {
        if (regionId < 0 || regionId > 65535 || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        int placed = 0;
        for (Area area : AREAS) {
            if (!area.enabled.getAsBoolean()) continue;
            try {
                int count = area.populate.applyAsInt(regionId);
                if (count > 0) {
                    placed += count;
                    count(PLACED, area.name, count);
                }
            } catch (RuntimeException failure) {
                count(REFUSED, "populatorFailure:" + area.name, 1);
                System.err.println("[Valthyron952] " + area.name + " overlay failed in region "
                        + regionId + ": " + failure);
            }
        }
        POPULATED.add(Integer.valueOf(regionId));
        return placed;
    }

    /** Regions {@link #populateRegion(int)} has run over since the last reset. */
    public static synchronized int populatedRegions() { return POPULATED.size(); }

    /** NPCs placed per area name since the last reset; a live snapshot copy. */
    public static synchronized Map<String, Integer> placedByArea() { return new TreeMap<String, Integer>(PLACED); }

    /** Refusals by reason since the last reset; a live snapshot copy. */
    public static synchronized Map<String, Integer> refusals() { return new TreeMap<String, Integer>(REFUSED); }

    /**
     * Records that one of {@code Native950World.drainSpawnRegions}'s populators threw. Kept here
     * rather than on {@code Native950World.SpawnCounters} because that object's rows/spawned/
     * refused/undecodable/failures identity is asserted by {@code Native950NpcSmoke} and counts
     * {@code spawns.json} rows only.
     */
    public static synchronized void populatorFailed(String populator) {
        count(REFUSED, "populatorFailure:" + populator, 1);
    }

    /** Total NPCs this class has placed since the last reset. */
    public static synchronized int placedCount() {
        int total = 0;
        for (Integer value : PLACED.values()) total += value.intValue();
        return total;
    }

    /** One line for the boot log and the acceptance report. */
    public static synchronized String summary() {
        return "regions=" + POPULATED.size() + " placed=" + placedCount() + " byArea=" + PLACED
                + " refused=" + REFUSED + " claims=" + CLAIMS.size();
    }

    // ------------------------------------------------------------------ suppression

    /**
     * True when the legacy {@code spawns.json} row for {@code npcId} in {@code regionId} must
     * stand down because a wiki overlay owns that region. Called by
     * {@code Native950World.spawnRegion} for each row before it becomes an NPC.
     *
     * <p><b>The rule is per identity, not per region</b> (the "hybrid takeover"). An overlay table
     * is a map of the <em>named</em> NPCs the RuneScape Wiki pins in a place; it carries almost no
     * wandering creatures, no fishing spots and no aggressive monsters. A whole-region takeover
     * therefore deleted every creature the wiki does not map: measured over the eleven tables,
     * 2,506 legacy rows stood down in covered regions and only 1,521 of them came back as the same
     * id from a table, so 985 placements - fishing spots 327/328/329, the Divination wisps, the
     * Warriors' Guild cyclopes, the Prifddinas Seren trio, Black Knights, moss and fire giants and
     * the Hunter creatures - were removed and never replaced. Suppressing only the identities a
     * table actually re-places in that region keeps the reason the takeover exists (one Hans, not
     * two, and at the tile the wiki names) and keeps the rest of the region's population.
     *
     * <p>A surviving legacy row is not privileged in any way: it still goes through
     * {@code Native950IdValidity} and the 950 definition decode in {@code spawnRegion}, exactly
     * like a row in a region no table covers.
     *
     * <p>{@code -D}{@value #STRICT_TAKEOVER_PROPERTY}{@code =true} restores the whole-region rule,
     * which is what {@code Native950CityPopulationAcceptance} drives to prove the difference.
     *
     * <p>An owner that covers the region but deliberately keeps a row alive wins over an owner
     * that would suppress it, so {@link Native950Lumbridge}'s documented Cook exemption is not
     * lost if a second table ever covers that region too.
     */
    public static boolean suppresses(int regionId, int npcId) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        // npccombat (round 6): a legacy row that stands down for a stated reason (the development
        // Turael in Lumbridge), in every world whether or not an overlay covers the region.
        if (Native950SpawnSuppressions.suppresses(regionId, npcId)) return true;
        if (!covered(regionId)) return false;
        if (!strictTakeover() && !replaces(regionId, npcId)) return false;
        NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(npcId);
        String cacheName = definition == null ? null : definition.name;
        boolean owned = false;
        for (Area area : AREAS) {
            if (!area.enabled.getAsBoolean() || !area.covers.test(regionId)) continue;
            if (!area.suppresses.test(regionId, npcId, cacheName)) return false;
            owned = true;
        }
        return owned;
    }

    /**
     * True when this exact identity and tile is a row of one of the eleven overlay tables.
     *
     * <p>Deliberately not gated on the {@code -D} flags: the roster audit in
     * {@code Native950WorldAcceptance} asks it of every authored NPC in the world to prove the
     * NPC came from a checked-in table rather than from something that merely claimed to be
     * authored content, and that question is about the table, not about this JVM's flags.
     */
    public static synchronized boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        for (Area area : AREAS) {
            try { if (area.owns.test(npcId, x, y, plane)) return true; }
            catch (RuntimeException unreadable) {
                count(REFUSED, "tableUnreadable:" + area.name, 1);
            }
        }
        return false;
    }

    /**
     * Loads and validates every overlay table now, off whatever clock the caller is on, and
     * returns the total row count. The first touch of a table SHA-256s each of its pinned
     * definitions, so a caller that first reaches a table from inside a timed world command can
     * lose that command to the load rather than to anything it is measuring.
     */
    public static int warmTables() {
        int rows = 0;
        for (Area area : AREAS) {
            try { rows += area.rows.get().length; }
            catch (RuntimeException unreadable) {
                count(REFUSED, "tableUnreadable:" + area.name, 1);
                System.err.println("[Valthyron952] " + area.name + " overlay table is unreadable: " + unreadable);
            }
        }
        return rows;
    }

    /** True when any enabled overlay places at least one row in this region. */
    public static boolean covered(int regionId) {
        Set<Integer> regions = coveredRegions();
        return !regions.isEmpty() && regions.contains(Integer.valueOf(regionId));
    }

    /**
     * {@code -Dvalthyron952.strictWikiTakeover=true} restores the whole-region takeover: every
     * legacy row in a covered region stands down, whether or not a table re-places its identity.
     * Off by default, and off on the live server. Read live so a harness can drive both rules in
     * one JVM.
     */
    public static final String STRICT_TAKEOVER_PROPERTY = "valthyron952.strictWikiTakeover";

    /** True when this JVM was asked for the old whole-region takeover. */
    public static boolean strictTakeover() { return Boolean.getBoolean(STRICT_TAKEOVER_PROPERTY); }

    /**
     * True when an enabled overlay table places {@code npcId} somewhere in {@code regionId}: the
     * identity the region's legacy row would have placed is one the wiki table itself re-places,
     * so the legacy row is the duplicate the takeover exists to remove.
     *
     * <p>Deliberately keyed on the identity and the region rather than on the exact tile: the 910
     * data and the wiki table almost never agree on a tile to the square, so a tile-keyed rule
     * would keep both copies of every townsperson standing a few steps apart.
     */
    public static boolean replaces(int regionId, int npcId) {
        Set<Integer> ids = replacedIdentities().get(Integer.valueOf(regionId));
        return ids != null && ids.contains(Integer.valueOf(npcId));
    }

    /** Identities each enabled overlay places, by region; empty when every overlay is off. */
    private static synchronized Map<Integer, Set<Integer>> replacedIdentities() {
        if (replacedIdentities != null && replacedStore == Cache.STORE) return replacedIdentities;
        Map<Integer, Set<Integer>> byRegion = new HashMap<Integer, Set<Integer>>();
        for (Area area : AREAS) {
            if (!area.enabled.getAsBoolean()) continue;
            try {
                for (int[] row : area.rows.get()) {
                    Integer region = Integer.valueOf(((row[1] >> 6) << 8) + (row[2] >> 6));
                    Set<Integer> ids = byRegion.get(region);
                    if (ids == null) byRegion.put(region, ids = new HashSet<Integer>());
                    ids.add(Integer.valueOf(row[0]));
                }
            } catch (RuntimeException unreadable) {
                count(REFUSED, "tableUnreadable:" + area.name, 1);
                System.err.println("[Valthyron952] " + area.name + " overlay table is unreadable: " + unreadable);
            }
        }
        replacedStore = Cache.STORE;
        replacedIdentities = Collections.unmodifiableMap(byRegion);
        return replacedIdentities;
    }

    /**
     * How many distinct {@code (id,tile)} rows the eleven enabled overlays name, after the
     * cross-table dedupe and without {@link Native950ModernAreas} (which owns its own regions).
     * 0 with every overlay off.
     */
    public static int overlayRowCount() {
        Set<Long> keys = new HashSet<Long>();
        for (Area area : AREAS) {
            if (!area.enabled.getAsBoolean()) continue;
            try {
                for (int[] row : area.rows.get()) keys.add(Long.valueOf(key(row[0], row[1], row[2], row[3])));
            } catch (RuntimeException unreadable) {
                count(REFUSED, "tableUnreadable:" + area.name, 1);
            }
        }
        return keys.size();
    }

    /** How many (region,identity) pairs the enabled tables re-place; 0 with every overlay off. */
    public static int replacedIdentityCount() {
        int total = 0;
        for (Set<Integer> ids : replacedIdentities().values()) total += ids.size();
        return total;
    }

    private static synchronized Set<Integer> coveredRegions() {
        if (coveredRegions != null && coveredStore == Cache.STORE) return coveredRegions;
        Set<Integer> union = new LinkedHashSet<Integer>();
        for (Area area : AREAS) {
            if (!area.enabled.getAsBoolean()) continue;
            try {
                for (int[] row : area.rows.get())
                    union.add(Integer.valueOf(((row[1] >> 6) << 8) + (row[2] >> 6)));
            } catch (RuntimeException unreadable) {
                count(REFUSED, "tableUnreadable:" + area.name, 1);
                System.err.println("[Valthyron952] " + area.name + " overlay table is unreadable: " + unreadable);
            }
        }
        coveredStore = Cache.STORE;
        coveredRegions = Collections.unmodifiableSet(union);
        return coveredRegions;
    }

    // ------------------------------------------------------------------ cross-table dedupe

    /**
     * Claims one authored NPC's {@code (id,tile)} for whichever table placed it first.
     *
     * <p>Called by {@code Native950World.addAuthoredNpc} before the NPC is registered. Only a
     * tile some overlay table actually names can be refused, so authored content that is not a
     * table row - a gravestone marker, a per-player quest NPC, a summoned encounter - keeps its
     * existing behaviour exactly, including two of them on one tile. With no overlay enabled the
     * named-row set is empty and this method always returns true.
     *
     * @return false when a live authored NPC already holds this exact table row
     */
    public static synchronized boolean claimAuthoredRow(NPC npc) {
        if (npc == null || Native950QuestNpcs.owned(npc)) return true;
        Set<Long> rows = tableRows();
        if (rows.isEmpty()) return true;
        Long key = keyOf(npc);
        if (key == null || !rows.contains(key)) return true;
        NPC held = CLAIMS.get(key);
        if (held != null && held != npc && !held.hasFinished()) {
            count(REFUSED, "duplicateTableRow", 1);
            return false;
        }
        CLAIMS.put(key, npc);
        return true;
    }

    /** Releases the claim an authored NPC held, so the row can be placed again later. */
    public static synchronized void releaseAuthoredRow(NPC npc) {
        if (npc == null || CLAIMS.isEmpty()) return;
        Long key = keyOf(npc);
        if (key != null && CLAIMS.get(key) == npc) CLAIMS.remove(key);
    }

    /**
     * The claim key of one authored NPC: its identity and its <b>respawn</b> tile, which is the
     * tile its table row names. Keying on the live tile would leak a claim the moment a wandering
     * NPC took a step, because the release would then look the key up at a different tile.
     */
    private static Long keyOf(NPC npc) {
        com.rs.game.WorldTile tile = npc.getRespawnTile();
        if (tile == null) return null;
        return Long.valueOf(key(npc.getId(), tile.getX(), tile.getY(), tile.getPlane()));
    }

    /** Drops every claim and every populated-region record; the roster has been torn down. */
    public static synchronized void forget() {
        CLAIMS.clear();
        POPULATED.clear();
    }

    /** Counters only; the claims and the tables survive, for a report between acceptance phases. */
    public static synchronized void resetCounters() {
        PLACED.clear();
        REFUSED.clear();
    }

    /** Removes every NPC the eleven overlays placed. World thread only; for the acceptance. */
    public static void clearPopulations() {
        for (Area area : AREAS) {
            try { area.clear.run(); }
            catch (RuntimeException ignored) { /* a table that never loaded has nothing to clear */ }
        }
        forget();
    }

    private static synchronized Set<Long> tableRows() {
        if (tableRows != null && tableStore == Cache.STORE) return tableRows;
        Set<Long> keys = new HashSet<Long>();
        boolean anyEnabled = false;
        for (Area area : AREAS) if (area.enabled.getAsBoolean()) anyEnabled = true;
        if (anyEnabled) {
            List<Supplier<int[][]>> tables = new ArrayList<Supplier<int[][]>>();
            for (Area area : AREAS) if (area.enabled.getAsBoolean()) tables.add(area.rows);
            // The shipped modern-area table shares two tiles with the overlays, so it joins the
            // named-row set whenever the dedupe is active at all.
            tables.add(() -> { List<Native950ModernAreas.Spawn> rows = Native950ModernAreas.spawns();
                               int[][] out = new int[rows.size()][];
                               for (int i = 0; i < out.length; i++) { Native950ModernAreas.Spawn r = rows.get(i);
                                   out[i] = new int[] { r.npcId, r.x, r.y, r.plane }; }
                               return out; });
            for (Supplier<int[][]> table : tables) {
                try {
                    for (int[] row : table.get()) keys.add(Long.valueOf(key(row[0], row[1], row[2], row[3])));
                } catch (RuntimeException unreadable) {
                    if (!warnedTableLoad) {
                        warnedTableLoad = true;
                        System.err.println("[Valthyron952] cross-table NPC dedupe disabled for an unreadable table: "
                                + unreadable);
                    }
                }
            }
        }
        tableStore = Cache.STORE;
        tableRows = Collections.unmodifiableSet(keys);
        return tableRows;
    }

    /** How many distinct (id,tile) rows the enabled tables name; 0 with every overlay off. */
    public static int namedRows() { return tableRows().size(); }

    /**
     * The dedupe key: identity in bits 34+, x in 18..31, y in 2..17, plane in 0..1. Every field of
     * a validated table row fits its slice (x,y &lt;= 16383, plane &lt;= 3, id &lt;= 65534), so the
     * packing is injective. Package-private so the unit test can prove that over the real corpus.
     */
    static long key(int npcId, int x, int y, int plane) {
        return (((long) npcId) << 34) | (((long) x) << 18) | (((long) y) << 2) | plane;
    }

    private static synchronized void count(Map<String, Integer> counters, String key, int delta) {
        Integer prior = counters.get(key);
        counters.put(key, Integer.valueOf(prior == null ? delta : prior.intValue() + delta));
    }

    // ------------------------------------------------------------------ pins

    /**
     * Re-checks every wired area's pinned identities against the running cache. Wired into
     * {@code Native950CachePreflight} so a drifted definition is a build failure rather than a
     * region that silently populates with the wrong creature. Verification is deliberately NOT
     * gated on the {@code -D} flags: the tables ship in the jar whether or not this JVM turns
     * them on.
     */
    public static void verifyCacheBindings() {
        for (Area area : AREAS) area.verify.run();
    }
}

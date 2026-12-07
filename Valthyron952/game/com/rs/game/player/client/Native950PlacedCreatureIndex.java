package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream {@code npccombat} (round 6): what the shipped placement tables put in the world, computed
 * from the tables rather than from whichever regions happen to be loaded.
 *
 * <p>Two consumers:</p>
 * <ul>
 *   <li><b>Slayer</b> ({@link #populatedCategories(int)}) - a master may hand out a family only when
 *       a creature of that family is placed and the combat catalogue admits it. Before this the pool
 *       was built from {@code World.getNPCs()}, i.e. from the map regions players had walked through
 *       since boot (survey world.md headline 7), so the same player got a different pool after a
 *       tour of the world.</li>
 *   <li><b>The startup report</b> ({@link #logStartupReport()}) - attackable placements per early-game
 *       town and every one the catalogue refuses, with the refusal reason.</li>
 * </ul>
 *
 * <p>Placement sources, in the order the world places them: every row of the eleven overlay tables
 * and the modern-area table ({@link Native950PlacedIdentities#rows()}), then each
 * {@code spawns.json} row that {@code Native950World.spawnRegion} would admit - identity safe, a
 * pinned fishing spot, or rescued by {@link Native950NpcRemap} - and that no overlay stands down.
 * For the Slayer pool the flags do not matter (the question is about shipped content); for the
 * per-town counts {@link #townReport(boolean)} can follow this JVM's overlay flags, as the live
 * world does, so a stood-down legacy duplicate is never counted twice.</p>
 */
public final class Native950PlacedCreatureIndex {

    private Native950PlacedCreatureIndex() { }

    /** An early-game town: its map regions, as the r6 survey's spawn probe grouped them. */
    public static final class Town {
        public final String name;
        final Set<Integer> regions;
        Town(String name, int... regions) {
            this.name = name;
            Set<Integer> set = new TreeSet<Integer>();
            for (int region : regions) set.add(Integer.valueOf(region));
            this.regions = Collections.unmodifiableSet(set);
        }
        public boolean contains(int regionId) { return regions.contains(Integer.valueOf(regionId)); }
        public Set<Integer> regions() { return regions; }
    }

    /**
     * The towns the report covers. Region groups follow temp/top50/r6/survey/spawn-probe-output.txt
     * (R6LiveSpawnProbe.area) with its "Falador/Port Sarim" split in two: Falador is the walled city and
     * its south fields, Port Sarim takes the docks, Rimmington and Mudskipper Point.
     */
    public static final List<Town> TOWNS = Collections.unmodifiableList(java.util.Arrays.asList(
            new Town("Lumbridge", 12593, 12594, 12595, 12849, 12850, 12851),
            new Town("Draynor", 12337, 12338, 12339),
            new Town("Varrock", 12596, 12597, 12598, 12852, 12853, 12854, 13108, 13109),
            new Town("Al Kharid", 13105, 13106, 13107),
            new Town("Falador", 11827, 11828, 12083, 12084),
            new Town("Port Sarim", 11570, 11571, 11826, 12081, 12082),
            new Town("Barbarian Village/Edgeville", 12341, 12342)));

    /** One placement: identity, tile and where it came from. */
    public static final class Placement {
        public final int npcId, x, y, plane;
        public final String source;
        Placement(int npcId, int x, int y, int plane, String source) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane; this.source = source;
        }
        public int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    private static Object store;
    private static int standingGeneration = -1;
    private static List<Placement> allPlacements;
    /** spawnRegion's admitted legacy rows, before any table stand-down; computed once per cache. */
    private static List<Placement> legacyRows;
    private static final Map<Integer, Native950NpcCombatCatalog.Resolution> RESOLUTIONS =
            new HashMap<Integer, Native950NpcCombatCatalog.Resolution>();
    private static Map<Integer, Integer> categoryLevels;

    // ------------------------------------------------------------------ placements

    /**
     * Every placement the shipped tables make, flags ignored: all overlay rows plus every legacy row
     * spawnRegion would admit and that no table re-places in its region (so a table's copy of an
     * identity and the legacy duplicate are not both listed).
     */
    public static synchronized List<Placement> placements() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        int generation = Native950BossRegistry.generation();
        if (store == Cache.STORE && allPlacements != null && standingGeneration == generation) return allPlacements;
        // target() is deliberately fail-closed until verified; never cache the incomplete pre-bootstrap population.
        Native950NpcRemap.verifyCacheBindings();
        List<Placement> out = new ArrayList<Placement>();
        Map<Integer, Set<Integer>> tableIdentities = new HashMap<Integer, Set<Integer>>();
        for (Native950PlacedIdentities.Row row : Native950PlacedIdentities.rows()) {
            if (!Native950BossHooks.suppressesStanding(row.npcId, row.x, row.y, row.plane)) out.add(new Placement(row.npcId, row.x, row.y, row.plane, row.table)); // BOSSES C0 H43: a suppressed row is not listed; its identity still stands the legacy duplicate down, as in spawnRegion
            Set<Integer> ids = tableIdentities.get(Integer.valueOf(row.regionId()));
            if (ids == null) tableIdentities.put(Integer.valueOf(row.regionId()), ids = new HashSet<Integer>());
            ids.add(Integer.valueOf(row.npcId));
        }
        legacyRows = Collections.unmodifiableList(legacyPlacements());
        for (Placement legacy : legacyRows) {
            Set<Integer> ids = tableIdentities.get(Integer.valueOf(legacy.regionId()));
            if (ids != null && ids.contains(Integer.valueOf(legacy.npcId))) continue;
            out.add(legacy);
        }
        allPlacements = Collections.unmodifiableList(out);
        store = Cache.STORE;
        standingGeneration = generation;
        RESOLUTIONS.clear();
        categoryLevels = null;
        return allPlacements;
    }

    /** The spawns.json rows Native950World.spawnRegion would turn into NPCs (identity, remap, decode, dev stand-down). */
    private static List<Placement> legacyPlacements() {
        List<Placement> out = new ArrayList<Placement>();
        if (NPCSpawnsDataParser.native947SpawnRegions() == 0) return out;
        Native950IdValidity validity = Native950IdValidity.get();
        for (int region = 0; region <= 65535; region++) {
            List<NPCSpawnsDataParser.Native950Spawn> rows = NPCSpawnsDataParser.native947Spawns(region);
            if (rows == null || rows.isEmpty()) continue;
            for (NPCSpawnsDataParser.Native950Spawn row : rows) {
                int id = row.npcId;
                if (!validity.verdict(Native950IdValidity.Kind.NPC, id).isSafe() && !Native950FishingTables.pinnedSpot(id)) {
                    int remapped = Native950NpcRemap.target(id);
                    if (remapped == Native950NpcRemap.NONE) continue;
                    id = remapped;
                }
                if (Native950SpawnSuppressions.suppresses(region, id)) continue;
                if (Native950BossHooks.suppressesStanding(id, row.x, row.y, row.plane)) continue; // BOSSES C0 H43: a landed boss module's SUPPRESS row
                NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
                if (definition == null || definition.decodeFailure != null || definition.size < 1 || definition.size > 255) continue;
                out.add(new Placement(id, row.x, row.y, row.plane, "spawns.json"));
            }
        }
        return out;
    }

    /** The catalogue's verdict for one identity, memoised per cache. */
    public static synchronized Native950NpcCombatCatalog.Resolution resolution(int npcId) {
        placements();
        Native950NpcCombatCatalog.Resolution cached = RESOLUTIONS.get(Integer.valueOf(npcId));
        if (cached == null) {
            try { cached = Native950NpcCombatCatalog.inspectRunningCache(npcId); }
            catch (RuntimeException unavailable) {
                cached = null;
                System.err.println("[Valthyron952] placed-creature index could not inspect NPC " + npcId + ": " + unavailable);
            }
            if (cached != null) RESOLUTIONS.put(Integer.valueOf(npcId), cached);
        }
        return cached;
    }

    /** True when the 950 definition offers "Attack". */
    public static boolean attackable(int npcId) {
        NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(npcId);
        if (definition == null || definition.menuOptions == null) return false;
        for (String option : definition.menuOptions) if ("Attack".equalsIgnoreCase(option)) return true;
        return false;
    }

    // ------------------------------------------------------------------ Slayer

    /**
     * Slayer categories with at least one placed creature the combat catalogue admits whose Slayer
     * level is at most {@code slayerLevel}. A category a task names through
     * {@link Native950SlayerAssets#creditingCategories(int)} counts too (abyssal demons: task 180 is
     * met by creatures of family 42).
     */
    public static synchronized Set<Integer> populatedCategories(int slayerLevel) {
        Map<Integer, Integer> lowest = categoryLevels();
        Set<Integer> result = new HashSet<Integer>();
        for (Map.Entry<Integer, Integer> entry : lowest.entrySet())
            if (entry.getValue().intValue() <= slayerLevel) result.add(entry.getKey());
        for (int task : Native950SlayerAssets.assignableCategories())
            for (int family : Native950SlayerAssets.creditingCategories(task)) {
                Integer level = lowest.get(Integer.valueOf(family));
                if (level != null && level.intValue() <= slayerLevel) result.add(Integer.valueOf(task));
            }
        return result;
    }

    /** Lowest Slayer level among the placed, admitted members of each creature family. */
    private static Map<Integer, Integer> categoryLevels() {
        placements();
        if (categoryLevels != null) return categoryLevels;
        Map<Integer, Integer> lowest = new HashMap<Integer, Integer>();
        Set<Integer> seen = new HashSet<Integer>();
        for (Placement placedRow : allPlacements) {
            Placement placement = Native950SlayerStrykewyrms.combatPlacement(placedRow); // SKILLS11 slayer: a strykewyrm mound counts as its wyrm
            if (!seen.add(Integer.valueOf(placement.npcId))) continue;
            Native950SlayerAssets.Monster monster = Native950SlayerAssets.monster(placement.npcId);
            if (monster == null) continue;
            Native950NpcCombatCatalog.Resolution verdict = resolution(placement.npcId);
            if (verdict == null || verdict.profile == null) continue;
            int level = Native950Slayer.requiredLevel(placement.npcId, verdict.profile.name);
            Integer prior = lowest.get(Integer.valueOf(monster.categoryId));
            if (prior == null || level < prior.intValue()) lowest.put(Integer.valueOf(monster.categoryId), Integer.valueOf(level));
            for (int task : Native950SlayerTaskCredit.tasksFor(placement.npcId)) { Integer p = lowest.get(Integer.valueOf(task)); if (p == null || level < p.intValue()) lowest.put(Integer.valueOf(task), Integer.valueOf(level)); } // SKILLS11 slayer: wiki |slayercat= credit by id
        }
        Native950SlayerMogres.categoryLevel(lowest); // SKILLS11P2 slayer: mogres are lured from the Mudskipper Point fishing spots
        categoryLevels = Collections.unmodifiableMap(lowest);
        return categoryLevels;
    }

    // ------------------------------------------------------------------ town report

    /** One town's tally: attackable placements, the refused ones by (id, reason). */
    public static final class TownTally {
        public final String town;
        public int attackable, refused;
        /** "id name (level): reason" -> placements. */
        public final Map<String, Integer> refusedRows = new TreeMap<String, Integer>();
        TownTally(String town) { this.town = town; }
        @Override public String toString() {
            return town + " " + attackable + " attackable / " + refused + " refused";
        }
    }

    /**
     * Attackable placements per town and the ones the catalogue refuses. With
     * {@code followOverlayFlags} the overlay rows count only when this JVM enables their table and a
     * legacy row counts only when {@link Native950CityPopulations#suppresses} lets it stand - exactly
     * the population a live world with these flags builds.
     */
    public static synchronized List<TownTally> townReport(boolean followOverlayFlags) {
        List<TownTally> tallies = new ArrayList<TownTally>();
        for (Town town : TOWNS) tallies.add(new TownTally(town.name));
        for (Placement placement : liveOrShipped(followOverlayFlags)) {
            int region = placement.regionId();
            TownTally tally = null;
            for (int i = 0; i < TOWNS.size(); i++) if (TOWNS.get(i).contains(region)) tally = tallies.get(i);
            if (tally == null || !attackable(placement.npcId)) continue;
            tally.attackable++;
            Native950NpcCombatCatalog.Resolution verdict = resolution(placement.npcId);
            if (verdict != null && verdict.profile != null) continue;
            tally.refused++;
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(placement.npcId);
            String key = placement.npcId + " " + (definition == null ? "?" : definition.name)
                    + " (level " + (definition == null ? "?" : String.valueOf(definition.combatLevel)) + "): "
                    + (verdict == null ? "inspection failed" : verdict.reason);
            Integer prior = tally.refusedRows.get(key);
            tally.refusedRows.put(key, Integer.valueOf(prior == null ? 1 : prior.intValue() + 1));
        }
        return tallies;
    }

    private static List<Placement> liveOrShipped(boolean followOverlayFlags) {
        if (!followOverlayFlags) return placements();
        placements();
        List<Placement> out = new ArrayList<Placement>();
        Set<String> enabledTables = new HashSet<String>();
        if (Native950Lumbridge.enabled()) enabledTables.add("lumbridge");
        if (Native950Varrock.enabled()) enabledTables.add("varrock");
        if (Native950Falador.enabled()) enabledTables.add("falador");
        if (Native950Ardougne.enabled()) enabledTables.add("ardougne");
        if (Native950AlKharid.enabled()) enabledTables.add("alkharid");
        if (Native950Edgeville.enabled()) enabledTables.add("edgeville");
        if (Native950Taverley.enabled()) enabledTables.add("taverley");
        if (Native950Yanille.enabled()) enabledTables.add("yanille");
        if (Native950Rellekka.enabled()) enabledTables.add("rellekka");
        if (Native950Havenhythe.enabled()) enabledTables.add("havenhythe");
        boolean cities = Native950Cities.enabled();
        for (Native950PlacedIdentities.Row row : Native950PlacedIdentities.rows()) {
            boolean on = row.table.startsWith("modern:") || enabledTables.contains(row.table)
                    || (cities && !enabledTables.contains(row.table) && !isCuratedTable(row.table));
            if (Native950BossHooks.suppressesStanding(row.npcId, row.x, row.y, row.plane)) continue; // BOSSES C0 H43
            if (on) out.add(new Placement(row.npcId, row.x, row.y, row.plane, row.table));
        }
        for (Placement legacy : legacyRows)
            if (!Native950CityPopulations.suppresses(legacy.regionId(), legacy.npcId)) out.add(legacy);
        return out;
    }

    private static boolean isCuratedTable(String table) {
        return "lumbridge".equals(table) || "varrock".equals(table) || "falador".equals(table)
                || "ardougne".equals(table) || "alkharid".equals(table) || "edgeville".equals(table)
                || "taverley".equals(table) || "yanille".equals(table) || "rellekka".equals(table)
                || "havenhythe".equals(table);
    }

    /** The report as log lines; also what the acceptance prints. */
    public static List<String> reportLines(boolean followOverlayFlags) {
        List<String> lines = new ArrayList<String>();
        int attackable = 0, refused = 0;
        StringBuilder summary = new StringBuilder();
        List<TownTally> tallies = townReport(followOverlayFlags);
        for (TownTally tally : tallies) {
            attackable += tally.attackable; refused += tally.refused;
            if (summary.length() > 0) summary.append(", ");
            summary.append(tally.town).append(' ').append(tally.attackable).append('/').append(tally.refused);
        }
        lines.add("[Valthyron952] npccombat attackable placements / refused by town: " + summary
                + "; total " + attackable + "/" + refused);
        for (TownTally tally : tallies)
            for (Map.Entry<String, Integer> row : tally.refusedRows.entrySet())
                lines.add("[Valthyron952] npccombat refused in " + tally.town + ": " + row.getKey() + " x" + row.getValue());
        return lines;
    }

    /**
     * Logs the town report once per JVM. Called when the content tables first load (first admission);
     * a failure is logged and never refuses admission.
     */
    public static void logStartupReport() {
        try {
            long start = System.currentTimeMillis();
            Native950NativeCombatRows.verifyCacheBindings();
            Native950SpawnSuppressions.verifyCacheBindings();
            for (String line : reportLines(true)) System.out.println(line);
            System.out.println("[Valthyron952] npccombat placement index: " + placements().size() + " placements, "
                    + categoryLevels().size() + " Slayer families placed and admitted, "
                    + Native950NativeCombatRows.rows().size() + " native combat rows verified, in "
                    + (System.currentTimeMillis() - start) + " ms");
        } catch (RuntimeException failure) {
            System.err.println("[Valthyron952] npccombat startup report failed: " + failure);
        }
    }

    /** Distinct placed identities, for diagnostics. */
    public static synchronized Map<Integer, Integer> placementCounts() {
        Map<Integer, Integer> counts = new LinkedHashMap<Integer, Integer>();
        for (Placement placement : placements()) {
            Integer prior = counts.get(Integer.valueOf(placement.npcId));
            counts.put(Integer.valueOf(placement.npcId), Integer.valueOf(prior == null ? 1 : prior.intValue() + 1));
        }
        return counts;
    }
}

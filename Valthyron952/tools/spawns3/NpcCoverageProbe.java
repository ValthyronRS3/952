package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.route.Flags;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * How much of the world actually has NPCs, over a denominator that means something.
 *
 * <p>"946 of 10,333 map squares" (round 2) counts every square the cache holds, including instance
 * templates, minigame arenas and filler that never carries a static population, which the round-2
 * report itself flagged as unmeasured. This probe measures it: every present map square is decoded
 * and its walkable tiles are counted, so coverage can also be quoted over the squares a character
 * could actually stand in. Each square is then marked with every NPC source that reaches it - the
 * legacy {@code spawns.json} channel through its own identity gate and remap, the eleven wiki city
 * overlays, the {@link Native950Cities} tables (34 city/dungeon + 40 countryside blocks) and
 * {@link Native950ModernAreas} - and the empty standable squares are clustered so the biggest empty
 * areas can be named from the scenery the cache itself decodes there.
 *
 * <pre>t5_probe spawns3 tools/spawns3/NpcCoverageProbe.java com.rs.game.player.client.NpcCoverageProbe [out.tsv]</pre>
 */
public final class NpcCoverageProbe {
    /** A square with at least this many walkable tiles counts as somewhere a character can stand. */
    static final int STANDABLE_TILES = 64;

    public static void main(String[] args) throws Exception {
        for (String property : new String[]{"valthyron952.alkharid", "valthyron952.ardougne", "valthyron952.cities",
                "valthyron952.edgeville", "valthyron952.falador", "valthyron952.havenhythe", "valthyron952.lumbridgeOverlay",
                "valthyron952.rellekka", "valthyron952.taverley", "valthyron952.varrock", "valthyron952.yanille"})
            System.setProperty(property, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCSpawnsDataParser.init();

        // ---- the NPC sources, by region
        Native950IdValidity validity = Native950IdValidity.get();
        Native950NpcRemap.verifyCacheBindings();
        Set<Integer> legacy = new HashSet<Integer>(), legacyAll = new HashSet<Integer>();
        int legacyRows = 0, legacySafe = 0;
        for (int regionId = 0; regionId <= 65535; regionId++) {
            List<NPCSpawnsDataParser.Native950Spawn> rows = NPCSpawnsDataParser.native947Spawns(regionId);
            if (rows.isEmpty()) continue;
            legacyAll.add(Integer.valueOf(regionId));
            for (NPCSpawnsDataParser.Native950Spawn row : rows) {
                legacyRows++;
                boolean safe = validity.verdict(Native950IdValidity.Kind.NPC, row.npcId).isSafe()
                        || Native950NpcRemap.target(row.npcId) != Native950NpcRemap.NONE;
                if (safe) { legacySafe++; legacy.add(Integer.valueOf(regionId)); }
            }
        }
        Set<Integer> overlays = new HashSet<Integer>();
        for (Native950Cities.Spawn row : Native950Cities.spawns()) overlays.add(Integer.valueOf(row.regionId()));
        Set<Integer> cityOverlays = new HashSet<Integer>();
        for (int regionId = 0; regionId <= 65535; regionId++) if (Native950CityPopulations.covered(regionId)) cityOverlays.add(Integer.valueOf(regionId));
        Set<Integer> modern = new HashSet<Integer>(Native950ModernAreas.regions());
        Set<Integer> any = new HashSet<Integer>(legacy);
        any.addAll(overlays); any.addAll(cityOverlays); any.addAll(modern);

        // ---- every map square the cache holds, with its walkable-tile count and its scenery
        List<int[]> squares = new ArrayList<int[]>();             // {squareX, squareY, freeTiles, hasSource}
        Map<Integer, Map<Integer, Integer>> sceneryBySquare = new HashMap<Integer, Map<Integer, Integer>>();
        int present = 0, standable = 0, standableCovered = 0, coveredSquares = 0, undecodable = 0;
        for (int sx = 0; sx < 256; sx++)
            for (int sy = 0; sy < 256; sy++) {
                int archive = Utils.getMapArchiveId(sx, sy);
                if (archive < 0) continue;
                if (!Cache.STORE.getIndexes()[5].fileExists(archive, 0) && !Cache.STORE.getIndexes()[5].fileExists(archive, 3)) continue;
                present++;
                int regionId = (sx << 8) + sy;
                int free = 0;
                Map<Integer, Integer> scenery = new HashMap<Integer, Integer>();
                try {
                    Region region = World.getRegion(regionId, true);
                    for (int plane = 0; plane < 4; plane++)
                        for (int x = 0; x < 64; x++)
                            for (int y = 0; y < 64; y++) {
                                int mask = region.getMask(plane, x, y);
                                if (mask != -1 && (mask & (Flags.FLOOR_BLOCKSWALK | Flags.FLOORDECO_BLOCKSWALK | Flags.OBJ)) == 0) free++;
                            }
                    for (WorldObject object : region.getObjects().values()) {
                        Integer id = Integer.valueOf(object.getId());
                        Integer count = scenery.get(id);
                        scenery.put(id, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
                    }
                } catch (Throwable broken) {
                    // A square whose world files do not decode has no measured floor at all. It must NOT
                    // count as standable: World.getRegion hands back a region whose masks are still zero,
                    // which would read as 16,384 free tiles and glue every real area into one cluster.
                    undecodable++; free = -1; scenery.clear();
                }
                World.getRegions().remove(Integer.valueOf(regionId));
                boolean source = any.contains(Integer.valueOf(regionId));
                if (source) coveredSquares++;
                if (free >= STANDABLE_TILES) {
                    standable++;
                    if (source) standableCovered++;
                    if (!source) sceneryBySquare.put(Integer.valueOf(regionId), scenery);
                }
                squares.add(new int[]{sx, sy, free, source ? 1 : 0});
            }

        System.out.println("legacy spawns.json: " + legacyRows + " rows over " + legacyAll.size() + " regions, "
                + legacySafe + " spawnable, " + legacy.size() + " regions with at least one spawnable row");
        System.out.println("wiki overlays: Native950Cities " + overlays.size() + " regions, the eleven city overlays "
                + cityOverlays.size() + " regions, Native950ModernAreas " + modern.size() + " regions");
        System.out.println("regions with ANY NPC source: " + any.size());
        System.out.println("map squares the cache holds: " + present + " (" + undecodable
                + " have a reference-table entry whose world files do not decode, so they have no measured floor)");
        System.out.printf("  with an NPC source:        %d (%.1f%% of all squares)%n", coveredSquares, coveredSquares * 100.0 / present);
        System.out.printf("  standable (decoded, >=%d walkable tiles): %d (%.1f%% of all squares)%n", STANDABLE_TILES, standable, standable * 100.0 / present);
        System.out.printf("  standable AND with an NPC source: %d (%.1f%% of standable squares)%n",
                standableCovered, standableCovered * 100.0 / standable);

        // ---- how much of the empty space is even in the part of the map the world uses. Measured, not
        // asserted: the threshold is the easternmost map square any NPC source stands in, and everything
        // beyond it is the cache's dynamic/instance mirror space (houses, citadels, Dungeoneering floors).
        int easternmostSource = 0;
        for (Integer regionId : any) easternmostSource = Math.max(easternmostSource, regionId.intValue() >> 8);
        int emptyWithin = 0, emptyBeyond = 0, standableWithin = 0;
        for (int[] square : squares) {
            if (square[2] < STANDABLE_TILES) continue;
            if (square[0] <= easternmostSource) standableWithin++;
            if (square[3] == 1) continue;
            if (square[0] <= easternmostSource) emptyWithin++; else emptyBeyond++;
        }
        System.out.println("easternmost map square any NPC source stands in: " + easternmostSource
                + " (tile x " + (easternmostSource << 6) + ")");
        System.out.printf("  standable squares within that band: %d, of which empty: %d (%.1f%% of the band)%n",
                standableWithin, emptyWithin, emptyWithin * 100.0 / standableWithin);
        System.out.println("  standable squares east of it (dynamic/instance mirror space), all empty: " + emptyBeyond);

        // ---- the biggest empty standable areas, clustered (4-neighbour) and named from their scenery
        Set<Integer> emptyStandable = new HashSet<Integer>();
        for (int[] square : squares) if (square[2] >= STANDABLE_TILES && square[3] == 0) emptyStandable.add(Integer.valueOf((square[0] << 8) + square[1]));
        List<List<Integer>> clusters = new ArrayList<List<Integer>>();
        Set<Integer> seen = new HashSet<Integer>();
        for (Integer start : emptyStandable) {
            if (!seen.add(start)) continue;
            List<Integer> cluster = new ArrayList<Integer>();
            Deque<Integer> queue = new ArrayDeque<Integer>();
            queue.add(start);
            while (!queue.isEmpty()) {
                Integer current = queue.poll();
                cluster.add(current);
                int cx = current.intValue() >> 8, cy = current.intValue() & 255;
                for (int[] step : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    Integer next = Integer.valueOf(((cx + step[0]) << 8) + (cy + step[1]));
                    if (cx + step[0] < 0 || cx + step[0] > 255 || cy + step[1] < 0 || cy + step[1] > 255) continue;
                    if (emptyStandable.contains(next) && seen.add(next)) queue.add(next);
                }
            }
            clusters.add(cluster);
        }
        Collections.sort(clusters, new Comparator<List<Integer>>() {
            public int compare(List<Integer> a, List<Integer> b) { return b.size() - a.size(); }
        });
        System.out.println("empty standable squares: " + emptyStandable.size() + " in " + clusters.size() + " contiguous areas");
        PrintWriter out = args.length > 1 ? new PrintWriter(args[1], "ISO-8859-1") : new PrintWriter(new OutputStreamWriter(System.out));
        out.println("# rank\tsquares\ttileBox\tcommonestScenery");
        for (int i = 0; i < clusters.size(); i++) {
            List<Integer> cluster = clusters.get(i);
            int minX = 255, maxX = 0, minY = 255, maxY = 0;
            Map<Integer, Integer> scenery = new HashMap<Integer, Integer>();
            for (Integer square : cluster) {
                int cx = square.intValue() >> 8, cy = square.intValue() & 255;
                minX = Math.min(minX, cx); maxX = Math.max(maxX, cx); minY = Math.min(minY, cy); maxY = Math.max(maxY, cy);
                Map<Integer, Integer> own = sceneryBySquare.get(square);
                if (own == null) continue;
                for (Map.Entry<Integer, Integer> entry : own.entrySet()) {
                    Integer count = scenery.get(entry.getKey());
                    scenery.put(entry.getKey(), Integer.valueOf((count == null ? 0 : count.intValue()) + entry.getValue().intValue()));
                }
            }
            String box = "x " + (minX << 6) + ".." + ((maxX << 6) + 63) + ", y " + (minY << 6) + ".." + ((maxY << 6) + 63);
            out.println((i + 1) + "\t" + cluster.size() + "\t" + box + "\t" + topScenery(scenery, 4));
            if (i < 25) System.out.println("  #" + (i + 1) + " " + cluster.size() + " squares, " + box + " - " + topScenery(scenery, 4));
        }
        out.flush();
        if (args.length > 1) { out.close(); System.out.println("wrote " + args[1]); }
        System.exit(0);
    }

    /** The commonest named scenery of an area, which is the only name the cache itself can give it. */
    static String topScenery(Map<Integer, Integer> scenery, int limit) {
        List<Map.Entry<Integer, Integer>> sorted = new ArrayList<Map.Entry<Integer, Integer>>(scenery.entrySet());
        Collections.sort(sorted, new Comparator<Map.Entry<Integer, Integer>>() {
            public int compare(Map.Entry<Integer, Integer> a, Map.Entry<Integer, Integer> b) { return b.getValue().compareTo(a.getValue()); }
        });
        Map<String, Integer> named = new TreeMap<String, Integer>();
        List<String> order = new ArrayList<String>();
        for (Map.Entry<Integer, Integer> entry : sorted) {
            ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(entry.getKey().intValue());
            String name = definitions == null ? null : definitions.getName();
            if (name == null || name.isEmpty() || "null".equals(name)) continue;
            if (named.put(name, entry.getValue()) == null) order.add(name);
            if (order.size() >= limit) break;
        }
        StringBuilder text = new StringBuilder();
        for (String name : order) text.append(text.length() == 0 ? "" : ", ").append(name).append(' ').append(named.get(name));
        return text.length() == 0 ? "no named scenery" : text.toString();
    }
}

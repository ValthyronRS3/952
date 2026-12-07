package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

/**
 * Read-only sweep of placed 950 map objects whose definition carries a Mine option. Usage:
 *   Native950MiningRockMapProbe <950-flat-cache-directory> <output-tsv>
 * Reports, per object name: object ids, placed shapes (type), count and up to six sample tiles.
 * No account, listener or authentication; the isolated world is used only to decode regions.
 */
public final class Native950MiningRockMapProbe {
    private static final class Row { int count; final TreeMap<String, Integer> idsShapes = new TreeMap<>(); final List<String> samples = new ArrayList<>(); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        TreeMap<String, Row> rows = new TreeMap<>();
        int[] regionsLoaded = {0};
        world.execute(() -> {
            List<int[]> sweeps = new ArrayList<>();
            if (args.length > 2) {
                // Optional explicit sweeps: minX maxX minY maxY quadruples after the output path.
                for (int i = 2; i + 3 < args.length; i += 4)
                    sweeps.add(new int[]{Integer.parseInt(args[i]), Integer.parseInt(args[i + 1]), Integer.parseInt(args[i + 2]), Integer.parseInt(args[i + 3])});
            } else {
                sweeps.add(new int[]{2100, 3700, 2700, 4100});   // mainland incl. Prifddinas, Wilderness, Morytania, desert, Karamja
                sweeps.add(new int[]{2100, 3800, 9000, 10100});  // underground mines and resource dungeons
                sweeps.add(new int[]{2800, 3000, 4700, 4900});   // rune essence mine
                sweeps.add(new int[]{3600, 3800, 5000, 5200});   // living rock caverns
                sweeps.add(new int[]{5200, 5700, 2100, 2500});   // Anachronia
                sweeps.add(new int[]{1600, 2000, 5200, 5600});   // Menaphos / Sophanem region block (worker district)
            }
            java.util.TreeSet<Integer> regionIds = new java.util.TreeSet<>();
            for (int[] s : sweeps) for (int x = s[0]; x <= s[1]; x += 64) for (int y = s[2]; y <= s[3]; y += 64) regionIds.add(((x >> 6) << 8) | (y >> 6));
            for (int regionId : regionIds) {
                Map<Short, WorldObject> objects;
                try { objects = World.getRegion(regionId, true).getObjects(); } catch (RuntimeException invalid) { continue; }
                regionsLoaded[0]++;
                if (objects == null) continue;
                for (WorldObject object : objects.values()) {
                    ObjectDefinitions d;
                    try { d = object.getDefinitions(); } catch (RuntimeException invalid) { continue; }
                    if (d == null || !d.loaded || d.options == null) continue;
                    boolean mine = false;
                    for (String o : d.options) mine |= o != null && o.equalsIgnoreCase("Mine");
                    if (!mine) continue;
                    Row row = rows.computeIfAbsent(d.name, k -> new Row());
                    row.count++;
                    String key = object.getId() + "/shape" + object.getType();
                    row.idsShapes.merge(key, 1, Integer::sum);
                    if (row.samples.size() < 6) row.samples.add(object.getId() + "@" + object.getX() + "," + object.getY() + "," + object.getPlane() + "/t" + object.getType());
                }
            }
            return null;
        }).get(900, TimeUnit.SECONDS);
        List<String> lines = new ArrayList<>();
        lines.add("# regions loaded: " + regionsLoaded[0]);
        lines.add("name\tplaced\tid/shape=count\tsamples");
        for (Map.Entry<String, Row> e : rows.entrySet())
            lines.add(e.getKey() + "\t" + e.getValue().count + "\t" + e.getValue().idsShapes + "\t" + e.getValue().samples);
        Files.write(Paths.get(args[1]), lines, StandardCharsets.UTF_8);
        System.out.println("PASS: " + regionsLoaded[0] + " regions, " + rows.size() + " mineable object names");
        System.exit(0);
    }
}

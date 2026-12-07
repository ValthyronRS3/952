package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stream r6-vitals: read-only cache evidence for the audit.
 * <ol>
 * <li>Death NPC identities 8867 (office) and 30288 (City of Um): name, size, options, SHA-256.</li>
 * <li>The wiki Lumbridge respawn point 3221,3219 (Spawning) and its 5x5 neighbourhood: floor and
 *     melee footprint clearance on the 950 map.</li>
 * <li>Every placed "Wilderness wall"/ditch loc on the surface band y 3505..3540: id, tile, size,
 *     so the native bounds use the cache's own wall row.</li>
 * <li>What the legacy Wilderness boxes that are NOT the surface actually contain on this map.</li>
 * <li>Item identities the vitals code and its acceptance depend on.</li>
 * </ol>
 * Usage: VitalsCacheProbe &lt;950-flat-cache&gt;
 */
public final class VitalsCacheProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("=== 1. Death NPCs");
        for (int id : new int[] {8867, 30288}) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
            System.out.println(id + "\t" + d.name + "\tsize=" + d.size + "\toptions=" + Arrays.toString(d.menuOptions)
                    + "\ttransformTo=" + Arrays.toString(d.transformTo) + "\tsha256=" + sha(raw));
        }

        System.out.println("=== 2. Lumbridge respawn 3221,3219 (wiki Spawning) and neighbours; F=floor free, C=melee footprint clear");
        World.getRegion(new WorldTile(3221, 3219, 0).getRegionId(), true);
        for (int y = 3222; y >= 3216; y--) {
            StringBuilder row = new StringBuilder(y + ": ");
            for (int x = 3218; x <= 3224; x++) {
                boolean floor = World.isFloorFree(0, x, y);
                boolean clear = Native950MeleeReach.clearFootprint(new WorldTile(x, y, 0), 1);
                row.append(x).append(floor ? "F" : "-").append(clear ? "C " : "- ");
            }
            System.out.println(row);
        }
        System.out.println("old RESPAWN 3217,3258 floor=" + floorAt(3217, 3258));

        System.out.println("=== 3. Wilderness wall / ditch placements on the surface band");
        Map<Integer, int[]> byId = new TreeMap<>();
        Map<Integer, String> nameOf = new TreeMap<>();
        int placements = 0;
        for (int rx = 2944 >> 6; rx <= 3391 >> 6; rx++) {
            for (int ry = 3505 >> 6; ry <= 3540 >> 6; ry++) {
                Region region = World.getRegion((rx << 8) | ry, true);
                for (WorldObject o : region.getAllObjects()) {
                    if (o == null || o.getPlane() != 0 || o.getY() < 3505 || o.getY() > 3540) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    String name = d == null ? null : d.name;
                    boolean wall = name != null && (name.equalsIgnoreCase("Wilderness wall") || name.toLowerCase().contains("wilderness ditch")
                            || name.equalsIgnoreCase("Ditch"));
                    if (!wall) continue;
                    placements++;
                    nameOf.put(o.getId(), name + " opts=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY);
                    int[] s = byId.get(o.getId());
                    if (s == null) byId.put(o.getId(), s = new int[] {Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, 0});
                    s[0] = Math.min(s[0], o.getX()); s[1] = Math.max(s[1], o.getX());
                    s[2] = Math.min(s[2], o.getY()); s[3] = Math.max(s[3], o.getY()); s[4]++;
                }
            }
        }
        for (Map.Entry<Integer, int[]> e : byId.entrySet()) {
            int[] s = e.getValue();
            System.out.println(e.getKey() + "\t" + nameOf.get(e.getKey()) + "\tcount=" + s[4] + "\tx " + s[0] + ".." + s[1] + "\ty " + s[2] + ".." + s[3]);
        }
        System.out.println("wall/ditch placements=" + placements);
        // Per-column northernmost wall tile, sampled every 16 x, with the footprint of multi-tile locs.
        StringBuilder north = new StringBuilder("northernmost wall/ditch tile by x (every 16): ");
        for (int x = 2944; x <= 3391; x += 16) {
            int top = -1;
            for (int y = 3505; y <= 3540; y++)
                for (WorldObject o : World.getRegion(new WorldTile(x, y, 0).getRegionId(), true).getAllObjects()) {
                    if (o == null || o.getPlane() != 0 || !byId.containsKey(o.getId())) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    int sx = (o.getRotation() & 1) == 0 ? d.sizeX : d.sizeY, sy = (o.getRotation() & 1) == 0 ? d.sizeY : d.sizeX;
                    if (x >= o.getX() && x < o.getX() + sx) top = Math.max(top, o.getY() + sy - 1);
                }
            north.append(x).append(':').append(top).append(' ');
        }
        System.out.println(north);

        System.out.println("=== 4. Legacy non-surface Wilderness boxes: object name histogram");
        box("legacy box A 3011-3132 x 10052-10175", 3011, 3132, 10052, 10175);
        box("legacy box B 2756-2875 x 5512-5627", 2756, 2875, 5512, 5627);
        box("legacy box C 3012-3059 x 10303-10351", 3012, 3059, 10303, 10351);
        box("legacy strip 3264-3279 x 3279-3524 (east of Varrock)", 3264, 3279, 3279, 3524);

        System.out.println("=== 5. Items");
        for (int id : new int[] {1265, 590, 1127, 1079, 1163, 1185, 1201, 1303, 1307, 203, 201, 995, 11133, 9768, 9769, 9770})
            System.out.println(id + "\t" + ItemDefinitions.getItemDefinitions(id).getName() + "\tvalue=" + ItemDefinitions.getItemDefinitions(id).getValue());
    }

    private static boolean floorAt(int x, int y) {
        World.getRegion(new WorldTile(x, y, 0).getRegionId(), true);
        return World.isFloorFree(0, x, y);
    }

    private static void box(String label, int x0, int x1, int y0, int y1) {
        Map<String, Integer> names = new TreeMap<>();
        int total = 0;
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++)
            for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) {
                Region region = World.getRegion((rx << 8) | ry, true);
                for (WorldObject o : region.getAllObjects()) {
                    if (o == null || o.getX() < x0 || o.getX() > x1 || o.getY() < y0 || o.getY() > y1) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    String name = d == null || d.name == null ? "null" : d.name;
                    if ("null".equals(name)) continue;
                    total++;
                    names.merge(name, 1, Integer::sum);
                }
            }
        StringBuilder top = new StringBuilder();
        names.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(25)
                .forEach(e -> top.append(e.getKey()).append('=').append(e.getValue()).append("; "));
        System.out.println(label + ": named objects=" + total + " :: " + top);
    }

    private static String sha(byte[] raw) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 hunter (copy of Native950HunterTrackGraphProbe for plane 1 / 4-entry track multilocs): infers the penguin-tracking graph of one hunter area from the real 950 scene.
 * Nodes = placed hiding spots (Burrow/Hole [Inspect], Plant/Jungle plant/Cactus/Rockslide/Tunnel/Hollow log [Inspect],
 * Bush/Snow drift/Disturbed sand [Search, Attack]). Edges = the varbit-driven track multilocs (transforms into the
 * track models 19484-19491): each varbit's tiles are one trail segment; its two end spots are the spots nearest the
 * segment's two extreme tiles. Args: cache x0,y0,x1,y1,label ...
 */
public class Native950HunterSkills15PenguinTrackProbe {
    /** SKILLS15 hunter: the Penguin Hunter area's track multilocs are 4-entry ([-1, a, b, -1]: values 1 and 2 draw tracks). */
    static boolean trackLoc(ObjectDefinitions d) {
        if (d.transforms == null || d.configFileId < 0) return false;
        int[] t = d.transforms;
        return t.length == 4 && t[0] == -1 && t[1] != -1 && t[2] != -1 && t[3] == -1;
    }
    static boolean spot(ObjectDefinitions d) {
        if (d.options == null || d.name == null) return false;
        String n = d.name;
        if (n.equals("Rabbit burrow")) return false;
        for (String o : d.options) if ("Inspect".equals(o) || "Attack".equals(o)) return true;
        return false;
    }
    static final int PLANE = 1;
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> {
            for (int i = 1; i < a.length; i++) {
                String[] p = a[i].split(",");
                int x0 = Integer.parseInt(p[0]), y0 = Integer.parseInt(p[1]), x1 = Integer.parseInt(p[2]), y1 = Integer.parseInt(p[3]);
                System.out.println("=== AREA " + p[4] + " " + x0 + "," + y0 + " - " + x1 + "," + y1);
                List<WorldObject> spots = new ArrayList<>();
                Map<Integer, List<WorldObject>> tracks = new TreeMap<>();
                Set<Integer> regions = new LinkedHashSet<>();
                for (int x = x0; x <= x1 + 63; x += 64) for (int y = y0; y <= y1 + 63; y += 64)
                    regions.add(((Math.min(x, x1) >> 6) << 8) + (Math.min(y, y1) >> 6));
                for (int region : regions) {
                    Region r = World.getRegion(region, true);
                    if (r.getAllObjects() == null) continue;
                    for (WorldObject o : r.getAllObjects()) {
                        if (o.getX() < x0 || o.getX() > x1 || o.getY() < y0 || o.getY() > y1 || o.getPlane() != PLANE) continue;
                        ObjectDefinitions d = o.getDefinitions();
                        if (trackLoc(d)) tracks.computeIfAbsent(d.configFileId, k -> new ArrayList<>()).add(o);
                        else if (spot(d)) spots.add(o);
                    }
                }
                spots.sort(Comparator.comparingInt((WorldObject o) -> o.getX()).thenComparingInt(WorldObject::getY));
                for (WorldObject s : spots)
                    System.out.println("SPOT\t" + s.getId() + "\t" + s.getDefinitions().name + "\t" + s.getX() + "\t" + s.getY() + "\t"
                            + Arrays.toString(s.getDefinitions().options) + "\tsize=" + s.getDefinitions().sizeX + "x" + s.getDefinitions().sizeY + "\trot=" + s.getRotation());
                for (Map.Entry<Integer, List<WorldObject>> e : tracks.entrySet()) {
                    List<WorldObject> t = e.getValue();
                    WorldObject ea = null, eb = null; double best = -1;
                    for (WorldObject u : t) for (WorldObject v : t) {
                        double dd = Math.hypot(u.getX() - v.getX(), u.getY() - v.getY());
                        if (dd > best) { best = dd; ea = u; eb = v; }
                    }
                    WorldObject sa = nearest(spots, ea, null), sb = nearest(spots, eb, sa);
                    StringBuilder tiles = new StringBuilder();
                    for (WorldObject u : t) tiles.append(u.getX()).append(',').append(u.getY()).append(' ');
                    System.out.println("EDGE\tvarbit=" + e.getKey() + "\t" + desc(sa) + " d=" + dist(sa, ea) + "\t->\t" + desc(sb) + " d=" + dist(sb, eb)
                            + "\ttiles=" + tiles.toString().trim());
                }
            }
            return null;
        }).get(900, TimeUnit.SECONDS);
        System.exit(0);
    }
    static String desc(WorldObject s) { return s == null ? "none" : s.getId() + "@" + s.getX() + "," + s.getY(); }
    static double dist(WorldObject s, WorldObject t) {
        if (s == null || t == null) return 99;
        int sx = s.getDefinitions().sizeX, sy = s.getDefinitions().sizeY;
        if ((s.getRotation() & 1) == 1) { int q = sx; sx = sy; sy = q; }
        int dx = Math.max(0, Math.max(s.getX() - t.getX(), t.getX() - (s.getX() + sx - 1)));
        int dy = Math.max(0, Math.max(s.getY() - t.getY(), t.getY() - (s.getY() + sy - 1)));
        return Math.round(Math.hypot(dx, dy) * 10) / 10.0;
    }
    static WorldObject nearest(List<WorldObject> spots, WorldObject t, WorldObject not) {
        WorldObject best = null; double bd = 1e9;
        for (WorldObject s : spots) { if (s == not) continue; double d = dist(s, t); if (d < bd) { bd = d; best = s; } }
        return best;
    }
}

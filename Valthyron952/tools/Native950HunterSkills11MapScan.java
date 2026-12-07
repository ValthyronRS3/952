package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11 hunter: lists the real 950 scene objects in the hunter areas whose menu publishes a hunting verb
 * (Inspect/Search/Flush/Trap/Jump/Attack/Follow/Noose/Investigate) or whose name is in the args filter.
 * Args: cache cx,cy,radius ... [name=Word]
 */
public class Native950HunterSkills11MapScan {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        final Set<String> verbs = new HashSet<>(Arrays.asList("inspect", "search", "flush", "trap", "jump", "attack", "follow", "noose", "investigate", "tease"));
        final List<String> names = new ArrayList<>();
        final List<int[]> centres = new ArrayList<>();
        final int[] idLo = {-1}, idHi = {-1};
        for (int i = 1; i < a.length; i++) {
            if (a[i].equals("multiloc")) idLo[0] = -2;
            else if (a[i].startsWith("ids=")) { String[] r = a[i].substring(4).split("-"); idLo[0] = Integer.parseInt(r[0]); idHi[0] = Integer.parseInt(r[1]); }
            else if (a[i].startsWith("name=")) names.add(a[i].substring(5).toLowerCase(Locale.ROOT));
            else { String[] p = a[i].split(","); centres.add(new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}); }
        }
        Native950World.getInstance().execute(() -> {
            for (int[] c : centres) {
                int cx = c[0], cy = c[1], rad = c[2];
                System.out.println("--- around " + cx + "," + cy + " r" + rad + " ---");
                Set<Integer> regions = new LinkedHashSet<>();
                for (int x = cx - rad; x <= cx + rad + 63; x += 64) for (int y = cy - rad; y <= cy + rad + 63; y += 64)
                    regions.add(((Math.min(x, cx + rad) >> 6) << 8) + (Math.min(y, cy + rad) >> 6));
                Map<String, Integer> counts = new TreeMap<>();
                for (int region : regions) {
                    Region r = World.getRegion(region, true);
                    List<WorldObject> objects = r.getAllObjects();
                    if (objects == null) continue;
                    for (WorldObject o : objects) {
                        if (Math.abs(o.getX() - cx) > rad || Math.abs(o.getY() - cy) > rad) continue;
                        String name = String.valueOf(o.getDefinitions().name);
                        String[] ops = o.getDefinitions().options;
                        boolean hit = false;
                        for (String n : names) if (name.toLowerCase(Locale.ROOT).contains(n)) hit = true;
                        if (ops != null) for (String op : ops) if (op != null && verbs.contains(op.toLowerCase(Locale.ROOT))) hit = true;
                        if (o.getId() >= idLo[0] && o.getId() <= idHi[0]) hit = true;
                        if (idLo[0] == -2 && o.getDefinitions().transforms != null) hit = true;
                        if (!hit) continue;
                        System.out.println("  " + o.getId() + " '" + name + "' " + Arrays.toString(ops) + " varbit=" + o.getDefinitions().configFileId
                                + " varp=" + o.getDefinitions().configId + " tf=" + Arrays.toString(o.getDefinitions().transforms)
                                + " at " + o.getX() + "," + o.getY() + "," + o.getPlane() + " type=" + o.getType() + " rot=" + o.getRotation());
                        counts.merge(o.getId() + " " + name, 1, Integer::sum);
                    }
                }
                System.out.println("  counts " + counts);
            }
            return null;
        }).get(900, TimeUnit.SECONDS);
        System.exit(0);
    }
}

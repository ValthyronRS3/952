import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.Region;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.*;

/**
 * Which frame does the 950 cache agree with for the Anachronia pins: the raw wiki coordinates, or
 * the (+1536,-1920) shift Native950ModernAreas uses? Same exact-object test MapFrameProbe runs,
 * restricted to the two boxes.
 */
public final class AnachroniaFrameProbe {
    static final int[] WIKI = {3600, 4250, 3950, 4550};
    static final int[] REAL = {5150, 5780, 2050, 2600};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<int[]> wiki = new ArrayList<int[]>(), real = new ArrayList<int[]>();
        BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[1]), "UTF-8"));
        for (String line; (line = in.readLine()) != null; ) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] c = line.split("\t");
            if (c.length != 5) continue;
            int id = Integer.parseInt(c[1]), x = Integer.parseInt(c[2]), y = Integer.parseInt(c[3]), p = Integer.parseInt(c[4]);
            if (p < 0 || p > 3 || x < 1 || y < 1 || x > 16383 || y > 16383) continue;
            if (x >= WIKI[0] && x <= WIKI[1] && y >= WIKI[2] && y <= WIKI[3]) wiki.add(new int[]{id, x, y, p});
            if (x >= REAL[0] && x <= REAL[1] && y >= REAL[2] && y <= REAL[3]) real.add(new int[]{id, x, y, p});
        }
        in.close();
        score("wiki-frame box (raw pin coordinates)", wiki, 0, 0);
        score("wiki-frame pins SHIFTED by (+1536,-1920)", wiki, 1536, -1920);
        score("real-frame box (raw pin coordinates)", real, 0, 0);
    }

    static void score(String label, List<int[]> pins, int dx, int dy) {
        int square = 0, exactHit = 0, tileHit = 0;
        Map<Integer, Set<String>> cacheExact = new HashMap<Integer, Set<String>>();
        Map<Integer, Set<String>> cacheTile = new HashMap<Integer, Set<String>>();
        for (int[] pin : pins) {
            int x = pin[1] + dx, y = pin[2] + dy, p = pin[3];
            int archive = Utils.getMapArchiveId(x >> 6, y >> 6);
            if (archive < 0 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            square++;
            int region = ((x >> 6) << 8) + (y >> 6);
            if (!cacheExact.containsKey(region)) {
                Set<String> e = new HashSet<String>(), t = new HashSet<String>();
                try {
                    Region decoded = World.getRegion(region, true);
                    for (WorldObject o : decoded.getObjects().values()) {
                        e.add(o.getId() + ":" + o.getX() + ":" + o.getY() + ":" + o.getPlane());
                        t.add(o.getX() + ":" + o.getY() + ":" + o.getPlane());
                    }
                } catch (Throwable ignored) { }
                World.getRegions().remove(Integer.valueOf(region));
                cacheExact.put(region, e);
                cacheTile.put(region, t);
            }
            if (cacheExact.get(region).contains(pin[0] + ":" + x + ":" + y + ":" + p)) exactHit++;
            if (cacheTile.get(region).contains(x + ":" + y + ":" + p)) tileHit++;
        }
        System.out.printf("%-44s pins=%d onMapSquare=%d exactObjectHit=%d (%.1f%%) someObjectOnTile=%d%n",
                label, pins.size(), square, exactHit, pins.isEmpty() ? 0.0 : exactHit * 100.0 / pins.size(), tileHit);
    }
}

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Which coordinate frame does the wiki's Havenhythe map use, and does this 950 cache hold those map
 * squares under it? The same exact-object test MapFrameProbe / AnachroniaFrameProbe run, over the
 * 512x512 wiki canvas x 4096..4607 / y 3072..3583 that the npcwiki stream measured as "no map square
 * in this cache".
 *
 * args: cache, tools/npcwiki/object-pins-950.tsv, tools/npcwiki/harvest-950.tsv,
 *       resources/native950/havenhythe-npcs-950.tsv
 */
public final class HavenhytheFrameProbe {
    static final int X0 = 4096, X1 = 4607, Y0 = 3072, Y1 = 3583;

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));

        // ---- 1. does the cache hold ANY map square inside the raw wiki canvas?
        int squares = 0, present = 0;
        StringBuilder found = new StringBuilder();
        for (int sx = X0 >> 6; sx <= X1 >> 6; sx++)
            for (int sy = Y0 >> 6; sy <= Y1 >> 6; sy++) {
                squares++;
                int archive = Utils.getMapArchiveId(sx, sy);
                if (archive >= 0 && Cache.STORE.getIndexes()[5].fileExists(archive, 0)) {
                    present++;
                    if (found.length() < 300) found.append(' ').append(sx).append(',').append(sy);
                }
            }
        System.out.println("raw wiki canvas x " + X0 + ".." + X1 + " y " + Y0 + ".." + Y1
                + ": map squares present " + present + " of " + squares + (found.length() == 0 ? "" : " ->" + found));

        // ---- 2. offset voted by NPC pins that BOTH harvests name (wiki canvas vs the shipped real-frame table)
        Map<Integer, List<int[]>> shipped = new HashMap<Integer, List<int[]>>();
        BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[3]), "ISO-8859-1"));
        for (String line; (line = in.readLine()) != null; ) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] c = line.split("\t");
            if (c.length < 4) continue;
            int id = Integer.parseInt(c[0].trim());
            List<int[]> list = shipped.get(Integer.valueOf(id));
            if (list == null) shipped.put(Integer.valueOf(id), list = new ArrayList<int[]>());
            list.add(new int[]{Integer.parseInt(c[1].trim()), Integer.parseInt(c[2].trim()), Integer.parseInt(c[3].trim())});
        }
        in.close();
        Map<String, Integer> votes = new TreeMap<String, Integer>();
        int canvasNpcPins = 0, paired = 0;
        in = new BufferedReader(new InputStreamReader(new FileInputStream(args[2]), "ISO-8859-1"));
        for (String line; (line = in.readLine()) != null; ) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] c = line.split("\t");
            if (c.length < 5) continue;
            int id = Integer.parseInt(c[1].trim()), x = Integer.parseInt(c[2].trim()), y = Integer.parseInt(c[3].trim()), p = Integer.parseInt(c[4].trim());
            if (x < X0 || x > X1 || y < Y0 || y > Y1) continue;
            canvasNpcPins++;
            List<int[]> list = shipped.get(Integer.valueOf(id));
            if (list == null || list.isEmpty()) continue;
            paired++;
            Set<String> once = new HashSet<String>();
            for (int[] s : list) {
                if (s[2] != p) continue;
                String key = (s[0] - x) + "," + (s[1] - y);
                if (!once.add(key)) continue;
                Integer n = votes.get(key);
                votes.put(key, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
            }
        }
        in.close();
        List<Map.Entry<String, Integer>> sorted = new ArrayList<Map.Entry<String, Integer>>(votes.entrySet());
        Collections.sort(sorted, new Comparator<Map.Entry<String, Integer>>() {
            public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) { return b.getValue().compareTo(a.getValue()); }
        });
        System.out.println("NPC pins on the wiki canvas: " + canvasNpcPins + ", of which " + paired
                + " name an id the shipped havenhythe table also places");
        System.out.println("top offset votes (shipped tile - wiki pin tile):");
        for (int i = 0; i < sorted.size() && i < 6; i++)
            System.out.println("   (" + sorted.get(i).getKey() + ") votes=" + sorted.get(i).getValue());
        String best = sorted.isEmpty() ? "0,0" : sorted.get(0).getKey();

        // ---- 3. the cache's own scenery: exact-object test, raw vs shifted, with a neighbourhood sweep
        List<int[]> pins = new ArrayList<int[]>();
        in = new BufferedReader(new InputStreamReader(new FileInputStream(args[1]), "ISO-8859-1"));
        for (String line; (line = in.readLine()) != null; ) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] c = line.split("\t");
            if (c.length != 5) continue;
            int id = Integer.parseInt(c[1]), x = Integer.parseInt(c[2]), y = Integer.parseInt(c[3]), p = Integer.parseInt(c[4]);
            if (p < 0 || p > 3 || x < X0 || x > X1 || y < Y0 || y > Y1) continue;
            pins.add(new int[]{id, x, y, p});
        }
        in.close();
        System.out.println("object pins on the wiki canvas: " + pins.size());
        score("raw wiki coordinates", pins, 0, 0);
        int bx = Integer.parseInt(best.substring(0, best.indexOf(','))), by = Integer.parseInt(best.substring(best.indexOf(',') + 1));
        for (int dx = bx - 128; dx <= bx + 128; dx += 64)
            for (int dy = by - 128; dy <= by + 128; dy += 64)
                score("shifted by (" + dx + "," + dy + ")" + (dx == bx && dy == by ? " <- voted" : ""), pins, dx, dy);
    }

    static final Map<Integer, Set<String>> EXACT = new HashMap<Integer, Set<String>>();
    static final Map<Integer, Set<String>> TILE = new HashMap<Integer, Set<String>>();

    static void score(String label, List<int[]> pins, int dx, int dy) {
        int square = 0, exactHit = 0, tileHit = 0;
        for (int[] pin : pins) {
            int x = pin[1] + dx, y = pin[2] + dy, p = pin[3];
            if (x < 1 || y < 1 || x > 16383 || y > 16383) continue;
            int archive = Utils.getMapArchiveId(x >> 6, y >> 6);
            if (archive < 0 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            square++;
            int region = ((x >> 6) << 8) + (y >> 6);
            Integer key = Integer.valueOf(region);
            if (!EXACT.containsKey(key)) {
                Set<String> e = new HashSet<String>(), t = new HashSet<String>();
                try {
                    Region decoded = World.getRegion(region, true);
                    for (WorldObject o : decoded.getObjects().values()) {
                        e.add(o.getId() + ":" + o.getX() + ":" + o.getY() + ":" + o.getPlane());
                        t.add(o.getX() + ":" + o.getY() + ":" + o.getPlane());
                    }
                } catch (Throwable ignored) { }
                World.getRegions().remove(key);
                EXACT.put(key, e);
                TILE.put(key, t);
            }
            if (EXACT.get(key).contains(pin[0] + ":" + x + ":" + y + ":" + p)) exactHit++;
            if (TILE.get(key).contains(x + ":" + y + ":" + p)) tileHit++;
        }
        System.out.printf("%-42s pins=%d onMapSquare=%d exactObjectHit=%d (%.1f%%) someObjectOnTile=%d%n",
                label, pins.size(), square, exactHit, pins.isEmpty() ? 0.0 : exactHit * 100.0 / pins.size(), tileHit);
    }
}

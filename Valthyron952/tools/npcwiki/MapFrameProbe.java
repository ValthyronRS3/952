import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Decides, per RuneScape Wiki map id, whether that map's pins carry <b>real world tiles</b>.
 *
 * <p>The wiki draws every pin on a named map surface, and most of those surfaces use the game's
 * own coordinates - the shipped Taverley Dungeon rows land exactly on map id 17's pins, God Wars
 * on 15's. At least one does not: {@code tools/npcplace/ModernAreaTableGenerator.java} records
 * {@code real = wiki + (1536,-1920)} for Anachronia. A pin whose frame is unproven must never be
 * placed, because a wrong-frame tile can still be a perfectly legal walkable tile somewhere else.
 *
 * <p>This probe settles the question with evidence from the cache instead of from another wiki
 * page: the same {@code coordinates} bucket publishes <b>scenery</b> pins, {@code Object ID: n} at
 * a tile, and the installed 950 cache knows exactly which object stands on which tile. If a map
 * id's object pins land on that object in this cache, its coordinates are this game's coordinates.
 *
 * <p>Usage: {@code MapFrameProbe <cache> <object-pins.tsv> <out.tsv>} where each input line is
 * {@code mapid<TAB>objectId<TAB>x<TAB>y<TAB>plane}.
 */
public final class MapFrameProbe {

    static final class Pin {
        String mapid;
        int objectId, x, y, plane;
        int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<Pin> pins = new ArrayList<Pin>();
        BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[1]), "UTF-8"));
        for (String line; (line = in.readLine()) != null; ) {
            line = line.trim();
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] cell = line.split("\t");
            if (cell.length != 5) continue;
            Pin pin = new Pin();
            pin.mapid = cell[0];
            pin.objectId = Integer.parseInt(cell[1]);
            pin.x = Integer.parseInt(cell[2]);
            pin.y = Integer.parseInt(cell[3]);
            pin.plane = Integer.parseInt(cell[4]);
            if (pin.plane < 0 || pin.plane > 3 || pin.x < 1 || pin.y < 1
                    || pin.x > 16383 || pin.y > 16383) continue;
            pins.add(pin);
        }
        in.close();
        System.out.println("object pins read: " + pins.size());

        // One region is decoded once, for every pin that names it, and then forgotten: decoding the
        // whole world twice would cost more memory than this machine has.
        Collections.sort(pins, new Comparator<Pin>() {
            public int compare(Pin a, Pin b) { return Integer.compare(a.regionId(), b.regionId()); }
        });
        Map<String, int[]> tally = new TreeMap<String, int[]>();   // mapid -> {pins, squareExists, exactHit, tileHit}
        int region = -1;
        Set<String> exact = new HashSet<String>();
        Set<String> anyTile = new HashSet<String>();
        boolean loaded = false;
        for (Pin pin : pins) {
            int[] counts = tally.get(pin.mapid);
            if (counts == null) tally.put(pin.mapid, counts = new int[4]);
            counts[0]++;
            int archive = Utils.getMapArchiveId(pin.x >> 6, pin.y >> 6);
            if (archive < 0 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            counts[1]++;
            if (pin.regionId() != region) {
                region = pin.regionId();
                exact.clear();
                anyTile.clear();
                loaded = false;
                try {
                    Region decoded = World.getRegion(region, true);
                    for (WorldObject object : decoded.getObjects().values()) {
                        exact.add(object.getId() + ":" + object.getX() + ":" + object.getY()
                                + ":" + object.getPlane());
                        anyTile.add(object.getX() + ":" + object.getY() + ":" + object.getPlane());
                    }
                    loaded = true;
                } catch (Throwable absent) {
                    loaded = false;
                }
                World.getRegions().remove(Integer.valueOf(region));
            }
            if (!loaded) continue;
            if (exact.contains(pin.objectId + ":" + pin.x + ":" + pin.y + ":" + pin.plane)) counts[2]++;
            if (anyTile.contains(pin.x + ":" + pin.y + ":" + pin.plane)) counts[3]++;
        }

        PrintWriter out = new PrintWriter(new OutputStreamWriter(
                new java.io.FileOutputStream(args[2]), "UTF-8"));
        out.print("# mapid\tobjectPins\tonAMapSquare\texactObjectHit\tsomeObjectOnTile\texactPct");
        out.print((char) 10);
        List<Map.Entry<String, int[]>> ordered = new ArrayList<Map.Entry<String, int[]>>(tally.entrySet());
        Collections.sort(ordered, new Comparator<Map.Entry<String, int[]>>() {
            public int compare(Map.Entry<String, int[]> a, Map.Entry<String, int[]> b) {
                return Integer.compare(b.getValue()[0], a.getValue()[0]);
            }
        });
        for (Map.Entry<String, int[]> entry : ordered) {
            int[] c = entry.getValue();
            String line = entry.getKey() + "\t" + c[0] + "\t" + c[1] + "\t" + c[2] + "\t" + c[3]
                    + "\t" + (c[0] == 0 ? "0.0" : String.format("%.1f", c[2] * 100.0 / c[0]));
            out.print(line);
            out.print((char) 10);
            if (c[0] >= 5) System.out.println("  " + line);
        }
        out.close();
        System.out.println("wrote " + args[2]);
    }
}

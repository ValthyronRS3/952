import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.network.io.InputStream;
import com.rs.utils.Utils;

import java.nio.file.Paths;

/**
 * Death Plateau: terrain-aware walkability map. ' ' = no floor (void), '#' = blocked, '.' = walkable, letters = objects with options.
 * args: cache x0 y0 x1 y1 plane
 */
public final class DpTerrainProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int x0 = Integer.parseInt(a[1]), y0 = Integer.parseInt(a[2]), x1 = Integer.parseInt(a[3]), y1 = Integer.parseInt(a[4]), plane = Integer.parseInt(a[5]);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) {
                WorldTile t = new WorldTile(x, y, plane);
                World.getRegion(t.getRegionId(), true);
                boolean floor = floor(x, y, plane);
                char c = !floor ? ' ' : World.isFloorFree(plane, x, y, 1) ? '.' : '#';
                WorldObject[] all = World.getRegion(t.getRegionId()).getAllObjects(plane, x & 63, y & 63);
                if (all != null) for (WorldObject o : all) if (o != null && o.getDefinitions().options != null && o.getDefinitions().options[0] != null && !"null".equals(o.getDefinitions().options[0])) c = 'O';
                row.append(c);
            }
            System.out.println(row);
        }
        System.exit(0);
    }
    static java.util.Map<Integer, int[][][]> cache = new java.util.HashMap<>();
    static boolean floor(int x, int y, int plane) {
        int region = new WorldTile(x, y, 0).getRegionId();
        int[][][] f = cache.get(region);
        if (f == null) {
            f = new int[4][64][64];
            int archive = Utils.getMapArchiveId(region >> 8, region & 255);
            byte[] data = Cache.STORE.getIndexes()[5].getFile(archive, 3);
            if (data != null) {
                InputStream s = new InputStream(data, true);
                s.readInt(); s.readUnsignedByte();
                for (int p = 0; p < 4; p++) for (int xx = 0; xx < 64; xx++) for (int yy = 0; yy < 64; yy++) {
                    int v = s.readUnsignedByte();
                    int bits = 0;
                    if ((v & 1) != 0) { s.readUnsignedByte(); int ov = s.readUnsignedSmart(); if (ov != 0) bits |= 1; }
                    if ((v & 2) != 0) s.readByte();
                    if ((v & 4) != 0) { int un = s.readUnsignedSmart(); if (un != 0) bits |= 4; }
                    if ((v & 8) != 0) s.readUnsignedShort();
                    f[p][xx][yy] = bits;
                }
            }
            cache.put(region, f);
        }
        return f[plane][x & 63][y & 63] != 0;
    }
}

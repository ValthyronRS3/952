import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.ByteBuffer;
import java.nio.file.Paths;

/** Per-square environment dump (the MapEnvProbe layout): args cache x0 y0 x1 y1 in tiles, or "all". */
public final class EnvGridProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index maps = Cache.STORE.getIndexes()[5];
        int x0, y0, x1, y1;
        if (args[1].equals("all")) { x0 = 0; y0 = 0; x1 = 127 * 64; y1 = 255 * 64; }
        else { x0 = Integer.parseInt(args[1]); y0 = Integer.parseInt(args[2]); x1 = Integer.parseInt(args[3]); y1 = Integer.parseInt(args[4]); }
        for (int sy = y0 >> 6; sy <= y1 >> 6; sy++) {
            for (int sx = x0 >> 6; sx <= x1 >> 6; sx++) {
                int a = sx | (sy << 7);
                if (a > maps.getLastArchiveId()) continue;
                byte[] d;
                try { d = maps.getFile(a, 6); } catch (Throwable t) { continue; }
                if (d == null || d.length != 227) { if (d != null) System.out.println(sx + "," + sy + " len " + d.length); continue; }
                ByteBuffer b = ByteBuffer.wrap(d);
                int sun = b.getInt(0), fog = b.getInt(28), fogDepth = b.getShort(32) & 0xffff;
                int sky = b.getShort(194), tex = b.getShort(196), lut0 = b.getShort(199), lut1 = b.getShort(205);
                float w0 = b.getFloat(201), w1 = b.getFloat(207);
                System.out.printf("%d,%d (tile %d,%d a=%d) skybox=%d tex=%d lut=%d/%.2f %d/%.2f sun=%08x fog=%08x/%d%n",
                        sx, sy, sx << 6, sy << 6, a, sky, tex, lut0, w0, lut1, w1, sun, fog, fogDepth);
            }
        }
    }
}

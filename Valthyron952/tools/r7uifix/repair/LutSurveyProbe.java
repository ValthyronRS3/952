import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.file.Paths;

/**
 * r7 uifix: survey every index-8 sprite that is a 256x16 RGB image (a 16^3 colour-remap LUT: x = b*16 + r, y = g,
 * identity (17r, 17g, 17b)) and print its colour statistics.
 */
public final class LutSurveyProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index sprites = Cache.STORE.getIndexes()[8];
        int found = 0;
        System.out.println("id\tidDev\tgreyChroma\tinvDev\tdR\tdG\tdB\tsatRatio\tlumaGain\tblack\twhite\tlayoutOk");
        for (int a = 0; a <= sprites.getLastArchiveId(); a++) {
            byte[] d;
            try { d = sprites.getFile(a, 0); } catch (Throwable t) { continue; }
            if (d == null || d.length != 12296 || d[0] != 0 || d[1] != 0 || d[2] != 1 || d[3] != 0 || d[4] != 0 || d[5] != 16) continue;
            found++;
            double idDev = 0, grey = 0, inv = 0, dr = 0, dg = 0, db = 0, chromaIn = 0, chromaOut = 0, lumIn = 0, lumOut = 0;
            // layout check: along x within a slice R rises, across slices B rises, along y G rises (for near-identity LUTs)
            double rx = 0, bx = 0, gy = 0;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 256; x++) {
                int p = 6 + (y * 256 + x) * 3;
                int R = d[p] & 255, G = d[p + 1] & 255, B = d[p + 2] & 255;
                int r = (x % 16) * 17, g = y * 17, b = (x / 16) * 17;
                idDev += (Math.abs(R - r) + Math.abs(G - g) + Math.abs(B - b)) / 3.0;
                grey += Math.max(R, Math.max(G, B)) - Math.min(R, Math.min(G, B));
                inv += (Math.abs(R - (255 - r)) + Math.abs(G - (255 - g)) + Math.abs(B - (255 - b))) / 3.0;
                dr += R - r; dg += G - g; db += B - b;
                chromaIn += Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
                chromaOut += Math.max(R, Math.max(G, B)) - Math.min(R, Math.min(G, B));
                lumIn += 0.299 * r + 0.587 * g + 0.114 * b; lumOut += 0.299 * R + 0.587 * G + 0.114 * B;
                if (x % 16 < 15) { int q = p + 3; rx += (d[q] & 255) - R; }
                if (x < 240) { int q = p + 48; bx += (d[q + 2] & 255) - B; }
                if (y < 15) { int q = p + 768; gy += (d[q + 1] & 255) - G; }
            }
            int n = 4096;
            int black = ((d[6] & 255) << 16) | ((d[7] & 255) << 8) | (d[8] & 255);
            int wp = 6 + (15 * 256 + 255) * 3;
            int white = ((d[wp] & 255) << 16) | ((d[wp + 1] & 255) << 8) | (d[wp + 2] & 255);
            System.out.printf("%d\t%.1f\t%.1f\t%.1f\t%.1f\t%.1f\t%.1f\t%.2f\t%.2f\t%06x\t%06x\t%s%n", a, idDev / n, grey / n, inv / n, dr / n, dg / n, db / n,
                    chromaOut / chromaIn, lumOut / lumIn, black, white, (rx > 0 && bx > 0 && gy > 0) ? "y" : "n(" + (int) rx + "," + (int) bx + "," + (int) gy + ")");
        }
        System.out.println("# " + found + " LUT sprites");
    }
}

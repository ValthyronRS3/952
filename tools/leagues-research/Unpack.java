import java.io.*;
import java.nio.file.*;
import java.util.zip.GZIPInputStream;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.tukaani.xz.LZMAInputStream;

// Read-only: decompress flat-cache containers into tools/leagues-research/raw/<index>/<group>.bin
public class Unpack {
    public static void main(String[] a) throws Exception {
        Path cache = Paths.get(a[0]), out = Paths.get(a[1]);
        for (int i = 2; i < a.length; i++) {
            Path dir = cache.resolve(a[i]);
            Path od = out.resolve(a[i]);
            Files.createDirectories(od);
            int n = 0, bad = 0;
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.dat")) {
                for (Path p : ds) {
                    String name = p.getFileName().toString().replace(".dat", ".bin");
                    Path target = od.resolve(name);
                    if (Files.exists(target)) { n++; continue; }
                    try {
                        Files.write(target, unpack(Files.readAllBytes(p)));
                        n++;
                    } catch (Exception e) {
                        bad++;
                        if (bad < 5) System.err.println(p + ": " + e);
                    }
                }
            }
            System.out.println(a[i] + " " + n + " ok " + bad + " bad");
        }
    }

    static int i32(byte[] b, int p) {
        return ((b[p] & 255) << 24) | ((b[p + 1] & 255) << 16) | ((b[p + 2] & 255) << 8) | (b[p + 3] & 255);
    }

    static byte[] unpack(byte[] d) throws Exception {
        int type = d[0] & 255, clen = i32(d, 1);
        if (type == 0) return java.util.Arrays.copyOfRange(d, 5, 5 + clen);
        int ulen = i32(d, 5);
        InputStream in;
        if (type == 1) {
            byte[] b = new byte[clen + 4];
            b[0] = 'B'; b[1] = 'Z'; b[2] = 'h'; b[3] = '1';
            System.arraycopy(d, 9, b, 4, clen);
            in = new BZip2CompressorInputStream(new ByteArrayInputStream(b));
        } else if (type == 2) {
            in = new GZIPInputStream(new ByteArrayInputStream(d, 9, clen));
        } else if (type == 3) {
            int dict = (d[10] & 255) | ((d[11] & 255) << 8) | ((d[12] & 255) << 16) | ((d[13] & 255) << 24);
            in = new LZMAInputStream(new ByteArrayInputStream(d, 14, clen - 5), ulen, d[9], dict);
        } else throw new IOException("type " + type);
        byte[] o = new byte[ulen];
        int p = 0;
        while (p < ulen) { int r = in.read(o, p, ulen - p); if (r < 0) break; p += r; }
        if (p != ulen) throw new IOException("short " + p + "/" + ulen);
        return o;
    }
}

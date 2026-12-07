package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Identifies the index-40 archive behind a published RS3 wiki jingle .ogg by matching the
 * Vorbis identification and setup header packets (packets 0 and 2), which survive the wiki's
 * remux unchanged; only the comment packet and the Ogg page serial/CRC fields differ.
 */
public final class JingleMatchProbe {
    static byte[][] packets(byte[] data, int start) {
        List<byte[]> out = new ArrayList<byte[]>();
        java.io.ByteArrayOutputStream cur = new java.io.ByteArrayOutputStream();
        int p = start;
        while (p >= 0 && p + 27 <= data.length && data[p] == 'O' && data[p + 1] == 'g'
                && data[p + 2] == 'g' && data[p + 3] == 'S') {
            int nseg = data[p + 26] & 255;
            if (p + 27 + nseg > data.length) break;
            int off = p + 27 + nseg;
            for (int i = 0; i < nseg; i++) {
                int lace = data[p + 27 + i] & 255;
                if (off + lace > data.length) return out.toArray(new byte[0][]);
                cur.write(data, off, lace);
                off += lace;
                if (lace != 255) { out.add(cur.toByteArray()); cur.reset(); }
            }
            p = off;
            if (out.size() > 8) break;   // packets 0..2 are all this probe needs
        }
        return out.toArray(new byte[0][]);
    }
    static int findOggS(byte[] d) {
        for (int i = 0; i + 4 <= d.length && i < 4096; i++)
            if (d[i] == 'O' && d[i+1] == 'g' && d[i+2] == 'g' && d[i+3] == 'S') return i;
        return -1;
    }
    static String sha(byte[] b) throws Exception {
        StringBuilder s = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
        return s.toString();
    }
    static String key(byte[][] pk) throws Exception {
        if (pk.length < 3) return null;
        return sha(pk[0]) + "/" + sha(pk[2]);
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        File dir = new File(args[1]);
        Map<String, List<String>> targets = new HashMap<String, List<String>>();
        for (File f : dir.listFiles()) {
            if (!f.getName().endsWith(".ogg")) continue;
            byte[] d = Files.readAllBytes(f.toPath());
            String k = key(packets(d, 0));
            if (k == null) { System.out.println("no packets: " + f.getName()); continue; }
            List<String> l = targets.get(k);
            if (l == null) { l = new ArrayList<String>(); targets.put(k, l); }
            l.add(f.getName());
        }
        System.out.println("targets=" + targets.size() + " (from " + dir.list().length + " files)");
        Index audio = Cache.STORE.getIndexes()[40];
        int last = audio.getLastArchiveId();
        int scanned = 0, matched = 0;
        long t0 = System.currentTimeMillis();
        for (int a = 0; a <= last; a++) {
            if (!audio.archiveExists(a)) continue;
            byte[] d;
            try { d = audio.getFile(a, 0); } catch (RuntimeException e) { continue; }
            if (d == null || d.length < 64) continue;
            scanned++;
            int at = findOggS(d);
            if (at < 0) continue;
            String k = key(packets(d, at));
            if (k == null) continue;
            List<String> hit = targets.get(k);
            if (hit != null) { matched++; System.out.println("MATCH archive " + a + " -> " + hit); }
            if (scanned % 10000 == 0)
                System.out.println("  ... scanned " + scanned + " in " + (System.currentTimeMillis() - t0) / 1000 + "s");
        }
        System.out.println("scanned=" + scanned + " matches=" + matched
                + " seconds=" + (System.currentTimeMillis() - t0) / 1000);
    }
}

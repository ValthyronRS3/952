package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.io.File;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.nio.file.Paths;

/**
 * Second-stage jingle identification. The wiki's published .ogg is a re-encode with the same
 * Vorbis settings, so packets 0 and 2 (identification + setup headers) survive but the audio
 * packets do not. This adds the stream's total granule position (sample count = duration) and
 * the audio packet count as discriminators.
 */
public final class JingleMatchProbe2 {
    static final class Stream {
        String setupSha = null;
        long lastGranule = -1;
        int packets = 0;
    }
    static Stream parse(byte[] data, int start) throws Exception {
        Stream s = new Stream();
        java.io.ByteArrayOutputStream cur = new java.io.ByteArrayOutputStream();
        List<byte[]> first = new ArrayList<byte[]>();
        int p = start;
        while (p >= 0 && p + 27 <= data.length && data[p] == 'O' && data[p + 1] == 'g'
                && data[p + 2] == 'g' && data[p + 3] == 'S') {
            long granule = 0;
            for (int i = 13; i >= 6; i--) granule = (granule << 8) | (data[p + i] & 255L);
            s.lastGranule = granule;
            int nseg = data[p + 26] & 255;
            if (p + 27 + nseg > data.length) break;
            int off = p + 27 + nseg;
            for (int i = 0; i < nseg; i++) {
                int lace = data[p + 27 + i] & 255;
                if (off + lace > data.length) return s;
                if (first.size() < 3) cur.write(data, off, lace);
                off += lace;
                if (lace != 255) {
                    s.packets++;
                    if (first.size() < 3) { first.add(cur.toByteArray()); cur.reset(); }
                }
            }
            p = off;
        }
        if (first.size() >= 3) s.setupSha = sha(first.get(0)) + "/" + sha(first.get(2));
        return s;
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
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        long tolerance = args.length > 2 ? Long.parseLong(args[2]) : 4410L;
        Map<String, Stream> targets = new HashMap<String, Stream>();
        for (File f : new File(args[1]).listFiles()) {
            if (!f.getName().endsWith(".ogg")) continue;
            Stream s = parse(Files.readAllBytes(f.toPath()), 0);
            targets.put(f.getName(), s);
            System.out.println("target " + f.getName() + " granule=" + s.lastGranule + " packets=" + s.packets
                    + " setup=" + (s.setupSha == null ? "-" : s.setupSha.substring(0, 12)));
        }
        Index audio = Cache.STORE.getIndexes()[40];
        int last = audio.getLastArchiveId();
        Map<String, List<String>> hits = new HashMap<String, List<String>>();
        for (String k : targets.keySet()) hits.put(k, new ArrayList<String>());
        int scanned = 0;
        long t0 = System.currentTimeMillis();
        for (int a = 0; a <= last; a++) {
            if (!audio.archiveExists(a)) continue;
            byte[] d;
            try { d = audio.getFile(a, 0); } catch (RuntimeException e) { continue; }
            if (d == null || d.length < 64) continue;
            int at = findOggS(d);
            if (at < 0) continue;
            scanned++;
            Stream s = parse(d, at);
            if (s.setupSha == null) continue;
            for (Map.Entry<String, Stream> t : targets.entrySet()) {
                Stream w = t.getValue();
                if (w.setupSha == null || !w.setupSha.equals(s.setupSha)) continue;
                if (Math.abs(w.lastGranule - s.lastGranule) > tolerance) continue;
                hits.get(t.getKey()).add(a + "(g=" + s.lastGranule + ",p=" + s.packets + ")");
            }
        }
        System.out.println("scanned=" + scanned + " seconds=" + (System.currentTimeMillis() - t0) / 1000);
        for (Map.Entry<String, List<String>> e : hits.entrySet()) {
            List<String> l = e.getValue();
            System.out.println(String.format("%-40s matches=%d %s", e.getKey(), l.size(),
                    l.size() <= 12 ? l : l.subList(0, 12) + "..."));
        }
    }
}

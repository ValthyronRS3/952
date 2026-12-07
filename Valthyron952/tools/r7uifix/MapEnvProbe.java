package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * r7 uifix: read-only decode of the per-map-square environment (index 5, file 6) with the field layout of the
 * 950 client's environment decoder 0x1402F2460 (sub-decoders 0x1403FD1D0, 0x1403FD800, 0x1403FDCA0, 0x1403FDE90,
 * 0x1403FE240, 0x1403FE440, 0x1403FE650). Args: cache [x,y ...] or "census".
 */
public final class MapEnvProbe {
    static final class Env {
        int sunColour; int[] sunDir = new int[3];
        int fogColour, fogDepth;
        int res1d0, res20c, flag208, lut0, lut1; float lutW0, lutW1;
        int length; boolean ok;
        String text() {
            return String.format("len=%d sun=%08x dir=%d,%d,%d fog=%08x fogDepth=%d id1d0(bit16)=%d id20c(bit15)=%d flag208=%d lut=(%d,%.3f)(%d,%.3f)",
                    length, sunColour, sunDir[0], sunDir[1], sunDir[2], fogColour, fogDepth, res1d0, res20c, flag208, lut0, lutW0, lut1, lutW1);
        }
    }

    static Env decode(byte[] data) {
        Env e = new Env();
        e.length = data.length;
        ByteBuffer b = ByteBuffer.wrap(data);
        // 0x1403FD1D0 (28): i32 sun colour, 3 x s16 direction, 3 x u16 scaled, 3 x f32
        e.sunColour = b.getInt(); for (int i = 0; i < 3; i++) e.sunDir[i] = b.getShort();
        b.position(b.position() + 6 + 12);
        // 0x1403FD800 (23): i32 fog colour, u16 fog depth, u8 flag, 4 x f32
        e.fogColour = b.getInt(); e.fogDepth = b.getShort() & 0xffff; b.position(b.position() + 1 + 16);
        // 0x1403FDCA0 (53): u8, 4 x f32, 3 x vec3
        b.position(b.position() + 1 + 16 + 36);
        // 0x1403FDE90 (40): 8 x f32, 2 x i32
        b.position(b.position() + 40);
        // f32 -> env+0xE4
        b.position(b.position() + 4);
        // 0x1403FE240 (22): u8, u8, 5 x f32
        b.position(b.position() + 22);
        // 0x1403FE440 (24): 6 x f32
        b.position(b.position() + 24);
        e.res1d0 = b.getShort(); e.res20c = b.getShort(); e.flag208 = b.get() & 255;
        // 0x1403FE650 (12): s16, f32, s16, f32
        e.lut0 = b.getShort(); e.lutW0 = b.getFloat(); e.lut1 = b.getShort(); e.lutW1 = b.getFloat();
        // f32 -> env+0x288, vec3 -> env+0x28C
        b.position(b.position() + 4 + 12);
        e.ok = b.position() == data.length;
        return e;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index maps = Cache.STORE.getIndexes()[5];
        if (args.length > 1 && args[1].equals("census")) {
            Map<String, Integer> byPair = new TreeMap<>();
            Map<Integer, String> firstAt = new TreeMap<>();
            int decoded = 0, bad = 0, absent = 0;
            for (int a = 0; a <= maps.getLastArchiveId(); a++) {
                byte[] data;
                try { data = maps.getFile(a, 6); } catch (Throwable t) { absent++; continue; }
                if (data == null) { absent++; continue; }
                Env e;
                try { e = decode(data); } catch (Throwable t) { bad++; continue; }
                if (!e.ok) { bad++; continue; }
                decoded++;
                String key = "bit15(20c)=" + e.res20c + " bit16(1d0)=" + e.res1d0 + " lut=" + e.lut0 + "/" + e.lut1;
                byPair.merge(key, 1, Integer::sum);
                firstAt.putIfAbsent(e.res20c, ((a & 127) << 6) + "," + ((a >> 7) << 6));
            }
            System.out.println("decoded=" + decoded + " bad=" + bad + " absent=" + absent);
            for (Map.Entry<String, Integer> en : byPair.entrySet()) System.out.println(en.getValue() + "\t" + en.getKey());
            for (Map.Entry<Integer, String> en : firstAt.entrySet()) System.out.println("20c " + en.getKey() + " first square at " + en.getValue());
            return;
        }
        for (int i = 1; i < args.length; i++) {
            String[] xy = args[i].split(",");
            int x = Integer.parseInt(xy[0]), y = Integer.parseInt(xy[1]);
            int archive = (x >> 6) | ((y >> 6) << 7);
            byte[] data = maps.getFile(archive, 6);
            if (data == null) { System.out.println(args[i] + " archive " + archive + " has no file 6"); continue; }
            Env e = decode(data);
            System.out.println(args[i] + " archive " + archive + " ok=" + e.ok + " " + e.text());
        }
    }
}

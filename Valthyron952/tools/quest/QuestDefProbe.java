import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.client.Native950QuestCatalog;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.*;

public final class QuestDefProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int id = a.length > 1 ? Integer.parseInt(a[1]) : 257;
        byte[] raw = Cache.STORE.getIndexes()[2].getFile(35, id);
        StringBuilder hex = new StringBuilder();
        for (byte b : raw) hex.append(String.format("%02x", b & 255));
        System.out.println("quest def " + id + " len=" + raw.length);
        System.out.println("hex=" + hex);
        StringBuilder sha = new StringBuilder();
        for (byte b : java.security.MessageDigest.getInstance("SHA-256").digest(raw)) sha.append(String.format("%02x", b & 255));
        System.out.println("sha256=" + sha);
        dump(raw, id);
    }
    static void dump(byte[] raw, int id) {
        int p = 0;
        while (true) {
            int op = raw[p++] & 255;
            if (op == 0) { System.out.println("END at " + p + " (len " + raw.length + ")"); return; }
            switch (op) {
            case 1: { int[] q = str(raw, p + 1); System.out.println("op1 name=" + s(raw, p + 1, q[0])); p = q[0]; break; }
            case 2: { int[] q = str(raw, p + 1); System.out.println("op2 sortName=" + s(raw, p + 1, q[0])); p = q[0]; break; }
            case 3: case 4: case 22: {
                int n = raw[p++] & 255; System.out.print("op" + op + " (" + (op==3?"varp":"varbit") + ") rows=" + n + " ->");
                for (int i = 0; i < n; i++) {
                    int w = op == 22 ? 3 : 2;
                    int vid = u(raw, p, w); p += w;
                    int started = u(raw, p, 4); p += 4;
                    int done = u(raw, p, 4); p += 4;
                    System.out.print(" {id=" + vid + ", started=" + started + ", completed=" + done + "}");
                }
                System.out.println(); break;
            }
            case 5: case 15: { int v = u(raw, p, 2); p += 2; System.out.println("op" + op + "=" + v); break; }
            case 6: System.out.println("op6=" + (raw[p] & 255)); p += 1; break;
            case 7: System.out.println("op7 difficulty=" + (raw[p] & 255)); p += 1; break;
            case 8: System.out.println("op8 members"); break;
            case 9: System.out.println("op9 points=" + (raw[p] & 255)); p += 1; break;
            case 10: { int n = raw[p++] & 255; System.out.print("op10 n=" + n + " ->"); for (int i = 0; i < n; i++) { System.out.print(" " + u(raw, p, 4)); p += 4; } System.out.println(); break; }
            case 12: System.out.println("op12=" + u(raw, p, 4)); p += 4; break;
            case 13: { int n = raw[p++] & 255; System.out.print("op13 prereq n=" + n + " ->"); for (int i = 0; i < n; i++) { System.out.print(" " + u(raw, p, 2)); p += 2; } System.out.println(); break; }
            case 14: { int n = raw[p++] & 255; System.out.print("op14 skills n=" + n + " ->"); for (int i = 0; i < n; i++) { System.out.print(" {skill=" + (raw[p]&255) + ", level=" + (raw[p+1]&255) + "}"); p += 2; } System.out.println(); break; }
            case 17: { int w = (raw[p] & 255) >= 128 ? 4 : 2; System.out.println("op17=" + u(raw, p, w)); p += w; break; }
            case 249: {
                int n = raw[p++] & 255; System.out.println("op249 params n=" + n);
                for (int i = 0; i < n; i++) {
                    boolean isStr = (raw[p++] & 255) == 1;
                    int param = u(raw, p, 3); p += 3;
                    if (isStr) { int[] q = str(raw, p); System.out.println("   param " + param + " (string) = " + s(raw, p, q[0])); p = q[0]; }
                    else { System.out.println("   param " + param + " (int) = " + u(raw, p, 4)); p += 4; }
                }
                break;
            }
            default: System.out.println("UNKNOWN op " + op + " at " + (p-1)); return;
            }
        }
    }
    static int u(byte[] r, int p, int n) { int v = 0; while (n-- > 0) v = (v << 8) | (r[p++] & 255); return v; }
    static int[] str(byte[] r, int p) { int q = p; while (r[q] != 0) q++; return new int[]{q + 1}; }
    static String s(byte[] r, int p, int end) { return new String(r, p, end - 1 - p, Charset.forName("windows-1252")); }
}

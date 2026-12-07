import com.rs.cache.Cache;
import java.nio.charset.Charset;
import java.nio.file.Paths;

public final class ParamDefProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(11, id);
            if (raw == null) { System.out.println("param " + id + " = <absent>"); continue; }
            StringBuilder sb = new StringBuilder("param " + id + " len=" + raw.length + " ->");
            int p = 0;
            while (p < raw.length) {
                int op = raw[p++] & 255;
                if (op == 0) break;
                if (op == 1) { sb.append(" type='" + (char)(raw[p] & 255) + "'"); p++; }
                else if (op == 2) { sb.append(" defaultInt=" + i32(raw, p)); p += 4; }
                else if (op == 4) { sb.append(" autoDisable=false"); }
                else if (op == 5) { int q = p; while (raw[q] != 0) q++; sb.append(" defaultStr=\"" + new String(raw, p, q - p, Charset.forName("windows-1252")) + "\""); p = q + 1; }
                else { sb.append(" op" + op + "?"); break; }
            }
            StringBuilder sha = new StringBuilder();
            for (byte b : java.security.MessageDigest.getInstance("SHA-256").digest(raw)) sha.append(String.format("%02x", b & 255));
            sb.append(" sha256=" + sha);
            System.out.println(sb);
        }
    }
    static int i32(byte[] r, int p) { return ((r[p]&255)<<24)|((r[p+1]&255)<<16)|((r[p+2]&255)<<8)|(r[p+3]&255); }
}

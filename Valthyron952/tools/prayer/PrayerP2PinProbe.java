import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** SKILLS11P2 prayer: prints prayer-fourthpass-950.properties pin lines. Args: cache kind:id ... */
public class PrayerP2PinProbe {
 public static void main(String[] a) throws Exception {
  System.setProperty("native950.spawns","false"); Cache.initFlatReadOnly(Paths.get(a[0]));
  for (int i = 1; i < a.length; i++) {
   String[] p = a[i].split(":"); String kind = p[0]; int id = Integer.parseInt(p[1]);
   byte[] d;
   if (kind.equals("varbit")) d = Cache.STORE.getIndexes()[2].getFile(69, id);
   else { int index, shift;
    if (kind.equals("object")) { index = 16; shift = 8; } else if (kind.equals("item")) { index = 19; shift = 8; }
    else if (kind.equals("sequence")) { index = 20; shift = 7; } else if (kind.equals("graphic")) { index = 21; shift = 8; }
    else { index = 18; shift = 7; }
    d = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1)); }
   if (d == null) { System.out.println("# MISSING " + a[i]); continue; }
   StringBuilder hex = new StringBuilder();
   for (byte v : MessageDigest.getInstance("SHA-256").digest(d)) hex.append(String.format("%02x", v & 255));
   System.out.println(kind + "." + id + "=" + hex);
  }
 }
}

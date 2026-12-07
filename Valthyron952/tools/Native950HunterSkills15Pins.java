package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** SKILLS15 hunter: prints hunter-skills15-950.properties pin lines (the hunter-fourthpass-950.properties format) (kind.id=sha256 of the definition file).
 * Args: cache item=a,b npc=.. object=.. sequence=.. (ranges a-b allowed). */
public class Native950HunterSkills15Pins {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            String[] kv = a[i].split("=", 2);
            int index = kv[0].equals("item") ? 19 : kv[0].equals("npc") ? 18 : kv[0].equals("object") ? 16 : 20;
            int shift = index == 19 || index == 16 ? 8 : 7;
            for (String part : kv[1].split(",")) {
                int lo, hi; if (part.contains("-")) { String[] r = part.split("-"); lo = Integer.parseInt(r[0]); hi = Integer.parseInt(r[1]); } else lo = hi = Integer.parseInt(part);
                for (int id = lo; id <= hi; id++) {
                    byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                    if (raw == null) { System.out.println("# MISSING " + kv[0] + "." + id); continue; }
                    StringBuilder hash = new StringBuilder();
                    for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                    System.out.println(kv[0] + "." + id + "=" + hash);
                }
            }
        }
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import java.nio.file.Paths;

/** SKILLS15 hunter: prints each sequence's first frame group and that frame's skeleton (framebase) header, so player
 * sequences (human skeleton) can be told apart from loc/NPC sequences. Args: cache ids... (ranges a-b allowed). */
public class Native950HunterSkills15SeqBase {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) for (String part : a[i].split(",")) {
            int lo, hi; if (part.contains("-")) { String[] r = part.split("-"); lo = Integer.parseInt(r[0]); hi = Integer.parseInt(r[1]); } else lo = hi = Integer.parseInt(part);
            for (int id = lo; id <= hi; id++) {
                if (Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127) == null) { System.out.println(id + "\tABSENT"); continue; }
                AnimationDefinitions d = AnimationDefinitions.getAnimationDefinitions(id);
                if (d.anIntArray2139 == null || d.anIntArray2139.length == 0) { System.out.println(id + "\tnoframes"); continue; }
                int f = d.anIntArray2139[0], group = f >>> 16, file = f & 0xffff;
                byte[] data = null; try { data = Cache.STORE.getIndexes()[0].getFile(group, file); } catch (RuntimeException e) { }
                String head = data == null ? "null" : String.format("%02x%02x%02x%02x", data[0] & 255, data.length > 1 ? data[1] & 255 : 0, data.length > 2 ? data[2] & 255 : 0, data.length > 3 ? data[3] & 255 : 0);
                System.out.println(id + "\tgroup=" + group + "\thead=" + head + "\tframes=" + d.anIntArray2139.length);
            }
        }
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;

/** SKILLS15 fishing: print SHA-256 pins (raw definition bytes) in the fishing-fourthpass-950.properties format.
 *  Args: cache item=1,2 npc=3,4 sequence=5,6. Also prints the cache name next to each pin as a comment line. */
public class FishingPins15 {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            String[] kv = a[i].split("=", 2);
            for (String s : kv[1].split(",")) {
                int id = Integer.parseInt(s.trim());
                String name = kv[0].equals("item") ? com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getName()
                        : kv[0].equals("npc") ? com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id).name : "";
                System.out.println("# " + kv[0] + " " + id + " " + name);
                System.out.println(kv[0] + "." + id + "=" + Native950FishingTables.hash(kv[0], id));
            }
        }
    }
}

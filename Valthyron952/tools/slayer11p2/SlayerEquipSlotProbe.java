package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;

/** SKILLS11P2 slayer: cache wear slot of the given item ids. */
public final class SlayerEquipSlotProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(id);
            System.out.println("SLOT\t" + id + "\t" + (d == null ? null : d.name + "\t" + d.getEquipSlot()));
        }
    }
}

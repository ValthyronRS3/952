package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;

/** SKILLS11 slayer: item names, inventory options and the equipment-option params (528..) of the given ids. */
public final class SlayerItemOptionsProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            ItemDefinitions d = Native950CacheItems.definition(id);
            if (d == null) { System.out.println("ITEM\t" + id + "\t<none>"); continue; }
            StringBuilder o = new StringBuilder();
            if (d.inventoryOptions != null) for (String s : d.inventoryOptions) o.append(s).append('|');
            StringBuilder e = new StringBuilder();
            if (d.clientScriptData != null) for (int k = 528; k <= 540; k++) if (d.clientScriptData.get(k) != null) e.append(k).append('=').append(d.clientScriptData.get(k)).append(' ');
            System.out.println("ITEM\t" + id + "\t" + d.name + "\tinv=" + o + "\tequip=" + e);
        }
    }
}

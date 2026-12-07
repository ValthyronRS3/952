package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.Locale;

/**
 * Stream npcanim: print the weapon struct (item parameter 686) of every item whose name matches one
 * of the names given on the command line, so the RS3 wiki's named weapon for a creature can be tied
 * to the very struct that creature's NPC parameter 2816 points at.
 *
 * Usage: WeaponStructProbe &lt;cache&gt; "Granite maul" "Lava whip" ...
 */
public final class WeaponStructProbe {
    private WeaponStructProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int items = com.rs.utils.Utils.getItemDefinitionsSize();
        for (int i = 1; i < args.length; i++) {
            String wanted = args[i].toLowerCase(Locale.ROOT);
            int printed = 0;
            for (int id = 0; id < items && printed < 6; id++) {
                ItemDefinitions item;
                try { item = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException broken) { continue; }
                if (item == null || item.getName() == null) continue;
                if (!item.getName().trim().toLowerCase(Locale.ROOT).equals(wanted)) continue;
                Object struct = item.clientScriptData == null ? null : item.clientScriptData.get(Integer.valueOf(686));
                System.out.println(args[i] + "\t#" + id + "\tstruct686=" + struct);
                printed++;
            }
            if (printed == 0) System.out.println(args[i] + "\tNO ITEM WITH THAT EXACT NAME");
        }
    }
}

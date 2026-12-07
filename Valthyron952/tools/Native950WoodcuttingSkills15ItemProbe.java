package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/** SKILLS15 woodcutting: prints the cache facts of items (name, stackable, slot, options, hatchet params). Args: <cache> id,id,... */
public final class Native950WoodcuttingSkills15ItemProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) for (String s : args[a].split(",")) {
            int id = Integer.parseInt(s.trim());
            ItemDefinitions d = Native950Woodcutting.strictItem(id);
            if (d == null) { System.out.println("item\t" + id + "\tSTRICT_DECODE_NULL"); continue; }
            String[] inv = new String[5];
            for (int i = 0; i < 5; i++) inv[i] = d.containsInventoryOption(i, "Wield") ? "Wield" : null;
            System.out.println("item\t" + id + "\t" + d.getName() + "\tstack=" + d.isStackable() + "\tnote=" + d.certTemplateId
                    + "\tslot=" + d.getEquipSlot() + "\tinv=" + Arrays.toString(d.inventoryOptions)
                    + "\t771=" + d.getCSOpcode(771, -1) + "\t485=" + d.getCSOpcode(485, -1) + "\t8827=" + d.getCSOpcode(8827, -1)
                    + "\t8835=" + d.getCSOpcode(8835, -1) + "\t2645=" + d.getCSOpcode(2645, -1) + "\t2697=" + d.getCSOpcode(2697, -1));
        }
        System.exit(0);
    }
}

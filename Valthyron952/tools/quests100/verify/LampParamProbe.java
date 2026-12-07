package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;

/** QUESTS100 foundation-fix probe: 4242 presence (default -1) and choice flags for the standard lamps and the lamps the verifier named. */
public final class LampParamProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] named = {39841, 42924, 42926, 39920, 42927, 41541, 60402, 42629, 36800, 47423, 49264, 55241, 55242, 56017, 56397};
        for (int id = 41350; id <= 41396; id++) row(id);
        System.out.println("---- named");
        for (int id : named) row(id);
        System.exit(0);
    }
    static void row(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        String op = d.inventoryOptions == null || d.inventoryOptions.length == 0 ? null : d.inventoryOptions[0];
        System.out.println(id + "\t" + d.getName() + "\top1=" + op + "\t58=" + d.getCSOpcode(58, -1) + "\t124=" + d.getCSOpcode(124, -1) + "\t4242=" + d.getCSOpcode(4242, -1)
                + "\tchoices=" + Native950QuestLamps.choices(id) + "\tgeneric=" + Native950XpLamps.handles(id, "Rub") + "\tstdLamp=" + Native950QuestLamps.isLamp(id));
    }
}

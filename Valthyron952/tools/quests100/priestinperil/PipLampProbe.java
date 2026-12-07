package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;

/** Priest in Peril survey: the Prayer XP lamp's cache parameters as Native950QuestLamps reads them. */
public final class PipLampProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int id = 41363;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        System.out.println(id + " " + d.getName() + " isLamp=" + Native950QuestLamps.isLamp(id) + " reward=" + Native950QuestLamps.isRewardLamp(id)
                + " skill=" + Native950QuestLamps.skill(id) + " xp=" + Native950QuestLamps.xp(id) + " min=" + Native950QuestLamps.minimumLevel(id)
                + " choices=" + Native950QuestLamps.choices(id) + " params=" + d.clientScriptData);
        System.exit(0);
    }
}

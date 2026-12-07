package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.Arrays;

/** Gunnar's Ground probe: the cache conditions of achievements 181 (the quest) and 2163 (Gunning for Jewellery). */
public final class GunnarsGroundAchievementProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{181, 2163}) {
            Native950AchievementDefinitions.Definition d = Native950AchievementDefinitions.all().get(id);
            System.out.println("ach " + id + " " + d.name + " / " + d.description + " points " + d.points + " counts " + Arrays.toString(d.completedCounts) + " groups " + d.completedGroups);
            for (Native950AchievementDefinitions.Condition c : d.completion) System.out.println("  " + c.kind + " ids " + Arrays.toString(c.ids) + " target " + c.target + " shift " + c.shift + " width " + c.width + " group " + c.group + " '" + c.text + "'");
            for (Native950AchievementDefinitions.Condition c : d.requirements) System.out.println("  REQ " + c.kind + " ids " + Arrays.toString(c.ids) + " target " + c.target + " '" + c.text + "'");
        }
    }
}

package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.player.Player;

/** Regional receipts from accepted skill actions; locations are the paired cache's placed scenery. */
public final class Native950AchievementRegionalActions {
    public static void mined(Player player, WorldObject rock, int item, int quantity) {
        if (rock == null || quantity <= 0) return;
        // Wiki: The Coal Train, Legends' Guild south-west mine. All four coal rocks lie in this site.
        if (item == 453 && Native950AchievementCrafting.area(rock, 2700, 3326, 2718, 3336, 0))
            Native950AchievementEvents.mark(player, 484, 0);
        // Wiki: Taken for Granite. Each of the quarry's three granite sizes counts after delivery.
        if ((item == 6979 || item == 6981 || item == 6983)
                && Native950AchievementCrafting.area(rock, 3160, 2900, 3180, 2922, 0))
            Native950AchievementEvents.mark(player, 527, 0);
        Native950LeaguesEdgeville.coal(player, rock, item);
        Native950LeaguesVarrock.mined(player, rock, item, quantity);
        Native950LeaguesDesert.mined(player, rock, item, quantity);
    }

    static void woodcuttingStarted(Player player, WorldObject tree) {
        // Wiki: An Teak requires an attempt, not a delivered log. The skill action has accepted its gates.
        if (Native950AchievementCrafting.at(tree, 9036, 3510, 3073, 0))
            Native950AchievementEvents.mark(player, 529, 0);
    }

    static void obeliskUsed(Player player, WorldObject obelisk) {
        // Both current Wiki descriptions explicitly allow use at full Summoning points.
        if (Native950AchievementCrafting.at(obelisk, 29954, 2626, 3155, 0))
            Native950AchievementEvents.mark(player, 460, 0);
        if (Native950AchievementCrafting.at(obelisk, 29944, 2674, 3640, 0))
            Native950AchievementEvents.mark(player, 704, 0);
    }

    private Native950AchievementRegionalActions() { }
}

package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

/**
 * The developer route for Ranged: the free-to-play starting kit and the Lumbridge field the wiki
 * guide trains on.
 *
 * <p>"Players can start training Ranged on ... chickens ... cows" with a shortbow and bronze
 * arrows, a chargebow (which needs no ammunition), or "a main-hand and an off-hand crossbow"
 * ({@code Free-to-play Ranged training}). Every id is a base 950 cache row pinned by
 * {@code resources/native950/ranged-fourthpass-950.properties}.</p>
 */
public final class Native950RangedTraining {
    /** The cow and chicken field east of Lumbridge castle, the guide's first training ground. */
    public static final WorldTile FIELD = new WorldTile(3253, 3266, 0);
    /**
     * Shortbow + 100 bronze arrows, a Chargebow, a bronze crossbow pair + 100 bronze bolts and
     * 50 bronze darts: one weapon for each of the four families a level-1 player can use.
     */
    public static final Item[] KIT = {
        new Item(841, 1),    // Shortbow
        new Item(882, 100),  // Bronze arrow
        new Item(19830, 1),  // Chargebow (no ammunition)
        new Item(9174, 1),   // Bronze crossbow
        new Item(25881, 1),  // Off-hand bronze crossbow
        new Item(877, 100),  // Bronze bolts
        new Item(806, 50),   // Bronze dart
        new Item(25909, 50), // Off-hand bronze dart
    };

    private Native950RangedTraining() { }

    /** Hands over the kit through the ordinary native inventory transaction, or refuses cleanly. */
    public static boolean supply(Player player) {
        if (player == null) return false;
        Native950Containers containers = Native950Skilling.containers(player);
        if (containers == null) return false;
        if (!containers.canReceiveItems(KIT)) return false;
        return Native950Skilling.giveItems(player, KIT);
    }
}

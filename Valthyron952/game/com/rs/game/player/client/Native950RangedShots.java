package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

/**
 * What happens to one fired unit of ammunition.
 *
 * <p>"Arrows have a 15% chance of breaking when fired ... the rest can be picked up off the ground
 * where they land" ({@code Arrows}, {@code Bolts}). The default break chance was 20 % until the
 * 9 March 2026 patch, so 20 % is the rule that shipped with this 2024 cache and 15 % is the current
 * wiki value; {@link Native950RangedFormulas#BREAK_CHANCE} uses the wiki value and records the
 * other. Bolt racks "will be automatically retrieved even without Ava's devices, <em>and have a
 * 15% chance to be destroyed with each shot</em>" ({@code Bolt rack}) and hand cannon shot that is
 * not destroyed "will be kept instead of dropped, even without the use of Ava's devices"
 * ({@code Hand cannon shot}), so the break roll still applies to both - they only skip the ground
 * drop. Salamander tar "is never retrievable" and chinchompas "cannot be retrieved, even when
 * doing no damage" ({@code Chinchompa (weapon)}) - those ids are listed in
 * {@code resources/native950/ranged-ammunition-rules-950.tsv}. A worn Ava's device collects
 * everything else ({@code Ava's accumulator}).</p>
 *
 * <p>The fate is decided <em>before</em> the debit, so a recovered unit is simply never removed
 * from its slot and the equipment exchange stays atomic.</p>
 */
public final class Native950RangedShots {
    /** How the fourth pass keeps a fired unit: back in its slot, on the floor, or gone. */
    public enum Fate { RETURNED, DROPPED, DESTROYED }

    private Native950RangedShots() { }

    /**
     * Pure fate of one fired unit.
     *
     * @param collector true when the player wears an Ava's device
     * @param unit      a uniform sample in [0,1]; below the break chance the unit is destroyed
     */
    public static Fate fate(int itemId, boolean collector, double unit) {
        if (Native950RangedAmmunition.neverRecovered(itemId)) return Fate.DESTROYED;
        // The break roll comes first: a bolt rack and a hand cannon shot skip the ground drop, not
        // the 15 % destruction ("and have a 15% chance to be destroyed with each shot", Bolt rack).
        if (Native950RangedFormulas.breaks(unit)) return Fate.DESTROYED;
        if (Native950RangedAmmunition.alwaysRecovered(itemId)) return Fate.RETURNED;
        return collector ? Fate.RETURNED : Fate.DROPPED;
    }

    /**
     * Places one recovered unit under the target, with the same floor-item lifetime the loot table
     * uses. A world that cannot take the item simply loses it; combat never fails over a drop.
     */
    static void drop(Player player, WorldTile tile, int itemId) {
        if (tile == null) return;
        try {
            World.addGroundItem(new Item(itemId, 1), tile, player, true,
                    Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
        } catch (RuntimeException unavailable) {
            System.err.println("[Valthyron952] Ranged ammunition drop failed item=" + itemId + ": " + unavailable);
        }
    }
}

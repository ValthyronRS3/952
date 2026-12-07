package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

/**
 * SKILLS11 construction: Construction experience-boosting equipment (RS3 wiki "Constructor's outfit" via the Skill outfit
 * template: +1% per piece and +1% for the full set = 6%; "Master constructor's outfit": inherits the 6%; "Sculpting
 * chisel": +1% when equipped, stacking additively with the outfit).
 *
 * <p>The complete master outfit inherits only owned standard outfit pieces. Inventory, bank and recorded
 * standard-outfit wear are checked; an elite item alone never grants an unearned base-outfit bonus.
 */
public final class Native950ConstructionOutfit {
    private Native950ConstructionOutfit() { }

    /** hat, garb/jacket, trousers, gloves, boots: the standard set (21446-21450) and the master set (51017-51021). */
    static final int[][] PIECES = { { 21446, 51017 }, { 21447, 51018 }, { 21448, 51019 }, { 21449, 51020 }, { 21450, 51021 } };

    static boolean worn(Player p, int id) {
        return p != null && p.getEquipment() != null && p.getEquipment().getItems() != null
                && p.getEquipment().getItems().containsOne(new Item(id, 1));
    }

    /** Additive percentage: pieces worn, +1 for all five, +1 for an equipped sculpting chisel. */
    public static int percent(Player p) {
        Native950SkillingOutfitHistory.recordWorn(p);
        boolean inherit = Native950ConstructionContracts.masterOutfit(p);
        int pieces = 0;
        for (int[] slot : PIECES) if (worn(p, slot[0]) || (inherit && Native950SkillingOutfitHistory.wasOwned(p, slot[0]))) pieces++;
        int percent = pieces + (pieces == PIECES.length ? 1 : 0);
        for (int chisel : Native950ConstructionTables.SCULPTING_CHISEL) if (worn(p, chisel)) { percent++; break; }
        return percent;
    }

    public static double multiplier(Player p) { return 1 + percent(p) / 100.0 + Native950CraftingPerks.experienceBonus(p, 1.0); }
}

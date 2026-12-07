package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/**
 * SKILLS11P2 summoning: account-wide Summoning modifiers.
 * <ul>
 * <li>[[Spirit cape]] (29 Sep 2026): "After the cape is purchased, the special move cost for all combat and non-combat
 * Summoning familiars is permanently reduced by 20%. This is a passive effect, and the cape does not have to be worn".
 * APPROX: the port records no Daemonheim purchase, so owning a spirit cape (19893: worn, in the backpack or in the bank)
 * stands in for "purchased"; the reduced cost is rounded to the nearest point (the wiki prints no rounding).</li>
 * <li>[[Summoning potion]]: "restores ... 15 special move points per dose" - {@link Native950Familiars#restoreSpecialPoints}.</li>
 * </ul>
 */
public final class Native950SummoningPerks {
    private Native950SummoningPerks() { }
    public static final int SPIRIT_CAPE = 19893;

    static boolean spiritCape(Player p) {
        if (p == null) return false;
        Item worn = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_CAPE);
        if (worn != null && worn.getId() == SPIRIT_CAPE) return true;
        if (p.getInventory() != null && p.getInventory().containsItem(SPIRIT_CAPE, 1)) return true;
        try { return p.getBank() != null && p.getBank().getItem(SPIRIT_CAPE) != null; } catch (RuntimeException unavailable) { return false; }
    }

    /** The special-move point cost after the spirit cape's 20% and Invention's Powerburst of feats. */
    static int specialCost(Player p, int cost) {
        int reduced = spiritCape(p) ? (int) Math.round(cost * 0.8) : cost;
        reduced = (int) Math.max(1, Math.round(Native950LeagueRelics.devoutSpellSave(p, reduced)));
        return Native950Powerbursts.specialCost(p, reduced);
    }
}

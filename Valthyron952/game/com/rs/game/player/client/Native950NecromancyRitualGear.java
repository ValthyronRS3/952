package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/**
 * SKILLS11 necromancy: worn items that change rituals (wiki: Rituals#Beneficial ritual items).
 * <ul>
 *   <li>Ritualist's outfit (57697 mask / 57696 modified mask, 57698 top, 57699 bottoms, 57700 gloves,
 *       57701 boots): "+1% experience per piece (with +1% set bonus for all 5 pieces, for +6% experience)".</li>
 *   <li>Modified ritualist's mask: "a 5% chance not to consume a ritual focus object upon ritual completion".</li>
 *   <li>Underworld Grimoire 1-4 (55675-55678, pocket slot): +3/6/9/12 % experience from ritual disturbances;
 *       grimoires 2/3/4 add +5/10/15 % necroplasm from rituals (added to the Multiply bonus, as the
 *       necroplasm table's "100% base, 540% from alterations, 108% from alteration necklace, and 15% from the
 *       Underworld Grimoire 4" shows).</li>
 * </ul>
 * The alteration necklace and the Ring of Kayazu live in {@link Native950Rituals} and
 * {@link Native950NecromancyDisturbances}.
 */
public final class Native950NecromancyRitualGear {
    public static final int MASK = 57697, MODIFIED_MASK = 57696, TOP = 57698, BOTTOMS = 57699, GLOVES = 57700, BOOTS = 57701;
    public static final int GRIMOIRE_1 = 55675, GRIMOIRE_4 = 55678;

    private Native950NecromancyRitualGear() { }

    static int worn(Player player, int slot) {
        Item item = player == null ? null : player.getEquipment().getItem(slot);
        return item == null ? -1 : item.getId();
    }

    /** Ritual experience multiplier from the ritualist's outfit (1.00 .. 1.06). */
    public static double outfitMultiplier(Player player) {
        int pieces = 0;
        int head = worn(player, Equipment.SLOT_HAT);
        if (head == MASK || head == MODIFIED_MASK) pieces++;
        if (worn(player, Equipment.SLOT_CHEST) == TOP) pieces++;
        if (worn(player, Equipment.SLOT_LEGS) == BOTTOMS) pieces++;
        if (worn(player, Equipment.SLOT_HANDS) == GLOVES) pieces++;
        if (worn(player, Equipment.SLOT_FEET) == BOOTS) pieces++;
        return 1.0D + (pieces + (pieces == 5 ? 1 : 0)) / 100.0D;
    }

    public static boolean modifiedMask(Player player) { return worn(player, Equipment.SLOT_HAT) == MODIFIED_MASK; }

    /** Underworld Grimoire tier 0..4 in the pocket slot. */
    public static int grimoire(Player player) {
        int id = worn(player, Equipment.SLOT_POCKET);
        return id >= GRIMOIRE_1 && id <= GRIMOIRE_4 ? id - GRIMOIRE_1 + 1 : 0;
    }
    /** Disturbance experience multiplier: +3 % per grimoire tier. */
    public static double disturbanceMultiplier(Player player) { return 1.0D + 0.03D * grimoire(player); }
    /** Extra necroplasm output fraction: +5 % per grimoire tier above 1. */
    public static double necroplasmBonus(Player player) { return 0.05D * Math.max(0, grimoire(player) - 1); }
    public static boolean necroplasm(int itemId) { return itemId == 55599 || itemId == 55600 || itemId == 55601; }
}

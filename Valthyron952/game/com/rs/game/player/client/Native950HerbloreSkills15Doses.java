package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/**
 * SKILLS15 herblore: the regional / perk four-dose sources that sit between the factory outfit and the botanist's amulet.
 *
 * <p>RS3 wiki, Factory outfit, "Set bonus" notes (fetched 4 Oct 2026): "Other 4-dose effects stack with diminishing returns:
 * ... the chance for the outfit to trigger is 12.5% but the chance for the envenomed perk to trigger is (1-12.5%)*10%=8.75%.
 * If the botanist's amulet, factory outfit and either the Morytania legs 4 or Envenomed perk are active at the same time, the
 * outfit will trigger first and the amulet will trigger last."</p>
 * <ul>
 *   <li>Morytania legs 4 (24137): "20% chance of making prayer renewal (4) instead of 3-dose" while mixing in Morytania
 *       (Herblore, Useful items: "while mixing them in Morytania").</li>
 *   <li>Desert amulet 4 (27096): "20% chance of making super antifire (4) instead of 3-dose" "while in the desert".</li>
 *   <li>Envenomed (Varanusaur farm totem perk, Template:Anachronia Dinosaur Farm totem perks): "10% chance to make 4 doses
 *       instead of 3 doses when mixing weapon poison or antipoison potions" - "Also works on weapon poison and antipoison
 *       variants like weapon poison++ and super antipoison".</li>
 *   <li>Underworld Grimoire (Necromancy potion / Super necromancy / Extreme necromancy pages): "Any Underworld Grimoire gives a
 *       10% chance to mix a four-dose necromancy potion ... while in the City of Um"; "Wearing the Underworld Grimoire 2 or
 *       Underworld Grimoire 3 gives a 10% chance to mix a four-dose super necromancy"; "Wearing the Underworld Grimoire 3 gives
 *       a 10% chance to mix a four-dose extreme necromancy"; "Having unlocked Underworld Grimoire 4 removes the limitations of
 *       having to wear the grimoire or having to be in City of Um."</li>
 * </ul>
 * APPROX (wiki silent): Morytania = the existing Morytania achievement area (3400,3150)-(3839,3695) plane 0; the desert =
 * the existing desert achievement area; "unlocked Underworld Grimoire 4" = owns it (the Lupe convention, no Underworld
 * achievements are native); the activation message reuses the factory outfit's "You create a larger dose of potion.".
 */
public final class Native950HerbloreSkills15Doses {
    private Native950HerbloreSkills15Doses() { }

    public static final int MORYTANIA_LEGS_4 = 24137, DESERT_AMULET_4 = 27096;
    public static final int PRAYER_RENEWAL_4 = 21630, SUPER_ANTIFIRE_4 = 15304;
    public static final int NECROMANCY_4 = 55308, SUPER_NECROMANCY_4 = 55316, EXTREME_NECROMANCY_4 = 55324;
    /** Antipoison (4), super antipoison (4), antipoison+ (4), antipoison++ (4), weapon poison (4), +, ++, +++ (4). */
    public static final int[] POISON_4 = {2446, 2448, 5943, 5952, 25485, 25493, 25501, 49115};
    /** Out of 10000; the acceptance pins {@link #rolls}. */
    static java.util.function.IntSupplier rolls = () -> com.rs.utils.Utils.random(10000);
    static final int LEGS_CHANCE = 2000, AMULET_CHANCE = 2000, ENVENOMED_CHANCE = 1000, GRIMOIRE_CHANCE = 1000;

    static boolean morytania(Player p) { return Native950AchievementCrafting.area(p, 3400, 3150, 3839, 3695, 0); }
    static boolean desert(Player p) { return Native950AchievementDesertCombat.desert(p); }
    static boolean wearing(Player p, int slot, int id) {
        Item worn = p.getEquipment() == null ? null : p.getEquipment().getItem(slot);
        return worn != null && worn.getId() == id;
    }
    /** The Envenomed source; the acceptance replaces it to exercise the dose roll without raising an elder varanusaur. */
    static java.util.function.Predicate<Player> envenomedPerk = Native950HerbloreSkills15Doses::envenomedOnFarm;
    static boolean envenomed(Player p) { return envenomedPerk.test(p); }
    static boolean envenomedOnFarm(Player p) {
        byte[] saved = Native950FeatureState.stored(p).get(Native950PofState.TAG);
        return saved != null && Native950PofState.validSaved(saved) && Native950PofPerks.tier(p, Native950PofPerks.Perk.ENVENOMED) >= 1;
    }
    /** The grimoire tier worn in the pocket slot (0 when none). */
    static int grimoireWorn(Player p) { return Native950NecromancyGrimoire.wornTier(p); }

    /** The chance (out of 10000) this player's middle-tier sources give for the four-dose product, 0 when none applies. */
    public static int chance(Player p, int fourDose) {
        if (p == null || fourDose < 1) return 0;
        if (fourDose == PRAYER_RENEWAL_4) return wearing(p, Equipment.SLOT_LEGS, MORYTANIA_LEGS_4) && morytania(p) ? LEGS_CHANCE : 0;
        if (fourDose == SUPER_ANTIFIRE_4) return wearing(p, Equipment.SLOT_AMULET, DESERT_AMULET_4) && desert(p) ? AMULET_CHANCE : 0;
        for (int id : POISON_4) if (id == fourDose) return envenomed(p) ? ENVENOMED_CHANCE : 0;
        if (fourDose == NECROMANCY_4 || fourDose == SUPER_NECROMANCY_4 || fourDose == EXTREME_NECROMANCY_4) {
            int worn = grimoireWorn(p);
            boolean wornQualifies = fourDose == NECROMANCY_4 ? worn >= 1 : fourDose == SUPER_NECROMANCY_4 ? worn >= 2 : worn >= 3;
            if (wornQualifies && Native950AchievementNecromancy.inUm(p)) return GRIMOIRE_CHANCE;
            return Native950NecromancyLupe.grimoireTier(p) >= 4 ? GRIMOIRE_CHANCE : 0;
        }
        return 0;
    }

    /** Cheap pre-check before the dose transaction is planned: could any middle-tier source apply to this player at all? */
    public static boolean any(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        return wearing(p, Equipment.SLOT_LEGS, MORYTANIA_LEGS_4) || wearing(p, Equipment.SLOT_AMULET, DESERT_AMULET_4)
                || grimoireWorn(p) > 0 || envenomed(p) || Native950NecromancyLupe.grimoireTier(p) >= 4;
    }

    public static void verifyCacheBindings() {
        Object[][] names = {{MORYTANIA_LEGS_4, "Morytania legs 4"}, {DESERT_AMULET_4, "Desert amulet 4"}, {PRAYER_RENEWAL_4, "Prayer renewal (4)"},
                {SUPER_ANTIFIRE_4, "Super antifire (4)"}, {NECROMANCY_4, "Necromancy potion (4)"}, {SUPER_NECROMANCY_4, "Super necromancy (4)"},
                {EXTREME_NECROMANCY_4, "Extreme necromancy (4)"}, {2446, "Antipoison (4)"}, {2448, "Super antipoison (4)"}, {5943, "Antipoison+ (4)"},
                {5952, "Antipoison++ (4)"}, {25485, "Weapon poison (4)"}, {25493, "Weapon poison+ (4)"}, {25501, "Weapon poison++ (4)"}, {49115, "Weapon poison+++ (4)"}};
        for (Object[] row : names) {
            com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions((Integer) row[0]);
            if (d == null || !row[1].equals(d.name)) throw new IllegalStateException("Changed 950 four-dose source item " + row[0] + " (" + row[1] + ")");
        }
    }

    /** One roll for the product's middle-tier source (after the outfit missed, before the amulet). */
    static boolean extraDose(Player p, int fourDose) {
        int chance = chance(p, fourDose);
        return chance > 0 && rolls.getAsInt() < chance;
    }
}

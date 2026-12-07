package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/**
 * Slayer equipment rules verified against the RS3 Wiki on 3 October 2026.
 * Protective items must be worn in their actual slot; the bell and crystal chime are carried tools.
 * Turoths and kurasks require a usable leaf-bladed weapon, compatible Slayer ammunition, or Slayer Dart.
 * Sources: Slayer equipment, Turoth, Kurask, Slayer Dart, Mirror shield, Gelatinous abomination.
 */
public final class Native950SlayerEquipment {
    private Native950SlayerEquipment() { }

    static final int LEAF_SPEAR = 4158, LEAF_SWORD = 13290;
    static final int BROAD_ARROW = 4160, BROAD_BOLT = 13280, ROYAL_BOLT = 24336, ASCENSION_BOLT = 28465;

    static String refusal(Player player, int npcId) {
        Native950SlayerAssets.Monster monster = Native950SlayerAssets.monster(npcId);
        if (monster == null) return null;
        Native950SlayerAssets.Gear gear = Native950SlayerAssets.gear(monster.categoryId);
        if (gear == null || gear.protective.length == 0) return null;
        if (player == null || player.getEquipment() == null) return gear.message;
        if (weaponRestricted(monster.categoryId)) return weaponAllowed(player) ? null : gear.message;
        if (carriedTool(monster.categoryId)) return Native950Slayer.holds(player, gear.protective) ? null : gear.message;

        int slot = protectiveSlot(monster.categoryId);
        Item worn = slot < 0 ? null : player.getEquipment().getItem(slot);
        if (worn != null && contains(gear.protective, worn.getId())) return null;
        // Only headgear components of a Slayer helmet inherit its protection.
        if (contains(gear.protective, 13263) && Native950SlayerHelmet.worn(player)) return null;
        if (Native950SlayerMasks.protects(player, gear.protective)) return null;
        if (contains(gear.protective, 4156) && mirrorHeadgear(player)) return null;
        return gear.message;
    }

    static boolean weaponRestricted(int category) { return category == 36 || category == 45; }
    static boolean carriedTool(int category) { return category == 87 || category == 92 || category == 93; }

    /** Equipment slot of each protective family; a backpack item never supplies protection. */
    static int protectiveSlot(int category) {
        switch (category) {
            case 38: case 41: case 49: case 61: return Equipment.SLOT_HAT;
            case 43: case 44: case 70: return Equipment.SLOT_SHIELD;
            case 69: case 111: return Equipment.SLOT_HANDS;
            case 73: return Equipment.SLOT_FEET;
            case 80: return Equipment.SLOT_AMULET;
            default: return -1;
        }
    }

    private static boolean mirrorHeadgear(Player player) {
        Item hat = player.getEquipment().getItem(Equipment.SLOT_HAT);
        if (hat == null) return false;
        if (mirrorMask(hat.getId())) return true;
        if (com.rs.cache.Cache.STORE == null) return false;
        ItemDefinitions definition = Native950CacheItems.definition(hat.getId());
        return definition != null && definition.getEquipSlot() == Equipment.SLOT_HAT
                && !definition.noted && definition.certTemplateId == -1
                && definition.name != null && definition.name.startsWith("Sunglasses (")
                && definition.name.endsWith(")");
    }

    /** Both masks and their upgraded helms replace a mirror shield for basilisks and cockatrice. */
    static boolean mirrorMask(int itemId) { return itemId >= 27618 && itemId <= 27621; }

    static boolean weaponAllowed(Player player) {
        if (player == null || player.getEquipment() == null) return false;
        int weapon = player.getEquipment().getWeaponId();
        if (weapon < 0) return false;
        if (weapon == LEAF_SPEAR || weapon == LEAF_SWORD) return true;
        ItemDefinitions definition = Native950CacheItems.definition(weapon);
        int style = Native950CombatStyles.classify(definition);
        if (style == Native950CombatStyles.MAGIC) {
            Native950Magic.Spell spell = Native950Magic.selected(player);
            return spell != null && spell.struct == Native950MagicSpecials.SLAYER_DART
                    && Native950MagicSpecials.refusal(player, spell) == null;
        }
        if (style != Native950CombatStyles.RANGED) return false;
        Native950RangedWeapons.Profile ranged = Native950RangedWeapons.resolve(weapon);
        if (ranged == null || ranged.offHand()) return false;
        Item ammunition = ammunition(player, ranged);
        return ammunition != null && ammunition.getAmount() > 0 && slayerAmmunition(ammunition.getId())
                && Native950RangedAmmunition.accepts(ranged, ammunition.getId());
    }

    /** Read the same compatible stack the next shot will select, without changing quiver state in an attack gate. */
    private static Item ammunition(Player player, Native950RangedWeapons.Profile weapon) {
        Item equipped = player.getEquipment().getItem(Equipment.SLOT_ARROWS);
        if (equipped == null || !Native950PernixQuiver.used(equipped.getId())) return equipped;
        if (!Native950ItemState.supported(equipped)) return null;
        Native950PernixQuiver.Data data = Native950PernixQuiver.data(equipped);
        int slot = data.selected;
        if (data.amount(slot) < 1 || !Native950RangedAmmunition.accepts(weapon, data.id(slot))) slot = 1 - slot;
        return data.amount(slot) > 0 ? new Item(data.id(slot), data.amount(slot)) : null;
    }

    static boolean slayerAmmunition(int itemId) {
        return itemId == BROAD_ARROW || itemId == BROAD_BOLT || itemId == ROYAL_BOLT || itemId == ASCENSION_BOLT;
    }

    private static boolean contains(int[] ids, int id) {
        for (int candidate : ids) if (candidate == id) return true;
        return false;
    }
}

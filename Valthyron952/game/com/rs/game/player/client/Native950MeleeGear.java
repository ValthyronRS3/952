package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.Map;

/**
 * Everything the melee loop needs from the nineteen worn equipment slots, read generically
 * from the 950 cache rather than from an item table.
 *
 * <ul>
 *   <li>armour rating contribution - param 2870, tenths of a point, summed over every worn item;</li>
 *   <li>equipment strength bonus - param 641, tenths of a life point, over every non-weapon slot;</li>
 *   <li>prayer bonus - param 2946 (read through for the Prayer skill, unused by this loop);</li>
 *   <li>wrong-class accuracy penalty - 1.5x the armour of ranged-class pieces (2822) and 0.8x that
 *       of magic-class (2823) pieces worn in the helm, torso, legs, feet, hands and off-hand slots.
 *       Hybrid armour (param 2824: Void knight, Dragon Rider, anti-dragon shield, Culinaromancer's
 *       gloves) is excluded, as is class-less armour (Hit chance, Equipment penalty);</li>
 *   <li>life point bonus - the explicit param 1326, otherwise the tank-armour slot formula on the
 *       piece's equipment tier (param 4596, else inverted from param 2870);</li>
 *   <li>the off-hand melee weapon, when the shield slot holds one.</li>
 * </ul>
 *
 * <p>r6 combatmath: the classic RS2 (2009scape crush) defence sum this summary used to carry for
 * the NPC retaliation roll is gone - that roll is now the RS3 hit chance against the worn armour
 * above ({@link Native950CombatUnits#npcHitChance}), so no 2009scape table is read in combat.</p>
 */
public final class Native950MeleeGear {
    /** Helm, torso, off-hand, legs, hands and feet carry the wrong-class accuracy penalty. */
    private static final int[] PENALTY_SLOTS = {Equipment.SLOT_HAT, Equipment.SLOT_CHEST, Equipment.SLOT_SHIELD,
            Equipment.SLOT_LEGS, Equipment.SLOT_HANDS, Equipment.SLOT_FEET};

    private Native950MeleeGear() { }

    /** Reads every worn slot, re-checking each item's requirements exactly as the generic path does. */
    public static Summary summarise(Player player) {
        return summarise(player, Native950MeleeFormulas.CLASS_MELEE);
    }

    /**
     * The same worn-equipment summary for another attacking class: the equipment damage bonus comes
     * from that class's cache parameter (641 melee, 643 ranged) and the wrong-class accuracy penalty
     * follows the combat triangle from that class's point of view. Ranged reads no bonus from the
     * ammunition slot: the ammunition's damage is added separately, capped by the weapon tier
     * (Weapon/Ranged weapons, Arrows).
     */
    public static Summary summarise(Player player, int attackClass) {
        int damageParam = attackClass == Native950MeleeFormulas.CLASS_RANGED ? 643 : 641;
        double armour = 0.0D, strength = 0.0D, penalty = 0.0D;
        int prayer = 0, lifePoints = 0;
        Native950MeleeWeapons.Profile offhand = null;
        Item[] worn = player.getEquipment().getItems().getItems();
        for (int slot = 0; slot < worn.length; slot++) {
            Item item = worn[slot];
            if (item == null) continue;
            // Reviewed neutral cosmetics have no combat metadata at all and contribute nothing.
            if (Native950CosmeticEquipment.isNeutralCosmeticEquipment(item.getId(), slot)) continue;
            Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(item.getId());
            if (type == null) throw new IllegalArgumentException("An equipped item has invalid current-cache metadata.");
            for (Map.Entry<Integer, Integer> requirement : type.requirements.entrySet())
                if (player.getSkills().getLevelForXp(requirement.getKey()) < requirement.getValue())
                    throw new IllegalArgumentException("You need " + Skills.SKILL_NAME[requirement.getKey()] + " "
                            + requirement.getValue() + " to use " + type.name + ".");
            ItemDefinitions definition = Native950CacheItems.definition(item.getId());
            armour += definition.getCSOpcode(2870, 0) / 10.0D;
            prayer += definition.getCSOpcode(2946, 0);
            boolean ammunitionSlot = slot == Equipment.SLOT_ARROWS
                    && attackClass == Native950MeleeFormulas.CLASS_RANGED;
            if (!handSlot(slot, definition) && !ammunitionSlot)
                strength += definition.getCSOpcode(damageParam, 0) / 10.0D;
            penalty += wrongClassPenalty(slot, definition, attackClass);
            lifePoints += lifePoints(slot, definition);
            if (slot == Equipment.SLOT_SHIELD && definition.getCSOpcode(2825, 0) == 1)
                offhand = Native950MeleeWeapons.resolve(item.getId());
        }
        return new Summary(armour, strength, penalty, prayer, lifePoints, offhand);
    }

    /** Engine-HP form of the worn life point bonus; Player.getMaxHitpoints adds it directly. */
    public static int lifeBonusEngine(Player player) {
        int lifePoints = 0;
        Item[] worn = player.getEquipment().getItems().getItems();
        for (int slot = 0; slot < worn.length; slot++) {
            Item item = worn[slot];
            if (item == null) continue;
            ItemDefinitions definition;
            try { definition = Native950CacheItems.definition(item.getId()); }
            catch (RuntimeException unreadable) { continue; }
            if (definition == null || !definition.loaded) continue;
            lifePoints += lifePoints(slot, definition);
        }
        return lifePoints / 10;
    }

    /** Recomputes the worn life point bonus after an equipment change or on attach. */
    public static void refreshLifeBonus(Player player) {
        if (player == null || !player.isNative950() || com.rs.cache.Cache.STORE == null) return;
        int bonus;
        try { bonus = lifeBonusEngine(player); }
        catch (RuntimeException unavailable) { return; }
        if (bonus == player.getEquipment().getEquipmentHpIncrease()) return;
        player.getEquipment().setEquipmentHpIncrease(bonus);
        if (player.getHitpoints() > player.getMaxHitpoints()) player.setHitpoints(player.getMaxHitpoints());
        player.refreshHitPoints();
    }

    private static boolean handSlot(int slot, ItemDefinitions definition) {
        if (slot == Equipment.SLOT_WEAPON) return true;
        return slot == Equipment.SLOT_SHIELD && (definition.getCSOpcode(2825, 0) == 1
                || definition.getCSOpcode(2826, 0) == 1 || definition.getCSOpcode(2827, 0) == 1);
    }

    static double wrongClassPenalty(int slot, ItemDefinitions definition, int attackClass) {
        boolean penalised = false;
        for (int candidate : PENALTY_SLOTS) if (candidate == slot) { penalised = true; break; }
        if (!penalised) return 0.0D;
        double armour = definition.getCSOpcode(2870, 0) / 10.0D;
        if (armour <= 0.0D || definition.getCSOpcode(2824, 0) == 1) return 0.0D;
        // "Wearing armour from the class you are strong against (ie. if using Melee, this is Ranged)
        // ... 3/2 the item's armour stat. Wearing any other wrong style of armour ... 4/5"
        // (Hit chance, Equipment penalty). Melee is strong against ranged, ranged against magic.
        // Armour of the attacker's own class, hybrid (param 2824) and class-less pieces carry none.
        int armourClass = definition.getCSOpcode(2821, 0) == 1 ? Native950MeleeFormulas.CLASS_MELEE
                : definition.getCSOpcode(2822, 0) == 1 ? Native950MeleeFormulas.CLASS_RANGED
                : definition.getCSOpcode(2823, 0) == 1 ? Native950MeleeFormulas.CLASS_MAGIC
                : definition.getCSOpcode(8897, 0) == 1 ? Native950MeleeFormulas.CLASS_NECROMANCY
                : Native950MeleeFormulas.CLASS_NONE;
        if (armourClass == Native950MeleeFormulas.CLASS_NONE || armourClass == attackClass) return 0.0D;
        // Hit chance, revision37172355: Necromancy suffers 1.5x against every foreign class;
        // the other styles suffer 0.8x when wearing Necromancy armour.
        return attackClass == Native950MeleeFormulas.CLASS_NECROMANCY
                || armourClass == Native950MeleeFormulas.beatenBy(attackClass) ? 1.5D * armour : 0.8D * armour;
    }

    /** Life points one worn piece adds: explicit param 1326, else the tank-armour slot formula. */
    static int lifePoints(int slot, ItemDefinitions definition) {
        int explicit = definition.getCSOpcode(1326, 0);
        if (explicit > 0) return explicit;
        // Power armour trades its life bonus for a damage bonus unless it states one explicitly.
        // The bonus is stored per class, so every class parameter has to be read here: 641 melee,
        // 643 ranged, 965 magic (reports/ranged.md section 12) and 8881 Necromancy, the last only
        // meaningful alongside the Necromancy armour flag 8897 (reports/necromancy.md).
        if (definition.getCSOpcode(641, 0) > 0 || definition.getCSOpcode(643, 0) > 0
                || definition.getCSOpcode(965, 0) > 0) return 0;
        if (definition.getCSOpcode(8897, 0) == 1 && definition.getCSOpcode(8881, 0) > 0) return 0;
        // Hybrid armour (param 2824) and class-less pieces have no life point bonus at all
        // (Equipment tier, Armour tier penalty: hybrid life point bonus = 0). Necromancy armour
        // is its own class, param 8897, never one of 2821..2824 (see reports/necromancy.md).
        boolean armourClass = definition.getCSOpcode(2821, 0) == 1 || definition.getCSOpcode(2822, 0) == 1
                || definition.getCSOpcode(2823, 0) == 1 || definition.getCSOpcode(8897, 0) == 1;
        if (!armourClass) return 0;
        int tier = definition.getCSOpcode(4596, -1);
        if (tier <= 0) tier = Native950MeleeFormulas.tierFromArmour(slot, definition.getCSOpcode(2870, 0));
        return tier <= 0 ? 0 : Native950MeleeFormulas.tankLifePoints(slot, tier);
    }

    /** Immutable per-swing snapshot of the worn equipment. */
    public static final class Summary {
        public final double armour, strengthBonus, wrongClassPenalty;
        public final int prayerBonus, lifePoints;
        public final Native950MeleeWeapons.Profile offhand;
        Summary(double armour, double strengthBonus, double wrongClassPenalty, int prayerBonus,
                int lifePoints, Native950MeleeWeapons.Profile offhand) {
            this.armour = armour; this.strengthBonus = strengthBonus; this.wrongClassPenalty = wrongClassPenalty;
            this.prayerBonus = prayerBonus; this.lifePoints = lifePoints;
            this.offhand = offhand;
        }
    }
}

package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * A player's ranged fighting contract for one swing: the weapon in each hand, the equipped
 * ammunition, the worn-equipment summary and the boosted Ranged/Defence levels, plus the wiki
 * accuracy, hit chance and loadout damage derived from them.
 *
 * <p>Arrows and bolts "do not affect accuracy, they only add damage bonuses", capped at the lower
 * of the weapon and ammunition tier (Weapon/Ranged weapons, Arrows). Dual wielding takes accuracy
 * from the main hand only, gives the off-hand half the damage and uses the shorter of the two
 * attack ranges (Dual wielding, Attack range); an off-hand crossbow fires the bolts in the shared
 * ammunition slot (Off-hand crossbow).</p>
 *
 * <p>r6 combatmath: a shot is the Ranged basic attack, 90 %-110 % of ranged ability damage scaled
 * by the retail hit chance ({@link Native950BasicAttack}; Ranged (ability); Hit chance). The Legacy
 * Combat Mode window this class used to roll was removed from the game on 2 March 2026 (Classic
 * Modes) and from every live path here.</p>
 */
public final class Native950RangedLoadout {
    public final Native950RangedWeapons.Profile main;
    /** The off-hand ranged weapon when dual wielding, otherwise null. */
    public final Native950RangedWeapons.Profile offhand;
    /** The equipped ammunition when it fits the main hand, otherwise null. */
    public final Native950RangedAmmunition.Round ammunition;
    public final Native950MeleeGear.Summary gear;
    public final int rangedLevel, defenceLevel;
    private int prayerAccuracy;
    private double prayerAccuracyExtra,prayerArmourExtra;

    Native950RangedLoadout(Native950RangedWeapons.Profile main, Native950RangedWeapons.Profile offhand,
            Native950RangedAmmunition.Round ammunition, Native950MeleeGear.Summary gear,
            int rangedLevel, int defenceLevel) {
        this.main = main; this.offhand = offhand; this.ammunition = ammunition; this.gear = gear;
        this.rangedLevel = rangedLevel; this.defenceLevel = defenceLevel;
    }

    /** Builds the ranged loadout, or returns null when the wielded item is not a ranged weapon. */
    public static Native950RangedLoadout of(Player player) {
        Native950RangedWeapons.Profile main = Native950RangedWeapons.resolve(player.getEquipment().getWeaponId());
        if (main == null || main.offHand()) return null;
        Native950MeleeGear.Summary gear = Native950MeleeGear.summarise(player, Native950MeleeFormulas.CLASS_RANGED);
        Native950RangedWeapons.Profile offhand = null;
        if (!main.twoHanded()) {
            Item shield = player.getEquipment().getItem(Equipment.SLOT_SHIELD);
            Native950RangedWeapons.Profile candidate = shield == null ? null
                    : Native950RangedWeapons.resolve(shield.getId());
            // Only a ranged off-hand of the same family fights alongside a ranged main hand.
            if (candidate != null && candidate.offHand() && candidate.family == main.family) offhand = candidate;
        }
        Native950RangedLoadout result=new Native950RangedLoadout(main, offhand, round(player, main), gear,
                player.getSkills().getLevel(Skills.RANGE), Native950CombatPrayer.level(player,Skills.DEFENCE));
        result.prayerAccuracy=Native950CombatPrayer.level(player,Skills.RANGE)-result.rangedLevel;
        result.prayerAccuracyExtra=Native950Zealots.ratingExtra(player,Skills.RANGE);
        result.prayerArmourExtra=Native950Zealots.ratingExtra(player,Skills.DEFENCE);
        return result;
    }

    private static Native950RangedAmmunition.Round round(Player player, Native950RangedWeapons.Profile main) {
        Item ammo = Native950PernixQuiver.ammunition(player, main);
        if (ammo == null || ammo.getAmount() < 1) return null;
        return Native950RangedAmmunition.accepts(main, ammo.getId())
                ? Native950RangedAmmunition.resolve(ammo.getId()) : null;
    }

    /** Attack range: the shorter of the two weapons when dual wielding. */
    public int range() {
        return Native950RangedFormulas.dualRange(main.range, offhand == null ? 0 : offhand.range);
    }

    /** Damage the equipped ammunition adds, in cache param 643 units, capped by the weapon tier. */
    public int ammunitionDamage() {
        if (ammunition == null) return 0;
        return Native950RangedFormulas.ammunitionDamage(main.tier, ammunition.damage643);
    }

    /** Accuracy: f(Ranged) + weapon accuracy - the wrong-class equipment penalty, main hand only. */
    public int accuracy() {
        return (int)Math.max(0,Math.floor(Native950MeleeFormulas.levelBonus(rangedLevel+prayerAccuracy)+prayerAccuracyExtra+Math.max(0,main.accuracy)-Math.max(0,gear.wrongClassPenalty)));
    }

    /** Loadout damage of one hand, in life points. */
    public double loadoutDamage(Native950RangedWeapons.Profile hand) {
        return Native950RangedFormulas.loadoutDamage(hand.damage643, ammunitionDamage(), hand.hand,
                hand.speed, rangedLevel, gear.strengthBonus);
    }

    /**
     * Hit chance against a resolved creature, as a fraction of one. The weakness affinity uses the
     * striking hand's ammunition style (8 arrows, 9 bolts, 10 thrown - the same code space as the
     * creature's param 2848), but the accuracy value is always the main hand's (Dual wielding).
     */
    public double hitChance(Native950RangedWeapons.Profile hand, Native950NpcCombatProfile target) {
        return hitChance(hand, target, target.defenceLevel);
    }

    /** As above with the creature's Defence level after prayer drains (sap/leech/anguish curses). */
    public double hitChance(Native950RangedWeapons.Profile hand, Native950NpcCombatProfile target, int defenceLevel) {
        return Math.min(1,rawHitChance(hand,target,defenceLevel));
    }
    double rawHitChance(Native950RangedWeapons.Profile hand,Native950NpcCombatProfile target,int defenceLevel){
        int affinity = Native950MeleeFormulas.affinity(target.weaknessType, target.combatClass,
                Native950MeleeFormulas.CLASS_RANGED, hand.attackType, target.affinities());
        return Native950MeleeFormulas.rawHitChance(affinity, accuracy(),
                Native950MeleeFormulas.armourRating(target.cacheArmour, defenceLevel));
    }

    /** The player's own armour rating (worn armour + f(Defence incl. prayer levels)), the d of an NPC's hit chance. */
    public int armourRating() {
        return (int)Math.max(0,Math.floor(Math.max(0,gear.armour)+Native950MeleeFormulas.levelBonus(defenceLevel)+prayerArmourExtra));
    }

    /**
     * Why this loadout cannot fire right now, or null. Bows and crossbows need matching ammunition
     * in slot 13; chargebows, thrown weapons and powered weapons supply their own.
     */
    public String costRefusal(Player player) { return costRefusal(player, main); }

    /** The same check for one hand; the off-hand shares the ammunition slot (Off-hand crossbow). */
    public String costRefusal(Player player, Native950RangedWeapons.Profile hand) {
        if (hand.thrown()) {
            int slot = hand == offhand ? Equipment.SLOT_SHIELD : Equipment.SLOT_WEAPON;
            Item held = player.getEquipment().getItem(slot);
            if (held == null || held.getAmount() < 1)
                return slot == Equipment.SLOT_WEAPON ? "Equip more thrown weapons before attacking." : null;
            if (held.getAttributes() != null || held.getCharges() != 0 || held.getInventionData() != null)
                return "That thrown weapon needs a depletion policy that is not available yet.";
            return null;
        }
        if (!hand.needsAmmunition()) return null;
        Item ammo = Native950PernixQuiver.ammunition(player, hand);
        if (ammo == null || ammo.getAmount() < 1) return "Equip ammunition before attacking.";
        if (!Native950RangedAmmunition.accepts(hand, ammo.getId()))
            return Native950RangedAmmunition.refusal(hand, ammo.getId());
        return null;
    }

    /**
     * Fires one shot of the given hand: decides the fired unit's fate, debits it unless an Ava's
     * device or the bolt-rack rule keeps it, and drops it under the target when it neither breaks
     * nor is collected. A hand that supplies its own ammunition spends nothing.
     *
     * @param groundTile where a recovered unit lands, or null to discard it
     * @param breakRoll  a uniform sample in [0,1] for the break chance
     * @return false when the shot could not be paid for
     */
    public boolean fire(Player player, com.rs.game.WorldTile groundTile,
            Native950RangedWeapons.Profile hand, double breakRoll) {
        return fire(player,groundTile,hand,breakRoll,null,false);
    }
    /** Actual target and accepted basic/auto identity are required by Fareed's ammunition heat. */
    boolean fire(Player player, com.rs.game.WorldTile groundTile,
            Native950RangedWeapons.Profile hand, double breakRoll, com.rs.game.npc.NPC target, boolean basic) {
        if (costRefusal(player, hand) != null) return false;
        int slot, itemId;
        if (hand.thrown()) {
            slot = hand == offhand ? Equipment.SLOT_SHIELD : Equipment.SLOT_WEAPON;
            Item held = player.getEquipment().getItem(slot);
            if (held == null) return hand == offhand;
            itemId = held.getId();
        } else if (hand.needsAmmunition() || (hand.optionalAmmunition() && ammunition != null)) {
            slot = Equipment.SLOT_ARROWS;
            Item ammo = Native950PernixQuiver.ammunition(player, hand);
            if (ammo == null || !Native950RangedAmmunition.accepts(hand, ammo.getId())) return true;
            itemId = ammo.getId();
        } else return true; // Powered weapons and a chargebow with no usable arrows spend nothing.
        boolean heated=basic&&Native950QDesertSmoke.ammunition(player,target);
        Native950RangedShots.Fate fate = heated?Native950RangedShots.Fate.DROPPED:Native950RangedAmmoEconomy.fate(player,itemId,collectsAmmunition(player),breakRoll);
        if (fate == Native950RangedShots.Fate.RETURNED) return true;
        Native950Containers containers = Native950Skilling.containers(player);
        if (containers == null) return false;
        if(slot==Equipment.SLOT_ARROWS&&Native950PernixQuiver.equipped(player)){if(!Native950PernixQuiver.consume(player,itemId))return false;}
        else if(!containers.consumeEquipment(slot,itemId,1))return false;
        if (fate == Native950RangedShots.Fate.DROPPED) Native950RangedShots.drop(player, groundTile, heated&&itemId!=78?592:itemId);
        return true;
    }

    /** True when the item definition is one of the three Ava's devices. */
    static boolean avasDevice(int itemId) {
        return itemId == 10498 || itemId == 10499 || itemId == 20068;
    }

    /**
     * True when the player wears an Ava's device. "Ava's devices ... automatically pick up most
     * ammunition fired" (Ava's attractor/accumulator/alerter); the level-50 passive that follows
     * Animal Magnetism needs quest state this server does not model, so only the worn device counts.
     */
    public static boolean collectsAmmunition(Player player) {
        Item cape = player.getEquipment().getItem(Equipment.SLOT_CAPE);
        return cape != null && avasDevice(cape.getId());
    }

    /** Human-readable summary used by the acceptance program and the dev commands. */
    @Override public String toString() {
        ItemDefinitions definition = Native950CacheItems.definition(main.itemId);
        return (definition == null ? main.name : definition.getName().trim())
                + " acc=" + accuracy() + " dmg=" + String.format(java.util.Locale.ROOT, "%.1f", loadoutDamage(main))
                + " range=" + range() + " speed=" + main.speed
                + (offhand == null ? "" : " + " + offhand.name)
                + (ammunition == null ? "" : " + " + ammunition.name + "(" + ammunitionDamage() + ")");
    }
}

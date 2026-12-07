package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * A player's melee fighting contract for one swing: the weapon in each hand, the worn-equipment
 * summary and the boosted Attack/Strength/Defence levels, plus the wiki accuracy, hit chance and
 * loadout damage derived from them.
 *
 * <p>Swing damage (r6 combatmath). This cache is after the 2 March 2026 Combat Style
 * Modernisation, when "auto-attacks were removed from the game and replaced by basic attacks"
 * (Auto-attack) and Classic (formerly Legacy) Combat Mode stopped using its 230 % window ("it now
 * uses the regular ability damage stat", Classic Modes). The ordinary swing is therefore the melee
 * basic attack on ability damage, {@link Native950BasicAttack}; the former global
 * {@code LEGACY_AUTO_ATTACKS} switch and this class's auto-attack roll are gone. The pre-2026
 * "Combat Stats" loadout damage below is kept as the loadout statistic, not as a swing.</p>
 */
public final class Native950MeleeLoadout {
    public final Native950MeleeWeapons.Profile main;
    public final Native950MeleeGear.Summary gear;
    public final int attackLevel, strengthLevel, defenceLevel;
    private double prayerAccuracyExtra,prayerArmourExtra;

    Native950MeleeLoadout(Native950MeleeWeapons.Profile main, Native950MeleeGear.Summary gear,
            int attackLevel, int strengthLevel, int defenceLevel) {
        this.main = main; this.gear = gear;
        this.attackLevel = attackLevel; this.strengthLevel = strengthLevel; this.defenceLevel = defenceLevel;
    }

    /** Builds the melee loadout, or returns null when the wielded item is not a melee weapon. */
    public static Native950MeleeLoadout of(Player player) {
        int weapon = player.getEquipment().getWeaponId();
        Native950MeleeWeapons.Profile main = Native950MeleeWeapons.resolve(weapon);
        if (main == null) return null;
        Native950MeleeGear.Summary gear = Native950MeleeGear.summarise(player);
        Native950MeleeLoadout result=new Native950MeleeLoadout(main, gear,
                Native950CombatPrayer.level(player,Skills.ATTACK),
                player.getSkills().getLevel(Skills.STRENGTH),
                Native950CombatPrayer.level(player,Skills.DEFENCE));
        result.prayerAccuracyExtra=Native950Zealots.ratingExtra(player,Skills.ATTACK);
        result.prayerArmourExtra=Native950Zealots.ratingExtra(player,Skills.DEFENCE);
        return result;
    }

    /** The off-hand melee weapon when dual wielding, otherwise null. */
    public Native950MeleeWeapons.Profile offhand() {
        return main.twoHanded() ? null : gear.offhand;
    }

    /** Accuracy of one hand: f(Attack) + weapon accuracy - the wrong-class equipment penalty. */
    public int accuracy(Native950MeleeWeapons.Profile hand) {
        return (int)Math.max(0,Math.floor(Native950MeleeFormulas.levelBonus(attackLevel)+prayerAccuracyExtra+Math.max(0,hand.accuracy)-Math.max(0,gear.wrongClassPenalty)));
    }

    /** Loadout damage of one hand, in life points. */
    public double loadoutDamage(Native950MeleeWeapons.Profile hand) {
        return Native950MeleeFormulas.loadoutDamage(hand.damage641, hand.hand, hand.speed,
                strengthLevel, gear.strengthBonus);
    }

    /**
     * Hit chance of one hand against a resolved creature, as a fraction of one. The attack type
     * (and so the weakness affinity) is the striking hand's own, but the accuracy value is always
     * the main hand's: "Only the main-hand contributes to accuracy" (Dual wielding).
     */
    public double hitChance(Native950MeleeWeapons.Profile hand, Native950NpcCombatProfile target) {
        return hitChance(hand, target, target.defenceLevel);
    }

    /** As above with the creature's Defence level after prayer drains (sap/leech/turmoil curses). */
    public double hitChance(Native950MeleeWeapons.Profile hand, Native950NpcCombatProfile target, int defenceLevel) {
        return Math.min(1,rawHitChance(hand,target,defenceLevel));
    }
    double rawHitChance(Native950MeleeWeapons.Profile hand,Native950NpcCombatProfile target,int defenceLevel){
        int affinity = Native950MeleeFormulas.affinity(target.weaknessType, target.combatClass,
                Native950MeleeFormulas.CLASS_MELEE, hand.attackType, target.affinities());
        return Native950MeleeFormulas.rawHitChance(affinity, accuracy(main),
                Native950MeleeFormulas.armourRating(target.cacheArmour, defenceLevel));
    }

    /** The player's own armour rating (worn armour + f(Defence incl. prayer levels)), the d of an NPC's hit chance. */
    public int armourRating() {
        return (int)Math.max(0,Math.floor(Math.max(0,gear.armour)+Native950MeleeFormulas.levelBonus(defenceLevel)+prayerArmourExtra));
    }

}

package com.rs.game.player.client;

/**
 * Pure RuneScape 3 Ranged arithmetic layered on {@link Native950MeleeFormulas}: the ammunition
 * damage cap, the chinchompa explosion and the ammunition break chance. No cache, no engine and no
 * player state, so every value is unit-testable.
 *
 * <p>Sources (RuneScape Wiki, RS3):</p>
 * <ul>
 *   <li>{@code Weapon/Ranged weapons} (Arrows) - "Arrows ... do not affect accuracy, they only add
 *       damage bonuses ... if a tier 50 bow is used with tier 60 arrows, the damage added by the
 *       arrows will be tier 50 (the lower level between the weapon and ammunition)". The 950 cache
 *       stores ammunition damage in param 643 as exactly {@code 96 x tier} tenths of a life point
 *       (bronze arrow 480 = tier 5, rune arrow 4800 = tier 50, primal arrow 9600 = tier 100), so
 *       the cap is {@code min(param 643, 96 x weapon tier)}.</li>
 *   <li>{@code Chargebow (bow type)} - chargebows supply their own ammunition; equipped arrows are
 *       still consumed and still cap the damage at the lower of the two tiers.</li>
 *   <li>{@code Arrows}, {@code Bolts} - 15 % chance to break per shot (20 % before the 9 March 2026
 *       patch, which is the rule this 2024 cache shipped with); the rest land under the target.</li>
 *   <li>{@code Chinchompa (weapon)} - a 3x3 explosion around the target hits up to nine further
 *       creatures for 90 %-110 % of the damage.</li>
 *   <li>{@code Dual wielding} - the off-hand deals 50 % of main-hand damage and contributes no
 *       accuracy; the attack range is the shorter of the two weapons ({@code Attack range}).</li>
 * </ul>
 */
public final class Native950RangedFormulas {
    /** Weapon families, taken from the weapon struct (item param 686). */
    public static final int FAMILY_ARROW = 1, FAMILY_CHARGE = 2, FAMILY_BOLT = 3,
            FAMILY_THROWN = 4, FAMILY_POWERED = 5, FAMILY_CHINCHOMPA = 6;
    /** Ammunition kinds; {@code KIND_OTHER} is fired by nothing without an explicit rule row. */
    public static final int KIND_OTHER = 0, KIND_ARROW = 1, KIND_BOLT = 2;
    /** Cache param 643 units (tenths of a life point) that one tier of ammunition is worth. */
    public static final int AMMUNITION_DAMAGE_PER_TIER = 96;
    /** Wiki break chance per shot; the 2024 rule this cache shipped with was 20 %. */
    public static final double BREAK_CHANCE = 0.15D, BREAK_CHANCE_2024 = 0.20D;
    /** A chinchompa explosion hits the target and up to nine further creatures. */
    public static final int CHINCHOMPA_EXTRA_TARGETS = 9;
    /** Ranged is level 1 to 120 ({@code Ranged} infobox). */
    public static final int MAXIMUM_LEVEL = 120;

    private Native950RangedFormulas() { }

    /**
     * Damage the equipped ammunition adds, in cache param 643 units, capped at the weapon's tier.
     *
     * @param weaponTier    the weapon's damage tier (item param 23, else its Ranged requirement)
     * @param ammoDamage643 the ammunition's param 643
     */
    public static int ammunitionDamage(int weaponTier, int ammoDamage643) {
        if (ammoDamage643 <= 0 || weaponTier <= 0) return 0;
        return Math.min(ammoDamage643, AMMUNITION_DAMAGE_PER_TIER * Math.min(MAXIMUM_LEVEL, weaponTier));
    }

    /**
     * Loadout damage of one hand, in life points: the weapon's own damage plus the capped
     * ammunition damage, the Ranged skill bonus and the scaled equipment damage bonus.
     *
     * @param weaponDamage643 the weapon's param 643 (0 for crossbows, whose bolts carry it all)
     * @param ammoDamage643   the already-capped ammunition damage, or 0 when no ammunition is used
     * @param hand            {@link Native950MeleeFormulas#MAIN_HAND}, {@code OFF_HAND} or {@code TWO_HAND}
     * @param strengthBonus   the summed ranged damage bonus of the worn armour, in life points
     */
    public static double loadoutDamage(int weaponDamage643, int ammoDamage643, int hand, int speedTicks,
            int rangedLevel, double strengthBonus) {
        return Native950MeleeFormulas.weaponDamage(weaponDamage643, hand)
                + Native950MeleeFormulas.weaponDamage(ammoDamage643, hand)
                + Native950MeleeFormulas.skillBonus(rangedLevel, hand, speedTicks)
                + Native950MeleeFormulas.strengthBonusScaled(strengthBonus, hand, speedTicks);
    }

    /** Damage one further creature takes from a chinchompa explosion: 90 %-110 % of the primary hit. */
    public static int chinchompaSplash(int primaryEngineDamage, double unit) {
        if (primaryEngineDamage <= 0) return 0;
        double sample = Math.max(0.0D, Math.min(1.0D, unit));
        return (int) Math.floor(primaryEngineDamage * (0.9D + 0.2D * sample));
    }

    /** True when this shot destroys the unit rather than dropping it under the target. */
    public static boolean breaks(double unit) {
        return unit < BREAK_CHANCE;
    }

    /** Attack range when dual wielding: the shorter of the two weapons ({@code Attack range}). */
    public static int dualRange(int mainRange, int offHandRange) {
        return offHandRange <= 0 ? mainRange : Math.min(mainRange, offHandRange);
    }
}

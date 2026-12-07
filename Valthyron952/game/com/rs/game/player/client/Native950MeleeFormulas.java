package com.rs.game.player.client;

/**
 * Pure RuneScape 3 (2024-2025 era) melee arithmetic: accuracy, armour rating, affinity,
 * hit chance with damage potential, loadout damage, the auto-attack roll and combat
 * experience. No cache, no engine and no player state, so every value is unit-testable.
 *
 * <p>Units. The wiki works in life points (LP); the Valthyron engine stores one tenth of a
 * life point ("engine HP", the client multiplies by ten). Everything in this class is in
 * life points except the two methods whose names say {@code engine}.</p>
 *
 * <p>Sources (RuneScape Wiki, RS3):</p>
 * <ul>
 *   <li>{@code Hit chance} - H = Aff x a / d capped at 100 %, f(x) = x^3/1250 + 4x + 40,
 *       weapon tier bonus 2.5 f(t), armour rating = armour + f(Defence), the 1.5x/0.8x
 *       wrong-class equipment penalty, and PvM damage potential (scale by H, miss below 1 %).</li>
 *   <li>{@code Affinity} - 90 specific weakness, 70 weak class, 60 neutral, 50 strong class.</li>
 *   <li>{@code Combat Stats} (Formulae) - damage = Weapon + Skill bonus + Strength bonus,
 *       the nine skill coefficients and the H (1 / 0.5 / 1.5) and S (1 / 1.2 / 1.5) multipliers.</li>
 *   <li>{@code Equipment tier} - weapon accuracy t^3/500 + 10t + 100, weapon damage 9.6t /
 *       12.25t / 14.9t (main hand), half that off hand, 1.5x two handed, armour value per slot
 *       and the tank-armour life point bonus.</li>
 *   <li>r6 combatmath: the auto-attack windows this class used to hold (20 %-100 % EoC, 33 %-230 %
 *       Legacy) are gone. {@code Auto-attack}: "With the combat style modernisation update in March
 *       2026, auto-attacks were removed from the game and replaced by basic attacks"; {@code Classic
 *       Modes} (formerly Legacy Mode), 2 March 2026: "The unique damage bonus and damage range of
 *       legacy combat mode was removed". The swing is {@link Native950BasicAttack}.</li>
 *   <li>{@code Experience} (Combat experience) and {@code Constitution} (Training) - the kill
 *       pays LP/20 combat experience split equally among the selected skills, plus
 *       experience x 0.33 truncated to a tenth for Constitution, by damage share.</li>
 * </ul>
 */
public final class Native950MeleeFormulas {
    /** Attack types, identical to the cache's param 2853 and to Combat.STAB/SLASH/CRUSH_STYLE. */
    public static final int STAB = 5, SLASH = 6, CRUSH = 7;
    /** Handedness used by the damage coefficients. */
    public static final int MAIN_HAND = 0, OFF_HAND = 1, TWO_HAND = 2;
    /**
     * Combat classes. Item armour classes are cache params 2821 melee, 2822 ranged, 2823 magic,
     * 2824 hybrid (all-class) and 8897 necromancy; NPC combat class is param 26. All five are
     * mutually exclusive over the 19,886 wearable rows of the 950 cache, and necromancy armour
     * (Deathwarden, Deathdealer, the Kal-Mor capes) carries 8897 and none of 2821..2824 - it is
     * a fifth class, not class-less. See reports/necromancy.md for the cross-tabulation.
     */
    public static final int CLASS_NONE = 0, CLASS_MELEE = 1, CLASS_RANGED = 2, CLASS_MAGIC = 3, CLASS_NECROMANCY = 4;
    /** Default monster affinities when params 2849..2852 are absent (Hit chance, Monster affinity). */
    public static final int AFFINITY_WEAKNESS = 90, AFFINITY_WEAK_CLASS = 70,
            AFFINITY_NEUTRAL = 60, AFFINITY_STRONG_CLASS = 50;
    /** Below one percent hit chance every attack misses outright (Hit chance, damage potential). */
    public static final double MINIMUM_HIT_CHANCE = 0.01D;

    private Native950MeleeFormulas() { }

    /** f(x) = x^3/1250 + 4x + 40, rounded down (Hit chance, Level bonus). */
    public static int levelBonus(int level) {
        long l = Math.max(0, Math.min(1000, level));
        return (int) Math.floor((l * l * l) / 1250.0D + 4.0D * l + 40.0D);
    }

    /**
     * Weapon accuracy of an equipment tier, t^3/500 + 10t + 100 (Equipment tier, Weapon accuracy).
     * The wiki prints this as "2.5 f(t) rounded down" but its own table and every 950 cache row
     * (tier 75 = 1694, tier 99 = 3031) are the rounded value, so the cache figure is reproduced.
     * The runtime never calls this: it reads the stored accuracy from item param 3267.
     */
    public static int weaponAccuracyForTier(int tier) {
        long t = Math.max(0, Math.min(1000, tier));
        return (int) Math.round((t * t * t) / 500.0D + 10.0D * t + 100.0D);
    }

    /** Accuracy a = f(Attack level) + weapon accuracy - wrong-class equipment penalty, never below 0. */
    public static int accuracy(int attackLevel, int weaponAccuracy, double equipmentPenalty) {
        double value = levelBonus(attackLevel) + Math.max(0, weaponAccuracy) - Math.max(0.0D, equipmentPenalty);
        return (int) Math.max(0.0D, Math.floor(value));
    }

    /** Target armour rating d = armour + f(Defence level), rounded down (Hit chance, Armour rating). */
    public static int armourRating(double armour, int defenceLevel) {
        return (int) Math.max(0.0D, Math.floor(Math.max(0.0D, armour) + levelBonus(defenceLevel)));
    }

    /**
     * Monster affinity for an incoming attack.
     *
     * <p>The four cache slots are role ordered, not style ordered: the abyssal demon (a melee
     * creature weak to slash) stores 2848 = 6 and the wiki infobox reads aff_weakness 90,
     * aff_magic 70, aff_melee 60, aff_ranged 50 - exactly params 2849..2852.</p>
     *
     * @param weakness       NPC param 2848 (5 stab, 6 slash, 7 crush; other codes are the
     *                       elemental, ranged and necromancy weaknesses), or -1 when absent
     * @param targetClass    NPC param 26: 1 melee, 2 ranged, 3 magic, 17 necromancy
     * @param attackClass    the attacker's combat class
     * @param attackType     the attacker's attack type (5/6/7 for melee), or -1
     * @param affinities     params 2849..2852 in role order (weakness, weak class, neutral,
     *                       strong class); a negative entry falls back to the wiki default
     */
    public static int affinity(int weakness, int targetClass, int attackClass, int attackType, int[] affinities) {
        int weaknessAffinity = slot(affinities, 0, AFFINITY_WEAKNESS);
        int weakClass = slot(affinities, 1, AFFINITY_WEAK_CLASS);
        int neutral = slot(affinities, 2, AFFINITY_NEUTRAL);
        int strongClass = slot(affinities, 3, AFFINITY_STRONG_CLASS);
        if (attackType > 0 && weakness == attackType) return weaknessAffinity;
        // Necromancy always takes the middle (neutral) value; it is outside the combat triangle.
        if (attackClass == CLASS_NECROMANCY || targetClass == CLASS_NECROMANCY) return neutral;
        if (targetClass == beatenBy(attackClass)) return weakClass;
        if (targetClass == beats(attackClass)) return strongClass;
        return neutral;
    }

    /** The combat triangle: melee beats ranged, ranged beats magic, magic beats melee. */
    static int beatenBy(int attackClass) {
        return attackClass == CLASS_MELEE ? CLASS_RANGED : attackClass == CLASS_RANGED ? CLASS_MAGIC
                : attackClass == CLASS_MAGIC ? CLASS_MELEE : CLASS_NONE;
    }
    static int beats(int attackClass) {
        return attackClass == CLASS_MELEE ? CLASS_MAGIC : attackClass == CLASS_RANGED ? CLASS_MELEE
                : attackClass == CLASS_MAGIC ? CLASS_RANGED : CLASS_NONE;
    }
    private static int slot(int[] values, int index, int fallback) {
        return values == null || values.length <= index || values[index] < 0 ? fallback : values[index];
    }

    /** H = Aff x a / d as a fraction of one, capped at 100 %. */
    public static double hitChance(int affinity, int accuracy, int armourRating) {
        return Math.min(1.0D,rawHitChance(affinity,accuracy,armourRating));
    }
    /** Keep the uncapped ratio until every accuracy/hit-chance modifier has been composed. */
    static double rawHitChance(int affinity,int accuracy,int armourRating){
        if (affinity <= 0 || accuracy <= 0) return 0.0D;
        if (armourRating <= 0) return 1.0D;
        return (affinity * (double) accuracy) / (100.0D * armourRating);
    }

    /** PvM damage potential: damage scales with H, and below one percent every attack misses. */
    public static double damagePotential(double hitChance) {
        return hitChance < MINIMUM_HIT_CHANCE ? 0.0D : Math.min(1.0D, hitChance);
    }

    /** Life points of damage stored by a weapon in item param 641; the client halves off-hand rows. */
    public static double weaponDamage(int damageParam641, int hand) {
        return Math.max(0, damageParam641) / (hand == OFF_HAND ? 20.0D : 10.0D);
    }

    /** Skill bonus 2.5L/3.125L/3.75L main hand, half of that off hand, 1.5x two handed. */
    public static double skillBonus(int strengthLevel, int hand, int speedTicks) {
        double base = speedClass(speedTicks) == 0 ? 2.5D : speedClass(speedTicks) == 1 ? 3.125D : 3.75D;
        return Math.max(0, strengthLevel) * base * handMultiplier(hand);
    }

    /** Equipment strength bonus scaled by handedness H and speed S (Combat Stats, Damage). */
    public static double strengthBonusScaled(double strengthBonus, int hand, int speedTicks) {
        double speed = speedClass(speedTicks) == 0 ? 1.0D : speedClass(speedTicks) == 1 ? 1.2D : 1.5D;
        return Math.max(0.0D, strengthBonus) * handMultiplier(hand) * speed;
    }

    /** Loadout damage of one hand, in life points. */
    public static double loadoutDamage(int damageParam641, int hand, int speedTicks,
            int strengthLevel, double strengthBonus) {
        return weaponDamage(damageParam641, hand) + skillBonus(strengthLevel, hand, speedTicks)
                + strengthBonusScaled(strengthBonus, hand, speedTicks);
    }

    /** 0 fastest (4 ticks or quicker), 1 fast (5 ticks), 2 average (6 ticks or slower). */
    public static int speedClass(int speedTicks) {
        return speedTicks <= 4 ? 0 : speedTicks == 5 ? 1 : 2;
    }
    private static double handMultiplier(int hand) {
        return hand == OFF_HAND ? 0.5D : hand == TWO_HAND ? 1.5D : 1.0D;
    }

    /**
     * Combat experience for one killer's share of a kill: 50 experience per 1,000 life points,
     * scaled by the fraction of the creature's life points that killer removed.
     *
     * @param maxEngineHp   the creature's full health in engine HP (life points / 10)
     * @param damageEngine  damage that killer dealt, in engine HP
     */
    public static double killExperience(int maxEngineHp, int damageEngine) {
        if (maxEngineHp <= 0 || damageEngine <= 0) return 0.0D;
        double share = Math.min(1.0D, damageEngine / (double) maxEngineHp);
        return share * maxEngineHp * 10.0D / 20.0D;
    }

    /** Constitution experience: the kill's combat experience x 0.33, truncated to a tenth. */
    public static double constitutionExperience(double combatExperience) {
        if (combatExperience <= 0.0D) return 0.0D;
        return Math.floor(combatExperience * 3.3D + 1.0e-9D) / 10.0D;
    }

    /** Equal share of the combat experience for each selected skill, or 0 when none is selected. */
    public static double experiencePerSelectedSkill(double combatExperience, int selectedSkills) {
        return selectedSkills <= 0 ? 0.0D : combatExperience / selectedSkills;
    }

    /** Fraction of f(tier) an armour slot stores in param 2870/10 (Equipment tier, Armour). */
    public static double armourSlotFactor(int slot) {
        switch (slot) {
            case 0: return 0.5D;    // head
            case 4: return 0.575D;  // torso
            case 5: return 0.5D;    // shield
            case 7: return 0.55D;   // legs
            case 9: return 0.125D;  // hands
            case 10: return 0.125D; // feet
            default: return 0.0D;
        }
    }

    /** Life points a slot's tank armour adds (Equipment tier, Armour life points bonus). */
    public static int tankLifePoints(int slot, int tier) {
        if (tier <= 0) return 0;
        switch (slot) {
            case 0: return 10 * tier;
            case 4: return 15 * tier;
            case 7: return 15 * tier;
            case 9: return 5 * tier;
            case 10: return 5 * tier;
            case 5: return tier >= 70 ? 35 * (tier - 69) : 0;
            default: return 0;
        }
    }

    /** Inverse of {@link #weaponAccuracyForTier(int)} over tiers 1..120, or -1 when it is not a tier. */
    public static int tierFromAccuracy(int accuracy) {
        for (int tier = 1; tier <= 120; tier++) if (weaponAccuracyForTier(tier) == accuracy) return tier;
        return -1;
    }

    /** Tier of a piece of armour from param 2870 and its slot, or -1 when it does not fit the curve. */
    public static int tierFromArmour(int slot, int armour2870) {
        double factor = armourSlotFactor(slot);
        if (factor <= 0.0D || armour2870 <= 0) return -1;
        for (int tier = 1; tier <= 120; tier++) {
            double expected = factor * levelBonusExact(tier) * 10.0D;
            if (Math.abs(expected - armour2870) <= 1.0D) return tier;
        }
        return -1;
    }
    private static double levelBonusExact(int level) {
        double l = level;
        return (l * l * l) / 1250.0D + 4.0D * l + 40.0D;
    }
}

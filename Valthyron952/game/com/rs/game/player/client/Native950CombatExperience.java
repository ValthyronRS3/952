package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** Connects the native hit commit to the original 910 combat XP and Skills framework. */
public final class Native950CombatExperience {
    private Native950CombatExperience() { }

    /**
     * Invoke once after the player hit commits, with damage capped to the NPC's
     * remaining HP. Units are engine HP (10), not displayed life points (100).
     * Misses and NPC retaliation award nothing. No XP is added again on death.
     * CombatDefinitions retains the original selected-skill split; Skills retains
     * account rates, its custom curve, experience caps, level-ups and saved arrays.
     */
    public static void awardMelee(Player player, NPC target, int actualDamage) {
        if (player == null || !player.isNative950() || target == null || actualDamage <= 0)
            return;
        com.rs.cache.loaders.ItemDefinitions weapon=com.rs.cache.Cache.STORE==null||player.getEquipment().getWeaponId()<0?null:
                Native950CacheItems.definition(player.getEquipment().getWeaponId());
        award(player,target,actualDamage,weapon==null?Native950CombatStyles.MELEE:Native950CombatStyles.classify(weapon));
    }

    /** Melee delegate; kept because Native950RewardsAcceptance and Native950CombatExperienceTest call it. */
    public static void awardMeleeKill(Player player, NPC target, int maxEngineHp, int damageEngine) {
        awardKill(player, target, maxEngineHp, damageEngine, Native950CombatStyles.MELEE);
    }

    /** Necromancy delegate; kept because Native950NecromancyAcceptance and Native950CombatStylesAcceptance call it. */
    public static void awardNecromancyKill(Player player, NPC target, int maxEngineHp, int damageEngine) {
        awardKill(player, target, maxEngineHp, damageEngine, Native950CombatStyles.NECROMANCY);
    }

    /**
     * Combat experience for one killer's share of a kill, paid when the creature dies.
     *
     * <p>The kill is worth 50 combat experience per 1,000 life points ({@code Experience}, Combat
     * experience), scaled by the fraction of those life points this player removed. Constitution
     * always takes experience x 0.33 truncated to a tenth ({@code Constitution}, Training) and is
     * paid exactly once, before the style split. The pool is then split evenly over the skills
     * selected for the style that dealt the damage ("the combat XP is split evenly between the
     * skills you have selected"). A landed hit on its own awards nothing: "Experience is only
     * gained when the player slays an enemy" ({@code Attack}, Combat).</p>
     *
     * <p><b>Merge round 2 (four branches rewrote this one path).</b> The selection is keyed off the
     * STYLE that was credited in the ledger, never off the weapon the killer happens to be holding
     * when the creature dies: re-reading the equipped weapon mis-attributes a kill whose damage came
     * from more than one style, and silently pays the melee trio for magic damage when the staff
     * comes off first. Routing: MELEE to the selected Attack/Strength/Defence entries, RANGED to the
     * selected Ranged/Defence entries, MAGIC to the selected Magic/Defence entries
     * ({@code getMagicCombatExperienceGain}, index 0 Magic, index 1 Defence), and NECROMANCY to
     * the Necromancy/Defence choices in the native Gameplay Combat XP page.</p>
     *
     * @param maxEngineHp  the creature's full health in engine HP (life points / 10)
     * @param damageEngine the damage this player dealt, in engine HP
     * @param style        one of {@link Native950CombatStyles}' four styles
     */
    public static void awardKill(Player player, NPC target, int maxEngineHp, int damageEngine, int style) {
        if (player == null || !player.isNative950() || target == null || maxEngineHp <= 0 || damageEngine <= 0)
            return;
        if (!paysOnKill(style)) return;
        double pool = Native950MeleeFormulas.killExperience(maxEngineHp, damageEngine);
        // A handful of monster pages publish an `experience` field that does not equal
        // lifepoints/20. The parser sweep found exactly one among the creatures this port tables
        // (giant spider, NPC 60: 225 against 195), so the override is a one-row column rather than
        // a class of behaviour; everything else still derives the pool from life points.
        double published = Native950MeleeTrainingNpcs.publishedExperience(target.getId());
        if (published > 0)
            pool = Math.min(1.0D, damageEngine / (double) maxEngineHp) * published;
        if (pool <= 0) return;
        // Constitution: exactly one payment per kill share, before the style split.
        training(player,Skills.HITPOINTS, Native950MeleeFormulas.constitutionExperience(pool));
        if (style == Native950CombatStyles.NECROMANCY) {
            boolean necromancy=Native950CombatGameplaySettings.xp(player,3,0);
            boolean defence=Native950CombatGameplaySettings.xp(player,3,1);
            int count=(necromancy?1:0)+(defence?1:0);
            if(count==0)return;
            double each=Native950MeleeFormulas.experiencePerSelectedSkill(pool,count);
            if(necromancy){training(player,Skills.NECROMANCY,each);Native950NecromancyAbilityExpansion.awardExperience(player,each);}
            if(defence)training(player,Skills.DEFENCE,each);
            return;
        }
        boolean[] selected = style == Native950CombatStyles.MELEE
                ? player.getCombatDefinitions().getMeleeCombatExperienceGain()
                : style == Native950CombatStyles.RANGED
                ? player.getCombatDefinitions().getRangedCombatExperienceGain()
                : player.getCombatDefinitions().getMagicCombatExperienceGain();
        int count = 0;
        for (boolean train : selected) if (train) count++;
        if (count == 0) return;
        double each = Native950MeleeFormulas.experiencePerSelectedSkill(pool, count);
        for (int i = 0; i < selected.length; i++) {
            if (!selected[i]) continue;
            training(player,skillFor(style, i), each);
        }
    }

    /** Only this committed kill reward rolls pets; generic XP (lamps/quests) never does.
     * Use unboosted XP even with an XP lock or at the experience cap. */
    private static void training(Player player,int skill,double baseXp) {
        player.getSkills().addXp(skill,baseXp);
        Native950SkillingPets.experience(player,skill,baseXp);
    }

    /** The skill behind entry {@code index} of a style's combat-experience selection array. */
    private static int skillFor(int style, int index) {
        if (style == Native950CombatStyles.MELEE)
            return index == 0 ? Skills.ATTACK : index == 1 ? Skills.STRENGTH : Skills.DEFENCE;
        if (style == Native950CombatStyles.RANGED) return index == 0 ? Skills.RANGE : Skills.DEFENCE;
        return index == 0 ? Skills.MAGIC : Skills.DEFENCE;
    }

    /**
     * Styles whose combat experience is paid once on the kill rather than per landed hit.
     *
     * <p>All four styles now do. {@link #award} therefore has no reachable payment for any style
     * that also reaches {@link #awardKill}; it survives only as the unknown-profile fallback. This
     * predicate, the {@code award} guard and {@code Native950MeleeCombat}'s ledger predicate MUST
     * name the identical set: omitting a style pays it nothing, and leaving {@code award} reachable
     * for a credited style pays it twice.</p>
     */
    static boolean paysOnKill(int style) {
        return style == Native950CombatStyles.MELEE || style == Native950CombatStyles.RANGED
                || style == Native950CombatStyles.MAGIC || style == Native950CombatStyles.NECROMANCY;
    }

    /**
     * Per-hit fallback for damage whose style the cache resolvers could not classify. Every known
     * style is paid on the kill instead, so nothing reaches the body below for a credited style.
     */
    static void award(Player player,NPC target,int actualDamage,int style){
        if(player==null||!player.isNative950()||target==null||actualDamage<=0)return;
        if(paysOnKill(style))return;
        player.getCombatDefinitions().giveXp(target,actualDamage/2.5,actualDamage/7.5);
    }
}

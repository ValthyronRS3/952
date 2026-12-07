package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * Round 6 (combatmath): the ordinary swing of a native player IS the style's 2026 basic attack.
 *
 * <p>This cache is after the 2 March 2026 Combat Style Modernisation (the cache's own action-bar
 * menu reads "Combat Mode: Classic"; {@link Native950AdrenalineMeter#verifyCacheBindings()} finds
 * the Basic Attack rows and no thresholds). The RS3 wiki for that era:</p>
 * <ul>
 *   <li><i>Auto-attack</i>: "With the combat style modernisation update in March 2026, auto-attacks
 *       were removed from the game and replaced by basic attacks".</li>
 *   <li><i>Basic attacks</i>: "All basic attacks operate on a fixed 1.8 second global cooldown"
 *       ({@value #TICKS} ticks); "individual weapon speeds are no longer functionally relevant";
 *       "they generate 9% adrenaline per cast".</li>
 *   <li><i>Attack (ability)</i>: "110%-130% ability damage ... Generates 1 Bloodlust stack ... It can
 *       be used when unarmed". <i>Ranged (ability)</i> and <i>Magic (ability)</i>: "90%-110% ability
 *       damage".</li>
 *   <li><i>Ability damage</i>: AD_mh + AD_oh when dual wielding, AD_2h two handed - the off-hand is
 *       part of the one basic attack, never a second swing.</li>
 *   <li><i>Critical strike</i>: "Abilities and attacks have a 10% base critical strike chance".</li>
 *   <li><i>Hit chance</i>: PvM damage potential (damage scaled by H, all misses below 1 %).</li>
 *   <li><i>Legacy Mode</i> (redirect to <i>Classic Modes</i>), Combat: in Classic Combat Mode "You will
 *       automatically use the relevant basic attack during combat, which uses the normally calculated
 *       ability damage stat", "No other abilities can be used" and "While an ability (the basic
 *       attack) is used, you do not gain adrenaline from it"; update of 2 March 2026: "The unique
 *       damage bonus and damage range of legacy combat mode was removed - it now uses the regular
 *       ability damage stat. Weapon speed was removed, so attacks always fire every 3 ticks." The
 *       230 % Legacy auto-attack window is documented only under "Legacy Combat Mode (historical)".</li>
 * </ul>
 *
 * <p>So the player's combat mode ({@link Native950ActionBar#mode}: feature tag 18, set by the
 * cache's own 1430:256 options 7/8/9) decides only what a swing PAYS, never how hard it hits:
 * Full manual and Revolution pay round 5's single 9 % adrenaline and the melee Attack's Bloodlust
 * stack; Classic pays neither and restores special energy through the native meter's50tick clock. A player
 * whose mode cannot be read (no action-bar owner) gets the non-Classic model.</p>
 *
 * <p>Covered: melee (including bare hands), ranged and standard-book magic. Necromancy and the
 * generic profile path (weapons the melee/ranged resolvers refuse) keep their existing swing.</p>
 */
final class Native950BasicAttack {
    private static final java.util.Map<Native950OffensiveAbilities.Strike,Boolean> DARKFANG_PENDING=
            new java.util.WeakHashMap<>();
    /** "All basic attacks operate on a fixed 1.8 second global cooldown" (Basic attacks). */
    static final int TICKS = Native950AbilityBook.GLOBAL_TICKS;
    /** Attack (ability): 110%-130% ability damage. */
    static final int MELEE_MIN = 110, MELEE_MAX = 130;
    /** Ranged (ability) and Magic (ability): 90%-110% ability damage. */
    static final int RANGED_MAGIC_MIN = 90, RANGED_MAGIC_MAX = 110;

    private Native950BasicAttack() { }

    /** True when this loadout's swing is a basic attack on ability damage (melee, ranged, magic). */
    static boolean covers(Native950MeleeCombat.Loadout gear) {
        return gear != null && (gear.melee != null || gear.ranged != null
                || (gear.profile != null && (gear.profile.style == Native950CombatStyles.MAGIC||gear.profile.style == Native950CombatStyles.NECROMANCY)));
    }

    static int minPercent(int style) { return style == Native950CombatStyles.MELEE ? MELEE_MIN : RANGED_MAGIC_MIN; }
    static int maxPercent(int style) { return style == Native950CombatStyles.MELEE ? MELEE_MAX : RANGED_MAGIC_MAX; }

    /**
     * One basic attack in engine HP: ability damage x window x damage potential x prayer (x1.75 for
     * melee under Berserk, "All melee damage dealt by the player, excluding bleeds, is multiplied by
     * 1.75x"), a critical at the chance of {@link Native950OffensiveAbilities#basicCritChance}, rolled
     * in life points and rounded to engine HP with {@link Native950CombatUnits#engine}. Zero when no
     * covered style resolves (a magic weapon with no elemental spell selected).
     *
     * @param defenceLevel the creature's Defence level after the player's curse drains
     */
    static int damage(Player player, Native950MeleeCombat.Loadout gear, Native950NpcCombatProfile target,
            int defenceLevel, Native950MeleeCombat.Rolls rolls) {
        return roll(player,gear,target,defenceLevel,rolls).damage;
    }

    static final class Roll {
        final int damage;final boolean critical;
        final Native950OffensiveAbilities.Strike necroSnapshot;
        Roll(int damage,boolean critical,Native950OffensiveAbilities.Strike snapshot){this.damage=damage;this.critical=critical;this.necroSnapshot=snapshot;}
    }
    private static final class LifeRoll {
        final double lp;final boolean critical;
        final Native950OffensiveAbilities.Strike necroSnapshot;
        LifeRoll(double lp,boolean critical){this(lp,critical,null);}
        LifeRoll(double lp,boolean critical,Native950OffensiveAbilities.Strike snapshot){this.lp=lp;this.critical=critical;this.necroSnapshot=snapshot;}
    }
    static Roll roll(Player p,Native950MeleeCombat.Loadout gear,Native950NpcCombatProfile target,int defence,Native950MeleeCombat.Rolls rolls){
        LifeRoll value=lifeRoll(p,gear,target,defence,rolls);
        return new Roll(Native950CombatUnits.engine(value.lp,rolls.round()),value.critical,value.necroSnapshot);
    }
    /** The same hit in life points, before the engine-unit rounding. */
    static double lifePoints(Player player, Native950MeleeCombat.Loadout gear, Native950NpcCombatProfile target,
            int defenceLevel, Native950MeleeCombat.Rolls rolls) {
        return lifeRoll(player,gear,target,defenceLevel,rolls).lp;
    }
    private static LifeRoll lifeRoll(Player player, Native950MeleeCombat.Loadout gear, Native950NpcCombatProfile target,
            int defenceLevel, Native950MeleeCombat.Rolls rolls) {
        Native950AbilityLoadout loadout = Native950AbilityLoadout.basic(player, gear, target, defenceLevel);
        if (loadout == null) return new LifeRoll(0,false);
        Native950RangedMagicAbilityExpansion.beforeBasicDamage(player,loadout.style);
        if(player.getNative950Combat()!=null)loadout=loadout.against(player.getNative950Combat().engagedTarget(player));
        double multiplier = loadout.prayer*Native950MeleeAbilityExpansion.basicMultiplier(player,loadout.style)*Native950RangedMagicAbilityExpansion.basicMultiplier(player,loadout.style,null);
        multiplier*=Native950MeleeAbilityModifiers.takeNextAttackMultiplier(player,
                player.getNative950Combat()==null?null:player.getNative950Combat().engagedTarget(player),loadout.style);
        multiplier*=Native950RangedMagicAbilityExpansion.bloodTitheMultiplier(player,loadout.style);
        multiplier*=Native950NecromancyWeaponEffects.beforeBasicDamage(player,loadout.style);
        if (loadout.style == Native950CombatStyles.MELEE && Native950OffensiveAbilities.berserk(player) > 0)
            multiplier *= (double) Native950OffensiveAbilities.BERSERK_NUMERATOR / Native950OffensiveAbilities.BERSERK_DENOMINATOR;
        com.rs.game.npc.NPC engaged=player.getNative950Combat()==null?null:player.getNative950Combat().engagedTarget(player);
        double critChance = Native950OffensiveAbilities.basicCritChance(player, loadout.style,engaged)+Native950MeleeAbilityExpansion.basicCriticalBonus(player,loadout.style)+Native950RangedMagicAbilityExpansion.basicCriticalBonus(player,loadout.style);
        Native950EclipsedSoul.takeCriticals();
        double critRoll=rolls.unit();
        double extra=Native950RangedMagicAbilityExpansion.criticalDamageBonus(player,loadout.style)
                +Native950Hexes.criticalDamageBonus(engaged,loadout.style)+Native950CombatRings.criticalDamage(player,engaged);
        if(loadout.surgingStorm)extra+=Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit());
        boolean darkfang=loadout.style==Native950CombatStyles.RANGED
                &&Native950RangedMagicWeaponSpecials.selected(player)==Native950RangedMagicWeaponSpecials.DESCENT_OF_DARKNESS;
        int minimum=darkfang?45:minPercent(loadout.style),maximum=darkfang?55:maxPercent(loadout.style);
        double lifePoints = Native950OffensiveAbilities.uncappedHitLifePoints(loadout.base, loadout.chance, rolls.unit(), critRoll,
                critChance, loadout.critLevel, minimum+Native950RangedMagicAbilityExpansion.basicWindowBonus(player,loadout.style), maximum+Native950RangedMagicAbilityExpansion.basicWindowBonus(player,loadout.style), 1, multiplier,extra,loadout.precise,
                Native950PernixCombat.maxWindowBonus(player,engaged,loadout.style,maximum));
        // Eclipsed Soul: "any time they critically strike" - a basic attack is an attack.
        int criticals=Native950EclipsedSoul.takeCriticals();
        Native950AbilityExpansion.critical(player,loadout.style,criticals);
        Native950OffensiveAbilities.Strike snapshot=null;
        if(loadout.style==Native950CombatStyles.NECROMANCY||loadout.style==Native950CombatStyles.MAGIC){
            snapshot=new Native950OffensiveAbilities.Strike(loadout.style==Native950CombatStyles.MAGIC?Native950AbilityBook.byRow(6,258):Native950AbilityBook.byRow(29,1),0,-1,null,
                    loadout.base,loadout.chance,multiplier,critChance,loadout.critLevel,loadout);
            snapshot.critical=criticals>0;
            snapshot.ringCriticalChance=Native950CombatRings.criticalChance(player,engaged);
            snapshot.basicWindowBonus=Native950RangedMagicAbilityExpansion.basicWindowBonus(player,loadout.style);
            snapshot.originalPrimary=engaged;
        }else if(darkfang){
            // Both arrows belong to this accepted basic. Capture the second roll before a
            // projectile flight can change the weapon, loadout, prayer or one-use modifiers.
            Native950EclipsedSoul.takeCriticals();
            double secondCrit=rolls.unit();
            int second=Native950OffensiveAbilities.hit(loadout.base,loadout.chance,rolls.unit(),secondCrit,
                    critChance,loadout.critLevel,45,55,1,multiplier,rolls.round(),extra,loadout.precise,Native950PernixCombat.maxWindowBonus(player,engaged,loadout.style,55));
            int secondCriticals=Native950EclipsedSoul.takeCriticals();
            snapshot=new Native950OffensiveAbilities.Strike(Native950AbilityBook.byRow(5,100),0,-1,new int[]{second},
                    loadout.base,loadout.chance,multiplier,critChance,loadout.critLevel,loadout);
            snapshot.critical=criticals>0;snapshot.extraCritical=new boolean[]{secondCriticals>0};
            snapshot.ringCriticalChance=Native950CombatRings.criticalChance(player,engaged);
            DARKFANG_PENDING.put(snapshot,Boolean.TRUE);
            snapshot.originalPrimary=engaged;
        }
        return new LifeRoll(lifePoints,criticals>0,snapshot);
    }

    /** One independently critical Darkfang arrow at the accepted basic's actual impact.
     * Shared abilityHit supplies the second Searing Winds/Shadow Imbued/poison hit effect;
     * this path deliberately does not pay a second basic or consume another ammunition unit. */
    static void afterStrike(Player p,com.rs.game.npc.NPC target,Native950OffensiveAbilities.Strike snapshot,
            Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        if(snapshot==null||DARKFANG_PENDING.remove(snapshot)==null||target==null||combat==null)return;
        boolean critical=snapshot.extraCritical[0];
        int actual=combat.abilityHit(p,target,snapshot.extra[0],true,com.rs.game.Hit.HitLook.RANGE_DAMAGE,
                Native950CombatStyles.RANGED,snapshot.ability,critical);
        if(critical&&actual>0)Native950AbilityExpansion.critical(p,Native950CombatStyles.RANGED,1);
    }

    private static final Object OFFHAND_TURN = new Object();

    /**
     * The hand whose unit one shot spends. With an off-hand THROWN weapon the shots alternate hands,
     * because "The animation alternates which weapon deals the damage" (Classic Modes, 2 March 2026)
     * and each thrown weapon is its own ammunition; an empty off-hand stack yields its turn to the
     * main hand, which alone decides when the attack stops. Every other loadout fires the main hand
     * (an off-hand crossbow shares the bolt slot, so the hand changes nothing it spends).
     */
    static Native950RangedWeapons.Profile firingHand(Player player, Native950RangedLoadout ranged) {
        if (ranged.offhand == null || !ranged.offhand.thrown()) return ranged.main;
        boolean offTurn = Boolean.TRUE.equals(player.getTemporaryAttributtes().get(OFFHAND_TURN));
        player.getTemporaryAttributtes().put(OFFHAND_TURN, Boolean.valueOf(!offTurn));
        com.rs.game.item.Item held = player.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_SHIELD);
        return offTurn && held != null && held.getAmount() > 0 ? ranged.offhand : ranged.main;
    }

    /**
     * What one basic attack pays, by the player's own combat mode. Full manual and Revolution: the
     * 9 % adrenaline of round 5 ({@link Native950Abilities#basicAttack}, still once per 1.8 s) and,
     * for melee, one Bloodlust stack. Classic: nothing ("you do not gain adrenaline from it"; the
     * Bloodlust stacks "cannot be used" and were later disabled - Classic Modes, Bloodlust).
     *
     * @return true when adrenaline was paid
     */
    static boolean cast(Player player, int style) {
        if (Native950ActionBar.classic(player)) return false;
        boolean paid = Native950Abilities.basicAttack(player);
        if (style == Native950CombatStyles.MELEE) {Native950OffensiveAbilities.basicAttackBloodlust(player);}
        Native950MeleeAbilityExpansion.basicAttack(player);
        if (style == Native950CombatStyles.NECROMANCY)Native950NecromancyAbilityExpansion.basicAttack(player);
        Native950RangedMagicAbilityExpansion.basicAttackUsed(player,style);
        if(paid){int gain=Native950MeleeAbilityExpansion.basicGain(player,style,90);if(gain!=90)Native950Abilities.setAdrenaline(player,Native950Abilities.adrenaline(player)+gain-90);}
        return paid;
    }
}

package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;

/**
 * The style dimension of the ability contract: everything one activation needs from the player's
 * current loadout, resolved once per style so that no ability row is a special case.
 *
 * <p>Ability damage (RS3 wiki, "Ability damage"): every style uses the same shape
 * {@code AD_mh = floor(2.5 f(L)) + floor(9.6 min(t,c) + b)} with a two-handed and an off-hand
 * variant, and differs only in which level {@code L}, which weapon tier {@code t}, which cap
 * {@code c} and which equipment bonus {@code b} it reads:</p>
 * <ul>
 * <li><b>Melee</b> - L = Strength (boosted), t = the tier behind the weapon's accuracy, c = L,
 *     b = the Strength bonus of the worn gear.</li>
 * <li><b>Ranged</b> - L = Ranged (boosted), t = the weapon's damage tier (param 23), c = <i>the
 *     ammunition tier</i>, b = the Ranged bonus. "For ranged weapons that do not use ammo, such as
 *     thrown weapons and chargebows when no arrows are equipped, a takes the value of the tier of
 *     the weapon" (Ability damage).</li>
 * <li><b>Magic</b> - L = Magic (boosted), t = the weapon tier, c = <i>the spell tier</i>
 *     ({@link Native950Magic#damageScale}, i.e. the Magic level capped by the spell's own scale
 *     limit), b = the worn Magic bonus (cache param 965), with an off-hand orb/book
 *     contributing its own spell-capped tier.</li>
 * </ul>
 *
 * <p>The animation key is the wielded weapon's combat-profile struct (item param 686) for all
 * three styles - the same key space the melee ability animation enums already used - and the
 * critical-strike multiplier scales on the style's own damage skill.</p>
 */
final class Native950AbilityLoadout {
    /** The engine combat style ({@link Native950CombatStyles}) this loadout fights as. */
    final int style;
    /** Ability damage in client life points, before the ability's own window. */
    final double base;
    /** Hit chance against the resolved creature, as a fraction of one. */
    final double chance;
    /** The ratio before the final100% cap, retained for multiplicative accuracy penalties. */
    final double rawChance;
    /** The prayer damage multiplier for this style. */
    final double prayer;
    /** Precise minimum-window fraction owned by this cast, including delayed hits. */
    final double precise;
    /** The style's damage skill at its base (unboosted) level: the critical-strike scale. */
    final int critLevel;
    /** The wielded weapon's combat-profile struct (item param 686); the animation enum key. */
    final int animationKey;
    final boolean twoHanded, dualWield;
    boolean ingenuity;
    /** Whether this cast was made with the exact functional Surging Storm weapon family. */
    boolean surgingStorm;
    /** Selected spell owned by this cast, retained across switches and delayed impacts. */
    Native950Magic.Spell spell;
    Native950AccuracySnapshot accuracySnapshot;
    private Native950AbilityLoadout spell(Native950Magic.Spell value){spell=value;return this;}
    private Native950AbilityLoadout accuracy(Native950AccuracySnapshot value){accuracySnapshot=value;return this;}
    private Native950AbilityLoadout surging(boolean enabled){surgingStorm=enabled;return this;}
    Native950AbilityLoadout withIngenuity(){Native950AbilityLoadout l=new Native950AbilityLoadout(style,base,1,prayer,critLevel,animationKey,twoHanded,dualWield,precise);l.ingenuity=true;l.surgingStorm=surgingStorm;l.spell=spell;l.accuracySnapshot=accuracySnapshot;return l;}

    private Native950AbilityLoadout(int style,double base,double chance,double prayer,int critLevel,
            int animationKey,boolean twoHanded,boolean dualWield){
        this(style,base,chance,prayer,critLevel,animationKey,twoHanded,dualWield,0);
    }
    private Native950AbilityLoadout(int style,double base,double chance,double prayer,int critLevel,
            int animationKey,boolean twoHanded,boolean dualWield,double precise){
        this.style=style;this.base=base;this.rawChance=Math.max(0,chance);this.chance=Math.min(1,this.rawChance);this.prayer=prayer;this.critLevel=critLevel;
        this.animationKey=animationKey;this.twoHanded=twoHanded;this.dualWield=dualWield;this.precise=precise;
    }

    /** The hit look secondary and damage-over-time hits are painted with. */
    Hit.HitLook look(){
        return style==Native950CombatStyles.RANGED?Hit.HitLook.RANGE_DAMAGE
                :style==Native950CombatStyles.MAGIC||style==Native950CombatStyles.NECROMANCY?Hit.HitLook.MAGIC_DAMAGE:Hit.HitLook.MELEE_DAMAGE;
    }

    Native950AbilityLoadout against(com.rs.game.npc.NPC target){
        if(ingenuity)return this;
        double armour=target==null?1:Native950NecromancyAbilityExpansion.armourMultiplier(target);
        return armour>=1?this:new Native950AbilityLoadout(style,base,rawChance/Math.max(.01,armour),prayer,critLevel,animationKey,twoHanded,dualWield,precise).surging(surgingStorm).spell(spell).accuracy(accuracySnapshot);
    }
    /** Final per-target chance from accepted outgoing inputs and the current target defence. */
    double hitChance(com.rs.game.npc.NPC target,Native950NpcCombatProfile profile,int defenceLevel){
        return ingenuity?1:profile==null||accuracySnapshot==null?chance:accuracySnapshot.chance(target,profile,defenceLevel);
    }

    /** The book type code a loadout of this style activates rows from. */
    int book(){return Native950AbilityBook.bookOfStyle(style);}

    /**
     * Resolves the player's current loadout, or null when no supported style is wielded. The
     * creature supplies the affinity and armour terms of the hit chance; a null creature yields a
     * loadout with a zero hit chance, which is only used by diagnostics.
     */
    static Native950AbilityLoadout of(Player player,Native950MeleeCombat.Loadout gear,Native950NpcCombatProfile target){
        return resolve(player,gear,target,target==null?1:target.defenceLevel,false);
    }
    /** Abilities and their secondary hits use the same drained NPC Defence as basic attacks. */
    static Native950AbilityLoadout of(Player player,Native950MeleeCombat.Loadout gear,Native950NpcCombatProfile target,int defenceLevel){
        return resolve(player,gear,target,defenceLevel,false);
    }

    /**
     * r6 combatmath: the loadout of the style's 2026 BASIC ATTACK (Attack, Ranged or Magic ability),
     * which the ordinary swing now is. It differs from {@link #of} in two ways only: the melee Attack
     * "can be used when unarmed" (Attack (ability)), so bare hands and the 223 cache weapons whose
     * accuracy is 0 (pickaxes, boxing gloves, broken chaotics) resolve with weapon tier 0 - the AD
     * formula then reduces to floor(2.5 f(S)) + floor(b), exactly as for bare hands - and the hit
     * chance takes the creature's Defence level after the player's curse drains, as the swing always
     * did. Null when no style this contract covers is wielded (Necromancy and the generic profile
     * path keep their own swing).
     */
    static Native950AbilityLoadout basic(Player player,Native950MeleeCombat.Loadout gear,Native950NpcCombatProfile target,int defenceLevel){
        return resolve(player,gear,target,defenceLevel,true);
    }

    /** Equipment display has no combat side effects: it must not arm Precise or refresh a perk cooldown. */
    static double displayDamage(Player player,Native950MeleeCombat.Loadout gear){
        Native950AbilityLoadout l=resolveBase(player,gear,null,1,true);
        return l==null?0:l.base*Native950InventionCombatPerks.displayAbilityDamage(player);
    }

    private static Native950AbilityLoadout resolve(Player player,Native950MeleeCombat.Loadout gear,Native950NpcCombatProfile target,
            int defenceLevel,boolean basic){
        Native950AbilityLoadout l=resolveBase(player,gear,target,defenceLevel,basic);
        if(l==null)return null;
        Native950Magic.Spell spell=l.style==Native950CombatStyles.MAGIC?Native950Magic.selected(player):null;
        Native950AccuracySnapshot accuracy=Native950AccuracySnapshot.capture(player,gear,l.style,spell);
        double chance=target==null?0:accuracy.rawChance(target,defenceLevel);
        double perk=Native950InventionCombatPerks.abilityDamage(player);
        return new Native950AbilityLoadout(l.style,l.base*perk,chance,l.prayer,l.critLevel,l.animationKey,l.twoHanded,l.dualWield,Native950InventionCombatPerks.precise(player))
                .surging(l.style==Native950CombatStyles.MAGIC&&Native950RangedMagicWeaponSpecials.surgingStorm(player)).spell(spell).accuracy(accuracy);
    }
    private static Native950AbilityLoadout resolveBase(Player player,Native950MeleeCombat.Loadout gear,Native950NpcCombatProfile target,
            int defenceLevel,boolean basic){
        if(player==null||gear==null)return null;
        if(gear.melee!=null){
            Native950MeleeLoadout m=gear.melee;
            int tier=Native950MeleeFormulas.tierFromAccuracy(m.main.accuracy);
            Native950MeleeWeapons.Profile off=m.offhand();
            int offTier=off==null?0:Native950MeleeFormulas.tierFromAccuracy(off.accuracy);
            if(basic){
                // Every resolved melee weapon off the tier curve has accuracy 0 (R6CmTierProbe): tier 0.
                if(tier<1)tier=m.main.accuracy<=0?0:tier;
                if(offTier<0&&off!=null&&off.accuracy<=0)offTier=0;
            }
            if((basic?tier<0:tier<1)||offTier<0)return null;
            return new Native950AbilityLoadout(Native950CombatStyles.MELEE,
                    Native950OffensiveAbilities.baseDamage(m.strengthLevel,tier,offTier,m.main.twoHanded(),m.gear.strengthBonus,m.strengthLevel),
                    target==null?0:m.rawHitChance(m.main,target,defenceLevel),
                    Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.MELEE),
                    player.getSkills().getLevelForXp(Skills.STRENGTH),m.main.struct,m.main.twoHanded(),off!=null);
        }
        if(gear.ranged!=null){
            Native950RangedLoadout r=gear.ranged;
            int tier=r.main.tier,offTier=r.offhand==null?0:r.offhand.tier;
            if(tier<1)return null;
            // "a" of the Ranged ability-damage formula: the ammunition tier, or the weapon's own
            // tier for a hand that supplies its own shot (thrown, chargebow with no arrows).
            int cap=r.ammunition!=null?r.ammunition.tier:tier;
            return new Native950AbilityLoadout(Native950CombatStyles.RANGED,
                    Native950OffensiveAbilities.baseDamage(Native950DgRingCombat.rangedDamageLevel(player,r.rangedLevel),tier,offTier,r.main.twoHanded(),r.gear.strengthBonus,cap),
                    target==null?0:r.rawHitChance(r.main,target,defenceLevel),
                    Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.RANGED),
                    player.getSkills().getLevelForXp(Skills.RANGE),r.main.struct,r.main.twoHanded(),r.offhand!=null);
        }
        if(gear.profile!=null&&gear.profile.style==Native950CombatStyles.NECROMANCY){
            Native950CombatStyles.Profile w=gear.profile;
            int level=player.getSkills().getLevel(28),offTier=0;
            com.rs.game.item.Item off=player.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_SHIELD);
            if(off!=null){com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(off.getId());
                if(d.getCSOpcode(8898,0)==1){Native950EquipmentTypes.Type t=Native950EquipmentTypes.resolve(off.getId());offTier=d.getCSOpcode(23,t==null?0:t.requirements.getOrDefault(28,0));}}
            // Necromancy damage uses8881 for both weapons and armour; only non-hand bonuses
            // belong here because the weapon tiers already supply each hand's damage.
            double bonus=0;for(com.rs.game.item.Item i:player.getEquipment().getItems().getItems())if(i!=null){
                com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(i.getId());
                if(d.equipSlot!=com.rs.game.player.Equipment.SLOT_WEAPON&&d.equipSlot!=com.rs.game.player.Equipment.SLOT_SHIELD)
                    bonus+=d.getCSOpcode(8881,0)/10.0;
            }
            Native950MeleeGear.Summary worn=Native950MeleeGear.summarise(player,Native950MeleeFormulas.CLASS_NECROMANCY);
            int accuracy=Native950CombatPrayer.accuracy(player,28,w.accuracy,worn.wrongClassPenalty);
            int affinity=target==null?60:Native950MeleeFormulas.affinity(target.weaknessType,target.combatClass,Native950MeleeFormulas.CLASS_NECROMANCY,-1,target.affinities());
            return new Native950AbilityLoadout(Native950CombatStyles.NECROMANCY,
                Native950OffensiveAbilities.baseDamage(level,w.tier,offTier,false,bonus,120),
                target==null?0:Native950MeleeFormulas.rawHitChance(affinity,accuracy,Native950MeleeFormulas.armourRating(target.cacheArmour,defenceLevel)),
                Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.NECROMANCY),player.getSkills().getLevelForXp(28),
                Native950OffensiveAbilities.weaponStruct(player),false,offTier>0);
        }
        if(gear.profile!=null&&gear.profile.style==Native950CombatStyles.MAGIC){
            Native950Magic.Spell spell=Native950Magic.selected(player);
            // The active spell decides the spell tier; without one the weapon cannot even auto-attack.
            if(spell==null||!Native950Magic.autocastable(spell))return null; // SKILLS11 magic: Ancient + special spells
            Native950CombatStyles.Profile w=gear.profile;
            int magic=player.getSkills().getLevel(Skills.MAGIC);
            // Each hand is capped by the spell independently. Capping the spell at the main-hand
            // tier first would incorrectly reduce a higher-tier off-hand to the wand's tier.
            int cap=Native950Magic.damageScale(spell,magic,120),offTier=0;
            com.rs.game.item.Item off=player.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_SHIELD);
            if(!w.twoHanded&&off!=null)offTier=magicOffhandTier(Native950CacheItems.definition(off.getId()));
            Native950MeleeGear.Summary worn=Native950MeleeGear.summarise(player,Native950MeleeFormulas.CLASS_MAGIC);
            double bonus=0;com.rs.game.item.Item[] items=player.getEquipment().getItems().getItems();
            for(int slot=0;slot<items.length;slot++)if(items[slot]!=null)bonus+=magicWornBonus(slot,Native950CacheItems.definition(items[slot].getId()));
            int accuracy=Native950CombatPrayer.accuracy(player,Skills.MAGIC,w.accuracy,worn.wrongClassPenalty);
            return new Native950AbilityLoadout(Native950CombatStyles.MAGIC,
                    Native950OffensiveAbilities.baseDamage(magic,w.tier,offTier,w.twoHanded,bonus,cap),
                    target==null?0:Native950Magic.rawHitChance(accuracy,target,defenceLevel,spell.element),
                    Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.MAGIC),
                    player.getSkills().getLevelForXp(Skills.MAGIC),Native950OffensiveAbilities.weaponStruct(player),
                    w.twoHanded,offTier>0);
        }
        return null;
    }

    /** Current-cache off-hand orb/book discriminator; shields and transformed aliases add no weapon tier. */
    static int magicOffhandTier(com.rs.cache.loaders.ItemDefinitions d){
        if(d==null||!d.loaded||d.equipSlot!=com.rs.game.player.Equipment.SLOT_SHIELD||d.getCSOpcode(2827,0)!=1
                ||d.certTemplateId!=-1||d.lendTemplateId!=-1||d.bindTemplateId!=-1||d.shardTemplateId!=-1)return 0;
        int tier=Native950MeleeFormulas.tierFromAccuracy(d.getCSOpcode(3,0));
        return tier>0?Math.min(120,d.getCSOpcode(23,tier)):0;
    }
    /** Magic's equipment damage parameter is 965, in tenths of a life point, not melee's 641. */
    static double magicWornBonus(int slot,com.rs.cache.loaders.ItemDefinitions d){
        if(d==null||slot==com.rs.game.player.Equipment.SLOT_WEAPON)return 0;
        if(slot==com.rs.game.player.Equipment.SLOT_SHIELD&&(d.getCSOpcode(2825,0)==1||d.getCSOpcode(2826,0)==1||d.getCSOpcode(2827,0)==1||d.getCSOpcode(8898,0)==1))return 0;
        return Math.max(0,d.getCSOpcode(965,0))/10.0;
    }

    /** Null when this loadout may activate the row, else the refusal text. */
    String refusal(Ability a){
        if(a.book!=book())return a.name+" needs a "+a.bookName()+" weapon.";
        if(a.twoHanded&&!twoHanded)return a.name+" requires a two-handed weapon.";
        if(a.dualWield&&!dualWield)return a.name+" requires two weapons.";
        if(animationKey<0)return a.name+" is not available with your current weapon.";
        return null;
    }
}

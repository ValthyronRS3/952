package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.item.Item;

/** Attacker-owned accuracy inputs for an accepted cast. Target armour, curse drains and
 * affinity are resolved for each impacted creature; switching equipment cannot rewrite the cast. */
final class Native950AccuracySnapshot {
    final int accuracy,attackClass,attackType;
    final double additive,multiplier;
    final Slayer slayer;
    private Native950AccuracySnapshot(int accuracy,int attackClass,int attackType,double additive,double multiplier,Slayer slayer){
        this.accuracy=accuracy;this.attackClass=attackClass;this.attackType=attackType;this.additive=additive;this.multiplier=multiplier;this.slayer=slayer;
    }
    static Native950AccuracySnapshot capture(Player p,Native950MeleeCombat.Loadout gear,int style,Native950Magic.Spell spell){
        int cls=style==Native950CombatStyles.MELEE?Native950MeleeFormulas.CLASS_MELEE:style==Native950CombatStyles.RANGED?Native950MeleeFormulas.CLASS_RANGED:
                style==Native950CombatStyles.MAGIC?Native950MeleeFormulas.CLASS_MAGIC:Native950MeleeFormulas.CLASS_NECROMANCY;
        int type=gear.melee!=null?gear.melee.main.attackType:gear.ranged!=null?gear.ranged.main.attackType:spell!=null?spell.element:-1;
        int rating=Native950InventionCombatPerks.baseAccuracy(p,gear,style);
        double addition=Native950DgRingCombat.rawChance(p,gear,0);
        double factor=Native950InventionCombatPerks.energisingRaw(p,gear,1,style)
                *Native950CombatRings.hitChanceMultiplier(p)*Native950MeleeWeaponSpecials.rampageHitChance(p);
        return new Native950AccuracySnapshot(rating,cls,type,addition,factor,Slayer.capture(p,style));
    }
    double rawChance(Native950NpcCombatProfile target,int defence){
        int affinity=Native950MeleeFormulas.affinity(target.weaknessType,target.combatClass,attackClass,attackType,target.affinities());
        double raw=Native950MeleeFormulas.rawHitChance(affinity,accuracy,Native950MeleeFormulas.armourRating(target.cacheArmour,defence));
        return Math.max(0,(raw+additive)*multiplier*slayer.multiplier(target.npcId));
    }
    double chance(NPC target,Native950NpcCombatProfile profile,int defence){
        double armour=target==null?1:Native950NecromancyAbilityExpansion.armourMultiplier(target);
        return Math.min(1,rawChance(profile,defence)/Math.max(.01,armour));
    }

    /** Preserve the task and worn benefit, then classify each target separately. A primary
     * assigned creature must not grant its Slayer bonus to nearby unrelated creatures. */
    static final class Slayer {
        final int category,tier;
        final Native950SlayerMasks.Mask mask;
        private Slayer(int category,int tier,Native950SlayerMasks.Mask mask){this.category=category;this.tier=tier;this.mask=mask;}
        static Slayer capture(Player p,int style){
            if(p==null||!p.isNative950()||style<Native950CombatStyles.MELEE||style>Native950CombatStyles.NECROMANCY||!p.getNative950Slayer().hasTask())return new Slayer(-1,-1,null);
            if(style==Native950CombatStyles.NECROMANCY)return new Slayer(p.getNative950Slayer().categoryId(),Native950SlayerHelmet.necromancyTier(p),null); // NECROFEATURES: lens / ensouled helmet
            int tier=Native950SlayerHelmet.wornTier(p);
            Item hat=p.getEquipment().getItem(Equipment.SLOT_HAT);
            if(hat==null||!Native950SlayerHelmet.supports(hat.getId(),style))tier=-1;
            Native950SlayerMasks.Mask mask=Native950SlayerMasks.worn(p);
            if(mask!=null&&(hat==null||hat.getId()!=mask.maskId||Native950SlayerMasks.unlocked(p,mask)))mask=null;
            return new Slayer(p.getNative950Slayer().categoryId(),tier,mask);
        }
        double multiplier(int npcId){
            if(category<0||npcId==24765)return 1;
            Native950SlayerAssets.Monster monster=Native950SlayerAssets.monster(npcId);
            boolean onTask=monster!=null&&(Native950SlayerAssets.credits(category,monster.categoryId)||Native950SlayerTaskCredit.credits(category,npcId));
            if(!onTask)return 1;
            if(mask!=null&&mask.family(npcId))return Native950SlayerMasks.BOOST;
            return tier>=0?Native950SlayerHelmet.ACCURACY[tier]:1;
        }
    }
}

package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.game.player.client.Native950AbilityBook.Effect;

/** Shared admission/lifecycle bridge for style-specific mechanics. No second combat or reward loop. */
final class Native950AbilityExpansion {
    private Native950AbilityExpansion(){}
    static boolean basic(Ability a){return a!=null&&a.kind==0;}
    static Ability resolve(Player p,Ability a){return Native950MeleeAbilityExpansion.resolve(p,a);}
    static boolean selection(Ability a){return a.book==1&&(a.row==7||a.row==29)||a.book==6&&a.row==216;}
    static boolean self(Ability a){return a.targetless||selection(a);}
    static boolean offGlobal(Ability a){return selection(a)||Native950RangedMagicAbilityExpansion.offGlobal(a);}
    static boolean weaponRequired(Ability a){return Native950NecromancyWeaponSpecials.owns(a)||!selection(a)&&!(a.book==5&&(a.row==3||a.row==17||a.row==18))&&!(a.book==6&&(a.row==2||a.row==204||a.row==265))&&!(a.book==29&&(a.row>=101||a.row==4||a.row==8||a.row==9||a.row==15||a.row==16));}
    static String refusal(Player p,Ability a){
        String tower=Native950BDominionTower.ultimateRefusal(p,a);if(tower!=null)return tower;
        String special=Native950MeleeWeaponSpecials.refusal(p,a);if(special!=null)return special;
        String why=Native950MeleeAbilityExpansion.refusal(p,a);if(why!=null)return why;
        why=Native950RangedMagicAbilityExpansion.refusal(p,a);if(why!=null)return why;
        return Native950NecromancyAbilityExpansion.refusal(p,a);
    }
    static int cost(Player p,Ability a){return Native950WeaponSpecials.cost(p,a,Math.max(0,a.book==29?Native950NecromancyAbilityExpansion.cost(p,a):a.book==1?Native950MeleeAbilityExpansion.cost(p,a):Native950RangedMagicAbilityExpansion.cost(p,a)));}
    static int gain(Player p,Ability a){int base=basic(a)?90:a.gain;int total=basic(a)?Native950MeleeAbilityExpansion.basicGain(p,a.style(),base):Native950MeleeAbilityExpansion.gain(p,a);return Native950Abilities.abilityGain(p,a,basic(a),base,total-base);}
    static String adrenalineRefusal(Player p,Ability a){int need=cost(p,a);return Native950Abilities.adrenaline(p)<need?"You need "+(need/10.0)+"% adrenaline to use "+a.name+".":null;}
    static boolean spendCost(Player p,Ability a){return a.book!=29||Native950NecromancyAbilityExpansion.spendCost(p,a);}
    static void pay(Player p,Ability a){Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)-Native950AdrenalineCost.cost(p,a,Native950InventionCombatPerks.cost(p,a,cost(p,a)))+gain(p,a)); // BIG8 invention: Relentless/Impatient/Invigorating
        if(basic(a)&&a.book==1)Native950OffensiveAbilities.basicAttackBloodlust(p);
        Native950ArchaeologyRelicEffects.afterAbility(p,a); // BIG8P2 archaeology: Fury of the Small / Conservation of Energy relics
        Native950WeaponSpecials.afterAbility(p,a);
        Native950HavocArmour.afterAbility(p,a);
        if(!basic(a))Native950Ingenuity.consume(p);
        // Equilibrium Golden Touch: Goldenhawk boots pulse on ultimate abilities.
        if(a.kind==Native950AbilityBook.ULTIMATE)Native950LeagueRelics.bootOnXp(p,Skills.ATTACK);
    }
    static int cooldown(Player p,Ability a){return Native950InventionCombatPerks.mobileCooldown(p,a,a.book==29?Native950NecromancyAbilityExpansion.cooldown(p,a):a.book==1?Native950MeleeAbilityExpansion.cooldown(p,a):a.cooldown);} // BIG8 invention: Mobile
    static void activated(Player p,Ability a,NPC target){if(Native950WeaponSpecials.owns(a))Native950LeaguesGlobal.specialAttack(p);if(a.book==1)Native950MeleeAbilityExpansion.activated(p,a,target);else{if(target!=null)Native950MeleeAbilityExpansion.basicAttack(p);if(a.book==29)Native950NecromancyAbilityExpansion.activated(p,a,target);else Native950RangedMagicAbilityExpansion.activated(p,a,target);}}
    static boolean castSelf(Player p,Ability a){return Native950MeleeWeaponSpecials.owns(a)?Native950MeleeWeaponSpecials.self(p,a):a.book==1?Native950MeleeAbilityExpansion.self(p,a):a.book==29?Native950NecromancyAbilityExpansion.self(p,a):Native950RangedMagicAbilityExpansion.self(p,a);}
    static double multiplier(Player p,Ability a,NPC target){return Native950InventionCombatPerks.abilityMultiplier(p,a,target)*(basic(a)?Native950MeleeAbilityExpansion.basicMultiplier(p,a.style()):Native950MeleeAbilityExpansion.multiplier(p,a,target))*Native950RangedMagicAbilityExpansion.multiplier(p,a,target)*(a.book==29?Native950NecromancyAbilityExpansion.multiplier(p,a,target):1);}
    static double criticalBonus(Player p,Ability a){return Native950MeleeAbilityExpansion.criticalBonus(p,a)+Native950RangedMagicAbilityExpansion.criticalBonus(p,a)+Native950NecromancyAbilityExpansion.criticalBonus(p,a);}
    static Integer primaryDamage(Player p,Ability a,NPC npc,Native950AbilityLoadout l,double prayer,double crit,Native950MeleeCombat.Rolls rolls){
        if(Native950MeleeWeaponSpecials.owns(a))return Native950MeleeWeaponSpecials.primaryDamage(p,a,npc,l,prayer,crit,rolls);
        if(a.book==1&&a.row==8)return Native950OffensiveAbilities.bleedHit(l.base*prayer,rolls.unit(),a,rolls.round());
        if(a.book==29)return Native950NecromancyAbilityExpansion.primaryDamage(p,a,npc,l.base,l.chance,prayer,crit,l.critLevel,rolls,l.precise);
        return Native950RangedMagicAbilityExpansion.primaryDamage(p,a,npc,l.base,l.chance,prayer,crit,l.critLevel,rolls,l.precise);
    }
    static boolean suppressPrimaryHit(Ability a){return a.channelled()||Native950RangedMagicAbilityExpansion.suppressPrimaryHit(a)||(a.book==29&&a.row==11);}
    static boolean afterStrike(Player p,NPC npc,Native950OffensiveAbilities.Strike st,int actual,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        if(Native950MeleeWeaponSpecials.owns(st.ability))return Native950MeleeWeaponSpecials.afterStrike(p,npc,st,combat,rolls);
        if(st.ability.book==1)return Native950MeleeAbilityExpansion.afterStrike(p,npc,st,actual,combat,rolls);
        if(st.ability.book==29)return Native950NecromancyAbilityExpansion.afterStrike(p,npc,st,actual,combat,rolls);
        return Native950RangedMagicAbilityExpansion.afterStrike(p,npc,st,actual,combat,rolls);
    }
    static void reset(Player p){reset(p,true);}
    static void reset(Player p,boolean recharge){if(recharge)Native950AbilityCharges.reset(p);Native950MeleeWeaponSpecials.reset(p);Native950MeleeAbilityExpansion.reset(p);Native950MeleeAbilityModifiers.reset(p);Native950RangedMagicAbilityExpansion.reset(p);Native950NecromancyAbilityExpansion.reset(p);}
    static void cancel(Player p){Native950RangedMagicAbilityExpansion.cancel(p);Native950NecromancyAbilityExpansion.cancel(p);}
    static boolean channelling(Player p){return Native950RangedMagicAbilityExpansion.channelling(p)||Native950NecromancyAbilityExpansion.channelling(p);}
    static void tick(Player p,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        Native950MeleeAbilityModifiers.tick(p);
        Native950MeleeWeaponSpecials.tick(p,combat,rolls);
        Native950MeleeAbilityExpansion.tick(p,combat,rolls);Native950RangedMagicAbilityExpansion.tick(p,combat,rolls);Native950NecromancyAbilityExpansion.tick(p,combat,rolls);Native950OffensiveAbilities.tickDetached(p,combat,rolls);
    }
    static void critical(Player p,int style,int count){if(count>0){Native950EclipsedSoul.criticalStrike(p);Native950RangedMagicAbilityExpansion.critical(p,style,count);}}
}

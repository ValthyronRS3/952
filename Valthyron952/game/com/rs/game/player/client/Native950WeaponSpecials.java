package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;

/** The verified1430:57 adrenaline-meter input, sharing the ability owner and its admission checks. */
final class Native950WeaponSpecials {
    /** Struct41667/CS2526 Legacy Interface Mode: varp3680 bit21, separate from combat mode bit20. */
    static final int CLASSIC_INTERFACE_VARBIT=27169;
    static final Ability ABILITY=new Ability(4,16,28430,"Weapon Special Attack",5,1,0,0,0,0,false,false,false,0,0,
            Native950AbilityBook.Effect.EXTERNAL,0,0,0,0,0,0,0,0,0);
    private Native950WeaponSpecials(){}
    static boolean generic(Ability a){return a==ABILITY;}
    static Ability named(String name){Ability a=Native950AbilityBook.byName(name);if(a==null)a=Native950MeleeWeaponSpecials.byName(name);return a!=null?a:Native950RangedMagicWeaponSpecials.byName(name);}
    static Ability selected(Player p){
        Ability a=Native950NecromancyWeaponSpecials.selected(p);
        if(a==null)a=Native950MeleeWeaponSpecials.selected(p);
        return a==null?Native950RangedMagicWeaponSpecials.selected(p):a;
    }
    static boolean owns(Ability a){return Native950NecromancyWeaponSpecials.owns(a)||Native950MeleeWeaponSpecials.owns(a)||Native950RangedMagicWeaponSpecials.owns(a);}
    static int remaining(Player p){Ability a=selected(p);return a==null?0:Native950OffensiveAbilities.remaining(p,a);}
    static boolean vigour(Player p){
        if(p==null||!p.isNative950())return false;
        if(Native950AbilityUnlocks.has(p,"ring_of_vigour"))return true;
        Item ring=p.getEquipment().getItem(Equipment.SLOT_RING);
        return ring!=null&&ring.getId()==19669&&ring.getAmount()==1;
    }
    /** Current Wiki37054163: specials have a ten-percent discount, including the activation requirement. */
    static int cost(Player p,Ability a,int original){return owns(a)&&vigour(p)?original*9/10:original;}
    /** Ultimates retain ten percentage points after activation; their activation requirement is unchanged. */
    static void afterAbility(Player p,Ability a){if(a!=null&&a.kind==Native950AbilityBook.ULTIMATE&&vigour(p))
        Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)+100);}
    static void activate(Player p,int face,int component,int row,boolean bar){
        Ability special=selected(p);
        if(special==null){p.sendMessage("Your equipped weapon has no implemented special attack.");return;}
        Native950OffensiveAbilities.activateWeaponSpecial(p,special,face,component,row,bar);
    }
    static void verify(){Native950AbilityBook.pins("/native950/weapon-special-core-950.properties");Native950MeleeSpecialPresentation.verify();Native950RangedMagicWeaponSpecials.verify();}
    static boolean handle(Player p,InterfaceAction action){
        if(action.interfaceId()!=Native950ActionBar.FACE||action.componentId()!=57)return false;
        Ability special=selected(p);
        // Other owners, including the quest/Tower Korasi encounter, retain their existing route.
        if(special==null)return false;
        if(action.option()!=1||action.slot()!=-1||action.itemId()!=-1)return true;
        if(!Native950ActionBar.mounted(p))return true;
        Native950OffensiveAbilities.activateFromBar(p,special,57);
        return true;
    }
}

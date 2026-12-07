package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;

/** Jaws37159993 and Basic attacks37159835: damaging melee basic abilities/attacks,
 * two adrenaline percentage points per distinct true bleed. Natural Instinct doubles this gain. */
public final class Native950JawsOfTheAbyss {
    private Native950JawsOfTheAbyss(){}
    static boolean equipped(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        Item item=p.getEquipment().getItem(Equipment.SLOT_HAT);if(item==null||item.getAmount()!=1||item.getChargesData()!=null&&item.getChargesData().getChargesLeft()<=0)return false;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(d==null||!d.loaded||d.isNoted()||d.equipSlot!=Equipment.SLOT_HAT||d.getCSOpcode(6186,0)!=3696||d.getCSOpcode(2821,0)!=1||d.getCSOpcode(2870,0)<=0||d.getCSOpcode(3793,0)==1)return false;
        verify();return true;
    }
    static boolean eligible(Ability a){return a!=null&&a.style()==Native950CombatStyles.MELEE&&(a.kind==0||a.kind==Native950AbilityBook.BASIC);}
    public static void onDamagingBasic(Player p,NPC n,Ability a,int actual){if(eligible(a))onBasicAttack(p,n,actual);}
    /** Caller invokes once when the primary damaging basic hit commits, never for its secondaries. */
    public static void onBasicAttack(Player p,NPC n,int actual){
        if(actual<=0||p==null||n==null||p.isDead()||p.hasFinished()||!p.isActive()||Native950ActionBar.classic(p)||!equipped(p))return;
        int bleeds=Native950MeleeAbilityExpansion.uniqueMeleeBleeds(n,true);
        if(bleeds>0)Native950Abilities.gainAdrenaline(p,20*bleeds);
    }
    public static void verify(){Native950QuestPinFile.verify("/native950/abyssal-parasite-950.properties");}
}

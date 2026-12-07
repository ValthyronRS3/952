package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** NECROFEATURES: the two Necromancy ring passives, identified by the worn ring's cache passive param 8928.
 * - Infliction (Occultist's ring 56878, struct 49828), https://runescape.wiki/w/Occultist%27s_ring :
 *   "gives necromancy attacks a 10% chance to generate 2 stacks of Necrosis with each cast". It also procs on all-class
 *   abilities used with Necromancy and in Classic mode; never on Bloat's later hits or conjured spirits (spirit damage).
 * - Soul Spring (Zorgoth's soul ring 56771, struct 49394), https://runescape.wiki/w/Zorgoth%27s_soul_ring :
 *   "Necromancy attacks have a 5% chance to generate 1 Residual Soul stack with each hit"; area abilities roll for every
 *   target and every hit, and abilities that consume souls may refund them.
 * Interpretations (wiki silent): a cast is an attack released at a target (self-casts and incantations are not attacks);
 * a "hit" is a landed direct hit (damage over time and misses excluded). No roll is drawn unless the ring is worn, so
 * pinned combat rolls elsewhere are unchanged. */
public final class Native950NecromancyRings {
    static final int INFLICTION=49828,SOUL_SPRING=49394;
    static final double INFLICTION_CHANCE=.10,SOUL_SPRING_CHANCE=.05;
    private Native950NecromancyRings(){}

    /** The worn ring's passive struct, or 0; noted, stacked or non-ring records grant nothing. */
    static int passive(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return 0;
        Item ring=p.getEquipment().getItem(Equipment.SLOT_RING);if(ring==null||ring.getAmount()!=1)return 0;
        ItemDefinitions d=Native950CacheItems.definition(ring.getId());
        if(d==null||d.isNoted()||d.equipSlot!=Equipment.SLOT_RING||d.certTemplateId!=-1)return 0;
        int effect=d.getCSOpcode(8928,0);return effect==INFLICTION||effect==SOUL_SPRING?effect:0;
    }
    static boolean procs(double chance,double roll){return roll>=0&&roll<chance;}

    /** One released Necromancy attack (ability at a target, or a basic/auto attack). Runs after the cast's own stack changes,
     * so Finger of Death and Death Grasp consume first and the proc refunds two. */
    static void cast(Player p,int style,Native950MeleeCombat.Rolls rolls){
        if(style!=Native950CombatStyles.NECROMANCY||rolls==null||passive(p)!=INFLICTION)return;
        if(procs(INFLICTION_CHANCE,rolls.unit()))Native950NecromancyAbilityExpansion.gainNecrosis(p,2);
    }
    /** One landed direct Necromancy hit on one target. */
    static void hit(Player p,int style,int actual,boolean dot,Native950MeleeCombat.Rolls rolls){
        if(style!=Native950CombatStyles.NECROMANCY||dot||actual<=0||rolls==null||passive(p)!=SOUL_SPRING)return;
        if(procs(SOUL_SPRING_CHANCE,rolls.unit()))Native950NecromancyAbilityExpansion.gainSouls(p,1);
    }
}
